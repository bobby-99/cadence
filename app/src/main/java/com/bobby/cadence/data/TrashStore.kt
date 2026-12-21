package com.bobby.cadence.data

import android.content.Context
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

/**
 * The recycle bin: every task you delete is also kept here for [KEEP_DAYS] days so it can be brought back.
 * It is a small file inside Cadence (no database change). Subtasks are not kept; restoring brings back the task itself,
 * with its old date, reminders, notes, project and repeat.
 */
object TrashStore {
    const val KEEP_DAYS = 30
    private const val FILE = "trash.json"

    data class Entry(val deletedAt: Long, val task: Task, val steps: List<Subtask> = emptyList())

    @Synchronized
    fun add(ctx: Context, t: Task, steps: List<Subtask> = emptyList(), now: Long = System.currentTimeMillis()) {
        val list = load(ctx).filter { it.task.id != t.id } + Entry(now, t, steps)
        save(ctx, list)
    }

    /** Newest first. */
    @Synchronized
    fun list(ctx: Context): List<Entry> = load(ctx).sortedByDescending { it.deletedAt }

    @Synchronized
    fun remove(ctx: Context, id: Long) {
        val all = load(ctx)
        val next = all.filter { it.task.id != id }
        if (next.size != all.size) save(ctx, next)
    }

    @Synchronized
    fun clear(ctx: Context) {
        try { File(ctx.filesDir, FILE).delete() } catch (e: Exception) {}
    }

    /** Drops entries older than [KEEP_DAYS]. Returns how many were removed. */
    @Synchronized
    fun purge(ctx: Context, now: Long = System.currentTimeMillis()): Int {
        val all = load(ctx)
        val keep = all.filter { now - it.deletedAt < KEEP_DAYS * 86_400_000L }
        if (keep.size != all.size) save(ctx, keep)
        return all.size - keep.size
    }

    private fun load(ctx: Context): List<Entry> = try {
        val f = File(ctx.filesDir, FILE)
        if (!f.exists()) emptyList() else {
            val a = JSONArray(f.readText())
            (0 until a.length()).map { i ->
                val o = a.getJSONObject(i)
                val st = o.optJSONArray("steps")
                Entry(
                    o.getLong("at"), BackupManager.taskFromJson(o.getJSONObject("task")),
                    if (st == null) emptyList() else (0 until st.length()).map { BackupManager.subtaskFromJson(st.getJSONObject(it)) },
                )
            }
        }
    } catch (e: Exception) {
        emptyList()
    }

    private fun save(ctx: Context, list: List<Entry>) {
        try {
            val a = JSONArray()
            list.forEach { a.put(JSONObject().put("at", it.deletedAt).put("task", BackupManager.taskToJson(it.task))
                .put("steps", JSONArray().also { arr -> it.steps.forEach { s -> arr.put(BackupManager.subtaskToJson(s)) } })) }
            File(ctx.filesDir, FILE).writeText(a.toString())
        } catch (e: Exception) {
        }
    }
}
