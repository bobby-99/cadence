package com.bobby.cadence.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

enum class Tab(val label: String) { TASKS("Tasks"), CALENDAR("Calendar"), FOCUS("Focus"), SETTINGS("Settings") }

/** 64dp ribbon, 8dp above it and 12dp below it. */
val TabBarHeight = 104.dp

/**
 * One floating glass ribbon with the four pages evenly spread along it. The open page sits in a lighter capsule that
 * glides to whichever page is picked.
 */
@Composable
fun TabBar(selected: Tab, focusRunning: Boolean, onSelect: (Tab) -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.fillMaxWidth().navigationBarsPadding().padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 32.dp),
    ) {
        BoxWithConstraints(
            Modifier.fillMaxWidth().height(64.dp)
                .shadow(14.dp, CircleShape, clip = false)
                .clip(CircleShape)
                .background(Color(0xF01C1C1E))
                .border(1.dp, Color.White.copy(alpha = 0.10f), CircleShape)
                .padding(5.dp),
        ) {
            val itemW = maxWidth / Tab.entries.size
            val x by animateDpAsState(itemW * selected.ordinal, spring(dampingRatio = 0.82f, stiffness = 420f), label = "tabPill")
            Box(
                Modifier.offset(x = x).width(itemW).fillMaxHeight().clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.13f)),
            )
            Row(Modifier.fillMaxSize()) {
                Tab.entries.forEach { tab ->
                    val on = tab == selected
                    val tint by animateColorAsState(if (on) C.Accent else C.Dim, label = "tabTint")
                    Column(
                        Modifier.width(itemW).fillMaxHeight().tap { onSelect(tab) },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            GlyphIcon(
                                when (tab) { Tab.TASKS -> Glyph.TASKS; Tab.CALENDAR -> Glyph.CALENDAR; Tab.FOCUS -> Glyph.TIMER; Tab.SETTINGS -> Glyph.GEAR },
                                tint, size = 24.dp, strokeScale = 0.72f,
                            )
                            if (tab == Tab.FOCUS && focusRunning) {
                                Box(Modifier.size(7.dp).offset(x = 12.dp, y = (-10).dp).clip(CircleShape).background(C.Accent))
                            }
                        }
                        Text(
                            tab.label, color = tint, fontSize = 11.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Medium,
                            style = MaterialTheme.typography.labelSmall, maxLines = 1, modifier = Modifier.padding(top = 3.dp),
                        )
                    }
                }
            }
        }
    }
}
