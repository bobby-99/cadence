package com.bobby.cadence.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.RemoteInput
import com.bobby.cadence.CadenceApp
import com.bobby.cadence.R
import com.bobby.cadence.nlp.TaskParser
import com.bobby.cadence.ui.draftFromParsed
import com.bobby.cadence.ui.multiDrafts
import kotlinx.coroutines.flow.first
import com.bobby.cadence.widget.WidgetAddActivity

/** A quiet, permanent notification with a text box: pull down the shade (or look at the lock screen) and type a task. */
object QuickAddNotification {
    private const val CHANNEL = "quick_add"
    private const val NOTIF_ID = 9101
    const val ACTION_ADD = "com.bobby.cadence.QUICK_ADD_NOTIF"
    const val KEY_TEXT = "quick_text"

    private fun ensureChannel(ctx: Context) {
        val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (nm.getNotificationChannel(CHANNEL) != null) return
        val ch = NotificationChannel(CHANNEL, "Quick add", NotificationManager.IMPORTANCE_LOW).apply {
            description = "A notification with a text box for adding tasks"
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            setShowBadge(false)
        }
        nm.createNotificationChannel(ch)
    }

    /** Shows the notification, or removes it when [enabled] is false. [message] is a one-line result such as "Added: Call mom". */
    fun update(ctx: Context, enabled: Boolean, message: String? = null) {
        val nmc = NotificationManagerCompat.from(ctx)
        if (!enabled) { nmc.cancel(NOTIF_ID); return }
        if (!nmc.areNotificationsEnabled()) return
        ensureChannel(ctx)
        val accent = (ctx.applicationContext as CadenceApp).prefs.state.value.let { com.bobby.cadence.ui.Accents.resolve(it.accent, it.accentSeed) }
        val input = RemoteInput.Builder(KEY_TEXT).setLabel("Try \"call mom tomorrow 6pm\"").build()
        val send = PendingIntent.getBroadcast(
            ctx, 9101,
            Intent(ctx, QuickAddReceiver::class.java).setAction(ACTION_ADD),
            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val action = NotificationCompat.Action.Builder(R.drawable.ic_stat_task, "Add a task", send)
            .addRemoteInput(input)
            .setAllowGeneratedReplies(false)
            .build()
        val open = PendingIntent.getActivity(
            ctx, 9102,
            Intent(ctx, WidgetAddActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_task)
            .setColor(accent.main.toArgb())
            .setContentTitle("Cadence")
            .setContentText(message ?: "Add a task")
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(false)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(open)
            .addAction(action)
            .build()
        try { nmc.notify(NOTIF_ID, n) } catch (e: SecurityException) { }
    }
}

class QuickAddReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != QuickAddNotification.ACTION_ADD) return
        val text = RemoteInput.getResultsFromIntent(intent)?.getCharSequence(QuickAddNotification.KEY_TEXT)?.toString()?.trim()
        val app = context.applicationContext as CadenceApp
        runAsync {
            var msg: String? = null
            if (!text.isNullOrBlank()) {
                val settings = app.prefs.state.value
                val projects = app.repo.projects.first().filter { !it.archived }
                val many = multiDrafts(text.take(600), TaskParser(), settings, projects)
                if (many != null) {
                    many.forEach { app.repo.add(it.toTask()) }
                    msg = "Added ${many.size} tasks"
                } else {
                    val draft = com.bobby.cadence.ui.applyHashtag(draftFromParsed(TaskParser().parse(text.take(280)), settings), projects)
                    if (draft.title.isNotBlank()) {
                        app.repo.add(draft.toTask())
                        msg = "Added: " + draft.title.trim()
                    }
                }
            }
            // re-posting also clears the sending spinner on the text box
            QuickAddNotification.update(app, app.prefs.state.value.quickNotif, msg)
        }
    }
}
