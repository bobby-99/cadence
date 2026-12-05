package com.bobby.cadence.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bobby.cadence.data.AppSettings
import com.bobby.cadence.data.Task
import java.time.LocalDate

const val PLAN_MAX = 3

/** The "top 3" the user picked for today, in the order picked; finished ones stay in the plan until tomorrow. */
fun planFor(tasks: List<Task>, s: AppSettings, today: LocalDate): List<Task> {
    if (s.planDay != today.toEpochDay()) return emptyList()
    val byId = tasks.associateBy { it.id }
    return s.planIds.mapNotNull { byId[it] }.take(PLAN_MAX)
}

/** Open tasks worth planning: overdue, due today, or without a date. */
fun planCandidates(tasks: List<Task>, today: LocalDate): List<Task> {
    val t = today.toEpochDay()
    return tasks.filter { !it.completed && !it.isEvent && (it.dueDate == null || it.dueDate <= t) }
        .sortedWith(compareBy<Task>({ it.dueDate ?: Long.MAX_VALUE }, { -it.priority }, { it.dueTime ?: 24 * 60 }))
        .take(60)
}

@Composable
private fun CheckDot(done: Boolean, color: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    Box(
        modifier.size(24.dp).clip(CircleShape)
            .then(if (done) Modifier.background(color) else Modifier.border(2.dp, color, CircleShape)),
        contentAlignment = Alignment.Center,
    ) {
        if (done) Icon(Icons.Default.Check, null, tint = C.AccentOn, modifier = Modifier.size(15.dp))
    }
}

/**
 * "Today's focus" as a quiet list section, styled exactly like the others: a small title and a plain block
 * of rows. It only appears once you have planned your day; until then Home shows a small "Plan your day"
 * link under the headline instead of a big card.
 */
@Composable
fun PlanCard(
    plan: List<Task>,
    onChoose: () -> Unit,
    onToggle: (Task) -> Unit,
    onOpen: (Task) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (plan.isEmpty()) return
    Column(modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().heightIn(min = 36.dp).padding(start = 8.dp, top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Today's focus", color = C.Dim, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp), fontWeight = FontWeight.SemiBold)
            Text("  ${plan.count { it.completed }}/${plan.size}", color = C.Faint, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp))
            Box(Modifier.weight(1f))
            Text(
                "Edit", color = C.Accent, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                modifier = Modifier.clip(RoundedCornerShape(8.dp)).tap { onChoose() }.padding(horizontal = 10.dp, vertical = 6.dp),
            )
        }
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card)) {
            plan.forEachIndexed { i, t ->
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 52.dp).tap { onOpen(t) }.padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    CheckDot(t.completed, if (t.completed) C.Accent else C.Dim, Modifier.tap { onToggle(t) })
                    Text(
                        t.title,
                        color = if (t.completed) C.Faint else C.Text,
                        style = MaterialTheme.typography.bodyLarge,
                        textDecoration = if (t.completed) TextDecoration.LineThrough else null,
                        maxLines = 2, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
                if (i < plan.size - 1) Box(Modifier.fillMaxWidth().padding(start = 52.dp).height(0.5.dp).background(C.Stroke))
            }
        }
    }
}

/** Choose up to [PLAN_MAX] tasks, in the order tapped. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanPicker(
    candidates: List<Task>,
    initial: List<Long>,
    onDismiss: () -> Unit,
    onSave: (List<Long>) -> Unit,
) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var picked by remember { mutableStateOf(initial.filter { id -> candidates.any { it.id == id } }) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheet,
        containerColor = C.Surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(Modifier.padding(top = 12.dp, bottom = 4.dp).size(width = 36.dp, height = 4.dp).clip(CircleShape).background(C.SurfaceTop))
        },
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 16.dp)) {
            Text("Plan your day", color = C.Text, style = MaterialTheme.typography.headlineSmall)
            Text(
                "Pick up to $PLAN_MAX. ${picked.size} chosen.",
                color = C.Dim, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp, bottom = 12.dp),
            )
            if (candidates.isEmpty()) {
                Text("Nothing to pick from yet. Add a task first.", color = C.Dim, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(vertical = 24.dp))
            } else {
                LazyColumn(Modifier.fillMaxWidth().height(340.dp)) {
                    items(candidates, key = { it.id }) { t ->
                        val on = t.id in picked
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
                                .tap {
                                    picked = when {
                                        on -> picked - t.id
                                        picked.size < PLAN_MAX -> picked + t.id
                                        else -> picked
                                    }
                                }
                                .padding(vertical = 10.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CheckDot(on, if (on) C.Accent else C.Dim)
                            Text(
                                t.title, color = C.Text, style = MaterialTheme.typography.bodyLarge,
                                maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                            )
                            if (t.priority > 0) Dot(priorityColor(t.priority), 8.dp)
                        }
                    }
                }
            }
            Box(
                Modifier.padding(top = 14.dp).fillMaxWidth().height(52.dp).clip(RoundedCornerShape(16.dp)).accentFill(RoundedCornerShape(16.dp)).tap { onSave(picked) },
                contentAlignment = Alignment.Center,
            ) { Text("Save plan", color = C.AccentOn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        }
    }
}

/** Sunday card: a quick look back at the week. */
@Composable
fun ReviewCard(
    done: Int,
    focusMinutes: Int,
    bestStreak: Int,
    overdue: Int,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier.fillMaxWidth().clip(shape).background(C.Card).border(1.dp, C.Stroke, shape).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Your week", color = C.Accent, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
            Text(
                "Dismiss", color = C.Faint, style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).tap { onDismiss() }.padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Stat(done.toString(), if (done == 1) "task done" else "tasks done", Modifier.weight(1f))
            Stat(if (focusMinutes >= 60) "${focusMinutes / 60}h ${focusMinutes % 60}m" else "${focusMinutes}m", "focused", Modifier.weight(1f))
            Stat(bestStreak.toString(), "best streak", Modifier.weight(1f))
        }
        if (overdue > 0) {
            Text("$overdue still overdue. A fresh start tomorrow?", color = C.Dim, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun Stat(value: String, label: String, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(value, color = C.Text, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        Text(label, color = C.Dim, style = MaterialTheme.typography.bodySmall, maxLines = 1)
    }
}

/** Shown once, after a couple of weeks of real use: a polite ask for a GitHub star. Either button ends it for good. */
@Composable
fun StarCard(onStar: () -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier.fillMaxWidth().clip(shape).background(C.Card).border(1.dp, C.Stroke, shape).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("Enjoying Cadence?", color = C.Text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Text(
            "It is free, offline and made by one person. A star on GitHub is the easiest way to help other people find it.",
            color = C.Dim, style = MaterialTheme.typography.bodyMedium,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.clip(RoundedCornerShape(12.dp)).background(C.Accent).tap { onStar() }.padding(horizontal = 16.dp, vertical = 10.dp),
            ) { Text("Star on GitHub", color = C.AccentOn, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold) }
            Text(
                "Not now", color = C.Faint, style = MaterialTheme.typography.labelLarge,
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).tap { onDismiss() }.padding(horizontal = 10.dp, vertical = 10.dp),
            )
        }
    }
}
