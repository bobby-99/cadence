package com.bobby.cadence

import com.bobby.cadence.data.AppSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FocusTagMinutesTest {
    @Test fun aTagWithoutALengthUsesTheDefault() {
        val s = AppSettings(focusMin = 25)
        assertNull(s.tagMin("Work"))
        assertEquals(25, s.focusMinFor("Work"))
        assertEquals(25, s.focusMinFor(""))
    }

    @Test fun setChangeAndClearALength() {
        var s = AppSettings(focusMin = 25).withTagMin("Work", 120).withTagMin("Reading", 45)
        assertEquals(120, s.focusMinFor("Work"))
        assertEquals(45, s.focusMinFor("Reading"))
        s = s.withTagMin("Work", 90)
        assertEquals(90, s.focusMinFor("Work"))
        assertEquals(45, s.focusMinFor("Reading"))
        s = s.withTagMin("Work", null)
        assertEquals(25, s.focusMinFor("Work"))
        assertEquals(45, s.focusMinFor("Reading"))
    }

    @Test fun aTagNameThatEndsLikeAnotherIsNotConfused() {
        val s = AppSettings(focusMin = 25).withTagMin("Deep Work", 100)
        assertEquals(25, s.focusMinFor("Work"))
        assertEquals(100, s.focusMinFor("Deep Work"))
    }
}
