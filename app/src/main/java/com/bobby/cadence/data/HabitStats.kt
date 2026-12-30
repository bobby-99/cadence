/*
 * The habit score, streak and frequency calculations here follow Loop Habit Tracker (Score.kt, ScoreList.kt, StreakList.kt),
 * Copyright (C) 2016-2025 Alinson Santos Xavier and contributors, https://github.com/iSoron/uhabits, GPL-3.0-or-later.
 * Cadence is GPL-3.0-or-later too; see LICENSE and NOTICE.
 */
package com.bobby.cadence.data

import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sqrt

/** Charts and numbers for one habit: its score over time, how often it is done, and its best runs. */
object HabitStats {

    enum class Bucket(val label: String) { DAY("Day"), WEEK("Week"), MONTH("Month"), QUARTER("Quarter"), YEAR("Year") }

    data class Run(val start: LocalDate, val end: LocalDate, val length: Int)

    data class Point(val start: LocalDate, val value: Double)

    /** How often the habit is meant to be done, as numerator times in denominator days. Every day is 1 in 1. */
    fun frequency(h: Habit): Pair<Int, Int> {
        val (n, d) = when (h.schedule) {
            Habit.SOME_DAYS -> Integer.bitCount(h.days and Habit.ALL_DAYS).coerceIn(1, 7) to 7
            Habit.PER_WEEK -> h.perWeek.coerceIn(1, 7) to 7
            Habit.CUSTOM -> HabitLogic.goalPerBlock(h) to HabitLogic.periodDays(h)
            else -> 1 to 1
        }
        return if (n >= d) 1 to 1 else n to d
    }

    /** One step of the score: yesterday's score is pulled towards today's result. A habit done less often moves more slowly. */
    fun step(frequency: Double, previous: Double, result: Double): Double {
        val multiplier = 0.5.pow(sqrt(frequency) / 13.0)
        return previous * multiplier + result * (1 - multiplier)
    }

    /**
     * The score on every day from [first] to [today] (index 0 is [first]), between 0 and 1. A day skipped on purpose leaves the score as it was.
     * A counting habit that is meant every day earns part of a day's credit for a part of its goal.
     */
    fun scores(h: Habit, logs: Map<Long, Int>, first: LocalDate, today: LocalDate): DoubleArray {
        if (today.isBefore(first)) return DoubleArray(0)
        val days = (ChronoUnit.DAYS.between(first, today) + 1).toInt()
        var (num, den) = frequency(h)
        val freq = num.toDouble() / den
        val partial = h.kind == Habit.COUNT && !h.atMost && freq >= 1.0
        // for habits not done daily the window is doubled, which smooths out weeks done on different days (as Loop does)
        if (!partial && freq < 1.0) {
            num *= 2
            den *= 2
        }
        val goal = HabitLogic.goalOf(h)
        val window = ArrayDeque<Double>()
        var rolling = 0.0
        var previous = 0.0
        val out = DoubleArray(days)
        for (i in 0 until days) {
            val v = logs[first.plusDays(i.toLong()).toEpochDay()] ?: 0
            if (v != HabitLogic.SKIPPED) {
                val unit = when {
                    partial -> min(1.0, max(0, v).toDouble() / goal)
                    HabitLogic.isDone(h, v) -> 1.0
                    else -> 0.0
                }
                window.addLast(unit)
                rolling += unit
                if (window.size > den) rolling -= window.removeFirst()
                previous = step(freq, previous, min(1.0, rolling / num))
            }
            out[i] = previous
        }
        return out
    }

    fun first(h: Habit, logs: Map<Long, Int>, zone: ZoneId = ZoneId.systemDefault()): LocalDate = HabitLogic.earliest(h, logs, zone)

    /** The score today, 0.0 to 1.0. */
    fun scoreNow(h: Habit, logs: Map<Long, Int>, today: LocalDate, zone: ZoneId = ZoneId.systemDefault()): Double =
        scores(h, logs, first(h, logs, zone), today).lastOrNull() ?: 0.0

    /** The score on [day] (0.0 before the habit began). */
    fun scoreOn(scores: DoubleArray, first: LocalDate, day: LocalDate): Double {
        val i = ChronoUnit.DAYS.between(first, day).toInt()
        return if (i < 0 || scores.isEmpty()) 0.0 else scores[min(i, scores.size - 1)]
    }

    data class Overview(val score: Double, val monthChange: Double, val yearChange: Double, val total: Int)

    /** The score today, how much it moved over the last 30 and 365 days, and the days done in all. */
    fun overview(h: Habit, logs: Map<Long, Int>, today: LocalDate, zone: ZoneId = ZoneId.systemDefault()): Overview {
        val first = first(h, logs, zone)
        val s = scores(h, logs, first, today)
        val now = s.lastOrNull() ?: 0.0
        return Overview(
            score = now,
            monthChange = now - scoreOn(s, first, today.minusDays(30)),
            yearChange = now - scoreOn(s, first, today.minusDays(365)),
            total = HabitLogic.total(h, logs),
        )
    }

    fun bucketStart(d: LocalDate, b: Bucket, mondayFirst: Boolean): LocalDate = when (b) {
        Bucket.DAY -> d
        Bucket.WEEK -> HabitLogic.weekStart(d, mondayFirst)
        Bucket.MONTH -> d.withDayOfMonth(1)
        Bucket.QUARTER -> d.withDayOfMonth(1).withMonth((d.monthValue - 1) / 3 * 3 + 1)
        Bucket.YEAR -> d.withDayOfYear(1)
    }

    fun bucketNext(start: LocalDate, b: Bucket): LocalDate = when (b) {
        Bucket.DAY -> start.plusDays(1)
        Bucket.WEEK -> start.plusWeeks(1)
        Bucket.MONTH -> start.plusMonths(1)
        Bucket.QUARTER -> start.plusMonths(3)
        Bucket.YEAR -> start.plusYears(1)
    }

    private fun bucketPrev(start: LocalDate, b: Bucket): LocalDate = when (b) {
        Bucket.DAY -> start.minusDays(1)
        Bucket.WEEK -> start.minusWeeks(1)
        Bucket.MONTH -> start.minusMonths(1)
        Bucket.QUARTER -> start.minusMonths(3)
        Bucket.YEAR -> start.minusYears(1)
    }

    /** The starts of the last [n] buckets that end on or before the one holding [today], oldest first. */
    fun bucketStarts(today: LocalDate, b: Bucket, n: Int, mondayFirst: Boolean): List<LocalDate> {
        var s = bucketStart(today, b, mondayFirst)
        val out = ArrayList<LocalDate>(n)
        repeat(n) {
            out.add(s)
            s = bucketPrev(s, b)
        }
        return out.reversed()
    }

    /**
     * How much was done in each of the last [n] buckets, oldest first: days done for a tick-off habit, the sum of the counts for a counting one.
     * Skipped days add nothing.
     */
    fun totals(h: Habit, logs: Map<Long, Int>, today: LocalDate, b: Bucket, n: Int, mondayFirst: Boolean): List<Point> =
        bucketStarts(today, b, n, mondayFirst).map { s ->
            val end = min(bucketNext(s, b).toEpochDay() - 1, today.toEpochDay())
            var sum = 0.0
            var d = s.toEpochDay()
            while (d <= end) {
                val v = logs[d] ?: 0
                if (v > 0) sum += if (h.kind == Habit.COUNT) v else if (HabitLogic.isDone(h, v)) 1 else 0
                d++
            }
            Point(s, sum)
        }

    /** The score at the end of each of the last [n] buckets (today for the current one), oldest first. */
    fun scoreSeries(h: Habit, logs: Map<Long, Int>, today: LocalDate, b: Bucket, n: Int, mondayFirst: Boolean, zone: ZoneId = ZoneId.systemDefault()): List<Point> {
        val first = first(h, logs, zone)
        val s = scores(h, logs, first, today)
        return bucketStarts(today, b, n, mondayFirst).map { start ->
            val end = bucketNext(start, b).minusDays(1)
            Point(start, scoreOn(s, first, if (end.isAfter(today)) today else end))
        }
    }

    /** How many days it was done on each day of the week, Monday first. */
    fun weekdayTotals(h: Habit, logs: Map<Long, Int>): IntArray {
        val out = IntArray(7)
        for ((day, v) in logs) if (v > 0 && HabitLogic.isDone(h, v)) out[LocalDate.ofEpochDay(day).dayOfWeek.value - 1]++
        return out
    }

    /**
     * The longest runs, newest first. A run is days in a row that were done (days off and days skipped on purpose do not break it);
     * for a habit with a goal per block of days it is blocks in a row that reached the goal, and the length counts blocks.
     */
    fun topRuns(h: Habit, logs: Map<Long, Int>, today: LocalDate, limit: Int, mondayFirst: Boolean, zone: ZoneId = ZoneId.systemDefault()): List<Run> {
        val first = first(h, logs, zone)
        val runs = ArrayList<Run>()
        if (HabitLogic.isPeriodic(h)) {
            val goal = HabitLogic.goalPerBlock(h)
            val len = HabitLogic.periodDays(h).toLong()
            var w = HabitLogic.blockStart(h, first, first, mondayFirst)
            val last = HabitLogic.blockStart(h, today, first, mondayFirst)
            var runStart: LocalDate? = null
            var n = 0
            while (!w.isAfter(last)) {
                if (HabitLogic.doneInBlock(h, logs, w) >= goal) {
                    if (runStart == null) runStart = w
                    n++
                } else if (runStart != null && w != last) {
                    runs.add(Run(runStart, w.minusDays(1), n))
                    runStart = null
                    n = 0
                }
                w = w.plusDays(len)
            }
            if (runStart != null) runs.add(Run(runStart, minOf(w.minusDays(1), today), n))
        } else {
            var d = first
            var runStart: LocalDate? = null
            var runEnd: LocalDate? = null
            var n = 0
            while (!d.isAfter(today)) {
                if (HabitLogic.scheduledOn(h, d) && !HabitLogic.isSkipped(logs, d)) {
                    if (HabitLogic.doneOn(h, logs, d)) {
                        if (runStart == null) runStart = d
                        runEnd = d
                        n++
                    } else if (d != today && runStart != null) {
                        runs.add(Run(runStart, runEnd!!, n))
                        runStart = null
                        runEnd = null
                        n = 0
                    }
                }
                d = d.plusDays(1)
            }
            if (runStart != null) runs.add(Run(runStart, runEnd!!, n))
        }
        return runs.sortedWith(compareByDescending<Run> { it.length }.thenByDescending { it.end }).take(limit).sortedByDescending { it.end }
    }
}
