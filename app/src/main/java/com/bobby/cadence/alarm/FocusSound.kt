package com.bobby.cadence.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import com.bobby.cadence.data.AppSettings
import java.io.File
import java.io.RandomAccessFile
import java.util.Random
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.abs
import kotlin.math.sin

/**
 * Ambient sound while a focus round runs. The four built-in sounds are made on the phone the first time they are
 * needed (a few seconds of noise saved as a small loop file in the cache), so they add nothing to the app's size.
 * Tracks you add from the phone are played from where they are; Cadence only keeps a link to them.
 */
object FocusSound {
    data class Track(val id: String, val name: String, val builtIn: Boolean)

    val BUILT_IN = listOf(
        Track("b:rain", "Rain", true),
        Track("b:brown", "Brown noise", true),
        Track("b:fire", "Fire", true),
        Track("b:tick", "Ticking clock", true),
    )
    const val MAX_ADDED = 26

    fun added(s: AppSettings): List<Track> = s.soundTracks.split("\n").mapNotNull { line ->
        val i = line.indexOf('\t')
        if (i <= 0) null else Track("u:" + line.substring(0, i), line.substring(i + 1).ifBlank { "Track" }, false)
    }

    fun all(s: AppSettings): List<Track> = BUILT_IN + added(s)

    fun addTrack(s: AppSettings, uri: String, name: String): AppSettings {
        val clean = name.replace('\t', ' ').replace('\n', ' ').trim().ifBlank { "Track" }
        if (added(s).any { it.id == "u:$uri" } || added(s).size >= MAX_ADDED) return s
        val line = "$uri\t$clean"
        return s.copy(soundTracks = if (s.soundTracks.isBlank()) line else s.soundTracks + "\n" + line, soundTrack = "u:$uri")
    }

    fun removeTrack(s: AppSettings, id: String): AppSettings {
        val uri = id.removePrefix("u:")
        val rest = s.soundTracks.split("\n").filter { it.isNotBlank() && it.substringBefore('\t') != uri }
        return s.copy(soundTracks = rest.joinToString("\n"), soundTrack = if (s.soundTrack == id) "" else s.soundTrack)
    }

    // ---- playback ---------------------------------------------------------------------------

    private var player: MediaPlayer? = null
    private var playingId: String = ""
    private var playingRepeat: Int = -1

    /** true while the Sound sheet is open, so a tap on a track can be heard before a session starts */
    @Volatile var previewing: Boolean = false

    @Synchronized
    fun sync(ctx: Context, st: FocusState, s: AppSettings) {
        val running = st.active && st.running && st.phase == 0
        if (s.soundTrack.isBlank() || !(running || previewing)) { release(); return }
        val all = all(s)
        val chosen = all.firstOrNull { it.id == s.soundTrack }
        if (chosen == null) { release(); return }
        val vol = (s.soundVolume / 100f).let { it * it }
        val p = player
        if (p != null && playingId == chosen.id && playingRepeat == s.soundRepeat) {
            try { p.setVolume(vol, vol); if (!p.isPlaying) p.start() } catch (e: Exception) { release() }
            return
        }
        release()
        play(ctx.applicationContext, chosen, s, vol)
    }

    private fun play(ctx: Context, t: Track, s: AppSettings, vol: Float) {
        try {
            val mp = MediaPlayer()
            mp.setAudioAttributes(
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build(),
            )
            if (t.builtIn) mp.setDataSource(SoundSynth.file(ctx, t.id).absolutePath) else mp.setDataSource(ctx, Uri.parse(t.id.removePrefix("u:")))
            val cycle = s.soundRepeat == 1 && !t.builtIn
            mp.isLooping = !cycle
            if (cycle) {
                // repeat all: the tracks you added, one after another, starting with this one
                mp.setOnCompletionListener {
                    val mine = added(s)
                    val next = mine.getOrNull((mine.indexOfFirst { it.id == playingId } + 1) % mine.size.coerceAtLeast(1))
                    release()
                    if (next != null) { playingId = next.id; play(ctx, next, s, vol) }
                }
            }
            mp.setOnErrorListener { _, _, _ -> release(); true }
            mp.setVolume(vol, vol)
            mp.setOnPreparedListener { it.start() }
            mp.prepareAsync()
            player = mp
            playingId = t.id
            playingRepeat = s.soundRepeat
        } catch (e: Exception) {
            release()
        }
    }

    @Synchronized
    fun release() {
        try { player?.setOnCompletionListener(null); player?.release() } catch (e: Exception) { }
        player = null
        playingId = ""
        playingRepeat = -1
    }
}

/** Makes the built-in loops: noise built from random numbers, cross-faded so the seam cannot be heard. */
object SoundSynth {
    private const val RATE = 22050
    private const val SECONDS = 12

    @Synchronized
    fun file(ctx: Context, id: String): File {
        val f = File(ctx.cacheDir, "ambient_${id.removePrefix("b:")}_v1.wav")
        if (f.exists() && f.length() > 1000) return f
        val n = RATE * SECONDS
        val raw = when (id) {
            "b:brown" -> brown(n + FADE)
            "b:rain" -> rain(n + FADE)
            "b:fire" -> fire(n + FADE)
            else -> tick(n)
        }
        val loop = if (id == "b:tick") raw else crossfade(raw, n)
        write(f, loop)
        return f
    }

    private const val FADE = RATE / 2

    private fun normalize(a: FloatArray, peak: Float): FloatArray {
        var m = 1e-6f
        for (v in a) m = max(m, abs(v))
        val k = peak / m
        for (i in a.indices) a[i] *= k
        return a
    }

    private fun brown(n: Int): FloatArray {
        val r = Random(11)
        val a = FloatArray(n)
        var last = 0f
        for (i in 0 until n) {
            last = (last + 0.02f * (r.nextFloat() * 2f - 1f)) / 1.02f
            a[i] = last
        }
        return normalize(a, 0.7f)
    }

    private fun rain(n: Int): FloatArray {
        val r = Random(23)
        val a = FloatArray(n)
        var lp = 0f
        var drop = 0f
        for (i in 0 until n) {
            val w = r.nextFloat() * 2f - 1f
            lp += 0.25f * (w - lp)
            val hiss = (w - lp) * 0.5f
            // an occasional drop: a short bright tick
            if (r.nextInt(900) == 0) drop = 0.4f + r.nextFloat() * 0.5f
            drop *= 0.985f
            a[i] = hiss + drop * (r.nextFloat() * 2f - 1f)
        }
        return normalize(a, 0.6f)
    }

    private fun fire(n: Int): FloatArray {
        val r = Random(37)
        val a = FloatArray(n)
        var low = 0f
        var crackle = 0f
        for (i in 0 until n) {
            low = (low + 0.03f * (r.nextFloat() * 2f - 1f)) / 1.03f
            if (r.nextInt(2500) == 0) crackle = 0.5f + r.nextFloat() * 0.5f
            if (r.nextInt(200) == 0) crackle = max(crackle, 0.15f * r.nextFloat())
            crackle *= 0.9f
            a[i] = low * 2.2f + crackle * (r.nextFloat() * 2f - 1f)
        }
        return normalize(a, 0.65f)
    }

    /** a tick every second and a softer tock in between; exactly [n] samples so it loops cleanly */
    private fun tick(n: Int): FloatArray {
        val r = Random(5)
        val a = FloatArray(n)
        val perSec = RATE
        var i = 0
        while (i < n) {
            val half = (i / (perSec / 2)) % 2 == 1
            val t0 = (i / (perSec / 2)) * (perSec / 2)
            val k = i - t0
            val tt = k / RATE.toFloat()
            val freq = if (half) 1500f else 2100f
            val amp = if (half) 0.45f else 0.8f
            val env = exp(-tt * 90f)
            a[i] = (amp * env * sin(2.0 * PI * freq * tt).toFloat() + 0.25f * env * (r.nextFloat() * 2f - 1f)).toFloat()
            i++
        }
        return normalize(a, 0.7f)
    }

    private fun crossfade(raw: FloatArray, n: Int): FloatArray {
        val out = FloatArray(n)
        for (i in 0 until n) {
            out[i] = if (i < FADE) {
                val t = i / FADE.toFloat()
                raw[i] * t + raw[n + i] * (1f - t)
            } else raw[i]
        }
        return out
    }

    private fun write(f: File, a: FloatArray) {
        val dataLen = a.size * 2
        val tmp = File(f.parentFile, f.name + ".tmp")
        RandomAccessFile(tmp, "rw").use { out ->
            out.setLength(0)
            val h = java.nio.ByteBuffer.allocate(44).order(java.nio.ByteOrder.LITTLE_ENDIAN)
            h.put("RIFF".toByteArray()).putInt(36 + dataLen).put("WAVE".toByteArray()).put("fmt ".toByteArray())
            h.putInt(16).putShort(1).putShort(1).putInt(RATE).putInt(RATE * 2).putShort(2).putShort(16)
            h.put("data".toByteArray()).putInt(dataLen)
            out.write(h.array())
            val body = java.nio.ByteBuffer.allocate(dataLen).order(java.nio.ByteOrder.LITTLE_ENDIAN)
            for (v in a) body.putShort((v.coerceIn(-1f, 1f) * 32767f).toInt().toShort())
            out.write(body.array())
        }
        tmp.renameTo(f)
    }
}
