package com.bobby.cadence.data

import android.content.Context
import com.bobby.cadence.alarm.HabitReminders
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/** Habits and their daily marks. Every change also redraws the reminders. */
class HabitRepository(private val ctx: Context, private val dao: HabitDao) {
    val habits: Flow<List<Habit>> = dao.observeHabits()
    val logs: Flow<List<HabitLog>> = dao.observeLogs()

    suspend fun get(id: Long): Habit? = dao.get(id)

    /** Creates or changes a habit. Returns its id. */
    suspend fun save(h: Habit): Long {
        val clean = h.copy(
            name = h.name.trim(),
            goal = if (h.kind == Habit.COUNT) h.goal.coerceIn(1, 999) else 1,
            unit = if (h.kind == Habit.COUNT) h.unit.trim() else "",
            // "x times in y days" keeps its block length in the days field and may ask for more than 7
            perWeek = if (h.schedule == Habit.CUSTOM) h.perWeek.coerceIn(1, h.days.coerceIn(2, 60)) else h.perWeek.coerceIn(1, 7),
            everyMin = if (h.reminderMin < 0) 0 else h.everyMin.coerceIn(0, 720),
            untilMin = h.untilMin.coerceIn(0, 1439),
            icon = h.icon.take(40),
            days = if (h.schedule == Habit.CUSTOM) h.days.coerceIn(2, 60) else if (h.days and 127 == 0) Habit.ALL_DAYS else h.days and 127,
        )
        val id = if (clean.id == 0L) {
            val next = (dao.getHabits().maxOfOrNull { it.position } ?: -1) + 1
            dao.insert(clean.copy(position = next))
        } else {
            dao.insert(clean)
            clean.id
        }
        dao.get(id)?.let { HabitReminders.schedule(ctx, it, doneToday = doneForReminder(it)) }
        poke()
        return id
    }

    /** Removes the habit and its marks; the marks are returned so that Undo can bring everything back. */
    suspend fun delete(h: Habit): List<HabitLog> {
        val marks = dao.logsOf(h.id)
        HabitReminders.cancel(ctx, h.id)
        dao.clearLogs(h.id)
        dao.delete(h.id)
        poke()
        return marks
    }

    suspend fun restore(h: Habit, marks: List<HabitLog>) {
        dao.insert(h)
        dao.insertLogs(marks)
        HabitReminders.schedule(ctx, h, doneToday = doneForReminder(h))
        poke()
    }

    /** Sets what was done on [day]. Zero removes the mark. */
    suspend fun setCount(h: Habit, day: LocalDate, count: Int) {
        val note = dao.getLog(h.id, day.toEpochDay())?.note.orEmpty()
        if (count == HabitLogic.SKIPPED) {
            dao.setLog(HabitLog(h.id, day.toEpochDay(), 0, HabitLogic.goalOf(h), skipped = true, note = note))
            if (day == LocalDate.now()) HabitReminders.dismiss(ctx, h.id)
            poke()
            return
        }
        val n = count.coerceIn(0, 999)
        // a day with a note keeps its row even when the count goes back to zero
        if (n == 0 && note.isEmpty()) dao.clearLog(h.id, day.toEpochDay())
        else dao.setLog(HabitLog(h.id, day.toEpochDay(), n, HabitLogic.goalOf(h), note = note))
        if (day == LocalDate.now() && HabitLogic.isDone(h, n)) HabitReminders.dismiss(ctx, h.id)
        poke()
    }

    /** A tick-off habit flips between done and not done; a counting habit goes up by [delta] (down for a negative one, never below zero). */
    suspend fun bump(h: Habit, day: LocalDate, delta: Int) {
        val have = dao.getLog(h.id, day.toEpochDay())?.count ?: 0
        setCount(h, day, if (h.kind == Habit.CHECK) (if (have > 0) 0 else 1) else (have + delta).coerceAtLeast(0))
    }

    /** What the reminder needs to know: has the habit been done today (or, for a per-week habit, is the week already complete)? */
    suspend fun doneForReminder(h: Habit, today: LocalDate = LocalDate.now()): Boolean {
        val map = HabitLogic.effective(h, dao.logsOf(h.id))
        // the same week start the screens use, so a weekly habit is judged the same way everywhere
        val mondayFirst = (ctx.applicationContext as? com.bobby.cadence.CadenceApp)?.prefs?.state?.value?.weekStartMonday ?: true
        return !HabitLogic.dueToday(h, map, today, mondayFirst) || HabitLogic.doneOn(h, map, today)
    }

    suspend fun noteOf(h: Habit, day: LocalDate): String = dao.getLog(h.id, day.toEpochDay())?.note.orEmpty()

    /** Writes the note of a day. An empty note on a day with nothing else removes the row. */
    suspend fun setNote(h: Habit, day: LocalDate, note: String) {
        val text = note.trim().take(300)
        val have = dao.getLog(h.id, day.toEpochDay())
        if (have == null) {
            if (text.isNotEmpty()) dao.setLog(HabitLog(h.id, day.toEpochDay(), 0, HabitLogic.goalOf(h), note = text))
        } else if (text.isEmpty() && have.count == 0 && !have.skipped) dao.clearLog(h.id, day.toEpochDay())
        else dao.setNote(h.id, day.toEpochDay(), text)
        poke()
    }

    /** Puts a habit away, or brings it back. Marks are never touched; an archived habit makes no sound. */
    suspend fun setArchived(h: Habit, archived: Boolean) {
        dao.get(h.id)?.let { cur ->
            val next = cur.copy(archived = archived)
            dao.insert(next)
            if (archived) HabitReminders.cancel(ctx, h.id) else HabitReminders.schedule(ctx, next, doneToday = doneForReminder(next))
        }
        poke()
    }

    suspend fun count(h: Habit, day: LocalDate): Int = dao.getLog(h.id, day.toEpochDay())?.count ?: 0

    suspend fun rescheduleAll() {
        for (h in dao.getHabits()) {
            if (h.archived) HabitReminders.cancel(ctx, h.id) else HabitReminders.schedule(ctx, h, doneToday = doneForReminder(h))
        }
    }

    suspend fun allHabits(): List<Habit> = dao.getHabits()
    suspend fun allLogs(): List<HabitLog> = dao.getLogs()

    suspend fun replaceAll(habits: List<Habit>, logs: List<HabitLog>) {
        for (h in dao.getHabits()) HabitReminders.cancel(ctx, h.id)
        dao.deleteAllLogs()
        dao.deleteAllHabits()
        dao.insertAll(habits)
        dao.insertLogs(logs)
        rescheduleAll()
        poke()
    }

    private fun poke() {
        (ctx.applicationContext as? com.bobby.cadence.CadenceApp)?.refreshWidgets()
    }
}
