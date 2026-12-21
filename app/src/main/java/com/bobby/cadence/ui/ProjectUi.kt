package com.bobby.cadence.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.bobby.cadence.data.PROJECT_COLORS
import com.bobby.cadence.data.Project

/** Create or edit a project: a name and a colour. Existing projects can also be archived or deleted here. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProjectSheet(
    initial: Project?,
    onDismiss: () -> Unit,
    onSave: (name: String, color: Int, defaultReminder: Int) -> Unit,
    onArchive: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null,
) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var color by remember { mutableStateOf(initial?.color ?: PROJECT_COLORS[0]) }
    var confirmDelete by remember { mutableStateOf(false) }
    var reminder by remember { mutableStateOf(initial?.defaultReminder ?: -1) }
    val focus = remember { FocusRequester() }
    androidx.compose.runtime.LaunchedEffect(Unit) { if (initial == null) runCatching { focus.requestFocus() } }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheet,
        containerColor = C.Surface,
        contentColor = C.Text,
        dragHandle = {
            Box(Modifier.padding(top = 12.dp, bottom = 4.dp).size(width = 36.dp, height = 4.dp).clip(CircleShape).background(C.SurfaceTop))
        },
    ) {
        Column(
            Modifier.fillMaxWidth().imePadding().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(if (initial == null) "New project" else "Edit project", color = C.Dim, style = MaterialTheme.typography.labelMedium)
            Box(Modifier.fillMaxWidth()) {
                if (name.isEmpty()) Text("Project name", color = C.Faint, style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Normal))
                BasicTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.headlineSmall.copy(color = C.Text),
                    cursorBrush = SolidColor(C.Accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                PROJECT_COLORS.forEach { c ->
                    val on = c == color
                    Box(
                        Modifier.size(32.dp).clip(CircleShape).background(Color(c))
                            .border(if (on) 2.dp else 0.dp, if (on) C.Text else Color.Transparent, CircleShape)
                            .tap { color = c },
                    )
                }
            }
            Text("Default reminder for new dated tasks", color = C.Dim, style = MaterialTheme.typography.labelMedium)
            Row(Modifier.fillMaxWidth().horizontalScroll(androidx.compose.foundation.rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(-1 to "None", 0 to "At the time", 10 to "10 min before", 60 to "1 hour before", 1440 to "1 day before").forEach { (v, label) ->
                    Pill(label, selected = reminder == v, onClick = { reminder = v })
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (onArchive != null) Pill(if (initial?.archived == true) "Restore" else "Archive") { onArchive() }
                if (onDelete != null) Pill(if (confirmDelete) "Tap again to delete" else "Delete", color = C.High, selected = true) {
                    if (confirmDelete) onDelete() else confirmDelete = true
                }
                Box(Modifier.weight(1f))
                val ok = name.isNotBlank()
                Box(
                    Modifier.height(50.dp).clip(RoundedCornerShape(25.dp)).accentFillIf(ok, RoundedCornerShape(25.dp))
                        .tap(enabled = ok) { onSave(name.trim(), color, reminder) }.padding(horizontal = 32.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(if (initial == null) "Create" else "Save", color = if (ok) C.AccentOn else C.Faint, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                }
            }
            if (initial != null && onDelete != null) {
                Text("Deleting a project keeps its tasks. They just lose the project.", color = C.Faint, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

/** Shown at the top of Home while one project is open: its name, progress, and a way to manage or leave it. */
@Composable
fun ProjectHeader(
    project: Project,
    done: Int,
    total: Int,
    onEdit: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val col = Color(project.color)
    val frac = if (total == 0) 0f else done.toFloat() / total
    Column(modifier.fillMaxWidth().padding(top = 6.dp, bottom = 14.dp, start = 6.dp, end = 6.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(Modifier.size(12.dp).clip(CircleShape).background(col))
            Text(
                project.name, color = C.Text, style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold, maxLines = 1, modifier = Modifier.weight(1f),
            )
            Pill("Edit") { onEdit() }
            Pill("Close") { onClose() }
        }
        Text(
            when {
                project.archived -> "Archived · $done of $total done"
                total == 0 -> "No tasks yet"
                done == total -> "All $total done"
                else -> "$done of $total done"
            },
            color = C.Dim, style = MaterialTheme.typography.bodyMedium,
        )
        Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(C.SurfaceHi)) {
            Box(Modifier.fillMaxWidth(frac).height(6.dp).clip(CircleShape).background(col))
        }
    }
}
