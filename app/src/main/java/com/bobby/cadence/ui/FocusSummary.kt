package com.bobby.cadence.ui

import com.bobby.cadence.data.FocusSession
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** What the "last session" card on the Focus page shows, and the one-tap recent presets. */
object FocusSummary {
    const val FRESH_MS = 30 * 60_000L

    data class Last(val session: FocusSession, val todaySec: Int, val goalMin: Int)

    /** The newest session, if it ended within [FRESH_MS] of [nowMs]. [sessions] may be in any order. */
    fun last(sessions: List<FocusSession>, nowMs: Long, goalMin: Int, zone: ZoneId = ZoneId.systemDefault()): Last? {
        val s = sessions.maxByOrNull { it.startedAt } ?: return null
        val endedAt = s.startedAt + s.seconds * 1000L
        if (nowMs - endedAt > FRESH_MS || endedAt > nowMs + 60_000L) return null
        val day = Instant.ofEpochMilli(s.startedAt).atZone(zone).toLocalDate()
        val total = sessions.filter { Instant.ofEpochMilli(it.startedAt).atZone(zone).toLocalDate() == day }.sumOf { it.seconds }
        return Last(s, total, goalMin)
    }

    data class Preset(val mode: Int, val tag: String, val taskId: Long, val taskTitle: String, val minutes: Int?)

    /** Up to [max] different recent setups (mode, tag, task, planned length), newest first. */
    fun recent(sessions: List<FocusSession>, max: Int = 3): List<Preset> =
        sessions.sortedByDescending { it.startedAt }
            .map { Preset(it.mode, it.tag, it.taskId, it.taskTitle, if (it.plannedSeconds > 0) it.plannedSeconds / 60 else null) }
            .distinct().take(max)

    fun label(p: Preset): String {
        val kind = when (p.mode) { 1 -> "Open"; 2 -> "Countdown"; else -> "Pomodoro" }
        val what = p.taskTitle.ifBlank { p.tag }
        return listOfNotNull(kind, what.ifBlank { null }, p.minutes?.let { "${it}m" }).joinToString(" \u00B7 ")
    }
}
