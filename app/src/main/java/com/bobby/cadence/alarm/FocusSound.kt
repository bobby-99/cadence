package com.bobby.cadence.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import com.bobby.cadence.data.AppSettings

/**
 * Ambient sound while a focus round runs. The built-in sounds are files in res/raw (looked up by name, so a build that
 * lacks one simply does not list it); tracks you add from the phone are played from where they are and Cadence keeps
 * only a link.
 *
 * Loops are gap-free: while one player plays, the next one (the same track again, or the next added track) is already
 * prepared and handed over with setNextMediaPlayer, so there is no silence at the seam, even for mp3 and m4a.
 */
object FocusSound {
    data class Track(val id: String, val name: String, val builtIn: Boolean)

    /** raw file name (no extension) to what people see */
    private val BUILT_IN = listOf(
        "amb_rain" to "Rain",
        "amb_waves" to "Seaside waves",
        "amb_fire" to "Fireplace",
        "amb_brown" to "Brown noise",
        "amb_clock" to "Ticking clock",
    )
    const val MAX_ADDED = 25

    fun builtIn(ctx: Context): List<Track> =
        BUILT_IN.filter { NotifSounds.rawId(ctx, it.first) != 0 }.map { Track("b:" + it.first, it.second, true) }

    fun added(s: AppSettings): List<Track> = s.soundTracks.split("\n").mapNotNull { line ->
        val i = line.indexOf('\t')
        if (i <= 0) null else Track("u:" + line.substring(0, i), line.substring(i + 1).ifBlank { "Track" }, false)
    }

    fun all(ctx: Context, s: AppSettings): List<Track> = builtIn(ctx) + added(s)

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

    private var current: MediaPlayer? = null
    private var pending: MediaPlayer? = null
    private var playingId: String = ""
    private var playingRepeat: Int = -1
    /** bumped on every stop, so a late callback from an old player can tell it is out of date */
    private var gen = 0

    /** true while the Sound sheet is open, so a tap on a track can be heard before a session starts */
    @Volatile var previewing: Boolean = false

    private fun volume(s: AppSettings): Float = (s.soundVolume / 100f).let { it * it }

    @Synchronized
    fun sync(ctx: Context, st: FocusState, s: AppSettings) {
        val running = st.active && st.running && st.phase == 0
        if (s.soundTrack.isBlank() || !(running || previewing)) { release(); return }
        val chosen = all(ctx, s).firstOrNull { it.id == s.soundTrack }
        if (chosen == null) { release(); return }
        val cur = current
        if (cur != null && playingId.isNotEmpty() && playingRepeat == s.soundRepeat && (playingId == chosen.id || startedWith == chosen.id)) {
            val v = volume(s)
            try { cur.setVolume(v, v); pending?.setVolume(v, v); if (!cur.isPlaying && prepared) cur.start() } catch (e: Exception) { release() }
            return
        }
        release()
        begin(ctx.applicationContext, chosen, s)
    }

    /** the track the user picked; [playingId] moves on when "repeat all" goes to the next track */
    private var startedWith: String = ""
    private var prepared = false

    private fun open(ctx: Context, t: Track, s: AppSettings): MediaPlayer? = try {
        val mp = MediaPlayer()
        mp.setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
        if (t.builtIn) {
            val res = NotifSounds.rawId(ctx, t.id.removePrefix("b:"))
            if (res == 0) { mp.release(); null } else {
                ctx.resources.openRawResourceFd(res).use { mp.setDataSource(it.fileDescriptor, it.startOffset, it.length) }
                val v = volume(s); mp.setVolume(v, v)
                mp.setOnErrorListener { _, _, _ -> synchronized(this) { release() }; true }
                mp
            }
        } else {
            mp.setDataSource(ctx, Uri.parse(t.id.removePrefix("u:")))
            val v = volume(s); mp.setVolume(v, v)
            mp.setOnErrorListener { _, _, _ -> synchronized(this) { release() }; true }
            mp
        }
    } catch (e: Exception) {
        null
    }

    private fun begin(ctx: Context, t: Track, s: AppSettings) {
        val g = gen
        val mp = open(ctx, t, s) ?: return
        current = mp
        playingId = t.id
        startedWith = t.id
        playingRepeat = s.soundRepeat
        prepared = false
        mp.setOnPreparedListener { p ->
            synchronized(this) {
                if (g != gen || current !== p) { try { p.release() } catch (e: Exception) { }; return@synchronized }
                prepared = true
                try { p.start() } catch (e: Exception) { release(); return@synchronized }
                watch(ctx, p, t, s, g)
            }
        }
        try { mp.prepareAsync() } catch (e: Exception) { release() }
    }

    /** [p] is playing: line up whatever comes after it and take over when it finishes */
    private fun watch(ctx: Context, p: MediaPlayer, t: Track, s: AppSettings, g: Int) {
        val nextT = nextTrack(ctx, s, t)
        val n = if (nextT != null) open(ctx, nextT, s) else null
        pending = n
        if (n != null) {
            n.setOnPreparedListener { np ->
                synchronized(this) {
                    if (g != gen) { try { np.release() } catch (e: Exception) { }; return@synchronized }
                    if (current === np) { try { np.start() } catch (e: Exception) { } } // p already ended: start it ourselves
                    else try { p.setNextMediaPlayer(np) } catch (e: Exception) { }
                }
            }
            try { n.prepareAsync() } catch (e: Exception) { pending = null }
        }
        p.setOnCompletionListener { done ->
            synchronized(this) {
                if (g != gen) return@synchronized
                try { done.release() } catch (e: Exception) { }
                val np = pending
                if (np == null || nextT == null) { release(); return@synchronized }
                pending = null
                current = np
                playingId = nextT.id
                // the framework started np by itself when the hand-over worked; otherwise it is started when it is prepared
                try { if (!np.isPlaying) np.start() } catch (e: Exception) { }
                watch(ctx, np, nextT, s, g)
            }
        }
    }

    /** repeat one: the same track again. repeat all: the tracks you added, one after another (a built-in sound just loops). */
    private fun nextTrack(ctx: Context, s: AppSettings, t: Track): Track? {
        if (s.soundRepeat == 1 && !t.builtIn) {
            val mine = added(s)
            if (mine.isNotEmpty()) return mine[(mine.indexOfFirst { it.id == t.id } + 1).mod(mine.size)]
        }
        return t
    }

    @Synchronized
    fun release() {
        gen++
        for (p in listOf(current, pending)) {
            try { p?.setOnCompletionListener(null); p?.setOnPreparedListener(null); p?.release() } catch (e: Exception) { }
        }
        current = null
        pending = null
        playingId = ""
        startedWith = ""
        playingRepeat = -1
        prepared = false
    }
}
