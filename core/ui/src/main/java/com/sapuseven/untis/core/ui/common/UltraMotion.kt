package com.sapuseven.untis.core.ui.common

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.runtime.compositionLocalOf
import kotlin.math.roundToInt

/**
 * Default unhurried motion pacing across UltraUntis; toggles to [FAST_ANIMATION_SPEED_SCALE]
 * when "Faster animations" is enabled in General Settings.
 */
const val DEFAULT_ANIMATION_SPEED_SCALE = 1.24f
const val FAST_ANIMATION_SPEED_SCALE = 0.70f

val LocalAnimationSpeedScale = compositionLocalOf { DEFAULT_ANIMATION_SPEED_SCALE }

fun ultraDuration(baseMs: Int, speedScale: Float): Int =
	(baseMs * speedScale).roundToInt().coerceAtLeast(60)

fun <T> ultraSpring(
	dampingRatio: Float = 0.80f,
	baseStiffness: Float = 400f,
	speedScale: Float = DEFAULT_ANIMATION_SPEED_SCALE,
): SpringSpec<T> = spring(
	dampingRatio = dampingRatio,
	stiffness = (baseStiffness / (speedScale * speedScale)).coerceIn(90f, 1600f),
)
