package com.bobby.cadence

import com.bobby.cadence.alarm.QuietHours
import com.bobby.cadence.data.AppSettings
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MuteTest {
    @Test fun mutedUntilFutureSilencesEvenHigh() {
        val s = AppSettings(muteUntil = 10_000L, quietAllowHigh = true)
        assertTrue(QuietHours.applies(s, priority = 3, nowMin = 12 * 60, nowMs = 5_000L))
    }
    @Test fun expiredMuteDoesNothing() {
        val s = AppSettings(muteUntil = 10_000L)
        assertFalse(QuietHours.applies(s, priority = 0, nowMin = 12 * 60, nowMs = 10_000L))
        assertFalse(QuietHours.muted(s, 20_000L))
    }
}
