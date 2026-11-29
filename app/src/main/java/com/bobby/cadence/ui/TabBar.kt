package com.bobby.cadence.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class Tab(val label: String) { TASKS("Tasks"), CALENDAR("Calendar"), FOCUS("Focus"), SETTINGS("Settings") }

val TabBarHeight = 58.dp

/** Bottom tab bar: a dark, slightly see-through strip with a hairline on top, like the system ones. */
@Composable
fun TabBar(selected: Tab, focusRunning: Boolean, onSelect: (Tab) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().background(C.Bg.copy(alpha = 0.94f)).navigationBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(1.dp).background(C.Stroke))
        Row(Modifier.fillMaxWidth().height(TabBarHeight - 1.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            Tab.entries.forEach { tab ->
                val on = tab == selected
                val scale by animateFloatAsState(if (on) 1.1f else 1f, spring(dampingRatio = 0.5f, stiffness = 500f), label = "tab")
                val tint = if (on) C.Accent else C.Faint
                Column(
                    Modifier.weight(1f).height(TabBarHeight - 1.dp).tap { onSelect(tab) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(Modifier.graphicsLayer { scaleX = scale; scaleY = scale }, contentAlignment = Alignment.Center) {
                        when (tab) {
                            Tab.TASKS -> GlyphIcon(Glyph.TASKS, tint, size = 24.dp)
                            Tab.CALENDAR -> Icon(Icons.Default.DateRange, tab.label, tint = tint, modifier = Modifier.size(24.dp))
                            Tab.FOCUS -> GlyphIcon(Glyph.TIMER, tint, size = 24.dp)
                            Tab.SETTINGS -> Icon(Icons.Default.Settings, tab.label, tint = tint, modifier = Modifier.size(24.dp))
                        }
                        if (tab == Tab.FOCUS && focusRunning) {
                            Box(Modifier.size(8.dp).offset(x = 13.dp, y = (-10).dp).clip(CircleShape).background(C.Accent))
                        }
                    }
                    Text(tab.label, color = tint, style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.sp))
                }
            }
        }
    }
}
