package com.bobby.cadence.data

/**
 * What is new, in plain words, shown once on the first open after an update.
 *
 * To add a release: put a new [Entry] at the TOP of [all], with the same number as the tag you push (tag v4.5.0 -> "4.5.0").
 * Write for people, not for developers: what they can do now, in a sentence each.
 */
object ReleaseNotes {
    class Entry(val version: String, val title: String, val points: List<String>)

    val all: List<Entry> = listOf(
        Entry(
            "4.5.0", "Habits, themes, a new Focus timer and more",
            listOf(
                "New Habits page. Tick things off each day or count them (like glasses of water), see your streak, and get a reminder if you want one.",
                "Focus has a new Pomodoro timer: a glass sphere that fills with water as your session goes by. The Open timer keeps its ring.",
                "The bottom bar is calmer: pages show just an icon, and the page you are on opens up to show its name.",
                "Calendar: touch and hold a task or event in the day list, then drag it onto a date in the calendar to move it. Events in your phone calendar move too.",
                "Widgets have more options: text size, how many tasks, order, priority colours and the add button.",
                "Pick a look: AMOLED black, Dark, Graphite, Light, Midnight or Mocha. Settings, Appearance.",
                "Hide the pages you do not use. Settings, Pages takes Calendar and Focus out of the bottom bar.",
                "The Today widget now shows only what is due today or late. It no longer adds the next repeating task.",
                "Widgets update the moment you add, finish or delete a task, and roll over to the new day at midnight.",
                "Dictation now happens inside Cadence, with no Google pop-up. You can pick another speech engine in Settings, Tasks.",
                "New tasks can be saved to your phone calendar automatically. Settings, Calendar.",
                "Urgent tasks can wake the screen like an alarm. Settings, Reminders.",
            ),
        ),
    )

    private fun parts(v: String): List<Int> = v.trim().removePrefix("v").split('.').map { it.takeWhile { c -> c.isDigit() }.toIntOrNull() ?: 0 }

    /** > 0 when [a] is the newer version. */
    fun compare(a: String, b: String): Int {
        val x = parts(a)
        val y = parts(b)
        for (i in 0 until maxOf(x.size, y.size)) {
            val d = x.getOrElse(i) { 0 } - y.getOrElse(i) { 0 }
            if (d != 0) return d
        }
        return 0
    }

    /** True for a real release number like 4.5.0; a build named "dev" has no notes. */
    fun isRelease(v: String): Boolean = v.trim().removePrefix("v").firstOrNull()?.isDigit() == true

    /** The notes to show now: releases newer than the last one seen, up to the installed one, newest first (at most three). */
    fun unseen(lastSeen: String, installed: String): List<Entry> {
        if (!isRelease(installed)) return emptyList()
        return all.filter { compare(it.version, lastSeen) > 0 && compare(it.version, installed) <= 0 }
            .sortedWith { a, b -> compare(b.version, a.version) }
            .take(3)
    }
}
