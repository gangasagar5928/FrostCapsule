package com.frostcapsule.ui.motion

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role

val LocalReducedMotion = compositionLocalOf { false }

object FrostMotion {
    // Decelerating ease-out curve for crisp UI entrances and tactile presses
    val EaseOut = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
    val EaseInOut = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)

    const val PRESS_DURATION_MS = 140
    const val TAB_DURATION_MS = 160
    const val NAV_DURATION_MS = 240
    const val PRESS_SCALE = 0.97f

    val SnappySpring = spring<Float>(
        dampingRatio = 0.86f,
        stiffness = Spring.StiffnessMedium
    )

    fun tabEnter(): EnterTransition = fadeIn(tween(TAB_DURATION_MS, easing = EaseOut))
    fun tabExit(): ExitTransition = fadeOut(tween(TAB_DURATION_MS, easing = EaseOut))

    fun detailEnter(): EnterTransition =
        fadeIn(tween(NAV_DURATION_MS, easing = EaseOut)) +
            slideInHorizontally(tween(NAV_DURATION_MS, easing = EaseOut)) { it / 12 } +
            scaleIn(tween(NAV_DURATION_MS, easing = EaseOut), initialScale = 0.98f)

    fun detailExit(): ExitTransition =
        fadeOut(tween(TAB_DURATION_MS, easing = EaseOut)) +
            slideOutHorizontally(tween(TAB_DURATION_MS, easing = EaseOut)) { -it / 16 }

    fun detailPopEnter(): EnterTransition =
        fadeIn(tween(NAV_DURATION_MS, easing = EaseOut)) +
            slideInHorizontally(tween(NAV_DURATION_MS, easing = EaseOut)) { -it / 16 }

    fun detailPopExit(): ExitTransition =
        fadeOut(tween(TAB_DURATION_MS, easing = EaseOut)) +
            slideOutHorizontally(tween(TAB_DURATION_MS, easing = EaseOut)) { it / 10 }
}

/**
 * Emil Kowalski-inspired tactile press feedback (0.97 scale at 140ms ease-out).
 */
fun Modifier.tactilePress(
    enabled: Boolean = true,
    role: Role? = null,
    onClick: () -> Unit
): Modifier = composed {
    val reducedMotion = LocalReducedMotion.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()

    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !reducedMotion) FrostMotion.PRESS_SCALE else 1f,
        animationSpec = tween(durationMillis = FrostMotion.PRESS_DURATION_MS, easing = FrostMotion.EaseOut),
        label = "tactile_scale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.90f else 1f,
        animationSpec = tween(durationMillis = FrostMotion.PRESS_DURATION_MS, easing = FrostMotion.EaseOut),
        label = "tactile_alpha"
    )

    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            this.alpha = alpha
        }
        .clickable(
            interactionSource = interactionSource,
            indication = null,
            enabled = enabled,
            role = role,
            onClick = onClick
        )
}
