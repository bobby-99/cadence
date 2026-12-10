package com.bobby.cadence.voice

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import java.io.File

/** Turns a recording into text. The real one (sherpa-onnx running the Parakeet model) is only compiled in when the engine library is present. */
interface OfflineTranscriber {
    fun transcribe(samples: FloatArray, sampleRate: Int): String
    fun release()
}

/**
 * NVIDIA Parakeet 110M (English), the int8 build for sherpa-onnx: two files, model.int8.onnx (about 126 MB) and tokens.txt.
 * Cadence has no internet access, so the files are downloaded by the person and picked here; they are copied into the app's private storage.
 */
object ParakeetModel {
    const val KEY = "parakeet"
    const val LABEL = "Parakeet 110M (offline, English)"
    const val MODEL_FILE = "model.int8.onnx"
    const val TOKENS_FILE = "tokens.txt"
    const val PAGE = "https://huggingface.co/csukuangfj/sherpa-onnx-nemo-parakeet_tdt_ctc_110m-en-36000-int8/tree/main"

    fun dir(ctx: Context) = File(ctx.filesDir, "models/parakeet-110m")

    fun installed(ctx: Context): Boolean =
        File(dir(ctx), MODEL_FILE).let { it.exists() && it.length() > 50_000_000L } && File(dir(ctx), TOKENS_FILE).let { it.exists() && it.length() > 100L }

    fun sizeMb(ctx: Context): Int = ((File(dir(ctx), MODEL_FILE).length() + File(dir(ctx), TOKENS_FILE).length()) / 1_000_000L).toInt()

    /** True when this build contains the speech engine library at all. */
    val bundled: Boolean get() = ParakeetEngine.bundled

    /** Ready to dictate: the engine is in this build and the files are installed. */
    fun ready(ctx: Context): Boolean = bundled && installed(ctx)

    fun remove(ctx: Context) {
        ParakeetHolder.release()
        dir(ctx).deleteRecursively()
    }

    private fun nameOf(ctx: Context, uri: Uri): String? = try {
        ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c -> if (c.moveToFirst()) c.getString(0) else null }
    } catch (e: Exception) { null }

    /** Copies the picked files in. Returns null when installed, otherwise a short reason. Run off the main thread. */
    fun install(ctx: Context, uris: List<Uri>): String? {
        if (uris.isEmpty()) return null
        val tmp = File(ctx.filesDir, "models/parakeet-110m.tmp")
        tmp.deleteRecursively()
        tmp.mkdirs()
        try {
            var model = false
            var tokens = false
            for (u in uris) {
                val n = (nameOf(ctx, u) ?: "").lowercase()
                val target = when {
                    n == TOKENS_FILE || n.endsWith("tokens.txt") -> TOKENS_FILE
                    n.endsWith(".onnx") -> MODEL_FILE
                    else -> continue
                }
                ctx.contentResolver.openInputStream(u)?.use { input -> File(tmp, target).outputStream().use { input.copyTo(it) } } ?: return "Could not read $n"
                if (target == MODEL_FILE) model = true else tokens = true
            }
            if (!model || !tokens) return "Pick both files: model.int8.onnx and tokens.txt"
            if (File(tmp, MODEL_FILE).length() < 50_000_000L) return "That model file looks too small. It should be about 126 MB (the int8 build)."
            ParakeetHolder.release()
            dir(ctx).deleteRecursively()
            dir(ctx).parentFile?.mkdirs()
            if (!tmp.renameTo(dir(ctx))) return "Could not save the files. Is there enough free space?"
            return null
        } catch (e: Exception) {
            return "Could not copy the files. Is there enough free space?"
        } finally {
            tmp.deleteRecursively()
        }
    }
}

/** Keeps the loaded model in memory for a short while after use (loading takes a second or two), then lets it go. */
object ParakeetHolder {
    private var engine: OfflineTranscriber? = null
    private val main = Handler(Looper.getMainLooper())
    private val drop = Runnable { release() }

    @Synchronized
    fun get(ctx: Context): OfflineTranscriber? {
        main.removeCallbacks(drop)
        if (engine == null) engine = ParakeetEngine.create(ParakeetModel.dir(ctx))
        main.postDelayed(drop, 120_000L)
        return engine
    }

    @Synchronized
    fun release() {
        main.removeCallbacks(drop)
        try { engine?.release() } catch (e: Throwable) { }
        engine = null
    }
}
