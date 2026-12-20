package com.bobby.cadence.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.offset
import androidx.compose.material.icons.filled.Edit
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bobby.cadence.data.Fmt
import com.bobby.cadence.data.Task
import com.bobby.cadence.data.date
import com.bobby.cadence.data.describe
import com.bobby.cadence.data.describeShort
import com.bobby.cadence.data.reminderOffsets
import com.bobby.cadence.data.rule
import com.bobby.cadence.data.time
import java.time.LocalDate
import java.time.LocalTime

private val CARD_CORNER = 16.dp
private val ACTION_W = 70.dp
private const val FLING_PX_S = 1200f

// colours of the four boxes under a task: soft tints that sit quietly on the dark background
private val EditBg: Color get() = C.SurfaceHi
private val SnoozeBg: Color get() = if (C.palette.light) Color(0xFFDCE6F5) else Color(0xFF1A2230)
private val FocusBg get() = C.AccentLine
private val DeleteBg: Color get() = if (C.palette.light) Color(0xFFF8DADB) else Color(0xFF301A1C)
private val SnoozeFg: Color get() = if (C.palette.light) Color(0xFF365A92) else Color(0xFF9DB0CC)

/**
 * Swipe right: one motion, pull far enough (or flick) and the task is completed.
 * Swipe left: the row slides over and rests open on four boxes: Edit, Snooze, Focus, Delete.
 * Tap a box to use it; tap the row or swipe back to close.
 */
@Composable
fun TaskRow(
    task: Task,
    today: LocalDate,
    is24: Boolean,
    showDate: Boolean,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
    onEdit: () -> Unit,
    onSnooze: () -> Unit,
    onFocus: () -> Unit,
    onSwipeComplete: () -> Unit,
    onSwipeDelete: () -> Unit,
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
    streak: Int = 0,
    first: Boolean = true,
    last: Boolean = true,
    project: Pair<String, androidx.compose.ui.graphics.Color>? = null,
    steps: Pair<Int, Int>? = null,
    stepList: List<com.bobby.cadence.data.Subtask> = emptyList(),
    onStep: (com.bobby.cadence.data.Subtask) -> Unit = {},
    selecting: Boolean = false,
    selected: Boolean = false,
    onLongPress: (() -> Unit)? = null,
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val openPx = with(density) { (ACTION_W * 4).toPx() }
    val minFlingPx = with(density) { 36.dp.toPx() }

    var width by remember { mutableFloatStateOf(1f) }
    var x by remember { mutableFloatStateOf(0f) }
    var job by remember { mutableStateOf<Job?>(null) }
    val complete by rememberUpdatedState(onSwipeComplete)
    val delete by rememberUpdatedState(onSwipeDelete)
    val edit by rememberUpdatedState(onEdit)
    val snooze by rememberUpdatedState(onSnooze)
    val focus by rememberUpdatedState(onFocus)
    val openNow by rememberUpdatedState(onOpen)
    val toggle by rememberUpdatedState(onToggle)

    fun glideTo(target: Float, after: () -> Unit = {}) {
        job?.cancel()
        job = scope.launch {
            animate(x, target, animationSpec = spring(dampingRatio = 0.86f, stiffness = 520f)) { v, _ -> x = v }
            after()
        }
    }

    val drag = rememberDraggableState { d -> x = (x + d).coerceIn(-openPx * 1.06f, width * 0.96f) }

    Box(modifier.fillMaxWidth().onSizeChanged { width = it.width.toFloat().coerceAtLeast(1f) }.clip(RoundedCornerShape(topStart = if (first) CARD_CORNER else 0.dp, topEnd = if (first) CARD_CORNER else 0.dp, bottomStart = if (last) CARD_CORNER else 0.dp, bottomEnd = if (last) CARD_CORNER else 0.dp))) {
        // right swipe: a green field with a check that grows as you pull
        if (x > 1f) Box(
            Modifier.matchParentSize().padding(vertical = 0.dp),
        ) {
            val reach = (x / (width * 0.4f)).coerceIn(0f, 1f)
            Box(
                Modifier.align(Alignment.CenterStart).fillMaxHeight().width(with(density) { x.toDp() })
                    .background(C.Done.copy(alpha = 0.35f + 0.65f * reach)),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (x > with(density) { 44.dp.toPx() }) {
                    Icon(
                        Icons.Default.Check, "Complete", tint = C.AccentOn,
                        modifier = Modifier.padding(start = 24.dp).size(22.dp).graphicsLayer { scaleX = 0.8f + 0.4f * reach; scaleY = 0.8f + 0.4f * reach },
                    )
                }
            }
        }
        // left swipe: four boxes at the right edge, revealed as the row slides over them
        if (x < -1f) Box(Modifier.matchParentSize()) {
            Row(Modifier.align(Alignment.CenterEnd).fillMaxHeight()) {
                ActionCell(ACTION_W, EditBg, "Edit", C.Text, { glideTo(0f) { edit() } }) {
                    Icon(Icons.Default.Edit, null, tint = C.Text, modifier = Modifier.size(20.dp))
                }
                ActionCell(ACTION_W, SnoozeBg, "Snooze", SnoozeFg, { glideTo(0f) { snooze() } }) {
                    ClockGlyph(SnoozeFg, Modifier.size(20.dp))
                }
                ActionCell(ACTION_W, FocusBg, "Focus", C.Accent, { glideTo(0f) { focus() } }) {
                    GlyphIcon(Glyph.TIMER, C.Accent, size = 20.dp)
                }
                ActionCell(ACTION_W, DeleteBg, "Delete", C.Danger, { glideTo(0f) { delete() } }) {
                    Icon(Icons.Default.Delete, null, tint = C.Danger, modifier = Modifier.size(20.dp))
                }
            }
        }

        Box(
            Modifier
                .offset { IntOffset(x.roundToInt(), 0) }
                .draggable(
                    enabled = !selecting,
                    state = drag,
                    orientation = Orientation.Horizontal,
                    onDragStarted = { job?.cancel() },
                    onDragStopped = { v ->
                        when {
                            // right: pull far enough or flick, and the task is done
                            x > 0f && ((v > FLING_PX_S && x > minFlingPx) || x > width * 0.4f) ->
                                glideTo(width) { complete(); x = 0f }
                            x > 0f -> glideTo(0f)
                            // left: open on the four boxes, or close again
                            x < 0f && (-x > openPx * 0.3f || v < -500f) -> glideTo(-openPx)
                            else -> glideTo(0f)
                        }
                    },
                ),
        ) {
            TimelineRow(
                task, today, is24, showDate, highlight, streak, divider = !last, project = project, steps = steps, stepList = stepList, onStep = onStep, selecting = selecting, selected = selected, onLongPress = onLongPress,
                onToggle = { if (x > 1f || x < -1f) glideTo(0f) else toggle() },
                onOpen = { if (x > 1f || x < -1f) glideTo(0f) else openNow() },
            )
        }
    }
}

@Composable
private fun TimelineRow(
    task: Task,
    today: LocalDate,
    is24: Boolean,
    showDate: Boolean,
    highlight: Boolean,
    streak: Int,
    divider: Boolean,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
    project: Pair<String, androidx.compose.ui.graphics.Color>? = null,
    steps: Pair<Int, Int>? = null,
    stepList: List<com.bobby.cadence.data.Subtask> = emptyList(),
    onStep: (com.bobby.cadence.data.Subtask) -> Unit = {},
    selecting: Boolean = false,
    selected: Boolean = false,
    onLongPress: (() -> Unit)? = null,
) {
    val date = task.date
    val time = task.time
    val overdue = !task.completed && date != null && (date < today || (date == today && time != null && time < LocalTime.now()))
    val overdueDay = overdue && date != null && date < today
    val rule = task.rule
    val lit = highlight && !task.completed && !overdue
    val labelColor = when {
        task.completed -> C.Faint
        overdue -> C.Danger
        lit -> C.Accent
        else -> C.Dim
    }
    val boxColor = when {
        task.priority > 0 -> priorityColor(task.priority)
        lit -> C.Accent
        else -> C.Faint
    }

    // the when sits at the far end of the row, next to the priority flag: a small date over a small time
    val dateLine: String? = when {
        date == null -> null
        showDate && (date != today || overdueDay) -> shortDate(date)
        else -> null
    }
    val timeLine: String? = time?.let { Fmt.time(it, is24) }
    val whenColor = when {
        task.completed -> C.Faint
        overdue -> C.Danger
        date == today && time != null -> C.Today
        else -> C.Dim
    }

    // tapping the circle: the check fills in and a line runs through the title, then the task moves to Completed
    var ticking by remember { mutableStateOf(false) }
    val strike = remember { androidx.compose.animation.core.Animatable(0f) }
    val tickScope = rememberCoroutineScope()
    LaunchedEffect(task.completed) { ticking = false; if (!task.completed) strike.snapTo(0f) }
    val struck = task.completed || ticking
    // keyed on completed: a bare remember would capture the first `task` and keep the line after an undo
    val completedNow = task.completed
    val timesStruck by remember(completedNow) { androidx.compose.runtime.derivedStateOf { completedNow || strike.value > 0.5f } }
    var titleLayout by remember { mutableStateOf<androidx.compose.ui.text.TextLayoutResult?>(null) }
    val titleLine = C.Faint

    // plain black: no tinted box for today or priority (also hides the swipe boxes underneath)
    Column(Modifier.fillMaxWidth().background(if (selected) C.AccentSoft else C.Bg)) {
    Row(
        Modifier.fillMaxWidth().defaultMinSize(minHeight = 56.dp).height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // round checkbox (tap to complete)
        Box(
            Modifier.width(48.dp).fillMaxHeight().tap(onClick = {
                if (selecting || task.completed || ticking) onToggle()
                else {
                    ticking = true
                    tickScope.launch {
                        strike.animateTo(1f, androidx.compose.animation.core.tween(190, easing = androidx.compose.animation.core.LinearOutSlowInEasing))
                        onToggle()
                    }
                }
            }).semantics { contentDescription = if (task.completed) "${task.title}, completed. Tap to reopen" else "Mark ${task.title} done" },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(23.dp)) {
                val stroke = 2.dp.toPx()
                if (struck) {
                    drawCircle(C.Accent)
                    drawPath(
                        androidx.compose.ui.graphics.Path().apply {
                            moveTo(size.width * 0.29f, size.height * 0.52f)
                            lineTo(size.width * 0.44f, size.height * 0.67f)
                            lineTo(size.width * 0.72f, size.height * 0.35f)
                        },
                        C.AccentOn, style = Stroke(2.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round),
                    )
                } else {
                    drawCircle(C.Ring, radius = size.minDimension / 2 - stroke / 2, style = Stroke(stroke))
                }
            }
        }

        // title and details
        Column(Modifier.weight(1f).tapHold(onLongPress, onOpen).padding(vertical = 8.dp)) {
            Text(
                task.title,
                color = if (struck) C.Faint else C.Text,
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.5.sp),
                textDecoration = if (task.completed) TextDecoration.LineThrough else null,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { titleLayout = it },
                modifier = if (ticking && !task.completed) Modifier.drawWithContent {
                    drawContent()
                    val l = titleLayout
                    if (l != null && l.lineCount > 0) {
                        val y = (l.getLineTop(0) + l.getLineBottom(0)) / 2f
                        drawLine(titleLine, Offset(0f, y), Offset(l.getLineRight(0) * strike.value, y), 1.6.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                    }
                } else Modifier,
            )
            val parts = ArrayList<Pair<String, androidx.compose.ui.graphics.Color>>()
            if (overdue && date != null) {
                val days = today.toEpochDay() - date.toEpochDay()
                parts += (if (days >= 1) "Overdue \u00B7 $days day" + (if (days > 1) "s" else "") else "Overdue") to C.Danger
            }
            if (project != null) parts += ("\u25CF " + project.first) to project.second
            if (steps != null && steps.second > 0) parts += "${steps.first}/${steps.second} steps" to (if (steps.first == steps.second) C.Done else C.Dim)
            task.durationMin?.let { parts += durText(it * 60) to C.Dim }
            if (rule != null) parts += ("\u21BB " + rule.describeShort()) to C.Dim
            if (!task.completed && streak >= 2) parts += "$streak in a row" to C.Accent
            if (!task.completed && task.notes.isNotBlank()) parts += task.notes.lineSequence().first() to C.Dim
            if (parts.isNotEmpty()) {
                val text = buildAnnotatedString {
                    parts.forEachIndexed { i, (t, col) ->
                        if (i > 0) withStyle(SpanStyle(color = C.Faint)) { append(" \u00B7 ") }
                        withStyle(SpanStyle(color = col)) { append(t) }
                    }
                }
                Text(text, style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp), maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 2.dp))
            }
            if (stepList.isNotEmpty() && !task.completed) {
                Column(Modifier.padding(top = 6.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    stepList.forEach { st ->
                        Row(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp)).clickable { onStep(st) }.padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                Modifier.size(16.dp).clip(CircleShape)
                                    .background(if (st.done) C.Done else Color.Transparent)
                                    .border(1.5.dp, if (st.done) C.Done else C.Faint, CircleShape),
                                contentAlignment = Alignment.Center,
                            ) { if (st.done) GlyphIcon(Glyph.CHECK_CIRCLE, C.AccentOn, size = 12.dp) }
                            Text(
                                st.title, color = if (st.done) C.Faint else C.Dim, style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
                                textDecoration = if (st.done) TextDecoration.LineThrough else null, maxLines = 2, overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // priority shown as a small flag, just left of the time
        if (task.priority > 0 && !task.completed) {
            Canvas(Modifier.padding(start = 8.dp).size(18.dp)) {
                val c = priorityColor(task.priority)
                val w = size.width
                val h = size.height
                drawLine(c, Offset(w * 0.28f, h * 0.14f), Offset(w * 0.28f, h * 0.88f), 2.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                drawPath(
                    androidx.compose.ui.graphics.Path().apply {
                        moveTo(w * 0.28f, h * 0.16f)
                        lineTo(w * 0.84f, h * 0.16f)
                        lineTo(w * 0.66f, h * 0.38f)
                        lineTo(w * 0.84f, h * 0.60f)
                        lineTo(w * 0.28f, h * 0.60f)
                        close()
                    },
                    c,
                )
            }
        }
        if (dateLine != null || timeLine != null) {
            Column(Modifier.padding(start = 8.dp), horizontalAlignment = Alignment.End) {
                if (dateLine != null) Text(dateLine, color = whenColor, style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp), maxLines = 1, textDecoration = if (timesStruck) TextDecoration.LineThrough else null)
                if (timeLine != null) Text(timeLine, color = whenColor, style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp), maxLines = 1, textDecoration = if (timesStruck) TextDecoration.LineThrough else null)
            }
        }
        Spacer(Modifier.width(14.dp))
    }
    if (divider) Box(Modifier.fillMaxWidth().padding(start = 48.dp).height(0.5.dp).background(C.Stroke))
    }
}

private fun shortDate(d: LocalDate): String =
    "${d.dayOfMonth} " + d.month.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.getDefault()) + ", " +
        d.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.getDefault())

@Composable
fun SectionHeader(section: Section, collapsed: Boolean, onToggle: (() -> Unit)?, action: Pair<String, () -> Unit>? = null, first: Boolean = false) {
    val color = when (section.tone) {
        Tone.DANGER -> C.Danger
        Tone.ACCENT -> C.Accent
        Tone.DIM -> C.Dim
        Tone.NORMAL -> C.Dim
    }
    val turn by androidx.compose.animation.core.animateFloatAsState(if (collapsed) -90f else 0f, androidx.compose.animation.core.tween(200), label = "chev")
    Column(Modifier.fillMaxWidth()) {
    // a short, inset separator between sections: it stops well before both screen edges
    if (!first) Box(Modifier.padding(horizontal = 6.dp, vertical = 10.dp).fillMaxWidth().height(1.dp).background(C.Stroke))
    Row(
        Modifier
            .fillMaxWidth()
            .let { if (onToggle != null) it.tap(onClick = onToggle) else it }
            .heightIn(min = 44.dp)
            .padding(start = 8.dp, top = if (first) 6.dp else 0.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            section.title,
            color = color,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 18.sp),
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (section.tasks.isNotEmpty()) {
            Text("  ${section.tasks.size}", color = C.Faint, style = MaterialTheme.typography.bodySmall.copy(fontSize = 14.sp))
        }
        Spacer(Modifier.weight(1f))
        if (action != null) {
            Text(
                action.first,
                color = C.Accent,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                maxLines = 1,
                modifier = Modifier.tap(onClick = action.second).padding(horizontal = 10.dp, vertical = 10.dp),
            )
        }
        if (onToggle != null) {
            Canvas(Modifier.padding(end = 10.dp).size(18.dp).graphicsLayer { rotationZ = turn }) {
                val p = androidx.compose.ui.graphics.Path().apply {
                    moveTo(size.width * 0.26f, size.height * 0.38f)
                    lineTo(size.width * 0.5f, size.height * 0.64f)
                    lineTo(size.width * 0.74f, size.height * 0.38f)
                }
                drawPath(p, C.Faint, style = Stroke(1.8.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
            }
        }
    }
    }
}

@Composable
fun EmptyState(title: String, hint: String, modifier: Modifier = Modifier) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier.size(64.dp).clip(RoundedCornerShape(22.dp)).background(C.SurfaceHi).border(1.dp, C.Stroke, RoundedCornerShape(22.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(Icons.Default.Check, null, tint = C.Accent, modifier = Modifier.size(28.dp))
        }
        Text(title, color = C.Text, style = MaterialTheme.typography.titleLarge)
        Text(hint, color = C.Dim, style = MaterialTheme.typography.bodyMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

@Composable
fun CollapsibleVisible(visible: Boolean, content: @Composable () -> Unit) {
    AnimatedVisibility(visible) { content() }
}

/** A small clock, drawn by hand because the icon set in use does not include one. */
@Composable
fun ClockGlyph(tint: androidx.compose.ui.graphics.Color, modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = 2.dp.toPx()
        val r = size.minDimension / 2 - w / 2
        drawCircle(tint, radius = r, style = Stroke(w, cap = androidx.compose.ui.graphics.StrokeCap.Round))
        val c = center
        drawLine(tint, c, Offset(c.x, c.y - r * 0.55f), w, androidx.compose.ui.graphics.StrokeCap.Round)
        drawLine(tint, c, Offset(c.x + r * 0.42f, c.y + r * 0.2f), w, androidx.compose.ui.graphics.StrokeCap.Round)
    }
}

/** One box of the swipe actions: icon over a one-line label, centred in a fixed-width tinted cell. */
@Composable
private fun ActionCell(
    width: androidx.compose.ui.unit.Dp,
    bg: Color,
    label: String,
    labelColor: Color,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
) {
    Box(
        Modifier.width(width).fillMaxHeight().background(bg).clipToBounds().tap(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(5.dp)) {
            icon()
            Text(label, color = labelColor, maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelMedium)
        }
    }
}
