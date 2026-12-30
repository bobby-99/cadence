package com.bobby.cadence.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.gestures.draggable
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.onSizeChanged
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bobby.cadence.data.Habit
import com.bobby.cadence.data.HabitLog
import com.bobby.cadence.data.HabitLogic
import com.bobby.cadence.data.HabitStats
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private fun timeText(min: Int, is24: Boolean): String =
    LocalTime.of((min / 60).coerceIn(0, 23), (min % 60).coerceIn(0, 59))
        .format(DateTimeFormatter.ofPattern(if (is24) "HH:mm" else "h:mm a"))

private fun streakUnit(h: Habit): String = when (h.schedule) {
    Habit.PER_WEEK -> "week"
    Habit.CUSTOM -> "${HabitLogic.periodDays(h)}-day block"
    else -> "day"
}

private fun streakWord(h: Habit, n: Int): String {
    val unit = streakUnit(h)
    return if (n == 1) "1 $unit" else "$n ${unit}s"
}

/** The Habits page: today at a glance, every habit with its streak, and a detail view per habit. */
@Composable
fun HabitsScreen(
    habits: List<Habit>,
    logs: List<HabitLog>,
    today: LocalDate,
    mondayFirst: Boolean,
    is24: Boolean,
    active: Boolean,
    openHabit: Long? = null,
    onOpenedHabit: () -> Unit = {},
    grid: Boolean,
    sort: Int,
    tapChecks: Boolean = true,
    oldestFirst: Boolean = false,
    onDetailChange: (Boolean) -> Unit = {},
    haptics: Boolean = true,
    onView: (Boolean, Int) -> Unit,
    onSave: (Habit) -> Unit,
    onSetCount: (Habit, LocalDate, Int) -> Unit,
    onBump: (Habit, LocalDate, Int) -> Unit,
    onDelete: (Habit) -> Unit,
    onArchive: (Habit, Boolean) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier,
) {
    val live = remember(habits) { habits.filter { !it.archived } }
    val shelved = remember(habits) { habits.filter { it.archived } }
    val byHabit = remember(logs, habits) { HabitLogic.effectiveByHabit(habits, logs) }
    var detailId by remember { mutableStateOf<Long?>(null) }
    var editing by remember { mutableStateOf<Habit?>(null) }
    var viewSheet by remember { mutableStateOf(false) }
    var choosing by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(openHabit) {
        if (openHabit != null) { detailId = openHabit; onOpenedHabit() }
    }
    val detail = habits.firstOrNull { it.id == detailId }
    if (detailId != null && detail == null) detailId = null
    BackHandler(enabled = active && detail != null) { detailId = null }
    androidx.compose.runtime.LaunchedEffect(detail != null) { onDetailChange(detail != null) }

    Column(modifier.fillMaxSize()) {
        if (detail == null) {
            PageTopRow("Habits") {
                if (live.size > 1 || shelved.isNotEmpty()) {
                    Box(
                        Modifier.height(44.dp).clip(CircleShape).background(C.Surface).tap { viewSheet = true }.padding(horizontal = 16.dp)
                            .semantics { contentDescription = "View and sort" },
                        contentAlignment = Alignment.Center,
                    ) { Text("View", color = C.Dim, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold) }
                    Spacer(Modifier.width(8.dp))
                }
                IconTap(Glyph.PLUS, "New habit", { choosing = true })
            }
            if (live.isEmpty()) {
                HabitsEmpty { choosing = true }
            } else {
                LoopHabitList(live, byHabit, today, mondayFirst, sort, onSetCount, onEdit = { editing = it }, tapChecks = tapChecks, oldestFirst = oldestFirst, haptics = haptics) { detailId = it.id }
            }
        } else {
            HabitDetail(
                detail, byHabit[detail.id] ?: emptyMap(), today, mondayFirst, is24,
                onBack = { detailId = null },
                onEdit = { editing = detail },
                onSetCount = onSetCount, onBump = onBump,
            )
        }
    }

    if (choosing) HabitKindDialog(
        onDismiss = { choosing = false },
        onPick = { kind ->
            choosing = false
            editing = Habit(name = "", position = habits.size, kind = kind, goal = if (kind == Habit.COUNT) 2 else 1)
        },
    )
    if (viewSheet) HabitViewSheet(
        grid, sort, onChange = onView, archived = shelved,
        onRestore = { onArchive(it, false) }, onOpen = { detailId = it.id; viewSheet = false },
    ) { viewSheet = false }
    editing?.let { h ->
        HabitSheet(
            initial = h, isNew = h.id == 0L, is24 = is24,
            onDismiss = { editing = null },
            onSave = { onSave(if (it.color == 0) it.copy(color = HabitColors.raw(it).toArgb()) else it); editing = null },
            onDelete = { onDelete(h); editing = null; if (detailId == h.id) detailId = null },
            onArchive = { onArchive(h, !h.archived); editing = null; if (detailId == h.id) detailId = null },
        )
    }
}

@Composable
private fun HabitsEmpty(onAdd: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 32.dp),
        verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        GlyphIcon(Glyph.REPEAT, C.Accent, size = 40.dp)
        Spacer(Modifier.height(14.dp))
        Text("No habits yet", color = C.Text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(
            "Small things you want to do again and again, like drinking water or reading. Tick them off each day and watch the streak grow.",
            color = C.Dim, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(18.dp))
        Box(Modifier.clip(CircleShape).accentFill(CircleShape).tap(onClick = onAdd).padding(horizontal = 22.dp, vertical = 12.dp)) {
            Text("Add a habit", color = C.AccentOn, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun HabitList(
    habits: List<Habit>,
    byHabit: Map<Long, Map<Long, Int>>,
    today: LocalDate,
    mondayFirst: Boolean,
    grid: Boolean,
    sort: Int,
    onSetCount: (Habit, LocalDate, Int) -> Unit,
    onBump: (Habit, LocalDate, Int) -> Unit,
    onEdit: (Habit) -> Unit,
    onOpen: (Habit) -> Unit,
) {
    val ordered = remember(habits, byHabit, today, sort, mondayFirst) {
        when (sort) {
            1 -> habits.sortedBy { it.name.lowercase() }
            2 -> habits.sortedByDescending { HabitStats.scoreNow(it, byHabit[it.id] ?: emptyMap(), today) }
            3 -> habits.sortedByDescending { HabitLogic.streak(it, byHabit[it.id] ?: emptyMap(), today, mondayFirst) }
            else -> habits
        }
    }
    var dayDialog by remember { mutableStateOf<Pair<Habit, LocalDate>?>(null) }
    dayDialog?.let { (dh, dd) ->
        val cur = habits.firstOrNull { it.id == dh.id }
        if (cur == null) dayDialog = null
        else HabitDayDialog(cur, dd, today, byHabit[cur.id] ?: emptyMap(), onSetCount) { dayDialog = null }
    }
    val due = habits.filter { HabitLogic.dueToday(it, byHabit[it.id] ?: emptyMap(), today, mondayFirst) }
    val done = due.count { HabitLogic.doneOn(it, byHabit[it.id] ?: emptyMap(), today) }
    Column(
        Modifier.fillMaxSize().fadeVerticalScroll().padding(horizontal = PageSide),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // today at a glance
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(C.Card).padding(18.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            val frac = if (due.isEmpty()) 0f else done.toFloat() / due.size
            Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val w = 7.dp.toPx()
                    val tl = Offset(w / 2, w / 2)
                    val sz = Size(size.width - w, size.height - w)
                    drawArc(C.Track, 0f, 360f, false, topLeft = tl, size = sz, style = Stroke(w))
                    if (frac > 0f) drawArc(C.Done, -90f, 360f * frac, false, topLeft = tl, size = sz, style = Stroke(w, cap = StrokeCap.Round))
                }
                Text("${(frac * 100).toInt()}%", color = C.Text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
            Column(Modifier.weight(1f)) {
                Text(
                    if (due.isEmpty()) "Nothing due today" else if (done == due.size) "All done today" else "$done of ${due.size} done today",
                    color = C.Text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                )
                Text(
                    if (due.isEmpty()) "Enjoy the rest" else if (done == due.size) "Nice work, see you tomorrow" else "${due.size - done} to go",
                    color = C.Dim, style = MaterialTheme.typography.bodyMedium,
                )
            }
        }

        // the week
        val start = HabitLogic.weekStart(today, mondayFirst)
        Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(C.Card).padding(vertical = 12.dp, horizontal = 8.dp)) {
            for (i in 0L..6L) {
                val d = start.plusDays(i)
                val planned = habits.filter { HabitLogic.scheduledOn(it, d) && !d.isBefore(java.time.Instant.ofEpochMilli(it.createdAt).atZone(java.time.ZoneId.systemDefault()).toLocalDate()) }
                val n = planned.count { HabitLogic.doneOn(it, byHabit[it.id] ?: emptyMap(), d) }
                val all = planned.isNotEmpty() && n == planned.size
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        d.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                        color = C.Faint, style = MaterialTheme.typography.labelSmall,
                    )
                    Box(
                        Modifier.size(30.dp).clip(CircleShape)
                            .background(if (all) C.Done else if (d == today) C.AccentSoft else Color.Transparent)
                            .border(1.dp, if (!all && n > 0) C.Done else if (d == today && !all) C.AccentLine else Color.Transparent, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            "${d.dayOfMonth}",
                            color = if (all) C.AccentOn else if (d == today) C.Accent else if (d.isAfter(today)) C.Faint else C.Dim,
                            style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }

        // every habit
        if (grid) {
            HabitGrid(ordered, byHabit, today, onSetCount, onOpen, onLongDay = { h, d -> dayDialog = h to d })
        } else Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(C.Group)) {
            ordered.forEachIndexed { i, h ->
                if (i > 0) Box(Modifier.fillMaxWidth().padding(start = 66.dp).height(1.dp).background(C.Divider))
                HabitRow(h, byHabit[h.id] ?: emptyMap(), today, mondayFirst, onSetCount, onEdit, onOpen)
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun HabitRow(
    h: Habit,
    logs: Map<Long, Int>,
    today: LocalDate,
    mondayFirst: Boolean,
    onSetCount: (Habit, LocalDate, Int) -> Unit,
    onEdit: (Habit) -> Unit,
    onOpen: (Habit) -> Unit,
) {
    val count = (logs[today.toEpochDay()] ?: 0).coerceAtLeast(0)
    val done = HabitLogic.isDone(h, count)
    val streak = HabitLogic.streak(h, logs, today, mondayFirst)
    val offToday = !HabitLogic.dueToday(h, logs, today, mondayFirst) && !done
    // swipe right: done for today (a counting habit jumps to its goal; swiping a finished one clears the day). Swipe left: edit.
    HabitSwipe(
        startLabel = if (done) "Undo" else if (h.kind == Habit.COUNT) "Complete" else "Done",
        onStart = { if (done) onSetCount(h, today, 0) else onSetCount(h, today, HabitLogic.goalOf(h)) },
        endLabel = "Edit", onEnd = { onEdit(h) },
    ) {
    Row(
        Modifier.fillMaxWidth().background(C.Group).tap { onOpen(h) }.padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        HabitIcon(h, done, 40.dp)
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                h.name, color = if (offToday) C.Dim else C.Text, style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(
                buildString {
                    append(HabitLogic.describe(h))
                    if (h.kind == Habit.COUNT) append("  ·  $count of ${HabitLogic.goalOf(h)}${if (h.unit.isBlank()) "" else " " + h.unit} today")
                    if (offToday) append("  ·  rest day")
                },
                color = C.Faint, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 2.dp)) {
                for (k in 6L downTo 0L) {
                    val c = logs[today.minusDays(k).toEpochDay()] ?: 0
                    val lv = HabitLogic.level(h, c)
                    Box(Modifier.size(8.dp).clip(CircleShape).background(habitLevelColor(lv)))
                }
            }
        }
        val score = remember(h, logs, today) { HabitStats.scoreNow(h, logs, today) }
        if (score > 0.0) {
            Column(horizontalAlignment = Alignment.End) {
                Text("${(score * 100).roundToInt()}%", color = C.Accent, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                Text("score", color = C.Faint, style = MaterialTheme.typography.labelSmall)
            }
        }
        if (streak > 0) {
            Column(horizontalAlignment = Alignment.End) {
                Text("$streak", color = C.Text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                Text(if (h.schedule == Habit.PER_WEEK) "weeks" else if (h.schedule == Habit.CUSTOM) "blocks" else "days", color = C.Faint, style = MaterialTheme.typography.labelSmall)
            }
        }
        if (h.kind == Habit.COUNT) CountStepper(count, HabitLogic.goalOf(h), done,
            onMinus = { onSetCount(h, today, (count - 1).coerceAtLeast(0)) },
            onPlus = { onSetCount(h, today, count + 1) })
        else DoneButton(h, count, done, 48.dp) {
            // tap checks the day; tapping a finished habit clears it again
            if (done) onSetCount(h, today, 0) else onSetCount(h, today, 1)
        }
    }
    }
}

/** Counting habits get a different control from check-off ones: a pill with minus, "3/8" and plus. */
@Composable
private fun CountStepper(count: Int, goal: Int, done: Boolean, onMinus: () -> Unit, onPlus: () -> Unit) {
    Row(
        Modifier.height(48.dp).clip(CircleShape).background(if (done) C.Done.copy(alpha = 0.22f) else C.SurfaceTop),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(48.dp).clip(CircleShape).tap(onClick = onMinus).semantics { contentDescription = "Decrease" }, contentAlignment = Alignment.Center) {
            Text("\u2212", color = if (count > 0) C.Text else C.Faint, style = MaterialTheme.typography.titleMedium)
        }
        Text("$count/$goal", color = if (done) C.Done else C.Text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, maxLines = 1)
        Box(Modifier.size(48.dp).clip(CircleShape).tap(onClick = onPlus).semantics { contentDescription = "Increase" }, contentAlignment = Alignment.Center) {
            Text("+", color = C.Accent, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}

/** The emoji (or first letter) at the left of a habit row. */
@Composable
private fun HabitIcon(h: Habit, done: Boolean, size: androidx.compose.ui.unit.Dp) {
    Box(
        Modifier.size(size).clip(CircleShape).background(if (done) C.Done.copy(alpha = 0.22f) else C.SurfaceTop),
        contentAlignment = Alignment.Center,
    ) {
        if (HabitGlyphs.isGlyph(h.icon)) HabitGlyph(h.icon, HabitColors.legible(HabitColors.raw(h), C.SurfaceTop), size * 0.55f)
        else if (h.icon.isNotBlank()) Text(h.icon, fontSize = (size.value * 0.5f).sp)
        else Text(h.name.trim().take(1).uppercase(), color = C.Dim, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    }
}

/** Swipe a row right for the first action, left for the second; the row springs back either way. */
@Composable
private fun HabitSwipe(
    startLabel: String, onStart: () -> Unit, endLabel: String, onEnd: () -> Unit,
    content: @Composable () -> Unit,
) {
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val off = remember { androidx.compose.animation.core.Animatable(0f) }
    var w by remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
    val drag = androidx.compose.foundation.gestures.rememberDraggableState { d ->
        scope.launch { off.snapTo((off.value + d).coerceIn(-w * 0.5f, w * 0.5f)) }
    }
    val trigger = w * 0.28f
    Box(Modifier.fillMaxWidth().onSizeChanged { w = it.width.toFloat().coerceAtLeast(1f) }) {
        val x = off.value
        if (x != 0f) Box(
            Modifier.matchParentSize().background(if (x > 0) C.Done else C.Accent).padding(horizontal = 22.dp),
            contentAlignment = if (x > 0) Alignment.CenterStart else Alignment.CenterEnd,
        ) {
            Text(
                if (x > 0) startLabel else endLabel, color = C.AccentOn, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
                modifier = Modifier.alpha((kotlin.math.abs(x) / trigger).coerceIn(0.3f, 1f)),
            )
        }
        Box(
            Modifier.offset { androidx.compose.ui.unit.IntOffset(off.value.roundToInt(), 0) }
                .draggable(
                    drag, androidx.compose.foundation.gestures.Orientation.Horizontal,
                    onDragStopped = {
                        val v = off.value
                        if (v > trigger) onStart() else if (v < -trigger) onEnd()
                        off.animateTo(0f, androidx.compose.animation.core.spring(stiffness = 500f))
                    },
                ),
        ) { content() }
    }
}

private val HABIT_ICONS = listOf(
    "\uD83D\uDCA7", "\uD83C\uDFC3", "\uD83E\uDDD8", "\uD83D\uDCDA", "\uD83D\uDCAA", "\uD83E\uDD57", "\uD83D\uDE34", "\uD83D\uDEB4",
    "\uD83C\uDFCA", "\uD83D\uDEB6", "\uD83E\uDDE0", "\u270D\uFE0F", "\uD83C\uDFB8", "\uD83C\uDFA8", "\uD83D\uDCBB", "\uD83E\uDDF9",
    "\uD83E\uDEA5", "\uD83D\uDC8A", "\u2600\uFE0F", "\uD83C\uDF19", "\uD83C\uDF4E", "\u2615", "\uD83D\uDEAD", "\uD83D\uDE4F",
    "\uD83D\uDCF5", "\uD83D\uDCB0", "\uD83C\uDF31", "\uD83D\uDC15", "\uD83E\uDDFA", "\uD83D\uDCDD", "\uD83C\uDFAF", "\u2764\uFE0F",
    "\uD83D\uDECF\uFE0F", "\uD83D\uDEBF", "\uD83E\uDD64", "\uD83E\uDD66", "\uD83D\uDCD6", "\uD83C\uDFA7", "\uD83D\uDCC5", "\uD83E\uDDF4",
)

private fun habitLevelColor(level: Int): Color = when (level) {
    0 -> C.SurfaceTop
    1 -> C.Done.copy(alpha = 0.35f)
    2 -> C.Done.copy(alpha = 0.65f)
    else -> C.Done
}

/** Round button: a tick for a check-off habit, "2/8" for a counting one. */
@Composable
private fun DoneButton(h: Habit, count: Int, done: Boolean, size: androidx.compose.ui.unit.Dp, onClick: () -> Unit) {
    Box(
        Modifier.size(size).clip(CircleShape)
            .background(if (done) C.Done else C.SurfaceTop)
            .tap(onClick = onClick)
            .semantics { contentDescription = if (done) "${h.name}, done. Tap to undo" else "Mark ${h.name} done" },
        contentAlignment = Alignment.Center,
    ) {
        if (!done) {
            // not done: an empty ring (with the count so far for a counting habit), never a tick
            Box(Modifier.fillMaxSize().border(2.dp, C.Faint.copy(alpha = 0.55f), CircleShape), contentAlignment = Alignment.Center) {
                if (h.kind == Habit.COUNT && count > 0) Text("$count", color = C.Text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
        } else {
            Canvas(Modifier.size(size * 0.5f)) {
                val s = this.size.minDimension
                val col = C.AccentOn
                val sw = 2.6.dp.toPx()
                drawLine(col, Offset(s * 0.12f, s * 0.54f), Offset(s * 0.40f, s * 0.80f), sw, StrokeCap.Round)
                drawLine(col, Offset(s * 0.40f, s * 0.80f), Offset(s * 0.90f, s * 0.20f), sw, StrokeCap.Round)
            }
        }
    }
}

@Composable
private fun HabitDetail(
    h: Habit,
    logs: Map<Long, Int>,
    today: LocalDate,
    mondayFirst: Boolean,
    is24: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onSetCount: (Habit, LocalDate, Int) -> Unit,
    onBump: (Habit, LocalDate, Int) -> Unit,
) {
    val count = (logs[today.toEpochDay()] ?: 0).coerceAtLeast(0)
    var editDay by remember { mutableStateOf<LocalDate?>(null) }
    editDay?.let { d -> HabitDayDialog(h, d, today, logs, onSetCount) { editDay = null } }
    val skippedToday = HabitLogic.isSkipped(logs, today)
    val done = HabitLogic.isDone(h, count)
    val streak = HabitLogic.streak(h, logs, today, mondayFirst)
    val best = HabitLogic.best(h, logs, today, mondayFirst)
    val total = HabitLogic.total(h, logs)
    val rate = HabitLogic.rate30(h, logs, today)

    val tint = HabitColors.raw(h)
    val onTint = Contrast.readableOn(tint)
    val legibleTint = HabitColors.legible(tint, C.Card)
    // coloured header band: back, name, edit
    Row(
        Modifier.fillMaxWidth().background(tint).padding(start = PageSide, end = PageSide, top = PageTop, bottom = 12.dp).height(ControlSize),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(44.dp).clip(CircleShape).tap { onBack() }.semantics { contentDescription = "Back" }, contentAlignment = Alignment.Center) {
            Text("\u2190", color = onTint, fontSize = 24.sp)
        }
        Text(
            h.name, color = onTint, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1,
            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(horizontal = 6.dp),
        )
        Box(
            Modifier.height(44.dp).clip(CircleShape).tap { onEdit() }.padding(horizontal = 14.dp).semantics { contentDescription = "Edit habit" },
            contentAlignment = Alignment.Center,
        ) { Text("Edit", color = onTint, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold) }
    }
    Column(
        Modifier.fillMaxSize().fadeVerticalScroll().padding(horizontal = PageSide).padding(top = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // what it is: schedule, goal, reminder
        Text(
            buildString {
                append(HabitLogic.describe(h))
                if (h.kind == Habit.COUNT) append(" \u00B7 goal ${HabitLogic.goalOf(h)}${if (h.unit.isBlank()) "" else " " + h.unit}")
                append(" \u00B7 ")
                append(if (h.reminderMin < 0) "no reminder" else "reminder " + timeText(h.reminderMin, is24) + (if (h.everyMin > 0) ", every " + everyText(h.everyMin) else ""))
                if (h.showOnTasks) append(" \u00B7 on Tasks page")
            },
            color = C.Dim, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 6.dp),
        )
        if (h.question.isNotBlank()) Text(h.question, color = C.Text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(horizontal = 6.dp))
        if (h.notes.isNotBlank()) Text(h.notes, color = C.Dim, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HabitStat("Streak", streakWord(h, streak), Modifier.weight(1f))
            HabitStat("Best", streakWord(h, best), Modifier.weight(1f))
            HabitStat("Last 30 days", "$rate%", Modifier.weight(1f))
        }

        // the big button, in the habit's colour
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (h.kind == Habit.COUNT && count > 0) {
                Box(
                    Modifier.size(52.dp).clip(CircleShape).background(C.Surface).tap { onBump(h, today, -1) },
                    contentAlignment = Alignment.Center,
                ) { Text("\u22121", color = C.Dim, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            }
            Box(
                Modifier.weight(1f).height(52.dp).clip(CircleShape)
                    .background(if (done) C.Surface else tint)
                    .tap {
                        if (h.kind == Habit.COUNT) onBump(h, today, 1)
                        else onSetCount(h, today, if (done) 0 else 1)
                    },
                contentAlignment = Alignment.Center,
            ) {
                val label = when {
                    h.kind == Habit.COUNT -> "Add 1   \u00B7   $count of ${HabitLogic.goalOf(h)}"
                    done -> "Done today. Tap to undo"
                    else -> "Done for today"
                }
                Text(label, color = if (done && h.kind != Habit.COUNT) C.Dim else onTint, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
        }
        if (!done) {
            Text(
                if (skippedToday) "Skipped today. Tap to undo" else "Skip today",
                color = C.Dim, style = MaterialTheme.typography.bodyMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.fillMaxWidth().clip(CircleShape).tap { onSetCount(h, today, if (skippedToday) 0 else HabitLogic.SKIPPED) }.padding(vertical = 8.dp),
            )
        }

        HabitOverview(remember(h, logs, today) { HabitStats.overview(h, logs, today) }, legibleTint)
        HabitScoreChart(h, logs, today, mondayFirst, legibleTint)
        HabitHistoryBars(h, logs, today, mondayFirst, legibleTint)
        HabitCalendar(h, logs, today, mondayFirst, tint) { editDay = it }
        HabitBestStreaks(h, logs, today, mondayFirst, legibleTint)
        HabitFrequency(h, logs, today, mondayFirst, legibleTint)

        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun HabitStat(label: String, value: String, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(20.dp)).background(C.Card).padding(vertical = 14.dp, horizontal = 12.dp)) {
        Text(value, color = C.Text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        Text(label, color = C.Faint, style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}

@Composable
private fun HabitInfo(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = C.Text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Text(value, color = C.Dim, style = MaterialTheme.typography.bodyMedium)
    }
}

/** The sheet that makes or changes a habit. */
@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun HabitSheet(
    initial: Habit,
    isNew: Boolean,
    is24: Boolean,
    onDismiss: () -> Unit,
    onSave: (Habit) -> Unit,
    onDelete: () -> Unit,
    onArchive: () -> Unit = {},
) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var h by remember { mutableStateOf(initial) }
    var pickTime by remember { mutableStateOf(false) }
    var pickUntil by remember { mutableStateOf(false) }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheet,
        containerColor = C.Surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(Modifier.padding(top = 12.dp, bottom = 4.dp).size(width = 36.dp, height = 4.dp).clip(CircleShape).background(C.SurfaceTop))
        },
    ) {
        Column(
            Modifier.fillMaxWidth().imePadding().navigationBarsPadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Text(if (isNew) "New habit" else "Edit habit", color = C.Text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)

            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.SurfaceHi).padding(horizontal = 16.dp, vertical = 14.dp)) {
                BasicTextField(
                    value = h.name,
                    onValueChange = { h = h.copy(name = it.take(60)) },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleMedium.copy(color = C.Text),
                    cursorBrush = SolidColor(C.Accent),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    decorationBox = { inner ->
                        if (h.name.isEmpty()) Text("Name, like Drink water", color = C.Faint, style = MaterialTheme.typography.titleMedium)
                        inner()
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            HabitLabel("Colour") {
                androidx.compose.foundation.layout.FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    val current = HabitColors.raw(h).toArgb()
                    HabitColors.palette.forEach { argb ->
                        Box(
                            Modifier.size(36.dp).clip(CircleShape).background(Color(argb)).tap { h = h.copy(color = argb) }
                                .then(if (argb == current) Modifier.border(3.dp, C.Text, CircleShape) else Modifier)
                                .semantics { contentDescription = if (argb == current) "Colour, selected" else "Colour" },
                        )
                    }
                }
            }

            HabitLabel("Question") {
                HabitTextBox(h.question, if (h.kind == Habit.COUNT) "e.g. How many glasses did you drink today?" else "e.g. Did you exercise today?") { h = h.copy(question = it.take(120)) }
            }

            HabitLabel("Icon") {
                var openIcons by remember { mutableStateOf(false) }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.clip(CircleShape).tap { openIcons = !openIcons }) { HabitIcon(h, false, 48.dp) }
                        Text(if (openIcons) "Pick one" else "Tap to choose", color = C.Dim, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        if (h.icon.isNotBlank()) Text("None", color = C.Dim, style = MaterialTheme.typography.labelLarge, modifier = Modifier.clip(CircleShape).tap { h = h.copy(icon = "") }.padding(8.dp))
                    }
                    val suggested = remember(h.name) { HabitIcons.suggest(h.name) }
                    if (!openIcons && suggested.isNotEmpty()) Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        suggested.forEach { e ->
                            Box(
                                Modifier.size(44.dp).clip(CircleShape).background(if (h.icon == e) C.AccentSoft else C.SurfaceHi).tap { h = h.copy(icon = e) },
                                contentAlignment = Alignment.Center,
                            ) { if (HabitGlyphs.isGlyph(e)) HabitGlyph(e, if (h.icon == e) C.Accent else C.Dim, 24.dp) else Text(e, fontSize = 22.sp) }
                        }
                    }
                    if (openIcons) {
                        Text("Habits", color = C.Faint, style = MaterialTheme.typography.labelSmall)
                        GlyphGrid(HabitGlyphs.habit, h.icon) { h = h.copy(icon = it); openIcons = false }
                        Text("Shapes and symbols", color = C.Faint, style = MaterialTheme.typography.labelSmall)
                        GlyphGrid(HabitGlyphs.shapes, h.icon) { h = h.copy(icon = it); openIcons = false }
                    }
                }
            }

            if (!isNew) HabitLabel("Type") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("Check off", selected = h.kind == Habit.CHECK, onClick = { h = h.copy(kind = Habit.CHECK, goal = 1, atMost = false) })
                    Pill("Count per day", selected = h.kind == Habit.COUNT, onClick = { h = h.copy(kind = Habit.COUNT, goal = h.goal.coerceAtLeast(2)) })
                }
            }
            if (h.kind == Habit.COUNT) {
                HabitLabel("Target") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Pill("At least", selected = !h.atMost, onClick = { h = h.copy(atMost = false) })
                        Pill("At most", selected = h.atMost, onClick = { h = h.copy(atMost = true) })
                    }
                }
                if (h.atMost) Text("A day is good while the count stays at or under the goal, so a day with nothing logged counts as good.", color = C.Faint, style = MaterialTheme.typography.bodySmall)
                HabitLabel(if (h.atMost) "Daily limit" else "Daily goal") {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        HabitStep(h.goal, 1, 999) { h = h.copy(goal = it) }
                        Box(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).background(C.SurfaceHi).padding(horizontal = 16.dp, vertical = 12.dp)) {
                            BasicTextField(
                                value = h.unit,
                                onValueChange = { h = h.copy(unit = it.take(20)) },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = C.Text),
                                cursorBrush = SolidColor(C.Accent),
                                decorationBox = { inner ->
                                    if (h.unit.isEmpty()) Text("unit, like glasses", color = C.Faint, style = MaterialTheme.typography.bodyLarge)
                                    inner()
                                },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            if (h.kind == Habit.COUNT) androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                HabitIcons.UNITS.forEach { u -> Pill(u, selected = h.unit.equals(u, true), onClick = { h = h.copy(unit = u) }) }
            }

            HabitLabel("Repeat") {
                androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    // the days field holds the day bits for "some days" and the length of the block for "x times in y days", so it is reset when the kind changes
                    fun pick(schedule: Int) {
                        if (h.schedule == schedule) return
                        h = when (schedule) {
                            Habit.CUSTOM -> h.copy(schedule = schedule, days = 3, perWeek = h.perWeek.coerceIn(1, 2))
                            else -> h.copy(schedule = schedule, days = if (h.schedule == Habit.CUSTOM) Habit.ALL_DAYS else h.days)
                        }
                    }
                    Pill("Every day", selected = h.schedule == Habit.DAILY, onClick = { pick(Habit.DAILY) })
                    Pill("Some days", selected = h.schedule == Habit.SOME_DAYS, onClick = { pick(Habit.SOME_DAYS) })
                    Pill("Per week", selected = h.schedule == Habit.PER_WEEK, onClick = { pick(Habit.PER_WEEK) })
                    Pill("Custom", selected = h.schedule == Habit.CUSTOM, onClick = { pick(Habit.CUSTOM) })
                }
            }
            if (h.schedule == Habit.SOME_DAYS) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    for (i in 0..6) {
                        val on = (h.days shr i) and 1 == 1
                        Box(
                            Modifier.size(40.dp).clip(CircleShape).background(if (on) C.AccentSoft else C.SurfaceHi)
                                .border(1.dp, if (on) C.AccentLine else C.Stroke, CircleShape)
                                .tap {
                                    val next = h.days xor (1 shl i)
                                    if (next and 127 != 0) h = h.copy(days = next and 127)
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                java.time.DayOfWeek.of(i + 1).getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                                color = if (on) C.Accent else C.Dim, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
            if (h.schedule == Habit.PER_WEEK) {
                HabitLabel("Days a week") {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        HabitStep(h.perWeek, 1, 7) { h = h.copy(perWeek = it) }
                        Text("Any days you like. Your streak keeps going through the off days.", color = C.Faint, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                    }
                }
            }

            if (h.schedule == Habit.CUSTOM) {
                HabitLabel("Times") {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        HabitStep(HabitLogic.goalPerBlock(h), 1, HabitLogic.periodDays(h)) { h = h.copy(perWeek = it) }
                        Text("in", color = C.Dim, style = MaterialTheme.typography.bodyMedium)
                        HabitStep(HabitLogic.periodDays(h), 2, 60) { y -> h = h.copy(days = y, perWeek = h.perWeek.coerceIn(1, y)) }
                        Text("days", color = C.Dim, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Text(
                    HabitLogic.describe(h) + ". Days are counted in blocks from the day you start, and your streak counts blocks that reached the goal.",
                    color = C.Faint, style = MaterialTheme.typography.bodySmall,
                )
            }

            HabitSwitchRow("Remind me", h.reminderMin >= 0) { on -> h = h.copy(reminderMin = if (on) (if (h.reminderMin >= 0) h.reminderMin else 20 * 60) else -1) }
            if (h.reminderMin >= 0) {
                HabitLabel(if (h.everyMin > 0) "First reminder at" else "Reminder at") {
                    Box(Modifier.clip(CircleShape).background(C.SurfaceHi).tap { pickTime = true }.padding(horizontal = 18.dp, vertical = 10.dp)) {
                        Text(timeText(h.reminderMin, is24), color = C.Accent, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    }
                }
                HabitSwitchRow("Repeat through the day", h.everyMin > 0) { on ->
                    // from a late first reminder there would be hardly any rings; start in the morning instead
                    val wide = maxOf(h.untilMin, h.reminderMin) - h.reminderMin >= 4 * 60
                    h = h.copy(everyMin = if (on) 120 else 0, reminderMin = if (on && !wide) 9 * 60 else h.reminderMin, untilMin = if (on && !wide) 21 * 60 else h.untilMin)
                }
                if (h.everyMin > 0) {
                    HabitLabel("Every") {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            HabitEveryStep(h.everyMin) { h = h.copy(everyMin = it) }
                            Box(Modifier.clip(CircleShape).background(C.SurfaceHi).tap { pickUntil = true }.padding(horizontal = 16.dp, vertical = 10.dp)) {
                                Text("until " + timeText(maxOf(h.untilMin, h.reminderMin), is24), color = C.Accent, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                // spell out exactly when it rings, so there is no guessing
                val times = HabitLogic.reminderTimes(h)
                val shown = if (times.size <= 7) times.joinToString(", ") { timeText(it, is24) }
                else times.take(5).joinToString(", ") { timeText(it, is24) } + " \u2026 " + timeText(times.last(), is24)
                val next = HabitLogic.nextReminder(h, System.currentTimeMillis())?.let {
                    val at = java.time.Instant.ofEpochMilli(it).atZone(java.time.ZoneId.systemDefault())
                    val t = timeText(at.hour * 60 + at.minute, is24)
                    if (at.toLocalDate() == LocalDate.now()) "today at $t" else if (at.toLocalDate() == LocalDate.now().plusDays(1)) "tomorrow at $t" else at.format(DateTimeFormatter.ofPattern("EEE")) + " at $t"
                }
                Text(
                    "Rings at $shown." +
                        (if (next != null) " Next: $next." else "") +
                        (if (h.everyMin > 0) " It stops for the day once the habit is done." else ""),
                    color = C.Faint, style = MaterialTheme.typography.bodySmall,
                )
            }
            HabitSwitchRow("Show on Tasks page", h.showOnTasks) { h = h.copy(showOnTasks = it) }

            val ok = h.name.isNotBlank()
            Box(
                Modifier.fillMaxWidth().height(54.dp).clip(CircleShape)
                    .then(if (ok) Modifier.accentFill(CircleShape) else Modifier.background(C.SurfaceHi))
                    .tap(enabled = ok) { onSave(h.copy(name = h.name.trim(), unit = h.unit.trim())) },
                contentAlignment = Alignment.Center,
            ) {
                Text("Save", color = if (ok) C.AccentOn else C.Faint, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            if (!isNew) {
                Box(Modifier.fillMaxWidth().height(48.dp).clip(CircleShape).tap(onClick = onArchive), contentAlignment = Alignment.Center) {
                    Text(if (initial.archived) "Bring back" else "Archive habit", color = C.Dim, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                }
                Box(Modifier.fillMaxWidth().height(48.dp).clip(CircleShape).tap(onClick = onDelete), contentAlignment = Alignment.Center) {
                    Text("Delete habit", color = C.High, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                }
            }
            HabitLabel("Notes") {
                HabitTextBox(h.notes, "Optional", singleLine = false) { h = h.copy(notes = it.take(500)) }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
    if (pickUntil) {
        val u = maxOf(h.untilMin, h.reminderMin)
        TimePickDialog(
            initial = LocalTime.of((u / 60).coerceIn(0, 23), (u % 60).coerceIn(0, 59)),
            is24 = is24, onDismiss = { pickUntil = false },
            onPick = { h = h.copy(untilMin = it.hour * 60 + it.minute) },
        )
    }
    if (pickTime) {
        TimePickDialog(
            initial = LocalTime.of((h.reminderMin / 60).coerceIn(0, 23), (h.reminderMin % 60).coerceIn(0, 59)),
            is24 = is24, onDismiss = { pickTime = false },
            onPick = { h = h.copy(reminderMin = it.hour * 60 + it.minute) },
        )
    }
}

@Composable
private fun HabitLabel(text: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(text.uppercase(), color = C.Faint, style = MaterialTheme.typography.labelSmall)
        content()
    }
}

@Composable
private fun HabitSwitchRow(text: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(text, color = C.Text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        CadenceSwitch(checked, onChange)
    }
}

private val EVERY_STEPS = listOf(30, 45, 60, 90, 120, 150, 180, 240, 300, 360)

private fun everyText(min: Int): String = when {
    min < 60 -> "$min min"
    min % 60 == 0 -> "${min / 60} h"
    else -> "${min / 60} h ${min % 60} min"
}

/** Steps the repeat gap through 30 min, 45 min, 1 h, 1 h 30 min, 2 h ... */
@Composable
private fun HabitEveryStep(value: Int, onChange: (Int) -> Unit) {
    val i = EVERY_STEPS.indexOfFirst { it >= value }.let { if (it < 0) EVERY_STEPS.lastIndex else it }
    Row(Modifier.clip(CircleShape).background(C.SurfaceHi), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(44.dp).tap(enabled = i > 0) { onChange(EVERY_STEPS[i - 1]) }, contentAlignment = Alignment.Center) {
            Text("−", color = if (i > 0) C.Text else C.Faint, style = MaterialTheme.typography.titleLarge)
        }
        Text(everyText(EVERY_STEPS[i]), color = C.Text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.width(88.dp), textAlign = TextAlign.Center)
        Box(Modifier.size(44.dp).tap(enabled = i < EVERY_STEPS.lastIndex) { onChange(EVERY_STEPS[i + 1]) }, contentAlignment = Alignment.Center) {
            Text("+", color = if (i < EVERY_STEPS.lastIndex) C.Text else C.Faint, style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
private fun HabitStep(value: Int, min: Int, max: Int, onChange: (Int) -> Unit) {
    Row(
        Modifier.clip(CircleShape).background(C.SurfaceHi),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(44.dp).tap(enabled = value > min) { onChange(value - 1) }, contentAlignment = Alignment.Center) {
            Text("−", color = if (value > min) C.Text else C.Faint, style = MaterialTheme.typography.titleLarge)
        }
        Text("$value", color = C.Text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.width(32.dp), textAlign = TextAlign.Center)
        Box(Modifier.size(44.dp).tap(enabled = value < max) { onChange(value + 1) }, contentAlignment = Alignment.Center) {
            Text("+", color = if (value < max) C.Text else C.Faint, style = MaterialTheme.typography.titleLarge)
        }
    }
}

/** On the Tasks page: the habits that are switched on to show here, still to do today. Tap the circle to tick, tap the card to open Habits. */
@Composable
fun HabitStrip(
    habits: List<Habit>,
    logs: List<HabitLog>,
    today: LocalDate,
    mondayFirst: Boolean,
    onSetCount: (Habit, LocalDate, Int) -> Unit,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val byHabit = remember(logs, habits) { HabitLogic.effectiveByHabit(habits, logs) }
    val due = habits.filter { HabitLogic.dueToday(it, byHabit[it.id] ?: emptyMap(), today, mondayFirst) }
    if (due.isEmpty()) return
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(C.Group).tap(onClick = onOpen).padding(vertical = 6.dp)) {
        Text("HABITS", color = C.Faint, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 2.dp))
        due.forEach { h ->
            val m = byHabit[h.id] ?: emptyMap()
            val count = (m[today.toEpochDay()] ?: 0).coerceAtLeast(0)
            val done = HabitLogic.isDone(h, count)
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DoneButton(h, count, done, 32.dp) {
                    if (done) onSetCount(h, today, 0) else onSetCount(h, today, if (h.kind == Habit.COUNT) count + 1 else 1)
                }
                Text(
                    h.name, color = if (done) C.Faint else C.Text, style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                )
                if (h.kind == Habit.COUNT) Text("$count/${HabitLogic.goalOf(h)}", color = C.Dim, style = MaterialTheme.typography.labelMedium)
                val st = HabitLogic.streak(h, m, today, mondayFirst)
                if (st > 0) Text("$st", color = C.Faint, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

/** Fix any day: mark it done, change a count, skip it, or clear it (issue #27). A small card with buttons that read as buttons. */
@Composable
internal fun HabitDayDialog(
    h: Habit,
    day: LocalDate,
    today: LocalDate,
    logs: Map<Long, Int>,
    onSetCount: (Habit, LocalDate, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val skipped = HabitLogic.isSkipped(logs, day)
    val n = if (skipped) 0 else (logs[day.toEpochDay()] ?: 0).coerceAtLeast(0)
    val done = HabitLogic.isDone(h, n)
    val title = java.time.format.DateTimeFormatter.ofPattern("EEE, d MMM", java.util.Locale.getDefault()).format(day) + if (day == today) " (today)" else ""
    val tint = HabitColors.raw(h)
    val app = androidx.compose.ui.platform.LocalContext.current.applicationContext as com.bobby.cadence.CadenceApp
    var note by remember(h.id, day) { mutableStateOf("") }
    var noteLoaded by remember(h.id, day) { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(h.id, day) {
        note = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { app.habits.noteOf(h, day) }
        noteLoaded = true
    }
    fun closeWithNote() {
        if (noteLoaded) kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch { app.habits.setNote(h, day, note) }
        onDismiss()
    }
    androidx.compose.ui.window.Dialog(onDismissRequest = { closeWithNote() }) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(C.SurfaceHi).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(h.name, color = C.Dim, style = MaterialTheme.typography.labelLarge, maxLines = 1)
            Text(title, color = C.Text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            if (h.kind == Habit.COUNT) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                    DayRound("\u2212", false, tint, "Remove one") { onSetCount(h, day, (n - 1).coerceAtLeast(0)) }
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.widthIn(min = 72.dp)) {
                        Text("$n", color = if (done) tint else C.Text, fontSize = 34.sp, fontWeight = FontWeight.Bold)
                        Text(
                            (if (h.atMost) "limit " else "of ") + HabitLogic.goalOf(h) + (if (h.unit.isBlank()) "" else " " + h.unit), color = C.Dim,
                            style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
                        )
                    }
                    DayRound("+", true, tint, "Add one") { onSetCount(h, day, n + 1) }
                }
                if (!h.atMost) DayButton("Goal reached", done && !skipped, tint, Modifier.fillMaxWidth()) { onSetCount(h, day, HabitLogic.goalOf(h)) }
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    DayButton("Done", done && !skipped, tint, Modifier.weight(1f)) { onSetCount(h, day, 1) }
                    DayButton("Not done", !done && !skipped && n == 0, tint, Modifier.weight(1f)) { onSetCount(h, day, 0) }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                DayButton(if (skipped) "Skipped" else "Skip", skipped, tint, Modifier.weight(1f)) { onSetCount(h, day, if (skipped) 0 else HabitLogic.SKIPPED) }
                if (n > 0 || skipped) DayButton("Clear", false, tint, Modifier.weight(1f)) { onSetCount(h, day, 0) }
            }
            HabitTextBox(note, "Note for this day", singleLine = false) { note = it.take(300) }
            Text(
                "Close", color = C.Accent, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold,
                modifier = Modifier.clip(CircleShape).tap { closeWithNote() }.padding(horizontal = 20.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun DayButton(text: String, selected: Boolean, tint: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.height(44.dp).clip(RoundedCornerShape(14.dp)).background(if (selected) tint else C.SurfaceTop).tap { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = if (selected) Contrast.readableOn(tint) else C.Text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun DayRound(symbol: String, filled: Boolean, tint: Color, desc: String, onClick: () -> Unit) {
    Box(
        Modifier.size(52.dp).clip(CircleShape).background(if (filled) tint else C.SurfaceTop).tap { onClick() }
            .semantics { contentDescription = desc },
        contentAlignment = Alignment.Center,
    ) { Text(symbol, color = if (filled) Contrast.readableOn(tint) else C.Text, fontSize = 26.sp, fontWeight = FontWeight.Medium) }
}


/** Loop-style check-in grid: one line per habit with the last few days as columns. Tap a box to check that day; a counting habit asks how many; touch and hold always asks. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
private fun HabitGrid(
    habits: List<Habit>,
    byHabit: Map<Long, Map<Long, Int>>,
    today: LocalDate,
    onSetCount: (Habit, LocalDate, Int) -> Unit,
    onOpen: (Habit) -> Unit,
    onLongDay: (Habit, LocalDate) -> Unit,
) {
    androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxWidth()) {
        val cols = if (maxWidth < 380.dp) 4 else 5
        val cell = 44.dp
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(C.Group).padding(vertical = 8.dp)) {
            Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.weight(1f))
                for (k in cols - 1 downTo 0) {
                    val d = today.minusDays(k.toLong())
                    Column(Modifier.width(cell), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()), color = C.Faint, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                        Text("${d.dayOfMonth}", color = if (k == 0) C.Accent else C.Dim, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                    }
                }
            }
            habits.forEach { h ->
                val logs = byHabit[h.id] ?: emptyMap()
                Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f).heightIn(min = 52.dp).tap { onOpen(h) }.padding(end = 8.dp), verticalArrangement = Arrangement.Center) {
                        Text(h.name, color = C.Text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(HabitLogic.describe(h), color = C.Faint, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    for (k in cols - 1 downTo 0) {
                        val d = today.minusDays(k.toLong())
                        val skipped = HabitLogic.isSkipped(logs, d)
                        val n = if (skipped) 0 else (logs[d.toEpochDay()] ?: 0).coerceAtLeast(0)
                        val done = HabitLogic.isDone(h, n)
                        val state = when { skipped -> "skipped"; done -> "done"; n > 0 -> "$n of ${HabitLogic.goalOf(h)}"; else -> "not done" }
                        Box(
                            Modifier.width(cell).height(52.dp)
                                .tapHold(onLongClick = { onLongDay(h, d) }) {
                                    if (h.kind == Habit.COUNT) onLongDay(h, d) else onSetCount(h, d, if (done) 0 else 1)
                                }
                                .semantics { contentDescription = "${h.name}, ${d.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${d.dayOfMonth}: $state" },
                            contentAlignment = Alignment.Center,
                        ) {
                            when {
                                done -> Box(Modifier.size(28.dp).clip(CircleShape).background(C.Done), contentAlignment = Alignment.Center) {
                                    if (h.kind == Habit.COUNT) Text("$n", color = C.AccentOn, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    else Text("\u2713", color = C.AccentOn, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                }
                                skipped -> Text("\u2013", color = C.Faint, fontSize = 18.sp)
                                n > 0 -> Box(Modifier.size(28.dp).clip(CircleShape).border(2.dp, C.Done.copy(alpha = 0.6f), CircleShape), contentAlignment = Alignment.Center) {
                                    Text("$n", color = C.Dim, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                !HabitLogic.scheduledOn(h, d) -> Box(Modifier.size(6.dp).clip(CircleShape).background(C.Divider))
                                else -> Box(Modifier.size(10.dp).clip(CircleShape).background(C.SurfaceTop))
                            }
                        }
                    }
                }
            }
        }
    }
}

/** The "View" sheet: the order. */
@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun HabitViewSheet(
    grid: Boolean, sort: Int, onChange: (Boolean, Int) -> Unit,
    archived: List<Habit> = emptyList(), onRestore: (Habit) -> Unit = {}, onOpen: (Habit) -> Unit = {},
    onDismiss: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = C.SurfaceHi) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text("Order", color = C.Faint, style = MaterialTheme.typography.labelSmall)
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("My order", "Name", "Score", "Streak").forEachIndexed { i, label ->
                    Pill(label, selected = sort == i, onClick = { onChange(grid, i) })
                }
            }
            Text("Score is how steadily you have kept a habit up.", color = C.Faint, style = MaterialTheme.typography.bodySmall)
            if (archived.isNotEmpty()) {
                Text("Archived", color = C.Faint, style = MaterialTheme.typography.labelSmall)
                archived.forEach { a ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(a.name, color = C.Text, style = MaterialTheme.typography.bodyLarge, maxLines = 1,
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).tap { onOpen(a) }.padding(vertical = 10.dp))
                        Text("Bring back", color = C.Accent, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clip(CircleShape).tap { onRestore(a) }.padding(horizontal = 12.dp, vertical = 10.dp))
                    }
                }
            }
        }
    }
}


/** One of the shared text boxes of the habit form. */
@Composable
private fun HabitTextBox(value: String, hint: String, singleLine: Boolean = true, onChange: (String) -> Unit) {
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.SurfaceHi).padding(horizontal = 16.dp, vertical = 14.dp)) {
        BasicTextField(
            value = value, onValueChange = onChange, singleLine = singleLine,
            textStyle = MaterialTheme.typography.bodyLarge.copy(color = C.Text),
            cursorBrush = SolidColor(C.Accent),
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
            decorationBox = { inner ->
                if (value.isEmpty()) Text(hint, color = C.Faint, style = MaterialTheme.typography.bodyLarge)
                inner()
            },
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

/** A wrapped grid of the habit icons; the chosen one is highlighted. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun GlyphGrid(names: List<String>, selected: String, onPick: (String) -> Unit) {
    androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        names.forEach { n ->
            val id = HabitGlyphs.id(n)
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(if (selected == id) C.AccentSoft else C.SurfaceHi).tap { onPick(id) }
                    .semantics { contentDescription = n.replace('_', ' ') },
                contentAlignment = Alignment.Center,
            ) { HabitGlyph(id, if (selected == id) C.Accent else C.Dim, 24.dp) }
        }
    }
}

/** What the plus button asks first, as in Loop: a yes or no habit, or one that is measured. */
@Composable
private fun HabitKindDialog(onDismiss: () -> Unit, onPick: (Int) -> Unit) {
    androidx.compose.ui.window.Dialog(onDismissRequest = onDismiss) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            KindCard("Yes or No", "e.g. Did you wake up early today? Did you exercise? Did you play chess?") { onPick(Habit.CHECK) }
            KindCard("Measurable", "e.g. How many miles did you run today? How many pages did you read?") { onPick(Habit.COUNT) }
        }
    }
}

@Composable
private fun KindCard(title: String, text: String, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(C.SurfaceHi).tap { onClick() }.padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(title, color = C.Text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(text, color = C.Dim, style = MaterialTheme.typography.bodyMedium)
    }
}
