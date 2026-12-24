<div align="center">

<img src="docs/icon.png" width="96" alt="Cadence icon" />

# Cadence

**A quiet to-do app for Android. Type a task the way you'd say it.**

[Website](https://bobby-99.github.io/cadence/)

[![Release](https://img.shields.io/github/v/release/bobby-99/cadence?style=flat-square&color=3B82F6&labelColor=111111)](https://github.com/bobby-99/cadence/releases/latest)
[![Android 8+](https://img.shields.io/badge/Android-8.0%2B-3B82F6?style=flat-square&labelColor=111111&logo=android&logoColor=white)](#install)
[![Kotlin](https://img.shields.io/badge/Kotlin-Compose-3B82F6?style=flat-square&labelColor=111111&logo=kotlin&logoColor=white)](#build)
[![License](https://img.shields.io/badge/license-GPL%20v3-3B82F6?style=flat-square&labelColor=111111)](#license)
[![Offline](https://img.shields.io/badge/no%20account-no%20ads%20no%20network-3B82F6?style=flat-square&labelColor=111111)](PRIVACY.md)

<br />

<img src="docs/screenshots/feature-graphic.png" alt="Cadence screenshots: the task list, adding a task with live highlighting, several tasks at once and the focus timer" />

<img src="docs/screenshots/overview.png" alt="Cadence screenshots: the task list, adding a task with live highlighting, several tasks at once and the focus timer" />


</div>

<br />

Cadence is a free, offline to-do, habit and focus app for Android, for people who want one calm place for their day without an account, ads or a subscription. Write **"Call mom tomorrow evening !!"** and it works out the date, time and priority. It reminds you reliably, and everything stays on your phone.

## See it in action

<p align="center">
<img src="docs/demo/cadence-1-quick-add.gif" width="30%" alt="Typing a task in plain words" />
<img src="docs/demo/cadence-2-many-tasks.gif" width="30%" alt="Several tasks from one sentence" />
<img src="docs/demo/cadence-3-select.gif" width="30%" alt="Selecting several tasks" />
</p>
<p align="center">
<img src="docs/demo/cadence-4-calendar.gif" width="30%" alt="Calendar month, week and agenda" />
<img src="docs/demo/cadence-5-habits.gif" width="30%" alt="Habits with counts" />
<img src="docs/demo/cadence-6-focus.gif" width="30%" alt="Focus timer" />
</p>

**Why it is different**

- **Typing is the interface.** A rules-based parser (no AI, no network) understands dates, times, repeats, durations and several tasks in one sentence.
- **Reminders are treated as the core feature**, not an extra: exact alarms, a safety net that re-arms them, catch-up after a reboot, and a page that shows what is armed.
- **Tasks, habits, calendar and focus in one small app**, all stored on the device, with backups you control.
- **No network permission at all.** You can check it under App info, Permissions.

## Features

| | |
|---|---|
| **Type it, don't fill it in** | "Gym every mon wed fri 7am", "Study for 45 min tomorrow 6pm", "Call mom tmrw evng", "Gym 21.45" (a dot works as a colon). Live highlighting shows what was understood. A mic button is there too. A `/` keeps what follows exactly as typed ("buy groceries /9:30 pm" stays as written). |
| **Several tasks in one go** | Type or say a few sentences ("At 10 I have a meeting. Add it to my work list. Submit the report before 3pm, remind me 10 minutes in advance. Gym at 7pm for an hour.") and Cadence lists the tasks it found to confirm. No AI, no network: it is plain rules on your phone. |
| **Reminders you can trust** | Exact alarms, a catch-up for ones missed while the phone was off, and a safety net that re-arms them every 30 minutes. Mute for a while and quiet hours silence them without hiding them. A priority card over any app while you use the phone (shown after you unlock if it came due while locked), a notification when you don't. Tapping a reminder opens a task card with Done, Snooze and Edit. Done and Snooze work from the lock screen. |
| **Projects** | Group tasks in coloured projects, file one by typing `#work`, give project tasks steps (listed under the task, tick them there), and archive a project when it is finished. Choose whether project tasks also appear in All tasks and Today. |
| **Quick to use** | Tap the circle to complete a task, or swipe right. Swipe left for Edit, Snooze, Focus and Delete, with Undo. Touch and hold to select several for Done, Tomorrow, Priority or Delete. Templates reuse a task you set up once. One search box finds tasks, habits, projects and focus notes. Settings is the gear in the top right of every page. |
| **Nothing lost** | A recycle bin keeps deleted tasks and their steps for 30 days. Typos in search are forgiven, and Undo is nearly everywhere. |
| **Repeats with streaks** | Daily, weekly, monthly, custom, and "after completion". |
| **Calendar** | Month, Week and Agenda (the next 14 days), search, events (optionally written to your phone calendar) and your phone calendar's events alongside your tasks. Touch and hold a task or event in the day list and drag it onto a date to move it, phone calendar included. |
| **Habits** | Check-off or counting habits (glasses, pages, minutes), daily, some days, a number of days a week, or "x times in y days". A Loop-style habit score, History calendar, bar charts by week to year, weekday frequency and best streaks; a check-in grid for the last few days; sort by score or streak; reminders that can repeat through the day; skip a day on purpose. Habit statistics are ported from [Loop Habit Tracker](https://github.com/iSoron/uhabits) (GPL-3.0). |
| **Focus** | A Pomodoro glass sphere that fills with water as you work, and an open timer ring, with exact lengths you can type, tags with their own lengths, a daily goal, a note after each session, one shared settings sheet, ambient sounds (real recordings that fade in, or your own tracks), coloured tags, a chime when a round ends, a full-screen mode on your own wallpaper while it runs, a glass sphere or clock face, a widget, a Quick Settings tile and an Insights heatmap. |
| **Add from anywhere** | A home-screen widget, a Quick Settings tile that opens a small add card over whatever app you are in, a notification text box, and share from any app. Widgets follow your accent colour and can be customised (text size, how many tasks, order, background, blur). |
| **Plan your day** | A calm Home: the date, how much is left, and a "Plan your day" button to pick what matters. Plus a Sunday look back at the week. |
| **Make it yours** | Six themes (AMOLED black, Dark, Graphite, Light, Midnight, Mocha) that can follow the system, and pages you can switch off. Blue, Amber, Green or a custom colour; Manrope, Google Sans, Google Sans Flex, the system font or a font file of your own; confetti when you clear the day (optional). After an update, a short "What's new" card shows once. |
| **Folder sync** | Optional. Devices share one file in a folder you already sync (Syncthing, OneDrive, Google Drive). No server, no account. See [Sync](docs/SYNC.md). |
| **Private by design** | No account, no ads, no network access. Sync is optional and goes only through a folder you choose. Backup and restore to a file, or to a folder automatically. |

<details>
<summary>More screenshots</summary>

<br />

<p align="center">
<img src="docs/screenshots/home.png" width="19%" alt="Task list" />
<img src="docs/screenshots/editor.png" width="19%" alt="Editing a task" />
<img src="docs/screenshots/projects.png" width="19%" alt="Views and projects" />
<img src="docs/screenshots/focus.png" width="19%" alt="Focus timer" />
<img src="docs/screenshots/appearance.png" width="19%" alt="Appearance settings" />
</p>

</details>

On purpose it has no accounts, no collaboration, no cloud sync and no network access. See [what belongs in Cadence](CONTRIBUTING.md#what-belongs-in-cadence).

## Install

1. Download the APK from the [latest release](https://github.com/bobby-99/cadence/releases/latest).
2. Open it. Android asks once to allow installs from your browser or file manager.
3. Follow the short first-run tutorial.

Needs Android 8.0 (API 26) or newer. Updates install over the old version and keep your tasks.

**"App scan recommended" from Google Play Protect.** Android shows this for any app that doesn't come from the Play Store and that Google hasn't seen before; it is not a finding about Cadence. Tap **Scan app** once (the scan takes a few seconds), then install. A new release is a new file to Google, so the prompt can come back after an update. Cadence has no network access, so there is nothing it could send anywhere. You can check that yourself under App info, Permissions.

## Build

JDK 17 and the Android SDK 35, or just open the folder in Android Studio.

```sh
gradle :app:testDebugUnitTest    # tests
gradle :app:assembleRelease      # the APK
```

Without the maintainer's key the build is signed with your debug key, so it installs but won't update the official release. Maintainers: see [docs/RELEASING.md](docs/RELEASING.md).

<details>
<summary>Project layout</summary>

```
app/src/main/java/com/bobby/cadence/
  data/    database, repository, preferences, backup, phone-calendar bridge
  nlp/     the task parser (plain Kotlin, unit tested)
  alarm/   scheduler, notifications, priority card, focus timer
  ui/      Compose screens: home, editor, calendar, focus, settings, tutorial
  widget/  home-screen widgets and the Quick Settings tile
docs/SYNC.md   the sync file format both apps follow
```

</details>

## Roadmap

Cadence is built in phases, and reliability comes first: nothing new ships if it makes reminders, backups or your data less safe.

1. **Reliability** (done): atomic completion, reminder health page, safer restore, reboot handling.
2. **Refine what exists** (done in 4.8): a better editor and quick add, habits, focus, calendar agenda, recycle bin, templates, multi-select, accessibility pass.
3. **Connect the modules**: tasks, habits, calendar and focus working together (for example, time blocks that use a task's planned length).
4. **A personal overview**: weekly and monthly looks back, built only from your own data.

Not planned: cloud accounts, a chatbot, social features, leaderboards or tracking money or workouts. The full list of what belongs and what doesn't is in [CONTRIBUTING](CONTRIBUTING.md#what-belongs-in-cadence).

**Where help is useful:** screenshots for more languages and screen sizes, reports of reminders behaving differently on specific phone brands (include brand, Android version and what the Permissions page says), accessibility feedback (TalkBack, font size) and parser phrases that don't work yet. Open an [issue](https://github.com/bobby-99/cadence/issues/new/choose) with an example.

## Support Cadence

Cadence is free and has no ads. If it is useful to you and you want to help, you can chip in. Nothing is required, and the app never asks.

- [Buy me a coffee](https://buymeacoffee.com/ichotu)
- UPI (India): `ichotudev@naviaxis`, or scan the code below

<img src="docs/support/upi-qr.png" alt="UPI QR code for ichotudev@naviaxis" width="160">

## Contact

Questions, problems or ideas: [cadence.helpdesk@atomicmail.io](mailto:cadence.helpdesk@atomicmail.io), or open an [issue](https://github.com/bobby-99/cadence/issues/new/choose).

## Contributing

Focused bug reports and pull requests are welcome. Read [CONTRIBUTING](CONTRIBUTING.md) first; it's short. Security issues go to [SECURITY](SECURITY.md).

## License

[GNU GPL v3.0 or later](LICENSE): free software. You may use, study, share and change it, and share your changes under the same licence. Parts of the habit statistics are ported from [Loop Habit Tracker](https://github.com/iSoron/uhabits) (GPL-3.0); see [NOTICE](NOTICE). Releases up to 4.8.0 were published under PolyForm Noncommercial 1.0.0; later versions are GPL. Privacy details: [PRIVACY](PRIVACY.md).
