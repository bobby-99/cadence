package com.bobby.cadence

import com.bobby.cadence.data.FocusSession
import com.bobby.cadence.data.Habit
import com.bobby.cadence.data.Project
import com.bobby.cadence.ui.UnifiedSearch
import com.bobby.cadence.ui.UnifiedSearch.Kind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UnifiedSearchTest {
    private val habits = listOf(Habit(id = 1, name = "Read 20 pages"), Habit(id = 2, name = "Drink water"))
    private val projects = listOf(Project(id = 1, uuid = "p1", name = "AWS course", color = 0), Project(id = 2, uuid = "p2", name = "Old thing", color = 0, archived = true))
    private val sessions = listOf(
        FocusSession(id = 1, startedAt = 1, seconds = 1500, tag = "Study", taskTitle = "AWS lab", note = "finished the IAM part"),
        FocusSession(id = 2, startedAt = 2, seconds = 600, tag = "Reading"),
    )

    @Test fun findsHabitsProjectsAndSessionsAcrossKinds() {
        val hits = UnifiedSearch.find("aws", habits, projects, sessions)
        assertEquals(listOf(Kind.PROJECT, Kind.FOCUS), hits.map { it.kind })
        assertEquals("p1", hits.first().uuid)
    }

    @Test fun forgivesTyposAndSkipsArchivedProjects() {
        assertEquals(listOf(Kind.HABIT), UnifiedSearch.find("watr", habits, projects, sessions).map { it.kind }.filter { it == Kind.HABIT })
        assertTrue(UnifiedSearch.find("old thing", habits, projects, sessions).none { it.kind == Kind.PROJECT })
    }

    @Test fun searchesTheNoteOfAFocusSession() {
        val hits = UnifiedSearch.find("IAM", habits, projects, sessions)
        assertEquals(1, hits.size)
        assertTrue(hits.first().detail.contains("IAM"))
    }

    @Test fun anEmptyQueryFindsNothing() {
        assertTrue(UnifiedSearch.find("  ", habits, projects, sessions).isEmpty())
    }
}
