package com.bobby.cadence.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bobby.cadence.Draft
import com.bobby.cadence.data.RecurrenceJson
import com.bobby.cadence.data.TemplateStore

/** Pick a saved template to fill the editor, or save what is in the editor as a new template. */
@Composable
fun TemplatesDialog(
    canSave: Boolean,
    onSave: () -> TemplateStore.Template,
    onPick: (TemplateStore.Template) -> Unit,
    onDismiss: () -> Unit,
) {
    val ctx = LocalContext.current
    var items by remember { mutableStateOf(TemplateStore.list(ctx)) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = C.SurfaceHi,
        title = { Text("Templates", color = C.Text) },
        confirmButton = {
            if (canSave) TextButton(onClick = { TemplateStore.add(ctx, onSave()); items = TemplateStore.list(ctx) }) { Text("Save this as template", color = C.Accent) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close", color = C.Dim) } },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (items.isEmpty()) Text("No templates yet. Fill in a task, then save it here to reuse its title, notes, length, project, reminders and repeat. Dates are never copied.", color = C.Dim, style = MaterialTheme.typography.bodyMedium)
                items.forEach { t ->
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).tap { onPick(t) }.padding(vertical = 8.dp, horizontal = 4.dp)) {
                            Text(t.title, color = C.Text, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val bits = listOfNotNull(
                                t.durationMin?.let { "$it min" }, if (t.recurrence != null) "repeats" else null, if (t.steps.isNotEmpty()) "${t.steps.size} steps" else null,
                                if (t.reminders.isNotEmpty()) "reminder" else null,
                            )
                            if (bits.isNotEmpty()) Text(bits.joinToString(" \u00B7 "), color = C.Faint, style = MaterialTheme.typography.bodySmall)
                        }
                        Text("Remove", color = C.Dim, style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.clip(RoundedCornerShape(10.dp)).tap { TemplateStore.remove(ctx, t.id); items = TemplateStore.list(ctx) }.padding(8.dp))
                    }
                }
            }
        },
    )
}

/** What a template puts into a draft (never the date). */
fun Draft.withTemplate(t: TemplateStore.Template): Draft = copy(
    title = if (title.isBlank()) t.title else title,
    notes = if (notes.isBlank()) t.notes else notes,
    priority = t.priority,
    durationMin = t.durationMin,
    projectUuid = t.projectUuid ?: projectUuid,
    time = t.timeMin?.let { java.time.LocalTime.of(it / 60, it % 60) } ?: time,
    reminders = if (t.reminders.isNotEmpty()) t.reminders else reminders,
    rule = t.recurrence?.let { RecurrenceJson.parse(it) } ?: rule,
)
