package com.bobby.cadence.ui

import com.bobby.cadence.data.FocusSession
import java.time.Instant
import java.time.ZoneId

/** Plain numbers for the Insights page. No scores: just sums, averages and shares of the user's own sessions. */
object FocusStats {
    /** Morning 05-12, afternoon 12-17, evening 17-22, night 22-05. */
    enum class Part(val label: String) { MORNING("Morning"), AFTERNOON("Afternoon"), EVENING("Evening"), NIGHT("Night") }

    fun partOf(hour: Int): Part = when (hour) {
        in 5..11 -> Part.MORNING
        in 12..16 -> Part.AFTERNOON
        in 17..21 -> Part.EVENING
        else -> Part.NIGHT
    }

    fun byPartOfDay(sessions: List<FocusSession>, zone: ZoneId = ZoneId.systemDefault()): Map<Part, Int> {
        val m = Part.entries.associateWith { 0 }.toMutableMap()
        sessions.forEach { s ->
            val p = partOf(Instant.ofEpochMilli(s.startedAt).atZone(zone).hour)
            m[p] = m.getValue(p) + s.seconds
        }
        return m
    }

    fun averageSessionSec(sessions: List<FocusSession>): Int = if (sessions.isEmpty()) 0 else sessions.sumOf { it.seconds } / sessions.size

    /** Planned vs actual over sessions that had a planned length: (planned seconds, actual seconds), or null with none. */
    fun plannedVsActual(sessions: List<FocusSession>): Pair<Int, Int>? {
        val planned = sessions.filter { it.plannedSeconds > 0 }
        if (planned.isEmpty()) return null
        return planned.sumOf { it.plannedSeconds } to planned.sumOf { it.seconds }
    }
}
