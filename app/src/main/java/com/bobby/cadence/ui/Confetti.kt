package com.bobby.cadence.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private class Piece(
    val angle: Float, val speed: Float, val spin: Float, val size: Float, val color: Color, val round: Boolean,
)

/**
 * A short burst of confetti from the lower middle of the screen, drawn natively (no library).
 * Colours come from the accent so it always matches the theme. [onDone] fires when the animation ends.
 */
@Composable
fun ConfettiBurst(modifier: Modifier = Modifier, origin: Offset? = null, scale: Float = 1f, onDone: () -> Unit) {
    val accent = C.Accent
    val pieces = remember {
        val rnd = Random(System.nanoTime())
        val palette = listOf(accent, lerp(accent, Color.White, 0.5f), Color(0xFFFFFFFF), lerp(accent, Color(0xFFF2B04A), 0.5f), Color(0xFF8E8E8F))
        List((70 * scale).toInt().coerceAtLeast(20)) {
            Piece(
                angle = (-Math.PI / 2 + (rnd.nextFloat() - 0.5f) * 1.9f).toFloat(),
                speed = (520f + rnd.nextFloat() * 760f) * scale,
                spin = (rnd.nextFloat() - 0.5f) * 720f,
                size = 7f + rnd.nextFloat() * 8f,
                color = palette[rnd.nextInt(palette.size)],
                round = rnd.nextBoolean(),
            )
        }
    }
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        t.animateTo(1f, tween((1700 * (if (scale < 1f) 0.7f else 1f)).toInt(), easing = LinearEasing))
        onDone()
    }
    Canvas(modifier) {
        val secs = t.value * 1.7f
        val origin = origin ?: Offset(size.width / 2f, size.height * 0.78f)
        val gravity = 1500f
        pieces.forEach { p ->
            val x = origin.x + cos(p.angle) * p.speed * secs * 0.9f
            val y = origin.y + sin(p.angle) * p.speed * secs + 0.5f * gravity * secs * secs
            val fade = (1f - ((t.value - 0.65f) / 0.35f).coerceIn(0f, 1f))
            val c = p.color.copy(alpha = fade)
            rotate(p.spin * secs, Offset(x, y)) {
                if (p.round) drawCircle(c, p.size / 2f, Offset(x, y))
                else drawRect(c, Offset(x - p.size / 2f, y - p.size / 4f), androidx.compose.ui.geometry.Size(p.size, p.size / 2f))
            }
        }
    }
}
