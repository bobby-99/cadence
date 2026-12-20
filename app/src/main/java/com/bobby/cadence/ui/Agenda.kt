package com.bobby.cadence.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bobby.cadence.data.Fmt
import com.bobby.cadence.data.Task
import com.bobby.cadence.data.date
import com.bobby.cadence.data.time
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/** The agenda view: open tasks and events for the next days, grouped by day, all-day items first. Overdue items are not part of it. */
object Agenda {
    fun upcoming(tasks: List<Task>, from: LocalDate, days: Int = 14): List<Pair<LocalDate, List<Task>>> {
        val to = from.plusDays(days.toLong())
        return tasks.filter { !it.completed && it.date != null && !it.date!!.isBefore(from) && it.date!!.isBefore(to) }
            .groupBy { it.date!! }
            .toSortedMap()
            .map { (d, list) -> d to list.sortedWith(compareBy<Task>({ it.time != null }, { it.time }, { -it.priority }, { it.title.lowercase() })) }
    }

    fun dayLabel(d: LocalDate, today: LocalDate): String = when (d) {
        today -> "Today"
        today.plusDays(1) -> "Tomorrow"
        else -> d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()) + ", " + d.dayOfMonth + " " + d.month.getDisplayName(TextStyle.SHORT, Locale.getDefault())
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AgendaSheet(tasks: List<Task>, today: LocalDate, is24: Boolean, onOpen: (Task) -> Unit, onDismiss: () -> Unit) {
    val groups = remember(tasks, today) { Agenda.upcoming(tasks, today) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = C.Surface,
        modifier = Modifier.statusBarsPadding(),
    ) {
        Text("Next 14 days", color = C.Text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 22.dp, vertical = 6.dp))
        if (groups.isEmpty()) Text("Nothing planned. Open tasks with a date show up here.", color = C.Dim, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(22.dp))
        LazyColumn(Modifier.navigationBarsPadding(), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp)) {
            groups.forEach { (day, list) ->
                item(key = "h$day") {
                    Text(Agenda.dayLabel(day, today), color = if (day == today) C.Accent else C.Dim, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 22.dp, end = 22.dp, top = 14.dp, bottom = 4.dp))
                }
                items(list, key = { "t${it.id}" }) { t ->
                    Row(Modifier.fillMaxWidth().tap { onOpen(t) }.padding(horizontal = 22.dp, vertical = 9.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(t.time?.let { Fmt.time(it, is24) } ?: "All day", color = C.Faint, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(64.dp))
                        Text(t.title, color = C.Text, style = MaterialTheme.typography.bodyLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
