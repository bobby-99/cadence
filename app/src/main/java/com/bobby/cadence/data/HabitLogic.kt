package com.bobby.cadence.data

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/** All the arithmetic of habits in one place, free of Android, so it can be tested. [logs] maps an epoch day to the count done. */
object HabitLogic {

    /** A habit with a goal per block of days: a number of days a week, or x times in y days. */
    fun isPeriodic(h: Habit): Boolean = h.schedule == Habit.PER_WEEK || h.schedule == Habit.CUSTOM

    /** The length of one block of days for a periodic habit. */
    fun periodDays(h: Habit): Int = if (h.schedule == Habit.CUSTOM) h.days.coerceIn(1, 365) else 7

    /** How many days a block must have done to count. */
    fun goalPerBlock(h: Habit): Int =
        if (h.schedule == Habit.CUSTOM) h.perWeek.coerceIn(1, periodDays(h)) else h.perWeek.coerceIn(1, 7)

    /** The first day of the block that holds [day]. Weekly blocks follow the week; other blocks count on from the habit's first day. */
    fun blockStart(h: Habit, day: LocalDate, first: LocalDate, mondayFirst: Boolean): LocalDate =
        if (h.schedule == Habit.CUSTOM) {
            val len = periodDays(h).toLong()
            first.plusDays(Math.floorDiv(day.toEpochDay() - first.toEpochDay(), len) * len)
        } else weekStart(day, mondayFirst)

    fun doneInBlock(h: Habit, logs: Map<Long, Int>, start: LocalDate): Int =
        (0L until periodDays(h).toLong()).count { doneOn(h, logs, start.plusDays(it)) }

    /** Is [day] one of the days this habit is planned for? A "per week" habit has no fixed days, so every day counts. */
    fun scheduledOn(h: Habit, day: LocalDate): Boolean =
        if (h.schedule == Habit.SOME_DAYS) (h.days shr (day.dayOfWeek.value - 1)) and 1 == 1 else true

    /**
     * The counts of a habit as the screens should judge them. A day keeps the verdict it had when it was logged: if the goal was
     * later raised, a day that met the old goal still counts as done, and if it was lowered, a day that fell short still does not.
     */
    fun effective(h: Habit, logs: List<HabitLog>): Map<Long, Int> {
        val now = goalOf(h)
        // a limit is judged against today's limit; there is no earlier verdict to protect
        if (h.kind == Habit.COUNT && h.atMost) return logs.associate { l -> l.day to if (l.skipped) SKIPPED else l.count }
        return logs.associate { l ->
            if (l.skipped) return@associate l.day to SKIPPED
            val then = if (l.goal > 0) l.goal else now
            l.day to if (l.count >= then) maxOf(l.count, now) else minOf(l.count, (now - 1).coerceAtLeast(0))
        }
    }

    fun effectiveByHabit(habits: List<Habit>, logs: List<HabitLog>): Map<Long, Map<Long, Int>> {
        val byId = habits.associateBy { it.id }
        return logs.groupBy { it.habitId }.mapValues { e -> byId[e.key]?.let { effective(it, e.value) } ?: e.value.associate { it.day to it.count } }
    }

    /** In a counts map, this value marks a day skipped on purpose: not done, not missed. */
    const val SKIPPED = -1

    fun isSkipped(logs: Map<Long, Int>, day: LocalDate): Boolean = logs[day.toEpochDay()] == SKIPPED

    fun goalOf(h: Habit): Int = if (h.kind == Habit.COUNT) h.goal.coerceAtLeast(1) else 1

    fun isDone(h: Habit, count: Int): Boolean =
        if (h.kind == Habit.COUNT && h.atMost) count in 0..goalOf(h) else count >= goalOf(h)

    fun doneOn(h: Habit, logs: Map<Long, Int>, day: LocalDate): Boolean = isDone(h, logs[day.toEpochDay()] ?: 0)

    fun weekStart(day: LocalDate, mondayFirst: Boolean): LocalDate =
        day.with(TemporalAdjusters.previousOrSame(if (mondayFirst) DayOfWeek.MONDAY else DayOfWeek.SUNDAY))

    /** Days done in the week that holds [day]. */
    fun doneInWeek(h: Habit, logs: Map<Long, Int>, day: LocalDate, mondayFirst: Boolean): Int {
        val s = weekStart(day, mondayFirst)
        return (0L..6L).count { doneOn(h, logs, s.plusDays(it)) }
    }

    /** The first day that can count: when the habit was made, or the first logged day if that is earlier. */
    internal fun earliest(h: Habit, logs: Map<Long, Int>, zone: java.time.ZoneId): LocalDate {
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
        if (isPeriodic(h)) {
            val goal = goalPerBlock(h)
            val len = periodDays(h).toLong()
            var w = blockStart(h, today, first, mondayFirst)
            var n = 0
            if (doneInBlock(h, logs, w) >= goal) n++
            w = w.minusDays(len)
            val firstBlock = blockStart(h, first, first, mondayFirst)
            while (!w.isBefore(firstBlock) && doneInBlock(h, logs, w) >= goal) {
                n++
                w = w.minusDays(len)
            }
            return n
        }
        var d = today
        if (scheduledOn(h, d) && !isSkipped(logs, d) && !doneOn(h, logs, d)) d = d.minusDays(1)
        var n = 0
        while (!d.isBefore(first)) {
            if (scheduledOn(h, d) && !isSkipped(logs, d)) {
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
        if (isPeriodic(h)) {
            val goal = goalPerBlock(h)
            val len = periodDays(h).toLong()
            var w = blockStart(h, first, first, mondayFirst)
            val last = blockStart(h, today, first, mondayFirst)
            var run = 0
            while (!w.isAfter(last)) {
                if (doneInBlock(h, logs, w) >= goal) {
                    run++
                    best = maxOf(best, run)
                } else if (w != last) run = 0
                w = w.plusDays(len)
            }
            return best
        }
        var d = first
        var run = 0
        while (!d.isAfter(today)) {
            if (scheduledOn(h, d) && !isSkipped(logs, d)) {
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
            if (isPeriodic(h)) {
                if (isDone) done++
            } else if (scheduledOn(h, d) && !isSkipped(logs, d)) {
                // today is still open: count it only once it is done
                if (d != today || isDone) planned++
                if (isDone) done++
            }
            d = d.plusDays(1)
        }
        if (isPeriodic(h)) {
            val days = java.time.temporal.ChronoUnit.DAYS.between(from, today) + 1
            val expected = goalPerBlock(h) * days / periodDays(h).toDouble()
            return if (expected <= 0.0) 0 else minOf(100, Math.round(done * 100.0 / expected).toInt())
        }
        return if (planned == 0) 0 else minOf(100, Math.round(done * 100.0 / planned).toInt())
    }

    /** Is this habit still something to do today? A per-week habit stops being due once its week's goal is met. */
    fun dueToday(h: Habit, logs: Map<Long, Int>, today: LocalDate, mondayFirst: Boolean = true): Boolean = when (h.schedule) {
        Habit.PER_WEEK -> doneOn(h, logs, today) || doneInWeek(h, logs, today, mondayFirst) < h.perWeek.coerceIn(1, 7)
        Habit.CUSTOM -> doneOn(h, logs, today) ||
            doneInBlock(h, logs, blockStart(h, today, earliest(h, logs, java.time.ZoneId.systemDefault()), mondayFirst)) < goalPerBlock(h)
        else -> scheduledOn(h, today) && !isSkipped(logs, today)
    }

    /** Short text under the name, like "Every day" or "Mon Wed Fri". */
    fun describe(h: Habit): String = when (h.schedule) {
        Habit.SOME_DAYS -> {
            val names = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
            val on = names.filterIndexed { i, _ -> (h.days shr i) and 1 == 1 }
            if (on.size == 7) "Every day" else if (on.isEmpty()) "No days" else on.joinToString(" ")
        }
        Habit.PER_WEEK -> "${h.perWeek.coerceIn(1, 7)} days a week"
        Habit.CUSTOM -> {
            val x = goalPerBlock(h)
            val y = periodDays(h)
            if (x == 1) "Every $y days" else "$x times in $y days"
        }
        else -> "Every day"
    }

    /** 0 = nothing, 1 to 3 = how much of the goal was done that day, for the heat map. */
    fun level(h: Habit, count: Int): Int {
        if (count <= 0) return 0
        if (isDone(h, count)) return 3
        return if (count * 2 >= goalOf(h)) 2 else 1
    }

    /** The minutes of the day a reminder rings: the start time, then every [Habit.everyMin] up to [Habit.untilMin]. Empty when there is no reminder. */
    fun reminderTimes(h: Habit): List<Int> {
        if (h.reminderMin < 0) return emptyList()
        val first = h.reminderMin.coerceIn(0, 1439)
        if (h.everyMin <= 0) return listOf(first)
        val last = maxOf(h.untilMin.coerceIn(0, 1439), first)
        return generateSequence(first) { it + h.everyMin }.takeWhile { it <= last }.toList()
    }

    /** The next time (epoch millis) a reminder should ring, from [nowMillis], or null if the habit has none. */
    fun nextReminder(h: Habit, nowMillis: Long, zone: java.time.ZoneId = java.time.ZoneId.systemDefault()): Long? {
        if (h.reminderMin < 0) return null
        val now = java.time.Instant.ofEpochMilli(nowMillis).atZone(zone)
        val times = reminderTimes(h)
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
