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
    class Item(val id: Long, val title: String, val label: String, val overdue: Boolean, val priority: Int, val done: Boolean = false)
    class Snapshot(val heading: String, val sub: String, val items: List<Item>)

    private const val MAX_ITEMS = 25

    fun accent(ctx: Context): AccentPalette {
        val s = (ctx.applicationContext as CadenceApp).prefs.state.value
        return Accents.resolve(s.accent, s.accentSeed)
    }

    /**
     * What the widget lists. It follows the app's own lists exactly:
     * [showAll] off = the Today list (late tasks and tasks due today, nothing later); on = every open task, undated ones last.
     * Nothing from the future is ever pulled in to fill an empty Today. [withDone]: tasks finished today follow, to be shown struck through.
     */
    suspend fun load(ctx: Context, showAll: Boolean = false, withDone: Boolean = false): Snapshot {
        val app = ctx.applicationContext as CadenceApp
        val today = LocalDate.now()
        val todayEpoch = today.toEpochDay()
        val is24 = DateFormat.is24HourFormat(ctx)
        val all = app.db.taskDao().getAll()
        val open = all.filter { !it.completed && !it.isEvent }
        // the same order as the app's Smart sort: date, then time (all-day first), then priority, then age
        val order = compareBy<Task, Long?>(nullsLast<Long>()) { it.dueDate }
            .thenBy { it.dueTime ?: -1 }
            .thenByDescending { it.priority }
            .thenBy { it.createdAt }
        val list = (if (showAll) open else open.filter { it.dueDate != null && it.dueDate <= todayEpoch }).sortedWith(order)
        val items = list.take(MAX_ITEMS).map { t ->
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
        return Snapshot(heading, sub, (items + doneItems).take(MAX_ITEMS + 10))
    }
}
