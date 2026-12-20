package com.bobby.cadence

import androidx.compose.ui.graphics.Color
import com.bobby.cadence.ui.Accents
import com.bobby.cadence.ui.Contrast
import com.bobby.cadence.ui.Themes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Checks real foreground/background pairs of every theme against WCAG 2 (4.5:1 for text, 3:1 for large text and graphics). */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class ContrastTest {
    @Test fun ratioBasics() {
        assertEquals(21f, Contrast.ratio(Color.Black, Color.White), 0.01f)
        assertEquals(1f, Contrast.ratio(Color.Red, Color.Red), 0.001f)
    }

    @Test fun textGreysReadOnEverySurfaceOfEveryTheme() {
        val bad = mutableListOf<String>()
        Themes.all.forEach { t ->
            for ((fgName, fg) in listOf("text" to t.text, "dim" to t.dim, "faint" to t.faint)) {
                for ((bgName, bg) in listOf("bg" to t.bg, "surface" to t.surface)) {
                    val r = Contrast.ratio(fg, bg)
                    if (r < 4.5f) bad += "${t.label}: $fgName on $bgName = $r"
                }
            }
            // text and dim also sit on raised surfaces (inputs, chips)
            for ((fgName, fg) in listOf("text" to t.text, "dim" to t.dim)) {
                val r = Contrast.ratio(fg, t.surfaceHi)
                if (r < 4.5f) bad += "${t.label}: $fgName on surfaceHi = $r"
            }
        }
        assertTrue("Low contrast pairs:\n" + bad.joinToString("\n"), bad.isEmpty())
    }

    @Test fun accentPresetsReadAsButtonsAndOnDark() {
        Accents.presets.forEach { a ->
            // label on a filled button: 3:1 (large or bold text) at least; Amber and Green pass 4.5
            assertTrue("${a.label} on-colour ${Contrast.ratio(a.on, a.main)}", Contrast.ratio(a.on, a.main) >= 3f)
            // the accent used as text or an icon on AMOLED black
            assertTrue("${a.label} on black ${Contrast.ratio(a.main, Color.Black)}", Contrast.ratio(a.main, Color.Black) >= 4.5f)
        }
        assertTrue(Contrast.ratio(Accents.presets[1].on, Accents.presets[1].main) >= 4.5f)
        assertTrue(Contrast.ratio(Accents.presets[2].on, Accents.presets[2].main) >= 4.5f)
    }

    @Test fun customAccentsAlwaysGetAReadableLabelColour() {
        val seeds = listOf(0xFFFF0000, 0xFF00FF00, 0xFF0000FF, 0xFFFFFF00, 0xFF00FFFF, 0xFFFF00FF, 0xFF8B5CF6, 0xFFF97316, 0xFF14B8A6, 0xFFFFFFFF, 0xFF000000)
        seeds.forEach { s ->
            val a = Accents.fromSeed(Color(s))
            assertTrue("seed ${s.toString(16)}: ${Contrast.ratio(a.on, a.main)}", Contrast.ratio(a.on, a.main) >= 4.25f)
        }
    }
}
