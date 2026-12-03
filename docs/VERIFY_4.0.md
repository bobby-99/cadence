# Check before tagging v4.0.0

Install the release APK over your current build after taking a backup (Settings, Backup). The database moves 4 to 5 to 6 and cannot go back.

## Data
- [ ] App opens, existing tasks, focus history and settings are all there
- [ ] Export a backup, import it again: nothing doubles, accent and confetti settings survive

## Home
- [ ] Date large with the time beside it, "n things left today" below, blue Plan your day button (only while no plan exists)
- [ ] Today / Upcoming / Completed headers are larger and separated by a short inset line
- [ ] Top buttons and the + are the same size; nav bar sits a little higher
- [ ] Completing today's last task shows confetti (and not when Confetti is off)
- [ ] Toast ("Completed", "Deleted") is one tidy pill with Undo, and the + lifts above it

## Adding
- [ ] "Call mom tmrw evng", "gym mrng", "lunch at noon" get the right times
- [ ] The multi-task sentence from docs/DEMO_CONTENT.md shows "3 tasks found" and adds 3, "Add it to my work list" lands in Work
- [ ] Keep as one works; unticking a task drops it
- [ ] Quick Settings tile opens a small card over another app (WhatsApp visible behind), never the Cadence main screen
- [ ] Widget add and notification text box also accept several sentences

## Editor
- [ ] New compact editor: date, time, repeat, reminders, takes about, priority, project, phone calendar; save, delete (trash) work
- [ ] Turning Repeat on shows the builder; steps appear for project tasks

## Calendar
- [ ] Today pill sits left of the filter button when another day is selected
- [ ] Marking a repeating task done removes it from today's calendar
- [ ] Add task and Add event from a day; event can also go to the phone calendar

## Focus
- [ ] Tick marks turn blue as the sweep passes them
- [ ] Tap the number on Focus, Short break, Long break, Daily goal: type 42, 1h 30, 1:15; out-of-range is rejected

## Sidebar and projects
- [ ] "Mix into All tasks and Today" switch is obvious and works
- [ ] Project create, archive, restore, delete (tasks kept)

## Reminders
- [ ] High priority task due with the screen off: notification only; after unlock the card appears
- [ ] Tapping a reminder opens the task card inside Cadence

## Appearance
- [ ] Blue, Amber, Green, Custom (shade slider) change the app, widgets, notifications and priority card

## Tutorial and Help
- [ ] Replay the tutorial: Type it step handles multi-task, Around the app lists projects, plan, tile, colours
- [ ] Help has Email us, projects, plan and tile answers; the email address is correct

## Batch E checks
- [ ] Swipe sideways on empty space moves Tasks / Calendar / Focus / Settings
- [ ] Top row and bottom bar sit in the same place on every page
- [ ] `Submit report #work` files into the Work project (app, notification, widget)
- [ ] Quick Settings tile shows new icon; Settings > Tasks > "Add the Quick Settings tile" works
- [ ] Priority card appears during a phone call
- [ ] Rows have no tinted box; completed rows strike title and time
- [ ] Calendar day view shows project name quietly
- [ ] Editor values use full row width; Repeat row has no empty gap

## Final polish checks
- [ ] Tap the circle: check fills, line runs through the title, task moves to Completed; Undo brings it back
- [ ] Fold Today and Upcoming, close and reopen the app: they stay folded
- [ ] Type `Call mom tmrw mrng`: "tmrw" shows as a "Tomorrow" pill and "mrng" as an "8:00 am" pill in the box; backspace works; the task adds as "Call mom"
- [ ] Type `Gym tomorrow 21.45`, `Call mom at 8.30`, `Buy rice 2.50 kg` (no time on the last)
- [ ] Edit task: title is large, bold and in its own box
