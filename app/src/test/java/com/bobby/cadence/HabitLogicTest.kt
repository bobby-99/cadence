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

class HabitRepeatReminderTest {
    private val z = ZoneId.of("UTC")
    private val today = LocalDate.of(2026, 12, 9)
    private fun at(h: Int, m: Int = 0) = today.atTime(h, m).atZone(z).toInstant().toEpochMilli()

    @Test fun repeatsEveryTwoHoursUntilTheEnd() {
        val h = Habit(id = 6, name = "Water", reminderMin = 8 * 60, everyMin = 120, untilMin = 20 * 60)
        assertEquals(at(8), HabitLogic.nextReminder(h, at(7), z))
        assertEquals(at(10), HabitLogic.nextReminder(h, at(8), z))
        assertEquals(at(10), HabitLogic.nextReminder(h, at(9, 30), z))
        assertEquals(at(20), HabitLogic.nextReminder(h, at(18, 1), z))
    }

    @Test fun afterTheLastOneItIsTomorrowMorning() {
        val h = Habit(id = 7, name = "Water", reminderMin = 8 * 60, everyMin = 120, untilMin = 20 * 60)
        assertEquals(today.plusDays(1).atTime(8, 0).atZone(z).toInstant().toEpochMilli(), HabitLogic.nextReminder(h, at(20, 30), z))
    }

    @Test fun anEndBeforeTheStartStillRingsOnce() {
        val h = Habit(id = 8, name = "x", reminderMin = 9 * 60, everyMin = 60, untilMin = 6 * 60)
        assertEquals(at(9), HabitLogic.nextReminder(h, at(7), z))
        assertEquals(today.plusDays(1).atTime(9, 0).atZone(z).toInstant().toEpochMilli(), HabitLogic.nextReminder(h, at(9), z))
    }

    @Test fun raisingTheGoalDoesNotUndoPastDays() {
        val h = Habit(id = 3, name = "Water", kind = Habit.COUNT, goal = 8)
        val metOldGoal = com.bobby.cadence.data.HabitLog(3, 100, 6, goal = 6)
        val fellShort = com.bobby.cadence.data.HabitLog(3, 101, 4, goal = 6)
        val m = HabitLogic.effective(h, listOf(metOldGoal, fellShort))
        assertEquals(true, HabitLogic.isDone(h, m.getValue(100)))
        assertEquals(false, HabitLogic.isDone(h, m.getValue(101)))
    }

    @Test fun loweringTheGoalDoesNotRewritePastDays() {
        val h = Habit(id = 3, name = "Water", kind = Habit.COUNT, goal = 4)
        val fellShort = com.bobby.cadence.data.HabitLog(3, 101, 5, goal = 8)
        val m = HabitLogic.effective(h, listOf(fellShort))
        assertEquals(false, HabitLogic.isDone(h, m.getValue(101)))
    }

    @Test fun marksWithoutAGoalUseTheCurrentOne() {
        val h = Habit(id = 3, name = "Water", kind = Habit.COUNT, goal = 8)
        val m = HabitLogic.effective(h, listOf(com.bobby.cadence.data.HabitLog(3, 100, 6)))
        assertEquals(false, HabitLogic.isDone(h, m.getValue(100)))
    }

    private val skipToday = LocalDate.of(2026, 12, 9)

    @Test fun aSkippedDayNeitherBreaksNorCountsInAStreak() {
        val h = Habit(id = 4, name = "Run", createdAt = 0L)
        val m = mapOf(
            skipToday.toEpochDay() to 1,
            skipToday.minusDays(1).toEpochDay() to HabitLogic.SKIPPED,
            skipToday.minusDays(2).toEpochDay() to 1,
        )
        assertEquals(2, HabitLogic.streak(h, m, skipToday, true, ZoneId.of("UTC")))
    }

    @Test fun aSkippedDayIsLeftOutOfTheRate() {
        val h = Habit(id = 4, name = "Run", createdAt = skipToday.minusDays(3).atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli())
        val m = mapOf(
            skipToday.minusDays(3).toEpochDay() to 1,
            skipToday.minusDays(2).toEpochDay() to HabitLogic.SKIPPED,
            skipToday.minusDays(1).toEpochDay() to 1,
            skipToday.toEpochDay() to 1,
        )
        assertEquals(100, HabitLogic.rate30(h, m, skipToday, ZoneId.of("UTC")))
    }

    @Test fun aSkippedTodayIsNotDue() {
        val h = Habit(id = 4, name = "Run", createdAt = 0L)
        assertEquals(false, HabitLogic.dueToday(h, mapOf(skipToday.toEpochDay() to HabitLogic.SKIPPED), skipToday, true))
        assertEquals(true, HabitLogic.dueToday(h, emptyMap(), skipToday, true))
    }

    @Test fun skippedMarksAreMappedToTheSentinel() {
        val h = Habit(id = 4, name = "Run", createdAt = 0L)
        val m = HabitLogic.effective(h, listOf(com.bobby.cadence.data.HabitLog(4, 100, 0, 1, skipped = true)))
        assertEquals(HabitLogic.SKIPPED, m.getValue(100))
    }

    @Test fun atMostHabitIsGoodWhileUnderTheLimit() {
        val h = Habit(id = 9, name = "Coffee", kind = Habit.COUNT, goal = 2, atMost = true, createdAt = made)
        assertEquals(true, HabitLogic.isDone(h, 0))
        assertEquals(true, HabitLogic.isDone(h, 2))
        assertEquals(false, HabitLogic.isDone(h, 3))
        val m = HabitLogic.effective(h, listOf(com.bobby.cadence.data.HabitLog(9, 100, 3, goal = 2)))
        assertEquals(3, m[100L])
        assertEquals(false, HabitLogic.isDone(h, m[100L]!!))
    }

    @Test fun atLeastHabitIsUnchanged() {
        val h = Habit(id = 10, name = "Water", kind = Habit.COUNT, goal = 3, createdAt = made)
        assertEquals(false, HabitLogic.isDone(h, 2))
        assertEquals(true, HabitLogic.isDone(h, 3))
    }
}
