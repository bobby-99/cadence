package com.bobby.cadence.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.bobby.cadence.data.ReleaseNotes

/** "What's new" after an update: one calm card, the changes in plain words, one button. Shown once per update. */
@Composable
fun WhatsNewDialog(entries: List<ReleaseNotes.Entry>, onDone: () -> Unit) {
    if (entries.isEmpty()) return
    Dialog(onDismissRequest = onDone, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val shape = RoundedCornerShape(28.dp)
        Column(
            Modifier
                .padding(horizontal = 20.dp).widthIn(max = 420.dp).fillMaxWidth()
                .clip(shape).background(C.Card).border(1.dp, C.Stroke, shape)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = {})
                .padding(start = 22.dp, end = 22.dp, top = 22.dp, bottom = 16.dp),
        ) {
            Text("WHAT'S NEW", color = C.Accent, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.SemiBold)
            Column(
                Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                entries.forEachIndexed { i, e ->
                    Column(Modifier.padding(top = if (i == 0) 8.dp else 14.dp)) {
                        Text(e.title, color = C.Text, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
                        Text("Version ${e.version}", color = C.Dim, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 2.dp))
                        Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            e.points.forEach { p ->
                                Row(verticalAlignment = Alignment.Top) {
                                    Box(Modifier.padding(top = 8.dp, end = 12.dp).size(6.dp).clip(CircleShape).background(C.Accent))
                                    Text(p, color = C.Text, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }
            Box(
                Modifier.padding(top = 20.dp).fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(26.dp))
                    .accentFill(RoundedCornerShape(26.dp)).tap(onClick = onDone),
                contentAlignment = Alignment.Center,
            ) {
                Text("Got it", color = C.AccentOn, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
