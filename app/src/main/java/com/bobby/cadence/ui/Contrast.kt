package com.bobby.cadence.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

/** WCAG 2 contrast ratio between two opaque colours: 1 (identical) to 21 (black on white). */
object Contrast {
    fun ratio(a: Color, b: Color): Float {
        val la = a.luminance()
        val lb = b.luminance()
        val hi = maxOf(la, lb)
        val lo = minOf(la, lb)
        return (hi + 0.05f) / (lo + 0.05f)
    }

    /** Whichever of near-black and white reads better on [bg]. */
    fun readableOn(bg: Color): Color {
        val dark = Color(0xFF0B0B0B)
        return if (ratio(dark, bg) >= ratio(Color.White, bg)) dark else Color.White
    }
}
