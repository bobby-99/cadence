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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import android.content.Context
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SheetValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bobby.cadence.Draft
import com.bobby.cadence.data.TemplateStore
import com.bobby.cadence.data.EndType
import com.bobby.cadence.data.Fmt
import com.bobby.cadence.nlp.TaskParser
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.ui.text.input.ImeAction
import com.bobby.cadence.data.MonthMode
import com.bobby.cadence.data.Recurrence
import com.bobby.cadence.data.RecurrenceCalc
import com.bobby.cadence.data.RepeatBasis
import com.bobby.cadence.data.RepeatUnit
import com.bobby.cadence.data.describe
import com.bobby.cadence.data.ordinal
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset
import java.time.format.TextStyle
import java.util.Locale

private fun millisToDate(ms: Long): LocalDate = java.time.Instant.ofEpochMilli(ms).atZone(ZoneOffset.UTC).toLocalDate()
private fun dateToMillis(d: LocalDate): Long = d.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DatePickDialog(initial: LocalDate?, onDismiss: () -> Unit, onPick: (LocalDate) -> Unit) {
    val state = rememberDatePickerState(initialSelectedDateMillis = dateToMillis(initial ?: LocalDate.now()))
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                state.selectedDateMillis?.let { onPick(millisToDate(it)) }
                onDismiss()
            }) { Text("OK", color = C.Accent) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = C.Dim) } },
    ) { DatePicker(state = state) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimePickDialog(initial: LocalTime?, is24: Boolean, onDismiss: () -> Unit, onPick: (LocalTime) -> Unit) {
    val base = initial ?: LocalTime.of(9, 0)
    val state = rememberTimePickerState(base.hour, base.minute, is24)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = C.SurfaceHi,
        confirmButton = {
            TextButton(onClick = { onPick(LocalTime.of(state.hour, state.minute)); onDismiss() }) { Text("OK", color = C.Accent) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = C.Dim) } },
        text = { TimePicker(state = state) },
    )
}

@Composable
private fun Field(label: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(label.uppercase(), color = C.Faint, style = MaterialTheme.typography.labelSmall)
        content()
    }
}

@Composable
private fun Stepper(value: Int, min: Int, max: Int, onChange: (Int) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            Modifier.size(32.dp).clip(CircleShape).background(C.SurfaceHi).border(1.dp, C.Stroke, CircleShape)
                .tap(enabled = value > min) { onChange(value - 1) },
            contentAlignment = Alignment.Center,
        ) { Text("−", color = if (value > min) C.Text else C.Faint, style = MaterialTheme.typography.titleLarge) }
        Text(
            value.toString(),
            color = C.Text,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.width(30.dp),
        )
        Box(
            Modifier.size(32.dp).clip(CircleShape).background(C.SurfaceHi).border(1.dp, C.Stroke, CircleShape)
                .tap(enabled = value < max) { onChange(value + 1) },
            contentAlignment = Alignment.Center,
        ) { Text("+", color = if (value < max) C.Text else C.Faint, style = MaterialTheme.typography.titleLarge) }
    }
}

@Composable
private fun SoftSwitch(checked: Boolean, onChange: (Boolean) -> Unit) = CadenceSwitch(checked, onChange)

// ---------------------------------------------------------------------------------------------
// Repeat builder
// ---------------------------------------------------------------------------------------------

private val WEEK_ORDER = listOf(
    DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY,
    DayOfWeek.FRIDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RepeatBuilder(rule: Recurrence, anchor: LocalDate, onChange: (Recurrence) -> Unit) {
    var pickEnd by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // quick presets
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            val wk = setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY)
            MiniChip("Daily", selected = rule.unit == RepeatUnit.DAY && rule.interval == 1) {
                onChange(rule.copy(unit = RepeatUnit.DAY, interval = 1, weekDays = emptySet()))
            }
            MiniChip("Weekdays", selected = rule.unit == RepeatUnit.WEEK && rule.weekDays == wk && rule.interval == 1) {
                onChange(rule.copy(unit = RepeatUnit.WEEK, interval = 1, weekDays = wk))
            }
            MiniChip("Weekly", selected = rule.unit == RepeatUnit.WEEK && rule.weekDays.size <= 1 && rule.interval == 1) {
                onChange(rule.copy(unit = RepeatUnit.WEEK, interval = 1, weekDays = setOf(anchor.dayOfWeek)))
            }
            MiniChip("Monthly", selected = rule.unit == RepeatUnit.MONTH && rule.interval == 1) {
                onChange(rule.copy(unit = RepeatUnit.MONTH, interval = 1, monthMode = MonthMode.DAY_OF_MONTH, dayOfMonth = anchor.dayOfMonth))
            }
            MiniChip("Yearly", selected = rule.unit == RepeatUnit.YEAR && rule.interval == 1) {
                onChange(rule.copy(unit = RepeatUnit.YEAR, interval = 1))
            }
        }

        Field("Every") {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Stepper(rule.interval, 1, 99) { onChange(rule.copy(interval = it)) }
                Row(Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    listOf(RepeatUnit.DAY to "day", RepeatUnit.WEEK to "week", RepeatUnit.MONTH to "month", RepeatUnit.YEAR to "year").forEach { (u, n) ->
                        MiniChip(if (rule.interval > 1) n + "s" else n, selected = rule.unit == u) {
                            val next = rule.copy(unit = u)
                            onChange(
                                when (u) {
                                    RepeatUnit.WEEK -> if (next.weekDays.isEmpty()) next.copy(weekDays = setOf(anchor.dayOfWeek)) else next
                                    RepeatUnit.MONTH -> next.copy(monthMode = MonthMode.DAY_OF_MONTH, dayOfMonth = anchor.dayOfMonth)
                                    else -> next
                                },
                            )
                        }
                    }
                }
            }
        }

        if (rule.unit == RepeatUnit.WEEK) {
            Field("On") {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    WEEK_ORDER.forEach { d ->
                        val on = d in rule.weekDays
                        Box(
                            Modifier.size(36.dp).clip(CircleShape)
                                .accentFillIf(on, CircleShape, C.SurfaceHi)
                                .border(1.dp, if (on) Color.Transparent else C.Stroke, CircleShape)
                                .tap {
                                    val n = if (on) rule.weekDays - d else rule.weekDays + d
                                    if (n.isNotEmpty()) onChange(rule.copy(weekDays = n))
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                d.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                                color = if (on) C.AccentOn else C.Dim,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }
        }

        if (rule.unit == RepeatUnit.MONTH) {
            Field("On") {
                val nth = (((anchor.dayOfMonth - 1) / 7) + 1).coerceAtMost(4)
                val isLastWeek = anchor.plusDays(7).monthValue != anchor.monthValue
                val dayName = anchor.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MiniChip(
                        "The ${ordinal(if (rule.dayOfMonth > 0) rule.dayOfMonth else anchor.dayOfMonth)}",
                        selected = rule.monthMode == MonthMode.DAY_OF_MONTH,
                    ) { onChange(rule.copy(monthMode = MonthMode.DAY_OF_MONTH, dayOfMonth = anchor.dayOfMonth)) }
                    MiniChip(
                        "${ordinal(nth)} $dayName",
                        selected = rule.monthMode == MonthMode.NTH_WEEKDAY && rule.nth == nth,
                    ) { onChange(rule.copy(monthMode = MonthMode.NTH_WEEKDAY, nth = nth, nthWeekday = anchor.dayOfWeek)) }
                    if (isLastWeek) {
                        MiniChip(
                            "Last $dayName",
                            selected = rule.monthMode == MonthMode.NTH_WEEKDAY && rule.nth == 5,
                        ) { onChange(rule.copy(monthMode = MonthMode.NTH_WEEKDAY, nth = 5, nthWeekday = anchor.dayOfWeek)) }
                    }
                    MiniChip("Last day", selected = rule.monthMode == MonthMode.LAST_DAY) {
                        onChange(rule.copy(monthMode = MonthMode.LAST_DAY))
                    }
                }
            }
        }

        Field("Ends") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                MiniChip("Never", selected = rule.endType == EndType.NEVER) { onChange(rule.copy(endType = EndType.NEVER)) }
                MiniChip(
                    if (rule.endType == EndType.ON_DATE && rule.endDate != null) "On " + Fmt.dayShort(rule.endDate) else "On date",
                    selected = rule.endType == EndType.ON_DATE,
                ) { pickEnd = true }
                MiniChip("After", selected = rule.endType == EndType.AFTER_COUNT) {
                    onChange(rule.copy(endType = EndType.AFTER_COUNT, endCount = if (rule.endCount > 0) rule.endCount else 10))
                }
            }
            if (rule.endType == EndType.AFTER_COUNT) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Stepper(rule.endCount.coerceAtLeast(1), 1, 999) { onChange(rule.copy(endCount = it)) }
                    Text("times", color = C.Dim, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        Field("Next one is counted") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                MiniChip("From due date", selected = rule.basis == RepeatBasis.FROM_DUE) { onChange(rule.copy(basis = RepeatBasis.FROM_DUE)) }
                MiniChip("From completion", selected = rule.basis == RepeatBasis.FROM_COMPLETION) { onChange(rule.copy(basis = RepeatBasis.FROM_COMPLETION)) }
            }
        }

        Text(rule.describe(), color = C.Accent, style = MaterialTheme.typography.bodyMedium)
    }

    if (pickEnd) {
        DatePickDialog(rule.endDate ?: anchor.plusMonths(1), onDismiss = { pickEnd = false }) {
            onChange(rule.copy(endType = EndType.ON_DATE, endDate = it))
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Editor sheet
// ---------------------------------------------------------------------------------------------

private val OFFSET_PRESETS = listOf(0, 5, 10, 15, 30, 60, 120, 1440, 2880)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun EditorSheet(
    initial: Draft,
    is24: Boolean,
    today: LocalDate,
    defaultReminders: List<Int>,
    onDismiss: () -> Unit,
    onSave: (Draft) -> Unit,
    onDelete: (() -> Unit)?,
    projects: List<com.bobby.cadence.data.Project> = emptyList(),
    storedSubtasks: List<com.bobby.cadence.data.Subtask> = emptyList(),
    onNewProject: () -> Unit = {},
    calendarGranted: Boolean = true,
    onRequestCalendar: () -> Unit = {},
) {
    val ctx = LocalContext.current
    val isNew0 = initial.base == null
    // a half-typed new task survives an accidental close: its title and notes are kept until it is saved or discarded
    val restored = remember { if (isNew0 && !initial.isEvent && initial.title.isBlank()) EditorDraft.load(ctx) else null }
    var d by remember { mutableStateOf(if (restored != null) initial.copy(title = restored.first, notes = restored.second) else initial) }
    val initialSubs = remember { storedSubtasks.map { com.bobby.cadence.data.SubDraft(it.uuid, it.title, it.done) } }
    var subs by remember { mutableStateOf(initialSubs) }
    var newSub by remember { mutableStateOf("") }
    var showTemplates by remember { mutableStateOf(false) }
    val dirty = d != initial || subs != initialSubs || newSub.isNotBlank()
    val dirtyNow = rememberUpdatedState(dirty)
    var confirmDiscard by remember { mutableStateOf(false) }
    val sheet = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { it != SheetValue.Hidden || !dirtyNow.value },
    )
    androidx.compose.runtime.LaunchedEffect(d.title, d.notes) {
        if (isNew0 && !d.isEvent) EditorDraft.save(ctx, d.title, d.notes)
    }
    var moreOpen by remember {
        mutableStateOf(initial.rule != null || initial.durationMin != null || initial.projectUuid != null || initial.addToCalendar || storedSubtasks.isNotEmpty() || initial.isEvent)
    }
    var pickDate by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf(false) }
    var customOffset by remember { mutableStateOf(false) }
    var showRepeat by remember { mutableStateOf(initial.rule != null) }
    var customLength by remember { mutableStateOf(false) }
    var remindersOpen by remember { mutableStateOf(false) }
    var durationOpen by remember { mutableStateOf(false) }
    var projectOpen by remember { mutableStateOf(false) }
    var nl by remember { mutableStateOf("") }
    var nlMsg by remember { mutableStateOf<String?>(null) }
    fun applyNl() {
        val cleaned = nl.replace(
            Regex("^\\s*(?:please\\s+)?(?:push|move|reschedule|postpone|shift|bump|change|set|make)(?:\\s+(?:it|this))?(?:\\s+(?:to|till|until|for|on|by))?\\s+", RegexOption.IGNORE_CASE), "",
        )
        val p = TaskParser().parse(cleaned, d.date)
        var nd = d
        val bits = ArrayList<String>()
        if (p.date != null) { nd = nd.copy(date = p.date); bits += Fmt.date(p.date, today) }
        if (p.time != null) {
            val day = p.date ?: nd.date ?: today
            nd = nd.copy(date = day, time = p.time)
            if (p.date == null) bits += Fmt.date(day, today)
            bits += Fmt.time(p.time, is24)
        }
        if (p.priority != null) { nd = nd.copy(priority = p.priority); bits += priorityLabel(p.priority) }
        if (p.recurrence != null) { nd = nd.copy(rule = p.recurrence, date = nd.date ?: today); bits += p.recurrence.describe(); showRepeat = true; moreOpen = true }
        if (p.reminders != null) { nd = nd.copy(reminders = p.reminders); bits += "reminders" }
        if (p.durationMin != null) { nd = nd.copy(durationMin = p.durationMin); bits += durText(p.durationMin * 60); moreOpen = true }
        if (bits.isEmpty()) {
            nlMsg = "Nothing I recognise in that. Try \"friday 5pm\", \"tomorrow\", \"!!\" or \"every mon\"."
        } else {
            d = nd
            nlMsg = "Changed: " + bits.joinToString(" \u00B7 ")
            nl = ""
        }
    }
    val isNew = initial.base == null

    if (showTemplates) TemplatesDialog(
        canSave = d.title.isNotBlank(),
        onSave = { TemplateStore.fromTask(d.toTask().copy(dueTime = d.time?.let { it.hour * 60 + it.minute }), subs.map { it.title } + listOfNotNull(newSub.takeIf { it.isNotBlank() })) },
        onPick = { t ->
            d = d.withTemplate(t)
            // steps only exist for one-off tasks in a project, as in the editor itself
            if (t.steps.isNotEmpty() && subs.isEmpty() && d.projectUuid != null && d.rule == null) subs = t.steps.map { com.bobby.cadence.data.SubDraft(null, it) }
            showTemplates = false
        },
        onDismiss = { showTemplates = false },
    )
    ModalBottomSheet(
        onDismissRequest = { if (dirty) confirmDiscard = true else onDismiss() },
        sheetState = sheet,
        modifier = Modifier.statusBarsPadding(),
        containerColor = C.Surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(Modifier.padding(top = 12.dp, bottom = 4.dp).size(width = 36.dp, height = 4.dp).clip(CircleShape).background(C.SurfaceTop))
        },
    ) {
        Column(Modifier.fillMaxWidth().imePadding().navigationBarsPadding()) {
        Column(
            Modifier.weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp).padding(bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(if (d.isEvent) (if (isNew) "New event" else "Edit event") else if (isNew) "New task" else "Edit task", color = C.Dim, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                if (!d.isEvent) Text(
                    "Templates", color = C.Accent, style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.clip(CircleShape).tap { showTemplates = true }.padding(horizontal = 10.dp, vertical = 6.dp),
                )
            }
            if (restored != null && d.title == restored.first) Text("Draft restored", color = C.Faint, style = MaterialTheme.typography.bodySmall)
            if (!isNew) {
                val changed = listOfNotNull(
                    if (d.title != initial.title) "title" else null, if (d.notes != initial.notes) "notes" else null,
                    if (d.date != initial.date) "date" else null, if (d.time != initial.time) "time" else null,
                    if (d.reminders != initial.reminders) "reminders" else null, if (d.priority != initial.priority) "priority" else null,
                    if (d.rule != initial.rule) "repeat" else null, if (d.durationMin != initial.durationMin) "length" else null,
                    if (d.projectUuid != initial.projectUuid) "project" else null, if (d.addToCalendar != initial.addToCalendar) "calendar" else null,
                )
                if (changed.isNotEmpty()) Text("Changed: " + changed.joinToString(", "), color = C.Accent, style = MaterialTheme.typography.bodySmall)
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.SurfaceHi)
                        .border(1.dp, C.Stroke, RoundedCornerShape(16.dp)).padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    if (d.title.isEmpty()) Text(if (d.isEvent) "Event title" else "Task title", color = C.Dim, style = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp, fontWeight = FontWeight.SemiBold))
                    BasicTextField(
                        value = d.title,
                        onValueChange = { d = d.copy(title = it) },
                        modifier = Modifier.fillMaxWidth(),
                        textStyle = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp, color = C.Text, fontWeight = FontWeight.SemiBold),
                        cursorBrush = SolidColor(C.Accent),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    )
                }
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.SurfaceHi)
                        .border(1.dp, C.Stroke, RoundedCornerShape(16.dp)).padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    if (d.notes.isEmpty()) Text("Add notes", color = C.Faint, style = MaterialTheme.typography.bodyLarge)
                    BasicTextField(
                        value = d.notes,
                        onValueChange = { d = d.copy(notes = it) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = C.Dim),
                        cursorBrush = SolidColor(C.Accent),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    )
                }
            }

            if (!isNew) Field("Change by typing") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.SurfaceHi)
                            .border(1.dp, C.Stroke, RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        if (nl.isEmpty()) Text("push to friday 5pm, tomorrow morning, !!", color = C.Faint, style = MaterialTheme.typography.bodyMedium)
                        BasicTextField(
                            value = nl,
                            onValueChange = { nl = it; nlMsg = null },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = C.Text),
                            cursorBrush = SolidColor(C.Accent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { applyNl() }),
                        )
                    }
                    nlMsg?.let { Text(it, color = if (it.startsWith("Changed")) C.Accent else C.Faint, style = MaterialTheme.typography.bodySmall) }
                }
            }

            // ---- when ----
            PropCard {
                PropRow(Glyph.CALENDAR, "Date", d.date?.let { Fmt.date(it, today) } ?: "None", d.date != null, onClick = { pickDate = true },
                    trailing = {
                        if (d.date != null) ClearX { d = d.copy(date = null, time = null, rule = null, reminders = emptyList()); showRepeat = false }
                    },
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MiniChip("Today", d.date == today) { d = d.copy(date = today) }
                        MiniChip("Tomorrow", d.date == today.plusDays(1)) { d = d.copy(date = today.plusDays(1)) }
                        MiniChip("Next week", d.date == today.plusDays(7)) { d = d.copy(date = today.plusDays(7)) }
                    }
                }
                PropDivider()
                PropRow(Glyph.CLOCK, "Time", d.time?.let { Fmt.time(it, is24) } ?: "None", d.time != null,
                    onClick = { if (d.date == null) d = d.copy(date = today); pickTime = true },
                    trailing = { if (d.time != null) ClearX { d = d.copy(time = null) } },
                )
                if (moreOpen) {
                PropDivider()
                PropRow(Glyph.REPEAT, "Repeat", d.rule?.describe() ?: "Never", d.rule != null,
                    onClick = null,
                    trailing = {
                        SoftSwitch(d.rule != null) { on ->
                            if (on) {
                                val date = d.date ?: today
                                val rule = Recurrence()
                                d = d.copy(date = RecurrenceCalc.firstOccurrence(date, rule), rule = rule)
                                showRepeat = true
                            } else {
                                d = d.copy(rule = null)
                                showRepeat = false
                            }
                        }
                    },
                    expanded = d.rule != null && showRepeat,
                ) {
                    val r = d.rule
                    if (r != null && showRepeat) {
                        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Surface).border(1.dp, C.Stroke, RoundedCornerShape(16.dp)).padding(12.dp)) {
                            RepeatBuilder(r, d.date ?: today) { nr ->
                                val date = d.date ?: today
                                d = d.copy(rule = nr, date = if (nr.unit == RepeatUnit.WEEK && date.dayOfWeek !in nr.weekDays && nr.weekDays.isNotEmpty()) RecurrenceCalc.firstOccurrence(date, nr) else date)
                            }
                        }
                    }
                }
                }
                PropDivider()
                PropRow(
                    Glyph.BELL, "Reminders",
                    when {
                        d.date == null -> "Needs a date"
                        d.reminders.isEmpty() -> "None"
                        else -> d.reminders.sorted().take(2).joinToString(", ") { Fmt.offsetLabel(it) } + (if (d.reminders.size > 2) " +${d.reminders.size - 2}" else "")
                    },
                    d.reminders.isNotEmpty(),
                    onClick = if (d.date != null) ({ remindersOpen = !remindersOpen }) else null,
                    expanded = remindersOpen && d.date != null,
                ) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val all = (OFFSET_PRESETS + d.reminders).distinct().sorted()
                        all.forEach { off ->
                            val on = off in d.reminders
                            MiniChip(Fmt.offsetLabel(off), on) { d = d.copy(reminders = if (on) d.reminders - off else d.reminders + off) }
                        }
                        MiniChip("+ Custom", false) { customOffset = true }
                    }
                    if (d.time == null && d.reminders.isNotEmpty()) {
                        Text("No time set, so reminders count from your default reminder time.", color = C.Faint, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
                    }
                }
                if (moreOpen) {
                PropDivider()
                PropRow(
                    Glyph.TIMER, "Takes about", d.durationMin?.let { durText(it * 60) } ?: "Not set", d.durationMin != null,
                    onClick = { durationOpen = !durationOpen }, expanded = durationOpen,
                ) {
                    val presets = listOf(15, 25, 30, 45, 60, 90, 120)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        MiniChip("None", d.durationMin == null) { d = d.copy(durationMin = null) }
                        presets.forEach { m -> MiniChip(durText(m * 60), d.durationMin == m) { d = d.copy(durationMin = m) } }
                        val c = d.durationMin
                        if (c != null && c !in presets) MiniChip(durText(c * 60), true) { customLength = true }
                        MiniChip("+ Custom", false) { customLength = true }
                    }
                    if (d.durationMin != null) Text("Used for calendar blocks and as the length of a focus session.", color = C.Faint, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
                }
                }
            }

            // ---- details ----
            PropCard {
                PropRow(Glyph.FLAG, "Priority", "", d.priority != 0, onClick = null, trailing = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        listOf(0, 1, 2, 3).forEach { pr ->
                            val on = d.priority == pr
                            val col = if (pr == 0) C.Dim else priorityColor(pr)
                            Box(
                                Modifier.height(32.dp).clip(CircleShape)
                                    .background(if (on) col.copy(alpha = 0.18f) else Color.Transparent)
                                    .border(1.dp, if (on) col.copy(alpha = 0.6f) else Color.Transparent, CircleShape)
                                    .tap { d = d.copy(priority = pr) }.padding(horizontal = 9.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (pr == 0) Text("None", color = if (on) C.Text else C.Faint, style = MaterialTheme.typography.labelMedium)
                                else Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Box(Modifier.size(8.dp).clip(CircleShape).background(col))
                                    if (on) Text(priorityLabel(pr), color = col, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                    }
                })
                if (!d.isEvent && moreOpen) {
                    PropDivider()
                    val cur = projects.firstOrNull { it.uuid == d.projectUuid }
                    PropRow(
                        Glyph.FOLDER, "Project", cur?.name ?: "None", cur != null,
                        onClick = { projectOpen = !projectOpen }, expanded = projectOpen,
                        dot = cur?.let { Color(it.color) },
                    ) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            MiniChip("None", d.projectUuid == null) { d = d.copy(projectUuid = null) }
                            projects.forEach { pr ->
                                MiniChip(pr.name, d.projectUuid == pr.uuid, Color(pr.color)) { d = d.copy(projectUuid = pr.uuid) }
                            }
                            MiniChip("+ New", false) { onNewProject() }
                        }
                    }
                }
                if (moreOpen) {
                PropDivider()
                PropRow(
                    Glyph.SHARE, "Add to phone calendar",
                    if (d.date == null) "Pick a date first" else "",
                    d.addToCalendar && d.date != null, onClick = null,
                    trailing = {
                        SoftSwitch(d.addToCalendar && d.date != null) { on ->
                            if (on && d.date == null) return@SoftSwitch
                            if (on && !calendarGranted) onRequestCalendar()
                            d = d.copy(addToCalendar = on)
                        }
                    },
                )
                }
            }

            if (!moreOpen) {
                Text(
                    "More options: repeat, length, project, phone calendar",
                    color = C.Accent, style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).tap { moreOpen = true }.padding(vertical = 12.dp, horizontal = 4.dp),
                )
            }

            if (!d.isEvent && moreOpen && d.projectUuid != null && d.rule == null) {
                Field("Steps") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        subs.forEachIndexed { i, sd ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(
                                    Modifier.size(22.dp).clip(CircleShape)
                                        .background(if (sd.done) C.Accent else Color.Transparent)
                                        .border(1.5.dp, if (sd.done) C.Accent else C.Ring, CircleShape)
                                        .tap { subs = subs.toMutableList().also { it[i] = sd.copy(done = !sd.done) } },
                                    contentAlignment = Alignment.Center,
                                ) { if (sd.done) GlyphIcon(Glyph.CHECK_CIRCLE, C.AccentOn, size = 16.dp) }
                                Text(
                                    sd.title, color = if (sd.done) C.Faint else C.Text, style = MaterialTheme.typography.bodyMedium,
                                    textDecoration = if (sd.done) androidx.compose.ui.text.style.TextDecoration.LineThrough else null,
                                    modifier = Modifier.weight(1f),
                                )
                                Box(Modifier.size(48.dp).clip(CircleShape).tap { subs = subs.toMutableList().also { it.removeAt(i) } }, contentAlignment = Alignment.Center) {
                                    GlyphIcon(Glyph.CLOSE, C.Dim, size = 16.dp)
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlyphIcon(Glyph.PLUS, C.Dim, size = 22.dp)
                            Box(Modifier.weight(1f)) {
                                if (newSub.isEmpty()) Text("Add a step", color = C.Faint, style = MaterialTheme.typography.bodyMedium)
                                BasicTextField(
                                    value = newSub,
                                    onValueChange = { newSub = it },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(color = C.Text),
                                    cursorBrush = SolidColor(C.Accent),
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(onDone = {
                                        if (newSub.isNotBlank()) { subs = subs + com.bobby.cadence.data.SubDraft(null, newSub.trim()); newSub = "" }
                                    }),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                        }
                    }
                }
            }

        }
        // the buttons stay in view above the keyboard while the form scrolls
        Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp).padding(top = 8.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (onDelete != null) {
                    Box(
                        Modifier.size(48.dp).clip(CircleShape).background(C.High.copy(alpha = 0.14f)).tap { onDelete() },
                        contentAlignment = Alignment.Center,
                    ) { GlyphIcon(Glyph.TRASH, C.High, size = 22.dp) }
                }
                if (!isNew) {
                    Text(
                        "Duplicate", color = C.Dim, style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.height(48.dp).clip(CircleShape).background(C.SurfaceHi)
                            .tap {
                                // a fresh task with the same content: nothing that says "done", no old date
                                val keepDate = d.date?.takeIf { !it.isBefore(today) }
                                onSave(
                                    Draft(
                                        title = d.title, notes = d.notes, date = keepDate, time = if (keepDate != null) d.time else null,
                                        priority = d.priority, reminders = if (keepDate != null) d.reminders else emptyList(),
                                        rule = if (keepDate != null) d.rule else null, durationMin = d.durationMin, isEvent = d.isEvent,
                                        projectUuid = d.projectUuid,
                                        subtasks = if (d.projectUuid != null && d.rule == null) subs.map { com.bobby.cadence.data.SubDraft(null, it.title, false) } else null,
                                    ),
                                )
                            }.padding(horizontal = 18.dp).wrapContentHeight(Alignment.CenterVertically),
                    )
                }
                Spacer(Modifier.weight(1f))
                val ok = d.title.isNotBlank()
                Box(
                    Modifier.height(48.dp).clip(CircleShape).accentFillIf(ok, CircleShape)
                        .tap(enabled = ok) {
                            val steps = if (d.projectUuid != null && d.rule == null) subs + listOfNotNull(if (newSub.isNotBlank()) com.bobby.cadence.data.SubDraft(null, newSub.trim()) else null) else emptyList()
                            EditorDraft.clear(ctx)
                            onSave(d.copy(subtasks = steps))
                        }.padding(horizontal = 36.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(if (isNew) (if (d.isEvent) "Add event" else "Add task") else "Save", color = if (ok) C.AccentOn else C.Faint, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                }
            }
        }
        }
    }

    if (confirmDiscard) AlertDialog(
        onDismissRequest = { confirmDiscard = false },
        containerColor = C.SurfaceHi,
        title = { Text(if (isNew) "Keep this as a draft?" else "Discard your changes?", color = C.Text) },
        text = { Text(if (isNew) "The title and notes will be here next time you add a task." else "This task has changes that are not saved.", color = C.Dim) },
        confirmButton = {
            TextButton(onClick = { confirmDiscard = false; if (isNew && !d.isEvent) EditorDraft.save(ctx, d.title, d.notes); onDismiss() }) {
                Text(if (isNew) "Keep draft" else "Discard", color = if (isNew) C.Accent else C.High)
            }
        },
        dismissButton = {
            TextButton(onClick = { confirmDiscard = false; if (isNew) { EditorDraft.clear(ctx); onDismiss() } }) {
                Text(if (isNew) "Discard" else "Keep editing", color = C.Dim)
            }
        },
    )
    if (pickDate) DatePickDialog(d.date, onDismiss = { pickDate = false }) { picked -> d = d.copy(date = picked) }
    if (pickTime) TimePickDialog(d.time, is24, onDismiss = { pickTime = false }) { picked ->
        d = d.copy(time = picked, reminders = if (d.reminders.isEmpty() && defaultReminders.isNotEmpty() && isNew) defaultReminders else d.reminders)
    }
    if (customLength) CustomOffsetDialog(
        onDismiss = { customLength = false }, title = "Takes about", confirm = "Set", units = listOf("minutes", "hours"),
    ) { minutes -> d = d.copy(durationMin = minutes.coerceAtMost(720)) }
    if (customOffset) CustomOffsetDialog(onDismiss = { customOffset = false }) { minutes ->
        if (minutes !in d.reminders) d = d.copy(reminders = d.reminders + minutes)
    }
}

// ---------------------------------------------------------------------------------------------
// Compact property rows
// ---------------------------------------------------------------------------------------------

@Composable
private fun PropCard(content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(C.SurfaceHi).border(1.dp, C.Stroke, RoundedCornerShape(20.dp)), content = content)
}

@Composable
private fun PropDivider() {
    Box(Modifier.padding(start = 46.dp).fillMaxWidth().height(1.dp).background(C.Stroke))
}

@Composable
private fun ClearX(onClick: () -> Unit) {
    Box(Modifier.size(48.dp).clip(CircleShape).tap(onClick = onClick), contentAlignment = Alignment.Center) {
        GlyphIcon(Glyph.CLOSE, C.Faint, size = 16.dp)
    }
}

/** A small option chip, quieter than [Pill], for choices that sit inside a row. */
@Composable
private fun MiniChip(text: String, selected: Boolean, color: Color = C.Accent, onClick: () -> Unit) {
    Box(
        Modifier.clip(CircleShape)
            .background(if (selected) color.copy(alpha = 0.16f) else C.Surface)
            .border(1.dp, if (selected) color.copy(alpha = 0.55f) else C.Stroke, CircleShape)
            .tap(onClick = onClick).padding(horizontal = 12.dp, vertical = 6.dp),
    ) { Text(text, color = if (selected) color else C.Dim, style = MaterialTheme.typography.labelMedium, maxLines = 1) }
}

/** One line of the editor: an icon, a label, the current value, and optionally more options underneath. */
@Composable
private fun PropRow(
    icon: Glyph,
    label: String,
    value: String,
    active: Boolean,
    onClick: (() -> Unit)?,
    trailing: (@Composable () -> Unit)? = null,
    expanded: Boolean = true,
    dot: Color? = null,
    below: (@Composable ColumnScope.() -> Unit)? = null,
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 52.dp)
                .let { if (onClick != null) it.tap(onClick = onClick) else it }
                .padding(start = 14.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlyphIcon(icon, if (active) C.Accent else C.Dim, size = 20.dp)
            Spacer(Modifier.width(12.dp))
            Text(label, color = C.Text, style = MaterialTheme.typography.bodyLarge, maxLines = 1)
            // the value fills the middle and hugs the right edge; with no value a spacer keeps the controls at the right
            if (value.isEmpty()) Spacer(Modifier.weight(1f))
            else {
                if (dot != null) Spacer(Modifier.weight(1f))
                if (dot != null) Box(Modifier.padding(end = 6.dp).size(9.dp).clip(CircleShape).background(dot))
                Text(
                    value, color = if (active) C.Accent else C.Faint, style = MaterialTheme.typography.bodyMedium,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.End,
                    modifier = if (dot != null) Modifier.padding(start = 8.dp) else Modifier.weight(1f).padding(start = 12.dp),
                )
            }
            if (trailing != null) { Spacer(Modifier.width(12.dp)); trailing.invoke() }
        }
        if (below != null && expanded) Column(Modifier.fillMaxWidth().padding(start = 14.dp, end = 12.dp, bottom = 12.dp)) { below() }
    }
}

@Composable
internal fun CustomOffsetDialog(
    onDismiss: () -> Unit,
    title: String = "Remind me before",
    confirm: String = "Add",
    units: List<String> = listOf("minutes", "hours", "days"),
    onPick: (Int) -> Unit,
) {
    var text by remember { mutableStateOf("") }
    var unit by remember { mutableStateOf(0) } // 0 min, 1 hour, 2 day
    val factor = intArrayOf(1, 60, 1440)[unit]
    val n = text.toIntOrNull()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = C.SurfaceHi,
        title = { Text(title, color = C.Text, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Surface).border(1.dp, C.Stroke, RoundedCornerShape(14.dp)).padding(14.dp)) {
                    if (text.isEmpty()) Text("Amount", color = C.Faint)
                    BasicTextField(
                        value = text,
                        onValueChange = { v -> if (v.length <= 3 && v.all { it.isDigit() }) text = v },
                        textStyle = MaterialTheme.typography.titleMedium.copy(color = C.Text),
                        cursorBrush = SolidColor(C.Accent),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    units.forEachIndexed { i, l -> Pill(l, selected = unit == i) { unit = i } }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = n != null && n > 0, onClick = { onPick(n!! * factor); onDismiss() }) { Text(confirm, color = C.Accent) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = C.Dim) } },
    )
}

/** The title and notes of a new task that was not saved, kept on the phone only (P1 T04). */
internal object EditorDraft {
    private fun sp(ctx: Context) = ctx.getSharedPreferences("cadence_editor_draft", Context.MODE_PRIVATE)
    fun save(ctx: Context, title: String, notes: String) {
        if (title.isBlank() && notes.isBlank()) clear(ctx)
        else sp(ctx).edit().putString("title", title).putString("notes", notes).apply()
    }
    fun load(ctx: Context): Pair<String, String>? {
        val t = sp(ctx).getString("title", "").orEmpty()
        val n = sp(ctx).getString("notes", "").orEmpty()
        return if (t.isBlank() && n.isBlank()) null else t to n
    }
    fun clear(ctx: Context) { sp(ctx).edit().clear().apply() }
}
