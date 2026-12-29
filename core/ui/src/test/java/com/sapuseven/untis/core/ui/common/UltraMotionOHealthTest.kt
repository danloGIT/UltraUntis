package com.sapuseven.untis.core.ui.common

import androidx.compose.animation.core.TargetBasedAnimation
import androidx.compose.animation.core.VectorConverter
import androidx.compose.ui.unit.dp
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UltraMotionOHealthTest {

	@Test
	fun defaultScaleMatchesFittedOHealthOpenSpring() {
		val open = oHealthCardOpenProgressSpring(DEFAULT_ANIMATION_SPEED_SCALE)
		assertEquals(OHEALTH_CARD_OPEN_DAMPING_RATIO, open.dampingRatio, 0.0001f)
		assertEquals(OHEALTH_CARD_OPEN_STIFFNESS, open.stiffness, 0.0001f)
		assertEquals(OHEALTH_PROGRESS_VISIBILITY_THRESHOLD, open.visibilityThreshold ?: 0f, 0.0001f)
	}

	@Test
	fun defaultScaleMatchesFittedOHealthCloseSpring() {
		val close = oHealthCardCloseProgressSpring(DEFAULT_ANIMATION_SPEED_SCALE)
		assertEquals(OHEALTH_CARD_CLOSE_DAMPING_RATIO, close.dampingRatio, 0.0001f)
		assertEquals(OHEALTH_CARD_CLOSE_STIFFNESS, close.stiffness, 0.0001f)
		assertEquals(OHEALTH_PROGRESS_VISIBILITY_THRESHOLD, close.visibilityThreshold ?: 0f, 0.0001f)
	}

	@Test
	fun fastAnimationScaleIncreasesStiffnessWhilePreservingDamping() {
		val defaultOpen = oHealthCardOpenProgressSpring(DEFAULT_ANIMATION_SPEED_SCALE)
		val fastOpen = oHealthCardOpenProgressSpring(FAST_ANIMATION_SPEED_SCALE)
		assertTrue(fastOpen.stiffness > defaultOpen.stiffness)
		assertEquals(defaultOpen.dampingRatio, fastOpen.dampingRatio, 0.0001f)

		val defaultClose = oHealthCardCloseProgressSpring(DEFAULT_ANIMATION_SPEED_SCALE)
		val fastClose = oHealthCardCloseProgressSpring(FAST_ANIMATION_SPEED_SCALE)
		assertTrue(fastClose.stiffness > defaultClose.stiffness)
		assertEquals(defaultClose.dampingRatio, fastClose.dampingRatio, 0.0001f)
	}

	@Test
	fun morphCornerRadiusFollowsOHealthArc() {
		val start = 14.dp
		val peak = 34.dp
		assertEquals(start, oHealthMorphCornerRadius(start, peak, 0f))
		val mid = oHealthMorphCornerRadius(start, peak, 0.5f)
		assertTrue("Expected mid corner radius > start ($start), got $mid", mid > start)
		assertTrue("Expected mid corner radius <= peak ($peak), got $mid", mid <= peak)
		assertEquals(0.dp, oHealthMorphCornerRadius(start, peak, 1f))
	}

	@Test
	fun closeProgressSpringOvershootsBelowZeroAndSpringsBack() {
		val anim = TargetBasedAnimation(
			animationSpec = oHealthCardCloseProgressSpring(DEFAULT_ANIMATION_SPEED_SCALE),
			typeConverter = Float.VectorConverter,
			initialValue = 1f,
			targetValue = 0f,
		)
		val durationNanos = anim.durationNanos
		var minValue = Float.MAX_VALUE
		val steps = 200
		for (i in 0..steps) {
			val t = (durationNanos * i) / steps
			val v = anim.getValueFromNanos(t)
			if (v < minValue) minValue = v
		}
		val endValue = anim.getValueFromNanos(durationNanos)
		assertTrue("Expected close spring overshoot < -0.015f, got $minValue", minValue < -0.015f)
		assertTrue("Expected close spring settle near 0f, got $endValue", abs(endValue) <= 0.002f)
	}

	@Test
	fun computeOHealthMorphBoundsCompressesSymmetricallyOnCloseOvershoot() {
		val startLeft = 24f
		val startTop = 300f
		val startWidth = 360f
		val startHeight = 80f
		val fullWidth = 1080f
		val fullHeight = 2400f

		val atStart = computeOHealthMorphBounds(startLeft, startTop, startWidth, startHeight, fullWidth, fullHeight, 0f)
		assertEquals(startLeft, atStart.left, 0.001f)
		assertEquals(startTop, atStart.top, 0.001f)
		assertEquals(startWidth, atStart.width, 0.001f)
		assertEquals(startHeight, atStart.height, 0.001f)
		assertEquals(0f, atStart.overshootAmount, 0.0001f)

		val atEnd = computeOHealthMorphBounds(startLeft, startTop, startWidth, startHeight, fullWidth, fullHeight, 1f)
		assertEquals(0f, atEnd.left, 0.001f)
		assertEquals(0f, atEnd.top, 0.001f)
		assertEquals(fullWidth, atEnd.width, 0.001f)
		assertEquals(fullHeight, atEnd.height, 0.001f)
		assertEquals(0f, atEnd.overshootAmount, 0.0001f)

		val atOvershoot = computeOHealthMorphBounds(startLeft, startTop, startWidth, startHeight, fullWidth, fullHeight, -0.0227f)
		assertTrue("Expected overshootAmount > 0f, got ${atOvershoot.overshootAmount}", atOvershoot.overshootAmount > 0f)
		assertTrue("Expected positional overshoot top < startTop, got ${atOvershoot.top}", atOvershoot.top < startTop)
		assertTrue("Expected tiny width squish in 0.97..0.999, got ${atOvershoot.width / startWidth}", atOvershoot.width in (startWidth * 0.97f)..(startWidth * 0.999f))
		assertTrue("Expected tiny height squish in 0.96..0.999, got ${atOvershoot.height / startHeight}", atOvershoot.height in (startHeight * 0.96f)..(startHeight * 0.999f))
	}

	@Test
	fun computeOHealthRectMorphBoundsMorphsBetweenArbitraryRects() {
		val rect0 = computeOHealthRectMorphBounds(
			startLeft = 40f,
			startTop = 260f,
			startWidth = 320f,
			startHeight = 72f,
			targetLeft = 100f,
			targetTop = 400f,
			targetWidth = 880f,
			targetHeight = 1100f,
			rawProgress = 0f,
		)
		assertEquals(40f, rect0.left, 0.001f)
		assertEquals(260f, rect0.top, 0.001f)
		assertEquals(320f, rect0.width, 0.001f)
		assertEquals(72f, rect0.height, 0.001f)

		val rect1 = computeOHealthRectMorphBounds(
			startLeft = 40f,
			startTop = 260f,
			startWidth = 320f,
			startHeight = 72f,
			targetLeft = 100f,
			targetTop = 400f,
			targetWidth = 880f,
			targetHeight = 1100f,
			rawProgress = 1f,
		)
		assertEquals(100f, rect1.left, 0.001f)
		assertEquals(400f, rect1.top, 0.001f)
		assertEquals(880f, rect1.width, 0.001f)
		assertEquals(1100f, rect1.height, 0.001f)

		val rectOver = computeOHealthRectMorphBounds(
			startLeft = 40f,
			startTop = 260f,
			startWidth = 320f,
			startHeight = 72f,
			targetLeft = 100f,
			targetTop = 400f,
			targetWidth = 880f,
			targetHeight = 1100f,
			rawProgress = -0.0227f,
		)
		assertTrue("Expected overshootAmount > 0f, got ${rectOver.overshootAmount}", rectOver.overshootAmount > 0f)
		assertTrue("Expected subtle width squish, got ${rectOver.width / 320f}", rectOver.width in (320f * 0.97f)..(320f * 0.999f))
		assertTrue("Expected subtle height squish, got ${rectOver.height / 72f}", rectOver.height in (72f * 0.96f)..(72f * 0.999f))
	}

	@Test
	fun video3PredictiveSwayMatchesFittedConstantsAndArcsOutwardOnRelease() {
		val releaseSpring = oHealthPredictiveSwayReleaseSpring(DEFAULT_ANIMATION_SPEED_SCALE)
		val scaleSpring = oHealthPredictiveSwayScaleSpring(DEFAULT_ANIMATION_SPEED_SCALE)
		assertEquals(OHEALTH_PREDICTIVE_SWAY_DAMPING_RATIO, releaseSpring.dampingRatio, 0.0001f)
		assertEquals(OHEALTH_PREDICTIVE_SWAY_STIFFNESS, releaseSpring.stiffness, 0.0001f)
		assertEquals(OHEALTH_PREDICTIVE_SWAY_SCALE_DAMPING_RATIO, scaleSpring.dampingRatio, 0.0001f)
		assertEquals(OHEALTH_PREDICTIVE_SWAY_SCALE_STIFFNESS, scaleSpring.stiffness, 0.0001f)
		assertTrue("Scale spring must settle faster than X sway spring to form curved arc", scaleSpring.stiffness > releaseSpring.stiffness)

		val widthPx = 1272f
		val startSway = computeOHealthPredictiveSway(backProgress = 0.65f, swipeEdge = 0, containerWidthPx = widthPx)
		val releaseVel = oHealthPredictiveSwayReleaseVelocityPx(swipeEdge = 0, containerWidthPx = widthPx, backProgress = 0.65f)
		val anim = TargetBasedAnimation(
			animationSpec = releaseSpring,
			typeConverter = Float.VectorConverter,
			initialValue = startSway.offsetX,
			targetValue = 0f,
			initialVelocity = releaseVel,
		)
		var peakX = startSway.offsetX
		val steps = 160
		for (i in 0..steps) {
			val x = anim.getValueFromNanos((anim.durationNanos * i) / steps)
			if (x > peakX) peakX = x
		}
		val endX = anim.getValueFromNanos(anim.durationNanos)
		assertTrue("Expected outward arc peak ($peakX) > release start (${startSway.offsetX})", peakX > startSway.offsetX)
		assertTrue("Expected sway spring to settle near 0, got $endX", abs(endX) <= 1.0f)
	}
}
