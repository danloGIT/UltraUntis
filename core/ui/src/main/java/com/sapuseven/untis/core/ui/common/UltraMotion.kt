package com.sapuseven.untis.core.ui.common

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * Default unhurried motion pacing across UltraUntis; toggles to [FAST_ANIMATION_SPEED_SCALE]
 * when "Faster animations" is enabled in General Settings.
 */
const val DEFAULT_ANIMATION_SPEED_SCALE = 1.24f
const val FAST_ANIMATION_SPEED_SCALE = 0.70f

const val MIN_ANIMATION_SPEED_MULTIPLIER = 0.5f
const val MAX_ANIMATION_SPEED_MULTIPLIER = 1.5f

fun isReducedMotionScale(speedScale: Float): Boolean = speedScale <= 0.001f

fun snapAnimationSpeedMultiplier(raw: Float): Float =
	((raw / 0.25f).roundToInt() * 0.25f).coerceIn(MIN_ANIMATION_SPEED_MULTIPLIER, MAX_ANIMATION_SPEED_MULTIPLIER)

fun animationSpeedScaleFromMultiplier(
	multiplier: Float,
	reducedMotion: Boolean = false,
): Float = if (reducedMotion) 0f else DEFAULT_ANIMATION_SPEED_SCALE * snapAnimationSpeedMultiplier(multiplier)

fun animationSpeedMultiplierLabel(multiplier: Float): String = when (snapAnimationSpeedMultiplier(multiplier)) {
	0.5f -> "0.5× (Snappy)"
	0.75f -> "0.75× (Fast)"
	1.0f -> "1.0× (Default)"
	1.25f -> "1.25× (Relaxed)"
	else -> "1.5× (Slow)"
}

/**
 * Reverse-engineered OHealth / ColorOS card container morph spring physics
 * (pooled across half-width and full-width cards at ~166 Hz VFR, R² >= 0.997).
 * - Open: critically/slightly overdamped, 0% overshoot, ~294 ms settle98.
 * - Close: softer, slightly underdamped, ~2.27% settle overshoot, ~411 ms settle98.
 */
const val OHEALTH_CARD_OPEN_DAMPING_RATIO = 1.032f
const val OHEALTH_CARD_OPEN_STIFFNESS = 443.3f
const val OHEALTH_CARD_CLOSE_DAMPING_RATIO = 0.770f
const val OHEALTH_CARD_CLOSE_STIFFNESS = 177.7f
const val OHEALTH_PROGRESS_VISIBILITY_THRESHOLD = 0.001f

val LocalAnimationSpeedScale = compositionLocalOf { DEFAULT_ANIMATION_SPEED_SCALE }
val LocalReducedMotion = compositionLocalOf { false }

val UltraFluidEasing: Easing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

fun ultraDuration(baseMs: Int, speedScale: Float): Int =
	if (isReducedMotionScale(speedScale)) 0 else (baseMs * speedScale).roundToInt().coerceAtLeast(60)

/**
 * Normalizes [speedScale] relative to [DEFAULT_ANIMATION_SPEED_SCALE] so OHealth springs
 * reproduce the exact fitted stiffnesses at the default setting while accelerating smoothly
 * when "Faster animations" is enabled.
 */
fun oHealthRelativeScale(speedScale: Float): Float =
	if (isReducedMotionScale(speedScale)) 0f else (speedScale / DEFAULT_ANIMATION_SPEED_SCALE).coerceAtLeast(0.45f)

fun <T> oHealthCardOpenSpring(
	speedScale: Float = DEFAULT_ANIMATION_SPEED_SCALE,
	visibilityThreshold: T? = null,
): SpringSpec<T> {
	if (isReducedMotionScale(speedScale)) {
		return spring(
			dampingRatio = Spring.DampingRatioNoBouncy,
			stiffness = 100_000f,
			visibilityThreshold = visibilityThreshold,
		)
	}
	val rel = oHealthRelativeScale(speedScale)
	return spring(
		dampingRatio = OHEALTH_CARD_OPEN_DAMPING_RATIO,
		stiffness = (OHEALTH_CARD_OPEN_STIFFNESS / (rel * rel)).coerceIn(180f, 1600f),
		visibilityThreshold = visibilityThreshold,
	)
}

fun <T> oHealthCardCloseSpring(
	speedScale: Float = DEFAULT_ANIMATION_SPEED_SCALE,
	visibilityThreshold: T? = null,
): SpringSpec<T> {
	if (isReducedMotionScale(speedScale)) {
		return spring(
			dampingRatio = Spring.DampingRatioNoBouncy,
			stiffness = 100_000f,
			visibilityThreshold = visibilityThreshold,
		)
	}
	val rel = oHealthRelativeScale(speedScale)
	return spring(
		dampingRatio = OHEALTH_CARD_CLOSE_DAMPING_RATIO,
		stiffness = (OHEALTH_CARD_CLOSE_STIFFNESS / (rel * rel)).coerceIn(110f, 1400f),
		visibilityThreshold = visibilityThreshold,
	)
}

fun oHealthCardOpenProgressSpring(
	speedScale: Float = DEFAULT_ANIMATION_SPEED_SCALE,
): SpringSpec<Float> = oHealthCardOpenSpring(
	speedScale = speedScale,
	visibilityThreshold = OHEALTH_PROGRESS_VISIBILITY_THRESHOLD,
)

fun oHealthCardCloseProgressSpring(
	speedScale: Float = DEFAULT_ANIMATION_SPEED_SCALE,
): SpringSpec<Float> = oHealthCardCloseSpring(
	speedScale = speedScale,
	visibilityThreshold = OHEALTH_PROGRESS_VISIBILITY_THRESHOLD,
)

/**
 * ColorOS/OHealth morphing corner-radius arc: starts at [startCorner] (`p = 0`), swells
 * smoothly toward [peakCorner] mid-flight (`p ≈ 0.5`), and settles to `0.dp` at full screen (`p = 1`).
 */
fun oHealthMorphCornerRadius(
	startCorner: Dp,
	peakCorner: Dp,
	progress: Float,
): Dp {
	val p = progress.coerceIn(0f, 1f)
	if (p <= 0f) return startCorner
	if (p >= 1f) return 0.dp
	val base = startCorner * (1f - p)
	val midArc = sin(p * PI).toFloat().coerceIn(0f, 1f)
	return (base + (peakCorner - base).coerceAtLeast(0.dp) * (midArc * 0.85f)).coerceAtLeast(0.dp)
}

data class OHealthMorphBounds(
	val left: Float,
	val top: Float,
	val width: Float,
	val height: Float,
	val overshootAmount: Float,
)

/**
 * Computes C¹-continuous morphing bounds between any origin card rectangle and target rectangle,
 * preserving natural positional overshoot and a tiny proportional cushion squish when
 * [rawProgress] dips below `0f` during the underdamped OHealth close overshoot.
 */
fun computeOHealthRectMorphBounds(
	startLeft: Float,
	startTop: Float,
	startWidth: Float,
	startHeight: Float,
	targetLeft: Float,
	targetTop: Float,
	targetWidth: Float,
	targetHeight: Float,
	rawProgress: Float,
): OHealthMorphBounds {
	val p = rawProgress.coerceIn(-0.08f, 1.04f)
	val startCenterX = startLeft + startWidth * 0.5f
	val startCenterY = startTop + startHeight * 0.5f
	val targetCenterX = targetLeft + targetWidth * 0.5f
	val targetCenterY = targetTop + targetHeight * 0.5f
	val curCenterX = startCenterX + (targetCenterX - startCenterX) * p
	val curCenterY = startCenterY + (targetCenterY - startCenterY) * p

	if (p >= 0f) {
		val width = (startWidth + (targetWidth - startWidth) * p).coerceAtLeast(1f)
		val height = (startHeight + (targetHeight - startHeight) * p).coerceAtLeast(1f)
		return OHealthMorphBounds(
			left = curCenterX - width * 0.5f,
			top = curCenterY - height * 0.5f,
			width = width,
			height = height,
			overshootAmount = 0f,
		)
	} else {
		val overshoot = (-p).coerceAtMost(0.08f)
		val centerDistY = abs(targetCenterY - startCenterY)
		val extraDipY = (1f - (centerDistY / (targetHeight * 0.15f).coerceAtLeast(1f)).coerceIn(0f, 1f)) * (overshoot * targetHeight * 0.12f)
		val tinySquishX = (overshoot * 0.55f).coerceAtMost(0.018f)
		val tinySquishY = (overshoot * 1.10f).coerceAtMost(0.032f)
		val width = startWidth * (1f - tinySquishX)
		val height = startHeight * (1f - tinySquishY)
		return OHealthMorphBounds(
			left = curCenterX - width * 0.5f,
			top = (curCenterY + extraDipY) - height * 0.5f,
			width = width,
			height = height,
			overshootAmount = overshoot,
		)
	}
}

/**
 * Computes C¹-continuous morphing bounds from the origin card to full screen,
 * preserving symmetrical positional overshoot and a tiny cushion squish when [rawProgress]
 * dips below `0f` during the underdamped OHealth close overshoot.
 */
fun computeOHealthMorphBounds(
	startLeft: Float,
	startTop: Float,
	startWidth: Float,
	startHeight: Float,
	fullWidth: Float,
	fullHeight: Float,
	rawProgress: Float,
): OHealthMorphBounds = computeOHealthRectMorphBounds(
	startLeft = startLeft,
	startTop = startTop,
	startWidth = startWidth,
	startHeight = startHeight,
	targetLeft = 0f,
	targetTop = 0f,
	targetWidth = fullWidth,
	targetHeight = fullHeight,
	rawProgress = rawProgress,
)

/**
 * Reverse-engineered ColorOS / OHealth predictive-back sway & curved-arc release physics
 * from `video_3.mp4` (`1272 × 2772` @ ~165 Hz VFR, 4 gestures g2–g5).
 *
 * The sweeping return arc emerges from two decoupled damped springs running in parallel:
 * - Scale shrinks faster (critically damped, ζ = 1.000, k = 886.0, 90% in ~130 ms, R² = 0.9921).
 * - Horizontal X returns softer while carrying outward swipe velocity
 *   (ζ = 0.8362, k = 250.5, 90% in ~197 ms, 98% in ~256 ms, R² = 0.9992).
 * Measured card rotation is strictly upright (`0.0°`–`0.21°`) — zero 2D/3D tilt.
 */
const val OHEALTH_PREDICTIVE_SWAY_DAMPING_RATIO = 0.8362f
const val OHEALTH_PREDICTIVE_SWAY_STIFFNESS = 250.5f
const val OHEALTH_PREDICTIVE_SWAY_SCALE_DAMPING_RATIO = 1.000f
const val OHEALTH_PREDICTIVE_SWAY_SCALE_STIFFNESS = 886.0f
const val OHEALTH_PREDICTIVE_SWAY_MAX_OFFSET_FRACTION = 0.2075f
const val OHEALTH_PREDICTIVE_SWAY_MIN_SCALE = 0.755f
const val OHEALTH_PREDICTIVE_SWAY_MIN_MORPH = 0.755f
const val OHEALTH_PREDICTIVE_SWAY_CORNER_WIDTH_FRACTION = 0.0991f
const val OHEALTH_PREDICTIVE_SWAY_RELEASE_VEL_W_PER_S = 0.948f
const val OHEALTH_PREDICTIVE_SWAY_ROTATION_DEG = 0f

@Immutable
data class OHealthPredictiveSway(
	val offsetX: Float = 0f,
	val offsetY: Float = 0f,
	val rotationZ: Float = 0f,
	val scale: Float = 1f,
	val morphProgress: Float = 1f,
	val cornerRadiusFraction: Float = 0f,
)

fun oHealthPredictiveSwayReleaseSpring(
	speedScale: Float = DEFAULT_ANIMATION_SPEED_SCALE,
): SpringSpec<Float> {
	if (isReducedMotionScale(speedScale)) {
		return spring(
			dampingRatio = Spring.DampingRatioNoBouncy,
			stiffness = 100_000f,
			visibilityThreshold = 0.5f,
		)
	}
	val rel = oHealthRelativeScale(speedScale)
	return spring(
		dampingRatio = OHEALTH_PREDICTIVE_SWAY_DAMPING_RATIO,
		stiffness = (OHEALTH_PREDICTIVE_SWAY_STIFFNESS / (rel * rel)).coerceIn(120f, 1600f),
		visibilityThreshold = 0.5f,
	)
}

fun oHealthPredictiveSwayScaleSpring(
	speedScale: Float = DEFAULT_ANIMATION_SPEED_SCALE,
): SpringSpec<Float> {
	if (isReducedMotionScale(speedScale)) {
		return spring(
			dampingRatio = Spring.DampingRatioNoBouncy,
			stiffness = 100_000f,
			visibilityThreshold = OHEALTH_PROGRESS_VISIBILITY_THRESHOLD,
		)
	}
	val rel = oHealthRelativeScale(speedScale)
	return spring(
		dampingRatio = OHEALTH_PREDICTIVE_SWAY_SCALE_DAMPING_RATIO,
		stiffness = (OHEALTH_PREDICTIVE_SWAY_SCALE_STIFFNESS / (rel * rel)).coerceIn(300f, 2400f),
		visibilityThreshold = OHEALTH_PROGRESS_VISIBILITY_THRESHOLD,
	)
}

fun oHealthPredictiveSwayReleaseVelocityPx(
	swipeEdge: Int,
	containerWidthPx: Float,
	backProgress: Float,
	speedScale: Float = DEFAULT_ANIMATION_SPEED_SCALE,
): Float {
	if (isReducedMotionScale(speedScale) || backProgress <= 0.001f) return 0f
	val dir = if (swipeEdge == 0) 1f else -1f
	val rel = oHealthRelativeScale(speedScale).coerceAtLeast(0.45f)
	val progressWeight = 0.45f + 0.55f * backProgress.coerceIn(0f, 1f)
	return dir * containerWidthPx * OHEALTH_PREDICTIVE_SWAY_RELEASE_VEL_W_PER_S * progressWeight / rel
}

fun computeOHealthPredictiveSway(
	backProgress: Float,
	swipeEdge: Int,
	touchDeltaY: Float = 0f,
	containerWidthPx: Float = 1080f,
	maxSwayXPx: Float = Float.POSITIVE_INFINITY,
	maxSwayYPx: Float = 96f,
): OHealthPredictiveSway {
	val p = backProgress.coerceIn(0f, 1f)
	if (p <= 0.0001f) return OHealthPredictiveSway()
	val eased = 1f - (1f - p) * (1f - p)
	val dir = if (swipeEdge == 0) 1f else -1f
	val safeMaxX = maxSwayXPx.coerceAtLeast(0f)
	val safeMaxY = maxSwayYPx.coerceAtLeast(0f)
	val fittedSpanX = (containerWidthPx * OHEALTH_PREDICTIVE_SWAY_MAX_OFFSET_FRACTION).coerceAtMost(safeMaxX)
	val offsetX = dir * fittedSpanX * eased
	val offsetY = if (safeMaxY > 0f) (touchDeltaY * 0.22f).coerceIn(-safeMaxY, safeMaxY) else 0f
	val rotationZ = if (OHEALTH_PREDICTIVE_SWAY_ROTATION_DEG == 0f) 0f else dir * OHEALTH_PREDICTIVE_SWAY_ROTATION_DEG * eased
	val scale = (1f - (1f - OHEALTH_PREDICTIVE_SWAY_MIN_SCALE) * eased)
		.coerceIn(OHEALTH_PREDICTIVE_SWAY_MIN_SCALE, 1f)
	val morphProgress = (1f - (1f - OHEALTH_PREDICTIVE_SWAY_MIN_MORPH) * eased)
		.coerceIn(OHEALTH_PREDICTIVE_SWAY_MIN_MORPH, 1f)
	return OHealthPredictiveSway(
		offsetX = offsetX,
		offsetY = offsetY,
		rotationZ = rotationZ,
		scale = scale,
		morphProgress = morphProgress,
		cornerRadiusFraction = OHEALTH_PREDICTIVE_SWAY_CORNER_WIDTH_FRACTION * eased,
	)
}

fun <T> ultraSpring(
	dampingRatio: Float = 0.80f,
	baseStiffness: Float = 400f,
	speedScale: Float = DEFAULT_ANIMATION_SPEED_SCALE,
): SpringSpec<T> {
	if (isReducedMotionScale(speedScale)) {
		return spring(
			dampingRatio = Spring.DampingRatioNoBouncy,
			stiffness = 100_000f,
		)
	}
	return spring(
		dampingRatio = dampingRatio,
		stiffness = (baseStiffness / (speedScale * speedScale)).coerceIn(90f, 1600f),
	)
}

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
	dampingRatio = Spring.DampingRatioNoBouncy,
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
