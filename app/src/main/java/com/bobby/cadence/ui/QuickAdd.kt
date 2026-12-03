package com.bobby.cadence.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.SheetValue
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.bobby.cadence.data.AppSettings
import com.bobby.cadence.data.Fmt
import com.bobby.cadence.data.describe
import com.bobby.cadence.nlp.ParsedTask
import com.bobby.cadence.nlp.TaskParser
import com.bobby.cadence.nlp.Token
import com.bobby.cadence.nlp.TokenKind
import com.bobby.cadence.Draft
import kotlinx.coroutines.delay
import java.time.LocalDate

/** One recognised phrase in the input box: where it sits in the typed text and in what is shown (a label can replace the typed words). */
private class PillSeg(val os: Int, val oe: Int, val ts: Int, val te: Int, val kind: TokenKind, val label: String?)

/**
 * The phrases the parser recognised, as pills: "tmrw" is shown as "Tomorrow", "mrng" as "8:00 am".
 * Only the first date, time and repeat phrase get a label; anything else (a length, a reminder) keeps the words typed.
 */
private fun buildPills(tokens: List<Token>, textLen: Int, labelFor: (Token) -> String?): List<PillSeg> {
    val out = ArrayList<PillSeg>()
    var delta = 0
    var lastEnd = 0
    for (t in tokens.sortedBy { it.start }) {
        if (t.start < lastEnd || t.start < 0 || t.end > textLen || t.start >= t.end) continue
        val label = labelFor(t)
        val ts = t.start + delta
        val len = if (label != null) label.length else t.end - t.start
        out += PillSeg(t.start, t.end, ts, ts + len, t.kind, label)
        if (label != null) delta += label.length - (t.end - t.start)
        lastEnd = t.end
    }
    return out
}

private class PillTransform(private val segs: List<PillSeg>) : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val b = AnnotatedString.Builder()
        var pos = 0
        for (g in segs) {
            if (g.oe > text.length) continue
            b.append(text.text.substring(pos, g.os))
            val start = b.length
            b.append(g.label ?: text.text.substring(g.os, g.oe))
            val color = if (g.kind == TokenKind.NOTE) C.Faint else C.Accent
            b.addStyle(SpanStyle(color = color, fontWeight = FontWeight.Medium), start, b.length)
            pos = g.oe
        }
        if (pos <= text.length) b.append(text.text.substring(pos))
        val shown = b.toAnnotatedString()
        val replaced = segs.filter { it.label != null && it.oe <= text.length }
        val map = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                var delta = 0
                for (g in replaced) {
                    when {
                        offset >= g.oe -> delta += (g.te - g.ts) - (g.oe - g.os)
                        offset > g.os -> return g.te.coerceAtMost(shown.length)
                        else -> break
                    }
                }
                return (offset + delta).coerceIn(0, shown.length)
            }
            override fun transformedToOriginal(offset: Int): Int {
                var delta = 0
                for (g in replaced) {
                    when {
                        offset >= g.te -> delta += (g.oe - g.os) - (g.te - g.ts)
                        offset > g.ts -> return g.oe.coerceAtMost(text.length)
                        else -> break
                    }
                }
                return (offset + delta).coerceIn(0, text.length)
            }
        }
        return TransformedText(shown, map)
    }
}

fun draftFromParsed(p: ParsedTask, s: AppSettings, rawTitle: String? = null): Draft {
    val reminders = p.reminders ?: if (p.date != null && s.defaultReminder >= 0) listOf(s.defaultReminder) else emptyList()
    return Draft(
        title = rawTitle ?: p.title,
        notes = p.notes ?: "",
        date = p.date,
        time = p.time,
        priority = p.priority ?: 0,
        reminders = reminders,
        rule = p.recurrence,
        durationMin = p.durationMin,
    )
}

/**
 * When one text holds several tasks ("... at 10. ... before 3pm. ... at 7pm"), the drafts for each of them; otherwise null.
 * A sentence like "add it to my work list" files the task before it under the project with that name.
 */
fun multiDrafts(
    text: String, parser: TaskParser, s: AppSettings, projects: List<com.bobby.cadence.data.Project>,
    defaultDate: LocalDate? = null, defaultProject: String? = null,
): List<Draft>? {
    if (!s.smartParsing) return null
    val items = parser.splitMulti(text)
    if (items.size < 2) return null
    val out = items.mapNotNull { item ->
        val tagged = extractProject(item.text, projects)
        val p = parser.parse(tagged.first, defaultDate)
        if (p.title.isBlank()) return@mapNotNull null
        val named = item.list?.let { n ->
            val key = n.lowercase().replace(Regex("[^\\p{L}\\p{N}]"), "")
            projects.firstOrNull { !it.archived && it.name.lowercase().replace(Regex("[^\\p{L}\\p{N}]"), "") == key }
        }
        val proj = tagged.second ?: named ?: projects.firstOrNull { it.uuid == defaultProject && !it.archived }
        draftFromParsed(p, s).let { it.copy(title = it.title.replace(Regex("\\s{2,}"), " ").trim(), projectUuid = proj?.uuid) }
    }
    return if (out.size >= 2) out else null
}

val ADD_HINTS = listOf(
    "Call mom tomorrow 6pm !!",
    "Pay rent every 1st",
    "Gym every Mon Wed Fri 7am",
    "Submit report by Friday 5pm !!!",
    "Buy milk on the way home",
    "Water the plants every 3 days",
    "Dentist next Tuesday 4:30pm",
    "Read 20 pages tonight",
    "Renew passport on 15 March",
    "Team sync every weekday 10am",
    "Birthday gift for Sam by Saturday !",
    "Take vitamins daily 9am",
)

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun QuickAddSheet(
    defaultDate: LocalDate?,
    initialText: String = "",
    settings: AppSettings,
    is24: Boolean,
    today: LocalDate,
    onDismiss: () -> Unit,
    onAdd: (Draft) -> Unit,
    onMore: (Draft) -> Unit,
    projects: List<com.bobby.cadence.data.Project> = emptyList(),
    defaultProject: String? = null,
    /** adding an event: a block of time with no checkbox, optionally also written to the phone calendar */
    asEvent: Boolean = false,
    phoneCalendarAvailable: Boolean = true,
    /** several tasks typed or spoken at once; null falls back to adding them one by one */
    onAddMany: ((List<Draft>) -> Unit)? = null,
) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val parser = remember { TaskParser() }
    val hint = remember { ADD_HINTS.random() }
    var value by remember { mutableStateOf(TextFieldValue(initialText, TextRange(initialText.length))) }
    val focus = remember { FocusRequester() }

    // "#name" picks a project. The tag is blanked out (same length) so the parser's positions still line up.
    val tagged: Pair<String, com.bobby.cadence.data.Project?> = remember(value.text, projects) { extractProject(value.text, projects) }
    val project = tagged.second ?: projects.firstOrNull { it.uuid == defaultProject && !it.archived }
    val parsed: ParsedTask? = remember(tagged, defaultDate, settings.smartParsing) {
        if (!settings.smartParsing) null else parser.parse(tagged.first, defaultDate)
    }
    val draft: Draft = remember(parsed, tagged, project, defaultDate, settings) {
        val base = if (parsed != null) draftFromParsed(parsed, settings)
        else draftFromParsed(
            ParsedTask(tagged.first.trim(), null, defaultDate, null, null, null, null, emptyList()), settings,
        )
        base.copy(title = base.title.replace(Regex("\\s{2,}"), " ").trim(), projectUuid = project?.uuid)
    }
    val pills: List<PillSeg> = remember(parsed, value.text, today, is24) {
        val toks = if (parsed == null) emptyList() else parsed.tokens
        var dateDone = false; var timeDone = false; var repDone = false
        buildPills(toks, value.text.length) { t ->
            val raw = value.text.substring(t.start, t.end).trim().lowercase()
            when (t.kind) {
                TokenKind.DATE -> if (!dateDone && parsed?.date != null) { dateDone = true; Fmt.date(parsed.date, today) } else null
                TokenKind.TIME -> if (!timeDone && parsed?.time != null && !raw.startsWith("for") && !raw.startsWith("about")) { timeDone = true; Fmt.time(parsed.time, is24) } else null
                TokenKind.REPEAT -> if (!repDone && parsed?.recurrence != null) { repDone = true; "\u21BB " + parsed.recurrence.describe() } else null
                else -> null
            }
        }
    }
    var inputLayout by remember { mutableStateOf<androidx.compose.ui.text.TextLayoutResult?>(null) }
    val pillColor = C.Accent.copy(alpha = 0.18f)
    var toPhone by remember { mutableStateOf(phoneCalendarAvailable) }
    // more than one task in the text: show them as a list to confirm
    var keepOne by remember { mutableStateOf(false) }
    var dropped by remember { mutableStateOf(setOf<Int>()) }
    // the list waits for a short pause in typing, so half-written sentences do not flicker in and out
    var settled by remember { mutableStateOf(value.text) }
    LaunchedEffect(value.text) { delay(350); settled = value.text }
    val multiAll: List<Draft>? = remember(settled, projects, settings, defaultDate, defaultProject, asEvent) {
        if (asEvent) null else multiDrafts(settled, parser, settings, projects, defaultDate, defaultProject)
    }
    val multi: List<Draft>? = if (keepOne) null else multiAll?.filterIndexed { i, _ -> i !in dropped }?.takeIf { it.isNotEmpty() }
    LaunchedEffect(multiAll?.size) { dropped = emptySet(); if (multiAll == null) keepOne = false }
    val canAdd = if (multi != null) true else draft.title.isNotBlank()
    // an event with a start time and no length gets an hour; one with no time is an all-day event
    val finalDraft: Draft = if (!asEvent) draft else draft.copy(
        isEvent = true, projectUuid = null,
        durationMin = draft.durationMin ?: if (draft.time != null) 60 else null,
        date = draft.date ?: defaultDate ?: LocalDate.now(),
        addToCalendar = toPhone,
    )

    // let the sheet finish sliding up first; then the keyboard comes in underneath and lifts it
    LaunchedEffect(Unit) {
        withTimeoutOrNull(900) { snapshotFlow { sheet.currentValue }.first { it == SheetValue.Expanded } }
        delay(80)
        runCatching { focus.requestFocus() }
    }

    // dictation: the system speech dialog returns text that is appended to the field
    val qaCtx = androidx.compose.ui.platform.LocalContext.current
    val speech = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(),
    ) { res ->
        if (res.resultCode == android.app.Activity.RESULT_OK) {
            val said = res.data?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!said.isNullOrBlank()) {
                val t = value.text.trimEnd()
                val n = if (t.isEmpty()) said.trim() else "$t ${said.trim()}"
                value = TextFieldValue(n, TextRange(n.length))
            }
        }
        runCatching { focus.requestFocus() }
    }
    fun dictate() {
        val i = android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(android.speech.RecognizerIntent.EXTRA_PROMPT, "Say your task")
        try {
            speech.launch(i)
        } catch (e: Exception) {
            android.widget.Toast.makeText(qaCtx, "Speech input is not available on this phone", android.widget.Toast.LENGTH_SHORT).show()
        }
    }

    fun append(word: String) {
        val t = value.text.trimEnd()
        val n = if (t.isEmpty()) word else "$t $word"
        value = TextFieldValue(n, TextRange(n.length))
    }

    fun submit() {
        // typed a moment ago and not settled yet: work it out again from the exact text
        val m = if (settled == value.text || keepOne || asEvent) multi
        else multiDrafts(value.text, parser, settings, projects, defaultDate, defaultProject)
        if (m != null) {
            if (onAddMany != null) onAddMany(m) else m.forEach { onAdd(it) }
        } else if (canAdd) onAdd(finalDraft)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheet,
        containerColor = C.Surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = {
            Box(Modifier.padding(top = 12.dp, bottom = 4.dp).size(width = 36.dp, height = 4.dp).clip(CircleShape).background(C.SurfaceTop))
        },
    ) {
        Column(
            Modifier.fillMaxWidth().imePadding().navigationBarsPadding().padding(horizontal = 20.dp).padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(if (asEvent) "New event" else "New task", color = C.Dim, style = MaterialTheme.typography.labelMedium)
                if (project != null) {
                    Text("\u25CF ${project.name}", color = androidx.compose.ui.graphics.Color(project.color), style = MaterialTheme.typography.labelMedium)
                }
            }

            Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f).padding(top = 6.dp)) {
                    if (value.text.isEmpty()) {
                        Text(
                            hint,
                            color = C.Faint,
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Normal),
                        )
                    }
                    BasicTextField(
                        value = value,
                        onValueChange = { value = it },
                        modifier = Modifier.fillMaxWidth().focusRequester(focus).drawBehind {
                            val l = inputLayout ?: return@drawBehind
                            val len = l.layoutInput.text.length
                            for (g in pills) {
                                if (g.kind == TokenKind.NOTE || g.ts >= g.te || g.te > len) continue
                                val bx = l.getPathForRange(g.ts, g.te).getBounds()
                                val padX = 4.dp.toPx(); val padY = 2.dp.toPx()
                                val h = bx.height - padY * 2
                                if (h <= 0f) continue
                                drawRoundRect(
                                    color = pillColor,
                                    topLeft = androidx.compose.ui.geometry.Offset(bx.left - padX, bx.top + padY),
                                    size = androidx.compose.ui.geometry.Size(bx.width + padX * 2, h),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(h / 2f),
                                )
                            }
                        },
                        onTextLayout = { inputLayout = it },
                        textStyle = MaterialTheme.typography.headlineSmall.copy(color = C.Text, fontWeight = FontWeight.Normal),
                        cursorBrush = SolidColor(C.Accent),
                        visualTransformation = PillTransform(pills),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(onDone = { submit() }),
                        maxLines = 4,
                    )
                }
                Box(
                    Modifier.size(44.dp).clip(CircleShape).background(C.SurfaceHi).border(1.dp, C.Stroke, CircleShape).tap { dictate() },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(MicIcon, "Speak the task", tint = C.Accent, modifier = Modifier.size(22.dp))
                }
            }

            // what the parser understood
            val chips = ArrayList<Pair<String, androidx.compose.ui.graphics.Color>>()
            if (pills.none { it.kind == TokenKind.DATE && it.label != null }) draft.date?.let { chips += Fmt.date(it, today) to C.Accent }
            if (pills.none { it.kind == TokenKind.TIME && it.label != null }) draft.time?.let { chips += Fmt.time(it, is24) to C.Accent }
            if (pills.none { it.kind == TokenKind.REPEAT && it.label != null }) draft.rule?.let { chips += "↻ " + it.describe() to C.Accent }
            if (draft.priority > 0) chips += priorityLabel(draft.priority) + " priority" to priorityColor(draft.priority)
            if (draft.date != null && parsed?.reminders != null) {
                if (draft.reminders.isEmpty()) chips += "No reminder" to C.Dim
                else draft.reminders.forEach { chips += Fmt.offsetLabel(it) to C.Accent }
            }
            if (multiAll != null && !keepOne && multi != null) {
                MultiPreview(
                    all = multiAll, dropped = dropped, today = today, is24 = is24, projects = projects,
                    onToggle = { i -> dropped = if (i in dropped) dropped - i else dropped + i },
                    onKeepOne = { keepOne = true },
                )
            } else if (multiAll != null && keepOne) {
                Text("Adding as one task. Tap to split it into ${multiAll.size} again.", color = C.Accent, style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.clip(RoundedCornerShape(8.dp)).tap { keepOne = false }.padding(vertical = 4.dp))
            }
            if (multi == null && chips.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    chips.forEach { (t, c) -> Tag(t, c) }
                }
            }

            if (asEvent) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.weight(1f)) {
                        Text("Add to phone calendar", color = if (toPhone) C.Text else C.Dim, style = MaterialTheme.typography.bodyLarge)
                        Text(
                            if (phoneCalendarAvailable) "It also shows up in your calendar app" else "Allow calendar access when you add it",
                            color = C.Faint, style = MaterialTheme.typography.bodySmall,
                        )
                    }
                    CadenceSwitch(toPhone, onChange = { toPhone = it })
                }
            }

            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (asEvent) {
                    Pill("1 hour", onClick = { append("for 1 hour") })
                    Pill("30 min", onClick = { append("for 30 min") })
                }
                Pill("Today", onClick = { append("today") })
                Pill("Tomorrow", onClick = { append("tomorrow") })
                Pill("Next week", onClick = { append("next week") })
                Pill("Evening", onClick = { append("this evening") })
                Pill("!!!", color = C.High, onClick = { append("!!!") })
                Pill("Daily", color = C.Done, onClick = { append("every day") })
                Pill("Weekly", color = C.Done, onClick = { append("every week") })
                Pill("Remind 10m", color = C.Low, onClick = { append("remind 10 min before") })
            }

            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (multi == null) Pill("More options", onClick = { if (canAdd) onMore(finalDraft) else onMore(finalDraft.copy(title = "")) })
                Spacer(Modifier.weight(1f))
                Box(
                    Modifier
                        .height(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .accentFillIf(canAdd, RoundedCornerShape(24.dp))
                        .tap(enabled = canAdd) { submit() }
                        .padding(horizontal = 22.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Default.Add, null, tint = if (canAdd) C.AccentOn else C.Faint, modifier = Modifier.size(20.dp))
                        Text(if (asEvent) "Add event" else if (multi != null) "Add ${multi.size} tasks" else "Add task", color = if (canAdd) C.AccentOn else C.Faint, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

/**
 * Finds a "#name" in [text] that matches a project (case and spaces ignored, archived projects skipped).
 * Returns the text with that tag blanked out by spaces of the same length, and the project.
 */
fun extractProject(text: String, projects: List<com.bobby.cadence.data.Project>): Pair<String, com.bobby.cadence.data.Project?> {
    if ('#' !in text || projects.isEmpty()) return text to null
    fun norm(s: String) = s.lowercase().replace(Regex("[^\\p{L}\\p{N}]"), "")
    val live = projects.filter { !it.archived }
    for (m in Regex("(?<![\\p{L}\\p{N}])#([\\p{L}\\p{N}_-]+)").findAll(text)) {
        val key = norm(m.groupValues[1])
        if (key.isEmpty()) continue
        // exact name first, then a project whose name starts with it, then one that contains it, as long as that is unambiguous
        val hit = live.firstOrNull { norm(it.name) == key }
            ?: live.filter { norm(it.name).startsWith(key) }.singleOrNull()
            ?: live.filter { key.length >= 3 && norm(it.name).contains(key) }.singleOrNull()
        if (hit != null) return text.replaceRange(m.range, " ".repeat(m.value.length)) to hit
    }
    return text to null
}

/** Files a draft under the project named by a "#tag" still sitting in its title. */
fun applyHashtag(d: Draft, projects: List<com.bobby.cadence.data.Project>): Draft {
    if (d.projectUuid != null || d.isEvent || '#' !in d.title) return d
    val (blanked, p) = extractProject(d.title, projects)
    return if (p == null) d else d.copy(title = blanked.replace(Regex("\\s{2,}"), " ").trim(), projectUuid = p.uuid)
}

/** The tasks found in one text, each with its when and project, so they can be checked before adding. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun MultiPreview(
    all: List<Draft>, dropped: Set<Int>, today: LocalDate, is24: Boolean,
    projects: List<com.bobby.cadence.data.Project>,
    onToggle: (Int) -> Unit, onKeepOne: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(C.SurfaceHi).border(1.dp, C.Stroke, RoundedCornerShape(18.dp)),
    ) {
        Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("${all.size - dropped.size} tasks found", color = C.Text, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Text("Keep as one", color = C.Accent, style = MaterialTheme.typography.labelMedium,
                modifier = Modifier.clip(RoundedCornerShape(10.dp)).tap { onKeepOne() }.padding(horizontal = 10.dp, vertical = 8.dp))
        }
        all.forEachIndexed { i, d ->
            val off = i in dropped
            Row(
                Modifier.fillMaxWidth().tap { onToggle(i) }.padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    Modifier.size(20.dp).clip(CircleShape)
                        .background(if (off) androidx.compose.ui.graphics.Color.Transparent else C.Accent)
                        .border(1.5.dp, if (off) C.Ring else C.Accent, CircleShape),
                    contentAlignment = Alignment.Center,
                ) { if (!off) GlyphIcon(Glyph.CHECK_CIRCLE, C.AccentOn, size = 14.dp) }
                Column(Modifier.weight(1f)) {
                    Text(
                        d.title, color = if (off) C.Faint else C.Text, style = MaterialTheme.typography.bodyLarge, maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                        textDecoration = if (off) androidx.compose.ui.text.style.TextDecoration.LineThrough else null,
                    )
                    val proj = projects.firstOrNull { it.uuid == d.projectUuid }
                    val line = listOfNotNull(
                        d.date?.let { Fmt.date(it, today) + (d.time?.let { t -> ", " + Fmt.time(t, is24) } ?: "") },
                        d.durationMin?.let { durText(it * 60) },
                        d.reminders.firstOrNull { it > 0 }?.takeIf { d.date != null }?.let { Fmt.offsetLabel(it) + " reminder" },
                        d.rule?.describe(),
                        if (d.priority > 0) priorityLabel(d.priority) else null,
                        proj?.name,
                    ).joinToString("  \u00B7  ")
                    if (line.isNotEmpty()) Text(line, color = C.Faint, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
    }
}
