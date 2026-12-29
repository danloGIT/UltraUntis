package com.sapuseven.untis.core.ui.common

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class UltraMotionTest {

	@Test
	fun reducedMotion_collapsesDurationsAndRelativeScaleToZero() {
		val reducedScale = animationSpeedScaleFromMultiplier(1.0f, reducedMotion = true)
		assertEquals(0f, reducedScale)
		assertTrue(isReducedMotionScale(reducedScale))
		assertEquals(0, ultraDuration(220, reducedScale))
		assertEquals(0, ultraDuration(920, reducedScale))
		assertEquals(0f, oHealthRelativeScale(reducedScale))
	}

	@Test
	fun normalMotion_preservesMinimumDurationAndScalesRelativeToDefault() {
		val normalScale = animationSpeedScaleFromMultiplier(1.0f, reducedMotion = false)
		assertFalse(isReducedMotionScale(normalScale))
		assertEquals(DEFAULT_ANIMATION_SPEED_SCALE, normalScale)
		assertTrue(ultraDuration(220, normalScale) >= 60)
		assertEquals(1.0f, oHealthRelativeScale(normalScale))
	}

	@Test
	fun predictiveSway_zeroProgressReturnsIdentity() {
		val sway = computeOHealthPredictiveSway(
			backProgress = 0f,
			swipeEdge = 0,
			touchDeltaY = 120f,
		)
		assertEquals(OHealthPredictiveSway(), sway)
	}

	@Test
	fun predictiveSway_isSymmetricAcrossLeftAndRightEdgesAndStaysUpright() {
		val leftSwipe = computeOHealthPredictiveSway(
			backProgress = 0.6f,
			swipeEdge = 0,
			touchDeltaY = 40f,
			containerWidthPx = 1080f,
			maxSwayYPx = 96f,
		)
		val rightSwipe = computeOHealthPredictiveSway(
			backProgress = 0.6f,
			swipeEdge = 1,
			touchDeltaY = 40f,
			containerWidthPx = 1080f,
			maxSwayYPx = 96f,
		)
		assertTrue(leftSwipe.offsetX > 0f)
		assertEquals(0f, leftSwipe.rotationZ)
		assertEquals(0f, rightSwipe.rotationZ)
		assertEquals(-leftSwipe.offsetX, rightSwipe.offsetX, 0.001f)
		assertEquals(leftSwipe.offsetY, rightSwipe.offsetY, 0.001f)
		assertEquals(leftSwipe.scale, rightSwipe.scale, 0.001f)
		assertEquals(leftSwipe.morphProgress, rightSwipe.morphProgress, 0.001f)
		assertTrue(leftSwipe.cornerRadiusFraction > 0f)
	}

	@Test
	fun predictiveSway_growsMonotonicallyAndClampsVerticalDelta() {
		val early = computeOHealthPredictiveSway(backProgress = 0.25f, swipeEdge = 0, touchDeltaY = 999f, maxSwayYPx = 80f)
		val late = computeOHealthPredictiveSway(backProgress = 0.9f, swipeEdge = 0, touchDeltaY = -999f, maxSwayYPx = 80f)
		assertTrue(late.offsetX > early.offsetX)
		assertTrue(late.scale < early.scale)
		assertTrue(late.morphProgress < early.morphProgress)
		assertTrue(late.cornerRadiusFraction > early.cornerRadiusFraction)
		assertEquals(80f, early.offsetY, 0.001f)
		assertEquals(-80f, late.offsetY, 0.001f)
	}

	@Test
	fun predictiveSway_releaseVelocityMatchesSwipeDirectionAndZeroOnReducedMotion() {
		val leftVel = oHealthPredictiveSwayReleaseVelocityPx(0, containerWidthPx = 1080f, backProgress = 0.5f)
		val rightVel = oHealthPredictiveSwayReleaseVelocityPx(1, containerWidthPx = 1080f, backProgress = 0.5f)
		assertTrue(leftVel > 0f)
		assertEquals(-leftVel, rightVel, 0.001f)
		assertEquals(0f, oHealthPredictiveSwayReleaseVelocityPx(0, 1080f, 0.5f, speedScale = 0f))
	}
}
