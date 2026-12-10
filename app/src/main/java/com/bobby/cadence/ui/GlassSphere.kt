package com.bobby.cadence.ui

import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

/**
 * The Pomodoro timer: a glass sphere that fills with wavy water as the session runs. [progress] is 0 (empty) to 1 (full).
 * The level glides between the once-a-second updates and a thin line of water always shows, so the idle screen feels alive.
 * With "remove animations" switched on in the phone's settings the waves stand still.
 */
@Composable
fun GlassSphere(progress: Float, accent: Color, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val still = remember {
        try { Settings.Global.getFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f } catch (e: Exception) { false }
    }
    val level by animateFloatAsState(progress.coerceIn(0f, 1f), tween(900, easing = LinearEasing), label = "level")
    val wave by rememberInfiniteTransition(label = "wave").animateFloat(
        0f, 1f, infiniteRepeatable(tween(3600, easing = LinearEasing)), label = "phase",
    )
    Box(modifier.aspectRatio(1f), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val t = if (still) 0f else wave
            val r = size.minDimension / 2f
            val c = center
            val rim = 2.dp.toPx()
            drawCircle(Color(0xFF101012), r, c) // glass body

            val sphere = Path().apply { addOval(Rect(c, r - rim)) }
            clipPath(sphere) {
                val shown = level.coerceAtLeast(0.03f)
                val y = (c.y + r) - (2f * r) * shown
                fun wavePath(amp: Float, wl: Float, phase: Float) = Path().apply {
                    moveTo(c.x - r, c.y + r)
                    var x = c.x - r
                    while (x <= c.x + r + 4f) {
                        lineTo(x, y + amp * sin((x / wl) * 2f * PI.toFloat() + phase))
                        x += 4f
                    }
                    lineTo(c.x + r, c.y + r)
                    close()
                }
                val wl = r * 1.1f
                drawPath(wavePath(r * 0.025f, wl, (t * 2f * PI).toFloat() + 2.1f), accent.copy(alpha = 0.55f))
                drawPath(
                    wavePath(r * 0.035f, wl, (-t * 2f * PI).toFloat()),
                    Brush.verticalGradient(
                        listOf(lerp(accent, Color.White, 0.30f), lerp(accent, Color.Black, 0.30f)),
                        startY = y, endY = c.y + r,
                    ),
                )
            }
            // glass on top: soft highlight, rim, bright arc, small specular
            drawCircle(
                Brush.radialGradient(
                    listOf(Color.White.copy(0.16f), Color.White.copy(0.03f), Color.White.copy(0.08f)),
                    center = Offset(c.x - r * 0.3f, c.y - r * 0.4f), radius = r * 1.8f,
                ),
                r - rim, c,
            )
            drawCircle(Color.White.copy(0.22f), r - 1.dp.toPx(), c, style = Stroke(2.dp.toPx()))
            drawArc(
                Color.White.copy(0.45f), 200f, 50f, false,
                topLeft = Offset(c.x - r * 0.72f, c.y - r * 0.72f), size = Size(r * 1.44f, r * 1.44f),
                style = Stroke(5.dp.toPx(), cap = StrokeCap.Round),
            )
            drawOval(
                Color.White.copy(0.35f),
                topLeft = Offset(c.x + r * 0.42f, c.y - r * 0.62f), size = Size(r * 0.10f, r * 0.05f),
            )
        }
        content()
    }
}
