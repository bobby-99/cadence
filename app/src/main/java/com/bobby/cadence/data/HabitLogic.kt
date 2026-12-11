package com.bobby.cadence.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** All the arithmetic of habits in one place, free of Android, so it can be tested. [logs] maps an epoch day to the count done. */
object HabitLogic {

    /** Is [day] one of the days this habit is planned for? A "per week" habit has no fixed days, so every day counts. */
    fun scheduledOn(h: Habit, day: LocalDate): Boolean =
        if (h.schedule == Habit.SOME_DAYS) (h.days shr (day.dayOfWeek.value - 1)) and 1 == 1 else true

    fun goalOf(h: Habit): Int = if (h.kind == Habit.COUNT) h.goal.coerceAtLeast(1) else 1

    fun isDone(h: Habit, count: Int): Boolean = count >= goalOf(h)

    fun doneOn(h: Habit, logs: Map<Long, Int>, day: LocalDate): Boolean = isDone(h, logs[day.toEpochDay()] ?: 0)

    fun weekStart(day: LocalDate, mondayFirst: Boolean): LocalDate =
        day.with(TemporalAdjusters.previousOrSame(if (mondayFirst) DayOfWeek.MONDAY else DayOfWeek.SUNDAY))

    /** Days done in the week that holds [day]. */
    fun doneInWeek(h: Habit, logs: Map<Long, Int>, day: LocalDate, mondayFirst: Boolean): Int {
        val s = weekStart(day, mondayFirst)
        return (0L..6L).count { doneOn(h, logs, s.plusDays(it)) }
    }

    /** The first day that can count: when the habit was made, or the first logged day if that is earlier. */
    private fun earliest(h: Habit, logs: Map<Long, Int>, zone: java.time.ZoneId): LocalDate {
        val made = java.time.Instant.ofEpochMilli(h.createdAt).atZone(zone).toLocalDate()
        val first = logs.keys.minOrNull()?.let { LocalDate.ofEpochDay(it) }
        return if (first != null && first.isBefore(made)) first else made
    }

    /**
     * The streak now. For a daily or some-days habit: planned days in a row that were done (days it was not planned for are
     * skipped, and today does not break it until the day is over). For a per-week habit: weeks in a row that reached the goal,
     * so off days never break it.
     */
    fun streak(
        h: Habit, logs: Map<Long, Int>, today: LocalDate, mondayFirst: Boolean = true,
        zone: java.time.ZoneId = java.time.ZoneId.systemDefault(),
    ): Int {
        val first = earliest(h, logs, zone)
        if (h.schedule == Habit.PER_WEEK) {
            val goal = h.perWeek.coerceIn(1, 7)
            var w = weekStart(today, mondayFirst)
            var n = 0
            if (doneInWeek(h, logs, w, mondayFirst) >= goal) n++
            w = w.minusWeeks(1)
            val firstWeek = weekStart(first, mondayFirst)
            while (!w.isBefore(firstWeek) && doneInWeek(h, logs, w, mondayFirst) >= goal) {
                n++
                w = w.minusWeeks(1)
            }
            return n
        }
        var d = today
        if (scheduledOn(h, d) && !doneOn(h, logs, d)) d = d.minusDays(1)
        var n = 0
        while (!d.isBefore(first)) {
            if (scheduledOn(h, d)) {
                if (doneOn(h, logs, d)) n++ else break
            }
            d = d.minusDays(1)
        }
        return n
    }

    /** The longest streak ever, counted the same way as [streak]. */
    fun best(
        h: Habit, logs: Map<Long, Int>, today: LocalDate, mondayFirst: Boolean = true,
        zone: java.time.ZoneId = java.time.ZoneId.systemDefault(),
    ): Int {
        val first = earliest(h, logs, zone)
        var best = 0
        if (h.schedule == Habit.PER_WEEK) {
            val goal = h.perWeek.coerceIn(1, 7)
            var w = weekStart(first, mondayFirst)
            val last = weekStart(today, mondayFirst)
            var run = 0
            while (!w.isAfter(last)) {
                if (doneInWeek(h, logs, w, mondayFirst) >= goal) {
                    run++
                    best = maxOf(best, run)
                } else if (w != last) run = 0
                w = w.plusWeeks(1)
            }
            return best
        }
        var d = first
        var run = 0
        while (!d.isAfter(today)) {
            if (scheduledOn(h, d)) {
                if (doneOn(h, logs, d)) {
                    run++
                    best = maxOf(best, run)
                } else if (d != today) run = 0
            }
            d = d.plusDays(1)
        }
        return best
    }

    /** How many days it was done, all time. */
    fun total(h: Habit, logs: Map<Long, Int>): Int = logs.values.count { isDone(h, it) }

    /** Percent (0 to 100) of the last 30 days that went as planned. */
    fun rate30(
        h: Habit, logs: Map<Long, Int>, today: LocalDate,
        zone: java.time.ZoneId = java.time.ZoneId.systemDefault(),
    ): Int {
        val first = earliest(h, logs, zone)
        val from = maxOf(today.minusDays(29), first)
        if (from.isAfter(today)) return 0
        var done = 0
        var planned = 0
        var d = from
        while (!d.isAfter(today)) {
            val isDone = doneOn(h, logs, d)
            if (h.schedule == Habit.PER_WEEK) {
                if (isDone) done++
            } else if (scheduledOn(h, d)) {
                // today is still open: count it only once it is done
                if (d != today || isDone) planned++
                if (isDone) done++
            }
            d = d.plusDays(1)
        }
        if (h.schedule == Habit.PER_WEEK) {
            val days = java.time.temporal.ChronoUnit.DAYS.between(from, today) + 1
            val expected = h.perWeek.coerceIn(1, 7) * days / 7.0
            return if (expected <= 0.0) 0 else minOf(100, Math.round(done * 100.0 / expected).toInt())
        }
        return if (planned == 0) 0 else minOf(100, Math.round(done * 100.0 / planned).toInt())
    }

    /** Is this habit still something to do today? A per-week habit stops being due once its week's goal is met. */
    fun dueToday(h: Habit, logs: Map<Long, Int>, today: LocalDate, mondayFirst: Boolean = true): Boolean = when (h.schedule) {
        Habit.PER_WEEK -> doneOn(h, logs, today) || doneInWeek(h, logs, today, mondayFirst) < h.perWeek.coerceIn(1, 7)
        else -> scheduledOn(h, today)
    }

    /** Short text under the name, like "Every day" or "Mon Wed Fri". */
    fun describe(h: Habit): String = when (h.schedule) {
        Habit.SOME_DAYS -> {
            val names = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
            val on = names.filterIndexed { i, _ -> (h.days shr i) and 1 == 1 }
            if (on.size == 7) "Every day" else if (on.isEmpty()) "No days" else on.joinToString(" ")
        }
        Habit.PER_WEEK -> "${h.perWeek.coerceIn(1, 7)} days a week"
        else -> "Every day"
    }

    /** 0 = nothing, 1 to 3 = how much of the goal was done that day, for the heat map. */
    fun level(h: Habit, count: Int): Int {
        if (count <= 0) return 0
        if (isDone(h, count)) return 3
        return if (count * 2 >= goalOf(h)) 2 else 1
    }

    /** The next time (epoch millis) a reminder should ring, from [nowMillis], or null if the habit has none. */
    fun nextReminder(h: Habit, nowMillis: Long, zone: java.time.ZoneId = java.time.ZoneId.systemDefault()): Long? {
        if (h.reminderMin < 0) return null
        val now = java.time.Instant.ofEpochMilli(nowMillis).atZone(zone)
        val first = h.reminderMin.coerceIn(0, 1439)
        // a repeating reminder rings at the start time, then every [everyMin] minutes up to [untilMin]
        val times = if (h.everyMin <= 0) listOf(first) else {
            val last = maxOf(h.untilMin.coerceIn(0, 1439), first)
            generateSequence(first) { it + h.everyMin }.takeWhile { it <= last }.toList()
        }
        for (i in 0L..7L) {
            val day = now.toLocalDate().plusDays(i)
            if (!scheduledOn(h, day)) continue
            for (m in times) {
                val at = day.atTime(java.time.LocalTime.of(m / 60, m % 60)).atZone(zone).toInstant().toEpochMilli()
                if (at > nowMillis) return at
            }
        }
        return null
    }
}
