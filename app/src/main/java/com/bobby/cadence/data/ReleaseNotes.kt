package com.bobby.cadence.data

/**
 * What is new, in plain words, shown once on the first open after an update.
 *
 * To add a release: put a new [Entry] at the TOP of [all], with the same number as the tag you push (tag v4.5.0 -> "4.5.0").
 * Write for people, not for developers: what they can do now, in a sentence each.
 */
object ReleaseNotes {
    class Entry(val version: String, val title: String, val new: List<String>, val fixes: List<String> = emptyList(), val sizeNote: String = "")

    val all: List<Entry> = listOf(
        Entry(
            "4.9.0", "Habits, the Loop way",
            new = listOf(
                "Habits are redone in the manner of Loop Habit Tracker: every habit has a colour and icon, the last days sit in columns you tap, and each habit has a page with score, history, calendar, best streaks and frequency.",
                "New habit starts with Yes or No, or Measurable, then a question, schedule, reminder and notes. 83 new icons.",
                "Settings is one gear on every page and returns you to where you were. Focus settings are their own page, Habits has settings, and you can drag pages into your own order.",
                "Search on Home also finds habits, projects and focus sessions.",
                "New installs get a short tour of each page. Cadence is now free software under the GNU GPL v3.",
            ),
            fixes = listOf(
                "On Samsung phones the live notification keeps a gap between the title and the countdown.",
                "Swiping between pages no longer happens inside a habit or a running focus timer.",
            ),
        ),
        Entry(
            "4.8.0", "Tidier tasks, calmer focus",
            new = listOf(
                "Touch and hold a task to select several: done, tomorrow, priority or delete.",
                "Recycle bin keeps deleted tasks for 30 days. Templates save a task to reuse.",
                "Calendar: Month, Week and Agenda (next 14 days) in one switch.",
                "Habits: tap a past day to fix it. Counting habits get a minus and plus.",
                "Focus: one settings sheet for all timers, a note after each session, and new Insights.",
                "Mute reminders for a while, quiet hours, and project default reminders.",
                "Search forgives typos; links in notes are tappable.",
            ),
            fixes = listOf(
                "Steps added to a task in a project are no longer lost after saving.",
                "The task editor no longer slides under the status bar.",
                "Widget times are readable on any wallpaper, and text is easier to read in every theme.",
            ),
        ),
        Entry(
            "4.7.0", "Steadier reminders and a live countdown",
            new = listOf(
                "Urgent tasks can show a live countdown before they are due. Settings, Reminders, Live countdown. On Android 16 it can pin to the status bar like a Live Update; the Focus timer can too.",
                "Typing \"3 days a week\", \"twice a week\" or \"weekly 3 days\" sets a repeat on that many evenly spread weekdays (for example 3 gives Mon, Wed, Fri). You can change the days afterwards.",
                "Settings, Data has Undo last restore. Every restore first keeps a copy of what was on your phone.",
            ),
            fixes = listOf(
                "Tapping Done on a notification and in the app at the same moment can no longer make two copies of a repeating task.",
                "A finished task can no longer be snoozed, and a second Undo does nothing.",
                "A reminder that arrives twice, or for a time the task no longer has, is not shown again.",
                "Tasks due on the 29th, 30th or 31st stay there after a short month. A Feb 29 yearly task returns on Feb 29.",
                "A restore either completes or leaves everything as it was. Backups to your folder never lose the day's file if a write fails, and keep the last 7.",
                "After a restart, a running focus timer is paused with the time it had already run kept, so you can resume or end it. Time while the phone was off counts, but never past the end of the block.",
                "Undoing a completed task no longer leaves its date and time crossed out.",
                "Settings, About rows are even: a title with one short line under it.",
                "Weekly habit reminders follow your week-start setting.",
            ),
        ),
        Entry(
            "4.6.2", "Better reminders and a Countdown for every tag",
            new = listOf(
                "New tasks can get several reminders at once, for example 20 minutes before and at the time. Tick them in Settings, Reminders.",
                "Countdown remembers its own length for each tag. Set it in Focus settings, or pick a tag and change Length.",
                "Focus settings has its own row on the Focus page in every mode, so it is easy to find.",
                "The Focus widget can start on a tag as well as a task. Choose both in the widget's settings.",
                "A habit's reminder form lists the exact times it rings and when the next one is.",
                "The Calendar day list fades softly at its edges, like the other pages.",
            ),
            fixes = listOf(
                "A habit reminder now stays in your notifications until you tap Done or the habit is complete. It used to disappear the moment it rang.",
                "Repeating habit reminders start at the time you chose, not earlier.",
                "The last row on the Focus page has room below it.",
            ),
        ),
        Entry(
            "4.6.1", "Countdown, events, groups and softer edges",
            new = listOf(
                "Focus has a Countdown: pick a length like 45 minutes, press start, and it rings at zero. No breaks, and it is saved in your focus history.",
                "The Focus widget can start on a task you choose. Pick it in the widget's settings.",
                "Quick add can make an event: two round buttons next to Add switch between a task and an event. An event stays inside Cadence unless you turn on Add to phone calendar.",
                "Type # in quick add to pick a group. The tag takes the group's colour, and the groups you have are listed as you type.",
                "Type a # with a new name to make a new group. Cadence tells you it is new while you type, and creates it when you add the task.",
                "Say how long a task takes: \"write report takes about an hour\" sets its length.",
                "Pages fade softly at the top and bottom edges instead of cutting off.",
            ),
            fixes = listOf(
                "The last row of the Focus page no longer sits half hidden behind the Start button.",
            ),
        ),
        Entry(
            "4.6.0", "Calmer Focus, habit swipes and icons",
            new = listOf(
                "Focus runs full screen on your own wallpaper, as a glass sphere or a clock face. It fades in gently, and one button leaves full screen.",
                "Real ambient sounds: rain, waves, fire, brown noise, a ticking clock. They fade in slowly and loop without a gap. Add your own tracks too.",
                "A chime when a round or break ends, and your own sound for task and habit reminders.",
                "Focus tags have colours, shown in Insights and the Focus widget.",
                "New Focus widget and Quick Settings tile. Each tag can have its own length.",
                "Habits: swipe right to mark done, left to edit. Pick an icon for each one. Reminders can repeat through the day.",
                "Habits can show on the Today widget.",
                "Steps are listed under their task. Switch it off in Settings.",
                "Type a / when adding a task to keep what follows exactly as typed: \"buy groceries /9:30 pm\" stays as written.",
                "Widgets update faster.",
            ),
            fixes = listOf(
                "A repeating task finished late now stays on the day it was due in the calendar.",
                "Voice input falls back to the phone's own engine when the one you chose refuses other apps.",
                "Habits no longer show a tick before they are done.",
                "The running Focus screen keeps clear of the camera, and the light theme is readable.",
            ),
            sizeNote = "The app is about 8.5 MB bigger than before because the sounds are real recordings, mostly the fireplace. Everything stays on your phone and nothing is downloaded.",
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
