package com.bobby.cadence

import com.bobby.cadence.data.Project
import com.bobby.cadence.data.SyncDoc
import com.bobby.cadence.data.SyncMerge
import com.bobby.cadence.data.SyncProject
import com.bobby.cadence.data.SyncSubtask
import com.bobby.cadence.ui.extractProject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ProjectsTest {
    private val work = Project(id = 1, uuid = "w", name = "Side Work", color = 0)
    private val old = Project(id = 2, uuid = "o", name = "Old", color = 0, archived = true)

    @Test fun tagMatchesIgnoringCaseAndSpaces() {
        val text = "call mom #sidework tomorrow"
        val (clean, p) = extractProject(text, listOf(work))
        assertEquals("w", p?.uuid)
        assertEquals(text.length, clean.length)
        assertEquals(false, '#' in clean)
    }

    @Test fun unknownOrArchivedTagIsLeftAlone() {
        assertNull(extractProject("buy milk #nothing", listOf(work)).second)
        assertEquals("x #old", extractProject("x #old", listOf(old)).first)
    }

    @Test fun projectsAndSubtasksMergeLatestWins() {
        val a = SyncDoc(emptyMap(), emptyMap(), mapOf("p" to SyncProject("p", "A", 1, false, 1, 100)), mapOf("s" to SyncSubtask("s", "t", "x", false, 0, 100)))
        val b = SyncDoc(emptyMap(), emptyMap(), mapOf("p" to SyncProject("p", "B", 1, true, 1, 200)), mapOf("s" to SyncSubtask("s", "t", "x", true, 0, 50)))
        val m = SyncMerge.merge(a, b, 1_000L)
        assertEquals("B", m.projects["p"]?.name)
        assertEquals(true, m.projects["p"]?.archived)
        assertEquals(false, m.subtasks["s"]?.done)
        assertEquals(m, SyncMerge.merge(b, a, 1_000L))
    }

    @Test fun deletedProjectStaysDeleted() {
        val a = SyncDoc(emptyMap(), emptyMap(), mapOf("p" to SyncProject("p", "A", 1, false, 1, 100)))
        val b = SyncDoc(emptyMap(), mapOf("p" to 500L))
        val m = SyncMerge.merge(a, b, 1_000L)
        assertEquals(emptyMap<String, SyncProject>(), m.projects)
        assertEquals(500L, m.deleted["p"])
    }
}
