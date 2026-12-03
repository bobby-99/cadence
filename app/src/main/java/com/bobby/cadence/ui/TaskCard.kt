package com.bobby.cadence.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bobby.cadence.alarm.SnoozeTargets
import com.bobby.cadence.data.Fmt
import com.bobby.cadence.data.Task
import com.bobby.cadence.data.date
import com.bobby.cadence.data.time
import java.time.LocalDate

/**
 * What a reminder notification opens: one calm card over the app (not the editor) with the task,
 * its time, priority and notes, and the three things you usually want to do about it.
 */
@Composable
fun TaskCard(
    task: Task,
    today: LocalDate,
    is24: Boolean,
    onDone: () -> Unit,
    onSnooze: (minutes: Int) -> Unit,
    onSnoozeUntil: (millis: Long) -> Unit,
    onEdit: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier.fillMaxSize().clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                Modifier
                    .padding(horizontal = 20.dp)
                    .widthIn(max = 400.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(C.Card)
                    .border(1.dp, C.Stroke, RoundedCornerShape(28.dp))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
                    .padding(start = 22.dp, end = 22.dp, top = 22.dp, bottom = 12.dp),
            ) {
                if (task.priority > 0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(priorityColor(task.priority)))
                        Text(
                            "${priorityLabel(task.priority)} priority",
                            color = priorityColor(task.priority),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                }
                Text(
                    task.title,
                    color = C.Text,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = if (task.priority > 0) 10.dp else 0.dp),
                )
                val whenText = listOfNotNull(
                    task.date?.let { Fmt.date(it, today) },
                    task.time?.let { Fmt.time(it, is24) },
                ).joinToString(" · ")
                if (whenText.isNotEmpty()) {
                    Text(whenText, color = C.Dim, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
                }
                if (task.notes.isNotBlank()) {
                    Text(
                        task.notes, color = C.Faint, style = MaterialTheme.typography.bodyMedium,
                        maxLines = 4, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 8.dp),
                    )
                }

                Box(
                    Modifier.padding(top = 20.dp).fillMaxWidth().height(52.dp).clip(RoundedCornerShape(26.dp))
                        .accentFill(RoundedCornerShape(26.dp)).clickable(onClick = onDone),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(if (task.completed) "Done" else "Mark done", color = C.AccentOn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                }

                Text("Snooze", color = C.Dim, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 18.dp))
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SnoozeChip("10 min", Modifier.weight(1f)) { onSnooze(10) }
                    SnoozeChip("30 min", Modifier.weight(1f)) { onSnooze(30) }
                    SnoozeChip("1 hour", Modifier.weight(1f)) { onSnooze(60) }
                }
                Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (SnoozeTargets.eveningAvailable()) {
                        SnoozeChip("This evening", Modifier.weight(1f)) { onSnoozeUntil(SnoozeTargets.eveningMillis()) }
                    }
                    SnoozeChip("Tomorrow morning", Modifier.weight(1f)) { onSnoozeUntil(SnoozeTargets.tomorrowMorningMillis()) }
                }

                Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                    Text(
                        "Edit task", color = C.Accent, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f).height(46.dp).clickable(onClick = onEdit).padding(top = 13.dp),
                    )
                    Text(
                        "Close", color = C.Dim, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f).height(46.dp).clickable(onClick = onDismiss).padding(top = 13.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SnoozeChip(text: String, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.height(42.dp).clip(RoundedCornerShape(14.dp)).background(C.SurfaceHi).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = C.Text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium, maxLines = 1)
    }
}
