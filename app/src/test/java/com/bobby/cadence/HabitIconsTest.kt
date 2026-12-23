package com.bobby.cadence

import com.bobby.cadence.ui.HabitIcons
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HabitIconsTest {
    @Test fun waterSuggestsDrop() = assertEquals("ic:water_drop", HabitIcons.suggest("Drink water").first())
    @Test fun runSuggestsRunner() = assertTrue(HabitIcons.suggest("Morning run").contains("ic:directions_run"))
    @Test fun blankAndUnknownAreEmpty() {
        assertTrue(HabitIcons.suggest("").isEmpty())
        assertTrue(HabitIcons.suggest("xyzzy").isEmpty())
    }
    @Test fun noDuplicatesAndCapped() {
        val r = HabitIcons.suggest("read book yoga water run walk gym", 3)
        assertEquals(3, r.size)
        assertEquals(r.distinct(), r)
    }
}
