package com.bobby.cadence.ui

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import kotlin.math.roundToInt
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.bobby.cadence.alarm.NotifSounds
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bobby.cadence.alarm.Notifier
import com.bobby.cadence.data.AppSettings
import com.bobby.cadence.data.BackupFolder
import com.bobby.cadence.data.CalendarBridge
import com.bobby.cadence.data.Fmt
import com.bobby.cadence.data.Task
import java.time.LocalDate
import java.time.LocalTime

/** The pages of the settings area. HUB is the list you land on. */
private fun parentOf(p: SPage): SPage = when (p) {
    SPage.BUILT_WITH -> SPage.ABOUT
    SPage.PARSING -> SPage.HELP
    else -> SPage.HUB
}

enum class SPage { HUB, APPEARANCE, PAGES, TASKS, HABITS, FOCUS, REMINDERS, CALENDAR, DATA, PERMISSIONS, ABOUT, PARSING, HELP, BUILT_WITH }

@Composable
fun SettingsScreen(
    settings: AppSettings,
    is24: Boolean,
    onChange: ((AppSettings) -> AppSettings) -> Unit,
    onClose: () -> Unit,
    onExport: ((String) -> Unit) -> Unit,
    onImport: (String, (Int) -> Unit) -> Unit,
    onClearCompleted: ((Int) -> Unit) -> Unit,
    onBackupNow: ((Boolean) -> Unit) -> Unit,
    onReplayTutorial: () -> Unit,
    hubModifier: Modifier = Modifier,
    onOpenPage: (Tab) -> Unit = {},
) {
    var page by rememberSaveable { mutableStateOf(SPage.HUB) }
    // sub-pages go back one level; the hub closes settings (HomeScreen handles that back press)
    BackHandler(enabled = page != SPage.HUB) {
        page = parentOf(page)
    }
    val perms = rememberPerms()

    AnimatedContent(
        targetState = page,
        transitionSpec = {
            if (targetState != SPage.HUB && (initialState == SPage.HUB || parentOf(targetState) == initialState)) {
                (slideInHorizontally(tween(380, easing = CubicBezierEasing(0.2f, 0.2f, 0f, 1f))) { it / 3 } + fadeIn(tween(260, delayMillis = 60))) togetherWith (slideOutHorizontally(tween(380, easing = CubicBezierEasing(0.2f, 0.2f, 0f, 1f))) { -it / 5 } + fadeOut(tween(200)))
            } else {
                (slideInHorizontally(tween(380, easing = CubicBezierEasing(0.2f, 0.2f, 0f, 1f))) { -it / 5 } + fadeIn(tween(260, delayMillis = 60))) togetherWith (slideOutHorizontally(tween(380, easing = CubicBezierEasing(0.2f, 0.2f, 0f, 1f))) { it / 3 } + fadeOut(tween(200)))
            }
        },
        label = "settingsPage",
    ) { p ->
        val back = { page = parentOf(p) }
        when (p) {
            SPage.HUB -> HubPage(settings, perms, onChange, onClose, hubModifier) { page = it }
            SPage.APPEARANCE -> AppearancePage(settings, onChange, back)
            SPage.PAGES -> PagesPage(settings, onChange, onOpenPage, back)
            SPage.TASKS -> TasksPage(settings, onChange, onClearCompleted, back)
            SPage.HABITS -> HabitsPage(settings, onChange, back)
            SPage.FOCUS -> SettingsPage("Focus", back, Glyph.TIMER, "Timers, sound and wallpaper for all three timers.") { FocusSettingsBody(settings, onChange, global = true) }
            SPage.REMINDERS -> RemindersPage(settings, is24, onChange, perms, back)
            SPage.CALENDAR -> CalendarPage(settings, onChange, perms, back)
            SPage.DATA -> DataPage(settings, onChange, onExport, onImport, onBackupNow, back)
            SPage.PERMISSIONS -> PermissionsPage(settings, perms, back)
            SPage.ABOUT -> AboutPage(back, onOpen = { page = it })
            SPage.BUILT_WITH -> BuiltWithPage(back)
            SPage.PARSING -> ParsingGuidePage(is24, back)
            SPage.HELP -> HelpPage(back, onOpen = { page = it }, onReplayTutorial = onReplayTutorial)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Hub
// ---------------------------------------------------------------------------------------------

@Composable
private fun HubPage(settings: AppSettings, perms: Perms, onChange: ((AppSettings) -> AppSettings) -> Unit, onClose: () -> Unit, modifier: Modifier, go: (SPage) -> Unit) {
    val ctx = LocalContext.current
    Column(modifier.fillMaxSize().background(C.Bg).statusBarsPadding().navigationBarsPadding()) {
        PageTopRow(settingsButton = false) {
            IconTap(Glyph.BACK, "Back to the page you were on", onClose)
            Text(
                "Settings", color = C.Text, style = MaterialTheme.typography.headlineLarge.copy(fontSize = 28.sp),
                fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(start = 14.dp),
            )
        }
        Column(
            Modifier.weight(1f).fadeVerticalScroll().padding(horizontal = 12.dp).padding(bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // the look of the app, then the settings of each page together, then everything else
            SGroup {
                row { NavRow("Appearance", glyph = Glyph.PICTURE, glyphFill = C.Accent) { go(SPage.APPEARANCE) } }
                row { NavRow("Pages", glyph = Glyph.TUNE) { go(SPage.PAGES) } }
            }
            SGroup {
                row { NavRow("Tasks", glyph = Glyph.CHECK_CIRCLE) { go(SPage.TASKS) } }
                row { NavRow("Habits", glyph = Glyph.REPEAT) { go(SPage.HABITS) } }
                row { NavRow("Calendar", glyph = Glyph.CALENDAR) { go(SPage.CALENDAR) } }
                row { NavRow("Focus", glyph = Glyph.TIMER) { go(SPage.FOCUS) } }
                row { NavRow("Reminders", glyph = Glyph.BELL) { go(SPage.REMINDERS) } }
            }
            SGroup {
                row {
                    NavRow("Backup and restore", glyph = Glyph.DRIVE) { go(SPage.DATA) }
                }
                row {
                    NavRow(
                        "Permissions and reliability",
                        if (perms.needAttention == 0) null else "${perms.needAttention} to fix",
                        glyph = Glyph.LOCK,
                        valueColor = if (perms.needAttention == 0) C.Done else C.Medium,
                    ) { go(SPage.PERMISSIONS) }
                }
                row { NavRow("Help", glyph = Glyph.HELP) { go(SPage.HELP) } }
                row { NavRow("About Cadence", glyph = Glyph.INFO) { go(SPage.ABOUT) } }
            }
        }
    }
}

private fun fontName(s: AppSettings) = when (s.font) { 0 -> "Manrope"; 1 -> "Google Sans"; 4 -> "Google Sans Flex"; CustomFont.CHOICE -> s.customFontName.substringBefore('|').ifBlank { "Your font" }; else -> "System" }
private fun startViewName(k: String) = START_VIEWS.firstOrNull { it.first == k }?.second ?: "All tasks"
private fun reminderSummary(r: List<Int>): String = when {
    r.isEmpty() -> "None"
    r.size == 1 -> Fmt.offsetLabel(r[0])
    else -> r.sortedDescending().joinToString(", ") { if (it <= 0) "At time" else Fmt.offset(it) + " before" }
}

private val START_VIEWS = listOf("ALL" to "All tasks", "TODAY" to "Today", "UPCOMING" to "Upcoming", "OVERDUE" to "Overdue", "REPEATING" to "Repeating")

// ---------------------------------------------------------------------------------------------
// Appearance
// ---------------------------------------------------------------------------------------------

@Composable
private fun AppearancePage(s: AppSettings, onChange: ((AppSettings) -> AppSettings) -> Unit, back: () -> Unit) {
    SettingsPage("Appearance", back, Glyph.PICTURE, "Theme, colour and typeface, applied everywhere.", C.Accent) {
        SGroup(
            title = "Theme",
            footer = if (s.themeFollowSystem) "A light phone shows Light; a dark phone shows the theme you picked above (AMOLED black if you picked Light)."
            else "The accent colour below works with every theme.",
        ) {
            row { ThemeGrid(s.theme, onPick = { v -> onChange { it.copy(theme = v) } }) }
            row { SwitchRow("Follow the system", "Light when the phone is in light mode", s.themeFollowSystem) { v -> onChange { it.copy(themeFollowSystem = v) } } }
        }
        SGroup(footer = "Colour and typeface apply everywhere, instantly, including the widgets, notifications and the priority card. Custom builds the whole palette from the shade you pick.") {
            row { SegRow("Accent colour", options = Accents.labels.mapIndexed { i, l -> i to l }, selected = s.accent) { v -> onChange { it.copy(accent = v) } } }
            if (s.accent == Accents.CUSTOM) row {
                val hsl = FloatArray(3).also { androidx.core.graphics.ColorUtils.colorToHSL(s.accentSeed, it) }
                var hue by remember { mutableStateOf(hsl[0]) }
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text("Shade", color = C.Text, style = MaterialTheme.typography.bodyLarge)
                    androidx.compose.material3.Slider(
                        value = hue, valueRange = 0f..360f,
                        onValueChange = { h ->
                            hue = h
                            val argb = androidx.core.graphics.ColorUtils.HSLToColor(floatArrayOf(h, 0.80f, 0.60f))
                            onChange { it.copy(accentSeed = argb) }
                        },
                        colors = androidx.compose.material3.SliderDefaults.colors(
                            thumbColor = C.Accent, activeTrackColor = C.Accent, inactiveTrackColor = C.Track,
                        ),
                    )
                }
            }
            row { SegRow("Typeface", options = listOf(0 to "Manrope", 1 to "Google Sans", 4 to "Flex", 2 to "System"), selected = s.font) { v -> onChange { it.copy(font = v) } } }
            row { SwitchRow("Private widgets", "Widgets show \"Private task\" instead of names. Tap Refresh widgets if one does not change.", s.widgetPrivate) { v -> onChange { it.copy(widgetPrivate = v) } } }
            row {
                val wctx = LocalContext.current
                ActionRow("Refresh widgets", "If a widget looks out of date or did not change") {
                    com.bobby.cadence.widget.QuickWidgetProvider.refresh(wctx, true)
                    android.widget.Toast.makeText(wctx, "Widgets refreshed", android.widget.Toast.LENGTH_SHORT).show()
                }
            }
            row {
                val ctx = LocalContext.current
                val picker = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.OpenDocument()) { uri ->
                    if (uri != null) {
                        val name = CustomFont.importFrom(ctx, uri)
                        if (name == null) android.widget.Toast.makeText(ctx, "That file is not a usable font (.ttf or .otf)", android.widget.Toast.LENGTH_LONG).show()
                        else onChange { it.copy(font = CustomFont.CHOICE, customFontName = name + "|" + System.currentTimeMillis()) }
                    }
                }
                NavRow(
                    "Your own font",
                    if (s.font == CustomFont.CHOICE) s.customFontName.substringBefore('|') else "Choose a file",
                    "A .ttf or .otf file from your phone. It is copied into the app, works offline, and is used in the app and the widgets.",
                ) { picker.launch(arrayOf("*/*")) }
            }
        }
        SGroup {
            row { SegRow("Week starts on", options = listOf(true to "Monday", false to "Sunday"), selected = s.weekStartMonday) { v -> onChange { it.copy(weekStartMonday = v) } } }
            row { SwitchRow("Haptics", "A small tick when you complete a task", s.haptics) { v -> onChange { it.copy(haptics = v) } } }
            row { SwitchRow("Confetti", "A short burst when you clear today's last task", s.confetti) { v -> onChange { it.copy(confetti = v) } } }
        }
    }
}

@Composable
private fun ThemeGrid(selected: Int, onPick: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Themes.all.chunked(2).forEachIndexed { r, pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                pair.forEachIndexed { c, t ->
                    val i = r * 2 + c
                    ThemeTile(t, i == selected, Modifier.weight(1f)) { onPick(i) }
                }
            }
        }
    }
}

/** A small picture of a theme: its page, a task card with a ring and two lines of text, in its own colours. */
@Composable
private fun ThemeTile(t: ThemePalette, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(18.dp)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(7.dp)) {
        Box(
            Modifier.fillMaxWidth().height(92.dp).clip(shape).background(t.bg)
                .border(if (on) 2.5.dp else 1.dp, if (on) C.Accent else t.stroke, shape)
                .tap(onClick = onClick).padding(10.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (w in listOf(54, 38)) {
                    Row(
                        Modifier.fillMaxWidth().height(26.dp).clip(RoundedCornerShape(8.dp)).background(t.card).padding(horizontal = 7.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp),
                    ) {
                        Box(Modifier.size(10.dp).clip(CircleShape).border(1.5.dp, t.ring, CircleShape))
                        Box(Modifier.height(5.dp).width(w.dp).clip(CircleShape).background(if (w > 40) t.text else t.dim))
                    }
                }
            }
            if (on) {
                Box(Modifier.align(Alignment.TopEnd).size(18.dp).clip(CircleShape).background(C.Accent), contentAlignment = Alignment.Center) {
                    androidx.compose.foundation.Canvas(Modifier.size(10.dp)) {
                        val s = size.minDimension
                        val w = 1.8.dp.toPx()
                        drawLine(C.AccentOn, androidx.compose.ui.geometry.Offset(s * 0.12f, s * 0.54f), androidx.compose.ui.geometry.Offset(s * 0.40f, s * 0.80f), w, androidx.compose.ui.graphics.StrokeCap.Round)
                        drawLine(C.AccentOn, androidx.compose.ui.geometry.Offset(s * 0.40f, s * 0.80f), androidx.compose.ui.geometry.Offset(s * 0.90f, s * 0.22f), w, androidx.compose.ui.graphics.StrokeCap.Round)
                    }
                }
            }
        }
        Text(t.label, color = if (on) C.Accent else C.Text, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(start = 4.dp))
    }
}

// ---------------------------------------------------------------------------------------------
// Pages
// ---------------------------------------------------------------------------------------------

@Composable
private fun PagesPage(s: AppSettings, onChange: ((AppSettings) -> AppSettings) -> Unit, onOpenPage: (Tab) -> Unit, back: () -> Unit) {
    val shown = Tab.visible(s.hiddenPages, s.pageOrder)
    SettingsPage("Pages", back, Glyph.TUNE, "Keep the nav bar to the pages you use.") {
        SGroup(title = "In the nav bar", footer = "A page you switch off leaves the nav bar but its data stays. Open it from here whenever you need it. Tasks is always on. Settings is the gear in the top right of every page.") {
            row { InfoRow("Tasks", "Always on") }
            Tab.entries.filter { it.canHide }.forEach { tab ->
                row {
                    SwitchRow(tab.label, null, tab in shown) { on ->
                        onChange {
                            val off = it.hiddenPages.split(',').map { n -> n.trim() }.filter { n -> n.isNotEmpty() }.toMutableSet()
                            if (on) off.remove(tab.name) else off.add(tab.name)
                            it.copy(hiddenPages = off.joinToString(","))
                        }
                    }
                }
            }
        }
        val movable = shown.filter { it.canHide }
        if (movable.size > 1) {
            Text("ORDER", color = C.Faint, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(start = 10.dp))
            ReorderRows(movable) { list -> onChange { st -> st.copy(pageOrder = list.joinToString(",") { t -> t.name }) } }
            Text("Touch and drag the handle to move a page. Tasks always comes first.", color = C.Faint, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 10.dp))
        }
        val hidden = Tab.entries.filter { it.canHide && it !in shown }
        if (hidden.isNotEmpty()) {
            SGroup(title = "Open a page that is off") {
                hidden.forEach { tab -> row { NavRow("Open ${tab.label}", glyph = when (tab) { Tab.CALENDAR -> Glyph.CALENDAR; Tab.HABITS -> Glyph.REPEAT; else -> Glyph.TIMER }) { onOpenPage(tab) } } }
            }
        }
        // what the bar will look like
        Row(
            Modifier.fillMaxWidth().padding(top = 4.dp), horizontalArrangement = Arrangement.Center,
        ) {
            Row(
                Modifier.clip(CircleShape).background(C.Surface).border(1.dp, C.Overlay.copy(alpha = 0.10f), CircleShape).padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically,
            ) {
                shown.forEach { tab ->
                    Text(tab.label, color = if (tab == Tab.TASKS) C.Accent else C.Dim, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(horizontal = 6.dp))
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Tasks
// ---------------------------------------------------------------------------------------------

@Composable
private fun TasksPage(
    s: AppSettings, onChange: ((AppSettings) -> AppSettings) -> Unit,
    onClearCompleted: ((Int) -> Unit) -> Unit, back: () -> Unit,
) {
    val ctx = LocalContext.current
    var confirmClear by remember { mutableStateOf(false) }
    var showBin by remember { mutableStateOf(false) }
    SettingsPage("Tasks", back, Glyph.CHECK_CIRCLE, "How tasks start, sort and behave.") {
        SGroup(footer = "The Quick Settings tile opens a small add card over whatever app you are in. It needs no extra permission.") {
            row { NavRow("Add the Quick Settings tile", "Add task from any app", glyph = Glyph.PLUS, glyphFill = C.Accent) { com.bobby.cadence.widget.TilePrompt.request(ctx) } }
            row { ChoiceRow("Open the app on", "The list you see first", START_VIEWS, s.startView) { v -> onChange { it.copy(startView = v) } } }
            row {
                SwitchRow(
                    "Smart parsing", "Understands \"call mom tomorrow evening !!\" while you type, and several sentences at once",
                    s.smartParsing,
                ) { v -> onChange { it.copy(smartParsing = v) } }
            }
            row {
                SwitchRow(
                    "Keep adding", "After you add a task, the add sheet stays open and empty so you can type the next one",
                    s.keepAdding,
                ) { v -> onChange { it.copy(keepAdding = v) } }
            }
            row {
                val engines = remember { Speech.engines(ctx) }
                ChoiceRow(
                    "Voice input", "Which speech recogniser the mic uses. Pick an offline one if you have it installed",
                    listOf("" to "Phone default") + engines.map { it.key to (it.label + if (Speech.isBad(ctx, it.key)) " (does not work with other apps)" else "") },
                    if (engines.any { it.key == s.speechEngine }) s.speechEngine else "",
                ) { v -> onChange { it.copy(speechEngine = v) } }
            }
            row {
                SwitchRow(
                    "Quick-add notification", "A text box in the notification shade and on the lock screen",
                    s.quickNotif,
                ) { v -> onChange { it.copy(quickNotif = v) } }
            }
        }
        SGroup(title = "Home page") {
            row { SwitchRow("Plan your day button", "A button on Home that turns your chosen tasks into a short list", s.showPlanCard) { v -> onChange { it.copy(showPlanCard = v) } } }
            row { SwitchRow("Sunday review card", "A short look back at the week", s.showReviewCard) { v -> onChange { it.copy(showReviewCard = v) } } }
            row { SwitchRow("Fold away completed", "The Completed list starts closed", s.collapseCompleted) { v -> onChange { it.copy(collapseCompleted = v) } } }
            row { SwitchRow("Show steps under tasks", "The steps of a project task, listed below it; tap one to tick it", s.showSteps) { v -> onChange { it.copy(showSteps = v) } } }
            row { SwitchRow("Project tasks in All tasks and Today", "Off keeps them inside their project only", s.projectsInViews) { v -> onChange { it.copy(projectsInViews = v) } } }
        }
        SGroup(title = "Completed tasks") {
            row {
                ChoiceRow(
                    "Remove automatically", "Old completed tasks are cleared after this long",
                    listOf(7 to "After 7 days", 30 to "After 30 days", 90 to "After 90 days", 0 to "Never"), s.keepCompletedDays,
                ) { v -> onChange { it.copy(keepCompletedDays = v) } }
            }
            row { ActionRow("Recycle bin", "Deleted tasks stay for 30 days") { showBin = true } }
            row { ActionRow("Delete all completed tasks", "Open tasks are not touched", C.Danger) { confirmClear = true } }
        }
    }
    if (showBin) RecycleBinDialog { showBin = false }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            containerColor = C.SurfaceHi,
            title = { Text("Delete completed tasks?", color = C.Text) },
            text = { Text("This removes every completed task. Open tasks are not touched.", color = C.Dim) },
            confirmButton = {
                TextButton(onClick = {
                    confirmClear = false
                    onClearCompleted { n -> Toast.makeText(ctx, "Deleted $n tasks", Toast.LENGTH_SHORT).show() }
                }) { Text("Delete", color = C.Danger) }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text("Cancel", color = C.Dim) } },
        )
    }
}

// ---------------------------------------------------------------------------------------------
// Reminders
// ---------------------------------------------------------------------------------------------

/** Tick as many default reminders as you like, for example "20 min before" and "At time". */
@Composable
private fun DefaultRemindersDialog(current: List<Int>, onDismiss: () -> Unit, onSave: (List<Int>) -> Unit) {
    val picked = remember { mutableStateOf(current.toSet()) }
    val custom = remember { mutableStateOf(false) }
    val all = (listOf(0, 5, 10, 15, 20, 30, 60, 120, 1440) + picked.value).distinct().sorted()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = C.SurfaceHi,
        title = { Text("Reminders for new tasks", color = C.Text) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                all.forEach { m ->
                    val on = m in picked.value
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).tap { picked.value = if (on) picked.value - m else picked.value + m }.padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        androidx.compose.material3.Checkbox(
                            checked = on, onCheckedChange = null,
                            colors = androidx.compose.material3.CheckboxDefaults.colors(checkedColor = C.Accent, uncheckedColor = C.Faint, checkmarkColor = C.AccentOn),
                        )
                        Text(Fmt.offsetLabel(m), color = if (on) C.Text else C.Dim, style = MaterialTheme.typography.bodyLarge, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal)
                    }
                }
                TextButton(onClick = { custom.value = true }) { Text("Custom\u2026", color = C.Accent) }
                Text(
                    "Tick as many as you like, for example 20 min before and At time. Nothing ticked means no reminder.",
                    color = C.Faint, style = MaterialTheme.typography.bodySmall,
                )
            }
        },
        confirmButton = { TextButton(onClick = { onSave(picked.value.sortedDescending()) }) { Text("Done", color = C.Accent) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = C.Dim) } },
    )
    if (custom.value) CustomOffsetDialog(onDismiss = { custom.value = false }) { minutes -> picked.value = picked.value + minutes.coerceIn(1, 60 * 24 * 60) }
}

@Composable
private fun RemindersPage(s: AppSettings, is24: Boolean, onChange: ((AppSettings) -> AppSettings) -> Unit, perms: Perms, back: () -> Unit) {
    val ctx = LocalContext.current
    var pickTime by remember { mutableStateOf(false) }
    var pickSummary by remember { mutableStateOf(false) }
    var pickReminders by remember { mutableStateOf(false) }
    if (pickReminders) DefaultRemindersDialog(s.defaultReminders, onDismiss = { pickReminders = false }) { picked -> onChange { it.copy(defaultReminders = picked) }; pickReminders = false }
    SettingsPage("Reminders", back, Glyph.BELL, "When and how Cadence nudges you.") {
        SGroup(title = "Defaults") {
            row { NavRow("Reminders for new tasks", reminderSummary(s.defaultReminders), "Added to every task or event that has a date. You can pick several.") { pickReminders = true } }
            row { NavRow("Time for all-day tasks", Fmt.minutes(s.defaultTimeMin, is24), "Their reminders fire at this time") { pickTime = true } }
            row {
                ChoiceRow(
                    "Snooze length", "Used by the Snooze button on the notification",
                    listOf(5, 10, 15, 30, 60).map { it to Fmt.offset(it) }, s.snoozeMin,
                ) { v -> onChange { it.copy(snoozeMin = v) } }
            }
        }
        SGroup(title = "Sound", footer = "Pick a chime for task reminders, or keep the phone's own ringtone. Changing it adds a separate channel in the phone's notification settings.") {
            row {
                ChoiceRow("Notification sound", "For task and habit reminders", NotifSounds.options(ctx), s.notifSound) { v ->
                    onChange { it.copy(notifSound = v) }
                    NotifSounds.preview(ctx, v)
                }
            }
        }
        SGroup(
            title = "While you use the phone",
            footer = "On the lock screen, or with the screen off, you always get the notification only.",
        ) {
            row {
                SwitchRow(
                    "Priority card", "Medium and High priority reminders also show a card over any app",
                    s.priorityOverlay,
                ) { v -> onChange { it.copy(priorityOverlay = v) } }
            }
            if (s.priorityOverlay && !perms.overlay) {
                row { StatusRow("Display over other apps", false, "", "Needed for the card to appear", "Allow") { perms.askOverlay() } }
            }
        }
        SGroup(
            title = "Urgent tasks",
            footer = "High priority reminders wake the screen and open a full-screen card with Done and Snooze, like an alarm. While you are using the phone you get the usual pop-up instead.",
        ) {
            row {
                SwitchRow("Full-screen alarm", "Wake the screen for High priority tasks", s.urgentFullScreen) { v ->
                    if (v && !perms.fullScreen) perms.askFullScreen()
                    onChange { it.copy(urgentFullScreen = v) }
                }
            }
            if (s.urgentFullScreen && !perms.fullScreen) {
                row { StatusRow("Full-screen notifications", false, "", "Needed to show over the lock screen", "Allow") { perms.askFullScreen() } }
            }
        }
        SGroup(
            title = "Live countdown",
            footer = "A quiet notification with a countdown to a High priority task that has a time, from this long before it is due. On Android 16 and newer it can also appear as a Live Update on the status bar and lock screen.",
        ) {
            row {
                ChoiceRow(
                    "Show a countdown", "Before High priority tasks",
                    listOf(0 to "Off", 5 to "5 min before", 10 to "10 min before", 15 to "15 min before", 30 to "30 min before", 60 to "1 hour before"),
                    s.liveCountdownMin,
                ) { v -> onChange { it.copy(liveCountdownMin = v) } }
            }
        }
        SGroup(
            title = "Quiet hours",
            footer = "Reminders that arrive in this window still show up, but without sound or vibration. Nothing is held back or lost.",
        ) {
            row {
                val nowMs = System.currentTimeMillis()
                if (s.muteUntil > nowMs) {
                    val until = java.time.Instant.ofEpochMilli(s.muteUntil).atZone(java.time.ZoneId.systemDefault())
                    SwitchRow("Muted until " + java.time.format.DateTimeFormatter.ofPattern("h:mm a").format(until), "Reminders still show, without sound. Turn off to end the mute now.", true) { _ -> onChange { it.copy(muteUntil = 0L) } }
                } else {
                    ChoiceRow(
                        "Mute for a while", "Silences every reminder, High priority too",
                        listOf(0 to "Off", 60 to "1 hour", 240 to "4 hours", 720 to "12 hours"), 0,
                    ) { v -> if (v > 0) onChange { it.copy(muteUntil = System.currentTimeMillis() + v * 60_000L) } }
                }
            }
            row { SwitchRow("Quiet hours", null, s.quietHours) { v -> onChange { it.copy(quietHours = v) } } }
            if (s.quietHours) {
                row {
                    ChoiceRow(
                        "Starts", "Reminders go quiet at",
                        listOf(20 * 60 to "8 pm", 21 * 60 to "9 pm", 22 * 60 to "10 pm", 23 * 60 to "11 pm", 0 to "Midnight"),
                        s.quietStartMin,
                    ) { v -> onChange { it.copy(quietStartMin = v) } }
                }
                row {
                    ChoiceRow(
                        "Ends", "Sound comes back at",
                        listOf(5 * 60 to "5 am", 6 * 60 to "6 am", 7 * 60 to "7 am", 8 * 60 to "8 am", 9 * 60 to "9 am"),
                        s.quietEndMin,
                    ) { v -> onChange { it.copy(quietEndMin = v) } }
                }
                row { SwitchRow("Let High priority through", "High priority tasks keep their sound", s.quietAllowHigh) { v -> onChange { it.copy(quietAllowHigh = v) } } }
            }
        }
        SGroup(title = "Morning summary", footer = "One quiet notification with what is due today. Skipped on days with nothing due.") {
            row { SwitchRow("Daily summary", null, s.summaryEnabled) { v -> onChange { it.copy(summaryEnabled = v) } } }
            if (s.summaryEnabled) row { NavRow("Time", Fmt.minutes(s.summaryTimeMin, is24)) { pickSummary = true } }
        }
        SGroup(title = "Try it") {
            row {
                ActionRow("Send a test notification", "A real reminder, right now") {
                    val n = LocalTime.now()
                    Notifier.show(
                        ctx,
                        Task(id = 987654, title = "Test reminder", notes = "If you can see this, reminders work.", dueDate = LocalDate.now().toEpochDay(), dueTime = n.hour * 60 + n.minute),
                        0, s.snoozeMin,
                    )
                }
            }
            row {
                ActionRow("Show a test priority card", "How Medium and High priority reminders look") {
                    val n = LocalTime.now()
                    val test = Task(
                        id = 987655, title = "Test: high priority task", notes = "This is how Medium and High priority reminders appear.",
                        priority = 3, dueDate = LocalDate.now().toEpochDay(), dueTime = n.hour * 60 + n.minute,
                    )
                    if (!com.bobby.cadence.alarm.OverlayService.show(ctx, test)) {
                        Toast.makeText(ctx, "Allow \"Display over other apps\" first", Toast.LENGTH_LONG).show()
                    }
                }
            }
        }
    }
    if (pickTime) TimePickDialog(LocalTime.of(s.defaultTimeMin / 60, s.defaultTimeMin % 60), is24, onDismiss = { pickTime = false }) { t ->
        onChange { it.copy(defaultTimeMin = t.hour * 60 + t.minute) }
    }
    if (pickSummary) TimePickDialog(LocalTime.of(s.summaryTimeMin / 60, s.summaryTimeMin % 60), is24, onDismiss = { pickSummary = false }) { t ->
        onChange { it.copy(summaryTimeMin = t.hour * 60 + t.minute) }
    }
}

// ---------------------------------------------------------------------------------------------
// Phone calendar
// ---------------------------------------------------------------------------------------------

@Composable
private fun CalendarPage(s: AppSettings, onChange: ((AppSettings) -> AppSettings) -> Unit, perms: Perms, back: () -> Unit) {
    val ctx = LocalContext.current
    SettingsPage("Calendar", back, Glyph.CALENDAR, "What the calendar shows, and your phone calendar.") {
        SGroup(title = "In Cadence's calendar", footer = "The filter button on the calendar page changes the same options.") {
            row { SwitchRow("Hide repeating tasks", "Only today's repeat is shown", s.calHideRepeating) { v -> onChange { it.copy(calHideRepeating = v) } } }
            row { SwitchRow("Hide completed tasks", null, s.calHideCompleted) { v -> onChange { it.copy(calHideCompleted = v) } } }
            row { SwitchRow("Open in week view", "Show one week instead of the whole month", s.calWeekView) { v -> onChange { it.copy(calWeekView = v) } } }
        }
        SGroup(title = "Phone calendar", footer = "Tasks added from Cadence's calendar view are always saved to the phone calendar. With the switch below on, every new task that has a date is saved there too. You can still change it per task in the editor.") {
            row {
                StatusRow(
                    "Calendar access", perms.calendar,
                    "Cadence can read and add events", "Needed to show your events and add tasks", "Allow",
                ) { perms.askCalendar() }
            }
            row {
                SwitchRow("Add new tasks automatically", "Every new task with a date also goes to the phone calendar", s.addToPhone) { v ->
                    if (v && !perms.calendar) perms.askCalendar()
                    onChange { it.copy(addToPhone = v) }
                }
            }
            if (perms.calendar) row { SwitchRow("Show calendar events", "Appear in Cadence's calendar view, read only", s.showDeviceEvents) { v -> onChange { it.copy(showDeviceEvents = v) } } }
        }
        if (perms.calendar) {
            val all = remember(perms.calendar) { CalendarBridge.allCalendars(ctx) }
            if (s.showDeviceEvents && all.isNotEmpty()) {
                all.groupBy { it.account }.forEach { (acct, list) ->
                    SGroup(title = if (acct.isBlank()) "On this phone" else acct) {
                        list.forEach { c ->
                            row {
                                SwitchRow(c.name, null, c.id !in s.hiddenCalendars) { _ ->
                                    onChange { it.copy(hiddenCalendars = if (c.id in it.hiddenCalendars) it.hiddenCalendars - c.id else it.hiddenCalendars + c.id) }
                                }
                            }
                        }
                    }
                }
            }
            val writable = remember(perms.calendar) { CalendarBridge.writableCalendars(ctx) }
            if (writable.isNotEmpty()) {
                val chosen = writable.firstOrNull { it.id == s.calendarId } ?: writable.first()
                SGroup {
                    row {
                        ChoiceRow(
                            "Save tasks to", "Calendar that receives tasks you add",
                            writable.map { it.id to (it.name + if (it.account.isNotBlank() && it.account != it.name) " · " + it.account.substringBefore('@') else "") },
                            chosen.id,
                        ) { id -> onChange { it.copy(calendarId = id, calendarName = writable.first { c -> c.id == id }.name) } }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Backup and restore
// ---------------------------------------------------------------------------------------------

@Composable
private fun DataPage(
    s: AppSettings, onChange: ((AppSettings) -> AppSettings) -> Unit,
    onExport: ((String) -> Unit) -> Unit, onImport: (String, (Int) -> Unit) -> Unit,
    onBackupNow: ((Boolean) -> Unit) -> Unit, back: () -> Unit,
) {
    val ctx = LocalContext.current
    var pendingImport by remember { mutableStateOf<Uri?>(null) }
    var undoRestoreAsk by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) onExport { json ->
            Thread {
                val ok = try {
                    ctx.contentResolver.openOutputStream(uri, "wt")?.use { it.write(json.toByteArray()) }
                    true
                } catch (e: Exception) {
                    false
                }
                (ctx as? Activity)?.runOnUiThread {
                    Toast.makeText(ctx, if (ok) "Backup saved" else "Could not save backup", Toast.LENGTH_SHORT).show()
                }
            }.start()
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> pendingImport = uri }
    var showJsonAdd by remember { mutableStateOf(false) }
    val folderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            try {
                ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            } catch (e: Exception) {
            }
            val folder = BackupFolder.folderName(ctx, uri)
            onChange { it.copy(backupEnabled = true, backupFolderUri = uri.toString(), backupFolderName = folder, lastBackupMsg = "") }
            onBackupNow { ok -> Toast.makeText(ctx, if (ok) "First backup saved" else "Could not write to that folder", Toast.LENGTH_SHORT).show() }
        }
    }

    val syncScope = rememberCoroutineScope()
    val syncApp = ctx.applicationContext as com.bobby.cadence.CadenceApp
    val syncFolderLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            try {
                ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            } catch (e: Exception) {
            }
            val folder = BackupFolder.folderName(ctx, uri)
            onChange { it.copy(syncEnabled = true, syncFolderUri = uri.toString(), syncFolderName = folder, lastSyncMsg = "") }
            syncApp.syncNow()
        }
    }

    SettingsPage("Backup and restore", back, Glyph.DRIVE, "Keep your tasks safe, or move them between phones.") {
        SGroup(
            title = "Sync with a computer",
            footer = "Cadence reads and writes one file, cadence-sync.json, in a folder that your other device can also see (Syncthing, Google Drive and so on). No account and no server. Pick the same folder on both.",
        ) {
            row {
                SwitchRow("Sync through a folder", null, s.syncEnabled) { v ->
                    if (v && s.syncFolderUri.isBlank()) syncFolderLauncher.launch(null) else onChange { it.copy(syncEnabled = v) }
                }
            }
            if (s.syncEnabled) {
                row { NavRow("Folder", s.syncFolderName.ifBlank { "Choose" }) { syncFolderLauncher.launch(null) } }
                row {
                    val last = if (s.lastSyncAt > 0L) java.time.format.DateTimeFormatter.ofPattern("d MMM, h:mm a").format(
                        java.time.LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(s.lastSyncAt), java.time.ZoneId.systemDefault()),
                    ) else "Never"
                    InfoRow("Last sync", last)
                }
                if (s.lastSyncMsg.isNotBlank()) row { InfoRow("Problem", s.lastSyncMsg, C.Danger) }
                row {
                    ActionRow("Sync now") {
                        syncScope.launch {
                            val ok = com.bobby.cadence.data.SyncRunner.run(syncApp)
                            Toast.makeText(ctx, if (ok) "Synced" else "Sync failed", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }
        }
        SGroup(
            title = "Backup file",
            footer = "A backup holds your tasks, focus history and settings. It does not hold the backup folder or phone-calendar choices, which belong to this phone.",
        ) {
            row { ActionRow("Export to a file", "Save a copy anywhere you like") { exportLauncher.launch("cadence-backup.json") } }
            row {
                ActionRow("Import from a file", "Replaces everything on this phone with the backup") {
                    importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream", "*/*"))
                }
            }
            if (java.io.File(ctx.filesDir, com.bobby.cadence.data.TaskRepository.SAFETY_FILE).exists()) {
                row { ActionRow("Undo last restore", "Goes back to what was on this phone before the last import") { undoRestoreAsk = true } }
            }
            row { ActionRow("Add from JSON", "Paste tasks a chat assistant wrote for you; they are added to what you have") { showJsonAdd = true } }
        }
        SGroup(title = "Automatic backup", footer = "Keeps the newest 7. A folder synced by Drive or similar also protects you if the phone is lost.") {
            row {
                SwitchRow("Back up automatically", null, s.backupEnabled) { v ->
                    if (v && s.backupFolderUri.isBlank()) folderLauncher.launch(null) else onChange { it.copy(backupEnabled = v) }
                }
            }
            if (s.backupEnabled) {
                row { NavRow("Folder", s.backupFolderName.ifBlank { "Choose" }) { folderLauncher.launch(null) } }
                row {
                    ChoiceRow("How often", null, listOf(1 to "Daily", 7 to "Weekly", 30 to "Monthly"), s.backupEveryDays) { v -> onChange { it.copy(backupEveryDays = v) } }
                }
                row {
                    val last = if (s.lastBackupAt > 0L) java.time.format.DateTimeFormatter.ofPattern("d MMM, h:mm a").format(
                        java.time.LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(s.lastBackupAt), java.time.ZoneId.systemDefault()),
                    ) else "Never"
                    InfoRow("Last backup", last)
                }
                if (s.lastBackupMsg.isNotBlank()) row { InfoRow("Problem", s.lastBackupMsg, C.Danger) }
                row {
                    ActionRow("Back up now") {
                        onBackupNow { ok -> Toast.makeText(ctx, if (ok) "Backup saved" else "Backup failed", Toast.LENGTH_SHORT).show() }
                    }
                }
            }
        }
    }

    if (showJsonAdd) {
        JsonAddDialog(
            onDismiss = { showJsonAdd = false },
            onAdd = { text ->
                showJsonAdd = false
                syncScope.launch {
                    val r = syncApp.repo.addFromJson(text)
                    val msg = when (r.kind) {
                        com.bobby.cadence.data.JsonImport.Result.BACKUP -> "That is a Cadence backup. Use Import from a file for that."
                        com.bobby.cadence.data.JsonImport.Result.INVALID -> "No tasks found. Paste the JSON the assistant gave you."
                        com.bobby.cadence.data.JsonImport.Result.EMPTY -> "No usable tasks in that text" + (r.problems.firstOrNull()?.let { ". $it" } ?: "")
                        else -> buildString {
                            append("Added ${r.added} task${if (r.added == 1) "" else "s"}")
                            if (r.projects > 0) append(", ${r.projects} project${if (r.projects == 1) "" else "s"}")
                            if (r.skipped > 0) append(", ${r.skipped} already here")
                            if (r.problems.isNotEmpty()) append(". ${r.problems.size} note${if (r.problems.size == 1) "" else "s"}: ${r.problems.first()}")
                        }
                    }
                    Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()
                }
            },
        )
    }

    if (undoRestoreAsk) {
        AlertDialog(
            onDismissRequest = { undoRestoreAsk = false },
            containerColor = C.SurfaceHi,
            title = { Text("Undo last restore?", color = C.Text) },
            text = { Text("Your tasks, habits, focus history and settings go back to what they were just before the last import. What is on the phone now is kept the same way, so this can be undone too.", color = C.Dim) },
            confirmButton = {
                TextButton(onClick = {
                    undoRestoreAsk = false
                    val text = try {
                        java.io.File(ctx.filesDir, com.bobby.cadence.data.TaskRepository.SAFETY_FILE).readText()
                    } catch (e: Exception) {
                        null
                    }
                    if (text == null) Toast.makeText(ctx, "Could not read the saved copy", Toast.LENGTH_SHORT).show()
                    else onImport(text) { n ->
                        Toast.makeText(ctx, if (n >= 0) "Went back to the earlier data ($n tasks)" else "Could not restore. Nothing was changed.", Toast.LENGTH_LONG).show()
                    }
                }) { Text("Go back", color = C.Danger) }
            },
            dismissButton = { TextButton(onClick = { undoRestoreAsk = false }) { Text("Cancel", color = C.Dim) } },
        )
    }

    val uri = pendingImport
    if (uri != null) {
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            containerColor = C.SurfaceHi,
            title = { Text("Replace everything?", color = C.Text) },
            text = { Text("Importing replaces your tasks, focus history and settings with the ones in the backup.", color = C.Dim) },
            confirmButton = {
                TextButton(onClick = {
                    pendingImport = null
                    val text = try {
                        ctx.contentResolver.openInputStream(uri)?.use { it.readBytes().toString(Charsets.UTF_8) }
                    } catch (e: Exception) {
                        null
                    }
                    if (text == null) Toast.makeText(ctx, "Could not read that file", Toast.LENGTH_SHORT).show()
                    else onImport(text) { n ->
                        Toast.makeText(
                            ctx,
                            when {
                                n == com.bobby.cadence.data.TaskRepository.IMPORT_TOO_NEW -> "This backup is from a newer version of Cadence. Update the app first."
                                n == com.bobby.cadence.data.TaskRepository.IMPORT_FAILED -> "Could not restore. Nothing was changed."
                                n < 0 -> "That is not a Cadence backup"
                                else -> "Imported $n tasks. What was here before is kept; see Undo last restore."
                            },
                            Toast.LENGTH_LONG,
                        ).show()
                    }
                }) { Text("Replace", color = C.Danger) }
            },
            dismissButton = { TextButton(onClick = { pendingImport = null }) { Text("Cancel", color = C.Dim) } },
        )
    }
}

/** Paste JSON from a chat assistant; "Copy prompt" gives the assistant the shape to write it in. */
@Composable
private fun JsonAddDialog(onDismiss: () -> Unit, onAdd: (String) -> Unit) {
    val ctx = LocalContext.current
    var text by remember { mutableStateOf("") }
    val clip = ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = C.SurfaceHi,
        title = { Text("Add from JSON", color = C.Text) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "Give your notes to a chat assistant together with the prompt, then paste its answer here. The tasks are added to the ones you have; nothing is replaced.",
                    color = C.Dim, style = MaterialTheme.typography.bodySmall,
                )
                Box(
                    Modifier.fillMaxWidth().height(170.dp).clip(RoundedCornerShape(12.dp)).background(C.Surface).padding(12.dp),
                ) {
                    if (text.isEmpty()) Text("Paste JSON here", color = C.Faint, style = MaterialTheme.typography.bodyMedium)
                    androidx.compose.foundation.text.BasicTextField(
                        value = text, onValueChange = { text = it.take(200_000) },
                        textStyle = MaterialTheme.typography.bodySmall.copy(color = C.Text),
                        cursorBrush = androidx.compose.ui.graphics.SolidColor(C.Accent),
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = {
                        val pasted = clip.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(ctx)?.toString()
                        if (!pasted.isNullOrBlank()) text = pasted.take(200_000)
                    }) { Text("Paste", color = C.Accent) }
                    TextButton(onClick = {
                        clip.setPrimaryClip(android.content.ClipData.newPlainText("Cadence prompt", com.bobby.cadence.data.JsonImport.PROMPT))
                        Toast.makeText(ctx, "Prompt copied", Toast.LENGTH_SHORT).show()
                    }) { Text("Copy prompt", color = C.Accent) }
                }
            }
        },
        confirmButton = { TextButton(enabled = text.isNotBlank(), onClick = { onAdd(text) }) { Text("Add", color = if (text.isNotBlank()) C.Accent else C.Faint) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = C.Dim) } },
    )
}

// ---------------------------------------------------------------------------------------------
// Permissions and reliability
// ---------------------------------------------------------------------------------------------

@Composable
private fun PermissionsPage(s: AppSettings, p: Perms, back: () -> Unit) {
    SettingsPage("Permissions", back, Glyph.LOCK, "What Cadence needs to remind you on time.") {
        SGroup(
            title = "Needed for reliable reminders",
            footer = "Each one is optional, but together they make sure a reminder shows on time, every time.",
        ) {
            row { StatusRow("Notifications", p.notifications, "Allowed", "Blocked, reminders will not show", "Allow") { p.askNotifications() } }
            row {
                StatusRow(
                    "Reminder pop-ups", p.channel, "The reminder channel is on and set to pop up",
                    "The reminder channel is off or turned down in system settings", "Fix",
                ) { p.openNotificationSettings() }
            }
            row {
                StatusRow(
                    "Unrestricted battery", p.battery, "Cadence can run in the background freely",
                    "Stops the system from delaying reminders on some phones", "Allow",
                ) { p.askBattery() }
            }
            row {
                StatusRow(
                    "Display over other apps", p.overlay, "The priority card can appear over any app",
                    "Needed for the card that shows over other apps", "Allow",
                ) { p.askOverlay() }
            }
        }
        ReminderHealthGroup()
        SGroup(title = "Optional") {
            row {
                StatusRow(
                    "Phone calendar", p.calendar, "Cadence can read and add events",
                    "Needed to show your events and add tasks to the calendar", "Allow",
                ) { p.askCalendar() }
            }
        }
        SGroup(
            title = "Still not on time?",
            footer = "Some phones (Xiaomi, Oppo, Vivo, Realme, OnePlus, Samsung) have an extra \"autostart\" or \"battery\" switch of their own. Open the app's system page and look for it. Swiping Cadence away from recents is fine; Force stop is not, because the system then cancels every alarm until you open the app again.",
        ) {
            row { ActionRow("Open Cadence in system settings") { p.openAppSettings() } }
            row { ActionRow("Notification settings") { p.openNotificationSettings() } }
        }
    }
}

/** What Cadence itself knows about reminders: the next one it has armed and the last one it showed. */
@Composable
private fun ReminderHealthGroup() {
    val ctx = LocalContext.current
    var next by remember { mutableStateOf<Long?>(null) }
    var loaded by remember { mutableStateOf(false) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        next = try {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { (ctx.applicationContext as com.bobby.cadence.CadenceApp).repo.nextReminderAt() }
        } catch (e: Exception) { null }
        loaded = true
    }
    val is24 = android.text.format.DateFormat.is24HourFormat(ctx)
    val fmt = java.time.format.DateTimeFormatter.ofPattern(if (is24) "EEE d MMM, HH:mm" else "EEE d MMM, h:mm a")
    fun show(ms: Long) = java.time.Instant.ofEpochMilli(ms).atZone(java.time.ZoneId.systemDefault()).format(fmt)
    val last = com.bobby.cadence.alarm.FiredLog.lastShown(ctx)
    val problems = remember { com.bobby.cadence.data.Health.problemCount(ctx) }
    SGroup(
        title = "What Cadence has set",
        footer = "If the next reminder here is right but it does not show on time, the phone is holding it back: check the battery and autostart settings below.",
    ) {
        row { InfoRow("Next reminder", if (!loaded) "Checking…" else next?.let { show(it) } ?: "None set") }
        row { InfoRow("Last one shown", last?.let { show(it) } ?: "None in the last 3 days") }
        row { InfoRow("Reminders last re-armed", com.bobby.cadence.data.Health.lastReconciled(ctx)?.let { show(it) } ?: "Not yet") }
        row {
            InfoRow(
                "Recent problems", if (problems == 0) "None" else "$problems, see About",
                valueColor = if (problems == 0) C.Dim else C.Danger,
            )
        }
        row {
            ActionRow("Send a test reminder", "Shows a reminder now. If you see it, notifications reach you; it does not prove a later alarm will.") {
                val now = java.time.LocalDateTime.now()
                val t = com.bobby.cadence.data.Task(
                    id = 987_654L, title = "Test reminder", dueDate = now.toLocalDate().toEpochDay(), dueTime = now.hour * 60 + now.minute,
                )
                val snooze = (ctx.applicationContext as com.bobby.cadence.CadenceApp).prefs.state.value.snoozeMin
                com.bobby.cadence.alarm.Notifier.show(ctx, t, 0, snooze)
            }
        }
    }
}

internal fun appVersion(ctx: android.content.Context): String = try {
    ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: ""
} catch (e: Exception) {
    ""
}



/** The habits settings, in the manner of Loop Habit Tracker's. */
@Composable
private fun HabitsPage(s: AppSettings, onChange: ((AppSettings) -> AppSettings) -> Unit, back: () -> Unit) {
    SettingsPage("Habits", back, Glyph.REPEAT, "How the habit list behaves.") {
        SGroup(title = "Interface") {
            row {
                SwitchRow(
                    "Toggle with short press", "Check a day with a single tap. Off: a tap asks what to do, touch and hold checks.",
                    s.habitsTapChecks,
                ) { v -> onChange { it.copy(habitsTapChecks = v) } }
            }
            row {
                SwitchRow(
                    "Reverse order of days", "Show the oldest of the last days first and today at the right.",
                    s.habitsOldestFirst,
                ) { v -> onChange { it.copy(habitsOldestFirst = v) } }
            }
            row { SegRow("First day of the week", options = listOf(true to "Monday", false to "Sunday"), selected = s.weekStartMonday) { v -> onChange { it.copy(weekStartMonday = v) } } }
            row {
                ChoiceRow(
                    "Order of habits", "Also in the View button on the Habits page",
                    listOf(0 to "My order", 1 to "Name", 2 to "Score", 3 to "Streak"), s.habitsSort,
                ) { v -> onChange { it.copy(habitsSort = v) } }
            }
        }
    }
}


/** The pages in a column that can be dragged by their handle to change the order of the nav bar. */
@Composable
private fun ReorderRows(tabs: List<Tab>, onOrder: (List<Tab>) -> Unit) {
    val rowH = with(androidx.compose.ui.platform.LocalDensity.current) { 56.dp.toPx() }
    var dragged by remember { mutableStateOf<Tab?>(null) }
    var offset by remember { mutableStateOf(0f) }
    var work by remember(tabs) { mutableStateOf(tabs) }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(C.Group)) {
        work.forEach { tab ->
            androidx.compose.runtime.key(tab) {
                val isDragged = dragged == tab
                Row(
                    Modifier.fillMaxWidth().height(56.dp)
                        .zIndex(if (isDragged) 1f else 0f)
                        .graphicsLayer { translationY = if (isDragged) offset else 0f }
                        .background(if (isDragged) C.SurfaceHi else Color.Transparent)
                        .padding(start = 18.dp, end = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(tab.label, color = C.Text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Box(
                        Modifier.size(48.dp).pointerInput(tab) {
                            detectDragGestures(
                                onDragStart = { dragged = tab; offset = 0f },
                                onDrag = { change, d ->
                                    change.consume()
                                    offset += d.y
                                    val from = work.indexOf(tab)
                                    val to = (from + (offset / rowH).roundToInt()).coerceIn(0, work.lastIndex)
                                    if (to != from) {
                                        val l = work.toMutableList(); l.remove(tab); l.add(to, tab); work = l
                                        offset -= (to - from) * rowH
                                    }
                                },
                                onDragEnd = { dragged = null; offset = 0f; onOrder(work) },
                                onDragCancel = { dragged = null; offset = 0f },
                            )
                        }.semantics { contentDescription = "Move ${tab.label}" },
                        contentAlignment = Alignment.Center,
                    ) { GlyphIcon(Glyph.MENU, C.Dim, size = 22.dp) }
                }
            }
        }
    }
}
