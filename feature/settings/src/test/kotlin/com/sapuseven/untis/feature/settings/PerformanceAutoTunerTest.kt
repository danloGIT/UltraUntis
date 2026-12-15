package com.sapuseven.untis.feature.settings

import com.sapuseven.untis.core.ui.dev.PerformanceAutoTuner
import com.sapuseven.untis.core.ui.dev.PerformanceTier
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class PerformanceAutoTunerTest {

	@Test
	fun evaluate_selectsUltraWhenFpsHighAndJankLow() {
		val rec = PerformanceAutoTuner.evaluate(
			avgFps = 118f,
			p95FrameMs = 11.2f,
			jankFrames = 2,
			totalFrames = 240,
			targetRefreshRateHz = 120f,
		)
		assertEquals(PerformanceTier.ULTRA, rec.tier)
		assertTrue(rec.liquidGlassEnable)
		assertEquals(14f, rec.liquidGlassBlurDp)
		assertTrue(rec.dynamicBlurEnable)
		assertEquals(16f, rec.dynamicBlurIntensityDp)
		assertTrue(rec.lessonCancelledGlowEnable)
		assertTrue(rec.enableSharedTransitions)
		assertFalse(rec.fastAnimations)
	}

	@Test
	fun evaluate_downgradesHighFpsWithExcessiveJankToBalanced() {
		val rec = PerformanceAutoTuner.evaluate(
			avgFps = 56f,
			p95FrameMs = 20f,
			jankFrames = 30,
			totalFrames = 200, // 15% jank > 8% cutoff
		)
		assertEquals(PerformanceTier.BALANCED, rec.tier)
		assertEquals(10f, rec.liquidGlassBlurDp)
		assertEquals(11f, rec.dynamicBlurIntensityDp)
	}

	@Test
	fun evaluate_selectsPerformanceOnModerateDevice() {
		val rec = PerformanceAutoTuner.evaluate(
			avgFps = 38f,
			p95FrameMs = 33f,
			jankFrames = 40,
			totalFrames = 100,
		)
		assertEquals(PerformanceTier.PERFORMANCE, rec.tier)
		assertTrue(rec.liquidGlassEnable)
		assertEquals(0f, rec.liquidGlassBlurDp)
		assertEquals(8f, rec.dynamicBlurIntensityDp)
		assertFalse(rec.lessonCancelledGlowEnable)
		assertTrue(rec.enableSharedTransitions)
	}

	@Test
	fun evaluate_selectsLiteOnLowFps() {
		val rec = PerformanceAutoTuner.evaluate(
			avgFps = 22f,
			p95FrameMs = 54f,
			jankFrames = 90,
			totalFrames = 100,
		)
		assertEquals(PerformanceTier.LITE, rec.tier)
		assertFalse(rec.liquidGlassEnable)
		assertEquals(0f, rec.liquidGlassBlurDp)
		assertFalse(rec.dynamicBlurEnable)
		assertEquals(0f, rec.dynamicBlurIntensityDp)
		assertFalse(rec.lessonCancelledGlowEnable)
		assertFalse(rec.enableSharedTransitions)
		assertTrue(rec.fastAnimations)
	}

	@Test
	fun evaluate_handlesZeroOrInvalidFramesSafely() {
		val zeroFrames = PerformanceAutoTuner.evaluate(
			avgFps = 0f,
			p95FrameMs = 0f,
			jankFrames = 0,
			totalFrames = 0,
		)
		assertEquals(PerformanceTier.BALANCED, zeroFrames.tier)

		val nanFrames = PerformanceAutoTuner.evaluate(
			avgFps = Float.NaN,
			p95FrameMs = 16f,
			jankFrames = 0,
			totalFrames = 60,
		)
		assertEquals(PerformanceTier.BALANCED, nanFrames.tier)
	}

	@Test
	fun tierFromId_resolvesKnownAndRejectsUnknown() {
		assertEquals(PerformanceTier.ULTRA, PerformanceAutoTuner.tierFromId("ultra"))
		assertEquals(PerformanceTier.LITE, PerformanceAutoTuner.tierFromId("LITE"))
		assertNull(PerformanceAutoTuner.tierFromId("unknown"))
	}
}
