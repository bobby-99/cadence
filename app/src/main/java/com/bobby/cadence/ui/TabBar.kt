package com.bobby.cadence.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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

enum class Tab(val label: String) {
    TASKS("Tasks"), HABITS("Habits"), CALENDAR("Calendar"), FOCUS("Focus"), SETTINGS("Settings");

    /** Tasks is always in the bar; the others can be switched off in Settings, Pages. Settings is no longer a tab: it is the gear on every page. */
    val canHide: Boolean get() = this != TASKS && this != SETTINGS

    companion object {
        /** the pages in the nav bar, in order, given the comma separated names of the hidden ones */
        fun visible(hidden: String, order: String = ""): List<Tab> {
            val off = hidden.split(',').map { it.trim() }.toSet()
            val ord = order.split(',').mapNotNull { n -> entries.firstOrNull { it.name == n.trim() } }
            fun rank(t: Tab): Int = ord.indexOf(t).let { if (it < 0) 100 + t.ordinal else it }
            return entries.filter { it != SETTINGS && (!it.canHide || it.name !in off) }.sortedBy { if (it == TASKS) -1 else rank(it) }
        }
    }
}

/** 64dp ribbon, 8dp above it and 20dp below it. */
val TabBarHeight = 92.dp

/**
 * One floating glass ribbon. Pages show only their icon; the open page widens into a lighter capsule that also shows its name,
 * and the capsule glides as the widths change.
 */
@Composable
fun TabBar(selected: Tab, focusRunning: Boolean, onSelect: (Tab) -> Unit, modifier: Modifier = Modifier, tabs: List<Tab> = Tab.entries) {
    Box(
        modifier.fillMaxWidth().navigationBarsPadding().padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().height(64.dp)
                .shadow(14.dp, CircleShape, clip = false)
                .clip(CircleShape)
                .background(C.Surface.copy(alpha = 0.94f))
                .border(1.dp, C.Overlay.copy(alpha = 0.10f), CircleShape)
                .padding(5.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            // a page that is switched off can still be open (from Settings); then no page is lit in the bar
            tabs.forEach { tab ->
                val on = tab == selected
                val weight by animateFloatAsState(if (on) 2.3f else 1f, spring(dampingRatio = 0.82f, stiffness = 420f), label = "tabWidth")
                val fill by animateFloatAsState(if (on) 0.13f else 0f, label = "tabFill")
                val tint by animateColorAsState(if (on) C.Accent else C.Dim, label = "tabTint")
                Row(
                    Modifier.weight(weight).fillMaxHeight().clip(CircleShape)
                        .background(C.Overlay.copy(alpha = fill))
                        .tap { onSelect(tab) },
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        GlyphIcon(
                            when (tab) { Tab.TASKS -> Glyph.TASKS; Tab.HABITS -> Glyph.REPEAT; Tab.CALENDAR -> Glyph.CALENDAR; Tab.FOCUS -> Glyph.TIMER; Tab.SETTINGS -> Glyph.GEAR },
                            tint, size = 24.dp, strokeScale = 0.72f,
                        )
                        if (tab == Tab.FOCUS && focusRunning) {
                            Box(Modifier.size(7.dp).offset(x = 12.dp, y = (-10).dp).clip(CircleShape).background(C.Accent))
                        }
                    }
                    AnimatedVisibility(
                        visible = on,
                        enter = fadeIn(tween(180)) + expandHorizontally(spring(dampingRatio = 0.85f, stiffness = 420f)),
                        exit = fadeOut(tween(90)) + shrinkHorizontally(spring(dampingRatio = 0.85f, stiffness = 420f)),
                    ) {
                        Text(
                            tab.label, color = tint, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.labelMedium, maxLines = 1, softWrap = false,
                            modifier = Modifier.padding(start = 7.dp, end = 4.dp),
                        )
                    }
                }
            }
        }
    }
}
