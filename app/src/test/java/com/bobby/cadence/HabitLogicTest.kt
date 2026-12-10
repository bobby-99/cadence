package com.bobby.cadence

import com.bobby.cadence.data.Habit
import com.bobby.cadence.data.HabitLogic
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class HabitLogicTest {
    private val z = ZoneId.of("UTC")
    private val today = LocalDate.of(2026, 12, 9) // a Wednesday
    private val made = today.minusDays(40).atStartOfDay(z).toInstant().toEpochMilli()
    private fun logs(vararg d: Int): Map<Long, Int> = d.associate { today.minusDays(it.toLong()).toEpochDay() to 1 }
    private fun day(m: Int, d: Int) = LocalDate.of(2026, m, d).toEpochDay()

    @Test fun dailyStreak() {
        val h = Habit(id = 1, name = "Read", createdAt = made)
        assertEquals(3, HabitLogic.streak(h, logs(0, 1, 2), today, true, z))
        assertEquals(3, HabitLogic.streak(h, logs(1, 2, 3), today, true, z)) // today still open
        assertEquals(2, HabitLogic.streak(h, logs(0, 1, 3), today, true, z))
        assertEquals(0, HabitLogic.streak(h, logs(), today, true, z))
        assertEquals(4, HabitLogic.best(h, logs(0, 1, 5, 6, 7, 8), today, true, z))
    }

    @Test fun someDaysSkipOffDays() {
        val h = Habit(id = 2, name = "Gym", schedule = Habit.SOME_DAYS, days = 0b0010101, createdAt = made)
        assertEquals(3, HabitLogic.streak(h, logs(0, 2, 5), today, true, z))
        assertEquals("Mon Wed Fri", HabitLogic.describe(h))
    }

    @Test fun perWeekKeepsStreakThroughOffDays() {
        val h = Habit(id = 3, name = "Run", schedule = Habit.PER_WEEK, perWeek = 3, createdAt = made)
        val l = listOf(day(12, 7), day(12, 9), day(12, 1), day(12, 3), day(12, 5), day(11, 24), day(11, 26), day(11, 28))
            .associateWith { 1 }
        assertEquals(2, HabitLogic.streak(h, l, today, true, z))
        assertEquals(true, HabitLogic.dueToday(h, l, today, true))
        val met = l + (day(12, 8) to 1)
        assertEquals(3, HabitLogic.streak(h, met, today, true, z))
        assertEquals(false, HabitLogic.dueToday(h, met, LocalDate.of(2026, 12, 10), true))
    }

    @Test fun countingHabit() {
        val h = Habit(id = 4, name = "Water", kind = Habit.COUNT, goal = 8, createdAt = made)
        assertEquals(false, HabitLogic.isDone(h, 7))
        assertEquals(true, HabitLogic.isDone(h, 8))
        assertEquals(2, HabitLogic.level(h, 4))
        assertEquals(1, HabitLogic.level(h, 1))
    }

    @Test fun reminderIsTomorrowWhenPassed() {
        val h = Habit(id = 5, name = "x", reminderMin = 7 * 60, createdAt = made)
        val now = today.atTime(8, 0).atZone(z).toInstant().toEpochMilli()
        assertEquals(today.plusDays(1).atTime(7, 0).atZone(z).toInstant().toEpochMilli(), HabitLogic.nextReminder(h, now, z))
    }
}
