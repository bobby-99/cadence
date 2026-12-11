package com.bobby.cadence.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private fun timeText(min: Int, is24: Boolean): String =
    LocalTime.of((min / 60).coerceIn(0, 23), (min % 60).coerceIn(0, 59))
        .format(DateTimeFormatter.ofPattern(if (is24) "HH:mm" else "h:mm a"))

private fun streakWord(h: Habit, n: Int): String {
    val unit = if (h.schedule == Habit.PER_WEEK) "week" else "day"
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
    onSave: (Habit) -> Unit,
    onSetCount: (Habit, LocalDate, Int) -> Unit,
    onBump: (Habit, LocalDate, Int) -> Unit,
    onDelete: (Habit) -> Unit,
    modifier: Modifier = Modifier,
) {
    val byHabit = remember(logs) { logs.groupBy { it.habitId }.mapValues { e -> e.value.associate { it.day to it.count } } }
    var detailId by remember { mutableStateOf<Long?>(null) }
    var editing by remember { mutableStateOf<Habit?>(null) }
    val detail = habits.firstOrNull { it.id == detailId }
    if (detailId != null && detail == null) detailId = null
    BackHandler(enabled = active && detail != null) { detailId = null }

    Column(modifier.fillMaxSize()) {
        if (detail == null) {
            PageTopRow("Habits") {
                IconTap(Glyph.PLUS, "New habit", { editing = Habit(name = "", position = habits.size) })
            }
            if (habits.isEmpty()) {
                HabitsEmpty { editing = Habit(name = "", position = 0) }
            } else {
                HabitList(habits, byHabit, today, mondayFirst, onSetCount, onBump) { detailId = it.id }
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

    editing?.let { h ->
        HabitSheet(
            initial = h, isNew = h.id == 0L, is24 = is24,
            onDismiss = { editing = null },
            onSave = { onSave(it); editing = null },
            onDelete = { onDelete(h); editing = null; if (detailId == h.id) detailId = null },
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
    onSetCount: (Habit, LocalDate, Int) -> Unit,
    onBump: (Habit, LocalDate, Int) -> Unit,
    onOpen: (Habit) -> Unit,
) {
    val due = habits.filter { HabitLogic.dueToday(it, byHabit[it.id] ?: emptyMap(), today, mondayFirst) }
    val done = due.count { HabitLogic.doneOn(it, byHabit[it.id] ?: emptyMap(), today) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = PageSide),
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
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(C.Group)) {
            habits.forEachIndexed { i, h ->
                if (i > 0) Box(Modifier.fillMaxWidth().padding(start = 66.dp).height(1.dp).background(C.Divider))
                HabitRow(h, byHabit[h.id] ?: emptyMap(), today, mondayFirst, onSetCount, onOpen)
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
    onOpen: (Habit) -> Unit,
) {
    val count = logs[today.toEpochDay()] ?: 0
    val done = HabitLogic.isDone(h, count)
    val streak = HabitLogic.streak(h, logs, today, mondayFirst)
    val offToday = !HabitLogic.dueToday(h, logs, today, mondayFirst) && !done
    Row(
        Modifier.fillMaxWidth().tap { onOpen(h) }.padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        DoneButton(h, count, done, 38.dp) {
            // tap adds one; tapping a finished habit clears the day again
            if (done) onSetCount(h, today, 0) else onSetCount(h, today, if (h.kind == Habit.COUNT) count + 1 else 1)
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(
                h.name, color = if (offToday) C.Dim else C.Text, style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            Text(
                buildString {
                    append(HabitLogic.describe(h))
                    if (h.kind == Habit.COUNT) append("  ·  ${HabitLogic.goalOf(h)}${if (h.unit.isBlank()) "" else " " + h.unit} a day")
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
        if (streak > 0) {
            Column(horizontalAlignment = Alignment.End) {
                Text("$streak", color = C.Text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.ExtraBold)
                Text(if (h.schedule == Habit.PER_WEEK) "weeks" else "days", color = C.Faint, style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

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
            .tap(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        if (h.kind == Habit.COUNT && !done) {
            Text("$count", color = C.Text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        } else {
            Canvas(Modifier.size(size * 0.5f)) {
                val s = this.size.minDimension
                val col = if (done) C.AccentOn else C.Faint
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
    val count = logs[today.toEpochDay()] ?: 0
    val done = HabitLogic.isDone(h, count)
    val streak = HabitLogic.streak(h, logs, today, mondayFirst)
    val best = HabitLogic.best(h, logs, today, mondayFirst)
    val total = HabitLogic.total(h, logs)
    val rate = HabitLogic.rate30(h, logs, today)

    PageTopRow {
        IconTap(Glyph.BACK, "Back", onBack)
        Spacer(Modifier.weight(1f))
        IconTap(Glyph.TUNE, "Edit habit", onEdit)
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = PageSide),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            h.name, color = C.Text, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(horizontal = 10.dp),
        )
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(C.Card).padding(vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("$streak", color = C.Text, fontSize = 64.sp, fontWeight = FontWeight.ExtraBold)
            Text(
                (if (h.schedule == Habit.PER_WEEK) "week" else "day") + (if (streak == 1) "" else "s") + " in a row",
                color = C.Dim, style = MaterialTheme.typography.bodyMedium,
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            HabitStat("Best", streakWord(h, best), Modifier.weight(1f))
            HabitStat("Total", "$total", Modifier.weight(1f))
            HabitStat("Last 30 days", "$rate%", Modifier.weight(1f))
        }

        // the last 15 weeks
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(C.Card).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("LAST 15 WEEKS", color = C.Faint, style = MaterialTheme.typography.labelSmall)
            val first = HabitLogic.weekStart(today, mondayFirst).minusWeeks(14)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                for (w in 0L..14L) {
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        for (dd in 0L..6L) {
                            val d = first.plusWeeks(w).plusDays(dd)
                            val c = if (d.isAfter(today)) -1 else (logs[d.toEpochDay()] ?: 0)
                            Box(
                                Modifier.size(15.dp).clip(RoundedCornerShape(4.dp))
                                    .background(if (c < 0) Color.Transparent else habitLevelColor(HabitLogic.level(h, c))),
                            )
                        }
                    }
                }
            }
        }

        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(C.Group)) {
            HabitInfo("Repeats", HabitLogic.describe(h))
            if (h.kind == Habit.COUNT) {
                Box(Modifier.fillMaxWidth().padding(start = 16.dp).height(1.dp).background(C.Divider))
                HabitInfo("Daily goal", "${HabitLogic.goalOf(h)}${if (h.unit.isBlank()) "" else " " + h.unit}")
            }
            Box(Modifier.fillMaxWidth().padding(start = 16.dp).height(1.dp).background(C.Divider))
            HabitInfo("Reminder", if (h.reminderMin < 0) "Off" else timeText(h.reminderMin, is24) + (if (h.everyMin > 0) ", every " + everyText(h.everyMin) else ""))
            Box(Modifier.fillMaxWidth().padding(start = 16.dp).height(1.dp).background(C.Divider))
            HabitInfo("On the Tasks page", if (h.showOnTasks) "Yes" else "No")
        }

        // the big button
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.padding(top = 4.dp)) {
            if (h.kind == Habit.COUNT && count > 0) {
                Box(
                    Modifier.size(56.dp).clip(CircleShape).background(C.Surface).tap { onBump(h, today, -1) },
                    contentAlignment = Alignment.Center,
                ) { Text("−1", color = C.Dim, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
            }
            Box(
                Modifier.weight(1f).height(56.dp).clip(CircleShape)
                    .then(if (done) Modifier.background(C.Surface) else Modifier.accentFill(CircleShape))
                    .tap {
                        if (h.kind == Habit.COUNT) onBump(h, today, 1)
                        else onSetCount(h, today, if (done) 0 else 1)
                    },
                contentAlignment = Alignment.Center,
            ) {
                val label = when {
                    h.kind == Habit.COUNT -> "Add 1   ·   $count of ${HabitLogic.goalOf(h)}"
                    done -> "Done today. Tap to undo"
                    else -> "Done for today"
                }
                Text(label, color = if (done && h.kind != Habit.COUNT) C.Dim else C.AccentOn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
        }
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
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HabitSheet(
    initial: Habit,
    isNew: Boolean,
    is24: Boolean,
    onDismiss: () -> Unit,
    onSave: (Habit) -> Unit,
    onDelete: () -> Unit,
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

            HabitLabel("Type") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("Check off", selected = h.kind == Habit.CHECK, onClick = { h = h.copy(kind = Habit.CHECK, goal = 1) })
                    Pill("Count per day", selected = h.kind == Habit.COUNT, onClick = { h = h.copy(kind = Habit.COUNT, goal = h.goal.coerceAtLeast(2)) })
                }
            }
            if (h.kind == Habit.COUNT) {
                HabitLabel("Daily goal") {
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

            HabitLabel("Repeat") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Pill("Every day", selected = h.schedule == Habit.DAILY, onClick = { h = h.copy(schedule = Habit.DAILY) })
                    Pill("Some days", selected = h.schedule == Habit.SOME_DAYS, onClick = { h = h.copy(schedule = Habit.SOME_DAYS) })
                    Pill("Per week", selected = h.schedule == Habit.PER_WEEK, onClick = { h = h.copy(schedule = Habit.PER_WEEK) })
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

            HabitSwitchRow("Remind me", h.reminderMin >= 0) { on -> h = h.copy(reminderMin = if (on) (if (h.reminderMin >= 0) h.reminderMin else 20 * 60) else -1) }
            if (h.reminderMin >= 0) {
                Box(Modifier.clip(CircleShape).background(C.SurfaceHi).tap { pickTime = true }.padding(horizontal = 18.dp, vertical = 10.dp)) {
                    Text(timeText(h.reminderMin, is24), color = C.Accent, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                HabitSwitchRow("Repeat through the day", h.everyMin > 0) { on -> h = h.copy(everyMin = if (on) 120 else 0) }
                if (h.everyMin > 0) {
                    HabitLabel("Every") {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            HabitEveryStep(h.everyMin) { h = h.copy(everyMin = it) }
                            Box(Modifier.clip(CircleShape).background(C.SurfaceHi).tap { pickUntil = true }.padding(horizontal = 16.dp, vertical = 10.dp)) {
                                Text("until " + timeText(maxOf(h.untilMin, h.reminderMin), is24), color = C.Accent, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    Text(
                        "Rings from ${timeText(h.reminderMin, is24)} until ${timeText(maxOf(h.untilMin, h.reminderMin), is24)}, and stops for the day once the habit is done.",
                        color = C.Faint, style = MaterialTheme.typography.bodySmall,
                    )
                }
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
                Box(Modifier.fillMaxWidth().height(48.dp).clip(CircleShape).tap(onClick = onDelete), contentAlignment = Alignment.Center) {
                    Text("Delete habit", color = C.High, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                }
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
    val byHabit = remember(logs) { logs.groupBy { it.habitId }.mapValues { e -> e.value.associate { it.day to it.count } } }
    val due = habits.filter { HabitLogic.dueToday(it, byHabit[it.id] ?: emptyMap(), today, mondayFirst) }
    if (due.isEmpty()) return
    Column(modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(C.Group).tap(onClick = onOpen).padding(vertical = 6.dp)) {
        Text("HABITS", color = C.Faint, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 2.dp))
        due.forEach { h ->
            val m = byHabit[h.id] ?: emptyMap()
            val count = m[today.toEpochDay()] ?: 0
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
