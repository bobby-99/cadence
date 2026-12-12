package com.bobby.cadence.data

/** The colours a focus tag can have. Used by the Focus page and by the Focus widget's chart. */
object TagColors {
    val ARGB: IntArray = intArrayOf(
        0xFF4C8DFF.toInt(), // blue
        0xFF3DDC84.toInt(), // green
        0xFFFF9F43.toInt(), // orange
        0xFFE86AA6.toInt(), // pink
        0xFFA66CFF.toInt(), // purple
        0xFF2EC4D6.toInt(), // teal
        0xFFFFD166.toInt(), // yellow
        0xFFFF6B6B.toInt(), // red
    )

    fun argb(index: Int): Int = ARGB[index.coerceIn(0, ARGB.size - 1)]
}
