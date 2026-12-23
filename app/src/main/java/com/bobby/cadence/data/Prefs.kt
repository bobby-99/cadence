package com.bobby.cadence.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class SortMode(val label: String) {
    SMART("Date & time"),
    PRIORITY("Priority"),
    NEWEST("Newest"),
    ALPHA("A to Z"),
}

data class AppSettings(
    /** time used for reminders of tasks that have a date but no time (minutes from midnight) */
    val defaultTimeMin: Int = 9 * 60,
    /** minutes before due for new tasks; -1 = no reminder */
    /** minutes before due that a new task with a date is reminded; several can be set, empty = no reminder */
    val defaultReminders: List<Int> = listOf(0),
    val snoozeMin: Int = 10,
    val weekStartMonday: Boolean = true,
    /** 0 = keep forever */
    val keepCompletedDays: Int = 30,
    val showCompleted: Boolean = true,
    val sort: SortMode = SortMode.SMART,
    val smartParsing: Boolean = true,
    /** after adding a task the add sheet stays open and empty, for the next one */
    val keepAdding: Boolean = false,
    /** widgets show "Private task" instead of task and habit names */
    val widgetPrivate: Boolean = false,
    val haptics: Boolean = true,
    /** full-screen card over any app / lock screen for Medium and High priority */
    val priorityOverlay: Boolean = true,
    /** 0 = Manrope, 1 = Google Sans, 2 = system, 3 = the person's own file, 4 = Google Sans Flex */
    val font: Int = 0,
    /** file name of the font the person picked (the copy lives in the app's own folder); used when [font] is 3 */
    val customFontName: String = "",
    /** 0 = Blue, 1 = Amber */
    val accent: Int = 0,
    val backupEnabled: Boolean = false,
    val backupFolderUri: String = "",
    val backupFolderName: String = "",
    /** 1 = daily, 7 = weekly, 30 = monthly */
    val backupEveryDays: Int = 7,
    val lastBackupAt: Long = 0L,
    val lastBackupMsg: String = "",
    val summaryEnabled: Boolean = false,
    val summaryTimeMin: Int = 8 * 60,
    /** show events from the phone calendar inside Cadence's calendar view */
    val showDeviceEvents: Boolean = true,
    /** phone calendar that tasks are saved to, -1 = the first writable one */
    val calendarId: Long = -1L,
    val calendarName: String = "",
    /** phone calendars hidden from Cadence's calendar view */
    val hiddenCalendars: Set<Long> = emptySet(),
    /** recently typed snooze lengths in minutes, newest first */
    val recentSnoozes: List<Int> = emptyList(),
    /** which list opens when the app starts: a ViewKind name */
    val startView: String = "ALL",
    // ---- focus ----
    val focusMin: Int = 25,
    val shortBreakMin: Int = 5,
    val longBreakMin: Int = 15,
    /** focus rounds before a long break */
    val cyclesUntilLong: Int = 4,
    val autoStartBreaks: Boolean = true,
    val autoStartFocus: Boolean = false,
    /** goal in minutes per day */
    val dailyGoalMin: Int = 120,
    val focusTags: List<String> = listOf("Study", "Work", "Reading", "Code"),
    val lastTag: String = "",
    /** 0 pomodoro, 1 open timer, 2 countdown */
    val focusMode: Int = 0,
    /** length of a countdown in minutes */
    val countdownMin: Int = 30,
    /** Countdown length per tag, "tag=minutes|tag=minutes" */
    val tagCountdown: String = "",
    /** the tag the Focus widget starts with ("" = the one used last) */
    val widgetFocusTag: String = "",
    /** the task the Focus widget starts a round on (0 = none); belongs to this phone, not part of backups */
    val widgetFocusTaskId: Long = 0L,
    val widgetFocusTaskTitle: String = "",
    val keepScreenOn: Boolean = true,
    /** freestyle: optional target in minutes, 0 = none */
    val freestyleGoalMin: Int = 0,
    // ---- sync with other devices (belongs to this phone, not part of backups) ----
    val syncEnabled: Boolean = false,
    val syncFolderUri: String = "",
    val syncFolderName: String = "",
    val lastSyncAt: Long = 0L,
    val lastSyncMsg: String = "",
    /** the first-run tutorial has been shown (or skipped); not part of backups */
    val onboarded: Boolean = false,
    /** page tours are for installs that went through the first-run tutorial; people who updated never get them */
    val tours: Boolean = false,
    /** the version whose "What's new" has been shown (or skipped on a fresh install); not part of backups */
    val lastSeenVersion: String = "",
    /** Habits page: show a check-in grid (the last few days as columns) instead of cards; not part of backups */
    val habitsGrid: Boolean = false,
    /** Habits page order: 0 = my order, 1 = name, 2 = score, 3 = streak; not part of backups */
    val habitsSort: Int = 0,
    /** a single tap on a day checks it (off: a tap asks, touch and hold checks) */
    /** order of the pages in the nav bar after Tasks (Tab names, comma separated) */
    val pageOrder: String = "",
    /** pages whose first-visit tour was shown (Tab names, comma separated) */
    val seenIntros: String = "",
    val habitsTapChecks: Boolean = true,
    /** show the oldest of the last days first instead of the newest */
    val habitsOldestFirst: Boolean = false,
    /** a notification with a text box to add tasks from the shade / lock screen */
    val quickNotif: Boolean = false,
    /** the "top 3" plan for one day: epoch day and task ids (belongs to this phone, not part of backups) */
    val planDay: Long = 0L,
    val planIds: List<Long> = emptyList(),
    /** epoch day of the Sunday whose review card was dismissed */
    val reviewDismissed: Long = 0L,
    /** name used in the greeting on the home page, blank = no name */
    val userName: String = "",
    val greeting: Boolean = true,
    /** the Completed list starts folded away */
    val collapseCompleted: Boolean = true,
    /** list sections (Today, Upcoming...) the person folded away; kept between launches, comma separated */
    val foldedSections: String = "",
    /** the one-time "leave a star on GitHub" card: the day (epoch day) it started counting, and whether it has been answered */
    val starFirstDay: Long = 0L,
    val starDone: Boolean = false,
    /** the "Today's focus" planning card and the Sunday review card on the home page */
    val showPlanCard: Boolean = true,
    val showReviewCard: Boolean = true,
    // ---- calendar view: what it shows, remembered between launches ----
    val calHideRepeating: Boolean = false,
    val calHideCompleted: Boolean = false,
    val calWeekView: Boolean = false,
    /** tasks that belong to a project also appear in All tasks, Today and the other views */
    val projectsInViews: Boolean = true,
    /** list a task's steps under it on the task lists */
    val showSteps: Boolean = true,
    /** the seed colour behind the Custom accent (ARGB) */
    val accentSeed: Int = 0xFF8B5CF6.toInt(),
    /** a short burst of confetti when today's last task is done */
    val confetti: Boolean = true,
    /** new tasks that have a date are also saved to the phone calendar */
    val addToPhone: Boolean = false,
    /** High priority reminders wake the screen with a full-screen card, like an alarm */
    val urgentFullScreen: Boolean = false,
    /** minutes before a High priority task with a time that a live countdown shows; 0 = off */
    val liveCountdownMin: Int = 0,
    /** reminders that arrive in this window make no sound (they still show); High priority can be let through */
    val quietHours: Boolean = false,
    val quietStartMin: Int = 22 * 60,
    val quietEndMin: Int = 7 * 60,
    val quietAllowHigh: Boolean = true,
    /** epoch millis until which reminders are silent (temporary mute); 0 = not muted */
    val muteUntil: Long = 0L,
    /** the speech recogniser used for dictation (flattened component name); blank = the phone's default. Belongs to this phone. */
    val speechEngine: String = "",
    /** the look: an index into Themes.all (0 AMOLED black, 1 Dark, 2 Graphite, 3 Light, 4 Midnight, 5 Mocha) */
    val theme: Int = 0,
    /** a light phone gets the Light theme, a dark phone the chosen one */
    val themeFollowSystem: Boolean = false,
    /** pages taken out of the nav bar (Tab names, comma separated); they stay reachable from Settings, Pages */
    val hiddenPages: String = "",
    /** own focus length per tag, "Work=120|Reading=45" (minutes); a tag not listed uses [focusMin] */
    val tagMinutes: String = "",
    /** ambient sound during focus: "" off, "b:rain" a built-in one, "u:<n>" a track added from the phone */
    val soundTrack: String = "",
    val soundVolume: Int = 70,
    /** 0 = repeat the chosen track, 1 = go through every track in turn */
    val soundRepeat: Int = 0,
    /** tracks added from the phone, one per line: uri, tab, name */
    val soundTracks: String = "",
    /** while a focus round runs, the Focus page covers the whole screen (the bar slides away) */
    val focusFullscreen: Boolean = true,
    /** 0 = the glass sphere, 1 = a clock face with tick marks */
    val focusLook: Int = 0,
    /** an own picture behind the Focus page; the file is filesDir/focus_bg.jpg, [focusWallVer] changes when it is replaced */
    val focusWallpaper: Boolean = false,
    val focusWallVer: Int = 0,
    /** colour per tag, "Work=2|Reading=4" (index into the tag palette) */
    val tagColors: String = "",
    /** sound when a focus round or break ends: "" the phone's default, "none" silent, or a chime name */
    val chime: String = "",
    /** sound for task reminders: "" the phone's default, "none" silent, or a chime name */
    val notifSound: String = "",
) {
    /** palette index for [tag]; tags without a pick get a steady colour from their name */
    fun tagColor(tag: String): Int {
        val own = tagColors.split("|").firstNotNullOfOrNull {
            val i = it.lastIndexOf('=')
            if (i > 0 && it.substring(0, i) == tag) it.substring(i + 1).toIntOrNull() else null
        }
        return (own ?: ((tag.hashCode() and 0x7fffffff) % TAG_PALETTE_SIZE)).coerceIn(0, TAG_PALETTE_SIZE - 1)
    }

    fun withTagColor(tag: String, index: Int): AppSettings {
        val rest = tagColors.split("|").filter { it.isNotBlank() && it.substringBeforeLast('=') != tag }
        return copy(tagColors = (rest + "$tag=$index").joinToString("|"))
    }

    companion object {
        const val TAG_PALETTE_SIZE = 8
    }

    /** minutes set for [tag], or null when that tag has none */
    fun tagMin(tag: String): Int? = if (tag.isBlank()) null else tagMinutes.split("|").firstNotNullOfOrNull {
        val i = it.lastIndexOf('=')
        if (i > 0 && it.substring(0, i) == tag) it.substring(i + 1).toIntOrNull()?.takeIf { m -> m > 0 } else null
    }

    /** Countdown minutes remembered for [tag], or null when that tag has none */
    fun tagCountdownMin(tag: String): Int? = if (tag.isBlank()) null else tagCountdown.split("|").firstNotNullOfOrNull {
        val i = it.lastIndexOf('=')
        if (i > 0 && it.substring(0, i) == tag) it.substring(i + 1).toIntOrNull()?.takeIf { m -> m > 0 } else null
    }

    /** the Countdown length for [tag]: its own, or the general one */
    fun countdownFor(tag: String): Int = tagCountdownMin(tag) ?: countdownMin

    fun withTagCountdown(tag: String, minutes: Int?): AppSettings {
        val rest = tagCountdown.split("|").filter { it.isNotBlank() && it.substringBeforeLast('=') != tag }
        val next = if (minutes == null || minutes <= 0) rest else rest + "$tag=$minutes"
        return copy(tagCountdown = next.joinToString("|"))
    }

    /** the focus length for a session with [tag] */
    fun focusMinFor(tag: String): Int = tagMin(tag) ?: focusMin

    fun withTagMin(tag: String, minutes: Int?): AppSettings {
        val rest = tagMinutes.split("|").filter { it.isNotBlank() && it.substringBeforeLast('=') != tag }
        val next = if (minutes == null || minutes <= 0) rest else rest + "$tag=$minutes"
        return copy(tagMinutes = next.joinToString("|"))
    }
}

class Prefs(ctx: Context) {
    private val sp = ctx.getSharedPreferences("cadence_prefs", Context.MODE_PRIVATE)
    private val flow = MutableStateFlow(load())
    val state: StateFlow<AppSettings> = flow

    private fun load(): AppSettings {
        val d = AppSettings()
        return AppSettings(
            defaultTimeMin = sp.getInt("defaultTimeMin", d.defaultTimeMin),
            defaultReminders = if (sp.contains("defaultReminders")) (sp.getString("defaultReminders", "") ?: "").split(",").mapNotNull { it.trim().toIntOrNull() }.filter { it >= 0 }.distinct().sortedDescending()
            else sp.getInt("defaultReminder", 0).let { if (it >= 0) listOf(it) else emptyList() },
            snoozeMin = sp.getInt("snoozeMin", d.snoozeMin),
            weekStartMonday = sp.getBoolean("weekStartMonday", d.weekStartMonday),
            keepCompletedDays = sp.getInt("keepCompletedDays", d.keepCompletedDays),
            showCompleted = sp.getBoolean("showCompleted", d.showCompleted),
            sort = SortMode.entries.getOrNull(sp.getInt("sort", 0)) ?: SortMode.SMART,
            smartParsing = sp.getBoolean("smartParsing", d.smartParsing),
            keepAdding = sp.getBoolean("keepAdding", d.keepAdding),
            widgetPrivate = sp.getBoolean("widgetPrivate", d.widgetPrivate),
            haptics = sp.getBoolean("haptics", d.haptics),
            priorityOverlay = sp.getBoolean("priorityOverlay", d.priorityOverlay),
            font = sp.getInt("font", d.font),
            customFontName = sp.getString("customFontName", d.customFontName) ?: "",
            accent = sp.getInt("accent", d.accent),
            backupEnabled = sp.getBoolean("backupEnabled", d.backupEnabled),
            backupFolderUri = sp.getString("backupFolderUri", d.backupFolderUri) ?: "",
            backupFolderName = sp.getString("backupFolderName", d.backupFolderName) ?: "",
            backupEveryDays = sp.getInt("backupEveryDays", d.backupEveryDays),
            lastBackupAt = sp.getLong("lastBackupAt", d.lastBackupAt),
            lastBackupMsg = sp.getString("lastBackupMsg", d.lastBackupMsg) ?: "",
            summaryEnabled = sp.getBoolean("summaryEnabled", d.summaryEnabled),
            summaryTimeMin = sp.getInt("summaryTimeMin", d.summaryTimeMin),
            showDeviceEvents = sp.getBoolean("showDeviceEvents", d.showDeviceEvents),
            calendarId = sp.getLong("calendarId", d.calendarId),
            calendarName = sp.getString("calendarName", d.calendarName) ?: "",
            startView = sp.getString("startView", d.startView) ?: "ALL",
            focusMin = sp.getInt("focusMin", d.focusMin),
            shortBreakMin = sp.getInt("shortBreakMin", d.shortBreakMin),
            longBreakMin = sp.getInt("longBreakMin", d.longBreakMin),
            cyclesUntilLong = sp.getInt("cyclesUntilLong", d.cyclesUntilLong),
            autoStartBreaks = sp.getBoolean("autoStartBreaks", d.autoStartBreaks),
            autoStartFocus = sp.getBoolean("autoStartFocus", d.autoStartFocus),
            dailyGoalMin = sp.getInt("dailyGoalMin", d.dailyGoalMin),
            focusTags = if (sp.contains("focusTags")) (sp.getString("focusTags", "") ?: "").split("|").filter { it.isNotBlank() } else d.focusTags,
            lastTag = sp.getString("lastTag", "") ?: "",
            focusMode = sp.getInt("focusMode", d.focusMode),
            countdownMin = sp.getInt("countdownMin", d.countdownMin),
            tagCountdown = sp.getString("tagCountdown", d.tagCountdown) ?: "",
            widgetFocusTag = sp.getString("widgetFocusTag", "") ?: "",
            widgetFocusTaskId = sp.getLong("widgetFocusTaskId", 0L),
            widgetFocusTaskTitle = sp.getString("widgetFocusTaskTitle", "") ?: "",
            keepScreenOn = sp.getBoolean("keepScreenOn", d.keepScreenOn),
            freestyleGoalMin = sp.getInt("freestyleGoalMin", d.freestyleGoalMin),
            onboarded = sp.getBoolean("onboarded", d.onboarded),
            tours = sp.getBoolean("tours", d.tours),
            lastSeenVersion = sp.getString("lastSeenVersion", d.lastSeenVersion) ?: "",
            habitsGrid = sp.getBoolean("habitsGrid", d.habitsGrid),
            habitsSort = sp.getInt("habitsSort", d.habitsSort),
            habitsTapChecks = sp.getBoolean("habitsTapChecks", d.habitsTapChecks),
            pageOrder = sp.getString("pageOrder", d.pageOrder) ?: "",
            seenIntros = sp.getString("seenIntros", d.seenIntros) ?: "",
            habitsOldestFirst = sp.getBoolean("habitsOldestFirst", d.habitsOldestFirst),
            quickNotif = sp.getBoolean("quickNotif", d.quickNotif),
            planDay = sp.getLong("planDay", d.planDay),
            planIds = (sp.getString("planIds", "") ?: "").split(",").mapNotNull { it.toLongOrNull() },
            reviewDismissed = sp.getLong("reviewDismissed", d.reviewDismissed),
            userName = sp.getString("userName", d.userName) ?: "",
            greeting = sp.getBoolean("greeting", d.greeting),
            collapseCompleted = sp.getBoolean("collapseCompleted", d.collapseCompleted),
            foldedSections = sp.getString("foldedSections", d.foldedSections) ?: "",
            starFirstDay = sp.getLong("starFirstDay", d.starFirstDay),
            starDone = sp.getBoolean("starDone", d.starDone),
            showPlanCard = sp.getBoolean("showPlanCard", d.showPlanCard),
            showReviewCard = sp.getBoolean("showReviewCard", d.showReviewCard),
            calHideRepeating = sp.getBoolean("calHideRepeating", d.calHideRepeating),
            calHideCompleted = sp.getBoolean("calHideCompleted", d.calHideCompleted),
            calWeekView = sp.getBoolean("calWeekView", d.calWeekView),
            projectsInViews = sp.getBoolean("projectsInViews", d.projectsInViews),
            showSteps = sp.getBoolean("showSteps", d.showSteps),
            accentSeed = sp.getInt("accentSeed", d.accentSeed),
            confetti = sp.getBoolean("confetti", d.confetti),
            addToPhone = sp.getBoolean("addToPhone", d.addToPhone),
            urgentFullScreen = sp.getBoolean("urgentFullScreen", d.urgentFullScreen),
            liveCountdownMin = sp.getInt("liveCountdownMin", d.liveCountdownMin).coerceIn(0, 240),
            quietHours = sp.getBoolean("quietHours", d.quietHours),
            quietStartMin = sp.getInt("quietStartMin", d.quietStartMin).coerceIn(0, 1439),
            quietEndMin = sp.getInt("quietEndMin", d.quietEndMin).coerceIn(0, 1439),
            quietAllowHigh = sp.getBoolean("quietAllowHigh", d.quietAllowHigh),
            muteUntil = sp.getLong("muteUntil", d.muteUntil),
            speechEngine = sp.getString("speechEngine", d.speechEngine) ?: "",
            theme = sp.getInt("theme", d.theme),
            themeFollowSystem = sp.getBoolean("themeFollowSystem", d.themeFollowSystem),
            hiddenPages = sp.getString("hiddenPages", d.hiddenPages) ?: "",
            tagMinutes = sp.getString("tagMinutes", d.tagMinutes) ?: "",
            soundTrack = sp.getString("soundTrack", d.soundTrack) ?: "",
            soundVolume = sp.getInt("soundVolume", d.soundVolume).coerceIn(0, 100),
            soundRepeat = sp.getInt("soundRepeat", d.soundRepeat).coerceIn(0, 1),
            soundTracks = sp.getString("soundTracks", d.soundTracks) ?: "",
            focusFullscreen = sp.getBoolean("focusFullscreen", d.focusFullscreen),
            focusLook = sp.getInt("focusLook", d.focusLook).coerceIn(0, 1),
            focusWallpaper = sp.getBoolean("focusWallpaper", d.focusWallpaper),
            focusWallVer = sp.getInt("focusWallVer", d.focusWallVer),
            tagColors = sp.getString("tagColors", d.tagColors) ?: "",
            chime = sp.getString("chime", d.chime) ?: "",
            notifSound = sp.getString("notifSound", d.notifSound) ?: "",
            syncEnabled = sp.getBoolean("syncEnabled", d.syncEnabled),
            syncFolderUri = sp.getString("syncFolderUri", d.syncFolderUri) ?: "",
            syncFolderName = sp.getString("syncFolderName", d.syncFolderName) ?: "",
            lastSyncAt = sp.getLong("lastSyncAt", d.lastSyncAt),
            lastSyncMsg = sp.getString("lastSyncMsg", d.lastSyncMsg) ?: "",
            recentSnoozes = (sp.getString("recentSnoozes", "") ?: "").split(",").mapNotNull { it.toIntOrNull() },
            hiddenCalendars = (sp.getString("hiddenCalendars", "") ?: "").split(",").mapNotNull { it.toLongOrNull() }.toSet(),
        )
    }

    fun update(block: (AppSettings) -> AppSettings) {
        val n = block(flow.value)
        flow.value = n
        sp.edit()
            .putInt("defaultTimeMin", n.defaultTimeMin)
            .putString("defaultReminders", n.defaultReminders.joinToString(","))
            .putInt("snoozeMin", n.snoozeMin)
            .putBoolean("weekStartMonday", n.weekStartMonday)
            .putInt("keepCompletedDays", n.keepCompletedDays)
            .putBoolean("showCompleted", n.showCompleted)
            .putInt("sort", n.sort.ordinal)
            .putBoolean("smartParsing", n.smartParsing)
            .putBoolean("keepAdding", n.keepAdding)
            .putBoolean("widgetPrivate", n.widgetPrivate)
            .putBoolean("haptics", n.haptics)
            .putBoolean("priorityOverlay", n.priorityOverlay)
            .putInt("font", n.font)
            .putString("customFontName", n.customFontName)
            .putInt("accent", n.accent)
            .putBoolean("backupEnabled", n.backupEnabled)
            .putString("backupFolderUri", n.backupFolderUri)
            .putString("backupFolderName", n.backupFolderName)
            .putInt("backupEveryDays", n.backupEveryDays)
            .putLong("lastBackupAt", n.lastBackupAt)
            .putString("lastBackupMsg", n.lastBackupMsg)
            .putBoolean("summaryEnabled", n.summaryEnabled)
            .putInt("summaryTimeMin", n.summaryTimeMin)
            .putBoolean("showDeviceEvents", n.showDeviceEvents)
            .putLong("calendarId", n.calendarId)
            .putString("calendarName", n.calendarName)
            .putString("startView", n.startView)
            .putInt("focusMin", n.focusMin)
            .putInt("shortBreakMin", n.shortBreakMin)
            .putInt("longBreakMin", n.longBreakMin)
            .putInt("cyclesUntilLong", n.cyclesUntilLong)
            .putBoolean("autoStartBreaks", n.autoStartBreaks)
            .putBoolean("autoStartFocus", n.autoStartFocus)
            .putInt("dailyGoalMin", n.dailyGoalMin)
            .putString("focusTags", n.focusTags.joinToString("|"))
            .putString("lastTag", n.lastTag)
            .putInt("focusMode", n.focusMode)
            .putInt("countdownMin", n.countdownMin)
            .putString("tagCountdown", n.tagCountdown)
            .putString("widgetFocusTag", n.widgetFocusTag)
            .putLong("widgetFocusTaskId", n.widgetFocusTaskId)
            .putString("widgetFocusTaskTitle", n.widgetFocusTaskTitle)
            .putBoolean("keepScreenOn", n.keepScreenOn)
            .putInt("freestyleGoalMin", n.freestyleGoalMin)
            .putBoolean("onboarded", n.onboarded)
            .putBoolean("tours", n.tours)
            .putString("lastSeenVersion", n.lastSeenVersion)
            .putBoolean("habitsGrid", n.habitsGrid)
            .putInt("habitsSort", n.habitsSort)
            .putBoolean("habitsTapChecks", n.habitsTapChecks)
            .putString("pageOrder", n.pageOrder)
            .putString("seenIntros", n.seenIntros)
            .putBoolean("habitsOldestFirst", n.habitsOldestFirst)
            .putBoolean("quickNotif", n.quickNotif)
            .putLong("planDay", n.planDay)
            .putString("planIds", n.planIds.joinToString(","))
            .putLong("reviewDismissed", n.reviewDismissed)
            .putString("userName", n.userName)
            .putBoolean("greeting", n.greeting)
            .putBoolean("collapseCompleted", n.collapseCompleted)
            .putString("foldedSections", n.foldedSections)
            .putLong("starFirstDay", n.starFirstDay)
            .putBoolean("starDone", n.starDone)
            .putBoolean("showPlanCard", n.showPlanCard)
            .putBoolean("showReviewCard", n.showReviewCard)
            .putBoolean("calHideRepeating", n.calHideRepeating)
            .putBoolean("calHideCompleted", n.calHideCompleted)
            .putBoolean("calWeekView", n.calWeekView)
            .putBoolean("projectsInViews", n.projectsInViews)
            .putBoolean("showSteps", n.showSteps)
            .putInt("accentSeed", n.accentSeed)
            .putBoolean("confetti", n.confetti)
            .putBoolean("addToPhone", n.addToPhone)
            .putBoolean("urgentFullScreen", n.urgentFullScreen)
            .putInt("liveCountdownMin", n.liveCountdownMin)
            .putBoolean("quietHours", n.quietHours)
            .putInt("quietStartMin", n.quietStartMin)
            .putInt("quietEndMin", n.quietEndMin)
            .putBoolean("quietAllowHigh", n.quietAllowHigh)
            .putLong("muteUntil", n.muteUntil)
            .putString("speechEngine", n.speechEngine)
            .putInt("theme", n.theme)
            .putBoolean("themeFollowSystem", n.themeFollowSystem)
            .putString("hiddenPages", n.hiddenPages)
            .putString("tagMinutes", n.tagMinutes)
            .putString("soundTrack", n.soundTrack)
            .putInt("soundVolume", n.soundVolume)
            .putInt("soundRepeat", n.soundRepeat)
            .putString("soundTracks", n.soundTracks)
            .putBoolean("focusFullscreen", n.focusFullscreen)
            .putInt("focusLook", n.focusLook)
            .putBoolean("focusWallpaper", n.focusWallpaper)
            .putInt("focusWallVer", n.focusWallVer)
            .putString("tagColors", n.tagColors)
            .putString("chime", n.chime)
            .putString("notifSound", n.notifSound)
            .putBoolean("syncEnabled", n.syncEnabled)
            .putString("syncFolderUri", n.syncFolderUri)
            .putString("syncFolderName", n.syncFolderName)
            .putLong("lastSyncAt", n.lastSyncAt)
            .putString("lastSyncMsg", n.lastSyncMsg)
            .putString("recentSnoozes", n.recentSnoozes.joinToString(","))
            .putString("hiddenCalendars", n.hiddenCalendars.joinToString(","))
            .apply()
    }
}
