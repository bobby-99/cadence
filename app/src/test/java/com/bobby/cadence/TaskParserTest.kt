package com.bobby.cadence

import com.bobby.cadence.nlp.TaskParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

/** The parser is plain Kotlin, so it is tested on the JVM. Add a case here with every change to it. */
class TaskParserTest {
    // a fixed "now" keeps the tests stable: Sunday 8 November 2026, 10:00
    private val parser = TaskParser { LocalDateTime.of(2026, 11, 8, 10, 0) }

    @Test
    fun tomorrowAtSixPm() {
        val p = parser.parse("Call mom tomorrow 6pm")
        assertEquals(LocalDate.of(2026, 11, 9), p.date)
        assertEquals(LocalTime.of(18, 0), p.time)
    }

    @Test
    fun durationInMinutes() {
        assertEquals(45, parser.parse("Study for 45 min tomorrow 6pm").durationMin)
        assertEquals(30, parser.parse("Run for 30m at 6am").durationMin)
    }

    @Test
    fun durationInHours() {
        assertEquals(120, parser.parse("Deep work for 2 hours").durationMin)
    }

    @Test
    fun repeatEndingIsNotADuration() {
        val p = parser.parse("Pills daily for 2 weeks")
        assertNull(p.durationMin)
        assertNotNull(p.recurrence)
    }

    @Test
    fun dotAsColonInTimes() {
        assertEquals(LocalTime.of(21, 45), parser.parse("Gym tomorrow 21.45").time)
        assertEquals(LocalTime.of(8, 30), parser.parse("Call mom tomorrow at 8.30").time)
        assertEquals(LocalTime.of(8, 30), parser.parse("Call mom tmrw 8.30").time)
        assertEquals(LocalTime.of(17, 30), parser.parse("Call mom at 5.30").time)
        assertEquals(LocalTime.of(17, 30), parser.parse("Call mom at 5.30 pm").time)
    }

    @Test
    fun dotNumbersThatAreNotTimes() {
        assertNull(parser.parse("Buy rice 2.50 kg").time)
        assertNull(parser.parse("Pay 3.50 for tea").time)
        assertNull(parser.parse("Update to v1.20").time)
        assertNull(parser.parse("Meet on 12.05.2026").time)
        assertNull(parser.parse("Call mom at 25.30").time)
        assertNull(parser.parse("Call mom at 8.75").time)
    }
    @Test
    fun timesWithoutColon() {
        assertEquals(LocalTime.of(16, 40), parser.parse("Call mom 440pm").time)
        assertEquals(LocalTime.of(9, 30), parser.parse("Gym tomorrow 930am").time)
        assertEquals(LocalTime.of(16, 10), parser.parse("Call mom at 410pm").time)
        assertEquals(LocalTime.of(12, 30), parser.parse("Lunch 1230pm").time)
        assertEquals(LocalTime.of(16, 40), parser.parse("Call mom 4 40 pm").time)
        assertEquals(LocalTime.of(16, 40), parser.parse("Call mom 4.40pm").time)
        assertEquals("Call mom", parser.parse("Call mom 440pm").title)
    }

    @Test
    fun colonlessNumbersThatAreNotTimes() {
        assertNull(parser.parse("Pay 1230 rupees").time)
        assertNull(parser.parse("Buy 2 10 pack").time)
        assertNull(parser.parse("Room 440 meeting notes").time)
    }

    @Test
    fun dayGluedToTime() {
        val a = parser.parse("Call mom today9pm")
        assertEquals(LocalDate.of(2026, 11, 8), a.date)
        assertEquals(LocalTime.of(21, 0), a.time)
        assertEquals("Call mom", a.title)
        val b = parser.parse("Gym mon930am")
        assertEquals(LocalDate.of(2026, 11, 9), b.date)
        assertEquals(LocalTime.of(9, 30), b.time)
        val c = parser.parse("Gym tue410pm")
        assertEquals(LocalDate.of(2026, 11, 10), c.date)
        assertEquals(LocalTime.of(16, 10), c.time)
        assertEquals(LocalTime.of(18, 0), parser.parse("Gym tomorrow6pm").time)
    }

    @Test
    fun relativePhrases() {
        assertEquals(LocalDate.of(2026, 11, 22), parser.parse("Review after 2 weeks").date)
        assertEquals(LocalDate.of(2027, 1, 8), parser.parse("Renew in two months").date)
        assertEquals(LocalDate.of(2026, 12, 8), parser.parse("Pay rent in a month").date)
        assertEquals(LocalDate.of(2026, 11, 15), parser.parse("Follow up after one week").date)
        assertEquals(LocalDate.of(2026, 11, 20), parser.parse("Call in 12 days").date)
        assertEquals(LocalDate.of(2027, 11, 8), parser.parse("Renew after twelve months").date)
    }

    @Test
    fun atBareIsTwentyFourHour() {
        assertEquals(LocalTime.of(18, 0), parser.parse("Install the app today at 18").time)
        assertEquals(LocalTime.of(22, 0), parser.parse("Workout today at 22").time)
    }

    @Test
    fun andSplitsTasksThatHaveTheirOwnTime() {
        val items = parser.splitMulti("Install the gym app today at 18 and workout today at 22")
        assertEquals(2, items.size)
        assertEquals("Install the gym app today at 18", items[0].text)
        assertEquals("workout today at 22", items[1].text)
        assertEquals(LocalTime.of(22, 0), parser.parse(items[1].text).time)
    }

    @Test
    fun reminderNamesTheFirstTask() {
        val items = parser.splitMulti("Watch the match at 22 and read at 23 Remind me 10 minutes before the first task.")
        assertEquals(2, items.size)
        assertEquals("Watch the match at 22", items[0].text)
        assertEquals("read at 23", items[1].text)
        assertEquals(listOf(10), items[0].reminders)
        assertNull(items[1].reminders)
    }

    @Test
    fun reminderNamesBothTasks() {
        val items = parser.splitMulti("Watch the match at 22 and read at 23. Remind me 15 min before both.")
        assertEquals(2, items.size)
        assertEquals(listOf(15), items[0].reminders)
        assertEquals(listOf(15), items[1].reminders)
        val second = parser.splitMulti("Watch the match at 22 and read at 23, 5 minutes before the second one")
        assertNull(second[0].reminders)
        assertEquals(listOf(5), second[1].reminders)
    }

    @Test
    fun andKeepsOneTaskWhenItIsNotTwo() {
        assertEquals(0, parser.splitMulti("Buy milk and eggs tomorrow at 5pm").size)
        assertEquals(0, parser.splitMulti("Gym every monday and friday at 6pm").size)
        assertEquals(0, parser.splitMulti("Meet the team at 5pm and 6pm").size)
    }
}
