package com.bobby.cadence.ui

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.bobby.cadence.voice.ParakeetModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Settings, Tasks, Voice input: the row that installs, shows and removes the offline Parakeet model. */
@Composable
fun ParakeetSetupRow() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var open by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var installed by remember { mutableStateOf(ParakeetModel.installed(ctx)) }
    var note by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris: List<Uri> ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        busy = true
        note = null
        scope.launch {
            val err = withContext(Dispatchers.IO) { ParakeetModel.install(ctx, uris) }
            busy = false
            installed = ParakeetModel.installed(ctx)
            note = err ?: "Installed. Choose \"${ParakeetModel.LABEL}\" under Voice input."
        }
    }

    val status = when {
        !ParakeetModel.bundled -> "Not in this build"
        installed -> "Installed, ${ParakeetModel.sizeMb(ctx)} MB"
        else -> "Not installed"
    }
    NavRow(
        "Offline voice model", status,
        "Parakeet 110M, about 126 MB, English only. Works without internet and nothing leaves the phone.",
        glyph = Glyph.FOCUS,
    ) { open = true }

    if (open) {
        AlertDialog(
            onDismissRequest = { if (!busy) open = false },
            containerColor = C.SurfaceHi,
            title = { Text("Offline voice model", color = C.Text) },
            text = {
                Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (!ParakeetModel.bundled) {
                        Text(
                            "This build of Cadence does not contain the speech engine, so the model cannot run. Builds from the Releases page include it.",
                            color = C.Dim, style = MaterialTheme.typography.bodyMedium,
                        )
                    } else {
                        Text(
                            "Parakeet is a small speech model from NVIDIA that runs on your phone. It writes the text after you finish speaking, not while you speak, and it understands English only.",
                            color = C.Dim, style = MaterialTheme.typography.bodyMedium,
                        )
                        Text(
                            "Cadence never goes online, so you bring the model yourself:\n1. Open the download page and save two files: model.int8.onnx (about 126 MB) and tokens.txt.\n2. Tap Choose files here and pick both.\n3. Under Voice input, choose Parakeet 110M.",
                            color = C.Dim, style = MaterialTheme.typography.bodyMedium,
                        )
                        if (busy) Text("Copying the files. This takes a few seconds.", color = C.Accent, style = MaterialTheme.typography.bodyMedium)
                        note?.let { Text(it, color = C.Accent, style = MaterialTheme.typography.bodyMedium) }
                    }
                }
            },
            confirmButton = {
                if (ParakeetModel.bundled) TextButton(enabled = !busy, onClick = { picker.launch(arrayOf("*/*")) }) { Text(if (installed) "Replace files" else "Choose files", color = C.Accent) }
                else TextButton(onClick = { open = false }) { Text("Close", color = C.Accent) }
            },
            dismissButton = {
                Column {
                    if (ParakeetModel.bundled) {
                        TextButton(onClick = {
                            try { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(ParakeetModel.PAGE)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } catch (e: Exception) { }
                        }) { Text("Open download page", color = C.Dim) }
                        if (installed) TextButton(enabled = !busy, onClick = {
                            ParakeetModel.remove(ctx); installed = false; note = "Removed."
                        }) { Text("Remove", color = C.High) }
                        TextButton(onClick = { open = false }) { Text("Close", color = C.Dim) }
                    }
                }
            },
        )
    }
}
