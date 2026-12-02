package com.bobby.cadence.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

class ToastItem(val id: Long, val message: String, val action: String?, val onAction: (() -> Unit)?)

private const val TOAST_MS = 4500L

/** Height one toast takes, with its gap; the + button lifts by this much per toast so they never overlap. */
val ToastSlot = 60.dp

/** Messages stack upwards, centred: the newest one sits at the bottom. Each disappears by itself after about 4.5 seconds. */
@Composable
fun ToastStack(items: List<ToastItem>, onRemove: (ToastItem) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        items.forEach { item -> key(item.id) { ToastCard(item, onRemove) } }
    }
}

@Composable
private fun ToastCard(item: ToastItem, onRemove: (ToastItem) -> Unit) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(item.id) {
        shown = true
        delay(TOAST_MS)
        onRemove(item)
    }
    val pill = RoundedCornerShape(26.dp)
    AnimatedVisibility(shown, enter = fadeIn(tween(160)) + slideInVertically(tween(200)) { it / 2 }) {
        Row(
            Modifier.widthIn(min = 160.dp, max = 360.dp).height(52.dp).clip(pill).background(C.SurfaceTop).border(1.dp, C.Stroke, pill),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                item.message, color = C.Text, style = MaterialTheme.typography.bodyMedium,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false).padding(start = 22.dp, end = if (item.action != null) 14.dp else 22.dp),
            )
            if (item.action != null) {
                Box(Modifier.width(1.dp).height(22.dp).background(C.Stroke))
                Box(
                    Modifier.fillMaxHeight().clip(RoundedCornerShape(topEnd = 26.dp, bottomEnd = 26.dp))
                        .tap { item.onAction?.invoke(); onRemove(item) }.padding(horizontal = 20.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(item.action, color = C.Accent, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold))
                }
            }
        }
    }
}
