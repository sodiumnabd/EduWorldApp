package com.example.ui.components

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

/**
 * Lightweight, zero-jank motion specs tuned for smooth 60/120fps performance
 * on both debug and release builds. Uses short pure fades with sizeTransform = null
 * to avoid expensive full-screen slide/scale offscreen layer allocations.
 */
object EduMotion {
    const val FAST_MS = 65
    const val NORMAL_MS = 100
    const val SLOW_MS = 160

    fun <T> crispSpring() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessHigh
    )

    private fun fastCrossfade(enterMs: Int = 90, exitMs: Int = 55): ContentTransform = ContentTransform(
        targetContentEnter = fadeIn(tween(enterMs, easing = LinearOutSlowInEasing)),
        initialContentExit = fadeOut(tween(exitMs)),
        sizeTransform = null
    )

    @Suppress("UNUSED_PARAMETER")
    fun tabContentTransform(forward: Boolean = true): ContentTransform = fastCrossfade(enterMs = 85, exitMs = 50)

    @Suppress("UNUSED_PARAMETER")
    fun overlayContentTransform(isPop: Boolean = false): ContentTransform = fastCrossfade(enterMs = 95, exitMs = 55)

    fun mediaFadeTransform(): ContentTransform = fastCrossfade(enterMs = 90, exitMs = 50)

    @Suppress("UNUSED_PARAMETER")
    fun questionSlideTransform(forward: Boolean = true): ContentTransform = fastCrossfade(enterMs = 90, exitMs = 50)

    fun popScaleTransform(): ContentTransform = fastCrossfade(enterMs = 95, exitMs = 55)
}

@Composable
fun Modifier.pressScale(interactionSource: MutableInteractionSource, pressedScale: Float = 0.98f): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = tween(durationMillis = EduMotion.FAST_MS),
        label = "press_scale"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
