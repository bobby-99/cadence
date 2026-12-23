package com.bobby.cadence.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

/** A short tour shown the first time a page is opened: what the page is for and the few gestures that matter. */
object PageIntros {
    class Intro(val title: String, val lines: List<String>)

    fun of(tab: Tab): Intro? = when (tab) {
        Tab.TASKS -> Intro(
            "Your tasks",
            listOf(
                "Tap + to add a task. Dates and times you type, like \"call Sam tomorrow 6pm\", are understood.",
                "Tap a task to open or edit it. The menu button at the top left opens your lists and projects.",
                "Swipe sideways on empty space to move to the next page. The gear is Settings.",
            ),
        )
        Tab.HABITS -> Intro(
            "Your habits",
            listOf(
                "Tap + and choose Yes or No (a tick each day) or Measurable (a number each day, like glasses of water).",
                "Tap a box to check that day. Touch and hold it for more choices. Settings, Habits can swap the two.",
                "Tap a habit's name for its score, history and calendar.",
            ),
        )
        Tab.CALENDAR -> Intro(
            "Your calendar",
            listOf(
                "Switch between Month, Week and Agenda at the top.",
                "Tap a day to see what is on it. Today takes you back to now.",
                "Your tasks and the events from your phone's calendar show together.",
            ),
        )
        Tab.FOCUS -> Intro(
            "Focus",
            listOf(
                "Pick Pomodoro, countdown or an open timer, then press play. A running timer takes the whole screen.",
                "Link a task to a session to see where your time goes.",
                "Lengths, sounds and the wallpaper are in Settings, Focus.",
            ),
        )
        else -> null
    }
}

@Composable
fun PageIntroDialog(tab: Tab, onDone: () -> Unit) {
    val intro = PageIntros.of(tab) ?: return
    Dialog(onDismissRequest = onDone) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(C.SurfaceHi).padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(intro.title, color = C.Text, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            intro.lines.forEach { line ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(Modifier.padding(top = 8.dp).size(6.dp).clip(CircleShape).background(C.Accent))
                    Text(line, color = C.Dim, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                }
            }
            Box(
                Modifier.fillMaxWidth().height(48.dp).clip(CircleShape).accentFill(CircleShape).tap { onDone() },
                contentAlignment = Alignment.Center,
            ) { Text("Got it", color = C.AccentOn, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold) }
        }
    }
}
