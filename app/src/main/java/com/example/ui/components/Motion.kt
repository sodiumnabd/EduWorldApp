package com.example.ui.components

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.graphicsLayer

/** Shared crisp modern motion specs used across EduWorld. */
object EduMotion {
    const val FAST_MS = 180
    const val NORMAL_MS = 260
    const val SLOW_MS = 340

    fun <T> crispSpring() = spring<T>(
        dampingRatio = 0.85f,
        stiffness = Spring.StiffnessMediumLow
    )

    fun tabContentTransform(forward: Boolean = true): ContentTransform {
        val dir = if (forward) 1 else -1
        return (fadeIn(tween(NORMAL_MS, easing = FastOutSlowInEasing)) +
            slideInHorizontally(tween(NORMAL_MS, easing = FastOutSlowInEasing)) { it / 14 * dir }) togetherWith
            (fadeOut(tween(FAST_MS, easing = FastOutSlowInEasing)) +
                slideOutHorizontally(tween(FAST_MS, easing = FastOutSlowInEasing)) { -it / 16 * dir })
    }

    fun overlayContentTransform(isPop: Boolean = false): ContentTransform {
        val dir = if (isPop) -1 else 1
        return (fadeIn(tween(NORMAL_MS, easing = FastOutSlowInEasing)) +
            slideInHorizontally(tween(NORMAL_MS, easing = FastOutSlowInEasing)) { it / 8 * dir }) togetherWith
            (fadeOut(tween(FAST_MS, easing = FastOutSlowInEasing)) +
                slideOutHorizontally(tween(FAST_MS, easing = FastOutSlowInEasing)) { -it / 10 * dir })
    }

    fun questionSlideTransform(forward: Boolean = true): ContentTransform {
        val dir = if (forward) 1 else -1
        return (fadeIn(tween(NORMAL_MS, easing = FastOutSlowInEasing)) +
            slideInHorizontally(tween(NORMAL_MS, easing = FastOutSlowInEasing)) { it / 6 * dir }) togetherWith
            (fadeOut(tween(FAST_MS, easing = FastOutSlowInEasing)) +
                slideOutHorizontally(tween(FAST_MS, easing = FastOutSlowInEasing)) { -it / 8 * dir })
    }

    fun popScaleTransform(): ContentTransform =
        (fadeIn(tween(NORMAL_MS)) + scaleIn(tween(NORMAL_MS), initialScale = 0.96f)) togetherWith
            (fadeOut(tween(FAST_MS)) + scaleOut(tween(FAST_MS), targetScale = 0.98f))
}

@Composable
fun Modifier.pressScale(interactionSource: MutableInteractionSource, pressedScale: Float = 0.97f): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
        label = "press_scale"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
