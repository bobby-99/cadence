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
import androidx.compose.ui.graphics.Color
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
            val fill by animateColorAsState(if (on) C.Accent else Color(0xFF111112), label = "tabFill")
            val tint = if (on) C.AccentOn else Color(0xFFE6E6E8)
            Box(
                Modifier.weight(1f).fillMaxHeight().clip(CircleShape).background(fill)
                    .border(1.5.dp, if (on) Color.White.copy(alpha = 0.18f) else Color.White.copy(alpha = 0.10f), CircleShape)
                    .tap { onSelect(tab) },
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.graphicsLayer { scaleX = scale; scaleY = scale }, contentAlignment = Alignment.Center) {
                    GlyphIcon(
                        when (tab) { Tab.TASKS -> Glyph.TASKS; Tab.CALENDAR -> Glyph.CALENDAR; Tab.FOCUS -> Glyph.TIMER; Tab.SETTINGS -> Glyph.GEAR },
                        tint, size = 28.dp,
                    )
                    if (tab == Tab.FOCUS && focusRunning) {
                        Box(Modifier.size(8.dp).offset(x = 14.dp, y = (-11).dp).clip(CircleShape).background(if (on) C.AccentOn else C.Accent))
                    }
                }
            }
        }
    }
}
