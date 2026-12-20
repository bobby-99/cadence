package com.bobby.cadence.alarm

import com.bobby.cadence.data.AppSettings

/** Quiet hours: a window of the day, possibly across midnight, in which reminders make no sound. */
object QuietHours {
    /** [startMin] and [endMin] are minutes after midnight; a start after the end means the window crosses midnight. */
    fun isQuiet(startMin: Int, endMin: Int, nowMin: Int): Boolean = when {
        startMin == endMin -> false
        startMin < endMin -> nowMin in startMin until endMin
        else -> nowMin >= startMin || nowMin < endMin
    }

    /** True while the temporary mute is on. It silences everything, High priority included. */
    fun muted(s: AppSettings, nowMs: Long): Boolean = s.muteUntil > nowMs

    fun applies(s: AppSettings, priority: Int, nowMin: Int, nowMs: Long = System.currentTimeMillis()): Boolean =
        muted(s, nowMs) || s.quietHours && isQuiet(s.quietStartMin, s.quietEndMin, nowMin) && !(s.quietAllowHigh && priority >= 3)
}
