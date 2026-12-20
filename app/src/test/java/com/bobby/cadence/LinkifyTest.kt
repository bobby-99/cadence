package com.bobby.cadence

import com.bobby.cadence.ui.Linkify
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LinkifyTest {
    @Test fun findsUrlWithoutTrailingPunctuation() {
        val t = "See https://example.com/a?b=1, then call"
        val r = Linkify.find(t)
        assertEquals(1, r.size)
        assertEquals("https://example.com/a?b=1", t.substring(r[0].start, r[0].end))
    }
    @Test fun findsEmailAndPhone() {
        val r = Linkify.find("Mail bob@site.org or call +91 98765 43210 today")
        assertEquals(listOf("mailto:bob@site.org", "tel:+919876543210"), r.map { it.uri })
    }
    @Test fun shortNumbersAndDatesAreNotPhones() {
        assertTrue(Linkify.find("Room 204, 12/05/2026, pay 1500").isEmpty())
    }
    @Test fun urlDigitsAreNotAlsoPhones() {
        assertEquals(1, Linkify.find("https://x.com/12345678901").size)
    }
    @Test fun plainTextHasNone() = assertTrue(Linkify.find("buy milk").isEmpty())
}
