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
            "4.7.0", "A calmer full-screen Focus, real sounds, tag colours, faster widgets",
            listOf(
                "Focus now fills the whole screen, status bar included, while a round runs. Swipe from the edge to peek at the bars.",
                "The running timer is centred and restful, on a picture of your own if you like. Choose a glass sphere or a clock face in the Focus settings.",
                "Ambient sounds are now real recordings (rain, waves, fire, brown noise, a ticking clock) and they loop without a gap. You can still add your own tracks.",
                "A chime when a focus round or break ends, and your own sound for task and habit reminders. Your phone's ringtone stays the default.",
                "Every focus tag has a colour. They show in the Focus widget's seven day chart.",
                "Widgets change faster: when a task changes, only the small header and the list are updated, not the whole widget.",
            ),
        ),
        Entry(
            "4.6.0", "Focus sounds, a Focus widget, hourly habit reminders",
            listOf(
                "Focus sounds: rain, brown noise, fire and a ticking clock are built in, and you can add your own tracks from your phone. Tap the speaker on the Focus page. Sound plays while a round runs.",
                "Each focus tag can have its own length, like Work 2 hours and Reading 45 minutes. Focus, the tune button, tap a tag's time.",
                "New Focus widget with today's focus time, your top tag, the week and month, your streak, a seven day chart and a start button. There is also a Focus tile for Quick Settings.",
                "While a focus round runs, the page now fills the whole screen. Pause to bring the bar back. You can switch this off in the Focus settings.",
                "Habit reminders can repeat through the day, like water every 2 hours from 8 am to 8 pm. They stop once the habit is done.",
                "The Today widget can show your habits under the tasks. Customize widget, Show habits.",
                "Voice input: if a speech engine you picked cannot be used by other apps, Cadence says why and uses the phone default instead.",
            ),
        ),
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
