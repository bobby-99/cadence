package com.bobby.cadence.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bobby.cadence.HomeState
import com.bobby.cadence.data.AppSettings
import com.bobby.cadence.data.SortMode

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DrawerContent(
    filter: UiFilter,
    home: HomeState,
    settings: AppSettings,
    onView: (ViewKind) -> Unit,
    onPriority: (Int?) -> Unit,
    onQuery: (String) -> Unit,
    onSort: (SortMode) -> Unit,
    onShowCompleted: (Boolean) -> Unit,
    onReset: () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 14.dp)
            .padding(top = 16.dp, bottom = 24.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // search
        Row(
            Modifier.fillMaxWidth().height(42.dp).clip(RoundedCornerShape(12.dp)).background(C.SurfaceHi)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(Icons.Default.Search, null, tint = C.Faint, modifier = Modifier.size(18.dp))
            Box(Modifier.weight(1f)) {
                if (filter.query.isEmpty()) Text("Search", color = C.Faint, style = MaterialTheme.typography.bodyMedium)
                BasicTextField(
                    value = filter.query,
                    onValueChange = onQuery,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = C.Text),
                    cursorBrush = SolidColor(C.Accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (filter.query.isNotEmpty()) {
                Icon(Icons.Default.Close, "Clear", tint = C.Dim, modifier = Modifier.size(16.dp).tap { onQuery("") })
            }
        }

        DrawerGroup("Views") {
            ViewKind.entries.forEachIndexed { i, v ->
                val selected = filter.day == null && filter.view == v
                val count = home.counts[v] ?: 0
                val danger = v == ViewKind.OVERDUE && count > 0
                DrawerRow(
                    label = v.label, selected = selected,
                    dot = when { selected -> C.Accent; danger -> C.Danger; else -> C.Rail },
                    trailing = count.toString(), trailingColor = if (danger) C.Danger else if (selected) C.Accent else C.Faint,
                    divider = i < ViewKind.entries.size - 1,
                ) { onView(v) }
            }
        }

        DrawerGroup("Priority") {
            DrawerRow("Any", filter.priority == null, check = true, divider = true) { onPriority(null) }
            val levels = listOf(3, 2, 1, 0)
            levels.forEachIndexed { i, p ->
                DrawerRow(
                    priorityLabel(p), filter.priority == p,
                    dot = if (p == 0) C.Faint else priorityColor(p), check = true, divider = i < levels.size - 1,
                ) { onPriority(if (filter.priority == p) null else p) }
            }
        }

        DrawerGroup("Sort by") {
            SortMode.entries.forEachIndexed { i, m ->
                DrawerRow(m.label, settings.sort == m, check = true, divider = i < SortMode.entries.size - 1) { onSort(m) }
            }
        }

        DrawerGroup(null) {
            Row(Modifier.fillMaxWidth().height(46.dp).padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Show completed in All", color = C.Text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                CadenceSwitch(settings.showCompleted, onShowCompleted)
            }
        }

        if (!filter.isDefault) {
            Text(
                "Clear all filters", color = C.Danger, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.fillMaxWidth().tap { onReset() }.padding(vertical = 10.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

/** One flat row: a small dot, the label, and a count or a tick. No pill, no border. */
@Composable
private fun DrawerRow(
    label: String,
    selected: Boolean,
    dot: androidx.compose.ui.graphics.Color? = null,
    trailing: String? = null,
    trailingColor: androidx.compose.ui.graphics.Color = C.Faint,
    check: Boolean = false,
    labelColor: androidx.compose.ui.graphics.Color? = null,
    divider: Boolean = false,
    onClick: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().background(if (selected) C.AccentCard else androidx.compose.ui.graphics.Color.Transparent)) {
    Row(
        Modifier.fillMaxWidth().height(46.dp).tap(onClick = onClick).padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (dot != null) Dot(dot, 7.dp)
        Text(
            label,
            color = labelColor ?: if (selected) C.Accent else C.Text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            modifier = Modifier.weight(1f),
        )
        if (trailing != null) Text(trailing, color = trailingColor, style = MaterialTheme.typography.labelMedium)
        else if (check && selected) GlyphIcon(Glyph.CHECK_CIRCLE, C.Accent, size = 18.dp)
    }
    if (divider) Box(Modifier.fillMaxWidth().padding(start = 14.dp).height(0.5.dp).background(C.Stroke))
    }
}

/** A titled card that holds a few flat rows, the same block look as the task list. */
@Composable
private fun DrawerGroup(title: String?, content: @Composable () -> Unit) {
    Column {
        if (title != null) Text(title, color = C.Dim, style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp), fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 8.dp, bottom = 6.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card)) { content() }
    }
}
