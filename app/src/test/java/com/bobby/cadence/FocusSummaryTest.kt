package com.bobby.cadence

import com.bobby.cadence.data.FocusSession
import com.bobby.cadence.ui.FocusSummary
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FocusSummaryTest {
    private val zone = ZoneId.of("UTC")
    private val base = 1_800_000_000_000L
    private fun s(id: Long, at: Long, sec: Int, planned: Int = 1500, mode: Int = 0, tag: String = "", task: String = "") =
        FocusSession(id = id, startedAt = at, seconds = sec, plannedSeconds = planned, mode = mode, tag = tag, taskTitle = task)

    @Test fun freshSessionShowsWithDayTotal() {
        val a = s(1, base, 1500)
        val b = s(2, base + 1_600_000L, 900)
        val r = FocusSummary.last(listOf(a, b), nowMs = base + 1_600_000L + 900_000L + 60_000L, goalMin = 120, zone = zone)!!
        assertEquals(2L, r.session.id)
        assertEquals(2400, r.todaySec)
    }
    @Test fun oldSessionHidden() {
        assertNull(FocusSummary.last(listOf(s(1, base, 600)), nowMs = base + 600_000L + FocusSummary.FRESH_MS + 1, goalMin = 0, zone = zone))
    }
    @Test fun emptyIsNull() = assertNull(FocusSummary.last(emptyList(), base, 0, zone))
    @Test fun recentDedupesAndCaps() {
        val l = listOf(
            s(1, base + 4, 100, tag = "Study"), s(2, base + 3, 100, tag = "Study"),
            s(3, base + 2, 100, tag = "Read", planned = 600), s(4, base + 1, 100, mode = 1, planned = 0), s(5, base, 100, tag = "Old"),
        )
        val r = FocusSummary.recent(l, 3)
        assertEquals(3, r.size)
        assertEquals("Study", r[0].tag)
        assertEquals(10, r[1].minutes)
        assertEquals(null, r[2].minutes)
    }
    @Test fun labels() {
        assertEquals("Pomodoro \u00B7 Study \u00B7 25m", FocusSummary.label(FocusSummary.Preset(0, "Study", 0, "", 25)))
        assertEquals("Open", FocusSummary.label(FocusSummary.Preset(1, "", 0, "", null)))
    }
}
