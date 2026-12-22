package com.bobby.cadence

import com.bobby.cadence.data.Habit
import com.bobby.cadence.data.HabitLogic
import com.bobby.cadence.data.HabitStats
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset

class HabitStatsTest {
    private val utc = ZoneOffset.UTC
    private val start = LocalDate.of(2026, 1, 1)
    private fun habit(schedule: Int = Habit.DAILY, perWeek: Int = 3, days: Int = 127, kind: Int = Habit.CHECK, goal: Int = 1) = Habit(
        name = "h", schedule = schedule, perWeek = perWeek, days = days, kind = kind, goal = goal,
        createdAt = start.atTime(12, 0).atZone(utc).toInstant().toEpochMilli(),
    )
    private fun logs(vararg days: LocalDate, v: Int = 1) = days.associate { it.toEpochDay() to v }

    @Test fun oneDoneDayMovesTheScoreByLoopsStep() {
        val h = habit()
        val s = HabitStats.scores(h, logs(start), start, start)
        assertEquals(1.0 - Math.pow(0.5, 1.0 / 13.0), s[0], 1e-9)
    }

    @Test fun aHundredDaysInARowGivesAHighScoreAndNoneGivesZero() {
        val h = habit()
        val all = (0L until 100L).associate { start.plusDays(it).toEpochDay() to 1 }
        val today = start.plusDays(99)
        assertTrue(HabitStats.scores(h, all, start, today).last() > 0.99)
        assertEquals(0.0, HabitStats.scores(h, emptyMap(), start, today).last(), 1e-9)
    }

    @Test fun aSkippedDayLeavesTheScoreAsItWas() {
        val h = habit()
        val l = mapOf(start.toEpochDay() to 1, start.plusDays(1).toEpochDay() to HabitLogic.SKIPPED)
        val s = HabitStats.scores(h, l, start, start.plusDays(1))
        assertEquals(s[0], s[1], 1e-12)
    }

    @Test fun aMissedDayLowersTheScore() {
        val h = habit()
        val l = logs(start, start.plusDays(1), start.plusDays(2))
        val s = HabitStats.scores(h, l, start, start.plusDays(3))
        assertTrue(s[3] < s[2])
    }

    @Test fun aCountingHabitEarnsPartCredit() {
        val h = habit(kind = Habit.COUNT, goal = 4)
        val half = HabitStats.scores(h, mapOf(start.toEpochDay() to 2), start, start)[0]
        val full = HabitStats.scores(h, mapOf(start.toEpochDay() to 4), start, start)[0]
        assertEquals(full / 2, half, 1e-9)
    }

    @Test fun frequencyIsReducedToOneInOneWhenEveryDay() {
        assertEquals(1 to 1, HabitStats.frequency(habit()))
        assertEquals(3 to 7, HabitStats.frequency(habit(Habit.PER_WEEK, 3)))
        assertEquals(1 to 1, HabitStats.frequency(habit(Habit.PER_WEEK, 7)))
        assertEquals(2 to 3, HabitStats.frequency(habit(Habit.CUSTOM, perWeek = 2, days = 3)))
        assertEquals(3 to 7, HabitStats.frequency(habit(Habit.SOME_DAYS, days = 0b0010101)))
    }

    @Test fun aWeeklyHabitScoresMoreSlowlyThanADailyOne() {
        val daily = HabitStats.scores(habit(), logs(start), start, start)[0]
        val weekly = HabitStats.scores(habit(Habit.PER_WEEK, 1), logs(start), start, start)[0]
        assertTrue(weekly < daily)
    }

    @Test fun totalsCountDoneDaysPerBucket() {
        val h = habit()
        val today = LocalDate.of(2026, 3, 15)
        val l = logs(LocalDate.of(2026, 3, 2), LocalDate.of(2026, 3, 9), LocalDate.of(2026, 3, 10), LocalDate.of(2026, 2, 20))
        val months = HabitStats.totals(h, l, today, HabitStats.Bucket.MONTH, 2, true)
        assertEquals(listOf(1.0, 3.0), months.map { it.value })
        val weeks = HabitStats.totals(h, l, today, HabitStats.Bucket.WEEK, 2, true)
        assertEquals(listOf(1.0, 2.0), weeks.map { it.value }) // weeks of 2 Mar and 9 Mar (Monday first)
    }

    @Test fun weekdayTotalsStartOnMonday() {
        val h = habit()
        val mon = LocalDate.of(2026, 3, 2)
        val t = HabitStats.weekdayTotals(h, logs(mon, mon.plusDays(7), mon.plusDays(2)))
        assertEquals(listOf(2, 0, 1, 0, 0, 0, 0), t.toList())
    }

    @Test fun topRunsFindTheLongestRunsOfDoneDays() {
        val h = habit()
        val today = start.plusDays(20)
        val l = logs(*((0L..3L).map { start.plusDays(it) } + (6L..7L).map { start.plusDays(it) } + (10L..19L).map { start.plusDays(it) }).toTypedArray())
        val runs = HabitStats.topRuns(h, l, today, 2, true, utc)
        assertEquals(listOf(10, 4), runs.map { it.length })
        assertEquals(start.plusDays(10), runs.first().start)
    }

    @Test fun anXInYDaysHabitStreakCountsBlocks() {
        // 2 times in 3 days, blocks count on from the first day: days 0-2, 3-5, 6-8
        val h = habit(Habit.CUSTOM, perWeek = 2, days = 3)
        val l = logs(start, start.plusDays(1), start.plusDays(3), start.plusDays(5), start.plusDays(6))
        val today = start.plusDays(7)
        assertEquals(2, HabitLogic.streak(h, l, today, true, utc)) // blocks 0-2 and 3-5 done, current block 6-8 has one so far
        assertEquals(2, HabitLogic.best(h, l, today, true, utc))
        assertEquals("2 times in 3 days", HabitLogic.describe(h))
        assertEquals("Every 4 days", HabitLogic.describe(habit(Habit.CUSTOM, perWeek = 1, days = 4)))
    }

    @Test fun anXInYDaysHabitIsNoLongerDueOnceTheBlockIsFull() {
        val h = habit(Habit.CUSTOM, perWeek = 2, days = 3)
        val l = logs(start, start.plusDays(1))
        assertTrue(!HabitLogic.dueToday(h, l, start.plusDays(2), true))
        assertTrue(HabitLogic.dueToday(h, l, start.plusDays(3), true))
    }
}
