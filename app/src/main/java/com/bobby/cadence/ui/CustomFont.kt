package com.bobby.cadence.ui

import android.content.Context
import android.graphics.Typeface
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File

/** The person's own font file (.ttf / .otf): copied into the app's private folder so it keeps working offline and survives the picker. */
object CustomFont {
    const val CHOICE = 3
    private const val MAX_BYTES = 20L * 1024 * 1024

    fun file(ctx: Context): File = File(ctx.filesDir, "custom_font.bin")

    /** Copies the picked file in. Returns its display name, or null when it is not a usable font. */
    fun importFrom(ctx: Context, uri: Uri): String? {
        return try {
            val name = ctx.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                if (it.moveToFirst()) it.getString(0) else null
            } ?: "Custom font"
            val tmp = File(ctx.filesDir, "custom_font.tmp")
            ctx.contentResolver.openInputStream(uri)?.use { input ->
                tmp.outputStream().use { out ->
                    val buf = ByteArray(64 * 1024)
                    var total = 0L
                    while (true) {
                        val n = input.read(buf)
                        if (n < 0) break
                        total += n
                        if (total > MAX_BYTES) { tmp.delete(); return null }
                        out.write(buf, 0, n)
                    }
                }
            } ?: return null
            if (!looksLikeFont(tmp)) { tmp.delete(); return null }
            Typeface.createFromFile(tmp)
            val dest = file(ctx)
            dest.delete()
            if (!tmp.renameTo(dest)) { tmp.copyTo(dest, overwrite = true); tmp.delete() }
            name.substringBeforeLast('.')
        } catch (e: Exception) {
            null
        }
    }

    // TrueType (00 01 00 00, "true"), OpenType/CFF ("OTTO") and collections ("ttcf")
    private fun looksLikeFont(f: File): Boolean {
        val head = ByteArray(4)
        val n = f.inputStream().use { it.read(head) }
        if (n < 4) return false
        val s = String(head, Charsets.ISO_8859_1)
        return (head[0] == 0.toByte() && head[1] == 1.toByte() && head[2] == 0.toByte() && head[3] == 0.toByte()) ||
            s == "true" || s == "OTTO" || s == "ttcf"
    }
}
