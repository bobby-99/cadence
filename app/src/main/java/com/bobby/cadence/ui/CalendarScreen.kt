package com.bobby.cadence.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.focusRequester
import androidx.compose.animation.animateContentSize
import androidx.compose.material.icons.filled.Search
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.PaddingValues
import com.bobby.cadence.data.CalendarBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId
import com.bobby.cadence.data.Fmt
import com.bobby.cadence.data.Task
import com.bobby.cadence.data.date
import com.bobby.cadence.data.time
import java.time.DayOfWeek
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import com.bobby.cadence.data.rule
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.zIndex
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.composed
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    allTasks: List<Task>,
    today: LocalDate,
    weekStartMonday: Boolean,
    is24: Boolean,
    selected: LocalDate,
    showDeviceEvents: Boolean,
    hiddenCalendars: Set<Long>,
    settings: com.bobby.cadence.data.AppSettings,
    onSettings: ((com.bobby.cadence.data.AppSettings) -> com.bobby.cadence.data.AppSettings) -> Unit,
    onSelect: (LocalDate) -> Unit,
    onClose: () -> Unit,
    onAddForDay: (LocalDate) -> Unit,
    onAddEventForDay: (LocalDate) -> Unit,
    onShowInList: (LocalDate) -> Unit,
    onToggle: (Task) -> Unit,
    projects: List<com.bobby.cadence.data.Project> = emptyList(),
    onOpen: (Task) -> Unit,
    onMoveTask: (Task, LocalDate) -> Unit = { _, _ -> },
    onMoveDeviceEvent: (CalendarBridge.DeviceEvent, LocalDate, () -> Unit) -> Unit = { _, _, _ -> },
) {
    val ctx = LocalContext.current
    val haptic = LocalHapticFeedback.current
    // ---- touch and hold a row in the day list, drag it onto a date in the grid ----
    var drag by remember { mutableStateOf<DragItem?>(null) }
    var dragPos by remember { mutableStateOf(Offset.Zero) }
    var rootOrigin by remember { mutableStateOf(Offset.Zero) }
    var hoverDate by remember { mutableStateOf<LocalDate?>(null) }
    var navHover by remember { mutableIntStateOf(0) }
    var suppressUntil by remember { mutableLongStateOf(0L) }
    var reload by remember { mutableIntStateOf(0) }
    var prevBounds by remember { mutableStateOf(Rect.Zero) }
    var nextBounds by remember { mutableStateOf(Rect.Zero) }
    // what the calendar shows comes from the settings, so it is the same after the app is closed and reopened
    val hideRepeating = settings.calHideRepeating
    val hideCompleted = settings.calHideCompleted
    val todayNow = LocalDate.now()
    // Repeating filter ON: every open repeat shows. OFF: no repeats and no projected dots, except today's
    // own occurrence. A repeat marked done stays on the date it was due.
    val tasks = remember(allTasks, hideRepeating, hideCompleted) {
        // a finished repeat is kept out of this list so it projects no future dots; it is shown on its own date below
        allTasks.filter { !(it.rule != null && it.completed) && !(hideRepeating && it.rule != null) && !(hideCompleted && it.completed) }
    }
    val todaysRepeats = remember(allTasks, hideRepeating, todayNow) {
        if (hideRepeating) allTasks.filter { it.rule != null && !it.completed && it.date == todayNow } else emptyList()
    }
    // a finished repeating task stays on the date it was due, even when it was done late (it adds no dots into the future)
    val doneRepeats = remember(allTasks, hideRepeating, hideCompleted) {
        if (!hideRepeating && !hideCompleted) allTasks.filter { it.rule != null && it.completed } else emptyList()
    }
    val filtersOn = hideRepeating || hideCompleted || !showDeviceEvents
    var showFilter by remember { mutableStateOf(false) }
    var showAgenda by remember { mutableStateOf(false) }
    if (showAgenda) AgendaSheet(allTasks, today, is24, onOpen = { showAgenda = false; onOpen(it) }, onDismiss = { showAgenda = false })
    var month by remember { mutableStateOf(YearMonth.from(selected)) }
    var forward by remember { mutableStateOf(true) }
    var searching by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    val monthView = !settings.calWeekView
    val searchFocus = remember { androidx.compose.ui.focus.FocusRequester() }

    fun goto(m: YearMonth) {
        forward = m.isAfter(month)
        month = m
    }

    val first = month.atDay(1)
    val lead = if (weekStartMonday) first.dayOfWeek.value - 1 else first.dayOfWeek.value % 7
    val gridStart = first.minusDays(lead.toLong())
    val gridEnd = gridStart.plusDays(41)
    val marks = remember(tasks, todaysRepeats, doneRepeats, month) {
        // today's repeat is drawn as an ordinary task here so it adds a dot for today but projects nothing
        TaskLogic.marks(tasks + todaysRepeats.filter { r -> tasks.none { it.id == r.id } }.map { it.copy(recurrence = null) } + doneRepeats.map { it.copy(recurrence = null) }, gridStart, gridEnd)
    }

    // events from the phone calendar (read only); events Cadence wrote itself are hidden so nothing shows twice
    val hideIds = remember(allTasks) { allTasks.mapNotNull { it.calendarEventId }.toSet() }
    var device by remember { mutableStateOf<Map<LocalDate, List<CalendarBridge.DeviceEvent>>>(emptyMap()) }
    LaunchedEffect(month, showDeviceEvents, hideIds, hiddenCalendars, reload) {
        device = if (showDeviceEvents && CalendarBridge.canRead(ctx)) {
            withContext(Dispatchers.IO) { CalendarBridge.byDay(ctx, gridStart, gridEnd, hideIds, hiddenCalendars) }
        } else emptyMap()
    }

    val dayTasks = remember(tasks, todaysRepeats, doneRepeats, selected) {
        (tasks + todaysRepeats.filter { r -> tasks.none { it.id == r.id } } + doneRepeats).filter { it.date == selected }.sortedWith(
            compareBy<Task> { it.completed }.thenBy { it.dueTime ?: -1 }.thenByDescending { it.priority },
        )
    }
    val projected = remember(tasks, selected) { TaskLogic.projectedOn(tasks, selected) }
    val dayEvents = device[selected].orEmpty()

    // one timeline: all-day first, then by time
    var nowMin by remember { mutableStateOf(java.time.LocalTime.now().let { it.hour * 60 + it.minute }) }
    LaunchedEffect(Unit) {
        while (true) {
            nowMin = java.time.LocalTime.now().let { it.hour * 60 + it.minute }
            kotlinx.coroutines.delay(30_000)
        }
    }
    val rows = remember(dayTasks, projected, dayEvents, selected == today, nowMin) {
        val zone = ZoneId.systemDefault()
        val out = ArrayList<TLRow>()
        dayTasks.forEach { out += TLRow(it.dueTime ?: -1, 0, task = it) }
        projected.forEach { out += TLRow(it.dueTime ?: -1, 1, task = it, faded = true) }
        dayEvents.forEach { e ->
            val m = if (e.allDay) -1 else Instant.ofEpochMilli(e.begin).atZone(zone).let { it.hour * 60 + it.minute }
            out += TLRow(m, 2, event = e)
        }
        if (selected == today) out += TLRow(nowMin, -1, now = true)
        out.sortedWith(compareBy<TLRow> { it.minutes }.thenBy { it.order })
    }

    val cellBounds = remember(month, monthView) { HashMap<LocalDate, Rect>() }
    // hovering over the previous or next month button while dragging turns the page
    LaunchedEffect(navHover, drag != null, month) {
        while (drag != null && navHover != 0) {
            kotlinx.coroutines.delay(650)
            if (drag != null && navHover != 0) goto(month.plusMonths(navHover.toLong()))
        }
    }
    fun hit(pos: Offset) {
        dragPos = pos
        hoverDate = cellBounds.entries.firstOrNull { it.value.contains(pos) }?.key
        navHover = if (prevBounds.contains(pos)) -1 else if (nextBounds.contains(pos)) 1 else 0
    }
    fun startDrag(item: DragItem, pos: Offset) {
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        drag = item
        hit(pos)
    }
    fun endDrag(drop: Boolean) {
        val d = drag
        val target = hoverDate
        drag = null; hoverDate = null; navHover = 0
        suppressUntil = System.currentTimeMillis() + 500L
        if (!drop || d == null || target == null || target == d.from) return
        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        if (d.task != null) onMoveTask(d.task, target)
        else if (d.event != null) onMoveDeviceEvent(d.event, target) { reload++ }
    }
    fun canOpen() = drag == null && System.currentTimeMillis() >= suppressUntil

    BoxWithConstraints(Modifier.fillMaxSize().background(C.Bg).onGloballyPositioned { rootOrigin = it.positionInRoot() }) {
    // Short screens (small phones, big text, 3-button navigation): shrink the month grid and fall back to the
    // week strip before the day list would run out of room. The two add buttons sit in their own row below the list.
    val availH = maxHeight - WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val tight = availH < 560.dp
    val showMonth = monthView && !tight
    val cellH = ((availH - 333.dp - 190.dp) / 6).coerceIn(36.dp, 48.dp)
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        PageTopRow("Calendar") {
            IconTap(Glyph.TUNE, "Filter the calendar", { showFilter = true }, tint = if (filtersOn) C.Text else C.Accent)
            Spacer(Modifier.width(8.dp))
            IconTap(Glyph.SEARCH, "Search", { searching = !searching; query = "" }, tint = if (searching) C.Text else C.Accent)
        }

        Row(Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(month.year.toString(), color = C.Accent, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Text(
                    month.month.getDisplayName(TextStyle.FULL, Locale.getDefault()),
                    color = C.Text, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.ExtraBold,
                )
            }
            if (selected != today || month != YearMonth.from(today)) {
                Box(
                    Modifier.padding(end = 8.dp).height(34.dp).clip(CircleShape).border(1.dp, C.Stroke, CircleShape)
                        .tap { goto(YearMonth.from(today)); onSelect(today) }.padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) { Text("Today", color = C.Accent, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold) }
            }
            Box(Modifier.onGloballyPositioned { prevBounds = it.boundsInRoot() }) { NavBtn("‹", hot = navHover < 0) { goto(month.minusMonths(1)) } }
            Spacer(Modifier.size(6.dp))
            Box(Modifier.onGloballyPositioned { nextBounds = it.boundsInRoot() }) { NavBtn("›", hot = navHover > 0) { goto(month.plusMonths(1)) } }
        }

        // one labelled switch for how the calendar is shown; Agenda opens the next 14 days as a list
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 10.dp).height(38.dp).clip(RoundedCornerShape(12.dp))
                .background(C.Surface).border(1.dp, C.Stroke, RoundedCornerShape(12.dp)),
        ) {
            @Composable fun Seg(label: String, on: Boolean, onClick: () -> Unit) {
                Box(
                    Modifier.weight(1f).fillMaxHeight().padding(3.dp).clip(RoundedCornerShape(9.dp))
                        .background(if (on) C.Accent.copy(alpha = 0.18f) else Color.Transparent).tap { onClick() },
                    contentAlignment = Alignment.Center,
                ) { Text(label, color = if (on) C.Accent else C.Dim, style = MaterialTheme.typography.labelLarge, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium, maxLines = 1) }
            }
            Seg("Month", monthView) { onSettings { it.copy(calWeekView = false) } }
            Seg("Week", !monthView) { onSettings { it.copy(calWeekView = true) } }
            Seg("Agenda", false) { showAgenda = true }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth().padding(horizontal = 22.dp)) {
            val days = if (weekStartMonday) DayOfWeek.entries else listOf(DayOfWeek.SUNDAY) + DayOfWeek.entries.dropLast(1)
            days.forEach {
                Text(
                    it.getDisplayName(TextStyle.NARROW, Locale.getDefault()).uppercase(),
                    color = C.Dim, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f).padding(vertical = 6.dp),
                )
            }
        }

        AnimatedContent(
            targetState = month,
            transitionSpec = {
                val dir = if (forward) 1 else -1
                (slideInHorizontally(tween(220)) { it * dir / 3 } + fadeIn(tween(220))) togetherWith
                    (slideOutHorizontally(tween(220)) { -it * dir / 3 } + fadeOut(tween(120)))
            },
            label = "month",
            modifier = Modifier.padding(horizontal = 22.dp).pointerInput(month) {
                var total = 0f
                detectHorizontalDragGestures(
                    onDragStart = { total = 0f },
                    onDragEnd = {
                        if (total > 90f) goto(month.minusMonths(1)) else if (total < -90f) goto(month.plusMonths(1))
                    },
                ) { _, delta -> total += delta }
            },
        ) { m ->
            val mFirst = m.atDay(1)
            val mLead = if (weekStartMonday) mFirst.dayOfWeek.value - 1 else mFirst.dayOfWeek.value % 7
            val start = mFirst.minusDays(mLead.toLong())
            Column(
                Modifier.animateContentSize(androidx.compose.animation.core.tween(240)).drawBehind {
                    // a very thin grid so each date has its own cell
                    val line = C.Overlay.copy(alpha = 0.10f)
                    val w = maxOf(0.5.dp.toPx(), 1f)
                    val rowsShown = if (showMonth) 6 else 1
                    for (i in 1 until rowsShown) drawLine(line, Offset(0f, size.height * i / rowsShown), Offset(size.width, size.height * i / rowsShown), w)
                    for (i in 1 until 7) drawLine(line, Offset(size.width * i / 7, 0f), Offset(size.width * i / 7, size.height), w)
                },
            ) {
                val selWeek = ((selected.toEpochDay() - start.toEpochDay()) / 7).toInt()
                for (week in 0 until 6) {
                    if (!showMonth && week != selWeek.coerceIn(0, 5)) continue
                    Row(Modifier.fillMaxWidth()) {
                        for (i in 0 until 7) {
                            val date = start.plusDays((week * 7 + i).toLong())
                            DayCell(
                                date = date,
                                inMonth = YearMonth.from(date) == m,
                                isToday = date == today,
                                isSelected = date == selected,
                                mark = marks[date],
                                deviceCount = device[date]?.size ?: 0,
                                cellHeight = cellH,
                                modifier = Modifier.weight(1f).onGloballyPositioned { cellBounds[date] = it.boundsInRoot() },
                                dropHover = drag != null && hoverDate == date && date != drag?.from,
                                onClick = { onSelect(date); if (YearMonth.from(date) != m) goto(YearMonth.from(date)) },
                            )
                        }
                    }
                }
            }
        }

        // what the little marks under a date mean (not only colour: filled, ring and size differ)
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            @Composable fun Key(text: String, mark: @Composable () -> Unit) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    mark()
                    Text(text, color = C.Dim, style = MaterialTheme.typography.labelSmall, maxLines = 1)
                }
            }
            Key("open") { Dot(C.Dim, 5.dp) }
            Key("high priority") { Dot(C.Accent, 5.dp) }
            Key("done") { Dot(C.Done, 5.dp) }
            Key("repeats") { Box(Modifier.size(5.dp).clip(CircleShape).border(1.dp, C.Accent, CircleShape)) }
            Key("phone") { Dot(C.Faint, 4.dp, alpha = 0.7f) }
        }

        Spacer(Modifier.height(10.dp))
        Box(Modifier.padding(horizontal = 22.dp).fillMaxWidth().height(1.dp).background(C.Stroke))

        Row(Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 24.dp), verticalAlignment = Alignment.Bottom) {
            Text(
                if (selected == today) "Today" else Fmt.dayLong(selected),
                color = C.Text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold,
                modifier = Modifier.weight(1f),
            )
            val n = dayTasks.size + projected.size
            Text(
                buildString {
                    append(if (n == 0) "No tasks" else if (n == 1) "1 task" else "$n tasks")
                    if (dayEvents.isNotEmpty()) append(" · ${dayEvents.size} event" + if (dayEvents.size == 1) "" else "s")
                },
                color = C.Dim, style = MaterialTheme.typography.bodySmall,
            )
        }

        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (rows.isEmpty()) {
                // sized to fit the room that is left under the grid, above the Task and Event buttons
                Column(
                    Modifier.fillMaxSize().padding(start = 32.dp, end = 32.dp, bottom = 84.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text("A free day", color = C.Text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Nothing planned for ${Fmt.date(selected, today).lowercase()}.",
                        color = C.Dim, style = MaterialTheme.typography.bodyMedium, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            } else {
                val dayList = rememberLazyListState()
                LazyColumn(
                    state = dayList,
                    modifier = Modifier.edgeFade(dayList),
                    contentPadding = PaddingValues(start = 22.dp, end = 22.dp, top = 18.dp, bottom = 16.dp),
                ) {
                    items(rows.size) { i ->
                        val r = rows[i]
                        if (r.now) {
                            NowRow(is24 = is24, minutes = r.minutes)
                            return@items
                        }
                        TimelineRow(
                            minutes = r.minutes, is24 = is24, last = i == rows.lastIndex,
                            dot = when {
                                r.event != null -> TLDot.RING
                                r.task != null && r.task.isEvent -> TLDot.RING
                                r.task != null && r.task.completed -> TLDot.DONE
                                r.faded -> TLDot.RING
                                r.minutes >= 0 -> TLDot.FILLED
                                else -> TLDot.RING
                            },
                            highlight = r.task != null && !r.faded && r.minutes >= 0 && !r.task.completed,
                        ) {
                            val t = r.task
                            if (t != null) {
                                val movable = !t.completed && !r.faded
                                Row(
                                    Modifier.fillMaxWidth()
                                        .alpha(if (drag?.task?.id == t.id) 0.3f else 1f)
                                        .dragSource(movable, { startDrag(DragItem(t.title, t, null, selected), it) }, { hit(it) }, { endDrag(true) }, { endDrag(false) })
                                        .tap { if (canOpen()) onOpen(t) }.padding(bottom = 24.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Column(Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (t.isEvent) {
                                                Box(Modifier.size(3.dp, 16.dp).clip(RoundedCornerShape(2.dp)).background(C.Accent.copy(alpha = 0.9f)))
                                                Spacer(Modifier.width(8.dp))
                                            }
                                        Text(
                                            t.title,
                                            color = if (t.completed || r.faded) C.Dim else C.Text,
                                            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                                            maxLines = 2, overflow = TextOverflow.Ellipsis,
                                            textDecoration = if (t.completed) androidx.compose.ui.text.style.TextDecoration.LineThrough else null,
                                            modifier = Modifier.weight(1f, fill = false),
                                        )
                                        // the project it belongs to, very quietly
                                        val proj = t.projectUuid?.let { id -> projects.firstOrNull { it.uuid == id } }
                                        if (proj != null) Text(
                                            proj.name, color = C.Faint.copy(alpha = 0.8f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(start = 8.dp).widthIn(max = 96.dp),
                                        )
                                        }
                                        val dur = t.durationMin
                                        val tm = t.time
                                        if (t.isEvent && tm == null) Text("All day", color = C.Faint, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 11.dp))
                                        if (dur != null) Text(
                                            (if (tm != null) Fmt.time(tm, is24) + " \u2013 " + Fmt.time(tm.plusMinutes(dur.toLong()), is24) + "  \u00B7  " else "") + durText(dur * 60),
                                            color = C.Faint, style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                    if (t.isEvent) {
                                        Text("event", color = C.Faint, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(start = 12.dp))
                                    } else if (!r.faded) {
                                        Text(
                                            if (t.completed) "Undo" else "Done",
                                            color = C.Accent, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(start = 12.dp).tap { if (canOpen()) onToggle(t) }.padding(vertical = 2.dp),
                                        )
                                    } else {
                                        Text("repeats", color = C.Faint, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(start = 12.dp))
                                    }
                                }
                            } else {
                                val e = r.event!!
                                Column(
                                    Modifier.fillMaxWidth()
                                        .alpha(if (drag?.event?.let { it.id == e.id && it.begin == e.begin } == true) 0.3f else 1f)
                                        .dragSource(true, { startDrag(DragItem(e.title, null, e, selected), it) }, { hit(it) }, { endDrag(true) }, { endDrag(false) })
                                        .padding(bottom = 24.dp),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(Modifier.size(3.dp, 16.dp).clip(RoundedCornerShape(2.dp)).background(Color(e.color).copy(alpha = 0.9f)))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            e.title, color = C.Text, style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.SemiBold, maxLines = 2, overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Text(
                                        (if (e.allDay) "All day" else
                                            Instant.ofEpochMilli(e.begin).atZone(ZoneId.systemDefault()).toLocalTime().let { Fmt.time(it, is24) } + " \u2013 " +
                                                Instant.ofEpochMilli(e.end).atZone(ZoneId.systemDefault()).toLocalTime().let { Fmt.time(it, is24) } + "  \u00B7  ") +
                                            e.calendar.ifBlank { "Phone calendar" },
                                        color = C.Faint, style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.padding(start = 11.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

        }

        // the add buttons: their own row, so they never cover the day list
        Box(Modifier.fillMaxWidth().padding(horizontal = 22.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                AddPill("Task", filled = true) { onAddForDay(selected) }
                AddPill("Event", filled = false) { onAddEventForDay(selected) }
            }
        }
    }

    // ---- the thing being dragged, floating above the finger ----
    drag?.let { d ->
        Box(
            Modifier.offset { IntOffset((dragPos.x - rootOrigin.x).toInt() - 60.dp.roundToPx(), (dragPos.y - rootOrigin.y).toInt() - 84.dp.roundToPx()) }
                .zIndex(20f).widthIn(max = 260.dp)
                .clip(RoundedCornerShape(16.dp)).background(C.AccentCard).border(1.dp, C.AccentLine, RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Column {
                Text(d.title, color = C.Text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val to = hoverDate
                Text(
                    if (to == null || to == d.from) "Drop on a date" else "Move to " + Fmt.date(to, today),
                    color = C.Accent, style = MaterialTheme.typography.labelMedium,
                )
            }
        }
    }

    // ---- filter ----
    if (showFilter) {
        ModalBottomSheet(
            onDismissRequest = { showFilter = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = C.Surface,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 20.dp)) {
                Text("Show in calendar", color = C.Text, style = MaterialTheme.typography.titleLarge)
                Text("Remembered the next time you open the app.", color = C.Dim, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 2.dp, bottom = 10.dp))
                FilterToggle("Repeating tasks", !hideRepeating) { v -> onSettings { it.copy(calHideRepeating = !v) } }
                FilterToggle("Completed tasks", !hideCompleted) { v -> onSettings { it.copy(calHideCompleted = !v) } }
                FilterToggle("Phone calendar events", showDeviceEvents) { v -> onSettings { it.copy(showDeviceEvents = v) } }
                FilterToggle("Month view", monthView) { v -> onSettings { it.copy(calWeekView = !v) } }
            }
        }
    }

    // ---- search ----
    LaunchedEffect(searching) {
        if (searching) { kotlinx.coroutines.delay(220); runCatching { searchFocus.requestFocus() } }
    }
    androidx.compose.animation.AnimatedVisibility(
        visible = searching,
        enter = androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(160)) +
            androidx.compose.animation.slideInVertically(androidx.compose.animation.core.tween(220)) { it / 10 },
        exit = androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(120)),
    ) {
        val q = query.trim().lowercase()
        val hits = remember(q, tasks, device) {
            if (q.length < 1) emptyList() else buildList {
                tasks.filter { it.title.lowercase().contains(q) || it.notes.lowercase().contains(q) }
                    .sortedWith(compareBy({ it.date == null }, { it.date }))
                    .take(60).forEach { add(Hit(it.date, it.title, listOfNotNull(it.time?.let { tm -> Fmt.time(tm, is24) }, if (it.completed) "done" else null).joinToString(" \u00B7 "), it, false)) }
                device.values.flatten().distinctBy { it.id to it.begin }.filter { it.title.lowercase().contains(q) }.take(30).forEach {
                    val d = Instant.ofEpochMilli(it.begin).atZone(if (it.allDay) java.time.ZoneOffset.UTC else ZoneId.systemDefault()).toLocalDate()
                    add(Hit(d, it.title, it.calendar.ifBlank { "Phone calendar" }, null, true))
                }
            }
        }
        Column(
            Modifier.fillMaxSize().background(C.Bg).statusBarsPadding().padding(top = PageTop + ControlSize + 8.dp).navigationBarsPadding().padding(horizontal = 22.dp),
        ) {
            Row(
                Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(16.dp)).background(C.Surface).border(1.dp, C.Stroke, RoundedCornerShape(16.dp)).padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Default.Search, null, tint = C.Dim, modifier = Modifier.size(20.dp))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) Text("Search tasks and events", color = C.Faint, style = MaterialTheme.typography.bodyLarge)
                    BasicTextField(
                        value = query, onValueChange = { query = it }, singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(color = C.Text),
                        cursorBrush = SolidColor(C.Accent),
                        modifier = Modifier.fillMaxWidth().focusRequester(searchFocus),
                    )
                }
                if (query.isNotEmpty()) Icon(Icons.Default.Close, "Clear", tint = C.Dim, modifier = Modifier.clip(CircleShape).tap { query = "" }.padding(12.dp))
            }
            Spacer(Modifier.height(12.dp))
            if (q.isNotEmpty() && hits.isEmpty()) EmptyState("No matches", "Nothing called \"${query.trim()}\".")
            LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                items(hits.size) { i ->
                    val h = hits[i]
                    Row(
                        Modifier.fillMaxWidth().tap {
                            val d = h.date
                            if (d != null) { onSelect(d); goto(YearMonth.from(d)); searching = false; query = "" }
                            else h.task?.let { onOpen(it) }
                        }.padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Column(Modifier.width(70.dp)) {
                            Text(h.date?.let { Fmt.date(it, today) } ?: "No date", color = C.Accent, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                            if (h.device) Text("phone", color = C.Faint, style = MaterialTheme.typography.labelSmall)
                        }
                        Column(Modifier.weight(1f)) {
                            Text(h.title, color = C.Text, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (h.sub.isNotBlank()) Text(h.sub, color = C.Faint, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Hairline()
                }
            }
        }
    }
    }
}

/** One of the two add buttons at the bottom of the calendar. Task is the lit gradient, Event is its quieter twin. */
@Composable
private fun AddPill(label: String, filled: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(25.dp)
    Row(
        Modifier.height(50.dp).widthIn(min = 124.dp).clip(shape)
            .then(if (filled) Modifier.accentFill(shape) else Modifier.background(C.SurfaceTop).border(1.dp, C.AccentLine, shape))
            .tap(onClick = onClick).padding(horizontal = 22.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Default.Add, null, tint = if (filled) C.AccentOn else C.Accent, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, color = if (filled) C.AccentOn else C.Accent, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
    }
}

private data class Hit(val date: LocalDate?, val title: String, val sub: String, val task: Task?, val device: Boolean)

@Composable
private fun NowRow(is24: Boolean, minutes: Int) {
    // same two-line time as the rows around it, with room above and below so it never touches the next task
    Row(Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 18.dp).height(36.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.width(46.dp), horizontalAlignment = Alignment.End) {
            val parts = Fmt.minutes(minutes, is24).split(" ")
            Text(parts[0], color = C.Accent, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, maxLines = 1)
            if (parts.size > 1) Text(parts[1], color = C.Accent, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        }
        Box(Modifier.width(28.dp).height(26.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.size(9.dp).clip(CircleShape).background(C.Accent))
        }
        Box(Modifier.weight(1f).height(1.dp).background(C.Accent.copy(alpha = 0.5f)))
    }
}

private data class TLRow(
    val minutes: Int,
    val order: Int,
    val task: Task? = null,
    val event: CalendarBridge.DeviceEvent? = null,
    val faded: Boolean = false,
    val now: Boolean = false,
)

private enum class TLDot { FILLED, RING, DONE }

@Composable
private fun TimelineRow(minutes: Int, is24: Boolean, last: Boolean, dot: TLDot, highlight: Boolean, content: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth().height(androidx.compose.foundation.layout.IntrinsicSize.Min)) {
        Column(Modifier.width(46.dp).padding(top = 1.dp), horizontalAlignment = Alignment.End) {
            val hi = if (highlight) C.Accent else C.Dim
            if (minutes < 0) {
                Text("All", color = C.Dim, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Text("day", color = C.Dim, style = MaterialTheme.typography.labelSmall)
            } else {
                val parts = Fmt.minutes(minutes, is24).split(" ")
                Text(parts[0], color = hi, style = MaterialTheme.typography.labelMedium, fontWeight = if (highlight) FontWeight.ExtraBold else FontWeight.Bold)
                if (parts.size > 1) Text(parts[1], color = hi, style = MaterialTheme.typography.labelSmall)
            }
        }
        Box(Modifier.width(28.dp).fillMaxHeight()) {
            if (!last) Box(Modifier.padding(start = 13.dp, top = 6.dp).width(1.dp).fillMaxHeight().background(C.Rail))
            when (dot) {
                TLDot.FILLED -> Box(Modifier.padding(start = 8.dp, top = 4.dp).size(11.dp).clip(CircleShape).background(C.Accent))
                TLDot.DONE -> Box(Modifier.padding(start = 8.dp, top = 4.dp).size(11.dp).clip(CircleShape).background(C.Done))
                TLDot.RING -> Box(Modifier.padding(start = 8.dp, top = 4.dp).size(11.dp).clip(CircleShape).background(C.Bg).border(2.dp, C.Faint, CircleShape))
            }
        }
        Box(Modifier.weight(1f)) { content() }
    }
}

@Composable
private fun NavBtn(label: String, hot: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(if (hot) C.AccentSoft else C.Surface).border(1.dp, C.Stroke, RoundedCornerShape(14.dp)).tap(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(label, color = C.Text, style = MaterialTheme.typography.headlineSmall) }
}

@Composable
private fun FilterToggle(label: String, on: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(48.dp).tap { onChange(!on) },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = C.Text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        CadenceSwitch(on, onChange)
    }
}

@Composable
private fun DayCell(
    date: LocalDate,
    inMonth: Boolean,
    isToday: Boolean,
    isSelected: Boolean,
    mark: DayMark?,
    deviceCount: Int,
    modifier: Modifier,
    onClick: () -> Unit,
    cellHeight: Dp = 48.dp,
    dropHover: Boolean = false,
) {
    val compact = cellHeight < 44.dp
    Column(
        modifier.height(cellHeight).tap(onClick = onClick).semantics(mergeDescendants = true) {
            contentDescription = java.time.format.DateTimeFormatter.ofPattern("EEEE d MMMM", java.util.Locale.getDefault()).format(date) +
                (if (isToday) ", today" else "") + (if (isSelected) ", selected" else "") +
                listOfNotNull(
                    mark?.open?.takeIf { it > 0 }?.let { "$it open" }, mark?.done?.takeIf { it > 0 }?.let { "$it done" },
                    mark?.projected?.takeIf { it > 0 }?.let { "$it repeating" }, deviceCount.takeIf { it > 0 }?.let { "$it phone calendar events" },
                ).let { if (it.isEmpty()) "" else ", " + it.joinToString(", ") }
        },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        val load = ((mark?.open ?: 0) + (mark?.done ?: 0) + (mark?.projected ?: 0) + deviceCount).coerceAtMost(5)
        val target = when {
            isSelected -> C.Accent
            inMonth && load > 0 -> C.Accent.copy(alpha = 0.04f + 0.035f * load)
            else -> Color.Transparent
        }
        val bg by androidx.compose.animation.animateColorAsState(target, androidx.compose.animation.core.tween(180), label = "cellbg")
        val shape = RoundedCornerShape(13.dp)
        Box(
            Modifier.size(if (compact) 30.dp else 36.dp).clip(shape).background(bg)
                .then(if (dropHover) Modifier.border(2.dp, C.Accent, shape) else if (isToday && !isSelected) Modifier.border(1.dp, C.Accent, shape) else Modifier),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                date.dayOfMonth.toString(),
                color = when {
                    isSelected -> C.AccentOn
                    !inMonth -> C.Faint.copy(alpha = 0.6f)
                    isToday -> C.Accent
                    else -> C.Text
                },
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (isToday || isSelected) FontWeight.ExtraBold else FontWeight.SemiBold,
            )
        }
        Spacer(Modifier.height(if (compact) 1.dp else 3.dp))
        Row(Modifier.height(5.dp), horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
            if (inMonth) {
                if (mark != null) {
                    if (mark.open > 0) Dot(if (mark.high) C.Accent else C.Dim, 5.dp)
                    if (mark.done > 0 && mark.open == 0) Dot(C.Done, 5.dp)
                    if (mark.projected > 0) Box(Modifier.size(5.dp).clip(CircleShape).border(1.dp, C.Accent, CircleShape))
                }
                if (deviceCount > 0) Dot(C.Faint, 4.dp, alpha = 0.7f)
            }
        }
    }
}

/** What is being dragged: a task of Cadence's own, or an event from the phone calendar, and the day it came from. */
private class DragItem(val title: String, val task: Task?, val event: CalendarBridge.DeviceEvent?, val from: LocalDate)

/** Touch and hold, then drag: reports the finger's position in root coordinates so it can be matched to a date cell. */
private fun Modifier.dragSource(
    enabled: Boolean,
    onStart: (Offset) -> Unit,
    onMove: (Offset) -> Unit,
    onEnd: () -> Unit,
    onCancel: () -> Unit,
): Modifier = composed {
    if (!enabled) return@composed this
    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val start by rememberUpdatedState(onStart)
    val move by rememberUpdatedState(onMove)
    val end by rememberUpdatedState(onEnd)
    val cancel by rememberUpdatedState(onCancel)
    this.onGloballyPositioned { coords = it }.pointerInput(Unit) {
        detectDragGesturesAfterLongPress(
            onDragStart = { off -> coords?.let { start(it.localToRoot(off)) } },
            onDrag = { change, _ -> change.consume(); coords?.let { move(it.localToRoot(change.position)) } },
            onDragEnd = { end() },
            onDragCancel = { cancel() },
        )
    }
}
