package com.bobby.cadence.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.bobby.cadence.data.Fmt
import com.bobby.cadence.data.describe
import com.bobby.cadence.nlp.ParsedTask
import com.bobby.cadence.nlp.TaskParser
import com.bobby.cadence.nlp.TokenKind
import java.time.LocalDate

/** The text with every phrase the parser recognised coloured by what it means. */
fun highlightParsed(text: String, parsed: ParsedTask?): AnnotatedString {
    val b = AnnotatedString.Builder(text)
    parsed?.tokens?.forEach { t ->
        if (t.start < 0 || t.end > text.length || t.start >= t.end) return@forEach
        val color = when (t.kind) {
            TokenKind.DATE, TokenKind.TIME -> C.Accent
            TokenKind.REPEAT -> C.Done
            TokenKind.PRIORITY -> C.High
            TokenKind.REMINDER -> C.Low
            TokenKind.NOTE -> C.Faint
        }
        b.addStyle(SpanStyle(color = color, fontWeight = FontWeight.SemiBold), t.start, t.end)
    }
    return b.toAnnotatedString()
}

/** What the parser understood, as short labelled chips. */
fun parsedChips(p: ParsedTask, today: LocalDate, is24: Boolean): List<Pair<String, Color>> {
    val out = ArrayList<Pair<String, Color>>()
    p.date?.let { out += Fmt.date(it, today) to C.Accent }
    p.time?.let { out += Fmt.time(it, is24) to C.Accent }
    p.recurrence?.let { out += "↻ " + it.describe() to C.Accent }
    p.priority?.takeIf { it > 0 }?.let { out += priorityLabel(it) + " priority" to priorityColor(it) }
    p.reminders?.let { r -> if (r.isEmpty()) out += "No reminder" to C.Dim else r.forEach { out += Fmt.offsetLabel(it) to C.Accent } }
    p.durationMin?.let { m -> out += (if (m % 60 == 0) "${m / 60} h" else if (m > 60) "${m / 60} h ${m % 60} min" else "$m min") + " long" to C.Accent }
    p.notes?.takeIf { it.isNotBlank() }?.let { out += "Note: " + it.take(28) to C.Dim }
    return out
}

/** A sentence, highlighted, with the chips of what was understood underneath. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ParseDemo(text: String, today: LocalDate, is24: Boolean, big: Boolean = false) {
    val parser = remember { TaskParser() }
    val parsed = remember(text) { parser.parse(text, null) }
    val chips = remember(parsed, today, is24) { parsedChips(parsed, today, is24) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
            highlightParsed(text, parsed), color = C.Text,
            style = if (big) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleSmall,
        )
        if (chips.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                chips.forEach { (t, c) -> Tag(t, c) }
            }
        }
    }
}

/** The Cadence mark: a white disc with a bold check, the same drawing as the launcher icon. */
@Composable
fun AppMark(size: Dp, tint: Color = Color.White, checkColor: Color = Color(0xFF2F6FED), modifier: Modifier = Modifier) {
    Canvas(modifier.size(size)) {
        val w = this.size.width
        drawCircle(tint, radius = w / 2f)
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(w * 0.29f, w * 0.52f); lineTo(w * 0.44f, w * 0.67f); lineTo(w * 0.72f, w * 0.34f)
        }
        drawPath(path, checkColor, style = Stroke(w * 0.115f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

/** The app icon as a tile: sky-to-royal blue with the mark in the middle. Used on the About page and in the tutorial. */
@Composable
fun AppHero(size: Dp = 104.dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size * 0.26f))
            .background(androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFF63A8FF), Color(0xFF2458E6)))),
        contentAlignment = androidx.compose.ui.Alignment.Center,
    ) {
        AppMark(size * 0.46f)
    }
}
