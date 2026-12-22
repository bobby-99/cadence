package com.bobby.cadence.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

/** The charts on a habit's page, in the manner of Loop Habit Tracker: overview, score, history, bars, weekdays and best streaks. */

private val CHART_BUCKETS = listOf(Bucket.WEEK, Bucket.MONTH, Bucket.QUARTER, Bucket.YEAR)

private fun bucketCount(b: Bucket): Int = when (b) {
    Bucket.DAY -> 30
    Bucket.WEEK -> 26
    Bucket.MONTH -> 12
    Bucket.QUARTER -> 8
    Bucket.YEAR -> 5
}

private fun bucketLabel(d: LocalDate, b: Bucket): String = when (b) {
    Bucket.DAY, Bucket.WEEK -> d.format(DateTimeFormatter.ofPattern("d MMM", Locale.getDefault()))
    Bucket.MONTH -> d.format(DateTimeFormatter.ofPattern("MMM yy", Locale.getDefault()))
    Bucket.QUARTER -> "Q${(d.monthValue - 1) / 3 + 1} ${d.year % 100}"
    Bucket.YEAR -> "${d.year}"
}

private fun percent(v: Double): String = "${(v * 100).roundToInt()}%"

private fun signedPercent(v: Double): String {
    val p = (v * 100).roundToInt()
    return if (p > 0) "+$p%" else "$p%"
}

@Composable
private fun ChartCard(title: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(C.Card).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(title, color = C.Faint, style = MaterialTheme.typography.labelSmall)
        content()
    }
}

@Composable
private fun BucketChips(selected: Bucket, onSelect: (Bucket) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        CHART_BUCKETS.forEach { b -> Pill(b.label, selected = b == selected, onClick = { onSelect(b) }) }
    }
}

/** Score now, how it moved over the last month and year, and the days done in all. */
@Composable
fun HabitOverview(o: HabitStats.Overview) {
    ChartCard("OVERVIEW") {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            OverviewItem("Score", percent(o.score), C.Accent)
            OverviewItem("Month", signedPercent(o.monthChange), if (o.monthChange < -0.004) C.Dim else C.Done)
            OverviewItem("Year", signedPercent(o.yearChange), if (o.yearChange < -0.004) C.Dim else C.Done)
            OverviewItem("Total", "${o.total}", C.Text)
        }
        Text(
            "The score rises with every repetition and falls slowly when you miss. It rewards doing a habit steadily over doing it in bursts.",
            color = C.Faint, style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun OverviewItem(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, color = color, fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1)
        Text(label, color = C.Faint, style = MaterialTheme.typography.labelSmall)
    }
}

/** The score over time as a line, for the last weeks, months, quarters or years. */
@Composable
fun HabitScoreChart(h: Habit, logs: Map<Long, Int>, today: LocalDate, mondayFirst: Boolean) {
    var bucket by remember { mutableStateOf(Bucket.WEEK) }
    val pts = remember(h, logs, today, bucket, mondayFirst) { HabitStats.scoreSeries(h, logs, today, bucket, bucketCount(bucket), mondayFirst) }
    ChartCard("SCORE") {
        BucketChips(bucket) { bucket = it }
        val line = C.Accent
        val fill = C.Accent.copy(alpha = 0.14f)
        val grid = C.Divider
        Row(Modifier.fillMaxWidth().height(150.dp)) {
            Column(Modifier.fillMaxHeight().width(34.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Text("100%", color = C.Faint, fontSize = 10.sp)
                Text("50%", color = C.Faint, fontSize = 10.sp)
                Text("0%", color = C.Faint, fontSize = 10.sp)
            }
            Canvas(
                Modifier.weight(1f).fillMaxHeight().semantics {
                    contentDescription = "Score chart. Now ${percent(pts.lastOrNull()?.value ?: 0.0)}."
                },
            ) {
                val w = size.width
                val hgt = size.height
                for (i in 0..2) {
                    val y = hgt * i / 2f
                    drawLine(grid, Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
                }
                if (pts.size >= 2) {
                    val dx = w / (pts.size - 1)
                    val path = Path()
                    val area = Path()
                    pts.forEachIndexed { i, p ->
                        val x = dx * i
                        val y = hgt * (1f - p.value.toFloat().coerceIn(0f, 1f))
                        if (i == 0) { path.moveTo(x, y); area.moveTo(x, hgt); area.lineTo(x, y) } else { path.lineTo(x, y); area.lineTo(x, y) }
                    }
                    area.lineTo(w, hgt)
                    area.close()
                    drawPath(area, fill)
                    drawPath(path, line, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    val last = pts.last()
                    drawCircle(line, 4.dp.toPx(), Offset(w, hgt * (1f - last.value.toFloat().coerceIn(0f, 1f))))
                }
            }
        }
        AxisLabels(pts.map { it.start }, bucket, Modifier.padding(start = 34.dp))
    }
}

@Composable
private fun AxisLabels(starts: List<LocalDate>, b: Bucket, modifier: Modifier = Modifier) {
    if (starts.isEmpty()) return
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(bucketLabel(starts.first(), b), color = C.Faint, fontSize = 10.sp)
        if (starts.size > 2) Text(bucketLabel(starts[starts.size / 2], b), color = C.Faint, fontSize = 10.sp)
        Text(bucketLabel(starts.last(), b), color = C.Faint, fontSize = 10.sp)
    }
}

/** How much was done in each week, month, quarter or year, as bars. */
@Composable
fun HabitBarChart(h: Habit, logs: Map<Long, Int>, today: LocalDate, mondayFirst: Boolean) {
    var bucket by remember { mutableStateOf(Bucket.WEEK) }
    val pts = remember(h, logs, today, bucket, mondayFirst) { HabitStats.totals(h, logs, today, bucket, bucketCount(bucket), mondayFirst) }
    val peak = (pts.maxOfOrNull { it.value } ?: 0.0).coerceAtLeast(1.0)
    ChartCard(if (h.kind == Habit.COUNT) "TOTAL ${(h.unit.ifBlank { "COUNT" }).uppercase()}" else "DAYS DONE") {
        BucketChips(bucket) { bucket = it }
        Row(Modifier.fillMaxWidth().height(130.dp)) {
            Column(Modifier.fillMaxHeight().width(34.dp), verticalArrangement = Arrangement.SpaceBetween) {
                Text(peak.roundToInt().toString(), color = C.Faint, fontSize = 10.sp)
                Text("0", color = C.Faint, fontSize = 10.sp)
            }
            val bar = C.Accent
            val now = C.Accent.copy(alpha = 0.55f)
            Canvas(
                Modifier.weight(1f).fillMaxHeight().semantics {
                    contentDescription = "Bar chart. This ${bucket.label.lowercase()}: ${(pts.lastOrNull()?.value ?: 0.0).roundToInt()}."
                },
            ) {
                val n = pts.size
                if (n == 0) return@Canvas
                val slot = size.width / n
                val bw = (slot * 0.62f)
                pts.forEachIndexed { i, p ->
                    val hh = (size.height * (p.value / peak)).toFloat()
                    if (hh > 0f) drawRoundRect(
                        if (i == n - 1) now else bar,
                        Offset(slot * i + (slot - bw) / 2f, size.height - hh), Size(bw, hh), CornerRadius(3.dp.toPx()),
                    )
                    else drawRect(C.Divider, Offset(slot * i + (slot - bw) / 2f, size.height - 1.dp.toPx()), Size(bw, 1.dp.toPx()))
                }
            }
        }
        AxisLabels(pts.map { it.start }, bucket, Modifier.padding(start = 34.dp))
    }
}

/** On which days of the week it is usually done. */
@Composable
fun HabitWeekdayChart(h: Habit, logs: Map<Long, Int>, mondayFirst: Boolean) {
    val totals = remember(h, logs) { HabitStats.weekdayTotals(h, logs) }
    val order = if (mondayFirst) (0..6).toList() else listOf(6, 0, 1, 2, 3, 4, 5)
    val peak = (totals.maxOrNull() ?: 0).coerceAtLeast(1)
    ChartCard("FREQUENCY") {
        Row(Modifier.fillMaxWidth().height(110.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.Bottom) {
            order.forEach { i ->
                Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Bottom) {
                    Text("${totals[i]}", color = C.Dim, fontSize = 10.sp)
                    Box(
                        Modifier.padding(top = 2.dp).width(20.dp).height((70.dp * (totals[i].toFloat() / peak)).coerceAtLeast(2.dp))
                            .clip(RoundedCornerShape(4.dp)).background(if (totals[i] == 0) C.Divider else C.Accent),
                    )
                    Text(
                        java.time.DayOfWeek.of(i + 1).getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                        color = C.Faint, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
    }
}

/** The longest runs, as bars with their dates. */
@Composable
fun HabitBestRuns(h: Habit, logs: Map<Long, Int>, today: LocalDate, mondayFirst: Boolean) {
    val runs = remember(h, logs, today, mondayFirst) { HabitStats.topRuns(h, logs, today, 5, mondayFirst) }
    val unit = when {
        h.schedule == Habit.PER_WEEK -> "week"
        h.schedule == Habit.CUSTOM -> "block"
        else -> "day"
    }
    ChartCard("BEST STREAKS") {
        if (runs.isEmpty()) {
            Text("Streaks show up here once you have done it a few times in a row.", color = C.Faint, style = MaterialTheme.typography.bodySmall)
            return@ChartCard
        }
        val peak = runs.maxOf { it.length }.coerceAtLeast(1)
        val f = DateTimeFormatter.ofPattern("d MMM yy", Locale.getDefault())
        runs.forEach { r ->
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${r.start.format(f)} to ${r.end.format(f)}", color = C.Dim, style = MaterialTheme.typography.labelSmall)
                    Text("${r.length} $unit${if (r.length == 1) "" else "s"}", color = C.Text, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                }
                Box(Modifier.fillMaxWidth().height(8.dp).clip(CircleShape).background(C.Track)) {
                    Box(Modifier.fillMaxWidth(r.length.toFloat() / peak).fillMaxHeight().clip(CircleShape).background(C.Accent))
                }
            }
        }
    }
}

/** A month at a time, with every day coloured by how it went. Tap a day to change it. */
@Composable
fun HabitHistory(h: Habit, logs: Map<Long, Int>, today: LocalDate, mondayFirst: Boolean, onDay: (LocalDate) -> Unit) {
    var month by remember { mutableStateOf(YearMonth.from(today)) }
    ChartCard("HISTORY") {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(44.dp).tap { month = month.minusMonths(1) }.semantics { contentDescription = "Previous month" }, contentAlignment = Alignment.Center) {
                Text("\u2039", color = C.Dim, fontSize = 24.sp)
            }
            Text(
                month.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault())),
                color = C.Text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center, modifier = Modifier.weight(1f),
            )
            val canNext = month.isBefore(YearMonth.from(today))
            Box(Modifier.size(44.dp).tap(enabled = canNext) { month = month.plusMonths(1) }.semantics { contentDescription = "Next month" }, contentAlignment = Alignment.Center) {
                Text("\u203A", color = if (canNext) C.Dim else C.Faint.copy(alpha = 0.4f), fontSize = 24.sp)
            }
        }
        val firstOfMonth = month.atDay(1)
        val lead = if (mondayFirst) firstOfMonth.dayOfWeek.value - 1 else firstOfMonth.dayOfWeek.value % 7
        Row(Modifier.fillMaxWidth()) {
            for (i in 0..6) {
                val dow = if (mondayFirst) i + 1 else if (i == 0) 7 else i
                Text(
                    java.time.DayOfWeek.of(dow).getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                    color = C.Faint, style = MaterialTheme.typography.labelSmall, textAlign = TextAlign.Center, modifier = Modifier.weight(1f),
                )
            }
        }
        val rows = (lead + month.lengthOfMonth() + 6) / 7
        for (r in 0 until rows) {
            Row(Modifier.fillMaxWidth()) {
                for (c in 0..6) {
                    val dayNo = r * 7 + c - lead + 1
                    if (dayNo < 1 || dayNo > month.lengthOfMonth()) {
                        Box(Modifier.weight(1f).height(40.dp))
                        continue
                    }
                    val d = month.atDay(dayNo)
                    val future = d.isAfter(today)
                    val skipped = !future && HabitLogic.isSkipped(logs, d)
                    val n = if (future || skipped) 0 else (logs[d.toEpochDay()] ?: 0)
                    val done = HabitLogic.isDone(h, n)
                    val off = !future && !skipped && !done && !HabitLogic.scheduledOn(h, d)
                    val bg = when {
                        future -> Color.Transparent
                        skipped -> C.Faint.copy(alpha = 0.45f)
                        done -> C.Done
                        n > 0 -> C.Done.copy(alpha = 0.4f)
                        off -> Color.Transparent
                        else -> C.SurfaceTop
                    }
                    val desc = "${d.format(DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.getDefault()))}: " +
                        when { future -> "upcoming"; skipped -> "skipped"; done -> "done"; n > 0 -> "$n"; off -> "not planned"; else -> "not done" }
                    Box(Modifier.weight(1f).height(40.dp), contentAlignment = Alignment.Center) {
                        Box(
                            Modifier.size(34.dp).clip(CircleShape).background(bg)
                                .then(if (d == today) Modifier.border(1.5.dp, C.Accent, CircleShape) else Modifier)
                                .then(if (!future) Modifier.tap { onDay(d) } else Modifier)
                                .semantics { contentDescription = desc },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                "$dayNo", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold,
                                color = when { done -> C.AccentOn; future || off -> C.Faint; else -> C.Dim },
                            )
                        }
                    }
                }
            }
        }
        Text("Green: done. Grey: skipped on purpose. Dark: missed. Plain: not planned.", color = C.Faint, style = MaterialTheme.typography.labelSmall)
    }
}
