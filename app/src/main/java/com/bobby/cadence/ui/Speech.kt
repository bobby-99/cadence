package com.bobby.cadence.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.speech.RecognitionService
import android.speech.SpeechRecognizer

/**
 * Which speech recogniser dictation uses. Any app that provides a recognition service shows up here (Google's, or an
 * offline one such as Marmalade). Blank means the phone's own default. Dictation runs inside Cadence, so no system pop-up
 * appears, also not from the widget or the tile.
 */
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
        if (key.isBlank()) "Phone default" else engines(ctx).firstOrNull { it.key == key }?.label ?: "Phone default"

    private fun badSet(ctx: Context): Set<String> =
        ctx.getSharedPreferences("cadence_speech", Context.MODE_PRIVATE).getStringSet("bad", emptySet()) ?: emptySet()

    /** Engines that were listed by the phone but refused to work for Cadence (many keyboards and assistants only serve the system). */
    fun isBad(ctx: Context, key: String): Boolean = key in badSet(ctx)

    fun markBad(ctx: Context, key: String) {
        if (key.isBlank()) return
        ctx.getSharedPreferences("cadence_speech", Context.MODE_PRIVATE).edit().putStringSet("bad", badSet(ctx) + key).apply()
    }

    /** Plain words for a recogniser error code, so a failing engine says why instead of just "not available". */
    fun errorText(code: Int): String = when (code) {
        SpeechRecognizer.ERROR_NETWORK, SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "needs the internet"
        SpeechRecognizer.ERROR_AUDIO -> "could not use the microphone"
        SpeechRecognizer.ERROR_SERVER -> "had a server problem"
        SpeechRecognizer.ERROR_CLIENT -> "refused the request"
        SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "is missing a permission"
        10 -> "is busy"
        11 -> "disconnected"
        12 -> "does not support this language"
        13 -> "has no language pack for this language yet"
        else -> "failed (code $code)"
    }

    /** Errors that mean the chosen engine itself cannot do the job; worth trying the phone default instead. */
    fun engineFailed(code: Int): Boolean = code != SpeechRecognizer.ERROR_NO_MATCH &&
        code != SpeechRecognizer.ERROR_SPEECH_TIMEOUT && code != SpeechRecognizer.ERROR_RECOGNIZER_BUSY &&
        code != SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS

    /** The request every screen sends: free-form speech in the phone's language, partial results on. */
    fun request(ctx: Context): Intent =
        Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, java.util.Locale.getDefault().toLanguageTag())
            .putExtra(android.speech.RecognizerIntent.EXTRA_CALLING_PACKAGE, ctx.packageName)
            .putExtra(android.speech.RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            .putExtra(android.speech.RecognizerIntent.EXTRA_MAX_RESULTS, 1)

    /** A recogniser for the chosen engine; falls back to the phone's default when that engine is gone. Null if the phone has none. */
    fun create(ctx: Context, key: String): SpeechRecognizer? {
        if (key.isNotBlank() && !isBad(ctx, key) && engines(ctx).any { it.key == key }) {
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
