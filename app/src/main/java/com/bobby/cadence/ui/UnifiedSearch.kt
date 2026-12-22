package com.bobby.cadence.ui

import com.bobby.cadence.data.FocusSession
import com.bobby.cadence.data.Habit
import com.bobby.cadence.data.Project

/** One search box, every kind of thing: besides tasks, a query also finds habits, projects and focus sessions (their tag, task or note). */
object UnifiedSearch {
    enum class Kind { HABIT, PROJECT, FOCUS }

    data class Hit(val kind: Kind, val id: Long, val uuid: String, val title: String, val detail: String)

    fun find(
        query: String,
        habits: List<Habit>,
        projects: List<Project>,
        sessions: List<FocusSession>,
        perKind: Int = 3,
    ): List<Hit> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val out = ArrayList<Hit>()
        habits.filter { FuzzySearch.matches(q, it.name) }.take(perKind)
            .forEach { out += Hit(Kind.HABIT, it.id, "", it.name, "Habit") }
        projects.filter { !it.archived && FuzzySearch.matches(q, it.name) }.take(perKind)
            .forEach { out += Hit(Kind.PROJECT, it.id, it.uuid, it.name, "Project") }
        sessions.filter { FuzzySearch.matches(q, it.taskTitle) || FuzzySearch.matches(q, it.tag) || FuzzySearch.matches(q, it.note) }.take(perKind)
            .forEach {
                val mins = (it.seconds / 60).coerceAtLeast(1)
                val what = it.taskTitle.ifBlank { it.tag.ifBlank { "Focus" } }
                out += Hit(Kind.FOCUS, it.id, "", what, "Focus, $mins min" + if (it.note.isNotBlank()) ": " + it.note.take(40) else "")
            }
        return out
    }
}
