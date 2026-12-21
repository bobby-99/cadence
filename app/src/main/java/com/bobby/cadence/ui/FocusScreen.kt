package com.bobby.cadence.ui

import androidx.activity.compose.BackHandler
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.runtime.rememberCoroutineScope
import com.bobby.cadence.alarm.NotifSounds
import com.bobby.cadence.data.TagColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bobby.cadence.alarm.FocusState
import com.bobby.cadence.data.AppSettings
import com.bobby.cadence.data.FocusSession
import com.bobby.cadence.data.Task
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

internal fun clock(ms: Long): String {
    val t = (ms / 1000L).toInt().coerceAtLeast(0)
    val h = t / 3600
    val m = (t % 3600) / 60
    val s = t % 60
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%02d:%02d".format(m, s)
}

/** "1h 25m", "45m", "30s" */
internal fun durText(seconds: Int): String {
    val m = seconds / 60
    return when {
        seconds < 60 -> "${seconds}s"
        m < 60 -> "${m}m"
        else -> "${m / 60}h" + (if (m % 60 != 0) " ${m % 60}m" else "")
    }
}

internal fun todaySeconds(sessions: List<FocusSession>, today: LocalDate): Int {
    val zone = ZoneId.systemDefault()
    return sessions.filter { Instant.ofEpochMilli(it.startedAt).atZone(zone).toLocalDate() == today }.sumOf { it.seconds }
}

private val BREAK_GREEN = Color(0xFF9BD3A5)
private val BREAK_TEAL = Color(0xFF8FC7B8)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FocusScreen(
    state: FocusState,
    settings: AppSettings,
    tasks: List<Task>,
    sessions: List<FocusSession>,
    today: LocalDate,
    linkTask: Task?,
    onClose: () -> Unit,
    onSettings: ((AppSettings) -> AppSettings) -> Unit,
    onStart: (mode: Int, tag: String, task: Task?, minutes: Int?) -> Unit,
    onToggle: () -> Unit,
    onSkip: () -> Unit,
    onStop: () -> Unit,
    onPhaseEnd: () -> Unit,
    onCompleteTask: (Task) -> Unit,
    onNote: (Long, String) -> Unit = { _, _ -> },
    onDeleteSession: (FocusSession) -> Unit,
) {
    var showInsights by remember { mutableStateOf(false) }
    var showTune by remember { mutableStateOf(false) }
    var showSound by remember { mutableStateOf(false) }
    var showGlobal by remember { mutableStateOf(false) }
    var showPicker by remember { mutableStateOf(false) }
    var newTag by remember { mutableStateOf(false) }
    var confirmStop by remember { mutableStateOf(false) }
    var linked by remember(linkTask?.id) { mutableStateOf(linkTask) }
    var tag by remember { mutableStateOf(settings.lastTag) }
    val mode = if (state.active) state.mode else settings.focusMode

    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(state) {
        while (true) {
            now = System.currentTimeMillis()
            if (state.active && state.timed && state.running && state.remaining(now) <= 0L) {
                onPhaseEnd()
                delay(1000)
            }
            delay(250)
        }
    }

    val view = LocalView.current
    val keepOn = settings.keepScreenOn && state.active && state.running
    DisposableEffect(keepOn) {
        view.keepScreenOn = keepOn
        onDispose { view.keepScreenOn = false }
    }

    BackHandler(enabled = showInsights) { showInsights = false }

    // ambient sound follows the timer: plays while a focus round runs, or while the Sound sheet is open
    val appCtx = view.context.applicationContext
    LaunchedEffect(state.active, state.running, state.phase, showSound, settings.soundTrack, settings.soundVolume, settings.soundRepeat, settings.soundTracks) {
        com.bobby.cadence.alarm.FocusSound.previewing = showSound
        com.bobby.cadence.alarm.FocusSound.sync(appCtx, state, settings)
    }

    val activeTask = if (state.active && state.taskId != 0L) tasks.firstOrNull { it.id == state.taskId } else linked
    val phaseColor = when (if (state.active) state.phase else 0) {
        1 -> BREAK_GREEN
        2 -> BREAK_TEAL
        else -> C.Accent
    }
    val idleMinutes = when (mode) { 0 -> linked?.durationMin ?: settings.focusMinFor(tag); 2 -> settings.countdownFor(tag); else -> 0 }
    val doneToday = todaySeconds(sessions, today) +
        (if (state.active && state.phase == 0) (state.elapsed(now) / 1000L).toInt() else 0)

    // while a round is active the page turns into a calm full-screen timer, on your picture if you chose one
    val calm = state.active
    // everything eases between the two looks instead of switching at once
    val calmT by animateFloatAsState(if (calm) 1f else 0f, tween(800), label = "calm")
    val ink = androidx.compose.ui.graphics.lerp(C.Text, Color.White, calmT)
    val wall = rememberFocusWallpaper(settings.focusWallpaper, settings.focusWallVer)
    LaunchedEffect(state.active) { if (state.active) FocusUi.expanded = true }
    Box(Modifier.fillMaxSize().background(C.Bg)) {
        if (calmT > 0.001f) Box(Modifier.fillMaxSize().graphicsLayer { alpha = calmT }.background(Color(0xFF0B0F14))) {
            if (wall != null) {
                Image(wall, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.38f), Color.Black.copy(alpha = 0.14f), Color.Black.copy(alpha = 0.55f)))))
            } else {
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(phaseColor.copy(alpha = 0.20f), Color(0xFF0B0F14)))))
            }
        }
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout)).navigationBarsPadding()) {
            AnimatedContent(calm, transitionSpec = { fadeIn(tween(500)) togetherWith fadeOut(tween(300)) }, label = "top-row") { isCalm ->
            if (isCalm) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (settings.focusFullscreen) Box(
                        Modifier.size(44.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f)).tap { FocusUi.expanded = !FocusUi.expanded },
                        contentAlignment = Alignment.Center,
                    ) { GlyphIcon(if (FocusUi.expanded) Glyph.SHRINK else Glyph.EXPAND, Color.White, size = 22.dp) }
                    else Spacer(Modifier.size(44.dp))
                    Row(Modifier.weight(1f), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(9.dp).clip(CircleShape).background(phaseColor))
                        Text(
                            if (state.phase == 0) "Focus" else "Break", color = Color.White.copy(alpha = 0.92f),
                            style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 8.dp),
                        )
                    }
                    Box(
                        Modifier.size(44.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.14f)).tap { showSound = true },
                        contentAlignment = Alignment.Center,
                    ) { GlyphIcon(Glyph.SOUND, Color.White, size = 22.dp) }
                }
            } else {
                PageTopRow("Focus") {
                    IconTap(Glyph.GEAR, "Focus settings", { showGlobal = true })
                    Spacer(Modifier.width(12.dp))
                    IconTap(Glyph.SOUND, "Sound", { showSound = true })
                    Spacer(Modifier.width(12.dp))
                    IconTap(Glyph.CHART, "Insights", { showInsights = true })
                }
            }
            }

            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = androidx.compose.ui.BiasAlignment(0f, calmT - 1f)) {
            Column(
                Modifier.fillMaxWidth().fadeVerticalScroll().padding(horizontal = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // what just happened, and one-tap restarts of recent setups; only while nothing is running
                val lastCard = remember(sessions, state.active, now / 60_000L) { if (state.active) null else FocusSummary.last(sessions, now, settings.dailyGoalMin) }
                var dismissedId by remember { mutableLongStateOf(-1L) }
                if (lastCard != null && lastCard.session.id != dismissedId) {
                    val ls = lastCard.session
                    val open = tasks.firstOrNull { it.id == ls.taskId && !it.completed }
                    Column(
                        Modifier.padding(top = 14.dp).fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(C.Surface).border(1.dp, C.Stroke, RoundedCornerShape(18.dp)).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text("Session done", color = C.Faint, style = MaterialTheme.typography.labelSmall)
                        Text(
                            (ls.taskTitle.ifBlank { ls.tag.ifBlank { "Focus" } }) + " \u00B7 " + durText(ls.seconds) + if (!ls.completed && ls.mode != 1) " (ended early)" else "",
                            color = C.Text, style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            "Today " + durText(lastCard.todaySec) + if (lastCard.goalMin > 0) " of " + durText(lastCard.goalMin * 60) + " goal" else "",
                            color = C.Dim, style = MaterialTheme.typography.bodyMedium,
                        )
                        var note by remember(ls.id) { mutableStateOf(ls.note) }
                        Box(Modifier.fillMaxWidth().padding(top = 4.dp).clip(RoundedCornerShape(12.dp)).background(C.SurfaceHi).padding(horizontal = 12.dp, vertical = 10.dp)) {
                            if (note.isEmpty()) Text("Add a note (optional)", color = C.Faint, style = MaterialTheme.typography.bodyMedium)
                            androidx.compose.foundation.text.BasicTextField(
                                value = note, onValueChange = { note = it.take(500) },
                                textStyle = MaterialTheme.typography.bodyMedium.copy(color = C.Text),
                                cursorBrush = androidx.compose.ui.graphics.SolidColor(C.Accent),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 4.dp)) {
                            if (note.trim() != ls.note.trim()) Pill("Save note", selected = true) { onNote(ls.id, note) }
                            if (open != null) Pill("Mark \"${open.title.take(18)}\" done", selected = true) { onCompleteTask(open); dismissedId = ls.id }
                            Pill("Dismiss") { dismissedId = ls.id }
                        }
                    }
                }
                if (!state.active && sessions.isNotEmpty()) {
                    val presets = remember(sessions) { FocusSummary.recent(sessions) }
                    if (presets.size > 1 || (presets.size == 1 && lastCard == null)) Row(
                        Modifier.padding(top = 12.dp).fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        presets.forEach { p ->
                            Pill("\u25B6 " + FocusSummary.label(p)) {
                                val t = tasks.firstOrNull { it.id == p.taskId && !it.completed }
                                onSettings { it.copy(focusMode = p.mode) }
                                onStart(p.mode, p.tag, t, p.minutes)
                            }
                        }
                    }
                }

                // mode switch, only while nothing is running
                AnimatedVisibility(!state.active, enter = fadeIn(tween(200)), exit = fadeOut(tween(120))) {
                    Row(
                        Modifier.padding(top = 18.dp).clip(CircleShape).border(1.dp, C.Stroke, CircleShape).padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        listOf(0 to "Pomodoro", 2 to "Countdown", 1 to "Open timer").forEach { (m, label) ->
                            val on = mode == m
                            Box(
                                Modifier.height(40.dp).clip(CircleShape)
                                    .background(if (on) C.AccentCard else Color.Transparent)
                                    .border(1.5.dp, if (on) C.Accent.copy(alpha = 0.55f) else Color.Transparent, CircleShape)
                                    .tap { onSettings { it.copy(focusMode = m) } }.padding(horizontal = 16.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(label, color = if (on) C.Accent else C.Dim, style = MaterialTheme.typography.titleSmall, fontWeight = if (on) FontWeight.Bold else FontWeight.Medium)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(if (state.active) 26.dp else 22.dp))

                // ---- the timer ----
                AnimatedContent(
                    targetState = mode,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(140)) },
                    label = "timer-mode",
                ) { m ->
                    if (m == 0 || m == 2) {
                        val total = if (state.active) state.plannedMs else idleMinutes * 60_000L
                        val progress = if (state.active && total > 0) (state.elapsed(now).toFloat() / total).coerceIn(0f, 1f) else 0f
                        val pomoCenter: @Composable () -> Unit = {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    if (state.active) clock(if (state.running || state.elapsedBefore > 0L) state.remaining(now) else state.plannedMs)
                                    else clock(idleMinutes * 60_000L),
                                    color = ink,
                                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 58.sp, fontFeatureSettings = "tnum"),
                                )
                                Text(
                                    when {
                                        !state.active -> if (m == 2) "COUNTDOWN" else "READY"
                                        state.phase == 0 -> if (m == 2) "COUNTDOWN" else "FOCUS"
                                        state.phase == 1 -> "SHORT BREAK"
                                        else -> "LONG BREAK"
                                    } + if (state.active && !state.running && !state.waiting) " · PAUSED" else "",
                                    color = ink.copy(alpha = 0.85f), style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                                val dots = if (m == 0) settings.cyclesUntilLong.coerceIn(1, 8) else 0
                                Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                                    for (i in 0 until dots) {
                                        val filled = state.active && i < state.cycle
                                        val current = state.active && state.phase == 0 && i == state.cycle
                                        Box(
                                            Modifier.size(9.dp).clip(CircleShape)
                                                .background(if (filled) ink else Color.Transparent)
                                                .border(1.5.dp, if (filled || current) ink else ink.copy(alpha = 0.4f), CircleShape),
                                        )
                                    }
                                }
                            }
                        }
                        val big = Modifier.widthIn(max = 340.dp).fillMaxWidth(0.88f)
                        if (settings.focusLook == 1) ClockDial(progress, phaseColor, big, ink) { pomoCenter() }
                        else GlassSphere(progress, phaseColor, big, ink, wall.takeIf { calmT > 0.5f }) { pomoCenter() }
                    } else {
                        val goal = if (state.active) state.goalMin else settings.freestyleGoalMin
                        val elapsed = if (state.active) state.elapsed(now) else 0L
                        val p = when {
                            !state.active -> 0f
                            goal > 0 -> (elapsed.toFloat() / (goal * 60_000f)).coerceIn(0f, 1f)
                            else -> (elapsed % 60_000L) / 60_000f
                        }
                        val animP by animateFloatAsState(p, tween(260, easing = LinearEasing), label = "freeRing")
                        val ringMod = Modifier.widthIn(max = 340.dp).fillMaxWidth(0.88f)
                        val openCenter: @Composable () -> Unit = {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    clock(elapsed),
                                    color = ink,
                                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 58.sp, fontFeatureSettings = "tnum"),
                                )
                                Text(
                                    when {
                                        !state.active -> "OPEN TIMER" + if (goal > 0) " \u00B7 GOAL ${durText(goal * 60)}" else ""
                                        goal > 0 && elapsed >= goal * 60_000L -> "GOAL REACHED"
                                        !state.running -> "PAUSED"
                                        else -> "FOCUSING" + if (goal > 0) " \u00B7 GOAL ${durText(goal * 60)}" else ""
                                    },
                                    color = if (calm) ink.copy(alpha = 0.85f) else C.Accent, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                        }
                        if (settings.focusLook == 1) ClockDial(animP, if (calm) phaseColor else C.Accent, ringMod, ink) { openCenter() }
                        else FocusRing(animP, C.Accent, ringMod, if (calm) Color.White else null) { openCenter() }
                    }
                }

                Spacer(Modifier.height(22.dp))

                // ---- tag + task ----
                val tagShown = if (state.active) state.tag else tag
                AnimatedVisibility(state.active, enter = fadeIn(tween(600)), exit = fadeOut(tween(150))) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (tagShown.isNotBlank()) Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(Modifier.size(10.dp).clip(CircleShape).background(Color(TagColors.argb(settings.tagColor(tagShown)))))
                            Text(tagShown, color = Color.White.copy(alpha = 0.94f), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                        if (state.taskTitle.isNotBlank()) Text(
                            state.taskTitle, color = Color.White.copy(alpha = 0.75f), style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                AnimatedVisibility(!state.active, enter = fadeIn(tween(500)), exit = fadeOut(tween(200)) + shrinkVertically(tween(300))) {
                    val newKey = "\u0000new"
                    val tagOptions = listOf("" to "No tag") + settings.focusTags.map { it to it } + (newKey to "+ New tag")
                    Card0 {
                        ChoiceRow("Tag", null, tagOptions, tag) { v -> if (v == newKey) newTag = true else tag = v }
                        Div()
                        NavRow("Task", value = linked?.let { it.title + (it.durationMin?.let { m -> " \u00B7 ${durText(m * 60)}" } ?: "") } ?: "None") { showPicker = true }
                        if (linked != null) { Div(); ActionRow("Unlink task", color = C.Dim) { linked = null } }
                        Div()
                        if (mode == 2) {
                            val presets = listOf(15, 25, 30, 45, 60, 90, 120)
                            val cur = settings.countdownFor(tag)
                            val shown = (presets + cur).distinct().sorted()
                            ChoiceRow(
                                "Length", if (tag.isNotBlank()) "Remembered for $tag" else null,
                                shown.map { it to durText(it * 60) } + (-1 to "Custom\u2026"),
                                cur,
                            ) { v ->
                                if (v == -1) showTune = true
                                else onSettings { if (tag.isBlank()) it.copy(countdownMin = v) else it.withTagCountdown(tag, v) }
                            }
                            Div()
                            NavRow("Timer settings", value = "Tags and lengths") { showTune = true }
                        } else NavRow(
                            "Timer",
                            value = if (mode == 0) "${settings.focusMinFor(tag)} \u00B7 ${settings.shortBreakMin} \u00B7 ${settings.longBreakMin} min" else "Open",
                        ) { showTune = true }
                    }
                }

                // ---- goal ----
                AnimatedVisibility(settings.dailyGoalMin > 0 && !state.active, enter = fadeIn(tween(500)), exit = fadeOut(tween(200)) + shrinkVertically(tween(300))) {
                    val frac = (doneToday / 60f / settings.dailyGoalMin).coerceIn(0f, 1f)
                    val fr by animateFloatAsState(frac, tween(400), label = "goal")
                    Column(Modifier.fillMaxWidth().padding(top = 22.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row {
                            Text("Today", color = C.Dim, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            Text(
                                "${durText(doneToday)} of ${durText(settings.dailyGoalMin * 60)}" + if (frac >= 1f) " · goal reached" else "",
                                color = if (frac >= 1f) C.Done else C.Dim, style = MaterialTheme.typography.bodySmall,
                            )
                        }
                        Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(C.SurfaceHi)) {
                            Box(Modifier.fillMaxWidth(fr).height(6.dp).clip(CircleShape).background(if (frac >= 1f) C.Done else C.Accent))
                        }
                    }
                }

                // ---- break: offer to finish the linked task ----
                val at = activeTask
                if (state.active && state.phase != 0 && at != null && !at.completed) {
                    Row(
                        Modifier.padding(top = 18.dp).fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.AccentCard)
                            .border(1.dp, C.AccentLine, RoundedCornerShape(16.dp)).padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Finished \"${at.title}\"?", color = C.Text, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Pill("Mark done", selected = true) { onCompleteTask(at) }
                    }
                }

                Spacer(Modifier.height(32.dp))
            }
            }

            // ---- controls ----
            AnimatedContent(state.active, transitionSpec = { fadeIn(tween(600)) togetherWith fadeOut(tween(250)) }, label = "controls") { act ->
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 22.dp),
                horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!act) {
                    Box(
                        Modifier.height(54.dp).clip(RoundedCornerShape(27.dp)).accentFill(RoundedCornerShape(27.dp)).tap {
                            onSettings { it.copy(lastTag = tag) }
                            onStart(mode, tag, linked, if (mode == 0) linked?.durationMin else null)
                        }.padding(horizontal = 34.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GlyphIcon(Glyph.PLAY, C.AccentOn, size = 20.dp)
                            Text("Start focus", color = C.AccentOn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    GlassButton(Glyph.STOP, 60.dp, Color(0xFFFF8A80)) { if (state.elapsed(now) > 60_000L) confirmStop = true else onStop() }
                    Spacer(Modifier.width(24.dp))
                    GlassButton(if (state.running) Glyph.PAUSE else Glyph.PLAY, 84.dp, onClick = onToggle)
                    Spacer(Modifier.width(24.dp))
                    if (state.mode == 0) GlassButton(Glyph.SKIP, 60.dp, onClick = onSkip)
                    else Box(Modifier.size(60.dp))
                }
            }
            }
        }

        AnimatedVisibility(
            visible = showInsights,
            enter = slideInHorizontally(tween(260)) { it / 4 } + fadeIn(tween(220)),
            exit = slideOutHorizontally(tween(200)) { it / 4 } + fadeOut(tween(160)),
        ) {
            FocusInsights(sessions, settings, today, onBack = { showInsights = false }, onDelete = onDeleteSession)
        }
    }

    if (confirmStop) AlertDialog(
        onDismissRequest = { confirmStop = false },
        containerColor = C.SurfaceHi,
        title = { Text("End this session?", color = C.Text) },
        text = { Text("Time focused so far is saved.", color = C.Dim) },
        confirmButton = { TextButton(onClick = { confirmStop = false; onStop() }) { Text("End", color = C.Danger) } },
        dismissButton = { TextButton(onClick = { confirmStop = false }) { Text("Keep going", color = C.Dim) } },
    )

    if (newTag) NewTagDialog(onDismiss = { newTag = false }) { name ->
        val clean = name.replace("|", " ").trim().take(18)
        if (clean.isNotBlank()) {
            onSettings { s -> if (clean in s.focusTags) s else s.copy(focusTags = s.focusTags + clean) }
            tag = clean
        }
    }

    if (showPicker) {
        val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showPicker = false },
            sheetState = sheet,
            containerColor = C.Surface,
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        ) {
            val open = tasks.filter { !it.completed }.sortedWith(compareBy<Task> { it.dueDate ?: Long.MAX_VALUE }.thenBy { it.dueTime ?: 0 }).take(60)
            Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 16.dp)) {
                Text("Link a task", color = C.Text, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(bottom = 12.dp))
                if (open.isEmpty()) Text("No open tasks.", color = C.Dim, modifier = Modifier.padding(vertical = 24.dp))
                Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
                    open.forEach { t ->
                        Row(
                            Modifier.fillMaxWidth().height(52.dp).tap { linked = t; showPicker = false },
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(t.title, color = C.Text, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            t.durationMin?.let { Text(durText(it * 60), color = C.Accent, style = MaterialTheme.typography.labelMedium) }
                        }
                        Hairline()
                    }
                }
            }
        }
    }

    if (showTune) FocusSettingsSheet(settings, onSettings) { showTune = false }
    if (showGlobal) FocusSettingsSheet(settings, onSettings, global = true) { showGlobal = false }
    if (showSound) SoundSheet(settings, onSettings) { showSound = false }
}

@Composable
private fun RoundControl(glyph: Glyph, tint: Color, size: Int, onClick: () -> Unit) {
    Box(
        Modifier.size(size.dp).clip(CircleShape).background(C.SurfaceHi).border(1.dp, C.Stroke, CircleShape).tap(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { GlyphIcon(glyph, tint, size = 24.dp) }
}

@Composable
private fun NewTagDialog(onDismiss: () -> Unit, onAdd: (String) -> Unit) {
    var text by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = C.SurfaceHi,
        title = { Text("New tag", color = C.Text, style = MaterialTheme.typography.titleLarge) },
        text = {
            Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Surface).border(1.dp, C.Stroke, RoundedCornerShape(14.dp)).padding(14.dp)) {
                if (text.isEmpty()) Text("Study, Gym, Writing…", color = C.Faint)
                BasicTextField(
                    value = text, onValueChange = { if (it.length <= 18) text = it }, singleLine = true,
                    textStyle = MaterialTheme.typography.titleMedium.copy(color = C.Text),
                    cursorBrush = SolidColor(C.Accent), modifier = Modifier.fillMaxWidth(),
                )
            }
        },
        confirmButton = { TextButton(enabled = text.isNotBlank(), onClick = { onAdd(text); onDismiss() }) { Text("Add", color = C.Accent) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = C.Dim) } },
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun FocusSettingsSheet(settings: AppSettings, onChange: ((AppSettings) -> AppSettings) -> Unit, global: Boolean = false, onDismiss: () -> Unit) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var editTag by remember { mutableStateOf<String?>(null) }
    var editCountTag by remember { mutableStateOf<String?>(null) }
    var colorTag by remember { mutableStateOf<String?>(null) }
    colorTag?.let { t ->
        AlertDialog(
            onDismissRequest = { colorTag = null },
            containerColor = C.SurfaceHi,
            title = { Text("Colour for $t", color = C.Text) },
            text = {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    for (i in 0 until AppSettings.TAG_PALETTE_SIZE) {
                        val sel = settings.tagColor(t) == i
                        Box(
                            Modifier.size(40.dp).clip(CircleShape).background(Color(TagColors.argb(i)))
                                .let { if (sel) it.border(3.dp, C.Text, CircleShape) else it }
                                .tap { onChange { st -> st.withTagColor(t, i) }; colorTag = null },
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { colorTag = null }) { Text("Close", color = C.Dim) } },
        )
    }
    editCountTag?.let { t ->
        NumberDialog("Countdown length for $t", settings.tagCountdownMin(t) ?: 0, 0, 720, "min", onDismiss = { editCountTag = null }) { v ->
            onChange { it.withTagCountdown(t, v) }
            editCountTag = null
        }
    }
    editTag?.let { t ->
        NumberDialog("Focus length for $t", settings.tagMin(t) ?: 0, 0, 240, "min", onDismiss = { editTag = null }) { v ->
            onChange { it.withTagMin(t, v) }
            editTag = null
        }
    }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheet,
        containerColor = C.Surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            Modifier.fillMaxWidth().navigationBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 20.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            val open = settings.focusMode == 1
            val count = settings.focusMode == 2
            Text(if (global) "Focus settings" else if (open) "Open timer settings" else if (count) "Countdown settings" else "Pomodoro settings", color = C.Text, style = MaterialTheme.typography.titleLarge)

            val ctx = LocalContext.current
            val scope = rememberCoroutineScope()
            val wallPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                if (uri != null) scope.launch {
                    val ok = withContext(Dispatchers.IO) { FocusWall.saveFrom(ctx, uri) }
                    if (ok) onChange { it.copy(focusWallpaper = true, focusWallVer = it.focusWallVer + 1) }
                }
            }
            if (global) {
            Card0 {
                SegRow("Timer look", "For the Pomodoro and the open timer", listOf(0 to "Glass sphere", 1 to "Clock face"), settings.focusLook) { v -> onChange { it.copy(focusLook = v) } }
                Div()
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Wallpaper", color = C.Text, style = MaterialTheme.typography.bodyLarge)
                        Text(if (settings.focusWallpaper) "Your picture" else "None", color = C.Dim, style = MaterialTheme.typography.bodyMedium)
                    }
                    TextButton(onClick = { wallPicker.launch(arrayOf("image/*")) }) { Text(if (settings.focusWallpaper) "Change" else "Choose", color = C.Accent) }
                    if (settings.focusWallpaper) TextButton(onClick = {
                        FocusWall.remove(ctx)
                        onChange { it.copy(focusWallpaper = false, focusWallVer = it.focusWallVer + 1) }
                    }) { Text("Remove", color = C.Dim) }
                }
                Div()
                ChoiceRow("Sound when a round ends", null, NotifSounds.options(ctx), settings.chime) { v ->
                    onChange { it.copy(chime = v) }
                    NotifSounds.preview(ctx, v)
                }
            }
            Text("The wallpaper shows behind the full-screen timer while a round runs. A copy is kept inside Cadence, so it still works if you delete the original.", color = C.Faint, style = MaterialTheme.typography.bodySmall)

            Card2 {
                SwitchRow("Keep screen on while running", settings.keepScreenOn) { v -> onChange { it.copy(keepScreenOn = v) } }
                SwitchRow("Full screen while running", settings.focusFullscreen) { v -> onChange { it.copy(focusFullscreen = v) } }
            }
            Text("These apply to all three timers: Pomodoro, countdown and open timer.", color = C.Faint, style = MaterialTheme.typography.bodySmall)
            } else {
            if (open) {
                Card2 {
                    StepRow(
                        "Session target", if (settings.freestyleGoalMin == 0) "None" else durText(settings.freestyleGoalMin * 60),
                        { onChange { it.copy(freestyleGoalMin = (it.freestyleGoalMin - 15).coerceAtLeast(0)) } },
                        { onChange { it.copy(freestyleGoalMin = (it.freestyleGoalMin + 15).coerceAtMost(480)) } },
                        edit = { v -> onChange { it.copy(freestyleGoalMin = v) } }, editValue = settings.freestyleGoalMin, min = 0, max = 480,
                    )
                    StepRow(
                        "Daily goal", if (settings.dailyGoalMin == 0) "Off" else durText(settings.dailyGoalMin * 60),
                        { onChange { it.copy(dailyGoalMin = (it.dailyGoalMin - 15).coerceAtLeast(0)) } },
                        { onChange { it.copy(dailyGoalMin = (it.dailyGoalMin + 15).coerceAtMost(720)) } },
                        edit = { v -> onChange { it.copy(dailyGoalMin = v) } }, editValue = settings.dailyGoalMin, min = 0, max = 720,
                    )
                }
                Text("The ring fills toward the session target. With none, it sweeps once a minute and the timer keeps counting.", color = C.Faint, style = MaterialTheme.typography.bodySmall)
            } else if (count) {
                Card2 {
                    StepRow(
                        "Default length", durText(settings.countdownMin * 60),
                        { onChange { it.copy(countdownMin = (it.countdownMin - 5).coerceAtLeast(1)) } },
                        { onChange { it.copy(countdownMin = (it.countdownMin + 5).coerceAtMost(720)) } },
                        edit = { v -> onChange { it.copy(countdownMin = v) } }, editValue = settings.countdownMin, min = 1, max = 720,
                    )
                    StepRow(
                        "Daily goal", if (settings.dailyGoalMin == 0) "Off" else durText(settings.dailyGoalMin * 60),
                        { onChange { it.copy(dailyGoalMin = (it.dailyGoalMin - 15).coerceAtLeast(0)) } },
                        { onChange { it.copy(dailyGoalMin = (it.dailyGoalMin + 15).coerceAtMost(720)) } },
                        edit = { v -> onChange { it.copy(dailyGoalMin = v) } }, editValue = settings.dailyGoalMin, min = 0, max = 720,
                    )
                }
                Text("One block of the length you pick, with no breaks. When it reaches zero it is saved to your focus history and you get the round-end sound.", color = C.Faint, style = MaterialTheme.typography.bodySmall)
            } else {
                val presets = listOf(Triple(25, 5, 15), Triple(50, 10, 30), Triple(90, 20, 30), Triple(15, 3, 10))
                val cur = presets.indexOfFirst { it.first == settings.focusMin && it.second == settings.shortBreakMin }
                Card0 {
                    ChoiceRow(
                        "Quick preset", "Focus / short break / long break", presets.mapIndexed { i, t -> i to "${t.first} / ${t.second} / ${t.third} min" } + (-1 to "Custom"), cur,
                    ) { i -> if (i >= 0) { val t = presets[i]; onChange { it.copy(focusMin = t.first, shortBreakMin = t.second, longBreakMin = t.third) } } }
                }

                Card2 {
                    StepRow("Focus", "${settings.focusMin} min", { onChange { it.copy(focusMin = (it.focusMin - 5).coerceAtLeast(5)) } }, { onChange { it.copy(focusMin = (it.focusMin + 5).coerceAtMost(240)) } }, edit = { v -> onChange { it.copy(focusMin = v) } }, editValue = settings.focusMin, min = 1, max = 240)
                    StepRow("Short break", "${settings.shortBreakMin} min", { onChange { it.copy(shortBreakMin = (it.shortBreakMin - 1).coerceAtLeast(1)) } }, { onChange { it.copy(shortBreakMin = (it.shortBreakMin + 1).coerceAtMost(60)) } }, edit = { v -> onChange { it.copy(shortBreakMin = v) } }, editValue = settings.shortBreakMin, min = 1, max = 60)
                    StepRow("Long break", "${settings.longBreakMin} min", { onChange { it.copy(longBreakMin = (it.longBreakMin - 5).coerceAtLeast(5)) } }, { onChange { it.copy(longBreakMin = (it.longBreakMin + 5).coerceAtMost(120)) } }, edit = { v -> onChange { it.copy(longBreakMin = v) } }, editValue = settings.longBreakMin, min = 1, max = 120)
                    StepRow("Rounds before long break", "${settings.cyclesUntilLong}", { onChange { it.copy(cyclesUntilLong = (it.cyclesUntilLong - 1).coerceAtLeast(2)) } }, { onChange { it.copy(cyclesUntilLong = (it.cyclesUntilLong + 1).coerceAtMost(12)) } }, edit = { v -> onChange { it.copy(cyclesUntilLong = v) } }, editValue = settings.cyclesUntilLong, min = 2, max = 12, unit = "rounds")
                }

                Card2 {
                    StepRow(
                        "Daily goal", if (settings.dailyGoalMin == 0) "Off" else durText(settings.dailyGoalMin * 60),
                        { onChange { it.copy(dailyGoalMin = (it.dailyGoalMin - 15).coerceAtLeast(0)) } },
                        { onChange { it.copy(dailyGoalMin = (it.dailyGoalMin + 15).coerceAtMost(720)) } },
                        edit = { v -> onChange { it.copy(dailyGoalMin = v) } }, editValue = settings.dailyGoalMin, min = 0, max = 720,
                    )
                }

                Card2 {
                    SwitchRow("Start breaks automatically", settings.autoStartBreaks) { v -> onChange { it.copy(autoStartBreaks = v) } }
                    SwitchRow("Start next focus automatically", settings.autoStartFocus) { v -> onChange { it.copy(autoStartFocus = v) } }
                }
            }

            Text("YOUR TAGS", color = C.Faint, style = MaterialTheme.typography.labelSmall)
            if (settings.focusTags.isNotEmpty()) Card0 {
                settings.focusTags.forEachIndexed { i, t ->
                    if (i > 0) Div()
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 54.dp).padding(start = 16.dp, end = 8.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).tap { colorTag = t }.padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Box(Modifier.size(22.dp).clip(CircleShape).background(Color(TagColors.argb(settings.tagColor(t)))))
                            Text(t, color = C.Text, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (!open) {
                            val own = if (count) settings.tagCountdownMin(t) else settings.tagMin(t)
                            Text(
                                if (own != null) durText(own * 60) else "default",
                                color = if (own != null) C.Accent else C.Faint, style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.clip(RoundedCornerShape(50)).tap { if (count) editCountTag = t else editTag = t }.padding(horizontal = 8.dp, vertical = 8.dp),
                            )
                        }
                        Box(
                            Modifier.size(48.dp).clip(CircleShape).tap { onChange { it.copy(focusTags = it.focusTags - t, lastTag = if (it.lastTag == t) "" else it.lastTag) } },
                            contentAlignment = Alignment.Center,
                        ) { Icon(Icons.Default.Close, "Remove $t", tint = C.Dim, modifier = Modifier.size(16.dp)) }
                    }
                }
            }
            Text(
                "Tap a tag to change its colour. The colour shows in the Focus widget's chart. " +
                    (if (!open) "Tap a tag's time to give it its own " + (if (count) "countdown" else "focus") + " length, like Work 2h or Reading 45m; 0 goes back to the default. " else "") +
                    "Sessions already logged keep their tag.",
                color = C.Faint, style = MaterialTheme.typography.bodySmall,
            )
            }
        }
    }
}

@Composable
private fun Card0(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(C.SurfaceHi).border(1.dp, C.Stroke, RoundedCornerShape(20.dp))) { content() }
}

@Composable
private fun Div() {
    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp).height(0.5.dp).background(C.Stroke))
}

@Composable
private fun Card2(content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(C.SurfaceHi).border(1.dp, C.Stroke, RoundedCornerShape(20.dp)).padding(horizontal = 16.dp, vertical = 6.dp),
    ) { content() }
}

@Composable
private fun StepRow(
    title: String, value: String, onMinus: () -> Unit, onPlus: () -> Unit,
    edit: ((Int) -> Unit)? = null, editValue: Int = 0, min: Int = 0, max: Int = 0, unit: String = "min",
) {
    var typing by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = C.Text, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
        StepBtn("\u2212", onMinus)
        // tap the number to type an exact value
        Box(
            Modifier.width(84.dp).height(34.dp).clip(RoundedCornerShape(17.dp))
                .let { if (edit != null) it.background(C.Surface).tap { typing = true } else it },
            contentAlignment = Alignment.Center,
        ) {
            Text(value, color = C.Accent, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, maxLines = 1)
        }
        StepBtn("+", onPlus)
    }
    if (typing && edit != null) NumberDialog(title, editValue, min, max, unit, onDismiss = { typing = false }) { edit(it); typing = false }
}

/** Reads "45", "45m", "1h", "1h 30", "1:30" as minutes. Returns null when it is not a number. */
private fun parseMinutes(raw: String): Int? {
    val t = raw.trim().lowercase()
    Regex("^(\\d{1,3}):(\\d{1,2})$").matchEntire(t)?.let { return it.groupValues[1].toInt() * 60 + it.groupValues[2].toInt() }
    Regex("^(\\d{1,2})\\s*h(?:ours?|rs?)?\\s*(\\d{1,2})?\\s*(?:m|min|mins)?$").matchEntire(t)?.let {
        return it.groupValues[1].toInt() * 60 + (it.groupValues[2].toIntOrNull() ?: 0)
    }
    Regex("^(\\d{1,4})\\s*(?:m|min|mins|minutes?)?$").matchEntire(t)?.let { return it.groupValues[1].toInt() }
    return null
}

@Composable
private fun NumberDialog(title: String, current: Int, min: Int, max: Int, unit: String, onDismiss: () -> Unit, onSet: (Int) -> Unit) {
    var text by remember { mutableStateOf(current.toString()) }
    val minutes = unit == "min"
    val parsed = if (minutes) parseMinutes(text) else text.trim().toIntOrNull()
    val ok = parsed != null && parsed in min..max
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = C.Surface,
        title = { Text(title, color = C.Text) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.SurfaceHi).border(1.dp, if (ok || text.isEmpty()) C.Stroke else C.Danger, RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 14.dp),
                ) {
                    androidx.compose.foundation.text.BasicTextField(
                        value = text,
                        onValueChange = { text = it.take(8) },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.titleLarge.copy(color = C.Text),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(C.Accent),
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = if (minutes) androidx.compose.ui.text.input.KeyboardType.Text else androidx.compose.ui.text.input.KeyboardType.Number,
                            imeAction = androidx.compose.ui.text.input.ImeAction.Done,
                        ),
                        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { if (ok) onSet(parsed!!) }),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Text(
                    if (minutes) "Minutes, from $min to $max. You can also type 1h 30 or 1:30." else "From $min to $max.",
                    color = if (ok || text.isEmpty()) C.Faint else C.Danger, style = MaterialTheme.typography.bodySmall,
                )
            }
        },
        confirmButton = { androidx.compose.material3.TextButton(onClick = { if (ok) onSet(parsed!!) }, enabled = ok) { Text("Set", color = if (ok) C.Accent else C.Faint) } },
        dismissButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { Text("Cancel", color = C.Dim) } },
    )
}

@Composable
private fun StepBtn(label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(48.dp).clip(CircleShape).background(C.Surface).border(1.dp, C.Stroke, CircleShape).tap(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Text(label, color = C.Text, style = MaterialTheme.typography.titleMedium) }
}

@Composable
private fun SwitchRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, color = C.Text, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
        CadenceSwitch(checked, onChange)
    }
}

/** The timer ring: a ring of ticks, a track, and a progress arc that fades a little lighter where it starts. */
@Composable
private fun FocusRing(progress: Float, color: Color, modifier: Modifier = Modifier, ink: Color? = null, content: @Composable () -> Unit) {
    Box(modifier.aspectRatio(1f), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val tick = 6.dp.toPx()
            val gap = 8.dp.toPx()
            val sw = 9.dp.toPx()
            val c = center
            val outer = size.minDimension / 2
            for (i in 0 until 60) {
                val a = Math.toRadians(i * 6.0 - 90.0)
                val len = if (i % 5 == 0) tick * 1.6f else tick
                val cs = Math.cos(a).toFloat()
                val sn = Math.sin(a).toFloat()
                // a tick turns to the ring colour once the arc has passed it
                val passed = progress > 0f && i / 60f <= progress
                drawLine(
                    if (passed) color else (ink?.copy(alpha = 0.45f) ?: C.Faint.copy(alpha = 0.55f)),
                    Offset(c.x + cs * (outer - len), c.y + sn * (outer - len)),
                    Offset(c.x + cs * outer, c.y + sn * outer),
                    1.5.dp.toPx(), StrokeCap.Round,
                )
            }
            val r = outer - tick * 1.6f - gap - sw / 2
            val tl = Offset(c.x - r, c.y - r)
            val sz = Size(r * 2, r * 2)
            drawArc(ink?.copy(alpha = 0.18f) ?: C.SurfaceHi, 0f, 360f, false, tl, sz, style = Stroke(sw))
            if (progress > 0f) {
                val light = androidx.compose.ui.graphics.lerp(color, Color.White, 0.35f)
                rotate(-90f, c) {
                    drawArc(
                        brush = androidx.compose.ui.graphics.Brush.sweepGradient(0f to light, 0.5f to color, 1f to light, center = c),
                        startAngle = 0f, sweepAngle = 360f * progress, useCenter = false, topLeft = tl, size = sz,
                        style = Stroke(sw, cap = StrokeCap.Round),
                    )
                }
            }
        }
        content()
    }
}
