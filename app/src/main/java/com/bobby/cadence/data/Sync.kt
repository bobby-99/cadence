package com.bobby.cadence.data

import org.json.JSONArray
import org.json.JSONObject

/** One task as it travels between devices. Device-only things (snooze, calendar event id) are left out. */
data class SyncTask(
    val uuid: String,
    val title: String,
    val notes: String,
    val dueDate: Long?,
    val dueTime: Int?,
    val priority: Int,
    val completed: Boolean,
    val completedAt: Long?,
    val createdAt: Long,
    val reminders: String,
    val recurrence: String?,
    val occurrence: Int,
    /** uuid of the first task of a repeating series, null if it is not part of one */
    val series: String?,
    val durationMin: Int?,
    val updatedAt: Long,
    /** uuid of the project, null = none */
    val project: String? = null,
    val event: Boolean = false,
)

data class SyncProject(val uuid: String, val name: String, val color: Int, val archived: Boolean, val createdAt: Long, val updatedAt: Long)

data class SyncSubtask(val uuid: String, val parent: String, val title: String, val done: Boolean, val position: Int, val updatedAt: Long)

/**
 * Everything one device knows: live tasks, projects and subtasks by uuid, and deletions (uuid to when).
 * Projects and subtasks are optional in the file, so a file from an older Cadence still reads.
 */
data class SyncDoc(
    val tasks: Map<String, SyncTask>,
    val deleted: Map<String, Long>,
    val projects: Map<String, SyncProject> = emptyMap(),
    val subtasks: Map<String, SyncSubtask> = emptyMap(),
)

/** The shared file. The format is written down in docs/SYNC.md. */
object SyncFormat {
    const val NAME = "cadence-sync"
    const val VERSION = 1
    const val FILE = "cadence-sync.json"

    sealed interface Parsed {
        data class Ok(val doc: SyncDoc) : Parsed
        data object Invalid : Parsed
        data object TooNew : Parsed
    }

    fun toJson(doc: SyncDoc, device: String, now: Long): String = JSONObject().apply {
        put("format", NAME)
        put("version", VERSION)
        put("device", device)
        put("writtenAt", now)
        put("tasks", JSONArray().also { arr ->
            for (t in doc.tasks.values.sortedBy { it.uuid }) arr.put(JSONObject().apply {
                put("uuid", t.uuid)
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
                t.series?.let { put("series", it) }
                t.durationMin?.let { put("durationMin", it) }
                put("updatedAt", t.updatedAt)
                t.project?.let { put("project", it) }
                if (t.event) put("event", true)
            })
        })
        put("projects", JSONArray().also { arr ->
            for (p in doc.projects.values.sortedBy { it.uuid }) arr.put(JSONObject().apply {
                put("uuid", p.uuid); put("name", p.name); put("color", p.color); put("archived", p.archived)
                put("createdAt", p.createdAt); put("updatedAt", p.updatedAt)
            })
        })
        put("subtasks", JSONArray().also { arr ->
            for (x in doc.subtasks.values.sortedBy { it.uuid }) arr.put(JSONObject().apply {
                put("uuid", x.uuid); put("parent", x.parent); put("title", x.title); put("done", x.done)
                put("position", x.position); put("updatedAt", x.updatedAt)
            })
        })
        put("deleted", JSONArray().also { arr ->
            for ((u, at) in doc.deleted.entries.sortedBy { it.key }) arr.put(JSONObject().put("uuid", u).put("at", at))
        })
    }.toString()

    fun parse(text: String): Parsed = try {
        val o = JSONObject(text)
        if (o.optString("format") != NAME) Parsed.Invalid
        else if (o.optInt("version", 0) > VERSION) Parsed.TooNew
        else {
            val tasks = LinkedHashMap<String, SyncTask>()
            val arr = o.optJSONArray("tasks") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val t = arr.getJSONObject(i)
                val uuid = t.getString("uuid")
                if (uuid.isBlank()) continue
                tasks[uuid] = SyncTask(
                    uuid = uuid,
                    title = t.optString("title", ""),
                    notes = t.optString("notes", ""),
                    dueDate = if (t.has("dueDate") && !t.isNull("dueDate")) t.getLong("dueDate") else null,
                    dueTime = if (t.has("dueTime") && !t.isNull("dueTime")) t.getInt("dueTime") else null,
                    priority = t.optInt("priority", 0).coerceIn(0, 3),
                    completed = t.optBoolean("completed", false),
                    completedAt = if (t.has("completedAt") && !t.isNull("completedAt")) t.getLong("completedAt") else null,
                    createdAt = t.optLong("createdAt", 0L),
                    reminders = t.optString("reminders", ""),
                    recurrence = if (t.has("recurrence") && !t.isNull("recurrence")) t.getString("recurrence") else null,
                    occurrence = t.optInt("occurrence", 1),
                    series = if (t.has("series") && !t.isNull("series")) t.getString("series") else null,
                    durationMin = if (t.has("durationMin") && !t.isNull("durationMin")) t.getInt("durationMin") else null,
                    updatedAt = t.optLong("updatedAt", 0L),
                    project = if (t.has("project") && !t.isNull("project")) t.getString("project") else null,
                    event = t.optBoolean("event", false),
                )
            }
            val projects = LinkedHashMap<String, SyncProject>()
            o.optJSONArray("projects")?.let { pa ->
                for (i in 0 until pa.length()) {
                    val p = pa.getJSONObject(i)
                    val u = p.getString("uuid")
                    if (u.isNotBlank()) projects[u] = SyncProject(u, p.optString("name", ""), p.optInt("color", 0xFF3B82F6.toInt()), p.optBoolean("archived", false), p.optLong("createdAt", 0L), p.optLong("updatedAt", 0L))
                }
            }
            val subtasks = LinkedHashMap<String, SyncSubtask>()
            o.optJSONArray("subtasks")?.let { sa ->
                for (i in 0 until sa.length()) {
                    val x = sa.getJSONObject(i)
                    val u = x.getString("uuid")
                    if (u.isNotBlank()) subtasks[u] = SyncSubtask(u, x.optString("parent", ""), x.optString("title", ""), x.optBoolean("done", false), x.optInt("position", 0), x.optLong("updatedAt", 0L))
                }
            }
            val deleted = LinkedHashMap<String, Long>()
            val d = o.optJSONArray("deleted") ?: JSONArray()
            for (i in 0 until d.length()) {
                val e = d.getJSONObject(i)
                deleted[e.getString("uuid")] = e.optLong("at", 0L)
            }
            Parsed.Ok(SyncDoc(tasks, deleted, projects, subtasks))
        }
    } catch (e: Exception) {
        Parsed.Invalid
    }
}

object SyncMerge {
    const val KEEP_DELETIONS_MS = 90L * 86_400_000L

    /**
     * Combines two views of the same list. For every uuid the newest change wins: the later
     * updatedAt, or the deletion if it is at least as new as the task. Deletions older than
     * [KEEP_DELETIONS_MS] are forgotten. The rule is symmetrical, so both devices end up equal.
     */
    fun merge(local: SyncDoc, remote: SyncDoc, now: Long): SyncDoc {
        val allDeleted = LinkedHashMap<String, Long>()
        for (m in listOf(local.deleted, remote.deleted)) for ((u, at) in m) allDeleted[u] = maxOf(allDeleted[u] ?: 0L, at)

        fun <T> pick(l: Map<String, T>, r: Map<String, T>, at: (T) -> Long): Map<String, T> {
            val out = LinkedHashMap<String, T>()
            for (u in LinkedHashSet<String>().apply { addAll(l.keys); addAll(r.keys) }) {
                val a = l[u]
                val b = r[u]
                val item = when {
                    a == null -> b
                    b == null -> a
                    at(b) > at(a) -> b
                    else -> a
                } ?: continue
                val del = allDeleted[u]
                if (del != null && del >= at(item)) continue
                out[u] = item
            }
            return out
        }

        val tasks = pick(local.tasks, remote.tasks) { it.updatedAt }
        val projects = pick(local.projects, remote.projects) { it.updatedAt }
        val subtasks = pick(local.subtasks, remote.subtasks) { it.updatedAt }
        val deleted = LinkedHashMap<String, Long>()
        for ((u, at) in allDeleted) {
            if (u !in tasks && u !in projects && u !in subtasks && at >= now - KEEP_DELETIONS_MS) deleted[u] = at
        }
        return SyncDoc(tasks, deleted, projects, subtasks)
    }
}

/** Converts between the database row and the shared form. */
object SyncMapper {
    fun toSync(all: List<Task>): Map<String, SyncTask> {
        val uuidById = all.associate { it.id to it.uuid }
        return all.filter { it.uuid.isNotEmpty() }.associate { t ->
            t.uuid to SyncTask(
                uuid = t.uuid, title = t.title, notes = t.notes, dueDate = t.dueDate, dueTime = t.dueTime,
                priority = t.priority, completed = t.completed, completedAt = t.completedAt, createdAt = t.createdAt,
                reminders = t.reminders, recurrence = t.recurrence, occurrence = t.occurrence,
                series = if (t.recurrence == null || t.seriesId == 0L) null else uuidById[t.seriesId]?.takeIf { it.isNotEmpty() },
                durationMin = t.durationMin, updatedAt = t.updatedAt, project = t.projectUuid, event = t.isEvent,
            )
        }
    }

    fun projectsToSync(all: List<Project>): Map<String, SyncProject> =
        all.filter { it.uuid.isNotEmpty() }.associate { it.uuid to SyncProject(it.uuid, it.name, it.color, it.archived, it.createdAt, it.updatedAt) }

    fun subtasksToSync(all: List<Subtask>): Map<String, SyncSubtask> =
        all.filter { it.uuid.isNotEmpty() }.associate { it.uuid to SyncSubtask(it.uuid, it.parentUuid, it.title, it.done, it.position, it.updatedAt) }

    /** Takes the shared fields from [s] and keeps this device's own (id, snooze, calendar event, series). */
    fun applyTo(local: Task?, s: SyncTask): Task = (local ?: Task(title = "")).copy(
        title = s.title, notes = s.notes, dueDate = s.dueDate, dueTime = s.dueTime, priority = s.priority,
        completed = s.completed, completedAt = s.completedAt, createdAt = s.createdAt, reminders = s.reminders,
        recurrence = s.recurrence, occurrence = s.occurrence, durationMin = s.durationMin,
        uuid = s.uuid, updatedAt = s.updatedAt, projectUuid = s.project, isEvent = s.event,
        snoozedUntil = if (s.completed || local == null || local.dueDate != s.dueDate || local.dueTime != s.dueTime) null else local.snoozedUntil,
    )
}
