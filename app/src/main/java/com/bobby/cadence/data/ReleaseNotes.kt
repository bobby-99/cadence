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
            "4.8.0", "Tidier tasks, calmer focus, and nothing lost",
            new = listOf(
                "Touch and hold a task to select several, then mark them done, move them to tomorrow, set a priority or delete them. Every action can be undone.",
                "Settings, Tasks has a Recycle bin: deleted tasks (with their steps) stay for 30 days and can be restored.",
                "Templates: in the editor, tap Templates to save a task (title, notes, length, project, time, reminders, repeat, steps) and reuse it later. Dates are never copied.",
                "Calendar has an Agenda: the next 14 days in one list, and a small key under the month explains the marks.",
                "Habits: tap any past day in the 15-week map to mark it done, set a count, skip it or clear it. Counting habits have a minus and plus control showing 3/8, and suggest an icon from the name.",
                "Projects can have a default reminder for new dated tasks (Edit project).",
                "Focus: one settings sheet (the gear, top right) for look, wallpaper, round sound and screen options, shared by all timers. After a session a card shows your day so far, lets you add a note, and offers to mark the linked task done. Recent setups restart with one tap.",
                "Focus Insights show your average session, planned against actual time, and when in the day you focus.",
                "Settings, Reminders: Mute for a while (1, 4 or 12 hours) and Quiet hours silence reminders without hiding them.",
                "Search forgives small typos. Notes show tappable links, emails and phone numbers on the reminder card.",
                "Private widgets (Settings, Appearance) shows \"Private task\" instead of names. Settings, About, Recent activity can be shared as a CSV.",
            ),
            fixes = listOf(
                "The task editor no longer slides under the status bar when Repeat opens, and Notes is a proper field.",
                "The time or count on a widget is readable on any wallpaper (#28).",
                "Reminder and secondary text are lighter in dark themes (darker in Light) so they are easier to read; small buttons are bigger, and icon buttons are announced by screen readers.",
                "Quick add understands more: \"5pm to 6pm\", \"before bed\", \"after lunch\", \"in 2 working days\", \"last day of every month\". It keeps what you typed and can stay open to add several tasks.",
                "The task editor shows the essentials first; the rest sits under More options. Closing it with unsaved changes asks first.",
                "Habits: Skip today does not break a streak. Changing a goal no longer rewrites past days.",
                "A focus session or a phone-calendar event that could not be saved at that moment is kept and saved later.",
                "Settings, Permissions shows the next reminder, when reminders were last re-armed, and has a Send a test reminder button.",
                "Notification titles read \"Task \u2022 timer\" without extra spaces.",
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
