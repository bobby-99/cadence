package com.bobby.cadence

import com.bobby.cadence.data.FocusSession
import com.bobby.cadence.ui.FocusStats
import java.time.LocalDateTime
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FocusStatsTest {
    private val zone = ZoneId.of("UTC")
    private fun s(hour: Int, sec: Int, planned: Int = 0) =
        FocusSession(startedAt = LocalDateTime.of(2026, 11, 8, hour, 0).atZone(zone).toInstant().toEpochMilli(), seconds = sec, plannedSeconds = planned)

    @Test fun partsOfDay() {
        assertEquals(FocusStats.Part.MORNING, FocusStats.partOf(5))
        assertEquals(FocusStats.Part.AFTERNOON, FocusStats.partOf(12))
        assertEquals(FocusStats.Part.EVENING, FocusStats.partOf(17))
        assertEquals(FocusStats.Part.NIGHT, FocusStats.partOf(22))
        assertEquals(FocusStats.Part.NIGHT, FocusStats.partOf(3))
    }
    @Test fun sumsPerPart() {
        val m = FocusStats.byPartOfDay(listOf(s(9, 600), s(10, 300), s(23, 100)), zone)
        assertEquals(900, m[FocusStats.Part.MORNING])
        assertEquals(100, m[FocusStats.Part.NIGHT])
        assertEquals(0, m[FocusStats.Part.EVENING])
    }
    @Test fun averageHandlesEmpty() {
        assertEquals(0, FocusStats.averageSessionSec(emptyList()))
        assertEquals(450, FocusStats.averageSessionSec(listOf(s(9, 600), s(9, 300))))
    }
    @Test fun plannedVsActualOnlyPlanned() {
        assertNull(FocusStats.plannedVsActual(listOf(s(9, 600))))
        assertEquals(3000 to 2400, FocusStats.plannedVsActual(listOf(s(9, 1500, 1500), s(9, 900, 1500), s(9, 5000))))
    }
}
