package com.bobby.cadence.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.room.withTransaction
import com.bobby.cadence.alarm.Notifier
import com.bobby.cadence.alarm.ReminderScheduler
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class TaskRepository(
    private val ctx: Context,
    private val dao: TaskDao,
    private val scheduler: ReminderScheduler,
    private val prefs: Prefs,
    private val focusDao: FocusDao,
    private val projectDao: ProjectDao,
    private val subtaskDao: SubtaskDao,
) {
    /** set by the app: habits travel in backups and get their reminders back after a reboot */
    var habitRepo: HabitRepository? = null

    /** set by the app: lets several database steps succeed or fail together */
    var database: AppDatabase? = null

    private suspend fun <R> atomically(block: suspend () -> R): R {
        val db = database ?: return block()
        return db.withTransaction { block() }
    }

    val tasks: Flow<List<Task>> = dao.observeAll()
    val projects: Flow<List<Project>> = projectDao.observeAll()
    val subtasks: Flow<List<Subtask>> = subtaskDao.observeAll()

    // ---- projects and subtasks ----

    private fun newUuid(): String = java.util.UUID.randomUUID().toString().replace("-", "")

    /** Creates or renames/recolours a project. Returns its uuid. */
    suspend fun saveProject(p: Project): String {
        val now = System.currentTimeMillis()
        val uuid = p.uuid.ifEmpty { newUuid() }
        projectDao.insert(p.copy(uuid = uuid, name = p.name.trim(), updatedAt = now))
        dao.deleteTombstone(uuid)
        return uuid
    }

    suspend fun setArchived(p: Project, archived: Boolean) {
        projectDao.update(p.copy(archived = archived, updatedAt = System.currentTimeMillis()))
    }

    /** Removes the project. Its tasks stay, with no project. */
    suspend fun deleteProject(p: Project) {
        dao.clearProject(p.uuid)
        projectDao.deleteByUuid(p.uuid)
        dao.putTombstone(Tombstone(p.uuid, System.currentTimeMillis()))
    }

    /** Makes the stored subtasks of [taskUuid] equal [list], keeping the order given. */
    suspend fun saveSubtasks(taskUuid: String, list: List<SubDraft>) {
        if (taskUuid.isEmpty()) return
        val now = System.currentTimeMillis()
        val existing = subtaskDao.forParent(taskUuid).associateBy { it.uuid }
        val keep = list.mapNotNull { it.uuid }.toSet()
        for (old in existing.values) if (old.uuid !in keep) {
            subtaskDao.deleteByUuid(old.uuid)
            dao.putTombstone(Tombstone(old.uuid, now))
        }
        list.filter { it.title.isNotBlank() }.forEachIndexed { i, d ->
            val e = d.uuid?.let { existing[it] }
            if (e == null) {
                val u = newUuid()
                subtaskDao.insert(Subtask(uuid = u, parentUuid = taskUuid, title = d.title.trim(), done = d.done, position = i, updatedAt = now))
            } else if (e.title != d.title.trim() || e.done != d.done || e.position != i) {
                subtaskDao.update(e.copy(title = d.title.trim(), done = d.done, position = i, updatedAt = now))
            }
        }
    }

    suspend fun setSubtaskDone(s: Subtask, done: Boolean) {
        subtaskDao.update(s.copy(done = done, updatedAt = System.currentTimeMillis()))
    }

    /** Removes subtasks whose task is gone (deleting a task keeps them so Undo can bring them back). */
    private suspend fun dropOrphanSubtasks() {
        val now = System.currentTimeMillis()
        for (o in subtaskDao.orphans()) {
            subtaskDao.deleteByUuid(o.uuid)
            dao.putTombstone(Tombstone(o.uuid, now))
        }
    }

    suspend fun get(id: Long): Task? = dao.get(id)

    suspend fun setFocusNote(id: Long, note: String) { focusDao.setNote(id, note.trim().take(500)) }

    /** Redraws the home-screen widgets right away, so a change shows there without waiting for anything. */
    private fun pokeWidgets() {
        (ctx.applicationContext as? com.bobby.cadence.CadenceApp)?.refreshWidgets()
    }

    suspend fun add(t0: Task): Long {
        // a project can carry a default reminder for new dated tasks that have none of their own
        val t = if (t0.reminders.isBlank() && t0.dueDate != null && t0.projectUuid != null) {
            val m = projectDao.getAll().firstOrNull { it.uuid == t0.projectUuid }?.defaultReminder ?: -1
            if (m >= 0) t0.copy(reminders = m.toString()) else t0
        } else t0
        val id = dao.insert(t.copy(id = 0))
        // read the row back: the database trigger has just given it its uuid, and writing the old copy would blank it again
        val stored = dao.get(id) ?: t.copy(id = id)
        val saved = stored.copy(seriesId = if (stored.seriesId == 0L) id else stored.seriesId)
        if (saved.seriesId != stored.seriesId) dao.update(saved)
        scheduler.schedule(saved)
        pokeWidgets()
        return id
    }

    suspend fun update(t: Task) {
        dao.update(t)
        scheduler.schedule(t)
        if (t.completed) Notifier.dismiss(ctx, t.id)
        pokeWidgets()
    }

    /**
     * Keeps the phone-calendar event in step with the task. [want] = the "add to phone calendar" choice.
     * Returns false only when the user wanted an event but it could not be written.
     */
    suspend fun syncCalendar(t: Task, want: Boolean): Boolean = withContext(Dispatchers.IO) {
        val ok = syncCalendarOnce(t, want)
        // an event that was wanted but could not be written is remembered and tried again later
        if (want && !ok && t.dueDate != null) CalendarRetry.add(ctx, t.id) else CalendarRetry.remove(ctx, t.id)
        ok
    }

    private suspend fun syncCalendarOnce(t: Task, want: Boolean): Boolean = run {
        val existing = t.calendarEventId
        if (!want) {
            if (existing != null) {
                CalendarBridge.delete(ctx, existing)
                dao.update(t.copy(calendarEventId = null))
            }
            return@run true
        }
        if (t.dueDate == null || !CalendarBridge.canWrite(ctx)) return@run false
        if (existing != null && CalendarBridge.update(ctx, existing, t)) return@run true
        val cal = CalendarBridge.chooseCalendar(ctx, prefs.state.value.calendarId) ?: return@run false
        val id = CalendarBridge.insert(ctx, t, cal.id) ?: return@run false
        dao.update(t.copy(calendarEventId = id))
        true
    }

    /** Moves a task (or event) to another day, keeps its time, and moves its phone-calendar event along. */
    suspend fun moveTo(t: Task, day: LocalDate) {
        ActivityLog.add(ctx, "Moved: " + t.title + " to $day")
        val moved = t.copy(dueDate = day.toEpochDay(), snoozedUntil = null)
        update(moved)
        if (moved.calendarEventId != null && moved.recurrence == null) syncCalendar(moved, true)
    }

    suspend fun delete(t: Task) {
        ActivityLog.add(ctx, "Deleted: " + t.title)
        TrashStore.add(ctx, t, subtaskDao.forParent(t.uuid))
        val ev = t.calendarEventId
        // a finished repeat keeps the series in the calendar
        if (ev != null && !(t.completed && t.recurrence != null)) withContext(Dispatchers.IO) { CalendarBridge.delete(ctx, ev) }
        dao.delete(t.id)
        scheduler.cancel(t.id)
        Notifier.dismiss(ctx, t.id)
        pokeWidgets()
    }

    /** Brings a task back from the recycle bin together with its steps. */
    suspend fun restoreFromBin(e: TrashStore.Entry) {
        restore(e.task)
        if (e.steps.isNotEmpty()) subtaskDao.insertAll(e.steps)
    }

    /** Puts a deleted task back with its old id (used by Undo). */
    suspend fun restore(t: Task) {
        var task = t
        if (t.calendarEventId != null) {
            val newId = withContext(Dispatchers.IO) {
                CalendarBridge.chooseCalendar(ctx, prefs.state.value.calendarId)?.let { CalendarBridge.insert(ctx, t, it.id) }
            }
            task = t.copy(calendarEventId = newId)
        }
        // updatedAt = 0 makes the database stamp it as new, which also clears the "deleted" mark
        dao.insert(task.copy(updatedAt = 0L))
        TrashStore.remove(ctx, t.id)
        scheduler.schedule(task)
        pokeWidgets()
    }

    /**
     * Completes a task. Repeating tasks get their next occurrence created automatically.
     * Returns the id of the new occurrence, if any.
     *
     * Safe to call twice, or from two places at once (screen, widget, notification button, alert card): the stored row
     * decides who finishes the task, so only the first call changes anything and makes a follow-up; the others return null.
     * The finished row and its follow-up are written in one transaction; alarms, notifications and widgets follow after it.
     */
    suspend fun complete(t: Task, today: LocalDate = LocalDate.now(), source: String = "app"): Long? {
        var next: Task? = null
        val won = atomically {
            if (dao.markCompleted(t.id, System.currentTimeMillis()) == 0) false
            else {
                // continue from the stored row, not from a possibly out-of-date copy
                next = completeNext(dao.get(t.id) ?: t, today)
                true
            }
        }
        if (!won) return null
        ActivityLog.add(ctx, "Done (" + source + "): " + t.title + (t.date?.let { ", due $it" } ?: ""))
        scheduler.cancel(t.id)
        Notifier.dismiss(ctx, t.id)
        try {
            next?.let { scheduler.schedule(it) }
        } finally {
            pokeWidgets()
        }
        return next?.id
    }

    /** Inserts the next occurrence of a finished repeating task (once per series and occurrence) and returns it. */
    private suspend fun completeNext(t: Task, today: LocalDate): Task? {
        val rule = t.rule
        val due = t.date
        if (rule == null || due == null) return null
        val next = RecurrenceCalc.next(due, today, today, rule, t.occurrence) ?: return null
        val series = if (t.seriesId == 0L) t.id else t.seriesId
        // never a second open row for the same occurrence
        dao.openOccurrence(series, t.occurrence + 1).firstOrNull()?.let { return null }
        // remember a 29th, 30th or 31st, so a month that is too short does not move the series to the 28th for good
        val anchored = if (due.dayOfMonth > 28 && rule.dayOfMonth == 0 && rule.basis == RepeatBasis.FROM_DUE &&
            (rule.unit == RepeatUnit.YEAR || (rule.unit == RepeatUnit.MONTH && rule.monthMode == MonthMode.DAY_OF_MONTH))
        ) RecurrenceJson.toJson(rule.copy(dayOfMonth = due.dayOfMonth)) else t.recurrence
        val clone = t.copy(
            recurrence = anchored,
            id = 0,
            uuid = "",
            updatedAt = 0L,
            completed = false,
            completedAt = null,
            dueDate = next.toEpochDay(),
            occurrence = t.occurrence + 1,
            seriesId = series,
            snoozedUntil = null,
            createdAt = System.currentTimeMillis(),
        )
        return clone.copy(id = dao.insert(clone))
    }

    suspend fun completeById(id: Long, source: String = "notification") {
        val t = dao.get(id) ?: return
        com.bobby.cadence.alarm.PendingCards.remove(ctx, id)
        if (!t.completed) complete(t, source = source)
    }

    /** Reopens a completed task and removes the follow-up occurrence it created, if still open. Does nothing for a task that is not finished. */
    suspend fun uncomplete(t: Task) {
        var reopened: Task? = null
        var removed: List<Task> = emptyList()
        atomically {
            if (dao.markReopened(t.id) > 0) {
                val stored = dao.get(t.id) ?: t
                if (stored.recurrence != null) {
                    val series = if (stored.seriesId == 0L) stored.id else stored.seriesId
                    removed = dao.openOccurrence(series, stored.occurrence + 1)
                    for (f in removed) dao.delete(f.id)
                }
                reopened = stored
            }
        }
        val back = reopened ?: return
        ActivityLog.add(ctx, "Reopened: " + t.title + (t.date?.let { ", due $it" } ?: ""))
        for (f in removed) scheduler.cancel(f.id)
        scheduler.schedule(back)
        pokeWidgets()
    }

    suspend fun skipById(id: Long) {
        val t = dao.get(id) ?: return
        if (!t.completed) { ActivityLog.add(ctx, "Skipped (notification): " + t.title); skip(t) }
        Notifier.dismiss(ctx, id)
    }

    /** Moves a repeating task to its next date without logging it as done. */
    suspend fun skip(t: Task, today: LocalDate = LocalDate.now()) {
        // judged on the stored row: a stale copy (a second tap, or a task that was just finished or edited) never overwrites it
        var moved: Task? = null
        var finish: Task? = null
        atomically {
            val cur = dao.get(t.id) ?: return@atomically
            if (cur.completed || cur.occurrence != t.occurrence) return@atomically
            val rule = cur.rule
            val due = cur.date
            if (rule == null || due == null) return@atomically
            val next = RecurrenceCalc.next(due, today, today, rule, cur.occurrence)
            if (next == null) finish = cur
            else {
                val upd = cur.copy(dueDate = next.toEpochDay(), occurrence = cur.occurrence + 1, snoozedUntil = null)
                dao.update(upd)
                moved = upd
            }
        }
        finish?.let { complete(it, today) }
        moved?.let { scheduler.schedule(it); pokeWidgets() }
    }

    /**
     * Moves every overdue task to today. A task whose time has already passed today becomes an
     * all-day task for today. Returns the tasks as they were, so the move can be undone.
     */
    suspend fun moveOverdueToToday(today: LocalDate, nowMin: Int): List<Task> {
        val old = dao.getAll().filter { !it.completed && !it.isEvent && it.dueDate != null && it.dueDate < today.toEpochDay() }
        for (t in old) {
            val keep = t.dueTime != null && t.dueTime > nowMin
            val moved = t.copy(dueDate = today.toEpochDay(), dueTime = if (keep) t.dueTime else null, snoozedUntil = null)
            update(moved)
            if (moved.calendarEventId != null && moved.recurrence == null) syncCalendar(moved, true)
        }
        return old
    }

    suspend fun putBack(old: List<Task>) {
        for (t in old) update(t)
    }

    suspend fun snooze(id: Long, minutes: Int) = snoozeUntil(id, System.currentTimeMillis() + minutes * 60_000L)

    /**
     * Returns the task as it was before, so the snooze can be undone. A task that is finished (or gone) is never snoozed:
     * returns null and leaves it alone.
     */
    suspend fun snoozeUntil(id: Long, millis: Long): Task? {
        val t = dao.get(id) ?: return null
        com.bobby.cadence.alarm.PendingCards.remove(ctx, id)
        Notifier.dismiss(ctx, id)
        if (dao.setSnoozeIfOpen(id, millis) == 0) return null
        dao.get(id)?.let { scheduler.schedule(it) }
        return t
    }

    /** The Dismiss button on the live countdown: hides it, and keeps it hidden until the task is due. */
    suspend fun dismissLive(id: Long) {
        val t = dao.get(id)
        val due = t?.let { scheduler.dueMillis(it) }
        if (due != null) com.bobby.cadence.alarm.FiredLog.mark(ctx, id, ReminderScheduler.LIVE_IDX, due)
        Notifier.dismissLive(ctx, id)
    }

    /** The next reminder that is armed for an open task, for the Permissions page. */
    suspend fun nextReminderAt(): Long? =
        dao.getAll().filter { !it.completed }.flatMap { scheduler.triggerTimes(it) }.minOfOrNull { it.second }

    suspend fun onReminderFired(id: Long, idx: Int, at: Long = 0L) {
        val t = dao.get(id) ?: return
        if (t.completed) return
        if (at > 0L) {
            // the same alarm delivered twice is shown once
            if (idx != ReminderScheduler.LIVE_IDX && com.bobby.cadence.alarm.FiredLog.has(ctx, id, idx, at)) return
            // an alarm that no longer matches the task (it was edited or moved) is dropped, and the right ones are set again
            if (!scheduler.isCurrent(t, idx, at)) {
                scheduler.schedule(t, userEdit = false)
                return
            }
            if (idx != ReminderScheduler.LIVE_IDX) com.bobby.cadence.alarm.FiredLog.mark(ctx, id, idx, at)
        }
        if (idx == ReminderScheduler.LIVE_IDX) {
            scheduler.dueMillis(t)?.let { Notifier.showLive(ctx, t, it) }
            return
        }
        Notifier.dismissLive(ctx, id)
        var current = t
        if (idx == ReminderScheduler.SNOOZE_IDX) {
            current = t.copy(snoozedUntil = null)
            dao.update(current)
        }
        // the notification and the card are independent: one failing must never stop the other
        try {
            Notifier.show(ctx, current, idx, prefs.state.value.snoozeMin)
        } catch (e: Exception) {
            com.bobby.cadence.data.Diagnostics.problem("showing a reminder", e)
        }
        if (current.priority >= 2 && prefs.state.value.priorityOverlay) {
            try {
                val shown = com.bobby.cadence.alarm.OverlayService.show(ctx, current)
                // screen off or locked: keep the card for when the phone is unlocked
                if (!shown && com.bobby.cadence.alarm.OverlayService.canDraw(ctx) && !com.bobby.cadence.alarm.OverlayService.phoneInUse(ctx)) {
                    com.bobby.cadence.alarm.PendingCards.add(ctx, current.id)
                }
            } catch (e: Exception) {
            }
        }
    }

    /**
     * Shows, once and quietly, reminders from the last two hours that never appeared
     * (phone was off, or the system dropped the alarm).
     */
    suspend fun deliverMissed() {
        com.bobby.cadence.alarm.FiredLog.prune(ctx)
        for (t in dao.getAll()) {
            if (t.completed) continue
            val missed = scheduler.missed(t)
            if (missed.isEmpty()) continue
            for ((idx, at) in missed) com.bobby.cadence.alarm.FiredLog.mark(ctx, t.id, idx, at)
            var current = t
            if (missed.any { it.first == ReminderScheduler.SNOOZE_IDX }) {
                current = t.copy(snoozedUntil = null)
                dao.update(current)
            }
            try {
                Notifier.show(ctx, current, missed.last().first, prefs.state.value.snoozeMin, late = true)
            } catch (e: Exception) {
            }
        }
    }

    /** Tries again the phone-calendar events that could not be written earlier (no permission yet, calendar busy). */
    suspend fun retryCalendar() {
        for (id in CalendarRetry.ids(ctx)) {
            val t = dao.get(id)
            if (t == null || t.completed || t.dueDate == null) { CalendarRetry.remove(ctx, id); continue }
            if (!CalendarBridge.canWrite(ctx)) continue
            try { syncCalendar(t, true) } catch (e: Exception) { com.bobby.cadence.data.Diagnostics.problem("adding to the phone calendar", e) }
        }
    }

    /** Re-arms every alarm. Never marks past reminders as shown, so [deliverMissed] can still see them. */
    suspend fun rescheduleAll() {
        Notifier.ensureChannel(ctx)
        retryCalendar()
        for (t in dao.getAll()) if (!t.completed) scheduler.schedule(t, userEdit = false)
        try { habitRepo?.rescheduleAll() } catch (e: Exception) { }
        val s = prefs.state.value
        com.bobby.cadence.alarm.SummaryScheduler.schedule(ctx, s)
        BackupRunner.schedule(ctx, s)
        com.bobby.cadence.data.Health.markReconciled(ctx)
    }

    suspend fun cleanup() {
        TrashStore.purge(ctx)
        val days = prefs.state.value.keepCompletedDays
        if (days > 0) dao.deleteCompletedBefore(System.currentTimeMillis() - days * 86_400_000L)
        if (days > 0) dao.deleteEventsBefore(java.time.LocalDate.now().toEpochDay() - maxOf(days, 30))
        dropOrphanSubtasks()
    }

    suspend fun clearCompleted(): Int = dao.deleteAllCompleted()

    suspend fun exportJson(): String =
        BackupManager.toJson(
            dao.getAll(), focusDao.getAll(), prefs.state.value, projectDao.getAll(), subtaskDao.getAll(),
            habitRepo?.allHabits().orEmpty(), habitRepo?.allLogs().orEmpty(),
        )

    /**
     * Replaces everything with the backup: tasks, focus sessions and settings.
     * Returns the number of tasks imported, [IMPORT_INVALID] for a file that is not a Cadence backup,
     * or [IMPORT_TOO_NEW] for one written by a newer version of the app.
     */
    /** Writes everything on the phone to a private file, replacing the previous copy. True when it was written in full. */
    private suspend fun saveSafetyCopy(): Boolean = try {
        val json = exportJson()
        val tmp = java.io.File(ctx.filesDir, SAFETY_FILE + ".tmp")
        tmp.writeText(json)
        val out = java.io.File(ctx.filesDir, SAFETY_FILE)
        tmp.renameTo(out) && out.length() > 0L
    } catch (e: Exception) {
        false
    }

    suspend fun importJson(text: String): Int {
        val backup = when (val p = BackupManager.parse(text)) {
            is BackupManager.Parsed.Ok -> p.backup
            BackupManager.Parsed.TooNew -> return IMPORT_TOO_NEW
            BackupManager.Parsed.Invalid -> return IMPORT_INVALID
        }
        // a copy of what is on the phone now, so a wrong restore can be taken back (Settings, Data). No copy, no restore.
        if (!saveSafetyCopy()) return IMPORT_FAILED
        for (t in dao.getAll()) {
            scheduler.cancel(t.id)
            Notifier.dismiss(ctx, t.id)
        }
        // a running focus timer belongs to the old data
        (ctx.applicationContext as? com.bobby.cadence.CadenceApp)?.focus?.abandon()
        try {
            // all of it or none of it: a failure half way leaves the phone exactly as it was
            atomically {
                dao.deleteAll()
                dao.insertAll(backup.tasks)
                // files from before projects existed carry none: keep the ones on the phone
                backup.projects?.let { projectDao.deleteAll(); projectDao.insertAll(it) }
                backup.subtasks?.let { subtaskDao.deleteAll(); subtaskDao.insertAll(it) }
                // version 1 files carry no sessions or settings: keep what is on the phone
                backup.sessions?.let { focusDao.deleteAll(); focusDao.insertAll(it) }
                // files from before habits existed carry none: keep the ones on the phone
                backup.habits?.let { habitRepo?.replaceAll(it, backup.habitLogs.orEmpty()) }
            }
        } catch (e: Exception) {
            rescheduleAll()
            return IMPORT_FAILED
        }
        backup.settings?.let { o -> prefs.update { BackupManager.applySettings(it, o) } }
        rescheduleAll()
        return backup.tasks.size
    }

    /**
     * Adds the tasks in a pasted JSON text (see [JsonImport]) on top of what is here. Nothing is replaced or removed; a task that is
     * already here (same title, date, time and project) is skipped, so pasting the same text twice adds nothing the second time.
     */
    suspend fun addFromJson(text: String): JsonImport.Result {
        // a Cadence backup is restored with "Import from a file", which replaces everything; this is not that
        if (BackupManager.parse(text) !is BackupManager.Parsed.Invalid) return JsonImport.Result(JsonImport.Result.BACKUP)
        val plan = JsonImport.parse(text, prefs.state.value.defaultReminders.firstOrNull() ?: -1) ?: return JsonImport.Result(JsonImport.Result.INVALID)
        if (plan.items.isEmpty()) return JsonImport.Result(JsonImport.Result.EMPTY, problems = plan.problems)

        val byName = HashMap<String, String>()
        for (p in projectDao.getAll()) byName.putIfAbsent(JsonImport.key(p.name), p.uuid)
        var newProjects = 0
        for ((name, color) in plan.projects) {
            if (JsonImport.key(name) in byName) continue
            byName[JsonImport.key(name)] = saveProject(Project(name = name, color = color))
            newProjects++
        }
        data class Sig(val title: String, val date: Long?, val time: Int?, val project: String?)
        fun sig(t: Task) = Sig(t.title.trim().lowercase(), t.dueDate, t.dueTime, t.projectUuid)
        val have = HashSet<Sig>()
        for (t in dao.getAll()) have += sig(t)

        var added = 0
        var skipped = 0
        for (item in plan.items) {
            val task = item.task.copy(projectUuid = item.project?.let { byName[JsonImport.key(it)] })
            if (!have.add(sig(task))) { skipped++; continue }
            val id = add(task)
            if (item.subtasks.isNotEmpty()) dao.get(id)?.uuid?.takeIf { it.isNotEmpty() }?.let { saveSubtasks(it, item.subtasks) }
            added++
        }
        return JsonImport.Result(JsonImport.Result.OK, added, newProjects, skipped, plan.problems)
    }

    companion object {
        const val IMPORT_INVALID = -1
        const val IMPORT_TOO_NEW = -2
        /** the restore did not happen and nothing was changed */
        const val IMPORT_FAILED = -3
        /** the copy of the phone's data taken just before the last restore, in the app's private files */
        const val SAFETY_FILE = "before-last-restore.json"
    }
}
