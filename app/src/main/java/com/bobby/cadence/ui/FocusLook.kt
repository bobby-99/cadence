package com.bobby.cadence.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/** A calm countdown: a thin ring with a moving dot, and sixty tick marks around it that dim as time passes. */
@Composable
fun ClockDial(progress: Float, accent: Color, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.aspectRatio(1f), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val c = center
            val stroke = 3.dp.toPx()
            val r = size.minDimension / 2f - 26.dp.toPx()
            drawCircle(Color.White.copy(alpha = 0.16f), radius = r, style = Stroke(stroke))
            if (progress > 0f) {
                drawArc(
                    accent, -90f, 360f * progress.coerceIn(0f, 1f), false,
                    topLeft = Offset(c.x - r, c.y - r), size = Size(2 * r, 2 * r), style = Stroke(stroke, cap = StrokeCap.Round),
                )
            }
            val outer = r + 20.dp.toPx()
            for (i in 0 until 60) {
                val a = Math.toRadians(i * 6.0 - 90.0)
                val major = i % 5 == 0
                val len = if (major) 9.dp.toPx() else 4.5.dp.toPx()
                val passed = i / 60f < progress
                val dx = cos(a).toFloat()
                val dy = sin(a).toFloat()
                drawLine(
                    Color.White.copy(alpha = if (passed) 0.22f else if (major) 0.9f else 0.6f),
                    Offset(c.x + dx * (outer - len), c.y + dy * (outer - len)), Offset(c.x + dx * outer, c.y + dy * outer),
                    strokeWidth = if (major) 2.dp.toPx() else 1.2.dp.toPx(), cap = StrokeCap.Round,
                )
            }
            val ang = Math.toRadians(360.0 * progress.coerceIn(0f, 1f) - 90.0)
            val k = Offset(c.x + cos(ang).toFloat() * r, c.y + sin(ang).toFloat() * r)
            drawCircle(accent.copy(alpha = 0.3f), 13.dp.toPx(), k)
            drawCircle(Color.White, 7.dp.toPx(), k)
        }
        content()
    }
}

/** A round frosted button for the full-screen timer. */
@Composable
fun GlassButton(glyph: Glyph, size: Dp, tint: Color = Color.White, onClick: () -> Unit) {
    Box(
        Modifier.size(size).clip(CircleShape).background(Color.White.copy(alpha = 0.16f))
            .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape).tap(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { GlyphIcon(glyph, tint, size = size * 0.42f) }
}

/** The picture behind the running timer: one file inside the app, so it keeps working if the original is moved or deleted. */
object FocusWall {
    private fun file(ctx: Context) = File(ctx.filesDir, "focus_bg.jpg")

    /** Copies [uri] in, shrunk to at most about 2400 px and turned upright. Returns false when it could not be read. */
    fun saveFrom(ctx: Context, uri: Uri): Boolean = try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        ctx.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (max(bounds.outWidth, bounds.outHeight) / sample > 2400) sample *= 2
        val raw = ctx.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        }
        val turn = try {
            ctx.contentResolver.openInputStream(uri)?.use {
                when (android.media.ExifInterface(it).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION, 1)) {
                    android.media.ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    android.media.ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    android.media.ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        } catch (e: Exception) { 0f }
        if (raw == null) false else {
            val bmp: Bitmap = if (turn == 0f) raw else Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, Matrix().apply { postRotate(turn) }, true)
            file(ctx).outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 88, it) }
            true
        }
    } catch (e: Exception) {
        false
    }

    fun remove(ctx: Context) { try { file(ctx).delete() } catch (e: Exception) { } }

    fun load(ctx: Context): ImageBitmap? = try {
        if (file(ctx).exists()) BitmapFactory.decodeFile(file(ctx).absolutePath)?.asImageBitmap() else null
    } catch (e: Exception) { null }
}

@Composable
fun rememberFocusWallpaper(enabled: Boolean, version: Int): ImageBitmap? {
    val ctx = LocalContext.current
    var bmp by remember(enabled, version) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(enabled, version) {
        bmp = if (!enabled) null else withContext(Dispatchers.IO) { FocusWall.load(ctx) }
    }
    return bmp
}
