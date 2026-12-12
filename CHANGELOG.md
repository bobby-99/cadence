# Changelog

Notable changes. Newest first. Versions follow [semantic versioning](https://semver.org): a change to the data format or a removed feature is a major version, a new feature is minor, a fix is patch.

## 4.7.0 (2026-12-12)
- Focus: true full screen while a round runs. The system status and navigation bars hide too (swipe from the edge to show them briefly); pausing brings everything back.
- Focus: the running page is now a calm centred timer: "Focus" label, the timer, and glass stop / pause / skip buttons. Optional own wallpaper (Focus settings, Wallpaper; a copy is kept in the app, not part of backups). Timer look: glass sphere or clock face with tick marks.
- Sounds: the synthesised sounds are gone. Ambient sounds (rain, waves, fire, brown noise, ticking clock) are audio files in `res/raw` (`amb_*`), looped without a gap using chained players; own tracks still work. The sound icon is now music notes, and the Sound and Insights buttons are spaced apart.
- Chimes (`chime_*` in `res/raw`): a sound when a focus round or break ends, and a choice of sound for task and habit reminders (Settings, Reminders, Sound). The default is still the phone's ringtone. Each chosen sound gets its own notification channel, because Android fixes a channel's sound once created.
- Focus tags have colours (tap the dot in the Focus settings). The Focus widget chart is stacked by tag colour and lists the top two tags.
- Widgets: data changes now send only the header picture and reload the list (`partiallyUpdateAppWidget`), and the Today panel is a tinted shape instead of a full-size picture on Android 12+. Full redraws remain for the widget's look, size, accent and the "Refresh widgets" button.

## 4.6.0 (2026-12-11)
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
