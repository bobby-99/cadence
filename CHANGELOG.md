# Changelog

Notable changes. Newest first. Versions follow [semantic versioning](https://semver.org): a change to the data format or a removed feature is a major version, a new feature is minor, a fix is patch.

## 4.10.0 (unreleased)
- About: optional "Support Cadence" links (Buy Me a Coffee, UPI). They open your browser or UPI app; the app stays offline.
- Dictation: spoken corrections. Say "actually Friday" to change the date or time, "scratch that" to drop the last task, or "that's all" to finish.
- Habits: archive a habit (hidden and silent, every mark kept; bring it back from View), a note for any day (open the day, write under the buttons), and "At most" targets for counting habits (cigarettes, coffees: a day is good while the count stays at or under the limit, so a day with nothing logged counts as good). Database version 15 adds `habits.archived`, `habits.atMost` and `habit_logs.note`; old backups still restore.

## 4.9.0 - 23 Dec 2026
- Licence: Cadence is now GNU GPL v3.0 or later (it was PolyForm Noncommercial up to 4.8.0). Habit score and streak maths are ported from Loop Habit Tracker; see NOTICE.
- Habits, in the manner of Loop Habit Tracker: a habit score (steady habits score high, misses fade it slowly), a detail page with Overview, Score chart, History calendar (tap a day to fix it), bar chart per week/month/quarter/year, weekday frequency and best streaks, a "Custom" schedule (x times in y days), and sorting by name, score or streak. The Habits page now follows Loop's look: every habit has its own colour (pick one when editing), a list with a score ring and the last days as columns of check marks (tap to check a day, touch and hold to edit it), and a coloured detail page with Overview, Score, History, Calendar, Best streaks and Frequency cards. Database version 13 adds one column, `habits.color`; existing habits get a colour automatically and old backups still restore.
- New habit, as in Loop: the plus button first asks "Yes or No" or "Measurable", then opens the form with Name, Colour, Question, Icon, schedule, reminder and Notes. Database version 14 adds `question` and `notes` to habits.
- 83 new outline icons for habits (Google's Material icons, Apache 2.0, see NOTICE), 60-odd for habits and a set of plain shapes; emoji icons keep working.
- Settings, Habits: single-tap or tap-and-hold to check a day, reverse order of days, first day of the week, order of habits.
- Settings list no longer shows a value on every row (only "to fix" on Permissions); the gear icon is slimmer.
- Back from Settings returns to the page you came from. Focus settings are a page of their own. Swiping between pages no longer works inside a habit's details or while a focus timer is open. Pages can be dragged into a new order (Settings, Pages).
- Habits: a tap adds 1 to a measurable habit (touch and hold opens a clearer card with big + and - buttons; Settings, Habits can swap the two), a finished day gives a small haptic tick and confetti, and the long hint line is gone. Icon names are no longer cut off.
- A short tour appears the first time you open Tasks, Habits, Calendar or Focus (new installs only). Habit confetti pops at the day you checked, and the check marks are slimmer.
- Settings is one gear in the top right of every page and no longer a tab in the nav bar. The shared Focus settings moved to Settings, Focus.
- Search on Home also finds habits, projects and focus sessions ("Also found"); tap one to open it.
- Settings hub is regrouped: Appearance and Pages, then the settings of each page (Tasks, Calendar, Focus, Reminders), then everything else.
- Samsung One UI: the live notification adds a dot and a space after the title so the countdown no longer touches it (#26); untested on a Samsung device by me.
- Calendar: the Today button moved next to the month arrows so the top row has room for the gear.

## 4.8.0
- Fixed: steps of a task in a project were lost. `TaskRepository.add` wrote back its pre-insert copy (empty uuid) over the uuid the database trigger had just filled, so `saveSubtasks` had no parent. It now reads the row back, and every open repairs tasks left with an empty uuid. Test: `StepsTest`.
- Calendar: the icon row is Today (when away), Filter, Search; Month, Week and Agenda are one labelled switch under the month name.
- Database version 12: a project's default reminder and a note on each focus session. Existing data is kept (tested on an emulator in CI). Recycle bin and templates now keep steps. Calendar key under the month.
- Habits: tap any past day in the 15-week map to mark it done, set a count, skip it or clear it (#27).
- Widgets: the time or count beside a task is now plain text colour instead of the accent, so it reads on any wallpaper (#28). New "Private widgets" setting shows "Private task" instead of names.
- Calendar: each day is read out with its open, done, repeating and phone events for screen readers.
- Accessibility: secondary and hint text are a little lighter (darker on Light) so they reach 4.5:1 in every theme; custom accents pick the more readable label colour; small tap targets grown to 48 dp; spoken labels for icon buttons, the task check circle and the habit controls. Contrast is checked by a test for all themes. Notes in docs/ACCESSIBILITY.md.
- Focus: after a session, a card shows what you did, today's total against your goal, and a "Mark task done" button for the linked task (never ticked for you). Recent setups (mode, tag, task, length) appear as one-tap chips.
- Focus Insights: average session, planned vs actual time, and a "When you focus" split (morning, afternoon, evening, night). Sessions ended early count for the time actually focused.
- Reminders: "Mute for a while" (1, 4 or 12 hours) silences every reminder, High priority too; they still show.
- Notes: web links, email addresses and phone numbers are tappable on the reminder card.
- Focus: look, wallpaper, round-end sound, keep-screen-on and full-screen now live in one Focus settings sheet (gear, top right) shared by all three timers; each timer's own sheet keeps lengths, goals and tags.
- Habits: counting habits get a minus / plus control with "3/8"; emoji suggestions from the name; common unit chips.
- Tasks: touch and hold a task to select several, then Done, Tomorrow, Priority or Delete (with undo). Recycle bin (Settings, Tasks) keeps deleted tasks 30 days. Templates in the editor (title, notes, length, project, time, reminders and repeat; never dates).
- Calendar: agenda view of the next 14 days.
- About, Recent activity: "Share as CSV" sends the diary to any app.
- Editor: the sheet no longer slides under the status bar when Repeat opens; Notes is now a boxed field like the title. Search forgives small typos. Repeat text in the list is shorter (end date lives in the editor). Tapping "Next up in…" opens that task.
Reliability work from the product spec (P0), plus issue #26.
- Completion is decided by the stored row (conditional UPDATE) and written with its follow-up in one transaction (R01); snooze and reopen are conditional too.
- Reminders: duplicate or stale alarms are dropped and the right ones re-armed (R02). New opt-in live countdown for High priority tasks with a time (`liveCountdownMin`), and the Focus and countdown notifications ask for Android 16 Live Update promotion via `android.requestPromotedOngoing` (manifest permission `POST_PROMOTED_NOTIFICATIONS`). Unverified on a device.
- Repeats on the 29th to 31st keep their day, and a Feb 29 series returns in leap years (R03).
- Habit reminders use the saved week start and the real done state (R04).
- Focus timer is paused after a real reboot with the time it had run kept (boot time minus segment start, capped 1 s before the end) (R05).
- Parser: "N days/times a week", "twice a week", "weekly N days" give N spread weekdays.
- Task row: date/time strikethrough keyed on the current completed state (a bare `remember` had captured the first value). About rows evened.
- Restore takes a private safety copy first, runs in one transaction, drops a running timer, and Settings, Data can undo it; backup files are written before the old one is removed, newest 7 kept (R06).
- Room schema export on, test dependencies (Robolectric) added; new tests for recurrence, completion, reminder firing, habits, restore and timers (R07).
- Permissions page: next armed reminder and last shown reminder (R08). Live/Focus notification titles get a trailing gap so the chronometer is not flush against them when expanded (#26 feedback).
- Focus sessions are queued in `cadence_focus` before the Room insert and flushed on app start and boot; duplicates are skipped; `abandon()` clears the queue (R05).
- Calendar events that failed to write are queued in `cadence_calendar_retry` and retried from rescheduleAll (app start, boot, 30-minute worker); success, opt-out, completion or deletion removes them (R01).
- Notification title ends with three no-break spaces so the system chronometer is not flush against it.
- `skip()` is judged on the stored row in one transaction (stale copy dropped). Permissions: last re-arm time, problem count, test reminder (R08). Tests for skip races and DST/time-zone due times (R02/R03).
- Database version 10: `habit_logs.goal` (migration 9→10, default 0 = unknown). `HabitLogic.effective` keeps each day's verdict across goal edits (R04/H02). New workflow `migrations.yml` runs `MigrationTest` on an emulator (R07).
- Database version 11: `habit_logs.skipped` (migration 10→11). `HabitLogic.SKIPPED` sentinel in the counts map; streak, best, rate30, dueToday ignore skipped days. Heatmap shows missed/skipped/off-day distinctly (R04).
- Editor (P1 T04): More options disclosure, pinned Save bar, discard/draft confirmation (`confirmValueChange` blocks swipe-dismiss while dirty), `EditorDraft` (title and notes of a new task), changed-fields line, Duplicate. Uncompiled UI; needs a device pass.
- Parser (N01/N02): time ranges, before bed, after lunch, in N working days, last day of every month; tests added.
- Quick add: `QuickDraft` (typed text kept until added), `keepAdding` setting (Prefs, backup, Settings → Tasks) for consecutive capture (T04).
- Quiet hours (P1): `QuietHours`, a silent `task_reminders_quiet` channel, four settings (Prefs, backup, Settings → Reminders). Reminders are never deferred, only silenced; High priority optionally bypasses (also skips the full-screen card).
- Failures that were swallowed silently are noted in Settings, About, Recent activity (R08, first step).

## 4.6.2 (2026-12-17)
- Habits (issue #25): the reminder notification was cancelled by the very code that rescheduled the next one (`HabitReminders.schedule` called `cancel`, which also dismissed), so it vanished as soon as it rang. `schedule` now only replaces the alarm; the notification stays until Done, the habit is complete, or the reminder is turned off. The edit form says "First reminder at", lists the ring times (`HabitLogic.reminderTimes`) and the next one, and "Repeat through the day" starts at 9:00 to 21:00 when the window is narrow.
- Reminders (issue #24): new tasks can get several default reminders (`defaultReminders`, a list; the old single `defaultReminder` in settings and backups is still read). Settings, Reminders, "Reminders for new tasks" is a tick list with Custom.
- Focus (issue #24): Countdown length is remembered per tag (`tagCountdown`), set from the Length row or the Focus settings. A "Focus settings" row on the card opens the settings sheet in every mode. The Focus widget can start on a chosen tag (`widgetFocusTag`, this phone only, like the widget task).
- Pages: the Calendar day list fades at its edges; the Focus page has more room at the bottom.

## 4.6.1 (2026-12-16)
- Focus: Countdown mode (issue #20). A third mode beside Pomodoro and Open timer: one block of a chosen length (Length row on the card, presets from 15 min to 2 h, or Custom in the Focus settings; setting `countdownMin`). At zero the block is logged as completed, the round-end sound plays and the session ends (no break). Sessions are stored with mode 2.
- Focus widget (issue #20): its settings have "Start on", a list of open tasks. The play button starts the round on that task (`widgetFocusTaskId`, kept on this phone, not in backups, one choice for all Focus widgets). The Quick Settings tile still starts without a task.
- Quick add (issue #22): the task and event buttons next to Add switch between a task and an event. An event is no longer added to the phone calendar by default; "Add to phone calendar" is a switch, off at the start.
- Quick add (issue #21): "#" lists your groups (projects) as you type and the typed tag takes the group's colour, with a "# Group" chip. A phrase like "takes about an hour", "takes 45 min", "will take half an hour" or "lasts 2 hours" sets the task's length, and the length shows as a chip. "for an hour and a half" now reads as 90 minutes.
- Quick add: a "#name" that matches no group is a new group. The tag turns green, a line says "New group "name" will be created when you add this" and a "+ name" chip shows; adding the task creates the group (next colour in the palette) and files the task in it. Tags with no letter ("#12"), tags after a "/" and events are left alone. If a typed prefix matches exactly one group ("#Wo" and "Work") it picks that group instead.
- Pages (issue #23): scrolling pages (Focus, Home list, Habits, Insights, Settings) fade out at the top and bottom edge while there is more to scroll, instead of cutting off flat. This is a fade, not a blur: the Compose progressive blur API needs Compose 1.13, Kotlin 2.2 and compileSdk 37.1.
- Build: pushes to main no longer publish a "latest" pre-release (dev builds are only a workflow artifact); run the Release build workflow by hand with "publish_latest" ticked to get one.

## 4.6.0 (2026-12-13)
- Focus: the running screen fades in instead of switching; a button on it leaves or re-enters full screen. The glass sphere is see-through (blurred wallpaper behind it on Android 12+), and the sphere, clock face and open timer share one size. Ambient sound fades in over a few seconds and out when paused.
- Habits: swipe a row right for done today (a counting habit jumps to its goal; a finished one is cleared, shown as Undo) and left to edit. Each habit has an emoji icon on the left; the round button on the right is an empty ring until done (database version 9, `icon`).
- Tasks: steps of a project task are listed under it (Settings, "Show steps under tasks") and can be ticked there.
- Quick add: a "/" keeps what follows exactly as typed ("/today call mom", "buy groceries /9:30 pm"); the part before it is read as usual. It counts only at the start or after a space, with text right behind it, so 1/2, and/or and links are unaffected.
- Insights: bars are stacked by tag colour, the tag list uses the same colours, and the tag filter is a list.
- What's new now has two groups per release, New and Bug fixes.
- Audio: the sounds are mp3 files in `res/raw` (`amb_*`, `chime_*`), about 8.5 MB in all, so the APK is that much bigger. `tools/convert-audio.sh` rebuilds them from original files. What's new has a short "App size" note.
- Focus: true full screen while a round runs. The system status and navigation bars hide too (swipe from the edge to show them briefly); pausing brings everything back.
- Focus: the running page is now a calm centred timer: "Focus" label, the timer, and glass stop / pause / skip buttons. Optional own wallpaper (Focus settings, Wallpaper; a copy is kept in the app, not part of backups). Timer look: glass sphere or clock face with tick marks.
- Sounds: the synthesised sounds are gone. Ambient sounds (rain, waves, fire, brown noise, ticking clock) are audio files in `res/raw` (`amb_*`), looped without a gap using chained players; own tracks still work. The sound icon is now music notes, and the Sound and Insights buttons are spaced apart.
- Chimes (`chime_*` in `res/raw`): a sound when a focus round or break ends, and a choice of sound for task and habit reminders (Settings, Reminders, Sound). The default is still the phone's ringtone. Each chosen sound gets its own notification channel, because Android fixes a channel's sound once created.
- Focus tags have colours (tap the dot in the Focus settings). The Focus widget chart is stacked by tag colour and lists the top two tags.
- Focus page: tag, task and timer are rows in one card (the tag opens a list); the settings use a segmented control, lists and rows instead of chip rows. Tags have a colour picker (tap a tag in the Focus settings).
- Focus: the clock face is the same dial for the Pomodoro and the Open timer. The running screen is vertically centred and padded for the camera cut-out, the tag is plain text with its colour dot, and the dial and labels follow the theme's text colour on the page (so the light theme is readable).
- Calendar (issue #19): a finished repeating task now stays on the date it was due, also when it was completed late. It adds no dots into the future (the next occurrence does that). Hidden when "Repeating tasks" or "Completed tasks" is off.
- Widgets: data changes now send only the header picture and reload the list (`partiallyUpdateAppWidget`), and the Today panel is a tinted shape instead of a full-size picture on Android 12+. Full redraws remain for the widget's look, size, accent and the "Refresh widgets" button.

- Focus: ambient sound. Rain, brown noise, fire and a ticking clock. Add your own tracks from the phone (up to 26, kept as links; Cadence never copies them). Volume, "Repeat one" or "Repeat all" (the tracks you added, one after another). Plays while a focus round runs, and while the Sound sheet is open so you can hear a choice.
- Focus: each tag can have its own Pomodoro length (Focus settings, tap the time beside a tag). A linked task's own duration still wins. Later rounds of the same session use the tag's length too.
- Focus: while a round is running the Focus page covers the whole screen and the bottom bar slides away; pausing brings it back. Switch it off with "Full screen while running" in the Focus settings. The sphere is a little larger while running.
- New Focus widget (4x2, resizable): focus time today, the busiest tag of the last 7 days, week and month totals, the streak (days in a row with focus), a 7 day chart filled toward the daily goal, and a round start / pause button. It redraws whenever the timer changes. Same background, opacity and blur options as the other widgets.
- New Focus tile for Quick Settings: tap to start, or to pause and resume.
- Habits: a reminder can repeat every 30 minutes to 6 hours between its start time and an end time, on the days the habit is due, and stops ringing once the habit is done for the day. The database moves to version 8 (two new columns on habits; nothing is lost). Included in backups.
- Today widget: "Show habits" (Customize widget) lists the habits due today under the tasks. Tap the circle to tick one or add 1 to a counter; tap the row to open Habits. Per widget, off by default.
- Voice input: a recogniser that the phone lists but that refuses to work for other apps (many keyboards and assistants only serve the system) no longer ends in "not available". Cadence says why, remembers the engine as not working with other apps, and uses the phone default. The request now also names the phone's language.

## 4.5.0 (2026-12-10)
- Themes (Settings, Appearance): AMOLED black (as before), Dark, Graphite (soft gray), Light, Midnight and Mocha, each with a small preview. "Follow the system" gives a light phone the Light theme and a dark phone your chosen one. Every accent works with every theme.
- Pages (Settings, Pages): switch Calendar and Focus off to take them out of the nav bar; swiping between pages skips them too. A switched-off page stays one tap away under Settings, Pages, "Open ...". Tasks and Settings are always on.
- Widgets: the Today list now shows only late tasks and tasks due today, like the app's Today view. It no longer fills an empty list with the next upcoming or repeating tasks. "Show every task" lists everything, undated last, in the app's own order.
- Widgets: draws can no longer overlap and leave an older picture on top, rows are always redrawn (never reused with stale text), and the lists roll over to the new day at midnight even when the app is closed (also after a date, time or time zone change).
- Samsung blur: the widget provider flags (`widgetStyle`, `widgetSize`) are now real integer flags, as One UI reads them (before, they were plain text and One UI saw nothing). On Samsung phones with One UI 7+, the background is a plain colour with some see-through (never fully solid or fully clear), as the launcher needs. Not tested on a Samsung phone.
- The "leave a star" card now comes after three days of use and three finished tasks.
- Dictation (the mic in the add box and the mic page) now listens inside Cadence, so there is no Google pop-up from the widget or the tile. New Settings, Tasks, Voice input: choose which speech recogniser to use, for example an offline one.
- Settings, Calendar: "Add new tasks automatically" saves every new task that has a date to the phone calendar (the editor switch still overrides it per task).
- Settings, Reminders: "Full-screen alarm" for High priority tasks. On a locked phone or with the screen off, the card opens full screen over the lock screen and wakes the screen. Android 14+ may need the "Full-screen notifications" permission.
- Notification icon: the status bar icon is now a ring with a check, matching the app icon, instead of the old clipboard.
- Habits: a new page (Pages setting, on by default) for things you do again and again. Two kinds: check off, or count per day (glasses of water). Repeat every day, some days, or a number of days per week; weekly habits keep their streak through the off days. Streak, best, total, last 30 days, a 15 week map, an optional reminder and an optional card on the Tasks page. Included in backups; not in folder sync.
- Widgets update instantly on every added, finished, changed or deleted task.
- Focus: the Pomodoro timer is now a glass sphere that fills with gently moving water as the session runs (still when animations are switched off in the phone). The Open timer keeps its ring.
- Bottom bar: icons only, with the open page widening to show its name.
- Calendar: the "A free day" message is no longer cut off when the month grid takes most of the screen.
- What's new now also shows on test builds ("dev-...") once, so it can be checked before a release.
- Calendar: touch and hold a task or event in the day list and drag it onto a date in the grid (hover the arrows to change month). The task keeps its time, its phone-calendar event moves with it, and Undo is offered. Events that live in other apps' calendars move too, except repeating ones. Repeating tasks move that one occurrence.
- Widgets: new options under Customize widget: text size, tasks shown (5, 10, 25), order (smart, priority, A to Z), priority colours on or off, add button on or off.
- Widgets: the heading (day and count) could stay on the old day while the list was already new, if the phone dropped the midnight refresh. The list now notices when its heading is out of date and asks for a redraw; the midnight alarm also works in battery saver.
- Settings, About, Recent activity: a private list of what finished, reopened, skipped, moved or deleted a task and from where (app, notification button, widget, alert card), to trace a task that changed by itself.
- "What's new": after an update, a short plain-words card shows once the first time the app opens.

### 4.2.0
- Add from JSON (Settings, Backup and restore): paste tasks, projects and steps written by a chat assistant and they are added on top of your data. A prompt to copy is included. Nothing is replaced, and repeats are skipped.
- Quick add: "Remind me 10 minutes before the first task" now applies to the first task only (or "second", "last", "both", "all"), and the sentence no longer ends up in a task title.
- Samsung (One UI 7 and newer): a "Blur background" switch in Customize widget. The widgets now use a rounded background shape with the phone's own corner size and no longer carry the extra Samsung flag; the background still needs some see-through to show a blur. Not tested on a Samsung phone.
- Widgets: task names are no longer squeezed in narrow widgets; the time moves under the title when there is no room. The 4x1 bar is now a full pill shape.
- Widgets: more reliable updates on Motorola, Xiaomi and other phones (refresh when you leave the app, when the font changes, and when you save Customize). New Settings, Appearance, Refresh widgets button and a Help entry on battery settings.
- Widgets: the background now uses Android's own background view (Android 12+ rounds it) and Samsung's widget framework flag, so One UI can blur behind it on phones that support that. Not tested on a Samsung phone. The 4x1 "Add a task" widget can now be customized too (background colour and opacity).
- Widgets: text is no longer stretched when a widget is resized; the opacity setting is applied to the background itself; text follows the system font size; screen readers get descriptions for rows, ticks and the header.

### 4.1.0
- Calendar: the + Task / + Event buttons no longer cover the day list on short screens (GitHub issue #9). They have their own row below the list; the month grid shrinks, and switches to the week strip on very small screens.
- Times without a colon: `440pm` = 4:40 pm, `930am`, `1230pm`, `4 40 pm`. A time can touch the day: `today9pm`, `mon930am`, `tue410pm`.
- Relative dates: `after 2 weeks`, `in two months`, `in a month`, `after twelve months` (number words up to twelve).
- Two tasks in one line when each has its own day or time: "Install the gym app today at 18 and workout today at 22". `Buy milk and eggs tomorrow 5pm` stays one task.
- A one-time "leave a star on GitHub" card, after two weeks and 25 finished tasks. Either button ends it for good.
- About: "Check for updates" opens the latest release page (the app still never goes online by itself).
- Add box: with several tasks typed in one go, each task's own date, time and so on is coloured, not only the first.
- New 2x2 widget (date on top, a card with the day's tasks below), resizable. Both widgets now have a Customize widget screen: show every task, hide completed (tasks finished today stay, struck through), compact rows, background colour and an opacity slider. Settings are per widget and can be changed later with Reconfigure.
- Widget text is drawn in the app's own font. The opacity slider makes the background see-through.
- Fonts: Google Sans Flex added (OFL), and "Your own font" in Settings, Appearance takes any .ttf or .otf file. The widgets follow the choice.
- Help: new entries for the above.

### Release prep (4.0)
- Help: new "Quick times" (8.30 = 8:30) guide entry and a "swipe between pages" answer. New README screenshots. Removed the leftover demo-content and verification notes and unused colours.

### Final polish (4.0)
- Tapping a task's circle now fills the check and runs a quick line through the title (about 0.2 s), then the task moves to Completed. Swipe is unchanged.
- Today, Upcoming, Overdue and No date remember whether you folded them, between launches (Completed still follows "Fold away completed").
- Task rows are a touch smaller: title, details, date and time, the circle and the flag.
- Edit task: the title sits in its own box, larger, bold and white.
- Add box: recognised words stay as typed, in blue (the inline pill experiment was rolled back); the chips underneath show what was understood.
- Repeat options in the editor are much more compact (small chips, one-line presets and units), with room between the value and the switch.
- Calendar day view: the "now" line has its own space and a two-line time, so it no longer crowds the next task.
- Swiping right on empty space on the Tasks page opens the sidebar again.
- Priority card: smaller snooze buttons.
- Times can be typed with a dot: `8.30`, `21.45`, `at 5.30 pm`. Minutes must be two digits and the time must be real (so `8.75`, `25.30`, `2.50 kg`, `v1.20`, `12.05.2026` and bare small amounts like `3.50` are left alone).
- CI fix: missing import for the swipe gesture in Components.kt.

### Batch E (towards 4.0)
- Every main page now shares one top row (same height, margins and position) and one bottom bar. Calendar, Focus and Settings have a title on the left, like Tasks has its search bar. Gaps at the top and bottom are smaller again.
- Swipe sideways on empty space to move between Tasks, Calendar, Focus and Settings.
- Parsed details under the add box are small blue pills.
- A `#project` tag is matched more forgivingly (exact, then a project that starts with it) and still files the task if it ends up in the title (editor, notification, widget).
- Multi-task list waits for a pause in typing, ignores a sentence still being written, and no longer shows "At time reminder" noise. "The weekly report" is no longer read as a weekly repeat.
- Quick Settings tile has a new icon and can be added from Settings, Tasks, or the tutorial with one tap (Android 13+).
- Priority card now also shows during a phone call, has a bolder white title and a calmer Mark done button. Same for the in-app task card title.
- Calendar day view shows a task's project name, very quietly.
- Task rows are plain black (no tinted box for today or priority); completed tasks strike through the title and the time; section separators are wider.
- Editor: values use the full row width, no stray gaps, standard switches.
- Docs: Play Protect explanation in README and Help.

### Batch D (towards 4.0)
- Home: the greeting is gone. The date is large with the time small beside it, a calm "n things left today" line below, and a blue **Plan your day** button.
- Section headers (Today, Upcoming, Completed) are larger and separated by a short inset line.
- Sidebar: "Mix into All tasks and Today" is now a labelled switch with a one-line explanation.
- New task editor: compact rows with icons (date, time, repeat, reminders, takes about, priority, project, phone calendar) instead of walls of pills; expandable options; trash button.
- One control size for the top buttons and the floating +; top row sits lower and the nav bar a little higher.
- Focus: tap any number in the timer settings to type an exact value (42, 1h 30, 1:15).
- Calendar: the Today pill sits left of the filter button, like the other pages.
- Smarter parsing: eve, evng, mrng, mornin, nite, midday, lunchtime; "in advance"; "for about an hour"; filler like "I need to" is dropped.
- Several tasks in one text ("... at 10. Add it to my work list. ... before 3pm. ...") are listed for confirmation and added together, from the add sheet, the notification box and the widget. No AI, all on-device.
- Tour, Help and the parsing guide now describe the current app. Settings gained the Plan your day button label and notes on the Quick Settings tile and custom colours.
- Contact: cadence.helpdesk@atomicmail.io in About, Help, README and SECURITY.
- Docs: README rewritten for 4.0 with new screenshots; the pre-release checklist now lives in `docs/RELEASING.md`.

### Batch C (towards 4.0)
- Build fix: Quick add "Add to phone calendar" switch call.
- "Deleted"/"Completed" toasts are a single compact pill with an Undo button, and the + button lifts out of the way while one shows.
- Sidebar: "Also show in All tasks and Today" switch under Projects, to keep project tasks out of the main views.
- Today's focus is now a quiet "Plan your day" link, not a big banner; the task list comes first.
- Focus ring: tick marks turn blue as the time passes them.
- Calendar: a repeating task you mark done leaves today's calendar view.
- Events: add an event from the calendar day; optionally also write it to the phone calendar.
- Quick Settings tile opens a small floating add card over the current app (no overlay permission, never opens Cadence's main screen).
- Accents: Blue, Amber, Green, or Custom (pick a shade; the whole palette, widgets and notifications follow).
- Confetti when you clear today's last task (Settings > Appearance to turn off).
- Backup now includes more settings (name, greeting, calendar options, projects in views, accent shade, confetti).
- Database moves to version 6 (irreversible; back up first).

### Batch B (towards 4.0): Projects
- Projects: a name and a colour. Create them from the sidebar, tag a task with `#project` when adding, or pick one in the editor.
- Steps (subtasks) exist only inside projects, as a checklist in the editor; Home shows "2/4 steps".
- Opening a project shows its progress; archived projects are tucked under "Archived" in the sidebar and can be restored. Deleting a project keeps its tasks.
- Database moves to version 5 (irreversible). Backup and sync carry projects and steps; older backups and sync files still read.


### Batch B1 (towards 4.0)
- Calendar: with repeating tasks off, only today's occurrence shows (done or not); future repeat dots are gone. On shows every repeat.
- Sidebar: Views, Priority and Sort by are bordered dropdowns showing the current choice; "Any" has a neutral dot.
- Search moved from the sidebar to the top of Home and filters as you type.
- Priority cards that come due with the screen off or locked now appear once you unlock the phone (notification only while locked).
- Tapping a reminder notification opens a task card (done, snooze, edit) over the app instead of the editor.


### Batch A (towards 4.0)
- Settings: About starts at the app icon (no header box); "Learn" moved into Help; new "Built with" page lists every dependency; back from nested pages returns to their parent.
- Rotating example hints in the add bar.
- Removed all Windows references (sync still works through a shared folder).
- Grouped task rows, calendar filter sheet, Folio-style focus ring, compact buttons, reworked sidebar and priority card.


- Home page follows the new mockup: greeting and date above the summary, tasks grouped in one rounded block per section (Overdue, Today, Upcoming, Completed) with thin dividers, smaller type, the date and time stacked small at the right edge beside the priority flag, folding sections with a chevron at the right, and a floating + above the nav bar.
- Sidebar: search first, tighter rows, and Priority and Sort by are plain rows with a tick instead of pills.
- Calendar: a filter button next to search opens a sheet (repeating, completed, phone events, month/week). The choices are saved and survive closing the app; the same options are in Settings > Calendar. A very faint grid separates the dates, and the day list has more room.
- Fix: Back from Help (or the parsing guide) now returns to Settings instead of the About page.
- New settings: greeting and your name, Today's focus card on/off, Sunday review card on/off, fold away completed, hide repeating/completed tasks in the calendar, open the calendar in week view.
- New app icon: a white disc with a bold check on a sky-to-royal blue tile (themed-icon version included); the About and tutorial hero match.
- Task rows: the time now sits at the far right of the card with the priority flag just to its left, like TickTick; cards are a little shorter. Redrawn Tasks (checklist) and Settings (gear) icons.
- Calendar: filter chips right on the page (All, One-time, Repeating, Completed, Phone events) change what the grid, dots and day list show. The close button is gone from Calendar and Focus, since they are tab pages.
- Focus: new timer ring with a tick dial and a softly lit progress arc, used for both modes (the hourglass is gone; the open timer sweeps once a minute, or fills toward your goal). Mode switch is now an outlined pill (Pomodoro / Open timer). Main buttons have a lit, sky-tinted top edge.

- Tab bar redone as one floating glass ribbon: four evenly spaced pages (icon over label) with a lighter capsule that glides to the open page.
- Page changes now cross-fade with a gentle scale (the new page eases up from 95% after a short beat, the old one fades and shrinks away); each page keeps its scroll position. Settings sub-pages slide more softly.
- About: "Built with" credits list, and a note that the design is inspired by Cresto (Apache-2.0).

- Look matched to Cresto: round dark icon buttons in the corners (menu, mic, new task), hand-drawn line icons (gear, bell, calendar, list, sort and more), a header card with a round icon on every settings page, grouped rounded setting cards with uppercase labels and dim footers, green on/off switches with a white knob, capsule segmented controls, and bigger rounded tab buttons. The bottom "New task" bar is gone; use the + at the top right.

- Redesign inspired by Cresto's look (Apache-2.0, https://github.com/Nevodev/Cresto; no code copied): each task is a rounded card on pure black with a round checkbox, the time in the detail line and a small flag for priority; plain section headings with a chevron; four floating round buttons as the tab bar; a filled "New task" button; softer type.

- New look: pure black background with a blue accent (Settings > Appearance lets you switch back to amber). Widgets, notifications and the focus heatmap follow the accent.
- Bottom tab bar: Tasks, Calendar, Focus, Settings.
- Home-screen widgets rebuilt: the Today widget now scrolls and lists every task for the day (tap the ring to complete, tap the row to open), and there is a new slim "Add a task" widget.
- Today's focus: pick up to three tasks to plan your day, shown at the top of the list.
- Sunday review card: tasks done, focus time and best streak for the past week.
- Optional quick-add notification with a text box for the shade and lock screen (Settings > Tasks).
- Sync with a computer through a shared folder (`cadence-sync.json`, see docs/SYNC.md). Every task now has an identity and a last-changed time, and deletions are remembered so they reach the other device. Existing tasks are upgraded automatically.
- First-run tutorial: the swipe step now uses a real task row you can drag.

- Tab bar redone as one floating glass ribbon: four evenly spaced pages (icon over label) with a lighter capsule that glides to the open page.
- Page changes now cross-fade with a gentle scale (new page eases up from 95% after a short beat, old page fades and shrinks away); each page keeps its scroll position. Settings sub-pages slide more softly.
- About: "Built with" credits list, and a note that the design is inspired by Cresto (Apache-2.0).

## 2.1.0

- Settings rebuilt as organised pages (Appearance, Tasks, Reminders, Phone calendar, Backup and restore, Permissions) with an About page, help, and a live "how Cadence understands you" guide.
- First-run tutorial: type a task, swipe a real practice task row, calendar and focus, and permissions.
- New app icon: a notepad with a checked box.
- Microphone button in the new-task sheet.
- Tighter list margins.
- Swipe right completes a task in one pull. Swipe left rests open on four boxes: Edit, Snooze, Focus, Delete.
- Backups now include focus sessions and settings; older backups still import; a backup from a newer app is refused instead of half-read.
- Reminders: shown late, once, if the phone was off at the time; a 30-minute safety net re-arms alarms; the priority card falls back to drawing directly if the system refuses its service; task notifications can no longer collide with focus notifications; background failures can no longer crash the app.
- Release signing moved out of the repository (see docs/RELEASING.md). License: PolyForm Noncommercial 1.0.0.

## 2.0.1

- Glass home-screen widget with add and complete.
- Focus tab: Pomodoro and freestyle, tags, goals, Insights heatmap; link a task by swiping left.
- Task duration, streaks for repeating tasks, change-by-typing in the editor, calendar search and a new calendar look, snooze sheet, "open the app on" setting.

## 1.x

- First releases: parser, reminders, priority card, swipe actions, calendar, backup.
