package com.bobby.cadence.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bobby.cadence.data.Habit
import com.bobby.cadence.data.HabitLogic
import com.bobby.cadence.data.HabitStats
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

/** The habits page in the manner of Loop Habit Tracker: every habit has its own colour, and the last few days are columns of check marks. */
object HabitColors {
    val palette: List<Int> = listOf(
        0xFFD32F2F, 0xFFE64A19, 0xFFF57C00, 0xFFFFA000, 0xFFFBC02D, 0xFFAFB42B, 0xFF689F38, 0xFF388E3C, 0xFF00796B, 0xFF0097A7,
        0xFF0288D1, 0xFF1976D2, 0xFF303F9F, 0xFF5E35B1, 0xFF8E24AA, 0xFFC2185B, 0xFFD81B60, 0xFF6D4C41, 0xFF757575, 0xFF455A64,
    ).map { it.toInt() }

    /** The colour picked for the habit, or one from the palette chosen by its id so that new habits differ. */
    fun raw(h: Habit): Color {
        if (h.color != 0) return Color(h.color)
        val key = if (h.id > 0) h.id else h.position.toLong()
        return Color(palette[key.toInt().mod(palette.size)])
    }

    /** The habit colour nudged until it can be read on [bg] (text and thin marks need about 3:1). */
    fun legible(c: Color, bg: Color): Color {
        val toward = if (bg.luminance() < 0.5f) Color.White else Color.Black
        var x = c
        var i = 0
        while (Contrast.ratio(x, bg) < 3f && i < 12) {
            x = lerp(x, toward, 0.15f)
            i++
        }
        return x
    }
}

/** A thin ring that fills with the habit's score. */
@Composable
fun ScoreRing(score: Float, color: Color, size: Dp = 30.dp, stroke: Dp = 4.dp) {
    val track = C.Divider
    Canvas(Modifier.size(size)) {
        val sw = stroke.toPx()
        val d = this.size.minDimension - sw
        val tl = Offset(sw / 2f, sw / 2f)
        drawArc(track, 0f, 360f, false, tl, Size(d, d), style = Stroke(sw))
        drawArc(color, -90f, 360f * score.coerceIn(0f, 1f), false, tl, Size(d, d), style = Stroke(sw, cap = StrokeCap.Round))
    }
}

/** The list: day columns at the top, one coloured line per habit, tap a box to check that day. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun LoopHabitList(
    habits: List<Habit>,
    byHabit: Map<Long, Map<Long, Int>>,
    today: LocalDate,
    mondayFirst: Boolean,
    sort: Int,
    onSetCount: (Habit, LocalDate, Int) -> Unit,
    onEdit: (Habit) -> Unit,
    tapChecks: Boolean = true,
    oldestFirst: Boolean = false,
    haptics: Boolean = true,
    onOpen: (Habit) -> Unit,
) {
    val ordered = remember(habits, byHabit, today, sort, mondayFirst) {
        when (sort) {
            1 -> habits.sortedBy { it.name.lowercase() }
            2 -> habits.sortedByDescending { HabitStats.scoreNow(it, byHabit[it.id] ?: emptyMap(), today) }
            3 -> habits.sortedByDescending { HabitLogic.streak(it, byHabit[it.id] ?: emptyMap(), today, mondayFirst) }
            else -> habits
        }
    }
    var dayDialog by remember { mutableStateOf<Pair<Habit, LocalDate>?>(null) }
    var confetti by remember { mutableStateOf<androidx.compose.ui.geometry.Offset?>(null) }
    var boxRoot by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    val cells = remember { HashMap<Pair<Long, Long>, androidx.compose.ui.geometry.Offset>() }
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    // every change made here: a small tick, and confetti when it finishes the day
    val act: (Habit, LocalDate, Int) -> Unit = { hb, d, v ->
        val before = byHabit[hb.id]?.get(d.toEpochDay()) ?: 0
        onSetCount(hb, d, v)
        val finishes = v != HabitLogic.SKIPPED && v > 0 && HabitLogic.isDone(hb, v) && !HabitLogic.isDone(hb, before)
        if (haptics) haptic.performHapticFeedback(if (finishes) androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress else androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)
        if (finishes) confetti = cells[hb.id to d.toEpochDay()]?.let { it - boxRoot } ?: androidx.compose.ui.geometry.Offset(Float.NaN, Float.NaN)
    }
    dayDialog?.let { (dh, dd) ->
        val cur = habits.firstOrNull { it.id == dh.id }
        if (cur == null) dayDialog = null
        else HabitDayDialog(cur, dd, today, byHabit[cur.id] ?: emptyMap(), act) { dayDialog = null }
    }
    BoxWithConstraints(Modifier.fillMaxSize().onGloballyPositioned { boxRoot = it.positionInRoot() }) {
        val cell = 46.dp
        val cols = ((maxWidth - 24.dp - 150.dp) / cell).toInt().coerceIn(3, 8)
        Column(Modifier.fillMaxSize().fadeVerticalScroll().padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(Modifier.fillMaxWidth().padding(start = 14.dp, top = 2.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.weight(1f))
                for (i in 0 until cols) {
                    val k = if (oldestFirst) cols - 1 - i else i
                    val d = today.minusDays(k.toLong())
                    Column(Modifier.width(cell), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(d.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()).uppercase(), color = C.Faint, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        Text("${d.dayOfMonth}", color = if (k == 0) C.Text else C.Faint, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
            ordered.forEach { h ->
                val logs = byHabit[h.id] ?: emptyMap()
                val tint = HabitColors.legible(HabitColors.raw(h), C.Group)
                val score = remember(h, logs, today) { HabitStats.scoreNow(h, logs, today) }
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(C.Group).padding(start = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        Modifier.weight(1f).heightIn(min = 64.dp).tapHold(onLongClick = { onEdit(h) }) { onOpen(h) }.padding(end = 6.dp)
                            .semantics { contentDescription = "${h.name}, score ${(score * 100).roundToInt()} percent. Opens the details" },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ScoreRing(score.toFloat(), tint, 28.dp, 4.dp)
                        Spacer(Modifier.width(10.dp))
                        if (HabitGlyphs.isGlyph(h.icon)) { HabitGlyph(h.icon, tint, 20.dp); Spacer(Modifier.width(6.dp)) }
                        Text(
                            (if (h.icon.isNotBlank() && !HabitGlyphs.isGlyph(h.icon)) h.icon + " " else "") + h.name, color = tint,
                            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        )
                    }
                    for (i in 0 until cols) {
                        val k = if (oldestFirst) cols - 1 - i else i
                        val d = today.minusDays(k.toLong())
                        val skipped = HabitLogic.isSkipped(logs, d)
                        val n = if (skipped) 0 else (logs[d.toEpochDay()] ?: 0).coerceAtLeast(0)
                        val done = HabitLogic.isDone(h, n)
                        val state = when { skipped -> "skipped"; done -> "done"; n > 0 -> "$n of ${HabitLogic.goalOf(h)}"; else -> "not done" }
                        Box(
                            Modifier.width(cell).height(64.dp)
                                .onGloballyPositioned { cells[h.id to d.toEpochDay()] = it.positionInRoot() + androidx.compose.ui.geometry.Offset(it.size.width / 2f, it.size.height / 2f) }
                                .tapHold(
                                    onLongClick = {
                                        if (tapChecks) dayDialog = h to d
                                        else if (h.kind == Habit.COUNT) act(h, d, n + 1)
                                        else act(h, d, if (done) 0 else 1)
                                    },
                                ) {
                                    if (!tapChecks) dayDialog = h to d
                                    else if (h.kind == Habit.COUNT) act(h, d, n + 1)
                                    else act(h, d, if (done) 0 else 1)
                                }
                                .semantics { contentDescription = "${h.name}, ${d.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${d.dayOfMonth}: $state" },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (h.kind == Habit.COUNT && !skipped) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        "$n", fontSize = 18.sp, fontWeight = FontWeight.Bold,
                                        color = if (done) tint else if (n > 0) C.Dim else C.Faint.copy(alpha = 0.6f),
                                    )
                                    if (h.unit.isNotBlank()) Text(h.unit.take(7), fontSize = 10.sp, color = if (done) tint else C.Faint, maxLines = 1)
                                }
                            } else when {
                                skipped -> Text("\u00BB", color = C.Faint, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                done -> Text("\u2713", color = tint, fontSize = 24.sp, fontWeight = FontWeight.Normal)
                                else -> Text("\u2715", color = C.Faint.copy(alpha = 0.55f), fontSize = 18.sp)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(60.dp))
        }
        confetti?.let { at ->
            com.bobby.cadence.ui.ConfettiBurst(Modifier.fillMaxSize(), origin = if (at.x.isNaN()) null else at, scale = 0.5f) { confetti = null }
        }
    }
}
