package com.bobby.cadence.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp

enum class Tab(val label: String) { TASKS("Tasks"), CALENDAR("Calendar"), FOCUS("Focus"), SETTINGS("Settings") }

/** 56dp buttons, 4dp above and 16dp below them. */
val TabBarHeight = 76.dp

/** Four round-ended buttons floating at the bottom: the open page is filled with the accent colour. */
@Composable
fun TabBar(selected: Tab, focusRunning: Boolean, onSelect: (Tab) -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 16.dp).height(56.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Tab.entries.forEach { tab ->
            val on = tab == selected
            val scale by animateFloatAsState(if (on) 1.08f else 1f, spring(dampingRatio = 0.55f, stiffness = 500f), label = "tab")
            val fill by animateColorAsState(if (on) C.Accent else C.Card, label = "tabFill")
            val tint = if (on) C.AccentOn else C.Dim
            Box(
                Modifier.weight(1f).fillMaxHeight().clip(CircleShape).background(fill)
                    .border(1.dp, if (on) fill else C.Stroke, CircleShape)
                    .tap { onSelect(tab) },
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.graphicsLayer { scaleX = scale; scaleY = scale }, contentAlignment = Alignment.Center) {
                    when (tab) {
                        Tab.TASKS -> GlyphIcon(Glyph.TASKS, tint, size = 26.dp)
                        Tab.CALENDAR -> Icon(Icons.Default.DateRange, tab.label, tint = tint, modifier = Modifier.size(24.dp))
                        Tab.FOCUS -> GlyphIcon(Glyph.TIMER, tint, size = 26.dp)
                        Tab.SETTINGS -> Icon(Icons.Default.Settings, tab.label, tint = tint, modifier = Modifier.size(24.dp))
                    }
                    if (tab == Tab.FOCUS && focusRunning) {
                        Box(Modifier.size(8.dp).offset(x = 14.dp, y = (-11).dp).clip(CircleShape).background(if (on) C.AccentOn else C.Accent))
                    }
                }
            }
        }
    }
}
