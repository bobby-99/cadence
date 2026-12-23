package com.bobby.cadence.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bobby.cadence.data.Habit
import com.bobby.cadence.data.HabitLogic
import com.bobby.cadence.data.HabitStats
import com.bobby.cadence.data.HabitStats.Bucket
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

/** The cards on a habit's page, laid out like Loop Habit Tracker: overview, score, history, calendar, best streaks and frequency, all in the habit's colour. */

private val CHART_BUCKETS = listOf(Bucket.WEEK, Bucket.MONTH, Bucket.QUARTER, Bucket.YEAR)

private fun scorePoints(b: Bucket): Int = when (b) {
    Bucket.DAY -> 30
    Bucket.WEEK -> 16
    Bucket.MONTH -> 12
    Bucket.QUARTER -> 8
    Bucket.YEAR -> 5
}

private fun barPoints(b: Bucket): Int = when (b) {
    Bucket.DAY -> 14
    Bucket.WEEK -> 12
    Bucket.MONTH -> 12
    Bucket.QUARTER -> 8
    Bucket.YEAR -> 5
}

private fun bucketLabel(d: LocalDate, b: Bucket): String = when (b) {
    Bucket.DAY, Bucket.WEEK -> d.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))
    Bucket.MONTH -> d.format(DateTimeFormatter.ofPattern("MMM", Locale.getDefault()))
    Bucket.QUARTER -> "Q${(d.monthValue - 1) / 3 + 1} ${d.year % 100}"
    Bucket.YEAR -> "${d.year}"
}

private fun percent(v: Double): String = "${(v * 100).roundToInt()}%"

private fun signedPercent(v: Double): String {
    val p = (v * 100).roundToInt()
    return if (p > 0) "+$p%" else "$p%"
}

@Composable
private fun LoopCard(title: String, tint: Color, trailing: (@Composable () -> Unit)? = null, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(C.Card).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(title, color = tint, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
            trailing?.invoke()
        }
        content()
    }
}

/** "Week ▾": the period of a chart, chosen from a small menu. */
@Composable
private fun BucketMenu(selected: Bucket, onSelect: (Bucket) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier.clip(RoundedCornerShape(10.dp)).tap { open = true }.padding(horizontal = 10.dp, vertical = 8.dp)
                .semantics { contentDescription = "Period: ${selected.label}. Tap to change" },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(selected.label, color = C.Dim, style = MaterialTheme.typography.bodyMedium)
            Text(" \u25BE", color = C.Dim, fontSize = 14.sp)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            CHART_BUCKETS.forEach { b -> DropdownMenuItem(text = { Text(b.label) }, onClick = { onSelect(b); open = false }) }
        }
    }
}

/** A ring with today's score, then the score, how it moved over a month and a year, and the total. */
@Composable
fun HabitOverview(o: HabitStats.Overview, tint: Color) {
    LoopCard("Overview", tint) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            ScoreRing(o.score.toFloat(), tint, 52.dp, 8.dp)
            OverviewItem("Score", percent(o.score), tint)
            OverviewItem("Month", signedPercent(o.monthChange), tint)
            OverviewItem("Year", signedPercent(o.yearChange), tint)
            OverviewItem("Total", "${o.total}", tint)
        }
    }
}

@Composable
private fun OverviewItem(label: String, value: String, tint: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = tint, fontSize = 18.sp, fontWeight = FontWeight.Medium, maxLines = 1)
        Text(label, color = C.Dim, style = MaterialTheme.typography.bodySmall)
    }
}

/** The score over time as a line with a dot for every week, month, quarter or year. */
@Composable
fun HabitScoreChart(h: Habit, logs: Map<Long, Int>, today: LocalDate, mondayFirst: Boolean, tint: Color) {
    var bucket by remember { mutableStateOf(Bucket.WEEK) }
    val pts = remember(h, logs, today, bucket, mondayFirst) { HabitStats.scoreSeries(h, logs, today, bucket, scorePoints(bucket), mondayFirst) }
    LoopCard("Score", tint, trailing = { BucketMenu(bucket) { bucket = it } }) {
        val grid = C.Divider
        val labelColor = C.Faint
        Box(Modifier.fillMaxWidth().height(160.dp)) {
            Canvas(
                Modifier.fillMaxWidth().fillMaxHeight().semantics { contentDescription = "Score chart. Now ${percent(pts.lastOrNull()?.value ?: 0.0)}." },
            ) {
                val w = size.width
                val hgt = size.height
                for (i in 0..4) {
                    val y = hgt * i / 4f
                    drawLine(grid, Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
                }
                if (pts.size >= 2) {
                    val pad = 14.dp.toPx()
                    val dx = (w - 2 * pad) / (pts.size - 1)
                    val path = Path()
                    val xy = pts.mapIndexed { i, p -> Offset(pad + dx * i, hgt * (1f - p.value.toFloat().coerceIn(0f, 1f))) }
                    xy.forEachIndexed { i, o -> if (i == 0) path.moveTo(o.x, o.y) else path.lineTo(o.x, o.y) }
                    drawPath(path, tint, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    xy.forEach { drawCircle(tint, 4.5.dp.toPx(), it) }
                }
            }
            Column(Modifier.fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
                listOf("100%", "75%", "50%", "25%", "0%").forEach { Text(it, color = labelColor, fontSize = 10.sp) }
            }
        }
        AxisLabels(pts.map { it.start }, bucket)
    }
}

@Composable
private fun AxisLabels(starts: List<LocalDate>, b: Bucket) {
    if (starts.isEmpty()) return
    val step = if (starts.size > 9) 3 else if (starts.size > 5) 2 else 1
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        starts.forEachIndexed { i, d -> if (i % step == 0 || i == starts.lastIndex) Text(bucketLabel(d, b), color = C.Faint, fontSize = 10.sp, maxLines = 1) }
    }
}

/** How much was done in each week, month, quarter or year, with the number above each bar. */
@Composable
fun HabitHistoryBars(h: Habit, logs: Map<Long, Int>, today: LocalDate, mondayFirst: Boolean, tint: Color) {
    var bucket by remember { mutableStateOf(Bucket.MONTH) }
    val pts = remember(h, logs, today, bucket, mondayFirst) { HabitStats.totals(h, logs, today, bucket, barPoints(bucket), mondayFirst) }
    val peak = (pts.maxOfOrNull { it.value } ?: 0.0).coerceAtLeast(1.0)
    LoopCard("History", tint, trailing = { BucketMenu(bucket) { bucket = it } }) {
        Row(
            Modifier.fillMaxWidth().height(150.dp)
                .semantics { contentDescription = "History chart. This ${bucket.label.lowercase()}: ${(pts.lastOrNull()?.value ?: 0.0).roundToInt()}." },
            verticalAlignment = Alignment.Bottom,
        ) {
            pts.forEach { p ->
                Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                    if (p.value > 0) Text("${p.value.roundToInt()}", color = tint, fontSize = 10.sp, maxLines = 1)
                    Box(
                        Modifier.padding(top = 2.dp).width(10.dp)
                            .height((112.dp * (p.value / peak).toFloat()).coerceAtLeast(2.dp))
                            .clip(RoundedCornerShape(topStart = 2.dp, topEnd = 2.dp)).background(if (p.value > 0) tint else C.Divider),
                    )
                }
            }
        }
        Row(Modifier.fillMaxWidth()) {
            val every = if (pts.size > 9) 2 else 1
            pts.forEachIndexed { i, p ->
                Text(
                    if (i % every == 0) bucketLabel(p.start, bucket) else "", color = C.Faint, fontSize = 9.sp, maxLines = 1,
                    textAlign = TextAlign.Center, modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

/** Weeks as columns with the days of the month in the boxes; coloured days were done. Tap a day to change it. */
@Composable
fun HabitCalendar(h: Habit, logs: Map<Long, Int>, today: LocalDate, mondayFirst: Boolean, tint: Color, onDay: (LocalDate) -> Unit) {
    LoopCard("Calendar", tint) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val box = 26.dp
            val gap = 3.dp
            val weeks = ((maxWidth - 34.dp) / (box + gap)).toInt().coerceIn(8, 26)
            val lastWeek = HabitLogic.weekStart(today, mondayFirst)
            val firstWeek = lastWeek.minusWeeks((weeks - 1).toLong())
            Column(verticalArrangement = Arrangement.spacedBy(gap)) {
                // month names above the first week of each month
                Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                    var prevMonth = -1
                    for (w in 0 until weeks) {
                        val d = firstWeek.plusWeeks(w.toLong())
                        val label = if (d.monthValue != prevMonth) d.month.getDisplayName(TextStyle.SHORT, Locale.getDefault()) else ""
                        prevMonth = d.monthValue
                        Box(Modifier.width(box)) { Text(label, color = C.Faint, fontSize = 10.sp, maxLines = 1, softWrap = false) }
                    }
                }
                for (r in 0..6) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                            for (w in 0 until weeks) {
                                val d = firstWeek.plusWeeks(w.toLong()).plusDays(r.toLong())
                                if (d.isAfter(today)) { Box(Modifier.size(box)); continue }
                                val skipped = HabitLogic.isSkipped(logs, d)
                                val n = if (skipped) 0 else (logs[d.toEpochDay()] ?: 0)
                                val done = HabitLogic.isDone(h, n)
                                val bg = when {
                                    skipped -> C.Faint.copy(alpha = 0.45f)
                                    done -> tint
                                    n > 0 -> tint.copy(alpha = 0.45f)
                                    else -> C.SurfaceTop
                                }
                                val desc = "${d.format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.getDefault()))}: " +
                                    when { skipped -> "skipped"; done -> "done"; n > 0 -> "$n"; else -> "not done" }
                                Box(
                                    Modifier.size(box).clip(RoundedCornerShape(5.dp)).background(bg).tap { onDay(d) }.semantics { contentDescription = desc },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        "${d.dayOfMonth}", fontSize = 10.sp, fontWeight = FontWeight.Medium,
                                        color = if (done) Contrast.readableOn(tint) else C.Dim, maxLines = 1,
                                    )
                                }
                            }
                        }
                        val dow = if (mondayFirst) r + 1 else if (r == 0) 7 else r
                        Text(
                            java.time.DayOfWeek.of(dow).getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                            color = C.Faint, fontSize = 10.sp, maxLines = 1, modifier = Modifier.padding(start = 6.dp),
                        )
                    }
                }
            }
        }
        Text("Tap a day to mark it done, count it, skip it or clear it.", color = C.Faint, style = MaterialTheme.typography.labelSmall)
    }
}

/** The longest runs as bars, with the dates on each side and the length inside. */
@Composable
fun HabitBestStreaks(h: Habit, logs: Map<Long, Int>, today: LocalDate, mondayFirst: Boolean, tint: Color) {
    val runs = remember(h, logs, today, mondayFirst) { HabitStats.topRuns(h, logs, today, 10, mondayFirst) }
    LoopCard("Best streaks", tint) {
        if (runs.isEmpty()) {
            Text("Streaks show up here once you have done it a few times in a row.", color = C.Faint, style = MaterialTheme.typography.bodySmall)
            return@LoopCard
        }
        val peak = runs.maxOf { it.length }.coerceAtLeast(1)
        val f = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.getDefault())
        runs.forEach { r ->
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(r.start.format(f), color = C.Dim, fontSize = 11.sp, maxLines = 1, textAlign = TextAlign.End, modifier = Modifier.width(78.dp))
                Box(Modifier.weight(1f).padding(horizontal = 6.dp), contentAlignment = Alignment.Center) {
                    Box(
                        Modifier.fillMaxWidth((r.length.toFloat() / peak).coerceAtLeast(0.14f)).height(26.dp).clip(RoundedCornerShape(3.dp))
                            .background(if (r.length == peak) tint else tint.copy(alpha = 0.35f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text("${r.length}", color = if (r.length == peak) Contrast.readableOn(tint) else C.Text, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                    }
                }
                Text(r.end.format(f), color = C.Dim, fontSize = 11.sp, maxLines = 1, modifier = Modifier.width(78.dp))
            }
        }
    }
}

/** On which days of the week it is done, month by month: a bigger dot means more. */
@Composable
fun HabitFrequency(h: Habit, logs: Map<Long, Int>, today: LocalDate, mondayFirst: Boolean, tint: Color) {
    val months = 12
    val cells = remember(h, logs, today, mondayFirst) {
        // [weekday row][month column] = days done
        val grid = Array(7) { IntArray(months) }
        val firstMonth = today.withDayOfMonth(1).minusMonths((months - 1).toLong())
        for ((day, v) in logs) {
            if (v <= 0 || !HabitLogic.isDone(h, v)) continue
            val d = LocalDate.ofEpochDay(day)
            if (d.isBefore(firstMonth) || d.isAfter(today)) continue
            val col = (d.year - firstMonth.year) * 12 + d.monthValue - firstMonth.monthValue
            val row = if (mondayFirst) d.dayOfWeek.value - 1 else d.dayOfWeek.value % 7
            if (col in 0 until months) grid[row][col]++
        }
        grid
    }
    val peak = cells.maxOf { it.maxOrNull() ?: 0 }.coerceAtLeast(1)
    LoopCard("Frequency", tint) {
        for (r in 0..6) {
            Row(Modifier.fillMaxWidth().height(24.dp), verticalAlignment = Alignment.CenterVertically) {
                for (c in 0 until months) {
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        val v = cells[r][c]
                        val dot = (4 + 14 * (v.toFloat() / peak)).dp
                        Box(Modifier.size(dot).clip(CircleShape).background(if (v == 0) C.Divider else tint.copy(alpha = 0.35f + 0.65f * v / peak)))
                    }
                }
                val dow = if (mondayFirst) r + 1 else if (r == 0) 7 else r
                Text(
                    java.time.DayOfWeek.of(dow).getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                    color = C.Faint, fontSize = 10.sp, maxLines = 1, modifier = Modifier.width(34.dp).padding(start = 6.dp),
                )
            }
        }
        Row(Modifier.fillMaxWidth().padding(end = 34.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Last 12 months", color = C.Faint, fontSize = 10.sp)
            Text("Bigger dot: done more often", color = C.Faint, fontSize = 10.sp)
        }
    }
}
