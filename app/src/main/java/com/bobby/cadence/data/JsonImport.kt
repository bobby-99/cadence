package com.bobby.cadence.data

import com.bobby.cadence.nlp.TaskParser
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.time.LocalDate

/**
 * "Add from JSON": a short, forgiving format that a chat assistant can write for you, for example after you ask it to sort your notes
 * into tasks. It is separate from the backup file: it never replaces anything, it only adds on top of what is already here.
 *
 * Every field except the title is optional, unknown fields are ignored, and the text may sit inside a code block or have words around it.
 * Dates are "2026-12-10", times "17:30" (or "5:30 pm"), priority is none / low / medium / high (or 0 to 3), and "repeat" is written the
 * way you would type it in the new task box ("every monday", "daily"). A task can also be just {"text": "Call mom tomorrow 6pm"}.
 */
object JsonImport {
    class Item(val task: Task, val project: String?, val subtasks: List<SubDraft>)

    class Plan(val projects: List<Pair<String, Int>>, val items: List<Item>, val problems: List<String>)

    /** What the add did. [kind] is OK, INVALID (not JSON with tasks), BACKUP (a Cadence backup: use Import from a file) or EMPTY. */
    class Result(
        val kind: Int, val added: Int = 0, val projects: Int = 0, val skipped: Int = 0, val problems: List<String> = emptyList(),
    ) {
        companion object {
            const val OK = 0
            const val INVALID = 1
            const val BACKUP = 2
            const val EMPTY = 3
        }
    }

    private const val MAX_TASKS = 500

    /** Handed to the chat assistant together with your notes. */
    val PROMPT: String = """
Turn my notes into tasks for the Cadence app. Reply with ONLY one JSON code block in exactly this shape, nothing else.

{
  "projects": [ { "name": "Work", "color": "#3B82F6" } ],
  "tasks": [
    {
      "title": "Submit the report",
      "notes": "optional longer text",
      "date": "2026-12-10",
      "time": "17:00",
      "priority": "high",
      "project": "Work",
      "repeat": "every monday",
      "reminders": [10, 60],
      "durationMin": 45,
      "subtasks": ["Collect numbers", "Write summary"]
    }
  ]
}

Rules:
- Only "title" is required. Leave out anything you do not know. Do not invent dates or times.
- "date" is YYYY-MM-DD. "time" is 24-hour HH:MM.
- "priority" is none, low, medium or high.
- "repeat" is plain English such as "daily", "every weekday", "every 2 weeks" or "every 1st".
- "reminders" are minutes before the task, for example [10] or [60, 1440].
- "project" groups tasks. Reuse the same name for tasks that belong together. Optional "projects" can give a colour like "#22C55E".
- "subtasks" is a list of short steps.
- Add "done": true for anything already finished and "event": true for a block of time with no checkbox.
""".trimIndent()

    fun parse(text: String, defaultReminder: Int, parser: TaskParser = TaskParser(), today: LocalDate = LocalDate.now()): Plan? {
        val root = extract(text) ?: return null
        val tasksArr: JSONArray
        var projArr: JSONArray? = null
        when (root) {
            is JSONArray -> tasksArr = root
            is JSONObject -> {
                tasksArr = root.optJSONArray("tasks") ?: root.optJSONArray("todos") ?: root.optJSONArray("items") ?: return null
                projArr = root.optJSONArray("projects")
            }
            else -> return null
        }
        val problems = ArrayList<String>()
        val colors = LinkedHashMap<String, Pair<String, Int>>()
        if (projArr != null) for (i in 0 until projArr.length()) {
            val v = projArr.opt(i)
            val name: String?
            var color: Int? = null
            if (v is JSONObject) { name = str(v, "name"); color = str(v, "color")?.let(::colorOf) } else name = (v as? String)?.trim()
            if (!name.isNullOrBlank()) colors[key(name)] = name to (color ?: PROJECT_COLORS[colors.size % PROJECT_COLORS.size])
        }
        val items = ArrayList<Item>()
        val n = minOf(tasksArr.length(), MAX_TASKS)
        if (tasksArr.length() > MAX_TASKS) problems += "Only the first $MAX_TASKS tasks were read."
        for (i in 0 until n) {
            val o = tasksArr.opt(i)
            val obj = when (o) {
                is JSONObject -> o
                is String -> JSONObject().put("text", o)
                else -> { problems += "Entry ${i + 1} is not a task."; continue }
            }
            val item = item(obj, defaultReminder, parser, today, i + 1, problems) ?: continue
            if (item.project != null && key(item.project) !in colors) colors[key(item.project)] = item.project to PROJECT_COLORS[colors.size % PROJECT_COLORS.size]
            items += item
        }
        return Plan(colors.values.toList(), items, problems)
    }

    // ---- one task ----

    private fun item(o: JSONObject, defaultReminder: Int, parser: TaskParser, today: LocalDate, number: Int, problems: MutableList<String>): Item? {
        var title = str(o, "title", "name", "task") ?: ""
        var date: LocalDate? = null
        var minutes: Int? = null
        var priority = 0
        var rule: Recurrence? = null
        var reminders: List<Int>? = null
        var duration: Int? = null
        var notes = str(o, "notes", "note", "description") ?: ""

        // {"text": "Call mom tomorrow 6pm"}: read the way the new task box reads it
        val sentence = str(o, "text", "quick")
        if (title.isEmpty() && sentence != null) {
            val p = parser.parse(sentence)
            title = p.title
            date = p.date
            minutes = p.time?.let { it.hour * 60 + it.minute }
            priority = p.priority ?: 0
            rule = p.recurrence
            reminders = p.reminders
            duration = p.durationMin
            if (notes.isEmpty()) notes = p.notes ?: ""
        }
        title = title.replace(Regex("\\s+"), " ").trim()
        if (title.isEmpty()) { problems += "Entry $number has no title."; return null }

        str(o, "date", "due", "dueDate")?.let { s -> dateOf(s, parser)?.let { date = it } ?: run { problems += "\"$title\": could not read the date \"$s\"." } }
        str(o, "time", "dueTime")?.let { s -> minutesOf(s, parser)?.let { minutes = it } ?: run { problems += "\"$title\": could not read the time \"$s\"." } }
        if (o.has("priority") && !o.isNull("priority")) priority = priorityOf(o.get("priority"))
        str(o, "repeat", "recurrence", "repeats")?.let { s ->
            val p = parser.parse("x $s")
            if (p.recurrence == null) problems += "\"$title\": could not read the repeat \"$s\"."
            else {
                rule = p.recurrence
                if (date == null) date = p.date
                if (minutes == null) minutes = p.time?.let { it.hour * 60 + it.minute }
            }
        }
        durationOf(o)?.let { duration = it }
        remindersOf(o)?.let { reminders = it }

        val event = o.optBoolean("event", false) || o.optBoolean("isEvent", false)
        val done = !event && (o.optBoolean("done", false) || o.optBoolean("completed", false))
        if (event && date == null) date = today
        val finalReminders = reminders ?: if (date != null && defaultReminder >= 0) listOf(defaultReminder) else emptyList()
        val now = System.currentTimeMillis()
        val task = Task(
            title = title,
            notes = notes,
            dueDate = date?.toEpochDay(),
            dueTime = minutes,
            priority = priority.coerceIn(0, 3),
            completed = done,
            completedAt = if (done) now else null,
            createdAt = now,
            reminders = finalReminders.distinct().joinToString(","),
            recurrence = rule?.let { RecurrenceJson.toJson(it) },
            durationMin = duration ?: if (event && minutes != null) 60 else null,
            isEvent = event,
        )
        val subs = ArrayList<SubDraft>()
        o.optJSONArray("subtasks")?.let { a ->
            for (i in 0 until a.length()) {
                val v = a.opt(i)
                if (v is String && v.isNotBlank()) subs += SubDraft(null, v.trim())
                else if (v is JSONObject) str(v, "title", "name")?.let { subs += SubDraft(null, it, v.optBoolean("done", false)) }
            }
        }
        val project = if (event) null else str(o, "project", "list", "folder")
        return Item(task, project, subs)
    }

    // ---- fields ----

    /** a non-blank string for the first of [names] that is there; numbers and booleans count as text too */
    private fun str(o: JSONObject, vararg names: String): String? {
        for (n in names) {
            if (!o.has(n) || o.isNull(n)) continue
            val v: Any = o.opt(n) ?: continue
            if (v is JSONObject || v is JSONArray) continue
            val s = v.toString().trim()
            if (s.isNotEmpty()) return s
        }
        return null
    }

    private fun dateOf(s: String, parser: TaskParser): LocalDate? {
        runCatching { return LocalDate.parse(s.take(10)) }
        Regex("^(\\d{4})[/.](\\d{1,2})[/.](\\d{1,2})$").find(s)?.let { m ->
            runCatching { return LocalDate.of(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3].toInt()) }
        }
        return parser.parse("x $s").date
    }

    private fun minutesOf(s: String, parser: TaskParser): Int? {
        val t = s.trim().lowercase()
        Regex("^(\\d{1,2}):(\\d{2})(?::\\d{2})?\\s*([ap])?\\.?m?\\.?$").find(t)?.let { m ->
            var h = m.groupValues[1].toInt()
            val min = m.groupValues[2].toInt()
            val ap = m.groupValues[3]
            if (ap == "p" && h < 12) h += 12
            if (ap == "a" && h == 12) h = 0
            if (h in 0..23 && min in 0..59) return h * 60 + min
        }
        Regex("^(\\d{1,2})\\s*([ap])\\.?m\\.?$").find(t)?.let { m ->
            var h = m.groupValues[1].toInt()
            if (m.groupValues[2] == "p" && h < 12) h += 12
            if (m.groupValues[2] == "a" && h == 12) h = 0
            if (h in 0..23) return h * 60
        }
        return parser.parse("x at $s").time?.let { it.hour * 60 + it.minute }
    }

    private fun priorityOf(v: Any): Int {
        if (v is Number) return v.toInt().coerceIn(0, 3)
        return when (v.toString().trim().lowercase()) {
            "0", "none", "no", "normal", "" -> 0
            "1", "low", "l", "p3" -> 1
            "2", "medium", "med", "mid", "m", "p2" -> 2
            "3", "high", "h", "urgent", "important", "critical", "p1" -> 3
            else -> 0
        }
    }

    private fun durationOf(o: JSONObject): Int? {
        for (n in listOf("durationMin", "duration", "minutes", "length")) {
            if (!o.has(n) || o.isNull(n)) continue
            val v = o.opt(n)
            val m = when (v) { is Number -> v.toInt(); is String -> v.trim().toIntOrNull(); else -> null }
            if (m != null && m in 1..(24 * 60)) return m
        }
        return null
    }

    /** null = not mentioned (the default reminder applies); an empty list = none */
    private fun remindersOf(o: JSONObject): List<Int>? {
        val name = listOf("reminders", "reminder").firstOrNull { o.has(it) } ?: return null
        if (o.isNull(name)) return emptyList()
        val v = o.get(name)
        val out = ArrayList<Int>()
        fun add(x: Any?) {
            val m = when (x) { is Number -> x.toInt(); is String -> x.trim().toIntOrNull(); else -> null }
            if (m != null && m in 0..(60 * 24 * 60)) out += m
        }
        when (v) {
            is JSONArray -> for (i in 0 until v.length()) add(v.opt(i))
            is String -> v.split(',', ';', ' ').filter { it.isNotBlank() }.forEach { add(it) }
            else -> add(v)
        }
        return out.distinct()
    }

    private fun colorOf(s: String): Int? {
        val h = s.trim().removePrefix("#")
        val v = h.toLongOrNull(16) ?: return null
        return when (h.length) {
            6 -> (0xFF000000L or v).toInt()
            8 -> v.toInt()
            else -> null
        }
    }

    fun key(name: String): String = name.lowercase().replace(Regex("[^\\p{L}\\p{N}]"), "")

    /** the JSON inside the text: the whole text, or what sits between the outer braces or brackets (code fences and chatter fall away) */
    private fun extract(text: String): Any? {
        val t = text.trim().removePrefix("﻿")
        val cands = ArrayList<String>()
        cands += t
        val a = t.indexOf('{')
        val b = t.lastIndexOf('}')
        if (a >= 0 && b > a) cands += t.substring(a, b + 1)
        val c = t.indexOf('[')
        val d = t.lastIndexOf(']')
        if (c >= 0 && d > c) cands += t.substring(c, d + 1)
        for (s in cands) {
            try {
                val v = JSONTokener(s).nextValue()
                if (v is JSONObject || v is JSONArray) return v
            } catch (e: Exception) {
            }
        }
        return null
    }
}
