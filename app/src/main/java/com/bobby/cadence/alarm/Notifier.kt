package com.bobby.cadence.alarm

import androidx.compose.ui.graphics.toArgb
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.text.format.DateFormat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.bobby.cadence.MainActivity
import com.bobby.cadence.R
import com.bobby.cadence.data.Actions
import com.bobby.cadence.data.Fmt
import com.bobby.cadence.data.Task
import com.bobby.cadence.data.reminderOffsets
import com.bobby.cadence.data.time

object Notifier {
    const val CHANNEL = "task_reminders"
    /** task notifications carry a tag so a task id can never clash with the focus or summary notifications */
    private const val TAG = "task"
    const val ACTION_DONE = "com.bobby.cadence.ACTION_DONE"
    const val ACTION_SNOOZE = "com.bobby.cadence.ACTION_SNOOZE"
    const val ACTION_SKIP = "com.bobby.cadence.ACTION_SKIP"
    const val ACTION_DISMISS_LIVE = "com.bobby.cadence.ACTION_DISMISS_LIVE"
    const val CHANNEL_LIVE = "task_live"
    private const val TAG_LIVE = "task_live"
    const val EXTRA_MINUTES = "minutes"
    const val EXTRA_UNTIL = "until"

    fun ensureChannel(ctx: Context) {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL) != null) return
        val ch = NotificationChannel(CHANNEL, "Task reminders", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Reminders for your tasks"
            enableVibration(true)
            vibrationPattern = longArrayOf(0, 250, 120, 250)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            setShowBadge(true)
        }
        nm.createNotificationChannel(ch)
    }

    private fun chosenSound(ctx: Context): String = (ctx.applicationContext as com.bobby.cadence.CadenceApp).prefs.state.value.notifSound

    /** The channel task reminders use: the default one, or the one that carries the chime picked in Settings, Reminders. */
    fun taskChannel(ctx: Context): String {
        ensureChannel(ctx)
        return NotifSounds.ensure(ctx, CHANNEL, "Task reminders", NotificationManager.IMPORTANCE_HIGH, chosenSound(ctx), longArrayOf(0, 250, 120, 250))
    }

    private const val QUIET_CHANNEL = "task_reminders_quiet"

    /** The channel for reminders that arrive during quiet hours: shown, but no sound, vibration or pop-up. */
    fun quietChannel(ctx: Context): String {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(QUIET_CHANNEL) == null) {
            val ch = NotificationChannel(QUIET_CHANNEL, "Quiet reminders", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Reminders that arrive during your quiet hours"
                setSound(null, null)
                enableVibration(false)
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            }
            nm.createNotificationChannel(ch)
        }
        return QUIET_CHANNEL
    }

    fun canPost(ctx: Context): Boolean = NotificationManagerCompat.from(ctx).areNotificationsEnabled()

    /** False when the "Task reminders" channel was switched off or turned down (no pop-up) in system settings. */
    fun channelOk(ctx: Context): Boolean {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val ch = nm.getNotificationChannel(NotifSounds.channelId(ctx, CHANNEL, chosenSound(ctx))) ?: nm.getNotificationChannel(CHANNEL) ?: return true
        return ch.importance >= NotificationManager.IMPORTANCE_HIGH
    }

    fun dismiss(ctx: Context, id: Long) {
        NotificationManagerCompat.from(ctx).cancel(TAG, id.toInt())
        dismissLive(ctx, id)
    }

    fun dismissLive(ctx: Context, id: Long) {
        NotificationManagerCompat.from(ctx).cancel(TAG_LIVE, id.toInt())
    }

    private fun ensureLiveChannel(ctx: Context) {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL_LIVE) != null) return
        val ch = NotificationChannel(CHANNEL_LIVE, "Urgent task countdown", NotificationManager.IMPORTANCE_LOW).apply {
            description = "A quiet live countdown before a High priority task is due"
            setShowBadge(false)
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
        }
        nm.createNotificationChannel(ch)
    }

    /**
     * A quiet countdown to a High priority task, shown from [Settings, Reminders] minutes before it is due until it is due.
     * It is also marked as a Live Update, so Android 16 and newer can pin it to the status bar and lock screen.
     */
    /**
     * One UI (Samsung) draws the running timer straight against the end of the title when the notification is expanded,
     * and unlike Pixel and Motorola phones it adds no separator of its own, so a dot is added there (issue #26).
     * Other phones keep the plain title, because they already put a dot between the two.
     */
    fun withTimerGap(title: String): String =
        if (android.os.Build.MANUFACTURER.equals("samsung", ignoreCase = true)) "$title \u00B7\u00A0" else title

    fun showLive(ctx: Context, task: Task, dueMillis: Long) {
        if (!canPost(ctx)) return
        val now = System.currentTimeMillis()
        if (dueMillis <= now || task.completed) return
        // dismissed by the person: it stays gone until the task is due
        if (FiredLog.has(ctx, task.id, ReminderScheduler.LIVE_IDX, dueMillis)) return
        ensureLiveChannel(ctx)
        val is24 = DateFormat.is24HourFormat(ctx)
        val timeStr = task.time?.let { Fmt.time(it, is24) }
        val open = PendingIntent.getActivity(
            ctx, task.id.toInt(),
            Intent(ctx, MainActivity::class.java)
                .putExtra(Actions.EXTRA_TASK_ID, task.id)
                .putExtra(Actions.EXTRA_CARD, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val snoozeMin = (ctx.applicationContext as com.bobby.cadence.CadenceApp).prefs.state.value.snoozeMin
        val b = NotificationCompat.Builder(ctx, CHANNEL_LIVE)
            .setSmallIcon(R.drawable.ic_stat_task)
            // some phones draw the countdown right against the end of the title when expanded: leave a gap
            .setContentTitle(withTimerGap(task.title))
            .setContentText(if (timeStr != null) "Due at $timeStr" else "Due soon")
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setWhen(dueMillis)
            .setShowWhen(true)
            .setTimeoutAfter(dueMillis - now)
            .setContentIntent(open)
            .setColor((ctx.applicationContext as com.bobby.cadence.CadenceApp).prefs.state.value.let { com.bobby.cadence.ui.Accents.resolve(it.accent, it.accentSeed) }.main.toArgb())
            .addAction(action("Done", actionIntent(ctx, ACTION_DONE, task.id, 0)))
            .addAction(action("Snooze ${Fmt.offset(snoozeMin)}", actionIntent(ctx, ACTION_SNOOZE, task.id, snoozeMin)))
            .addAction(action("Dismiss", actionIntent(ctx, ACTION_DISMISS_LIVE, task.id, 0)))
        LiveUpdates.promote(b)
        try {
            NotificationManagerCompat.from(ctx).notify(TAG_LIVE, task.id.toInt(), b.build())
        } catch (e: SecurityException) {
        }
    }

    private fun actionIntent(ctx: Context, action: String, id: Long, minutes: Int, until: Long = 0L): PendingIntent {
        val intent = Intent(ctx, ActionReceiver::class.java)
            .setAction(action)
            .setData(Uri.parse("cadence://action/$id/$action/$minutes/$until"))
            .putExtra(ReminderScheduler.EXTRA_ID, id)
            .putExtra(EXTRA_MINUTES, minutes)
            .putExtra(EXTRA_UNTIL, until)
        return PendingIntent.getBroadcast(
            ctx, (if (action == ACTION_DISMISS_LIVE) 3_000_000L else 0L).toInt() + (id * 5 + (if (action == ACTION_DONE) 0 else if (action == ACTION_SKIP) 4 else if (until > 0L) 3 else if (minutes <= 30) 1 else 2)).toInt() + 1_000_000, intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    /** Buttons that work straight from the lock screen, without unlocking the phone first. */
    private fun action(title: String, pi: PendingIntent): NotificationCompat.Action =
        NotificationCompat.Action.Builder(0, title, pi).setAuthenticationRequired(false).build()

    fun show(ctx: Context, task: Task, idx: Int, snoozeMin: Int, late: Boolean = false) {
        if (!canPost(ctx)) return
        ensureChannel(ctx)
        val is24 = DateFormat.is24HourFormat(ctx)
        val offsets = task.reminderOffsets
        val offset = if (idx in offsets.indices) offsets[idx] else 0
        val timeStr = task.time?.let { Fmt.time(it, is24) }
        val text = when {
            late -> "Missed reminder" + (timeStr?.let { " · was due $it" } ?: "")
            idx == ReminderScheduler.SNOOZE_IDX -> "Snoozed reminder" + (timeStr?.let { " · due $it" } ?: "")
            offset > 0 -> "In ${Fmt.offset(offset)}" + (timeStr?.let { " · $it" } ?: "")
            timeStr != null -> "Due now · $timeStr"
            else -> "Due today"
        }
        val open = PendingIntent.getActivity(
            ctx, task.id.toInt(),
            Intent(ctx, MainActivity::class.java)
                .putExtra(Actions.EXTRA_TASK_ID, task.id)
                .putExtra(Actions.EXTRA_CARD, true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val later = SnoozeTargets.smartLater()
        val body = if (task.notes.isBlank()) text else "$text\n${task.notes}"
        val app = ctx.applicationContext as com.bobby.cadence.CadenceApp
        val nowT = java.time.LocalTime.now()
        val quiet = QuietHours.applies(app.prefs.state.value, task.priority, nowT.hour * 60 + nowT.minute)
        val b = NotificationCompat.Builder(ctx, if (quiet) quietChannel(ctx) else taskChannel(ctx))
            .setSmallIcon(R.drawable.ic_stat_task)
            .setContentTitle(task.title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(if (quiet) NotificationCompat.PRIORITY_LOW else NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setColor((ctx.applicationContext as com.bobby.cadence.CadenceApp).prefs.state.value.let { com.bobby.cadence.ui.Accents.resolve(it.accent, it.accentSeed) }.main.toArgb())
            .setAutoCancel(true)
            .setContentIntent(open)
            .addAction(action("Done", actionIntent(ctx, ACTION_DONE, task.id, 0)))
            .also { nb ->
                // repeating tasks get Skip (jump to the next date); others get the usual snooze length
                if (task.recurrence != null) nb.addAction(action("Skip", actionIntent(ctx, ACTION_SKIP, task.id, 0)))
                else nb.addAction(action("Snooze ${Fmt.offset(snoozeMin)}", actionIntent(ctx, ACTION_SNOOZE, task.id, snoozeMin)))
            }
            .addAction(action(later.first, actionIntent(ctx, ACTION_SNOOZE, task.id, 0, later.second)))

        // High priority with the full-screen alarm switched on: the system opens the card over the lock screen
        if (!quiet && task.priority >= 3 && app.prefs.state.value.urgentFullScreen) {
            val full = PendingIntent.getActivity(
                ctx, task.id.toInt() + 2_000_000,
                Intent(ctx, UrgentActivity::class.java).putTask(task).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            b.setFullScreenIntent(full, true)
            b.setCategory(NotificationCompat.CATEGORY_ALARM)
        }

        val n = b.build()
        try {
            NotificationManagerCompat.from(ctx).notify(TAG, task.id.toInt(), n)
        } catch (e: SecurityException) {
        }
    }
}
