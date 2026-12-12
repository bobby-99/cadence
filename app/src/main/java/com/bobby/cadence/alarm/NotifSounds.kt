package com.bobby.cadence.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri

/**
 * The chimes that ship with Cadence (files in res/raw, looked up by name, so a build without a file simply does not offer it)
 * and the notification channels that use them. A channel's sound cannot change once it exists, so every sound has its own
 * channel: "task_reminders" is the phone's default, "task_reminders_chime_shine" plays the Shine chime, and so on.
 */
object NotifSounds {
    /** raw file name (no extension) to the name people see */
    val CHIMES = listOf(
        "chime_shine" to "Shine",
        "chime_vibraphone" to "Vibraphone",
        "chime_gentle" to "Gentle reminder",
        "chime_blips" to "Digital blips",
    )

    fun rawId(ctx: Context, name: String): Int = ctx.resources.getIdentifier(name, "raw", ctx.packageName)

    fun available(ctx: Context): List<Pair<String, String>> = CHIMES.filter { rawId(ctx, it.first) != 0 }

    /** (key, label) pairs for a picker: "" is the phone's own default sound, "none" is silent */
    fun options(ctx: Context): List<Pair<String, String>> =
        listOf("" to "Default ringtone") + available(ctx) + listOf("none" to "Silent")

    private fun valid(ctx: Context, key: String): Boolean = key == "none" || available(ctx).any { it.first == key }

    fun channelId(ctx: Context, base: String, choice: String): String =
        if (choice.isBlank() || !valid(ctx, choice)) base else base + "_" + choice

    /** Makes sure the channel for [choice] exists and returns its id. The default channel ("") is created by its owner. */
    fun ensure(ctx: Context, base: String, label: String, importance: Int, choice: String, vibration: LongArray?): String {
        val id = channelId(ctx, base, choice)
        if (id == base) return id
        try {
            val nm = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(id) == null) {
                val name = CHIMES.firstOrNull { it.first == choice }?.second ?: "Silent"
                val ch = NotificationChannel(id, "$label · $name", importance)
                ch.enableVibration(vibration != null)
                if (vibration != null) ch.vibrationPattern = vibration
                ch.lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
                ch.setSound(if (choice == "none") null else Uri.parse("android.resource://${ctx.packageName}/${rawId(ctx, choice)}"), attrs)
                nm.createNotificationChannel(ch)
            }
        } catch (e: Exception) {
            return base
        }
        return id
    }

    /** Plays a chime once, so a choice can be heard in Settings. */
    fun preview(ctx: Context, choice: String) {
        val res = rawId(ctx, choice)
        if (res == 0) return
        try {
            val mp = MediaPlayer()
            mp.setAudioAttributes(
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build(),
            )
            ctx.resources.openRawResourceFd(res).use { mp.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
            mp.setOnCompletionListener { it.release() }
            mp.setOnErrorListener { p, _, _ -> p.release(); true }
            mp.setOnPreparedListener { it.start() }
            mp.prepareAsync()
        } catch (e: Exception) {
        }
    }
}
