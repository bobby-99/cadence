package com.bobby.cadence.widget

import android.content.Context
import android.text.format.DateFormat
import com.bobby.cadence.CadenceApp
import com.bobby.cadence.data.Fmt
import com.bobby.cadence.data.Task
import com.bobby.cadence.data.date
import com.bobby.cadence.data.time
import com.bobby.cadence.ui.AccentPalette
import com.bobby.cadence.ui.Accents
import java.time.LocalDate

/** Widgets are drawn one at a time: two draws running together could leave an older picture on top of a newer one. */
object WidgetLock {
    val mutex = kotlinx.coroutines.sync.Mutex()
}

/** What the home-screen widgets show; one place so the header and the list always agree. */
object WidgetData {
    class Item(val id: Long, val title: String, val label: String, val overdue: Boolean, val priority: Int, val done: Boolean = false, val habit: Boolean = false)
    class Snapshot(val heading: String, val sub: String, val items: List<Item>)

    private const val MAX_ITEMS = 25

    private fun sigOf(snap: Snapshot) = LocalDate.now().toEpochDay().toString() + "|" + snap.heading + "|" + snap.sub

    /** Remember what the header of this widget was last drawn with (the day and the count). */
    fun markDrawn(ctx: Context, wid: Int, snap: Snapshot) {
        ctx.getSharedPreferences("widget_sync", Context.MODE_PRIVATE).edit().putString("sig$wid", sigOf(snap)).apply()
    }

    /**
     * True when the header on the home screen no longer matches the data (the day changed, or the count did) and a redraw is due.
     * The list reloads by itself whenever the launcher asks; the header is a picture that only a redraw changes, so the list asks for one.
     * Tried at most once a minute, so a launcher that refuses updates can never cause a loop.
     */
    fun headerStale(ctx: Context, wid: Int, snap: Snapshot): Boolean {
        val sp = ctx.getSharedPreferences("widget_sync", Context.MODE_PRIVATE)
        if (sp.getString("sig$wid", null) == sigOf(snap)) return false
        val now = System.currentTimeMillis()
        if (now - sp.getLong("try$wid", 0L) < 60_000L) return false
        sp.edit().putLong("try$wid", now).apply()
        return true
    }

    fun accent(ctx: Context): AccentPalette {
        val s = (ctx.applicationContext as CadenceApp).prefs.state.value
        return Accents.resolve(s.accent, s.accentSeed)
    }

    /**
     * What the widget lists. It follows the app's own lists exactly:
     * [showAll] off = the Today list (late tasks and tasks due today, nothing later); on = every open task, undated ones last.
     * Nothing from the future is ever pulled in to fill an empty Today. [withDone]: tasks finished today follow, to be shown struck through.
     */
    suspend fun load(ctx: Context, showAll: Boolean = false, withDone: Boolean = false, style: WidgetStyle = WidgetStyle()): Snapshot {
        val app = ctx.applicationContext as CadenceApp
        val today = LocalDate.now()
        val todayEpoch = today.toEpochDay()
        val is24 = DateFormat.is24HourFormat(ctx)
        val all = app.db.taskDao().getAll()
        val open = all.filter { !it.completed && !it.isEvent }
        // the same order as the app's Smart sort: date, then time (all-day first), then priority, then age
        val smart = compareBy<Task, Long?>(nullsLast<Long>()) { it.dueDate }
            .thenBy { it.dueTime ?: -1 }
            .thenByDescending { it.priority }
            .thenBy { it.createdAt }
        val order: Comparator<Task> = when (style.sort) {
            1 -> compareByDescending<Task> { it.priority }.then(smart)
            2 -> compareBy<Task, String>(String.CASE_INSENSITIVE_ORDER) { it.title }.then(smart)
            else -> smart
        }
        val list = (if (showAll) open else open.filter { it.dueDate != null && it.dueDate <= todayEpoch }).sortedWith(order)
        val items = list.take(style.maxRows.coerceAtMost(MAX_ITEMS)).map { t ->
            val d = t.date
            val tm = t.time
            val overdue = d != null && d.isBefore(today)
            val label = when {
                overdue -> "Overdue"
                d != null && d.isAfter(today) -> Fmt.date(d, today) + (tm?.let { " " + Fmt.time(it, is24) } ?: "")
                tm != null -> Fmt.time(tm, is24)
                else -> ""
            }
            Item(t.id, t.title, label, overdue, t.priority)
        }
        val doneItems = if (!withDone) emptyList() else {
            val startOfDay = today.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
            all
                .filter { it.completed && !it.isEvent && (it.completedAt ?: 0L) >= startOfDay }
                .sortedBy { it.completedAt ?: 0L }
                .take(10)
                .map { Item(it.id, it.title, "", false, it.priority, done = true) }
        }
        val heading = if (showAll) "All tasks" else "Today"
        val sub = when (list.size) {
            0 -> "Nothing left"
            1 -> "1 task"
            else -> "${list.size} tasks"
        }
        val habitItems = if (!style.showHabits) emptyList() else try {
            val logs = app.habits.allLogs().groupBy { it.habitId }
            app.habits.allHabits().filter { !it.archived }.mapNotNull { h ->
                val map = com.bobby.cadence.data.HabitLogic.effective(h, logs[h.id] ?: emptyList())
                val n = (map[todayEpoch] ?: 0).coerceAtLeast(0)
                val isDone = com.bobby.cadence.data.HabitLogic.isDone(h, n)
                val due = com.bobby.cadence.data.HabitLogic.dueToday(h, map, today, true)
                if (!due && !isDone) return@mapNotNull null
                if (isDone && style.hideCompleted) return@mapNotNull null
                val label = if (h.kind == com.bobby.cadence.data.Habit.COUNT) "$n/${com.bobby.cadence.data.HabitLogic.goalOf(h)}" else ""
                Item(h.id, h.name, label, false, 0, done = isDone, habit = true)
            }.take(10)
        } catch (e: Exception) { emptyList() }
        return Snapshot(heading, sub, (items + doneItems).take(style.maxRows.coerceAtMost(MAX_ITEMS) + 10) + habitItems)
    }
}
