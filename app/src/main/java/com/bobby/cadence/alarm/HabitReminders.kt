package com.bobby.cadence.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.bobby.cadence.CadenceApp
import com.bobby.cadence.MainActivity
import com.bobby.cadence.R
import com.bobby.cadence.data.Habit
import com.bobby.cadence.data.HabitLogic
import java.time.LocalDate

/** One alarm per habit with a reminder: the next planned day at the chosen time. When it rings, the next one is set. */
object HabitReminders {
    const val ACTION_FIRE = "com.bobby.cadence.HABIT_FIRE"
    const val ACTION_DONE = "com.bobby.cadence.HABIT_DONE"
    const val EXTRA_ID = "habit_id"
    private const val TAG = "habit"

    private fun pending(ctx: Context, id: Long, action: String): PendingIntent {
        val intent = Intent(ctx, HabitReceiver::class.java)
            .setAction(action)
            .setData(Uri.parse("cadence://habit/$id/$action"))
            .putExtra(EXTRA_ID, id)
        return PendingIntent.getBroadcast(
            ctx, 3_000_000 + id.toInt() * 2 + (if (action == ACTION_DONE) 1 else 0), intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    /** Sets (or clears) the next reminder. [doneToday] skips today's ring when the habit is already done. */
    fun schedule(ctx: Context, h: Habit, doneToday: Boolean) {
        // only the alarm is replaced here: the notification that just rang must stay on screen
        cancelAlarm(ctx, h.id)
        if (h.reminderMin < 0 || h.archived) { dismiss(ctx, h.id); return }
        val now = System.currentTimeMillis()
        var at = HabitLogic.nextReminder(h, now) ?: return
        if (doneToday && h.everyMin <= 0 && java.time.Instant.ofEpochMilli(at).atZone(java.time.ZoneId.systemDefault()).toLocalDate() == LocalDate.now()) {
            at = HabitLogic.nextReminder(h, at) ?: return
        }
        try {
            val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val show = PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            am.setAlarmClock(AlarmManager.AlarmClockInfo(at, show), pending(ctx, h.id, ACTION_FIRE))
        } catch (e: Exception) {
            com.bobby.cadence.data.Diagnostics.problem("setting a habit reminder", e)
        }
    }

    /** Removes the planned ring but leaves any notification that is already showing. */
    private fun cancelAlarm(ctx: Context, id: Long) {
        try {
            val am = ctx.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val pi = pending(ctx, id, ACTION_FIRE)
            am.cancel(pi)
            pi.cancel()
        } catch (e: Exception) {
        }
    }

    /** Removes the planned ring and the notification (the habit was deleted or its reminder turned off). */
    fun cancel(ctx: Context, id: Long) {
        cancelAlarm(ctx, id)
        dismiss(ctx, id)
    }

    fun dismiss(ctx: Context, id: Long) {
        NotificationManagerCompat.from(ctx).cancel(TAG, id.toInt())
    }

    fun show(ctx: Context, h: Habit, count: Int) {
        if (!Notifier.canPost(ctx)) return
        Notifier.ensureChannel(ctx)
        val open = PendingIntent.getActivity(
            ctx, 3_500_000 + h.id.toInt(), Intent(ctx, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val text = if (h.kind == Habit.COUNT) {
            val unit = if (h.unit.isBlank()) "" else " ${h.unit}"
            "$count of ${HabitLogic.goalOf(h)}$unit so far today"
        } else "Time for your habit"
        val label = if (h.kind == Habit.COUNT) "Add 1" else "Done"
        val b = NotificationCompat.Builder(ctx, Notifier.taskChannel(ctx))
            .setSmallIcon(R.drawable.ic_stat_task)
            .setContentTitle(h.name)
            .setContentText(text)
            .setContentIntent(open)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .addAction(NotificationCompat.Action.Builder(0, label, pending(ctx, h.id, ACTION_DONE)).setAuthenticationRequired(false).build())
        try {
            NotificationManagerCompat.from(ctx).notify(TAG, h.id.toInt(), b.build())
        } catch (e: SecurityException) {
        }
    }
}

class HabitReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(HabitReminders.EXTRA_ID, -1L)
        if (id < 0) return
        val app = context.applicationContext as CadenceApp
        when (intent.action) {
            HabitReminders.ACTION_FIRE -> runAsync {
                val h = app.habits.get(id) ?: return@runAsync
                // ring only if there is still something to do; either way line up the next one
                val done = app.habits.doneForReminder(h)
                if (!done) HabitReminders.show(context, h, app.habits.count(h, LocalDate.now()))
                HabitReminders.schedule(context, h, doneToday = true)
            }
            HabitReminders.ACTION_DONE -> runAsync {
                val h = app.habits.get(id) ?: return@runAsync
                val today = LocalDate.now()
                if (h.kind == Habit.COUNT) app.habits.bump(h, today, 1)
                else if (app.habits.count(h, today) == 0) app.habits.bump(h, today, 1)
                HabitReminders.dismiss(context, id)
            }
        }
    }
}
