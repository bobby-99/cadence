package com.bobby.cadence.data

import android.content.Context
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

/**
 * Reusable task templates, kept in a small file inside Cadence. A template copies the title, notes, priority, length,
 * project, time of day, reminder offsets and repeat. It never copies an id, completion state or a date.
 */
object TemplateStore {
    private const val FILE = "templates.json"
    const val MAX = 30

    data class Template(
        val id: String,
        val title: String,
        val notes: String = "",
        val priority: Int = 0,
        val durationMin: Int? = null,
        val projectUuid: String? = null,
        val timeMin: Int? = null,
        val reminders: List<Int> = emptyList(),
        val recurrence: String? = null,
        /** titles of the steps, in order */
        val steps: List<String> = emptyList(),
    )

    fun fromTask(t: Task, steps: List<String> = emptyList(), newId: String = java.util.UUID.randomUUID().toString()) = Template(
        id = newId, title = t.title.trim(), notes = t.notes.trim(), priority = t.priority, durationMin = t.durationMin,
        projectUuid = t.projectUuid, timeMin = t.dueTime, reminders = t.reminderOffsets, recurrence = t.recurrence, steps = steps.map { it.trim() }.filter { it.isNotEmpty() }.take(20),
    )

    @Synchronized
    fun list(ctx: Context): List<Template> = load(ctx)

    /** Adds [t], replacing one with the same title; keeps at most [MAX]. */
    @Synchronized
    fun add(ctx: Context, t: Template) {
        if (t.title.isBlank()) return
        val next = (load(ctx).filter { !it.title.equals(t.title, true) } + t).takeLast(MAX)
        save(ctx, next)
    }

    @Synchronized
    fun remove(ctx: Context, id: String) = save(ctx, load(ctx).filter { it.id != id })

    private fun load(ctx: Context): List<Template> = try {
        val f = File(ctx.filesDir, FILE)
        if (!f.exists()) emptyList() else {
            val a = JSONArray(f.readText())
            (0 until a.length()).map { i ->
                val o = a.getJSONObject(i)
                Template(
                    id = o.getString("id"), title = o.getString("title"), notes = o.optString("notes", ""),
                    priority = o.optInt("priority", 0), durationMin = if (o.has("duration")) o.getInt("duration") else null,
                    projectUuid = if (o.has("project")) o.getString("project") else null,
                    timeMin = if (o.has("time")) o.getInt("time") else null,
                    reminders = o.optString("reminders", "").split(',').mapNotNull { it.trim().toIntOrNull() },
                    recurrence = if (o.has("recurrence")) o.getString("recurrence") else null,
                    steps = o.optJSONArray("steps")?.let { a -> (0 until a.length()).map { a.getString(it) } } ?: emptyList(),
                )
            }
        }
    } catch (e: Exception) {
        emptyList()
    }

    private fun save(ctx: Context, list: List<Template>) {
        try {
            val a = JSONArray()
            list.forEach { t ->
                a.put(JSONObject().apply {
                    put("id", t.id); put("title", t.title); put("notes", t.notes); put("priority", t.priority)
                    t.durationMin?.let { put("duration", it) }
                    t.projectUuid?.let { put("project", it) }
                    t.timeMin?.let { put("time", it) }
                    put("reminders", t.reminders.joinToString(","))
                    t.recurrence?.let { put("recurrence", it) }
                    put("steps", JSONArray().also { a -> t.steps.forEach { a.put(it) } })
                })
            }
            File(ctx.filesDir, FILE).writeText(a.toString())
        } catch (e: Exception) {
        }
    }
}
