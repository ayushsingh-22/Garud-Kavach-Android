package com.garudkavach.core.designsystem.motion

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale

/** Shared animation specs so every interactive element in the app moves the same way. */
object GkMotion {
    val press = spring<Float>(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessHigh)
    val content = tween<Float>(durationMillis = 220)
}

/**
 * Shrinks a surface slightly while pressed — a tactile "this responded to my touch" cue used
 * on cards and list rows, which otherwise only show Material's ripple. Pass the same
 * [InteractionSource] the surface uses for its own click handling (e.g. `Card`'s
 * `interactionSource` param) so the scale tracks real press state rather than duplicating it.
 */
@Composable
fun Modifier.pressScale(interactionSource: InteractionSource, pressedScaleTo: Float = 0.97f): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) pressedScaleTo else 1f, animationSpec = GkMotion.press, label = "pressScale")
    return this.scale(scale)
}
