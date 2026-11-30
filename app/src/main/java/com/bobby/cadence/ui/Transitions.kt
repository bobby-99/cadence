package com.bobby.cadence.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val EaseOutExpo = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)
private val SoftOut = CubicBezierEasing(0.2f, 0.2f, 0f, 1f)

/**
 * One page of the app. Pages all live in the same box: the page being opened waits a beat, then fades in while
 * easing up from 95% size; the page being left fades out while shrinking back slowly. A hidden page leaves the
 * composition once it is fully transparent, and its state (scroll position, selected month...) is kept for the
 * next visit. The visible page is always drawn on top so it, and not the fading one, receives touches.
 */
@Composable
fun PageFade(visible: Boolean, key: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val alpha = remember { Animatable(if (visible) 1f else 0f) }
    val scale = remember { Animatable(if (visible) 1f else 0.95f) }
    val holder = rememberSaveableStateHolder()
    LaunchedEffect(visible) {
        if (visible) {
            delay(100)
            launch { alpha.animateTo(1f, tween(200)) }
            scale.animateTo(1f, tween(400, easing = EaseOutExpo))
        } else {
            launch { alpha.animateTo(0f, tween(200)) }
            scale.animateTo(0.95f, tween(600, easing = SoftOut))
        }
    }
    if (visible || alpha.value > 0f) {
        Box(
            modifier.zIndex(if (visible) 1f else 0f).graphicsLayer {
                this.alpha = alpha.value
                scaleX = scale.value
                scaleY = scale.value
            },
        ) {
            holder.SaveableStateProvider(key) { content() }
        }
    }
}
