package com.luma.launcher.animations

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.IntOffset

enum class AnimationIntensity(val label: String, val description: String) {
    MINIMAL("Minimal", "Crisp and near-instant transitions"),
    BALANCED("Balanced", "Natural One UI-inspired smooth springs"),
    EXPRESSIVE("Expressive", "Fluid, buoyant spring-driven motion")
}

val LocalAnimationIntensity = staticCompositionLocalOf { AnimationIntensity.BALANCED }

/**
 * Central motion engine providing spring & fade parameters tuned to
 * the user's selected AnimationIntensity.
 */
object LumaMotion {
    fun durationMillis(intensity: AnimationIntensity, base: Int = 260): Int = when (intensity) {
        AnimationIntensity.MINIMAL -> (base * 0.45f).toInt().coerceAtLeast(80)
        AnimationIntensity.BALANCED -> base
        AnimationIntensity.EXPRESSIVE -> (base * 1.28f).toInt()
    }

    fun <T> fadeSpec(intensity: AnimationIntensity, baseMillis: Int = 220): TweenSpec<T> =
        tween(durationMillis = durationMillis(intensity, baseMillis))

    fun offsetSpring(intensity: AnimationIntensity): SpringSpec<IntOffset> = when (intensity) {
        AnimationIntensity.MINIMAL -> spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessHigh
        )
        AnimationIntensity.BALANCED -> spring(
            dampingRatio = 0.86f,
            stiffness = Spring.StiffnessMedium
        )
        AnimationIntensity.EXPRESSIVE -> spring(
            dampingRatio = 0.70f,
            stiffness = Spring.StiffnessMediumLow
        )
    }

    fun floatSpring(intensity: AnimationIntensity): SpringSpec<Float> = when (intensity) {
        AnimationIntensity.MINIMAL -> spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessHigh
        )
        AnimationIntensity.BALANCED -> spring(
            dampingRatio = 0.84f,
            stiffness = Spring.StiffnessMedium
        )
        AnimationIntensity.EXPRESSIVE -> spring(
            dampingRatio = 0.68f,
            stiffness = Spring.StiffnessMediumLow
        )
    }
}
