package com.bobby.cadence.data

import android.content.Context
import java.io.File
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * A short private diary of what finished, reopened, skipped or deleted a task, and from where (the app, a notification button,
 * the widget). It stays on the phone, keeps the last 80 lines and is only shown in Settings, About. It exists so that a
 * task that changes state without you opening the app can be traced.
 */
object ActivityLog {
    private const val MAX = 80
    private val stamp = DateTimeFormatter.ofPattern("d MMM HH:mm:ss")

    @Synchronized
    fun add(ctx: Context, text: String) {
        try {
            val f = File(ctx.filesDir, "activity.log")
            val lines = if (f.exists()) f.readLines() else emptyList()
            val next = (lines + (LocalDateTime.now().format(stamp) + "  " + text.replace('\n', ' '))).takeLast(MAX)
            f.writeText(next.joinToString("\n"))
        } catch (e: Exception) {
        }
    }

    /** Newest first. */
    @Synchronized
    fun read(ctx: Context): List<String> = try {
        val f = File(ctx.filesDir, "activity.log")
        if (f.exists()) f.readLines().asReversed() else emptyList()
    } catch (e: Exception) {
        emptyList()
    }
}
