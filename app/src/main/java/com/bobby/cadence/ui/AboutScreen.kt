package com.bobby.cadence.ui

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.LocalDate

const val REPO_URL = "https://github.com/bobby-99/cadence"

/** Where people can write about the app. One place, so it is easy to change. */
const val CONTACT_EMAIL = "cadence.helpdesk@atomicmail.io"

private fun mailUs(ctx: android.content.Context) =
    launchOrToast(
        ctx, "No email app found",
        Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$CONTACT_EMAIL")).putExtra(Intent.EXTRA_SUBJECT, "Cadence"),
    )

private fun openUrl(ctx: android.content.Context, url: String) =
    launchOrToast(ctx, "No browser found", Intent(Intent.ACTION_VIEW, Uri.parse(url)))

private fun buildNumber(ctx: android.content.Context): String = try {
    "build " + androidx.core.content.pm.PackageInfoCompat.getLongVersionCode(ctx.packageManager.getPackageInfo(ctx.packageName, 0))
} catch (e: Exception) {
    ""
}

// ---------------------------------------------------------------------------------------------
// About
// ---------------------------------------------------------------------------------------------

@Composable
fun AboutPage(back: () -> Unit, onOpen: (SPage) -> Unit) {
    val ctx = LocalContext.current
    var showLog by remember { mutableStateOf(false) }
    if (showLog) {
        val lines = remember { com.bobby.cadence.data.ActivityLog.read(ctx) }
        AlertDialog(
            onDismissRequest = { showLog = false },
            containerColor = C.SurfaceHi,
            confirmButton = { TextButton(onClick = { showLog = false }) { Text("Close", color = C.Accent) } },
            dismissButton = if (lines.isEmpty()) null else ({
                TextButton(onClick = {
                    val send = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(android.content.Intent.EXTRA_SUBJECT, "Cadence activity")
                        putExtra(android.content.Intent.EXTRA_TEXT, com.bobby.cadence.data.ActivityLog.toCsv(lines.asReversed()))
                    }
                    try { ctx.startActivity(android.content.Intent.createChooser(send, "Share activity").addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (e: Exception) {}
                }) { Text("Share as CSV", color = C.Accent) }
            }),
            title = { Text("Recent activity", color = C.Text) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (lines.isEmpty()) Text("Nothing yet. Tasks you finish, reopen, skip or delete are listed here with where it came from.", color = C.Dim, style = MaterialTheme.typography.bodyMedium)
                    lines.forEach { Text(it, color = C.Dim, style = MaterialTheme.typography.bodySmall) }
                }
            },
        )
    }
    SettingsPage("About", back, Glyph.INFO, header = false) {
        // hero
        Column(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
            AppHero(112.dp)
            Text("Cadence", color = C.Text, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.ExtraBold, modifier = Modifier.padding(top = 10.dp))
            Text("Version ${appVersion(ctx)}  ·  ${buildNumber(ctx)}", color = C.Faint, style = MaterialTheme.typography.bodySmall)
            Text(
                "Just the tasks that matter, said the way you'd say them.",
                color = C.Dim, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 4.dp),
            )
        }

        // philosophy
        SGroup(title = "Philosophy") {
            row { Principle("One job, done well", "Cadence is a to-do list and nothing else. Projects are optional, and only projects have steps. No accounts, no cloud. What is left out is a feature too.") }
            row { Principle("Say it, don't fill it in", "Type \"call mom tomorrow 6pm !!\" and the date, time, repeat and priority are worked out for you. Forms are there when you want them, not when you need them.") }
            row { Principle("Quiet until it matters", "A reminder that shows up on time, every time. A card when you are using the phone, a notification when you are not. Never louder than it has to be.") }
            row { Principle("Yours, and only yours", "Everything lives on your phone. No ads, no tracking, no network. Back it up whenever you like, take it anywhere.") }
        }

        // every row: a title and one short line under it, nothing on the right, so the rows line up evenly
        SGroup(title = "Project") {
            row { NavRow("Source code", hint = "github.com/bobby-99/cadence") { openUrl(ctx, REPO_URL) } }
            row { NavRow("Report a problem or suggest something", hint = "Opens a new issue on GitHub") { openUrl(ctx, "$REPO_URL/issues/new/choose") } }
            row { NavRow("Email us", hint = CONTACT_EMAIL) { mailUs(ctx) } }
            row { NavRow("Check for updates", hint = "You have ${appVersion(ctx)}. Opens the releases page") { openUrl(ctx, "$REPO_URL/releases/latest") } }
            row { NavRow("Release notes", hint = "What changed in each version") { openUrl(ctx, "$REPO_URL/releases") } }
            row { NavRow("Recent activity", hint = "A private list on this phone of what changed your tasks") { showLog = true } }
            row { NavRow("Support Cadence", hint = "Buy me a coffee. Free, and never asked for") { openUrl(ctx, "https://buymeacoffee.com/ichotu") } }
            row { NavRow("Support with UPI", hint = "India: opens your UPI app") { openUrl(ctx, "upi://pay?pa=ichotudev@naviaxis&pn=Cadence&cu=INR") } }
            row { NavRow("Licence", hint = "GNU GPL v3") { openUrl(ctx, "$REPO_URL/blob/main/LICENSE") } }
        }

        SGroup(title = "Credits") {
            row { NavRow("Built with", hint = "Libraries and licences") { onOpen(SPage.BUILT_WITH) } }
        }

        Text(
            "Free for personal use. Not for sale, and not for use in a business.\nTypefaces: Manrope, Google Sans and Google Sans Flex, all under the SIL Open Font Licence 1.1.\nMade by Bobby.",
            color = C.Faint, style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        )
    }
}

@Composable
private fun Principle(title: String, text: String) = BodyRow {
    Text(title, color = C.Text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
    Text(text, color = C.Dim, style = MaterialTheme.typography.bodyMedium)
}

// ---------------------------------------------------------------------------------------------
// Parsing guide
// ---------------------------------------------------------------------------------------------

private class Technique(val title: String, val about: String, val examples: List<String>)

private val TECHNIQUES = listOf(
    Technique(
        "Dates and times",
        "Say it the way you would to a person. Words, weekdays, calendar dates and \"in 45 mins\" all work.",
        listOf("Call mom tomorrow 6pm", "Taxes dec 15 5pm", "Stretch in 45 mins"),
    ),
    Technique(
        "Quick times",
        "A dot works as well as a colon, so 8.30 means 8:30 and 21.45 means 21:45. It has to be a real time: 8.75 or 25.30 are left alone, and so are amounts like 2.50 kg. Without \"at\" or am/pm, small hours such as 3.50 are treated as an amount.",
        listOf("Gym tomorrow 21.45", "Call mom at 8.30", "Meeting 5.30 pm"),
    ),
    Technique(
        "Times without a colon",
        "The colon is optional when there is am or pm: 440pm is 4:40 pm, 930am is 9:30 am, and 4 40 pm works too. A time can touch the day: today9pm, mon930am, tue410pm. A bare \"at 18\" is read as 24-hour, so 18:00.",
        listOf("Call mom 440pm", "Gym mon930am", "Pay rent today9pm"),
    ),
    Technique(
        "Days, weeks and months ahead",
        "Say how far ahead in words or numbers: in 3 days, after 2 weeks, in two months, in a month, after 1 year. Numbers up to twelve can be spelled out.",
        listOf("Review after 2 weeks", "Renew in two months"),
    ),
    Technique(
        "Two tasks in one line",
        "Join two tasks with \"and\" when each has its own day or time, and they are added separately: the add box shows both before you save.",
        listOf("Install the gym app today at 18 and workout today at 22"),
    ),
    Technique(
        "Time of day",
        "Words work as well as clock times: morning (8am), noon (1pm), afternoon (3pm), evening (6pm), night (10pm), tonight and end of day. Short forms like mrng, evng and eve are fine too.",
        listOf("Call mom tomorrow evening", "Gym tmrw mrng", "Review notes tonight", "Send the invoice by eod"),
    ),
    Technique(
        "Several tasks at once",
        "Write or say a few sentences and Cadence offers them as a list to add together. \"Add it to my work list\" files the task before it under the project called Work.",
        listOf(
            "At 10am I have a project meeting. Add it to my work list. Submit the weekly report before 3pm and remind me 10 minutes in advance. Go to the gym at 7pm for about 1 hour",
        ),
    ),
    Technique(
        "Repeats",
        "Daily, weekly or monthly, on particular days, or counted from when you finish. Add \"for 2 weeks\" to stop it.",
        listOf(
            "Gym every mon wed fri 7am", "Pay rent every month on the 5th", "Book club every 2nd tuesday",
            "Report every last day of the month", "Pills daily for 2 weeks", "Backup every 3 days after completion",
        ),
    ),
    Technique(
        "Priority",
        "Exclamation marks, p1 to p3, or the word urgent. Medium and High show the priority card.",
        listOf("Submit the form !!!", "Renew passport !!", "Pay the bill urgent"),
    ),
    Technique(
        "Reminders",
        "Ask for exactly the reminder you want, right in the sentence.",
        listOf("Standup every weekday 9:30am remind 10 min before"),
    ),
    Technique(
        "How long it takes",
        "Say how long it will take. It becomes the focus session length and the block in your phone calendar.",
        listOf("Study for 45 min tomorrow 6pm", "Deep work for 2 hours", "Run for 30m at 6am"),
    ),
    Technique(
        "Notes",
        "Everything after // is kept as the note and left out of the title.",
        listOf("Taxes dec 15 5pm urgent // bring the forms"),
    ),
)

@Composable
fun ParsingGuidePage(is24: Boolean, back: () -> Unit) {
    val today = remember { LocalDate.now() }
    var text by remember { mutableStateOf("Call mom tomorrow 6pm !!") }
    SettingsPage("How it understands you", back, Glyph.SEARCH, "Type a task the way you would say it.") {
        Text(
            "Everything you type in the new task box is read like this, live. Colours show what was understood: your accent colour for dates and times, green for repeats, yellow for priority, blue for reminders.",
            color = C.Dim, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(horizontal = 6.dp),
        )
        SGroup(title = "Playground", footer = "Nothing you type here is saved.") {
            row { BodyRow {
                Box(Modifier.fillMaxWidth()) {
                    if (text.isEmpty()) Text("Type a task…", color = C.Faint, style = MaterialTheme.typography.titleLarge)
                    BasicTextField(
                        value = text, onValueChange = { text = it.take(300) },
                        textStyle = MaterialTheme.typography.titleLarge.copy(color = C.Text),
                        cursorBrush = SolidColor(C.Accent),
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = ImeAction.Done),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                val many = remember(text) { com.bobby.cadence.nlp.TaskParser().splitMulti(text) }
                if (many.size >= 2) {
                    Text("${many.size} tasks found", color = C.Accent, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    many.forEach { ParseDemo(it.text, today, is24) }
                } else if (text.isNotBlank()) ParseDemo(text, today, is24)
            } }
        }
        TECHNIQUES.forEach { t ->
            SGroup(title = t.title, footer = t.about) {
                t.examples.forEach { ex ->
                    row { BodyRow { ParseDemo(ex, today, is24) } }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Help
// ---------------------------------------------------------------------------------------------

private val FAQ = listOf(
    "How do I add a task?" to "Tap New task and type it the way you would say it, for example \"call mom tomorrow 6pm !!\". The date, time, repeat and priority are filled in for you. Tap the microphone to say it instead, or More options for the full editor.",
    "How do projects work?" to "Open the menu and tap Projects, then New project. Put a task in one with #name when you type it, or pick it in the editor. Inside a project a task can have steps. Archive a finished project from its page; it stays available under Archived. In the menu you can choose whether project tasks also appear in All tasks and Today.",
    "What is Plan your day?" to "The blue button on Home. Pick the few tasks that matter today and they become a short list. It is optional and can be hidden in Settings, Home page.",
    "What is the Quick Settings tile?" to "Add the Cadence tile to your quick settings panel (pencil icon, then drag it in). Tapping it opens a small add card over whatever app you are in. It never opens Cadence's main screen and needs no extra permission.",
    "Why does Play Protect ask to scan Cadence?" to "Android shows \"App scan recommended\" for apps that are not from the Play Store and that Google has not seen before. Tap Scan app once, then install. A new release is a new file to Google, so it can appear again after an update. Cadence has no internet permission, so it cannot send anything off your phone.",
    "Can I add several tasks at once?" to "Yes. Type or say a few sentences, for example \"call mom at 6pm. pay rent tomorrow. gym at 7am for 1 hour\". Cadence lists what it found; untick any you do not want, or tap Keep as one.",
    "How do I stop Cadence reading a date or time?" to "Type a slash. Everything after it is kept exactly as typed: \"/today call mom\" adds a task called \"today call mom\", and \"buy groceries /9:30 pm\" keeps the time in the title instead of setting it. What comes before the slash is still read. A slash inside a word or number, like 1/2 or and/or, is left alone.",
    "How do I add a widget and change how it looks?" to "Long-press an empty spot on your home screen, tap Widgets and pick Cadence: there is a 2x2 date and to-do widget and a larger list. A Customize widget screen opens when you add one, and again from the widget's own settings (long-press it, then Reconfigure on Android 12 and newer). It sets what is listed, compact rows, the background colour and how see-through it is. On Samsung phones that support it, One UI adds its own blur behind the widget; other phones show it see-through only.",
    "Can a chat assistant fill Cadence for me?" to "Yes. Settings, Backup and restore, Add from JSON. Tap Copy prompt, give the prompt and your notes to the assistant, then paste its answer there. The tasks, projects and steps are added to what you already have; nothing is replaced, and pasting the same text twice adds nothing new.",
    "How do I get the Focus widget, the Focus tile or habits in a widget?" to "Long-press your home screen, tap Widgets and pick Cadence, Focus. The play button starts or pauses a round. For the tile, edit your Quick Settings panel and drag in Focus. To list habits in the Today widget, open its Customize widget screen and switch on Show habits.",
    "Can I play sounds while I focus?" to "Yes. On the Focus page tap the speaker. Rain, waves, fire, brown noise and a ticking clock come with the app, and you can add your own tracks (they loop without a gap). Sound plays while a round is running. Android may stop it if the phone is very short of memory.",
    "A widget did not update or looks out of date. Why?" to "Settings, Appearance, Refresh widgets redraws all of them at once. If it happens often, your phone is limiting Cadence in the background: allow it to run without battery restrictions, and on Xiaomi, Redmi and POCO also turn on Autostart and lock Cadence in the recent apps; on Oppo, Realme, OnePlus and Vivo allow background activity; on Motorola choose Unrestricted for battery. Resizing a widget redraws it too.",
    "Can I use my own font?" to "Yes. Settings, Appearance, Your own font: pick a .ttf or .otf file. It is copied into the app, so it works offline, and the widgets use it too. One file gives one weight; bold text is synthesised from it.",
    "Can I swipe between pages?" to "Yes. On any page, swipe sideways on empty space to move to the next page. On Tasks, swiping right opens the menu.",
    "How do the swipes work?" to "Pull a task to the right to complete it, in one motion. Pull it to the left and it opens on four buttons: Edit, Snooze, Focus and Delete. Tap the row or swipe back to close them. Completing and deleting can be undone for a few seconds.",
    "A reminder did not show. Why?" to "Open Permissions and reliability: it lists everything that can stop a reminder and has a button to fix each one. The usual cause is battery optimisation or, on some phones, a separate \"autostart\" switch.",
    "What is the priority card?" to "For Medium and High priority tasks, a card appears over whatever you are doing, with Done and Snooze. It only appears while the phone is on and unlocked. On the lock screen or with the screen off you get the notification instead, and its Done and Snooze buttons work without unlocking.",
    "How do repeating tasks work?" to "Say it in the sentence: \"every mon wed fri\", \"every month on the 5th\", \"every 3 days after completion\". When you complete one, the next is created. Repeating tasks show a streak, and the notification has a Skip button to jump to the next date.",
    "What is Focus?" to "A timer for deep work, with Pomodoro and freestyle modes. Link a task, pick a tag, and your sessions build up in Insights. The timer keeps running with the app closed.",
    "Can I add a task from another app?" to "Yes. Select text anywhere and choose Cadence from the menu, or use Share and pick Cadence. The add sheet opens with that text filled in.",
    "Is my data synced or uploaded?" to "No. There is no account and no server. Tasks live on this phone. Use Backup and restore to keep a copy, or to move to a new phone.",
    "How do I move to a new phone?" to "Export a backup on the old phone, copy the file across, then Import it on the new one. Tasks, focus history and settings all come with it.",
)

@Composable
fun HelpPage(back: () -> Unit, onOpen: (SPage) -> Unit, onReplayTutorial: () -> Unit) {
    val ctx = LocalContext.current
    SettingsPage("Help", back, Glyph.HELP, "Gestures, tips and the tutorial.") {
        SGroup(title = "Learn") {
            row { NavRow("How Cadence understands you", "Live demos", hint = "Every phrase it knows, with a playground") { onOpen(SPage.PARSING) } }
            row { ActionRow("Replay the tutorial") { onReplayTutorial() } }
        }
        SGroup(title = "Questions") {
            FAQ.forEach { (q, a) -> row { Faq(q, a) } }
        }
        SGroup(title = "Still stuck?") {
            row { NavRow("Ask on GitHub") { openUrl(ctx, "$REPO_URL/issues/new/choose") } }
            row { NavRow("Email us", CONTACT_EMAIL) { mailUs(ctx) } }
        }
    }
}

@Composable
private fun Faq(q: String, a: String) {
    var open by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().clickable { open = !open }.padding(horizontal = 16.dp, vertical = 14.dp).animateContentSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(q, color = C.Text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        if (open) Text(a, color = C.Dim, style = MaterialTheme.typography.bodyMedium)
    }
}

// ---------------------------------------------------------------------------------------------
// Built with
// ---------------------------------------------------------------------------------------------

private class Dep(val name: String, val what: String, val licence: String)

private val DEPS_UI = listOf(
    Dep("Jetpack Compose (BOM 2024.10.01)", "UI, Foundation, Graphics and Animation: the whole interface.", "Apache-2.0"),
    Dep("Material 3", "Sheets, text fields, switches and typography.", "Apache-2.0"),
    Dep("Material Icons Core", "A handful of base icons. The rest are drawn in code.", "Apache-2.0"),
    Dep("Activity Compose 1.9.3", "Hosts the interface and handles the back gesture.", "Apache-2.0"),
    Dep("Lifecycle ViewModel and Runtime Compose 2.8.7", "State that survives rotation and process changes.", "Apache-2.0"),
)
private val DEPS_DATA = listOf(
    Dep("Room 2.6.1", "The on-device task database.", "Apache-2.0"),
    Dep("WorkManager 2.9.1", "Reminders and backups that survive a reboot.", "Apache-2.0"),
    Dep("AndroidX Core KTX 1.13.1", "Android platform helpers.", "Apache-2.0"),
    Dep("KSP", "Generates the Room code at build time.", "Apache-2.0"),
)
private val DEPS_TOOLS = listOf(
    Dep("Kotlin and Coroutines", "The language and its async support.", "Apache-2.0"),
    Dep("Android Gradle Plugin", "Builds the app.", "Apache-2.0"),
)
private val DEPS_ASSETS = listOf(
    Dep("Manrope", "Typeface.", "SIL OFL 1.1"),
    Dep("Google Sans", "Typeface.", "SIL OFL 1.1"),
    Dep("Google Sans Flex", "Typeface.", "SIL OFL 1.1"),
    Dep("Cresto", "Interface design inspiration. No code is shared.", "Apache-2.0"),
)

@Composable
fun BuiltWithPage(back: () -> Unit) {
    SettingsPage("Built with", back, Glyph.INFO, "Every library Cadence depends on.") {
        listOf("Interface" to DEPS_UI, "Storage and system" to DEPS_DATA, "Tooling" to DEPS_TOOLS, "Type and design" to DEPS_ASSETS).forEach { (title, deps) ->
            SGroup(title = title) {
                deps.forEach { d -> row { Principle(d.name, "${d.what} ${d.licence}.") } }
            }
        }
    }
}
