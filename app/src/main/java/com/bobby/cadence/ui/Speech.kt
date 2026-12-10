package com.bobby.cadence.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.speech.RecognitionService
import android.speech.RecognitionListener
import android.speech.SpeechRecognizer
import com.bobby.cadence.voice.ParakeetDictation
import com.bobby.cadence.voice.ParakeetModel

/**
 * Which speech recogniser dictation uses. Any app that provides a recognition service shows up here (Google's, or an
 * offline one such as Marmalade). Blank means the phone's own default. Dictation runs inside Cadence, so no system pop-up
 * appears, also not from the widget or the tile.
 */
/** Either the phone's recogniser or the offline Parakeet one, behind the same four calls. */
class Recognizer internal constructor(private val sr: SpeechRecognizer?, private val pk: ParakeetDictation?) {
    fun setRecognitionListener(l: RecognitionListener) { sr?.setRecognitionListener(l); pk?.listener = l }
    fun startListening(intent: Intent) { sr?.startListening(intent); pk?.start() }
    fun stopListening() { sr?.stopListening(); pk?.stop() }
    fun destroy() { sr?.destroy(); pk?.destroy() }
}

object Speech {
    data class Engine(val label: String, val key: String)

    @Suppress("DEPRECATION")
    fun engines(ctx: Context): List<Engine> {
        val pm = ctx.packageManager
        val found = try {
            pm.queryIntentServices(Intent(RecognitionService.SERVICE_INTERFACE), 0)
        } catch (e: Exception) {
            emptyList()
        }
        return found.mapNotNull { ri ->
            val si = ri.serviceInfo ?: return@mapNotNull null
            val name = try { si.applicationInfo?.loadLabel(pm)?.toString() } catch (e: Exception) { null } ?: si.packageName
            Engine(name, ComponentName(si.packageName, si.name).flattenToString())
        }.distinctBy { it.key }.sortedBy { it.label.lowercase() }
    }

    /** The name shown in Settings for the saved choice. */
    fun label(ctx: Context, key: String): String =
        if (key == ParakeetModel.KEY) ParakeetModel.LABEL else if (key.isBlank()) "Phone default" else engines(ctx).firstOrNull { it.key == key }?.label ?: "Phone default"

    /** A recogniser for the chosen engine; falls back to the phone's default when that engine is gone. Null if the phone has none. */
    fun create(ctx: Context, key: String): Recognizer? {
        if (key == ParakeetModel.KEY && ParakeetModel.ready(ctx)) return Recognizer(null, ParakeetDictation(ctx))
        val sr = createSystem(ctx, key)
        return if (sr == null) null else Recognizer(sr, null)
    }

    private fun createSystem(ctx: Context, key: String): SpeechRecognizer? {
        if (key.isNotBlank() && engines(ctx).any { it.key == key }) {
            val cn = ComponentName.unflattenFromString(key)
            if (cn != null) {
                try {
                    return SpeechRecognizer.createSpeechRecognizer(ctx, cn)
                } catch (e: Exception) {
                }
            }
        }
        return try {
            if (SpeechRecognizer.isRecognitionAvailable(ctx)) SpeechRecognizer.createSpeechRecognizer(ctx) else null
        } catch (e: Exception) {
            null
        }
    }
}
