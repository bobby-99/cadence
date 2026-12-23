package com.bobby.cadence.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Small hand-drawn icons, because the bundled icon set has no media or chart icons. All sized on a 24 unit grid. */
enum class Glyph {
    PLAY, PAUSE, STOP, SKIP, HOURGLASS, TIMER, CHART, TUNE, FOCUS, TASKS,
    GEAR, PLUS, BACK, CLOSE, SORT, CALENDAR, SEARCH, MENU, BELL, INFO, DRIVE, PICTURE, CHECK_CIRCLE, SHARE, LOCK, CHEVRON, HELP, PALETTE,
    FLAG, REPEAT, FOLDER, CLOCK, TRASH, NOTE, SOUND, EXPAND, SHRINK,
}

@Composable
fun GlyphIcon(glyph: Glyph, tint: Color, modifier: Modifier = Modifier, size: Dp = 22.dp, strokeScale: Float = 1f) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val sw = ((w / 11f) * strokeScale).coerceAtLeast(1.2f)
        val line = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
        fun p(x: Float, y: Float) = Offset(x * w, y * h)
        when (glyph) {
            Glyph.PLAY -> drawPath(
                Path().apply { moveTo(w * 0.32f, h * 0.2f); lineTo(w * 0.8f, h * 0.5f); lineTo(w * 0.32f, h * 0.8f); close() },
                tint,
            )
            Glyph.PAUSE -> {
                drawRoundRect(tint, p(0.27f, 0.2f), Size(w * 0.17f, h * 0.6f), CornerRadius(w * 0.06f))
                drawRoundRect(tint, p(0.56f, 0.2f), Size(w * 0.17f, h * 0.6f), CornerRadius(w * 0.06f))
            }
            Glyph.STOP -> drawRoundRect(tint, p(0.24f, 0.24f), Size(w * 0.52f, h * 0.52f), CornerRadius(w * 0.1f))
            Glyph.SKIP -> {
                drawPath(
                    Path().apply { moveTo(w * 0.22f, h * 0.22f); lineTo(w * 0.66f, h * 0.5f); lineTo(w * 0.22f, h * 0.78f); close() },
                    tint,
                )
                drawRoundRect(tint, p(0.7f, 0.22f), Size(w * 0.1f, h * 0.56f), CornerRadius(w * 0.04f))
            }
            Glyph.HOURGLASS -> {
                val glass = Path().apply {
                    moveTo(w * 0.28f, h * 0.1f); lineTo(w * 0.72f, h * 0.1f); lineTo(w * 0.72f, h * 0.26f)
                    lineTo(w * 0.52f, h * 0.5f); lineTo(w * 0.72f, h * 0.74f); lineTo(w * 0.72f, h * 0.9f)
                    lineTo(w * 0.28f, h * 0.9f); lineTo(w * 0.28f, h * 0.74f); lineTo(w * 0.48f, h * 0.5f)
                    lineTo(w * 0.28f, h * 0.26f); close()
                }
                drawPath(glass, tint, style = line)
                drawPath(
                    Path().apply { moveTo(w * 0.36f, h * 0.83f); lineTo(w * 0.64f, h * 0.83f); lineTo(w * 0.5f, h * 0.64f); close() },
                    tint,
                )
                drawLine(tint, p(0.5f, 0.46f), p(0.5f, 0.64f), sw * 0.6f, StrokeCap.Round)
            }
            Glyph.TIMER -> {
                drawCircle(tint, radius = w * 0.34f, center = p(0.5f, 0.56f), style = line)
                drawLine(tint, p(0.5f, 0.56f), p(0.5f, 0.38f), sw, StrokeCap.Round)
                drawLine(tint, p(0.4f, 0.1f), p(0.6f, 0.1f), sw, StrokeCap.Round)
                drawLine(tint, p(0.74f, 0.3f), p(0.8f, 0.24f), sw, StrokeCap.Round)
            }
            Glyph.CHART -> {
                drawRoundRect(tint, p(0.16f, 0.52f), Size(w * 0.17f, h * 0.34f), CornerRadius(w * 0.05f))
                drawRoundRect(tint, p(0.415f, 0.28f), Size(w * 0.17f, h * 0.58f), CornerRadius(w * 0.05f))
                drawRoundRect(tint, p(0.67f, 0.14f), Size(w * 0.17f, h * 0.72f), CornerRadius(w * 0.05f))
            }
            Glyph.TUNE -> {
                drawLine(tint, p(0.14f, 0.3f), p(0.86f, 0.3f), sw, StrokeCap.Round)
                drawLine(tint, p(0.14f, 0.7f), p(0.86f, 0.7f), sw, StrokeCap.Round)
                drawCircle(tint, w * 0.11f, p(0.34f, 0.3f))
                drawCircle(tint, w * 0.11f, p(0.66f, 0.7f))
            }
            Glyph.TASKS -> {
                for (i in 0 until 3) {
                    val y = 0.26f + i * 0.24f
                    drawCircle(tint, radius = w * 0.065f, center = p(0.18f, y))
                    drawLine(tint, p(0.38f, y), p(0.86f, y), sw, StrokeCap.Round)
                }
            }
            Glyph.GEAR -> {
                // a slim gear: six shallow, rounded teeth and a small hole, drawn in a thinner line than the other icons
                val gear = Path()
                val teeth = 6
                for (i in 0 until teeth) {
                    val a = Math.toRadians(i * 360.0 / teeth - 90.0)
                    fun pt(da: Double, r: Float): Offset {
                        val t = a + Math.toRadians(da)
                        return p(0.5f + Math.cos(t).toFloat() * r, 0.5f + Math.sin(t).toFloat() * r)
                    }
                    val s0 = pt(-19.0, 0.31f); val s1 = pt(-13.0, 0.4f); val s2 = pt(13.0, 0.4f); val s3 = pt(19.0, 0.31f)
                    if (i == 0) gear.moveTo(s0.x, s0.y) else gear.lineTo(s0.x, s0.y)
                    gear.lineTo(s1.x, s1.y); gear.lineTo(s2.x, s2.y); gear.lineTo(s3.x, s3.y)
                }
                gear.close()
                val thin = Stroke(sw * 0.75f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                drawPath(gear, tint, style = thin)
                drawCircle(tint, radius = w * 0.1f, center = p(0.5f, 0.5f), style = thin)
            }
            Glyph.PLUS -> {
                drawLine(tint, p(0.5f, 0.2f), p(0.5f, 0.8f), sw, StrokeCap.Round)
                drawLine(tint, p(0.2f, 0.5f), p(0.8f, 0.5f), sw, StrokeCap.Round)
            }
            Glyph.BACK -> drawPath(Path().apply { moveTo(w * 0.62f, h * 0.2f); lineTo(w * 0.32f, h * 0.5f); lineTo(w * 0.62f, h * 0.8f) }, tint, style = Stroke(sw * 1.15f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            Glyph.CHEVRON -> drawPath(Path().apply { moveTo(w * 0.38f, h * 0.2f); lineTo(w * 0.68f, h * 0.5f); lineTo(w * 0.38f, h * 0.8f) }, tint, style = line)
            Glyph.CLOSE -> {
                drawLine(tint, p(0.24f, 0.24f), p(0.76f, 0.76f), sw, StrokeCap.Round)
                drawLine(tint, p(0.76f, 0.24f), p(0.24f, 0.76f), sw, StrokeCap.Round)
            }
            Glyph.SORT -> {
                drawLine(tint, p(0.3f, 0.86f), p(0.3f, 0.14f), sw, StrokeCap.Round)
                drawPath(Path().apply { moveTo(w * 0.14f, h * 0.3f); lineTo(w * 0.3f, h * 0.14f); lineTo(w * 0.46f, h * 0.3f) }, tint, style = line)
                drawLine(tint, p(0.7f, 0.14f), p(0.7f, 0.86f), sw, StrokeCap.Round)
                drawPath(Path().apply { moveTo(w * 0.54f, h * 0.7f); lineTo(w * 0.7f, h * 0.86f); lineTo(w * 0.86f, h * 0.7f) }, tint, style = line)
            }
            Glyph.CALENDAR -> {
                drawRoundRect(tint, p(0.12f, 0.2f), Size(w * 0.76f, h * 0.66f), CornerRadius(w * 0.14f), style = line)
                drawLine(tint, p(0.12f, 0.4f), p(0.88f, 0.4f), sw * 0.8f, StrokeCap.Round)
                drawLine(tint, p(0.34f, 0.1f), p(0.34f, 0.28f), sw, StrokeCap.Round)
                drawLine(tint, p(0.66f, 0.1f), p(0.66f, 0.28f), sw, StrokeCap.Round)
                for (r in 0..1) for (c in 0..2) drawCircle(tint, w * 0.035f, p(0.31f + c * 0.19f, 0.54f + r * 0.16f))
            }
            Glyph.SEARCH -> {
                drawCircle(tint, radius = w * 0.27f, center = p(0.44f, 0.44f), style = line)
                drawLine(tint, p(0.64f, 0.64f), p(0.86f, 0.86f), sw, StrokeCap.Round)
            }
            Glyph.MENU -> {
                drawLine(tint, p(0.16f, 0.28f), p(0.84f, 0.28f), sw, StrokeCap.Round)
                drawLine(tint, p(0.16f, 0.5f), p(0.7f, 0.5f), sw, StrokeCap.Round)
                drawLine(tint, p(0.16f, 0.72f), p(0.56f, 0.72f), sw, StrokeCap.Round)
            }
            Glyph.BELL -> {
                drawPath(
                    Path().apply {
                        moveTo(w * 0.22f, h * 0.7f); lineTo(w * 0.78f, h * 0.7f)
                        cubicTo(w * 0.68f, h * 0.62f, w * 0.7f, h * 0.5f, w * 0.7f, h * 0.42f)
                        cubicTo(w * 0.7f, h * 0.26f, w * 0.6f, h * 0.18f, w * 0.5f, h * 0.18f)
                        cubicTo(w * 0.4f, h * 0.18f, w * 0.3f, h * 0.26f, w * 0.3f, h * 0.42f)
                        cubicTo(w * 0.3f, h * 0.5f, w * 0.32f, h * 0.62f, w * 0.22f, h * 0.7f)
                    },
                    tint, style = line,
                )
                drawLine(tint, p(0.42f, 0.84f), p(0.58f, 0.84f), sw, StrokeCap.Round)
            }
            Glyph.INFO -> {
                drawCircle(tint, radius = w * 0.38f, center = p(0.5f, 0.5f), style = line)
                drawLine(tint, p(0.5f, 0.46f), p(0.5f, 0.68f), sw, StrokeCap.Round)
                drawCircle(tint, w * 0.045f, p(0.5f, 0.32f))
            }
            Glyph.HELP -> {
                drawCircle(tint, radius = w * 0.38f, center = p(0.5f, 0.5f), style = line)
                drawPath(
                    Path().apply {
                        moveTo(w * 0.38f, h * 0.4f)
                        cubicTo(w * 0.38f, h * 0.26f, w * 0.62f, h * 0.26f, w * 0.62f, h * 0.4f)
                        cubicTo(w * 0.62f, h * 0.5f, w * 0.5f, h * 0.5f, w * 0.5f, h * 0.6f)
                    },
                    tint, style = line,
                )
                drawCircle(tint, w * 0.045f, p(0.5f, 0.72f))
            }
            Glyph.DRIVE -> {
                drawPath(
                    Path().apply {
                        moveTo(w * 0.14f, h * 0.56f); lineTo(w * 0.26f, h * 0.24f); lineTo(w * 0.74f, h * 0.24f); lineTo(w * 0.86f, h * 0.56f)
                    },
                    tint, style = line,
                )
                drawRoundRect(tint, p(0.14f, 0.56f), Size(w * 0.72f, h * 0.24f), CornerRadius(w * 0.08f), style = line)
                drawCircle(tint, w * 0.04f, p(0.7f, 0.68f))
            }
            Glyph.PICTURE -> {
                drawRoundRect(tint, p(0.12f, 0.2f), Size(w * 0.76f, h * 0.6f), CornerRadius(w * 0.12f), style = line)
                drawCircle(tint, w * 0.07f, p(0.34f, 0.38f))
                drawPath(Path().apply { moveTo(w * 0.14f, h * 0.7f); lineTo(w * 0.38f, h * 0.52f); lineTo(w * 0.56f, h * 0.66f); lineTo(w * 0.68f, h * 0.56f); lineTo(w * 0.86f, h * 0.7f) }, tint, style = line)
            }
            Glyph.PALETTE -> {
                drawCircle(tint, radius = w * 0.38f, center = p(0.5f, 0.5f), style = line)
                drawCircle(tint, w * 0.06f, p(0.36f, 0.4f))
                drawCircle(tint, w * 0.06f, p(0.52f, 0.3f))
                drawCircle(tint, w * 0.06f, p(0.66f, 0.42f))
            }
            Glyph.CHECK_CIRCLE -> {
                drawCircle(tint, radius = w * 0.38f, center = p(0.5f, 0.5f), style = line)
                drawPath(Path().apply { moveTo(w * 0.34f, h * 0.52f); lineTo(w * 0.45f, h * 0.63f); lineTo(w * 0.67f, h * 0.38f) }, tint, style = line)
            }
            Glyph.SHARE -> {
                drawPath(Path().apply { moveTo(w * 0.3f, h * 0.44f); lineTo(w * 0.2f, h * 0.44f); lineTo(w * 0.2f, h * 0.84f); lineTo(w * 0.8f, h * 0.84f); lineTo(w * 0.8f, h * 0.44f); lineTo(w * 0.7f, h * 0.44f) }, tint, style = line)
                drawLine(tint, p(0.5f, 0.64f), p(0.5f, 0.12f), sw, StrokeCap.Round)
                drawPath(Path().apply { moveTo(w * 0.34f, h * 0.28f); lineTo(w * 0.5f, h * 0.12f); lineTo(w * 0.66f, h * 0.28f) }, tint, style = line)
            }
            Glyph.LOCK -> {
                drawRoundRect(tint, p(0.2f, 0.44f), Size(w * 0.6f, h * 0.42f), CornerRadius(w * 0.1f), style = line)
                drawPath(Path().apply { moveTo(w * 0.32f, h * 0.44f); lineTo(w * 0.32f, h * 0.32f); cubicTo(w * 0.32f, h * 0.1f, w * 0.68f, h * 0.1f, w * 0.68f, h * 0.32f); lineTo(w * 0.68f, h * 0.44f) }, tint, style = line)
            }
            Glyph.FOCUS -> {
                drawCircle(tint, radius = w * 0.4f, center = p(0.5f, 0.5f), style = line)
                drawCircle(tint, radius = w * 0.15f, center = p(0.5f, 0.5f))
            }
            Glyph.FLAG -> {
                drawLine(tint, p(0.28f, 0.12f), p(0.28f, 0.9f), sw, StrokeCap.Round)
                drawPath(Path().apply { moveTo(w * 0.28f, h * 0.18f); lineTo(w * 0.8f, h * 0.18f); lineTo(w * 0.66f, h * 0.36f); lineTo(w * 0.8f, h * 0.54f); lineTo(w * 0.28f, h * 0.54f) }, tint, style = line)
            }
            Glyph.REPEAT -> {
                drawPath(Path().apply { moveTo(w * 0.18f, h * 0.46f); cubicTo(w * 0.18f, h * 0.28f, w * 0.3f, h * 0.24f, w * 0.45f, h * 0.24f); lineTo(w * 0.82f, h * 0.24f) }, tint, style = line)
                drawPath(Path().apply { moveTo(w * 0.7f, h * 0.12f); lineTo(w * 0.82f, h * 0.24f); lineTo(w * 0.7f, h * 0.36f) }, tint, style = line)
                drawPath(Path().apply { moveTo(w * 0.82f, h * 0.54f); cubicTo(w * 0.82f, h * 0.72f, w * 0.7f, h * 0.76f, w * 0.55f, h * 0.76f); lineTo(w * 0.18f, h * 0.76f) }, tint, style = line)
                drawPath(Path().apply { moveTo(w * 0.3f, h * 0.64f); lineTo(w * 0.18f, h * 0.76f); lineTo(w * 0.3f, h * 0.88f) }, tint, style = line)
            }
            Glyph.FOLDER -> drawPath(
                Path().apply {
                    moveTo(w * 0.12f, h * 0.26f); lineTo(w * 0.4f, h * 0.26f); lineTo(w * 0.48f, h * 0.36f)
                    lineTo(w * 0.88f, h * 0.36f); lineTo(w * 0.88f, h * 0.78f); lineTo(w * 0.12f, h * 0.78f); close()
                },
                tint, style = line,
            )
            Glyph.CLOCK -> {
                drawCircle(tint, radius = w * 0.38f, center = p(0.5f, 0.5f), style = line)
                drawPath(Path().apply { moveTo(w * 0.5f, h * 0.3f); lineTo(w * 0.5f, h * 0.5f); lineTo(w * 0.64f, h * 0.58f) }, tint, style = line)
            }
            Glyph.TRASH -> {
                drawLine(tint, p(0.2f, 0.28f), p(0.8f, 0.28f), sw, StrokeCap.Round)
                drawPath(Path().apply { moveTo(w * 0.4f, h * 0.28f); lineTo(w * 0.4f, h * 0.16f); lineTo(w * 0.6f, h * 0.16f); lineTo(w * 0.6f, h * 0.28f) }, tint, style = line)
                drawPath(Path().apply { moveTo(w * 0.28f, h * 0.28f); lineTo(w * 0.32f, h * 0.84f); lineTo(w * 0.68f, h * 0.84f); lineTo(w * 0.72f, h * 0.28f) }, tint, style = line)
            }
            Glyph.SOUND -> {
                // a pair of beamed music notes
                drawCircle(tint, w * 0.12f, p(0.3f, 0.76f))
                drawCircle(tint, w * 0.12f, p(0.72f, 0.68f))
                drawLine(tint, p(0.41f, 0.74f), p(0.41f, 0.26f), sw, StrokeCap.Round)
                drawLine(tint, p(0.83f, 0.66f), p(0.83f, 0.18f), sw, StrokeCap.Round)
                drawLine(tint, p(0.41f, 0.26f), p(0.83f, 0.18f), sw * 1.5f, StrokeCap.Round)
            }
            Glyph.EXPAND -> {
                // four corners pointing outwards: go full screen
                for ((cx, cy, dx, dy) in listOf(listOf(0.2f, 0.2f, 1f, 1f), listOf(0.8f, 0.2f, -1f, 1f), listOf(0.2f, 0.8f, 1f, -1f), listOf(0.8f, 0.8f, -1f, -1f))) {
                    drawLine(tint, p(cx, cy), p(cx + dx * 0.22f, cy), sw, StrokeCap.Round)
                    drawLine(tint, p(cx, cy), p(cx, cy + dy * 0.22f), sw, StrokeCap.Round)
                }
            }
            Glyph.SHRINK -> {
                // four corners pointing inwards: leave full screen
                for ((cx, cy, dx, dy) in listOf(listOf(0.36f, 0.36f, -1f, -1f), listOf(0.64f, 0.36f, 1f, -1f), listOf(0.36f, 0.64f, -1f, 1f), listOf(0.64f, 0.64f, 1f, 1f))) {
                    drawLine(tint, p(cx, cy), p(cx + dx * 0.22f, cy), sw, StrokeCap.Round)
                    drawLine(tint, p(cx, cy), p(cx, cy + dy * 0.22f), sw, StrokeCap.Round)
                }
            }
            Glyph.NOTE -> {
                drawLine(tint, p(0.2f, 0.3f), p(0.8f, 0.3f), sw, StrokeCap.Round)
                drawLine(tint, p(0.2f, 0.5f), p(0.8f, 0.5f), sw, StrokeCap.Round)
                drawLine(tint, p(0.2f, 0.7f), p(0.55f, 0.7f), sw, StrokeCap.Round)
            }
        }
    }
}
