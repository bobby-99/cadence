package com.bobby.cadence.voice

import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.SpeechRecognizer
import java.util.concurrent.FutureTask
import kotlin.math.sqrt

/**
 * Dictation with the offline Parakeet model. Records from the microphone until you stop (or stop talking), then writes it out.
 * Speaks the same listener interface as the phone's own recogniser, so the add box and the mic sheet treat it the same way.
 * The caller makes sure the microphone permission is granted.
 */
class ParakeetDictation(private val ctx: Context) {
    var listener: RecognitionListener? = null
    private val main = Handler(Looper.getMainLooper())
    @Volatile private var recording = false
    @Volatile private var destroyed = false

    fun start() {
        if (recording) return
        recording = true
        destroyed = false
        Thread { run() }.apply { name = "cadence-parakeet"; start() }
    }

    fun stop() { recording = false }

    fun destroy() { destroyed = true; recording = false }

    private fun post(f: RecognitionListener.() -> Unit) {
        main.post { if (!destroyed) listener?.f() }
    }

    private fun fail(code: Int) { recording = false; post { onError(code) } }

    private fun run() {
        val rate = 16_000
        // load the model while you start talking, so nothing you say is lost
        val loader = FutureTask { ParakeetHolder.get(ctx) }
        Thread(loader).start()
        val minBuf = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val rec = try {
            AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(minBuf, rate))
        } catch (e: Exception) { null }
        if (rec == null || rec.state != AudioRecord.STATE_INITIALIZED) {
            rec?.release()
            fail(SpeechRecognizer.ERROR_AUDIO)
            return
        }
        val max = rate * 60
        val all = ShortArray(max)
        var n = 0
        val chunk = ShortArray(rate / 10)
        var floor = 0.01f
        var chunks = 0
        var spoke = false
        var quietChunks = 0
        try {
            rec.startRecording()
            post { onReadyForSpeech(null) }
            while (recording && n + chunk.size <= max) {
                val got = rec.read(chunk, 0, chunk.size)
                if (got <= 0) { fail(SpeechRecognizer.ERROR_AUDIO); return }
                System.arraycopy(chunk, 0, all, n, got)
                n += got
                var sum = 0.0
                for (i in 0 until got) { val v = chunk[i] / 32768f; sum += (v * v).toDouble() }
                val level = sqrt(sum / got).toFloat()
                chunks++
                if (chunks <= 3) floor = maxOf(floor, level * 1.2f)
                val loud = level > maxOf(0.02f, floor * 2.5f)
                post { onRmsChanged((-2f + level * 120f).coerceIn(-2f, 10f)) }
                if (loud) {
                    if (!spoke) post { onBeginningOfSpeech() }
                    spoke = true
                    quietChunks = 0
                } else if (spoke) {
                    quietChunks++
                    if (quietChunks >= 14) recording = false // 1.4 seconds of quiet after speaking: done
                } else if (chunks >= 100) {
                    // nothing said for ten seconds
                    fail(SpeechRecognizer.ERROR_SPEECH_TIMEOUT)
                    return
                }
            }
        } catch (e: Exception) {
            fail(SpeechRecognizer.ERROR_AUDIO)
            return
        } finally {
            try { rec.stop() } catch (e: Exception) { }
            rec.release()
        }
        post { onEndOfSpeech() }
        if (destroyed) return
        if (!spoke || n < rate / 4) { post { onError(SpeechRecognizer.ERROR_NO_MATCH) }; return }
        val engine = try { loader.get() } catch (e: Exception) { null }
        if (engine == null) { post { onError(SpeechRecognizer.ERROR_CLIENT) }; return }
        val text = try {
            val f = FloatArray(n) { all[it] / 32768f }
            engine.transcribe(f, rate)
        } catch (e: Throwable) { "" }
        if (text.isBlank()) { post { onError(SpeechRecognizer.ERROR_NO_MATCH) }; return }
        post {
            onResults(Bundle().apply { putStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION, arrayListOf(text)) })
        }
    }
}
