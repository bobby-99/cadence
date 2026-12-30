package com.bobby.cadence.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * The backup file format.
 *
 * Rules that keep old and new backups compatible:
 *  - Every field is optional when reading; a missing field keeps the app's default (or current value).
 *  - Unknown fields are ignored.
 *  - Adding a field never needs a version bump. Bump [VERSION] only when the meaning of existing data changes.
 *  - A file written by a newer version of the app than this one is refused instead of half-read.
 *
 * Version 1 held tasks only. Version 2 adds focus sessions and portable settings.
 */
object BackupManager {
    const val VERSION = 2

    /** What a backup file holds. [sessions] and [settings] are null when the file predates them. */
    class Backup(
        val tasks: List<Task>, val sessions: List<FocusSession>?, val settings: JSONObject?,
        val projects: List<Project>? = null, val subtasks: List<Subtask>? = null,
        val habits: List<Habit>? = null, val habitLogs: List<HabitLog>? = null,
    )

    sealed class Parsed {
        class Ok(val backup: Backup) : Parsed()
        object Invalid : Parsed()
        object TooNew : Parsed()
    }

    fun toJson(
        tasks: List<Task>, sessions: List<FocusSession>, settings: AppSettings,
        projects: List<Project> = emptyList(), subtasks: List<Subtask> = emptyList(),
        habits: List<Habit> = emptyList(), habitLogs: List<HabitLog> = emptyList(),
    ): String {
        val ta = JSONArray()
        for (t in tasks) ta.put(taskToJson(t))
        val fa = JSONArray()
        for (s in sessions) fa.put(sessionToJson(s))
        return JSONObject()
            .put("app", "cadence")
            .put("version", VERSION)
            .put("exportedAt", System.currentTimeMillis())
            .put("tasks", ta)
            .put("focusSessions", fa)
            .put("settings", settingsToJson(settings))
            .put("projects", JSONArray().also { a -> projects.forEach { a.put(projectToJson(it)) } })
            .put("subtasks", JSONArray().also { a -> subtasks.forEach { a.put(subtaskToJson(it)) } })
            .put("habits", JSONArray().also { a -> habits.forEach { a.put(habitToJson(it)) } })
            .put("habitLogs", JSONArray().also { a -> habitLogs.forEach { a.put(JSONObject().put("habitId", it.habitId).put("day", it.day).put("count", it.count).put("goal", it.goal).put("skipped", it.skipped).put("note", it.note)) } })
            .toString(2)
    }

    fun parse(text: String): Parsed = try {
        val root = JSONObject(text)
        if (root.optString("app") != "cadence") Parsed.Invalid
        else if (root.optInt("version", 1) > VERSION) Parsed.TooNew
        else {
            val tasks = ArrayList<Task>()
            val arr = root.getJSONArray("tasks")
            for (i in 0 until arr.length()) tasks.add(taskFromJson(arr.getJSONObject(i)))
            val sessions = root.optJSONArray("focusSessions")?.let { fa ->
                (0 until fa.length()).map { sessionFromJson(fa.getJSONObject(it)) }
            }
            val projects = root.optJSONArray("projects")?.let { pa -> (0 until pa.length()).map { projectFromJson(pa.getJSONObject(it)) } }
            val subtasks = root.optJSONArray("subtasks")?.let { sa -> (0 until sa.length()).map { subtaskFromJson(sa.getJSONObject(it)) } }
            val habits = root.optJSONArray("habits")?.let { ha -> (0 until ha.length()).map { habitFromJson(ha.getJSONObject(it)) } }
            val habitLogs = root.optJSONArray("habitLogs")?.let { la ->
                (0 until la.length()).map { la.getJSONObject(it).let { o -> HabitLog(o.optLong("habitId"), o.optLong("day"), o.optInt("count", 1), o.optInt("goal", 0), o.optBoolean("skipped", false), o.optString("note", "")) } }
            }
            Parsed.Ok(Backup(tasks, sessions, root.optJSONObject("settings"), projects, subtasks, habits, habitLogs))
        }
    } catch (e: Exception) {
        Parsed.Invalid
    }

    // ---- tasks ----

    internal fun taskToJson(t: Task) = JSONObject().apply {
        put("id", t.id)
        put("title", t.title)
        put("notes", t.notes)
        t.dueDate?.let { put("dueDate", it) }
        t.dueTime?.let { put("dueTime", it) }
        put("priority", t.priority)
        put("completed", t.completed)
        t.completedAt?.let { put("completedAt", it) }
        put("createdAt", t.createdAt)
        put("reminders", t.reminders)
        t.recurrence?.let { put("recurrence", it) }
        put("occurrence", t.occurrence)
        put("seriesId", t.seriesId)
        t.durationMin?.let { put("durationMin", it) }
        if (t.uuid.isNotEmpty()) put("uuid", t.uuid)
        put("updatedAt", t.updatedAt)
        t.projectUuid?.let { put("projectUuid", it) }
        if (t.isEvent) put("isEvent", true)
    }

    private fun habitToJson(h: Habit) = JSONObject().apply {
        put("id", h.id); put("name", h.name); put("kind", h.kind); put("goal", h.goal); put("unit", h.unit)
        put("schedule", h.schedule); put("days", h.days); put("perWeek", h.perWeek); put("reminderMin", h.reminderMin)
        put("showOnTasks", h.showOnTasks); put("createdAt", h.createdAt); put("position", h.position)
        put("everyMin", h.everyMin); put("untilMin", h.untilMin); put("icon", h.icon); put("color", h.color); put("question", h.question); put("notes", h.notes); put("archived", h.archived); put("atMost", h.atMost)
    }

    private fun habitFromJson(o: JSONObject) = Habit(
        id = o.optLong("id", 0), name = o.optString("name", ""), kind = o.optInt("kind", 0), goal = o.optInt("goal", 1),
        unit = o.optString("unit", ""), schedule = o.optInt("schedule", 0), days = o.optInt("days", Habit.ALL_DAYS),
        perWeek = o.optInt("perWeek", 3), reminderMin = o.optInt("reminderMin", -1), showOnTasks = o.optBoolean("showOnTasks", false),
        createdAt = o.optLong("createdAt", System.currentTimeMillis()), position = o.optInt("position", 0),
        everyMin = o.optInt("everyMin", 0), untilMin = o.optInt("untilMin", 22 * 60), icon = o.optString("icon", ""), color = o.optInt("color", 0), question = o.optString("question", ""), notes = o.optString("notes", ""), archived = o.optBoolean("archived", false), atMost = o.optBoolean("atMost", false),
    )

    private fun projectToJson(p: Project) = JSONObject().apply {
        put("id", p.id); put("uuid", p.uuid); put("name", p.name); put("color", p.color)
        put("archived", p.archived); put("createdAt", p.createdAt); put("updatedAt", p.updatedAt)
        put("defaultReminder", p.defaultReminder)
    }

    private fun projectFromJson(o: JSONObject) = Project(
        id = o.optLong("id", 0), uuid = o.optString("uuid", ""), name = o.optString("name", ""),
        color = o.optInt("color", 0xFF3B82F6.toInt()), archived = o.optBoolean("archived", false),
        createdAt = o.optLong("createdAt", 0L), updatedAt = o.optLong("updatedAt", 0L),
        defaultReminder = o.optInt("defaultReminder", -1),
    )

    internal fun subtaskToJson(x: Subtask) = JSONObject().apply {
        put("id", x.id); put("uuid", x.uuid); put("parentUuid", x.parentUuid); put("title", x.title)
        put("done", x.done); put("position", x.position); put("updatedAt", x.updatedAt)
    }

    internal fun subtaskFromJson(o: JSONObject) = Subtask(
        id = o.optLong("id", 0), uuid = o.optString("uuid", ""), parentUuid = o.optString("parentUuid", ""),
        title = o.optString("title", ""), done = o.optBoolean("done", false),
        position = o.optInt("position", 0), updatedAt = o.optLong("updatedAt", 0L),
    )

    internal fun taskFromJson(o: JSONObject) = Task(
        id = o.optLong("id", 0),
        title = o.optString("title", ""),
        notes = o.optString("notes", ""),
        dueDate = if (o.has("dueDate")) o.getLong("dueDate") else null,
        dueTime = if (o.has("dueTime")) o.getInt("dueTime") else null,
        priority = o.optInt("priority", 0).coerceIn(0, 3),
        completed = o.optBoolean("completed", false),
        completedAt = if (o.has("completedAt")) o.getLong("completedAt") else null,
        createdAt = o.optLong("createdAt", System.currentTimeMillis()),
        reminders = o.optString("reminders", ""),
        recurrence = if (o.has("recurrence")) o.getString("recurrence") else null,
        occurrence = o.optInt("occurrence", 1),
        seriesId = o.optLong("seriesId", 0),
        durationMin = if (o.has("durationMin")) o.getInt("durationMin") else null,
        uuid = o.optString("uuid", ""),
        updatedAt = o.optLong("updatedAt", 0L),
        projectUuid = if (o.has("projectUuid")) o.getString("projectUuid") else null,
        isEvent = o.optBoolean("isEvent", false),
    )

    // ---- focus sessions ----

    private fun sessionToJson(s: FocusSession) = JSONObject().apply {
        put("id", s.id)
        put("startedAt", s.startedAt)
        put("seconds", s.seconds)
        put("plannedSeconds", s.plannedSeconds)
        put("mode", s.mode)
        put("tag", s.tag)
        put("taskId", s.taskId)
        put("taskTitle", s.taskTitle)
        put("completed", s.completed)
        put("note", s.note)
    }

    private fun sessionFromJson(o: JSONObject) = FocusSession(
        id = o.optLong("id", 0),
        startedAt = o.optLong("startedAt", 0),
        seconds = o.optInt("seconds", 0),
        plannedSeconds = o.optInt("plannedSeconds", 0),
        mode = o.optInt("mode", 0),
        tag = o.optString("tag", ""),
        taskId = o.optLong("taskId", 0),
        taskTitle = o.optString("taskTitle", ""),
        completed = o.optBoolean("completed", true),
        note = o.optString("note", ""),
    )

    // ---- settings ----
    // Left out on purpose because they only make sense on the phone that made them:
    // backup folder and its status, the phone-calendar choices (calendar ids differ per phone)
    // and the "tutorial seen" flag.

    private fun settingsToJson(s: AppSettings) = JSONObject().apply {
        put("defaultTimeMin", s.defaultTimeMin)
        put("defaultReminders", JSONArray(s.defaultReminders))
        put("snoozeMin", s.snoozeMin)
        put("weekStartMonday", s.weekStartMonday)
        put("keepCompletedDays", s.keepCompletedDays)
        put("showCompleted", s.showCompleted)
        put("sort", s.sort.name)
        put("smartParsing", s.smartParsing)
        put("keepAdding", s.keepAdding)
        put("widgetPrivate", s.widgetPrivate)
        put("haptics", s.haptics)
        put("priorityOverlay", s.priorityOverlay)
        put("addToPhone", s.addToPhone)
        put("urgentFullScreen", s.urgentFullScreen)
        put("liveCountdownMin", s.liveCountdownMin)
        put("quietHours", s.quietHours)
        put("quietStartMin", s.quietStartMin)
        put("quietEndMin", s.quietEndMin)
        put("quietAllowHigh", s.quietAllowHigh)
        put("theme", s.theme)
        put("themeFollowSystem", s.themeFollowSystem)
        put("hiddenPages", s.hiddenPages)
        put("tagMinutes", s.tagMinutes)
        put("focusFullscreen", s.focusFullscreen)
        put("focusLook", s.focusLook)
        put("tagColors", s.tagColors)
        put("chime", s.chime)
        put("notifSound", s.notifSound)
        put("font", s.font)
        put("accent", s.accent)
        put("backupEveryDays", s.backupEveryDays)
        put("summaryEnabled", s.summaryEnabled)
        put("summaryTimeMin", s.summaryTimeMin)
        put("showDeviceEvents", s.showDeviceEvents)
        put("recentSnoozes", JSONArray(s.recentSnoozes))
        put("startView", s.startView)
        put("focusMin", s.focusMin)
        put("shortBreakMin", s.shortBreakMin)
        put("longBreakMin", s.longBreakMin)
        put("cyclesUntilLong", s.cyclesUntilLong)
        put("autoStartBreaks", s.autoStartBreaks)
        put("autoStartFocus", s.autoStartFocus)
        put("dailyGoalMin", s.dailyGoalMin)
        put("focusTags", JSONArray(s.focusTags))
        put("lastTag", s.lastTag)
        put("focusMode", s.focusMode)
        put("countdownMin", s.countdownMin)
        put("tagCountdown", s.tagCountdown)
        put("keepScreenOn", s.keepScreenOn)
        put("freestyleGoalMin", s.freestyleGoalMin)
        put("userName", s.userName)
        put("greeting", s.greeting)
        put("collapseCompleted", s.collapseCompleted)
        put("showPlanCard", s.showPlanCard)
        put("showReviewCard", s.showReviewCard)
        put("calHideRepeating", s.calHideRepeating)
        put("calHideCompleted", s.calHideCompleted)
        put("calWeekView", s.calWeekView)
        put("projectsInViews", s.projectsInViews); put("showSteps", s.showSteps)
        put("accentSeed", s.accentSeed)
        put("confetti", s.confetti)
    }

    /** Applies the saved settings on top of [cur]. Anything missing from the file keeps its current value. */
    fun applySettings(cur: AppSettings, o: JSONObject): AppSettings {
        fun ints(key: String, fallback: List<Int>): List<Int> =
            o.optJSONArray(key)?.let { a -> (0 until a.length()).map { a.getInt(it) } } ?: fallback
        fun strings(key: String, fallback: List<String>): List<String> =
            o.optJSONArray(key)?.let { a -> (0 until a.length()).map { a.getString(it) } } ?: fallback
        return cur.copy(
            defaultTimeMin = o.optInt("defaultTimeMin", cur.defaultTimeMin).coerceIn(0, 1439),
            defaultReminders = if (o.has("defaultReminders")) ints("defaultReminders", cur.defaultReminders).filter { it >= 0 }.distinct().sortedDescending()
            else if (o.has("defaultReminder")) o.optInt("defaultReminder", 0).let { if (it >= 0) listOf(it) else emptyList() }
            else cur.defaultReminders,
            snoozeMin = o.optInt("snoozeMin", cur.snoozeMin).coerceAtLeast(1),
            weekStartMonday = o.optBoolean("weekStartMonday", cur.weekStartMonday),
            keepCompletedDays = o.optInt("keepCompletedDays", cur.keepCompletedDays).coerceAtLeast(0),
            showCompleted = o.optBoolean("showCompleted", cur.showCompleted),
            sort = SortMode.entries.firstOrNull { it.name == o.optString("sort") } ?: cur.sort,
            smartParsing = o.optBoolean("smartParsing", cur.smartParsing),
            keepAdding = o.optBoolean("keepAdding", cur.keepAdding),
            widgetPrivate = o.optBoolean("widgetPrivate", cur.widgetPrivate),
            haptics = o.optBoolean("haptics", cur.haptics),
            priorityOverlay = o.optBoolean("priorityOverlay", cur.priorityOverlay),
            addToPhone = o.optBoolean("addToPhone", cur.addToPhone),
            urgentFullScreen = o.optBoolean("urgentFullScreen", cur.urgentFullScreen),
            liveCountdownMin = o.optInt("liveCountdownMin", cur.liveCountdownMin).coerceIn(0, 240),
            quietHours = o.optBoolean("quietHours", cur.quietHours),
            quietStartMin = o.optInt("quietStartMin", cur.quietStartMin).coerceIn(0, 1439),
            quietEndMin = o.optInt("quietEndMin", cur.quietEndMin).coerceIn(0, 1439),
            quietAllowHigh = o.optBoolean("quietAllowHigh", cur.quietAllowHigh),
            theme = o.optInt("theme", cur.theme).coerceIn(0, 5),
            themeFollowSystem = o.optBoolean("themeFollowSystem", cur.themeFollowSystem),
            hiddenPages = o.optString("hiddenPages", cur.hiddenPages),
            tagMinutes = o.optString("tagMinutes", cur.tagMinutes),
            focusFullscreen = o.optBoolean("focusFullscreen", cur.focusFullscreen),
            focusLook = o.optInt("focusLook", cur.focusLook).coerceIn(0, 1),
            tagColors = o.optString("tagColors", cur.tagColors),
            chime = o.optString("chime", cur.chime),
            notifSound = o.optString("notifSound", cur.notifSound),
            font = o.optInt("font", cur.font).coerceIn(0, 2),
            accent = o.optInt("accent", cur.accent).coerceIn(0, 3),
            backupEveryDays = o.optInt("backupEveryDays", cur.backupEveryDays).coerceAtLeast(1),
            summaryEnabled = o.optBoolean("summaryEnabled", cur.summaryEnabled),
            summaryTimeMin = o.optInt("summaryTimeMin", cur.summaryTimeMin).coerceIn(0, 1439),
            showDeviceEvents = o.optBoolean("showDeviceEvents", cur.showDeviceEvents),
            recentSnoozes = ints("recentSnoozes", cur.recentSnoozes),
            startView = o.optString("startView", cur.startView),
            focusMin = o.optInt("focusMin", cur.focusMin).coerceAtLeast(1),
            shortBreakMin = o.optInt("shortBreakMin", cur.shortBreakMin).coerceAtLeast(1),
            longBreakMin = o.optInt("longBreakMin", cur.longBreakMin).coerceAtLeast(1),
            cyclesUntilLong = o.optInt("cyclesUntilLong", cur.cyclesUntilLong).coerceAtLeast(1),
            autoStartBreaks = o.optBoolean("autoStartBreaks", cur.autoStartBreaks),
            autoStartFocus = o.optBoolean("autoStartFocus", cur.autoStartFocus),
            dailyGoalMin = o.optInt("dailyGoalMin", cur.dailyGoalMin).coerceAtLeast(0),
            focusTags = strings("focusTags", cur.focusTags),
            lastTag = o.optString("lastTag", cur.lastTag),
            focusMode = o.optInt("focusMode", cur.focusMode).coerceIn(0, 2),
            countdownMin = o.optInt("countdownMin", cur.countdownMin).coerceIn(1, 720),
            tagCountdown = o.optString("tagCountdown", cur.tagCountdown),
            keepScreenOn = o.optBoolean("keepScreenOn", cur.keepScreenOn),
            freestyleGoalMin = o.optInt("freestyleGoalMin", cur.freestyleGoalMin).coerceAtLeast(0),
            userName = o.optString("userName", cur.userName),
            greeting = o.optBoolean("greeting", cur.greeting),
            collapseCompleted = o.optBoolean("collapseCompleted", cur.collapseCompleted),
            showPlanCard = o.optBoolean("showPlanCard", cur.showPlanCard),
            showReviewCard = o.optBoolean("showReviewCard", cur.showReviewCard),
            calHideRepeating = o.optBoolean("calHideRepeating", cur.calHideRepeating),
            calHideCompleted = o.optBoolean("calHideCompleted", cur.calHideCompleted),
            calWeekView = o.optBoolean("calWeekView", cur.calWeekView),
            projectsInViews = o.optBoolean("projectsInViews", cur.projectsInViews),
            showSteps = o.optBoolean("showSteps", cur.showSteps),
            accentSeed = o.optInt("accentSeed", cur.accentSeed),
            confetti = o.optBoolean("confetti", cur.confetti),
        )
    }
}
