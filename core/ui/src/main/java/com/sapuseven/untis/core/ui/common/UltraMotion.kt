package com.sapuseven.untis.core.ui.common

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.compositionLocalOf
import kotlin.math.roundToInt

/**
 * Default unhurried motion pacing across UltraUntis; toggles to [FAST_ANIMATION_SPEED_SCALE]
 * when "Faster animations" is enabled in General Settings.
 */
const val DEFAULT_ANIMATION_SPEED_SCALE = 1.24f
const val FAST_ANIMATION_SPEED_SCALE = 0.70f

val LocalAnimationSpeedScale = compositionLocalOf { DEFAULT_ANIMATION_SPEED_SCALE }

val UltraFluidEasing: Easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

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

fun <T> ultraPressSpring(
	speedScale: Float = DEFAULT_ANIMATION_SPEED_SCALE,
): SpringSpec<T> = ultraSpring(
	dampingRatio = 0.56f,
	baseStiffness = 520f,
	speedScale = speedScale,
)

fun <T> ultraSmoothSpring(
	speedScale: Float = DEFAULT_ANIMATION_SPEED_SCALE,
): SpringSpec<T> = ultraSpring(
	dampingRatio = 0.84f,
	baseStiffness = 380f,
	speedScale = speedScale,
)

fun <T> ultraLiquidSpring(
	speedScale: Float = DEFAULT_ANIMATION_SPEED_SCALE,
): SpringSpec<T> = ultraSpring(
	dampingRatio = 0.62f,
	baseStiffness = 360f,
	speedScale = speedScale,
)

fun <T> ultraNoBounceSpring(
	baseStiffness: Float = 440f,
	speedScale: Float = DEFAULT_ANIMATION_SPEED_SCALE,
): SpringSpec<T> = ultraSpring(
	dampingRatio = androidx.compose.animation.core.Spring.DampingRatioNoBouncy,
	baseStiffness = baseStiffness,
	speedScale = speedScale,
)

fun <T> ultraTween(
	baseMs: Int = 220,
	speedScale: Float = DEFAULT_ANIMATION_SPEED_SCALE,
	easing: Easing = UltraFluidEasing,
): TweenSpec<T> = tween(
	durationMillis = ultraDuration(baseMs, speedScale),
	easing = easing,
)
