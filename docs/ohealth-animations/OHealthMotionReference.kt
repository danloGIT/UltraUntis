package ohealth.motion.reference

import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * Standalone reference snapshot of the reverse-engineered OHealth / ColorOS
 * card container morph spring physics (~165 Hz VFR, R² >= 0.997).
 *
 * Production usage lives in:
 * `core/ui/src/main/java/com/sapuseven/untis/core/ui/common/UltraMotion.kt`
 */
const val OHEALTH_CARD_OPEN_DAMPING_RATIO = 1.032f
const val OHEALTH_CARD_OPEN_STIFFNESS = 443.3f
const val OHEALTH_CARD_CLOSE_DAMPING_RATIO = 0.770f
const val OHEALTH_CARD_CLOSE_STIFFNESS = 177.7f
const val OHEALTH_PROGRESS_VISIBILITY_THRESHOLD = 0.001f

/**
 * Reverse-engineered ColorOS / OHealth predictive-back sway & curved-arc release physics
 * from `video_3.mp4` (`1272 × 2772` @ ~165 Hz VFR, 4 gestures g2–g5).
 *
 * The curved return arc arises naturally from two decoupled damped springs:
 * - Scale shrinks ultra-fast (critically damped, ζ = 1.000, k = 886.0, 90% in ~130 ms, R² = 0.9921).
 * - Horizontal X returns softer while carrying outward swipe velocity
 *   (ζ = 0.8362, k = 250.5, 90% in ~197 ms, 98% in ~256 ms, R² = 0.9992).
 * Measured card rotation is strictly upright (`0.0°`–`0.21°`).
 */
const val OHEALTH_PREDICTIVE_SWAY_DAMPING_RATIO = 0.8362f
const val OHEALTH_PREDICTIVE_SWAY_STIFFNESS = 250.5f
const val OHEALTH_PREDICTIVE_SWAY_SCALE_DAMPING_RATIO = 1.000f
const val OHEALTH_PREDICTIVE_SWAY_SCALE_STIFFNESS = 886.0f
const val OHEALTH_PREDICTIVE_SWAY_MAX_OFFSET_FRACTION = 0.2075f
const val OHEALTH_PREDICTIVE_SWAY_MIN_SCALE = 0.755f
const val OHEALTH_PREDICTIVE_SWAY_CORNER_WIDTH_FRACTION = 0.0991f
const val OHEALTH_PREDICTIVE_SWAY_RELEASE_VEL_W_PER_S = 0.948f
const val OHEALTH_PREDICTIVE_SWAY_ROTATION_DEG = 0f

fun <T> oHealthCardOpenSpring(
	visibilityThreshold: T? = null,
): SpringSpec<T> = spring(
	dampingRatio = OHEALTH_CARD_OPEN_DAMPING_RATIO,
	stiffness = OHEALTH_CARD_OPEN_STIFFNESS,
	visibilityThreshold = visibilityThreshold,
)

fun <T> oHealthCardCloseSpring(
	visibilityThreshold: T? = null,
): SpringSpec<T> = spring(
	dampingRatio = OHEALTH_CARD_CLOSE_DAMPING_RATIO,
	stiffness = OHEALTH_CARD_CLOSE_STIFFNESS,
	visibilityThreshold = visibilityThreshold,
)

fun oHealthPredictiveSwayReleaseSpring(): SpringSpec<Float> = spring(
	dampingRatio = OHEALTH_PREDICTIVE_SWAY_DAMPING_RATIO,
	stiffness = OHEALTH_PREDICTIVE_SWAY_STIFFNESS,
	visibilityThreshold = 0.5f,
)

fun oHealthPredictiveSwayScaleSpring(): SpringSpec<Float> = spring(
	dampingRatio = OHEALTH_PREDICTIVE_SWAY_SCALE_DAMPING_RATIO,
	stiffness = OHEALTH_PREDICTIVE_SWAY_SCALE_STIFFNESS,
	visibilityThreshold = OHEALTH_PROGRESS_VISIBILITY_THRESHOLD,
)

fun oHealthPredictiveSwayReleaseVelocityPx(
	swipeEdge: Int,
	containerWidthPx: Float,
	backProgress: Float,
): Float {
	if (backProgress <= 0.001f) return 0f
	val dir = if (swipeEdge == 0) 1f else -1f
	val progressWeight = 0.45f + 0.55f * backProgress.coerceIn(0f, 1f)
	return dir * containerWidthPx * OHEALTH_PREDICTIVE_SWAY_RELEASE_VEL_W_PER_S * progressWeight
}

data class OHealthPredictiveSway(
	val offsetX: Float = 0f,
	val offsetY: Float = 0f,
	val rotationZ: Float = 0f,
	val scale: Float = 1f,
	val morphProgress: Float = 1f,
	val cornerRadiusFraction: Float = 0f,
)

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
	val fittedSpanX = (containerWidthPx * OHEALTH_PREDICTIVE_SWAY_MAX_OFFSET_FRACTION)
		.coerceAtMost(maxSwayXPx.coerceAtLeast(0f))
	val offsetX = dir * fittedSpanX * eased
	val safeMaxY = maxSwayYPx.coerceAtLeast(0f)
	val offsetY = if (safeMaxY > 0f) (touchDeltaY * 0.22f).coerceIn(-safeMaxY, safeMaxY) else 0f
	val rotationZ = if (OHEALTH_PREDICTIVE_SWAY_ROTATION_DEG == 0f) 0f else dir * OHEALTH_PREDICTIVE_SWAY_ROTATION_DEG * eased
	val scale = (1f - (1f - OHEALTH_PREDICTIVE_SWAY_MIN_SCALE) * eased)
		.coerceIn(OHEALTH_PREDICTIVE_SWAY_MIN_SCALE, 1f)
	return OHealthPredictiveSway(
		offsetX = offsetX,
		offsetY = offsetY,
		rotationZ = rotationZ,
		scale = scale,
		morphProgress = scale,
		cornerRadiusFraction = OHEALTH_PREDICTIVE_SWAY_CORNER_WIDTH_FRACTION * eased,
	)
}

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
