package com.picxy.messenger.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween

/**
 * One animation language for the suite: short, restrained, spring-based.
 * Call sites should keep durations <= [fastMs]; never animate continuously
 * on performance-sensitive surfaces (camera preview, keyboard keys, waveforms).
 */
object PicxyMotion {
    const val fastMs = 150
    const val mediumMs = 240
    const val sheetMs = 280

    val pressSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
    val gentleSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMediumLow
    )
    val toggleSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMedium
    )
    val toggleThumbSpring = spring<androidx.compose.ui.unit.Dp>(
        dampingRatio = Spring.DampingRatioMediumBouncy,
        stiffness = Spring.StiffnessMedium
    )
    val fastTween = tween<Float>(fastMs)
    val sheetTween = tween<Float>(sheetMs)
}
