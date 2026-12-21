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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bobby.cadence.CadenceApp
import com.bobby.cadence.data.TrashStore
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlinx.coroutines.launch

/** Deleted tasks, kept for 30 days. Restoring puts a task back with its old date, reminders and repeat. */
@Composable
fun RecycleBinDialog(onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val app = ctx.applicationContext as CadenceApp
    val scope = rememberCoroutineScope()
    var items by remember { mutableStateOf(TrashStore.list(ctx)) }
    val fmt = remember { DateTimeFormatter.ofPattern("d MMM") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = C.SurfaceHi,
        title = { Text("Recycle bin", color = C.Text) },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close", color = C.Accent) } },
        dismissButton = {
            if (items.isNotEmpty()) TextButton(onClick = { TrashStore.clear(ctx); items = emptyList() }) { Text("Empty bin", color = C.Danger) }
        },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (items.isEmpty()) Text("Nothing here. Deleted tasks stay for ${TrashStore.KEEP_DAYS} days.", color = C.Dim, style = MaterialTheme.typography.bodyMedium)
                items.forEach { e ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(e.task.title, color = C.Text, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Deleted " + fmt.format(Instant.ofEpochMilli(e.deletedAt).atZone(ZoneId.systemDefault())), color = C.Faint, style = MaterialTheme.typography.bodySmall)
                        }
                        Text(
                            "Restore", color = C.Accent, style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.clip(RoundedCornerShape(10.dp)).tap {
                                scope.launch { app.repo.restoreFromBin(e); items = TrashStore.list(ctx) }
                            }.padding(8.dp),
                        )
                    }
                }
            }
        },
    )
}
