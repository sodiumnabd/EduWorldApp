package com.example.ui.components

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer

/**
 * Shared silky-smooth Material 3 motion specs.
 * Disables SizeTransform clipping/re-measuring on full-screen AnimatedContent swaps
 * and uses fast exits so transitions run cleanly at 60/120fps without frame drops.
 */
object EduMotion {
    const val FAST_MS = 120
    const val NORMAL_MS = 200
    const val SLOW_MS = 280

    private val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
    private val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)

    fun <T> crispSpring() = spring<T>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium
    )

    fun tabContentTransform(forward: Boolean = true): ContentTransform {
        val dir = if (forward) 1 else -1
        return ContentTransform(
            targetContentEnter = fadeIn(tween(NORMAL_MS, easing = EmphasizedDecelerate)) +
                slideInHorizontally(tween(NORMAL_MS, easing = EmphasizedDecelerate)) { it / 28 * dir },
            initialContentExit = fadeOut(tween(FAST_MS, easing = EmphasizedAccelerate)),
            sizeTransform = SizeTransform(clip = false)
        )
    }

    fun overlayContentTransform(isPop: Boolean = false): ContentTransform {
        val dir = if (isPop) -1 else 1
        return ContentTransform(
            targetContentEnter = fadeIn(tween(NORMAL_MS, easing = EmphasizedDecelerate)) +
                slideInHorizontally(tween(NORMAL_MS, easing = EmphasizedDecelerate)) { it / 18 * dir },
            initialContentExit = fadeOut(tween(FAST_MS, easing = EmphasizedAccelerate)),
            sizeTransform = SizeTransform(clip = false)
        )
    }

    /** Pure fast crossfade for heavy native-surface screens (Video, PDF, WebView). */
    fun mediaFadeTransform(): ContentTransform = ContentTransform(
        targetContentEnter = fadeIn(tween(160, easing = EmphasizedDecelerate)),
        initialContentExit = fadeOut(tween(110, easing = EmphasizedAccelerate)),
        sizeTransform = SizeTransform(clip = false)
    )

    fun questionSlideTransform(forward: Boolean = true): ContentTransform {
        val dir = if (forward) 1 else -1
        return ContentTransform(
            targetContentEnter = fadeIn(tween(NORMAL_MS, easing = EmphasizedDecelerate)) +
                slideInHorizontally(tween(NORMAL_MS, easing = EmphasizedDecelerate)) { it / 12 * dir },
            initialContentExit = fadeOut(tween(FAST_MS, easing = EmphasizedAccelerate)) +
                slideOutHorizontally(tween(FAST_MS, easing = EmphasizedAccelerate)) { -it / 20 * dir },
            sizeTransform = SizeTransform(clip = false)
        )
    }

    fun popScaleTransform(): ContentTransform = ContentTransform(
        targetContentEnter = fadeIn(tween(NORMAL_MS, easing = EmphasizedDecelerate)) +
            scaleIn(tween(NORMAL_MS, easing = EmphasizedDecelerate), initialScale = 0.96f),
        initialContentExit = fadeOut(tween(FAST_MS, easing = EmphasizedAccelerate)) +
            scaleOut(tween(FAST_MS, easing = EmphasizedAccelerate), targetScale = 0.98f),
        sizeTransform = SizeTransform(clip = false)
    )
}

@Composable
fun Modifier.pressScale(interactionSource: MutableInteractionSource, pressedScale: Float = 0.97f): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "press_scale"
    )
    return this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}
