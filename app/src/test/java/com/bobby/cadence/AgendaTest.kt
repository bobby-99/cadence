package com.bobby.cadence

import com.bobby.cadence.data.Task
import com.bobby.cadence.ui.Agenda
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Test

class AgendaTest {
    private val today = LocalDate.of(2026, 11, 8)
    private fun t(title: String, d: LocalDate?, min: Int? = null, done: Boolean = false, pri: Int = 0) =
        Task(title = title, dueDate = d?.toEpochDay(), dueTime = min, completed = done, priority = pri)

    @Test fun groupsByDayAllDayFirst() {
        val r = Agenda.upcoming(listOf(t("b", today, 600), t("a", today), t("c", today.plusDays(2), 480)), today)
        assertEquals(listOf(today, today.plusDays(2)), r.map { it.first })
        assertEquals(listOf("a", "b"), r[0].second.map { it.title })
    }
    @Test fun skipsDoneUndatedOverdueAndBeyondWindow() {
        val r = Agenda.upcoming(listOf(t("done", today, done = true), t("none", null), t("old", today.minusDays(1)), t("far", today.plusDays(14)), t("edge", today.plusDays(13))), today)
        assertEquals(listOf("edge"), r.flatMap { it.second }.map { it.title })
    }
    @Test fun labels() {
        assertEquals("Today", Agenda.dayLabel(today, today))
        assertEquals("Tomorrow", Agenda.dayLabel(today.plusDays(1), today))
    }
}
