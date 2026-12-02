package com.bobby.cadence.ui

import androidx.compose.animation.animateContentSize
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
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
    onSort: (SortMode) -> Unit,
    onShowCompleted: (Boolean) -> Unit,
    projects: List<com.bobby.cadence.data.Project>,
    projectOpen: Map<String, Int>,
    onProject: (String) -> Unit,
    onNewProject: () -> Unit,
    onProjectsInViews: (Boolean) -> Unit,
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
        val viewSel = ViewKind.entries.firstOrNull { filter.day == null && filter.project == null && filter.view == it }
        DrawerDropdown(
            "Views",
            summary = viewSel?.label ?: "Custom",
            summaryDot = C.Accent,
            summaryCount = viewSel?.let { (home.counts[it] ?: 0).toString() },
        ) { collapse ->
            ViewKind.entries.forEachIndexed { i, v ->
                val selected = filter.day == null && filter.project == null && filter.view == v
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

        val active = projects.firstOrNull { it.uuid == filter.project }
        DrawerDropdown(
            "Projects",
            summary = active?.name ?: if (projects.none { !it.archived }) "None yet" else "${projects.count { !it.archived }} active",
            summaryDot = active?.let { androidx.compose.ui.graphics.Color(it.color) },
        ) { collapse ->
            val live = projects.filter { !it.archived }
            live.forEach { p ->
                val sel = p.uuid == filter.project
                DrawerRow(
                    p.name, sel, dot = androidx.compose.ui.graphics.Color(p.color),
                    trailing = (projectOpen[p.uuid] ?: 0).toString(), trailingColor = if (sel) C.Accent else C.Faint, divider = true,
                ) { onProject(p.uuid); collapse() }
            }
            val showToggle = live.isNotEmpty()
            DrawerRow("+ New project", false, labelColor = C.Accent, divider = showToggle || projects.any { it.archived }) { onNewProject(); collapse() }
            if (showToggle) {
                androidx.compose.foundation.layout.Row(
                    Modifier.fillMaxWidth().tap { onProjectsInViews(!settings.projectsInViews) }.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    androidx.compose.foundation.layout.Column(Modifier.weight(1f)) {
                        Text("Mix into All tasks and Today", color = C.Text, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            if (settings.projectsInViews) "Project tasks appear in the main lists" else "Project tasks stay inside their project",
                            color = C.Faint, style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    CadenceSwitch(settings.projectsInViews, onChange = { onProjectsInViews(it) })
                }
            }
            val old = projects.filter { it.archived }
            if (old.isNotEmpty()) {
                var showOld by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
                DrawerRow("Archived", false, labelColor = C.Dim, trailing = old.size.toString(), divider = showOld) { showOld = !showOld }
                if (showOld) old.forEachIndexed { i, p ->
                    val sel = p.uuid == filter.project
                    DrawerRow(
                        p.name, sel, dot = androidx.compose.ui.graphics.Color(p.color).copy(alpha = 0.5f),
                        labelColor = if (sel) null else C.Dim, divider = i < old.size - 1,
                    ) { onProject(p.uuid); collapse() }
                }
            }
        }

        val prio = filter.priority
        DrawerDropdown(
            "Priority",
            summary = if (prio == null) "Any" else priorityLabel(prio),
            summaryDot = if (prio == null) C.Dim else if (prio == 0) C.Faint else priorityColor(prio),
        ) { collapse ->
            DrawerRow("Any", filter.priority == null, dot = C.Dim, check = true, divider = true) { onPriority(null); collapse() }
            val levels = listOf(3, 2, 1, 0)
            levels.forEachIndexed { i, p ->
                DrawerRow(
                    priorityLabel(p), filter.priority == p,
                    dot = if (p == 0) C.Faint else priorityColor(p), check = true, divider = i < levels.size - 1,
                ) { onPriority(if (filter.priority == p) null else p); collapse() }
            }
        }

        DrawerDropdown("Sort by", summary = settings.sort.label) { collapse ->
            SortMode.entries.forEachIndexed { i, m ->
                DrawerRow(m.label, settings.sort == m, check = true, divider = i < SortMode.entries.size - 1) { onSort(m); collapse() }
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
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card).border(1.dp, C.Stroke, RoundedCornerShape(16.dp))) { content() }
    }
}

/**
 * A filter section that folds down to one line: the section name and what is chosen now.
 * Opens to the full list; choosing an option folds it shut again.
 */
@Composable
private fun DrawerDropdown(
    title: String,
    summary: String,
    summaryDot: androidx.compose.ui.graphics.Color? = null,
    summaryCount: String? = null,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.(collapse: () -> Unit) -> Unit,
) {
    var open by androidx.compose.runtime.saveable.rememberSaveable(title) { androidx.compose.runtime.mutableStateOf(false) }
    val turn by androidx.compose.animation.core.animateFloatAsState(if (open) 90f else 0f, label = "chev")
    val shape = RoundedCornerShape(16.dp)
    Column(
        Modifier.fillMaxWidth().clip(shape).background(C.Card).border(1.dp, C.Stroke, shape)
            .animateContentSize(),
    ) {
        Row(
            Modifier.fillMaxWidth().height(52.dp).tap { open = !open }.padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(title, color = C.Dim, style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp), fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            if (!open) {
                if (summaryDot != null) Dot(summaryDot, 7.dp)
                Text(summary, color = C.Text, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, maxLines = 1)
                if (summaryCount != null) Text(summaryCount, color = C.Faint, style = MaterialTheme.typography.labelMedium)
            }
            GlyphIcon(Glyph.CHEVRON, C.Dim, modifier = Modifier.rotate(turn), size = 18.dp)
        }
        if (open) {
            Box(Modifier.fillMaxWidth().height(0.5.dp).background(C.Stroke))
            content { open = false }
        }
    }
}
