package com.bobby.cadence

import com.bobby.cadence.nlp.SpokenCorrections
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpokenCorrectionsTest {
    private fun t(s: String) = SpokenCorrections.apply(s).text

    @Test fun plainTextIsUntouched() {
        assertEquals("buy milk tomorrow at 5pm", t("buy milk tomorrow at 5pm"))
        assertFalse(SpokenCorrections.apply("buy milk").finished)
    }

    @Test fun scratchThatDropsTheLastItem() {
        assertEquals("", t("call Sam scratch that"))
        assertEquals("buy milk", t("buy milk and call Sam scratch that"))
        assertEquals("buy milk. Pay rent", t("buy milk. call Sam. scratch that. Pay rent"))
    }

    @Test fun dontForgetIsNotACancel() {
        assertEquals("don't forget that call", t("don't forget that call"))
    }

    @Test fun actuallyReplacesTheDate() {
        assertEquals("meeting Friday", t("meeting tomorrow actually Friday"))
    }

    @Test fun actuallyReplacesTheTimeOnly() {
        val r = t("meeting tomorrow at 5pm, actually 6pm")
        assertFalse(r, "5pm" in r)
        assertTrue(r, "6pm" in r && "tomorrow" in r)
    }

    @Test fun actuallyWithoutAWhenReplacesTheItem() {
        assertEquals("buy eggs", t("buy milk actually buy eggs"))
    }

    @Test fun thatsAllEndsDictation() {
        val r = SpokenCorrections.apply("buy milk tomorrow. That's all")
        assertEquals("buy milk tomorrow", r.text)
        assertTrue(r.finished)
    }
}
