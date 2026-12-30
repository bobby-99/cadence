package com.bobby.cadence.ui

import android.text.format.DateFormat
import android.Manifest
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bobby.cadence.Draft
import com.bobby.cadence.MainViewModel
import com.bobby.cadence.data.Actions
import com.bobby.cadence.data.CalendarBridge
import com.bobby.cadence.data.Fmt
import com.bobby.cadence.data.Task
import com.bobby.cadence.data.date
import com.bobby.cadence.data.rule
import com.bobby.cadence.data.time
import kotlinx.coroutines.launch
import java.time.LocalDate

/** [project] null = creating a new one */
class ProjectSheetState(val project: com.bobby.cadence.data.Project?)

enum class Overlay { NONE, HABITS, CALENDAR, SETTINGS, FOCUS, TUTORIAL }

/** One-shot request from the launcher shortcut, widget or a notification tap. */
data class LaunchCommand(val action: String?, val taskId: Long, val serial: Long, val text: String? = null, val card: Boolean = false)

@Composable
fun HomeScreen(vm: MainViewModel, command: LaunchCommand?) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val is24 = remember { DateFormat.is24HourFormat(ctx) }

    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val home by vm.home.collectAsStateWithLifecycle()
    val filter by vm.filter.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val today by vm.today.collectAsStateWithLifecycle()
    val projects by vm.projects.collectAsStateWithLifecycle()
    val habitList by vm.habits.collectAsStateWithLifecycle()
    val habitLogs by vm.habitLogs.collectAsStateWithLifecycle()
    val allSubtasks by vm.subtasks.collectAsStateWithLifecycle()

    val drawer = rememberDrawerState(DrawerValue.Closed)
    val toasts = remember { mutableStateListOf<ToastItem>() }
    var openHabitId by remember { mutableStateOf<Long?>(null) }
    var overlay by remember { mutableStateOf(if (settings.onboarded) Overlay.NONE else Overlay.TUTORIAL) }
    var settingsFrom by remember { mutableStateOf(Overlay.NONE) }
    var habitDetailOpen by remember { mutableStateOf(false) }
    val openSettings = { if (overlay != Overlay.SETTINGS) settingsFrom = overlay; overlay = Overlay.SETTINGS }
    val finishTutorial = { vm.update { it.copy(onboarded = true, tours = it.tours || !settings.onboarded) }; overlay = Overlay.NONE }

    // after an update: what is new, once. A fresh install sees the tutorial instead and just records the version.
    val appCtx = androidx.compose.ui.platform.LocalContext.current
    // a build from a plain push is called "dev-...": it shows the newest notes once, like the release that follows it
    val installed = remember {
        val v = appVersion(appCtx)
        if (com.bobby.cadence.data.ReleaseNotes.isRelease(v)) v else com.bobby.cadence.data.ReleaseNotes.all.first().version
    }
    val news = remember(settings.onboarded) {
        if (!settings.onboarded) emptyList()
        else com.bobby.cadence.data.ReleaseNotes.unseen(settings.lastSeenVersion.ifBlank { "4.2.5" }, installed)
    }
    var newsOpen by remember(news) { mutableStateOf(news.isNotEmpty()) }
    androidx.compose.runtime.LaunchedEffect(settings.onboarded, installed) {
        // nothing to show: remember the version, so the next update is compared with this one
        if (com.bobby.cadence.data.ReleaseNotes.isRelease(installed) && news.isEmpty() && settings.lastSeenVersion != installed) {
            vm.update { it.copy(lastSeenVersion = installed) }
        }
    }
    if (newsOpen && overlay != Overlay.TUTORIAL) {
        WhatsNewDialog(news) {
            newsOpen = false
            vm.update { it.copy(lastSeenVersion = installed) }
        }
    }
    var quickAdd by remember { mutableStateOf<LocalDate?>(null) }
    var quickEvent by remember { mutableStateOf(false) }
    var quickOpen by remember { mutableStateOf(false) }
    var quickText by remember { mutableStateOf("") }
    var micOpen by remember { mutableStateOf(false) }
    var recurring by remember { mutableStateOf<Task?>(null) }
    var selected by remember { mutableStateOf(setOf<Long>()) }
    var bulkDelete by remember { mutableStateOf(false) }
    var bulkPriority by remember { mutableStateOf(false) }
    var editor by remember { mutableStateOf<Draft?>(null) }
    var snoozing by remember { mutableStateOf<Task?>(null) }
    var taskCard by remember { mutableStateOf<Task?>(null) }
    var projectSheet by remember { mutableStateOf<ProjectSheetState?>(null) }
    val projectOpen = remember(tasks) { tasks.filter { !it.completed && it.projectUuid != null }.groupingBy { it.projectUuid!! }.eachCount() }
    val stepsByTask = remember(allSubtasks) { allSubtasks.groupBy { it.parentUuid }.mapValues { e -> e.value.count { it.done } to e.value.size } }
    val stepListByTask = remember(allSubtasks) { allSubtasks.groupBy { it.parentUuid }.mapValues { e -> e.value.sortedBy { it.position } } }
    val projectByUuid = remember(projects) { projects.associateBy { it.uuid } }
    var focusTask by remember { mutableStateOf<Task?>(null) }
    val focusState by vm.focusState.collectAsStateWithLifecycle()
    val sessions by vm.sessions.collectAsStateWithLifecycle()
    val streaks = remember(tasks) { TaskLogic.streaks(tasks) }
    var calSelected by remember { mutableStateOf(LocalDate.now()) }
    var collapsed by remember {
        val kept = settings.foldedSections.split(",").filter { it.isNotBlank() }.toSet()
        mutableStateOf(kept + (if (settings.collapseCompleted) setOf("completed", "day-done") else setOf("day-done")))
    }
    var planOpen by remember { mutableStateOf(false) }
    val plan = remember(tasks, settings.planDay, settings.planIds, today) { planFor(tasks, settings, today) }
    val weekStart = remember(today) { today.minusDays(6).atStartOfDay(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli() }
    val weekDone = remember(tasks, weekStart) { tasks.count { it.completed && (it.completedAt ?: 0L) >= weekStart } }
    val weekFocusMin = remember(sessions, weekStart) { sessions.filter { it.startedAt >= weekStart }.sumOf { it.seconds } / 60 }
    val reviewVisible = today.dayOfWeek == java.time.DayOfWeek.SUNDAY && settings.showReviewCard && settings.reviewDismissed != today.toEpochDay() && weekDone > 0
    // one-time "leave a star" card: after three days of use, once a few tasks have been finished
    LaunchedEffect(home.loaded, settings.starFirstDay) {
        if (home.loaded && settings.starFirstDay == 0L) vm.update { it.copy(starFirstDay = today.toEpochDay()) }
    }
    val doneEver = remember(tasks) { tasks.count { it.completed } }
    val starVisible = !settings.starDone && settings.starFirstDay > 0L && today.toEpochDay() - settings.starFirstDay >= 3 && doneEver >= 3
    val showCards = filter.day == null && filter.query.isBlank() && filter.priority == null &&
        (filter.view == ViewKind.ALL || filter.view == ViewKind.TODAY) && home.loaded
    // no planned day yet: a small link under the headline instead of a card
    val showPlanLink = showCards && filter.project == null && settings.showPlanCard && plan.isEmpty() && planCandidates(tasks, today).isNotEmpty()

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { vm.refreshToday() }
    // room reserved at the bottom for the tab bar (its height plus the system navigation bar)
    val barTotal = TabBarHeight + WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    // shortcuts, widget buttons and notification taps
    LaunchedEffect(command?.serial) {
        val c = command ?: return@LaunchedEffect
        when {
            c.action == Actions.QUICK_ADD -> { overlay = Overlay.NONE; quickAdd = null; quickText = c.text ?: ""; quickOpen = true }
            c.action == Actions.OPEN_TASKS -> { overlay = Overlay.NONE; vm.resetFilter() }
            c.action == Actions.OPEN_FOCUS -> { focusTask = null; overlay = Overlay.FOCUS }
            c.action == Actions.OPEN_HABITS -> overlay = Overlay.HABITS
            c.taskId > 0 -> {
                val t = vm.repo.get(c.taskId)
                if (t != null) {
                    overlay = Overlay.NONE
                    if (c.card && !t.completed) taskCard = t
                    else if (t.rule != null && !t.completed) recurring = t else editor = Draft.from(t)
                }
            }
        }
    }

    BackHandler(enabled = overlay != Overlay.NONE) {
        if (overlay == Overlay.TUTORIAL) finishTutorial() else if (overlay == Overlay.SETTINGS) overlay = settingsFrom else overlay = Overlay.NONE
    }
    BackHandler(enabled = overlay == Overlay.NONE && drawer.isOpen) { scope.launch { drawer.close() } }
    BackHandler(enabled = overlay == Overlay.NONE && !drawer.isOpen && !filter.isDefault) { vm.resetFilter() }
    BackHandler(enabled = overlay == Overlay.NONE && selected.isNotEmpty()) { selected = emptySet() }

    fun say(msg: String, action: String? = null, onAction: (() -> Unit)? = null) {
        toasts += ToastItem(System.nanoTime(), msg, action, onAction)
        while (toasts.size > 4) toasts.removeAt(0)
    }

    var calGranted by remember { mutableStateOf(CalendarBridge.canWrite(ctx)) }
    var pendingSave by remember { mutableStateOf<Draft?>(null) }
    fun doSave(d: Draft) {
        vm.save(d) { ok -> if (!ok) say("Saved, but it could not be added to your phone calendar") }
    }
    val calLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        calGranted = CalendarBridge.canWrite(ctx)
        val p = pendingSave
        pendingSave = null
        if (p != null) doSave(if (calGranted) p else p.copy(addToCalendar = false))
    }
    fun askCalendar() {
        calLauncher.launch(arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR))
    }
    fun saveDraft(d: Draft) {
        if (d.addToCalendar && !CalendarBridge.canWrite(ctx)) { pendingSave = d; askCalendar() } else doSave(d)
    }

    // swipe sideways on empty space: the pages that are in the nav bar, in order
    fun goPage(step: Int) {
        val shown = Tab.visible(settings.hiddenPages, settings.pageOrder)
        val order = listOf(Overlay.NONE) + shown.filter { it != Tab.TASKS }.mapNotNull {
            when (it) { Tab.HABITS -> Overlay.HABITS; Tab.CALENDAR -> Overlay.CALENDAR; Tab.FOCUS -> Overlay.FOCUS; else -> null }
        }
        val i = order.indexOf(overlay)
        if (i < 0) return
        // swiping right on the first page opens the sidebar
        if (i == 0 && step < 0) { if (!drawer.isOpen) scope.launch { drawer.open() }; return }
        val n = (i + step).coerceIn(0, order.lastIndex)
        if (n == i) return
        if (settings.haptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        when (order[n]) {
            Overlay.CALENDAR -> { calSelected = filter.day ?: today; overlay = Overlay.CALENDAR }
            Overlay.FOCUS -> { focusTask = null; overlay = Overlay.FOCUS }
            else -> overlay = order[n]
        }
    }

    fun toggle(t: Task) {
        if (t.completed) {
            vm.uncomplete(t)
        } else {
            if (settings.haptics) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            vm.complete(t)
            say("Completed", "Undo") { vm.uncomplete(t) }
        }
    }

    // confetti when today's last open task is completed (not on first load, not when nothing was planned)
    var confettiOn by remember { mutableStateOf(false) }
    var prevLeft by remember { mutableStateOf<Int?>(null) }
    val leftNow = home.totalToday - home.doneToday
    LaunchedEffect(leftNow, home.totalToday) {
        val p = prevLeft
        if (p != null && p > 0 && leftNow <= 0 && home.totalToday > 0 && settings.confetti) confettiOn = true
        prevLeft = leftNow
    }

    fun remove(t: Task) {
        vm.delete(t)
        say("Deleted", "Undo") { vm.restore(t) }
    }

    if (bulkDelete) {
        val victims = home.sections.flatMap { it.tasks }.filter { it.id in selected }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { bulkDelete = false },
            containerColor = C.SurfaceHi,
            title = { Text("Delete ${victims.size} task" + (if (victims.size == 1) "?" else "s?"), color = C.Text) },
            text = { Text("Repeating tasks lose only the selected occurrence. You can undo right after, and they stay in the recycle bin for 30 days.", color = C.Dim) },
            confirmButton = {
                TextButton(onClick = {
                    bulkDelete = false
                    victims.forEach { vm.delete(it) }
                    say("Deleted ${victims.size}", "Undo") { victims.forEach { vm.restore(it) } }
                    selected = emptySet()
                }) { Text("Delete", color = C.Danger) }
            },
            dismissButton = { TextButton(onClick = { bulkDelete = false }) { Text("Cancel", color = C.Dim) } },
        )
    }
    if (bulkPriority) {
        val targets = home.sections.flatMap { it.tasks }.filter { it.id in selected }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { bulkPriority = false },
            containerColor = C.SurfaceHi,
            title = { Text("Priority for ${targets.size}", color = C.Text) },
            text = {
                Column {
                    listOf(0 to "None", 1 to "Low", 2 to "Medium", 3 to "High").forEach { (v, label) ->
                        Text(
                            label, color = C.Text, style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).tap {
                                bulkPriority = false
                                vm.putBack(targets.map { it.copy(priority = v) })
                                say("Priority set on ${targets.size}", "Undo") { vm.putBack(targets) }
                                selected = emptySet()
                            }.padding(vertical = 12.dp, horizontal = 8.dp),
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { bulkPriority = false }) { Text("Cancel", color = C.Dim) } },
        )
    }

    androidx.compose.runtime.CompositionLocalProvider(LocalOpenSettings provides { openSettings() }) {
    ModalNavigationDrawer(
        drawerState = drawer,
        gesturesEnabled = overlay == Overlay.NONE,
        scrimColor = C.Scrim,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = C.Surface,
                drawerContentColor = C.Text,
                drawerShape = RoundedCornerShape(topEnd = 32.dp, bottomEnd = 32.dp),
                windowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0),
                modifier = Modifier.fillMaxHeight(),
            ) {
                DrawerContent(
                    filter = filter,
                    home = home,
                    settings = settings,
                    onView = { v -> vm.setView(v); scope.launch { drawer.close() } },
                    onPriority = { vm.setPriority(it) },
                    onSort = { m -> vm.update { it.copy(sort = m) } },
                    onShowCompleted = { v -> vm.update { it.copy(showCompleted = v) } },
                    projects = projects,
                    projectOpen = projectOpen,
                    onProject = { vm.setProject(it); scope.launch { drawer.close() } },
                    onNewProject = { projectSheet = ProjectSheetState(null); scope.launch { drawer.close() } },
                    onProjectsInViews = { v -> vm.update { it.copy(projectsInViews = v) } },
                    onReset = { vm.resetFilter(); scope.launch { drawer.close() } },
                )
            }
        },
    ) {
        Box(Modifier.fillMaxSize().background(C.Bg)) {
            if (confettiOn) ConfettiBurst(Modifier.fillMaxSize().zIndex(10f)) { confettiOn = false }
            // ---- main list ----
            PageFade(visible = overlay == Overlay.NONE || overlay == Overlay.TUTORIAL, key = "home", modifier = Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().statusBarsPadding().padding(bottom = barTotal).pageSwipe { goPage(it) }) {
                val allShown = home.sections.flatMap { it.tasks }
                val picked = allShown.filter { it.id in selected }
                if (picked.isNotEmpty()) Row(
                    Modifier.fillMaxWidth().padding(start = PageSide, end = PageSide, top = PageTop, bottom = 8.dp).height(ControlSize),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    IconTap(Glyph.CLOSE, "Clear selection", { selected = emptySet() })
                    Text("${picked.size} selected", color = C.Text, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f).padding(start = 8.dp), maxLines = 1)
                    for ((label, act) in listOf<Pair<String, () -> Unit>>(
                        "Done" to {
                            val open = picked.filter { !it.completed }
                            open.forEach { vm.complete(it) }
                            say("Completed ${open.size}", "Undo") { open.forEach { vm.uncomplete(it) } }
                            selected = emptySet()
                        },
                        "Tomorrow" to {
                            val old = picked.filter { !it.completed }
                            old.forEach { vm.moveTask(it, today.plusDays(1)) }
                            say("Moved ${old.size} to tomorrow", "Undo") { vm.putBack(old) }
                            selected = emptySet()
                        },
                        "Priority" to { bulkPriority = true },
                        "Delete" to { bulkDelete = true },
                    )) {
                        Text(
                            label, color = if (label == "Delete") C.Danger else C.Accent, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clip(CircleShape).tap(onClick = act).padding(horizontal = 8.dp, vertical = 10.dp),
                        )
                    }
                } else Row(
                    Modifier.fillMaxWidth().padding(start = PageSide, end = PageSide, top = PageTop, bottom = 8.dp).height(ControlSize),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconTap(Glyph.MENU, "Open menu", { scope.launch { drawer.open() } })
                    HomeSearch(filter.query, { vm.setQuery(it) }, Modifier.weight(1f))
                    IconTap(MicIcon, "Dictate a task", { micOpen = true })
                    IconTap(Glyph.GEAR, "Settings", { openSettings() })
                }

                val nextUp: Task? = if (filter.day == null && (filter.view == ViewKind.ALL || filter.view == ViewKind.TODAY)) {
                    val now = java.time.LocalTime.now()
                    home.sections.firstOrNull { it.key == "today" }?.tasks
                        ?.firstOrNull { !it.completed && it.time != null && !it.time!!.isBefore(now) }
                } else null
                val listState = rememberLazyListState()
                LazyColumn(
                    state = listState,
                    modifier = Modifier.weight(1f).edgeFade(listState),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    val activeProject = projectByUuid[filter.project]
                    if (activeProject != null) item(key = "projecthead") {
                        val mine = tasks.filter { it.projectUuid == activeProject.uuid }
                        ProjectHeader(
                            project = activeProject,
                            done = mine.count { it.completed }, total = mine.size,
                            onEdit = { projectSheet = ProjectSheetState(activeProject) },
                            onClose = { vm.resetFilter() },
                        )
                    } else item(key = "header") {
                        Header(filter, home, today, nextUp, onPlan = if (showPlanLink) ({ planOpen = true }) else null, onOpenNext = nextUp?.let { n -> { if (n.rule != null && !n.completed) recurring = n else editor = Draft.from(n) } }, onClearDay = { vm.setDay(null) }, onClearPriority = { vm.setPriority(null) }, onClearQuery = { vm.setQuery("") })
                    }

                    if (filter.query.isNotBlank()) {
                        val others = UnifiedSearch.find(filter.query, habitList, projects, sessions)
                        if (others.isNotEmpty()) item(key = "alsofound") {
                            Column(Modifier.fillMaxWidth().padding(bottom = 10.dp).clip(RoundedCornerShape(20.dp)).background(C.Card).padding(vertical = 6.dp)) {
                                Text("ALSO FOUND", color = C.Faint, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 2.dp))
                                others.forEach { hit ->
                                    Row(
                                        Modifier.fillMaxWidth().tap {
                                            when (hit.kind) {
                                                UnifiedSearch.Kind.HABIT -> { openHabitId = hit.id; overlay = Overlay.HABITS }
                                                UnifiedSearch.Kind.PROJECT -> { vm.setQuery(""); vm.setProject(hit.uuid) }
                                                UnifiedSearch.Kind.FOCUS -> { focusTask = null; overlay = Overlay.FOCUS }
                                            }
                                        }.padding(horizontal = 16.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(hit.title, color = C.Text, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                        Text(hit.detail, color = C.Dim, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                    }
                                }
                            }
                        }
                    }

                    if (filter.project == null && filter.day == null && (filter.view == ViewKind.ALL || filter.view == ViewKind.TODAY) && filter.query.isBlank() &&
                        habitList.any { it.showOnTasks && !it.archived }
                    ) {
                        item(key = "habitstrip") {
                            HabitStrip(
                                habits = habitList.filter { it.showOnTasks && !it.archived }, logs = habitLogs, today = today, mondayFirst = settings.weekStartMonday,
                                onSetCount = { h, d, n -> vm.setHabitCount(h, d, n) },
                                onOpen = { overlay = Overlay.HABITS },
                                modifier = Modifier.padding(bottom = 10.dp).animateItem(),
                            )
                        }
                    }

                    if (showCards && filter.project == null) {
                        if (reviewVisible) {
                            item(key = "review") {
                                ReviewCard(
                                    done = weekDone, focusMinutes = weekFocusMin, bestStreak = streaks.values.maxOrNull() ?: 0,
                                    overdue = home.overdue,
                                    onDismiss = { vm.update { it.copy(reviewDismissed = today.toEpochDay()) } },
                                    modifier = Modifier.padding(bottom = 10.dp).animateItem(),
                                )
                            }
                        }
                        if (starVisible) item(key = "star") {
                            StarCard(
                                onStar = {
                                    vm.update { it.copy(starDone = true) }
                                    launchOrToast(ctx, "No browser found", android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(REPO_URL)))
                                },
                                onDismiss = { vm.update { it.copy(starDone = true) } },
                                modifier = Modifier.padding(bottom = 10.dp).animateItem(),
                            )
                        }
                        if (settings.showPlanCard && plan.isNotEmpty()) item(key = "plan") {
                            PlanCard(
                                plan = plan,
                                onChoose = { planOpen = true },
                                onToggle = { toggle(it) },
                                onOpen = { if (it.rule != null && !it.completed) recurring = it else editor = Draft.from(it) },
                                modifier = Modifier.padding(bottom = 10.dp).animateItem(),
                            )
                        }
                    }

                    if (home.loaded && home.sections.isEmpty()) {
                        item(key = "empty") {
                            val (title, hint) = emptyText(filter)
                            EmptyState(title, hint)
                        }
                    }

                    home.sections.forEachIndexed { sectionIndex, section ->
                        val isCollapsed = section.collapsible && section.key in collapsed
                        item(key = "h-${section.key}") {
                            SectionHeader(
                                section, isCollapsed,
                                if (section.collapsible) ({
                                    collapsed = if (section.key in collapsed) collapsed - section.key else collapsed + section.key
                                    // Today, Upcoming and the rest stay folded or open next time; Completed follows its own setting
                                    val keep = collapsed.filter { it != "completed" && it != "day-done" }.joinToString(",")
                                    vm.update { it.copy(foldedSections = keep) }
                                }) else null,
                                first = sectionIndex == 0,
                                action = if (section.key == "overdue") ("Move all to today" to {
                                    vm.moveOverdue { old ->
                                        say("Moved ${old.size} to today", "Undo") { vm.putBack(old) }
                                    }
                                }) else null,
                            )
                        }
                        if (!isCollapsed) {
                            items(section.tasks.size, key = { section.tasks[it].id }) { i ->
                                val t = section.tasks[i]
                                TaskRow(
                                    first = i == 0,
                                    last = i == section.tasks.lastIndex,
                                    task = t,
                                    today = today,
                                    is24 = is24,
                                    showDate = filter.day == null && !(section.key == "today"),
                                    selecting = selected.isNotEmpty(),
                                    selected = t.id in selected,
                                    onLongPress = { selected = selected + t.id },
                                    onToggle = { if (selected.isNotEmpty()) selected = if (t.id in selected) selected - t.id else selected + t.id else toggle(t) },
                                    onOpen = { if (selected.isNotEmpty()) selected = if (t.id in selected) selected - t.id else selected + t.id else if (t.rule != null && !t.completed) recurring = t else editor = Draft.from(t) },
                                    onEdit = { editor = Draft.from(t) },
                                    onSnooze = { snoozing = t },
                                    onFocus = { focusTask = t; overlay = Overlay.FOCUS },
                                    streak = streaks[t.seriesId] ?: 0,
                                    project = if (filter.project == null) projectByUuid[t.projectUuid]?.let { it.name to androidx.compose.ui.graphics.Color(it.color) } else null,
                                    steps = stepsByTask[t.uuid],
                                    stepList = if (settings.showSteps) stepListByTask[t.uuid].orEmpty() else emptyList(),
                                    onStep = { vm.toggleSubtask(it) },
                                    highlight = t.id == nextUp?.id,
                                    onSwipeComplete = { toggle(t) },
                                    onSwipeDelete = { remove(t) },
                                    modifier = Modifier.animateItem(),
                                )
                            }
                        }
                    }
                }
            }
            }

            // ---- habits overlay ----
            PageFade(visible = overlay == Overlay.HABITS, key = "habits", modifier = Modifier.fillMaxSize().statusBarsPadding().padding(bottom = barTotal).consumeWindowInsets(WindowInsets.navigationBars).pageSwipe { if (!habitDetailOpen) goPage(it) }) {
                HabitsScreen(
                    habits = habitList, logs = habitLogs, today = today, mondayFirst = settings.weekStartMonday, is24 = is24,
                    active = overlay == Overlay.HABITS,
                    openHabit = openHabitId, onOpenedHabit = { openHabitId = null }, onDetailChange = { habitDetailOpen = it }, haptics = settings.haptics,
                    grid = settings.habitsGrid, sort = settings.habitsSort, tapChecks = settings.habitsTapChecks, oldestFirst = settings.habitsOldestFirst,
                    onView = { g, so -> vm.update { it.copy(habitsGrid = g, habitsSort = so) } },
                    onSave = { vm.saveHabit(it) },
                    onSetCount = { h, d, n -> vm.setHabitCount(h, d, n) },
                    onBump = { h, d, n -> vm.bumpHabit(h, d, n) },
                    onArchive = { h, a -> vm.archiveHabit(h, a); say(if (a) "Archived ${h.name}" else "${h.name} is back") },
                    onDelete = { h -> vm.deleteHabit(h) { marks -> say("Deleted ${h.name}", "Undo") { vm.restoreHabit(h, marks) } } },
                )
            }

            // ---- calendar overlay ----
            PageFade(visible = overlay == Overlay.CALENDAR, key = "calendar", modifier = Modifier.fillMaxSize().padding(bottom = barTotal).consumeWindowInsets(WindowInsets.navigationBars).pageSwipe { goPage(it) }) {
                    CalendarScreen(
                        allTasks = tasks,
                        today = today,
                        weekStartMonday = settings.weekStartMonday,
                        is24 = is24,
                        selected = calSelected,
                        showDeviceEvents = settings.showDeviceEvents,
                        hiddenCalendars = settings.hiddenCalendars,
                        settings = settings,
                        onSettings = { f -> vm.update(f) },
                        onSelect = { calSelected = it },
                        onClose = { overlay = Overlay.NONE },
                        onAddForDay = { quickAdd = it; quickEvent = false; quickText = ""; quickOpen = true },
                        onAddEventForDay = { quickAdd = it; quickEvent = true; quickText = ""; quickOpen = true },
                        onShowInList = { d -> vm.setDay(d); overlay = Overlay.NONE },
                        onToggle = { toggle(it) },
                        projects = projects,
                        onOpen = { if (it.rule != null && !it.completed) recurring = it else editor = Draft.from(it) },
                        onMoveTask = { t, d ->
                            val from = t.date
                            vm.moveTask(t, d)
                            say("Moved to " + Fmt.date(d, today), if (from != null) "Undo" else null) { from?.let { f -> vm.moveTask(t, f) } }
                        },
                        onMoveDeviceEvent = { e, d, reload ->
                            vm.moveDeviceEvent(e, d) { err ->
                                reload()
                                say(err ?: ("Moved to " + Fmt.date(d, today)))
                            }
                        },
                    )
            }

            // ---- focus overlay ----
            // while a round runs the bar slides away and the page takes the whole screen; pausing brings the bar back
            val immersive = overlay == Overlay.FOCUS && settings.focusFullscreen && FocusUi.expanded && focusState.active && focusState.running
            // truly full screen: the system status and navigation bars hide too (a swipe from the edge shows them briefly)
            val hostView = androidx.compose.ui.platform.LocalView.current
            androidx.compose.runtime.DisposableEffect(immersive) {
                var ctx = hostView.context
                while (ctx is android.content.ContextWrapper && ctx !is android.app.Activity) ctx = ctx.baseContext
                val win = (ctx as? android.app.Activity)?.window
                val ctl = win?.let { androidx.core.view.WindowCompat.getInsetsController(it, hostView) }
                if (immersive && ctl != null) {
                    ctl.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    ctl.hide(androidx.core.view.WindowInsetsCompat.Type.systemBars())
                }
                onDispose { ctl?.show(androidx.core.view.WindowInsetsCompat.Type.systemBars()) }
            }
            val focusBottom by androidx.compose.animation.core.animateDpAsState(
                if (immersive) WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding() else barTotal,
                tween(260), label = "focusBottom",
            )
            PageFade(visible = overlay == Overlay.FOCUS, key = "focus", modifier = Modifier.fillMaxSize().padding(bottom = focusBottom).consumeWindowInsets(WindowInsets.navigationBars).pageSwipe { if (!(FocusUi.expanded && focusState.active)) goPage(it) }) {
                    FocusScreen(
                        state = focusState,
                        settings = settings,
                        tasks = tasks,
                        sessions = sessions,
                        today = today,
                        linkTask = focusTask,
                        onClose = { overlay = Overlay.NONE },
                        onSettings = { f -> vm.update(f) },
                        onStart = { m, tag, t, mins -> vm.startFocus(m, tag, t, mins) },
                        onToggle = { vm.focus.toggle() },
                        onSkip = { vm.focus.skip() },
                        onStop = { vm.focus.stop() },
                        onPhaseEnd = { vm.focus.onPhaseEnd() },
                        onCompleteTask = { t -> toggle(t) },
                        onNote = { id, text -> vm.setFocusNote(id, text) },
                        onDeleteSession = { s -> vm.deleteSession(s) },
                    )
            }

            // ---- settings overlay ----
            PageFade(visible = overlay == Overlay.SETTINGS, key = "settings", modifier = Modifier.fillMaxSize().padding(bottom = barTotal).consumeWindowInsets(WindowInsets.navigationBars)) {
                    SettingsScreen(
                        settings = settings,
                        is24 = is24,
                        onChange = { f -> vm.update(f) },
                        onClose = { overlay = settingsFrom },
                        onExport = { cb -> vm.export(cb) },
                        onImport = { text, cb -> vm.import(text, cb) },
                        onClearCompleted = { cb -> vm.clearCompleted(cb) },
                        onBackupNow = { cb -> vm.backupNow(cb) },
                        onReplayTutorial = { overlay = Overlay.TUTORIAL },
                        onOpenPage = { tab ->
                            when (tab) {
                                Tab.HABITS -> overlay = Overlay.HABITS
                                Tab.CALENDAR -> { calSelected = filter.day ?: today; overlay = Overlay.CALENDAR }
                                Tab.FOCUS -> { focusTask = null; overlay = Overlay.FOCUS }
                                else -> overlay = Overlay.NONE
                            }
                        },
                        hubModifier = Modifier.pageSwipe { goPage(it) },
                    )
            }

            // ---- first visit of a page: a short tour, once ----
            run {
                val introTab = when (overlay) { Overlay.NONE -> Tab.TASKS; Overlay.HABITS -> Tab.HABITS; Overlay.CALENDAR -> Tab.CALENDAR; Overlay.FOCUS -> Tab.FOCUS; else -> null }
                val seen = settings.seenIntros.split(',').map { it.trim() }
                if (introTab != null && settings.onboarded && settings.tours && !newsOpen && introTab.name !in seen) {
                    PageIntroDialog(introTab) { vm.update { it.copy(seenIntros = (seen + introTab.name).filter { n -> n.isNotEmpty() }.joinToString(",")) } }
                }
            }

            // ---- tab bar ----
            AnimatedVisibility(
                visible = overlay != Overlay.TUTORIAL && !immersive,
                enter = slideInVertically(tween(260)) { it } + fadeIn(tween(200)),
                exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(160)),
                modifier = Modifier.align(Alignment.BottomCenter).zIndex(2f),
            ) {
                TabBar(
                    selected = when (overlay) { Overlay.HABITS -> Tab.HABITS; Overlay.CALENDAR -> Tab.CALENDAR; Overlay.FOCUS -> Tab.FOCUS; Overlay.SETTINGS -> Tab.SETTINGS; else -> Tab.TASKS },
                    focusRunning = focusState.active,
                    tabs = Tab.visible(settings.hiddenPages, settings.pageOrder),
                    onSelect = { tab ->
                        if (settings.haptics) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        when (tab) {
                            Tab.TASKS -> overlay = Overlay.NONE
                            Tab.HABITS -> overlay = Overlay.HABITS
                            Tab.CALENDAR -> { calSelected = filter.day ?: today; overlay = Overlay.CALENDAR }
                            Tab.FOCUS -> { focusTask = null; overlay = Overlay.FOCUS }
                            Tab.SETTINGS -> openSettings()
                        }
                    },
                )
            }

            ToastStack(
                toasts,
                onRemove = { toasts.remove(it) },
                modifier = Modifier.align(Alignment.BottomCenter).zIndex(2f).fillMaxWidth()
                    .padding(bottom = barTotal + 12.dp, start = 20.dp, end = 20.dp),
            )

            // floating + above the right end of the nav bar, for quick access; it rides up above any toasts
            val fabLift by androidx.compose.animation.core.animateDpAsState(ToastSlot * toasts.size, androidx.compose.animation.core.tween(180), label = "fabLift")
            if (overlay == Overlay.NONE) {
                Box(
                    Modifier.align(Alignment.BottomEnd).zIndex(2f).padding(end = 34.dp, bottom = barTotal + 6.dp + fabLift)
                        .size(ControlSize).clip(CircleShape).accentFill(CircleShape)
                        .tap { quickAdd = null; quickText = ""; quickOpen = true },
                    contentAlignment = Alignment.Center,
                ) { GlyphIcon(Glyph.PLUS, C.AccentOn, size = 26.dp) }
            }

            // ---- first-run tutorial ----
            AnimatedVisibility(
                visible = overlay == Overlay.TUTORIAL,
                modifier = Modifier.zIndex(3f),
                enter = fadeIn(tween(220)),
                exit = fadeOut(tween(180)),
            ) {
                OnboardingScreen(is24 = is24, onFinish = { finishTutorial() })
            }
        }
    }
    }

    // ---- sheets ----
    if (quickOpen) {
        val forDay = quickAdd
        QuickAddSheet(
            defaultDate = forDay,
            initialText = quickText,
            settings = settings,
            is24 = is24,
            today = today,
            projects = projects,
            defaultProject = filter.project,
            asEvent = quickEvent,
            phoneCalendarAvailable = calGranted,
            createGroup = { n, c, done -> vm.saveProject(com.bobby.cadence.data.Project(name = n, color = c), done) },
            onDismiss = { quickOpen = false; quickAdd = null; quickEvent = false; quickText = "" },
            onAdd = { d ->
                // added from the calendar view: also written to the phone calendar
                saveDraft(if ((quickAdd != null || settings.addToPhone) && !d.isEvent && d.date != null) d.copy(addToCalendar = true) else d)
                if (!settings.keepAdding) {
                    quickOpen = false
                    quickAdd = null
                    quickEvent = false
                }
                val whenText = d.date?.let { Fmt.date(it, today) + (d.time?.let { t -> " · " + Fmt.time(t, is24) } ?: "") }
                say((if (d.isEvent) "Event added" else "Added") + (if (whenText != null) " · $whenText" else ""))
            },
            onAddMany = { ds ->
                ds.forEach { saveDraft(if ((quickAdd != null || settings.addToPhone) && !it.isEvent && it.date != null) it.copy(addToCalendar = true) else it) }
                if (!settings.keepAdding) {
                    quickOpen = false
                    quickAdd = null
                    quickEvent = false
                }
                say("Added ${ds.size} tasks")
            },
            onMore = { d ->
                val fromCal = (quickAdd != null || settings.addToPhone) && !d.isEvent && d.date != null
                quickOpen = false
                quickAdd = null
                quickEvent = false
                editor = if (fromCal) d.copy(addToCalendar = true) else d
            },
        )
    }

    if (micOpen) {
        MicSheet(
            settings = settings,
            is24 = is24,
            today = today,
            onDismiss = { micOpen = false },
            onAdd = { d ->
                saveDraft(if (settings.addToPhone && !d.isEvent && d.date != null) d.copy(addToCalendar = true) else d)
                micOpen = false
                val whenText = d.date?.let { Fmt.date(it, today) + (d.time?.let { t -> " \u00B7 " + Fmt.time(t, is24) } ?: "") }
                say(if (whenText != null) "Added \u00B7 $whenText" else "Added")
            },
            onEdit = { d -> micOpen = false; editor = if (settings.addToPhone && !d.isEvent && d.date != null) d.copy(addToCalendar = true) else d },
        )
    }

    if (planOpen) {
        PlanPicker(
            candidates = remember(tasks, today) { planCandidates(tasks, today) },
            initial = if (settings.planDay == today.toEpochDay()) settings.planIds else emptyList(),
            onDismiss = { planOpen = false },
            onSave = { ids ->
                vm.update { it.copy(planDay = today.toEpochDay(), planIds = ids) }
                planOpen = false
            },
        )
    }

    val rt = recurring
    if (rt != null) {
        RecurringSheet(
            task = rt,
            today = today,
            is24 = is24,
            onDismiss = { recurring = null },
            onComplete = { recurring = null; toggle(rt) },
            onSkip = { recurring = null; vm.skip(rt); say("Skipped to the next one") },
            onEditRepeat = { recurring = null; editor = Draft.from(rt) },
            onDelete = { recurring = null; remove(rt) },
        )
    }

    val ps = projectSheet
    if (ps != null) {
        val p = ps.project
        ProjectSheet(
            initial = p,
            onDismiss = { projectSheet = null },
            onSave = { name, color, rem ->
                projectSheet = null
                vm.saveProject((p ?: com.bobby.cadence.data.Project(name = name, color = color)).copy(name = name, color = color, defaultReminder = rem)) { uuid ->
                    if (p == null && filter.project == null && !quickOpen && editor == null) vm.setProject(uuid)
                }
            },
            onArchive = p?.let { pr -> { projectSheet = null; vm.archiveProject(pr, !pr.archived); say(if (pr.archived) "Restored ${pr.name}" else "Archived ${pr.name}") } },
            onDelete = p?.let { pr -> { projectSheet = null; vm.deleteProject(pr); say("Project deleted") } },
        )
    }

    val tc = taskCard
    if (tc != null) {
        TaskCard(
            task = tc, today = today, is24 = is24,
            onDone = { taskCard = null; toggle(tc) },
            onSnooze = { m -> taskCard = null; vm.snoozeUntil(tc, System.currentTimeMillis() + m * 60_000L, null) { old ->
                say("Snoozed for $m min", if (old != null) "Undo" else null) { if (old != null) vm.putBack(listOf(old)) } } },
            onSnoozeUntil = { millis -> taskCard = null; vm.snoozeUntil(tc, millis, null) { old ->
                say("Snoozed", if (old != null) "Undo" else null) { if (old != null) vm.putBack(listOf(old)) } } },
            onEdit = { taskCard = null; if (tc.rule != null) recurring = tc else editor = Draft.from(tc) },
            onDismiss = { taskCard = null },
        )
    }

    val sn = snoozing
    if (sn != null) {
        SnoozeSheet(
            title = sn.title,
            is24 = is24,
            today = today,
            recent = settings.recentSnoozes,
            onDismiss = { snoozing = null },
            onSnooze = { millis, custom ->
                snoozing = null
                vm.snoozeUntil(sn, millis, custom) { old ->
                    val at = java.time.Instant.ofEpochMilli(millis).atZone(java.time.ZoneId.systemDefault())
                    val whenText = Fmt.date(at.toLocalDate(), today) + " \u00B7 " + Fmt.time(at.toLocalTime(), is24)
                    say("Snoozed \u00B7 $whenText", if (old != null) "Undo" else null) { if (old != null) vm.putBack(listOf(old)) }
                }
            },
        )
    }

    val ed = editor
    if (ed != null) {
        EditorSheet(
            initial = ed,
            is24 = is24,
            today = today,
            projects = projects.filter { !it.archived || it.uuid == ed.projectUuid },
            storedSubtasks = allSubtasks.filter { it.parentUuid == ed.base?.uuid },
            onNewProject = { projectSheet = ProjectSheetState(null) },
            defaultReminders = settings.defaultReminders,
            onDismiss = { editor = null },
            onSave = { d -> saveDraft(d); editor = null },
            calendarGranted = calGranted,
            onRequestCalendar = { askCalendar() },
            onDelete = ed.base?.let { base -> { editor = null; remove(base) } },
        )
    }
}

private fun emptyText(f: UiFilter): Pair<String, String> = when {
    f.query.isNotBlank() -> "No matches" to "Nothing found for \"${f.query}\"."
    f.day != null -> "Nothing on this day" to "Tap the add bar to plan something."
    f.view == ViewKind.OVERDUE -> "Nothing overdue" to "You are all caught up."
    f.view == ViewKind.TODAY -> "Clear for today" to "Enjoy it, or add something."
    f.view == ViewKind.COMPLETED -> "Nothing completed yet" to "Finished tasks show up here."
    f.view == ViewKind.REPEATING -> "No repeating tasks" to "Try typing \"every monday\" in a task."
    f.view == ViewKind.UPCOMING -> "Nothing upcoming" to "Tasks with a future date appear here."
    else -> "No tasks yet" to "Tap the add bar and type anything.\nTry \"call mom tomorrow 6pm\"."
}

@Composable
private fun Header(
    f: UiFilter,
    home: com.bobby.cadence.HomeState,
    today: LocalDate,
    nextUp: Task?,
    onPlan: (() -> Unit)?,
    onOpenNext: (() -> Unit)? = null,
    onClearDay: () -> Unit,
    onClearPriority: () -> Unit,
    onClearQuery: () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        val left = home.totalToday - home.doneToday
        val dayView = f.day == null && (f.view == ViewKind.ALL || f.view == ViewKind.TODAY)
        if (dayView) {
            val ctx = androidx.compose.ui.platform.LocalContext.current
            val is24 = remember { android.text.format.DateFormat.is24HourFormat(ctx) }
            val clock by androidx.compose.runtime.produceState(java.time.LocalTime.now()) {
                while (true) { value = java.time.LocalTime.now(); kotlinx.coroutines.delay(15_000) }
            }
            // the date, big, with the time small beside it
            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    Fmt.dayShort(today).replace(",", ""),
                    color = C.Text, style = MaterialTheme.typography.headlineLarge.copy(fontSize = 30.sp), fontWeight = FontWeight.SemiBold, maxLines = 1,
                )
                Text(
                    Fmt.time(clock.withSecond(0), is24),
                    color = C.Dim, style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                    modifier = Modifier.padding(bottom = 5.dp),
                )
            }
            // a calm line about what is left, with the plan button beside it
            Row(Modifier.fillMaxWidth().padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val line = if (left <= 0) "All clear today" else (if (left == 1) "1 thing" else "$left things") + " left today"
                    androidx.compose.animation.AnimatedContent(
                        targetState = line,
                        transitionSpec = { androidx.compose.animation.fadeIn(androidx.compose.animation.core.tween(220)) togetherWith androidx.compose.animation.fadeOut(androidx.compose.animation.core.tween(120)) },
                        label = "left",
                    ) { t ->
                        Text(
                            t, color = C.Dim, maxLines = 1,
                            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.SansSerif, fontWeight = FontWeight.Light, letterSpacing = 0.2.sp),
                        )
                    }
                    val sub = buildList {
                        val nextTime = nextUp?.time
                        if (nextTime != null) {
                            val mins = java.time.Duration.between(java.time.LocalTime.now(), nextTime).toMinutes().toInt().coerceAtLeast(0)
                            add("Next up in " + (if (mins == 0) "a moment" else Fmt.offset(mins)))
                        }
                        if (home.totalToday > 0) add("${home.doneToday} of ${home.totalToday} done")
                    }.joinToString("  \u00B7  ")
                    if (sub.isNotEmpty()) Text(sub, modifier = if (onOpenNext != null && nextUp?.time != null) Modifier.tap { onOpenNext() } else Modifier, color = C.Faint, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp))
                    if (home.overdue > 0) Text("${home.overdue} overdue", color = C.Danger, style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp))
                }
                if (onPlan != null) {
                    Box(
                        Modifier.padding(start = 12.dp).height(38.dp).clip(CircleShape).accentFill(CircleShape).tap { onPlan() }.padding(horizontal = 18.dp),
                        contentAlignment = Alignment.Center,
                    ) { Text("Plan your day", color = C.AccentOn, maxLines = 1, style = MaterialTheme.typography.labelLarge.copy(fontSize = 14.sp), fontWeight = FontWeight.SemiBold) }
                }
            }
        } else {
            Text(
                Fmt.dayLong(today), color = C.Dim,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
            )
            val title = if (f.day != null) Fmt.date(f.day, today) else f.view.label
            Text(title, color = C.Text, style = MaterialTheme.typography.headlineLarge.copy(fontSize = 26.sp), maxLines = 2, modifier = Modifier.padding(top = 2.dp))
        }

        val chips = ArrayList<Pair<String, () -> Unit>>()
        if (f.day != null) chips += ("Day: " + Fmt.dayShort(f.day) + "  \u2715") to onClearDay
        if (f.priority != null) chips += (priorityLabel(f.priority) + " priority  \u2715") to onClearPriority
        if (f.query.isNotBlank()) chips += ("\"${f.query.trim()}\"  \u2715") to onClearQuery
        if (chips.isNotEmpty()) {
            Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                chips.forEach { (t, c) -> Pill(t, selected = true, onClick = c) }
            }
        }
    }
}


/** Search at the top of Home. The list below narrows as you type. */
@Composable
private fun HomeSearch(query: String, onQuery: (String) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.height(ControlSize).clip(CircleShape).background(C.SurfaceHi).padding(start = 12.dp, end = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        GlyphIcon(Glyph.SEARCH, C.Faint, size = 18.dp)
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) Text("Search everything", color = C.Faint, style = MaterialTheme.typography.bodyMedium, maxLines = 1)
            androidx.compose.foundation.text.BasicTextField(
                value = query,
                onValueChange = onQuery,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = C.Text),
                cursorBrush = androidx.compose.ui.graphics.SolidColor(C.Accent),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Search),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (query.isNotEmpty()) {
            Box(Modifier.size(48.dp).clip(CircleShape).tap { onQuery("") }, contentAlignment = Alignment.Center) {
                GlyphIcon(Glyph.CLOSE, C.Dim, size = 16.dp)
            }
        }
    }
}
