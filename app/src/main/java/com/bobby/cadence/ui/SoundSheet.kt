package com.bobby.cadence.ui

import android.content.Intent
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.bobby.cadence.alarm.FocusSound
import com.bobby.cadence.data.AppSettings

/**
 * Ambient sound for focus: pick one of the built-in sounds or a track from the phone, set the volume, and choose
 * whether to repeat one track or go through the tracks you added. Tapping a track plays it while this sheet is open.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoundSheet(settings: AppSettings, onChange: ((AppSettings) -> AppSettings) -> Unit, onDismiss: () -> Unit) {
    val ctx = LocalContext.current
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val tracks = FocusSound.all(settings)
    val total = tracks.size
    val limit = FocusSound.BUILT_IN.size + FocusSound.MAX_ADDED

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try { ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (e: Exception) { }
            val name = try {
                ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                }
            } catch (e: Exception) { null } ?: "Track"
            onChange { FocusSound.addTrack(it, uri.toString(), name.substringBeforeLast('.')) }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheet,
        containerColor = C.Surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 16.dp)) {
            Row(Modifier.fillMaxWidth().padding(bottom = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Sound", color = C.Text, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Row(
                    Modifier.clip(RoundedCornerShape(50)).background(C.SurfaceHi)
                        .tap { onChange { it.copy(soundRepeat = if (it.soundRepeat == 0) 1 else 0) } }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    GlyphIcon(Glyph.REPEAT, C.Accent, size = 18.dp)
                    Text(if (settings.soundRepeat == 0) "Repeat one" else "Repeat all", color = C.Accent, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
            }

            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(C.SurfaceHi).padding(horizontal = 16.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlyphIcon(Glyph.SOUND, C.Dim, size = 22.dp)
                Slider(
                    value = settings.soundVolume.toFloat(),
                    onValueChange = { v -> onChange { it.copy(soundVolume = v.toInt().coerceIn(0, 100)) } },
                    valueRange = 0f..100f,
                    colors = SliderDefaults.colors(thumbColor = C.Accent, activeTrackColor = C.Accent, inactiveTrackColor = C.SurfaceTop),
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                )
                Text("${settings.soundVolume}%", color = C.Dim, style = MaterialTheme.typography.labelLarge, modifier = Modifier.width(44.dp))
            }

            Column(Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()).padding(top = 10.dp)) {
                SoundRow("No sound", "", settings.soundTrack.isBlank(), null) { onChange { it.copy(soundTrack = "") } }
                tracks.forEach { t ->
                    SoundRow(
                        t.name, if (t.builtIn) "Included" else "", settings.soundTrack == t.id,
                        if (t.builtIn) null else ({ onChange { s -> FocusSound.removeTrack(s, t.id) } }),
                    ) { onChange { it.copy(soundTrack = t.id) } }
                }
            }

            Row(
                Modifier.padding(top = 12.dp).fillMaxWidth().height(52.dp).clip(RoundedCornerShape(26.dp))
                    .background(if (total < limit) C.AccentCard else C.SurfaceHi)
                    .tap { if (total < limit) picker.launch(arrayOf("audio/*")) },
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center,
            ) {
                GlyphIcon(Glyph.PLUS, if (total < limit) C.Accent else C.Faint, size = 20.dp)
                Text(
                    "  Add track  ($total/$limit)", color = if (total < limit) C.Accent else C.Faint,
                    style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                )
            }
            Text(
                "The built-in sounds are made on your phone, so they take no space. Repeat all plays the tracks you added one after another. " +
                    "Sound plays while a focus round is running.",
                color = C.Faint, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 10.dp),
            )
        }
    }
}

@Composable
private fun SoundRow(name: String, note: String, selected: Boolean, onRemove: (() -> Unit)?, onPick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(18.dp))
            .background(if (selected) C.AccentCard else C.Surface)
            .border(1.dp, if (selected) C.AccentLine else C.Stroke, RoundedCornerShape(18.dp))
            .tap(onClick = onPick).padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(C.SurfaceHi), contentAlignment = Alignment.Center) {
            GlyphIcon(Glyph.SOUND, if (selected) C.Accent else C.Dim, size = 20.dp)
        }
        Text(
            name, color = if (selected) C.Accent else C.Text, style = MaterialTheme.typography.titleSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(horizontal = 14.dp),
        )
        if (note.isNotBlank()) Text(note, color = C.Faint, style = MaterialTheme.typography.labelMedium)
        if (onRemove != null) {
            Box(Modifier.size(32.dp).clip(CircleShape).tap(onClick = onRemove), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Close, "Remove $name", tint = C.Dim, modifier = Modifier.size(16.dp))
            }
        }
    }
}
