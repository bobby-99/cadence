package com.bobby.cadence.widget

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color as CColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.bobby.cadence.CadenceApp
import com.bobby.cadence.ui.C
import com.bobby.cadence.ui.CadenceTheme
import com.bobby.cadence.ui.Pill
import com.bobby.cadence.ui.SGroup
import com.bobby.cadence.ui.SwitchRow
import com.bobby.cadence.ui.tap
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * "Customize widget": shown when a Cadence widget is added, and again from the widget's own settings (long-press, Reconfigure on
 * Android 12 and newer). What is chosen here belongs to that one widget.
 */
class WidgetConfigActivity : ComponentActivity() {
    private val swatches = listOf(0xFF000000, 0xFF0B0B0D, 0xFF1C1C1E, 0xFF3A3A3C, 0xFFF2F2F7, 0xFF5E4AE3, 0xFF0A84FF, 0xFF00B8C4, 0xFF1F8A4C, 0xFFB3261E)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        val wid = intent?.extras?.getInt(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID) ?: AppWidgetManager.INVALID_APPWIDGET_ID
        // backing out cancels, and the home screen then drops the half-added widget
        setResult(Activity.RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, wid))
        if (wid == AppWidgetManager.INVALID_APPWIDGET_ID) { finish(); return }
        val app = application as CadenceApp
        val isQuick = try {
            AppWidgetManager.getInstance(this).getAppWidgetInfo(wid)?.provider?.className == QuickAddWidgetProvider::class.java.name
        } catch (e: Exception) { false }

        val isFocus = try {
            AppWidgetManager.getInstance(this).getAppWidgetInfo(wid)?.provider?.className == FocusWidgetProvider::class.java.name
        } catch (e: Exception) { false }

        setContent {
            val settings by app.prefs.state.collectAsStateWithLifecycle()
            CadenceTheme(settings.font, settings.accent, settings.accentSeed, settings.customFontName, settings.theme, settings.themeFollowSystem) {
                var style by remember { mutableStateOf(WidgetStyle.load(this@WidgetConfigActivity, wid)) }
                Box(Modifier.fillMaxSize().background(C.Bg)) {
                    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
                        Text(
                            "Customize widget", color = C.Text, style = MaterialTheme.typography.headlineMedium,
                            modifier = Modifier.padding(start = 20.dp, top = 14.dp, end = 20.dp, bottom = 12.dp),
                        )
                        Column(
                            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            if (isQuick) QuickPreview(style) else if (isFocus) FocusPreview(style) else Preview(style)
                            if (!isQuick && !isFocus) SGroup(title = "Content") {
                                row { SwitchRow("Show every task", "Off: only today and late tasks, like the Today list", style.showAll) { style = style.copy(showAll = it) } }
                                row { SwitchRow("Hide completed", "Off: tasks you finished today stay, struck through", style.hideCompleted) { style = style.copy(hideCompleted = it) } }
                                row { SwitchRow("Compact", "Smaller rows, time next to the task", style.compact) { style = style.copy(compact = it) } }
                                row { SwitchRow("Show habits", "Habits due today are listed under the tasks. Tap the circle to tick or count one", style.showHabits) { style = style.copy(showHabits = it) } }
                            }
                            if (!isQuick && !isFocus) SGroup(title = "Text and list") {
                                row { Choice("Text size", listOf("Small", "Normal", "Large"), style.textSize) { style = style.copy(textSize = it) } }
                                row { Choice("Tasks shown", listOf("5", "10", "25"), when { style.maxRows <= 5 -> 0; style.maxRows <= 10 -> 1; else -> 2 }) { style = style.copy(maxRows = intArrayOf(5, 10, 25)[it]) } }
                                row { Choice("Order", listOf("Smart", "Priority", "A to Z"), style.sort) { style = style.copy(sort = it) } }
                                row { SwitchRow("Priority colours", "The tick circle takes the colour of the task's priority", style.priorityRings) { style = style.copy(priorityRings = it) } }
                                row { SwitchRow("Add button", "The round + in the header", style.showAdd) { style = style.copy(showAdd = it) } }
                            }
                            SGroup(title = "Background") {
                                row {
                                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            for (c in swatches) {
                                                val argb = c.toInt()
                                                Box(
                                                    Modifier.size(30.dp).clip(CircleShape).background(CColor(argb))
                                                        .border(if (style.bg == argb) 2.dp else 1.dp, if (style.bg == argb) C.Text else C.Stroke, CircleShape)
                                                        .tap { style = style.copy(bg = argb) },
                                                )
                                            }
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text("Opacity", color = C.Text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                                            Text("${style.opacity}%", color = C.Dim, style = MaterialTheme.typography.bodyMedium)
                                        }
                                        Slider(
                                            value = style.opacity.toFloat(), valueRange = 0f..100f,
                                            onValueChange = { style = style.copy(opacity = it.toInt()) },
                                            colors = SliderDefaults.colors(thumbColor = C.Accent, activeTrackColor = C.Accent, inactiveTrackColor = CColor(0xFF2A2B2D)),
                                        )
                                        Text(
                                            "Lower it to let your wallpaper show through. On Samsung phones that support it, One UI also blurs behind the widget. Other phones do not allow blur behind a widget, so there it is see-through only.",
                                            color = C.Faint, style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                }
                                if (WidgetBg.samsungBlur) row { SwitchRow("Blur background", "Samsung One UI blurs the wallpaper behind the widget. Lower the opacity to see it.", style.blur) { style = style.copy(blur = it) } }
                            }
                            Spacer(Modifier.height(8.dp))
                        }
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(26.dp)).background(C.Accent).tap {
                                    WidgetStyle.save(this@WidgetConfigActivity, wid, style)
                                    // draw the widget first and only then report back, so the home screen cannot show an older picture over it
                                    lifecycleScope.launch {
                                        withContext(Dispatchers.IO) { try { QuickWidgetProvider.refreshNow(applicationContext) } catch (e: Exception) { } }
                                        setResult(Activity.RESULT_OK, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, wid))
                                        finish()
                                    }
                                },
                                contentAlignment = Alignment.Center,
                            ) { Text("Save", color = C.AccentOn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
                            Text(
                                "Reset to default", color = C.Dim, style = MaterialTheme.typography.labelLarge,
                                modifier = Modifier.clip(RoundedCornerShape(12.dp)).tap { style = WidgetStyle() }.padding(horizontal = 14.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        }
    }

    @androidx.compose.runtime.Composable
    private fun Preview(s: WidgetStyle) {
        val alpha = s.opacity / 100f
        val text = CColor(s.text)
        val dim = CColor(s.dim)
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(C.SurfaceHi).padding(10.dp)) {
            // a checkerboard-ish strip behind, so the see-through setting is visible
            Row(Modifier.matchParentSize()) {
                repeat(8) { i -> Box(Modifier.weight(1f).fillMaxSize().background(if (i % 2 == 0) CColor(0xFF5E4AE3) else CColor(0xFF0A84FF))) }
            }
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(CColor(s.bg).copy(alpha = alpha)).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Column(Modifier.weight(1f)) {
                        Text("Today", color = dim, fontSize = (12 * s.textMult).sp, fontWeight = FontWeight.SemiBold)
                        Text("5", color = text, fontSize = 30.sp, fontWeight = FontWeight.ExtraBold)
                    }
                    Text("2 tasks", color = dim, fontSize = 11.sp)
                }
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(CColor(s.panel).copy(alpha = alpha)).padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(if (s.compact) 4.dp else 10.dp),
                ) {
                    PreviewRow("Stretch", if (s.compact) "" else "6:00 pm", false, s)
                    if (!s.hideCompleted) PreviewRow("Call mom", "", true, s)
                    if (s.showAll) PreviewRow("Pay rent", if (s.compact) "" else "Mon", false, s)
                }
            }
        }
    }

    @androidx.compose.runtime.Composable
    private fun Choice(title: String, options: List<String>, selected: Int, onPick: (Int) -> Unit) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, color = C.Text, style = MaterialTheme.typography.bodyLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEachIndexed { i, label -> Pill(label, selected = i == selected, onClick = { onPick(i) }) }
            }
        }
    }

    @androidx.compose.runtime.Composable
    private fun QuickPreview(s: WidgetStyle) {
        val alpha = s.opacity / 100f
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(C.SurfaceHi).padding(10.dp)) {
            Row(Modifier.matchParentSize()) {
                repeat(8) { i -> Box(Modifier.weight(1f).fillMaxSize().background(if (i % 2 == 0) CColor(0xFF5E4AE3) else CColor(0xFF0A84FF))) }
            }
            Row(
                Modifier.fillMaxWidth().height(52.dp).clip(RoundedCornerShape(26.dp)).background(CColor(s.bg).copy(alpha = alpha)).padding(start = 16.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Add a task", color = CColor(s.dim), fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                Box(Modifier.size(40.dp).clip(CircleShape).background(C.Accent), contentAlignment = Alignment.Center) {
                    Text("+", color = C.AccentOn, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    @androidx.compose.runtime.Composable
    private fun FocusPreview(s: WidgetStyle) {
        val alpha = s.opacity / 100f
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(C.SurfaceHi).padding(10.dp)) {
            Row(Modifier.matchParentSize()) {
                repeat(8) { i -> Box(Modifier.weight(1f).fillMaxSize().background(if (i % 2 == 0) CColor(0xFF5E4AE3) else CColor(0xFF0A84FF))) }
            }
            Row(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(CColor(s.bg).copy(alpha = alpha)).padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text("45m", color = CColor(s.text), fontSize = 34.sp, fontWeight = FontWeight.ExtraBold)
                    Text("Focus today", color = CColor(s.text), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    Text("Week  3h 10m", color = CColor(s.dim), fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                }
                Box(Modifier.size(44.dp).clip(CircleShape).background(C.Accent), contentAlignment = Alignment.Center) {
                    Text("\u25B6", color = C.AccentOn, fontSize = 16.sp)
                }
            }
        }
    }

    @androidx.compose.runtime.Composable
    private fun PreviewRow(title: String, label: String, done: Boolean, s: WidgetStyle) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                Modifier.size(18.dp).clip(CircleShape).background(if (done) CColor(0xFF34C759) else CColor.Transparent)
                    .border(2.dp, if (done) CColor(0xFF34C759) else CColor(s.text).copy(alpha = 0.7f), CircleShape),
            )
            Column(Modifier.weight(1f)) {
                Text(
                    title, color = if (done) CColor(s.dim) else CColor(s.text), fontSize = (13 * s.textMult).sp, fontWeight = FontWeight.SemiBold,
                    textDecoration = if (done) androidx.compose.ui.text.style.TextDecoration.LineThrough else null,
                )
                if (label.isNotEmpty()) Text(label, color = C.Accent, fontSize = 11.sp)
            }
        }
    }
}
