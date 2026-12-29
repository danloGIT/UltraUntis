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
		assertEquals(1.0f, rec.liquidGlassRenderScale)
		assertTrue(rec.liquidGlassEnable)
		assertEquals(5f, rec.liquidGlassBlurDp)
		assertTrue(rec.dynamicBlurEnable)
		assertEquals(20f, rec.dynamicBlurIntensityDp)
		assertTrue(rec.lessonCancelledGlowEnable)
		assertTrue(rec.enableSharedTransitions)
		assertFalse(rec.fastAnimations)
	}

	@Test
	fun evaluate_onePlus15At166HzSustainedKeepsFullNativeQualityWithZeroDownscaling() {
		val rec = PerformanceAutoTuner.evaluate(
			avgFps = 165f,
			p95FrameMs = 6.6f,
			jankFrames = 0,
			totalFrames = 300,
			targetRefreshRateHz = 166f,
		)
		assertEquals(PerformanceTier.ULTRA, rec.tier)
		assertEquals(1.0f, rec.liquidGlassRenderScale)
		assertTrue(rec.summary.contains("Native 100%"), "Expected summary to report Native 100%, got: ${rec.summary}")
		assertEquals(5f, rec.liquidGlassBlurDp)
		assertEquals(20f, rec.dynamicBlurIntensityDp)
	}

	@Test
	fun evaluate_166HzThrottledAppliesLightDownscaling() {
		val rec = PerformanceAutoTuner.evaluate(
			avgFps = 72f,
			p95FrameMs = 16.5f,
			jankFrames = 4,
			totalFrames = 200,
			targetRefreshRateHz = 166f,
		)
		assertEquals(PerformanceTier.ULTRA, rec.tier)
		assertEquals(0.75f, rec.liquidGlassRenderScale)
	}

	@Test
	fun evaluate_120HzSlightDropApplies85PercentScale() {
		val rec = PerformanceAutoTuner.evaluate(
			avgFps = 95f,
			p95FrameMs = 13.0f,
			jankFrames = 2,
			totalFrames = 200,
			targetRefreshRateHz = 120f,
		)
		assertEquals(PerformanceTier.ULTRA, rec.tier)
		assertEquals(0.85f, rec.liquidGlassRenderScale)
	}

	@Test
	fun evaluate_90HzAnd60HzRockSolidKeepNative100Percent() {
		val rec90 = PerformanceAutoTuner.evaluate(
			avgFps = 88f,
			p95FrameMs = 12.0f,
			jankFrames = 1,
			totalFrames = 180,
			targetRefreshRateHz = 90f,
		)
		assertEquals(PerformanceTier.ULTRA, rec90.tier)
		assertEquals(1.0f, rec90.liquidGlassRenderScale)

		val rec60 = PerformanceAutoTuner.evaluate(
			avgFps = 59f,
			p95FrameMs = 17.2f,
			jankFrames = 1,
			totalFrames = 120,
			targetRefreshRateHz = 60f,
		)
		assertEquals(PerformanceTier.ULTRA, rec60.tier)
		assertEquals(1.0f, rec60.liquidGlassRenderScale)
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
		assertEquals(0.60f, rec.liquidGlassRenderScale)
		assertEquals(12f, rec.liquidGlassBlurDp)
		assertEquals(16f, rec.dynamicBlurIntensityDp)
		assertTrue(rec.summary.contains("Half-Rate Glass"))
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
		assertEquals(0.42f, rec.liquidGlassRenderScale)
		assertTrue(rec.liquidGlassEnable)
		assertEquals(16f, rec.liquidGlassBlurDp)
		assertEquals(14f, rec.dynamicBlurIntensityDp)
		assertFalse(rec.lessonCancelledGlowEnable)
		assertTrue(rec.enableSharedTransitions)
		assertTrue(rec.summary.contains("Half-Rate Glass"))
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
		assertEquals(0.35f, rec.liquidGlassRenderScale)
		assertTrue(rec.liquidGlassEnable)
		assertEquals(22f, rec.liquidGlassBlurDp)
		assertFalse(rec.dynamicBlurEnable)
		assertEquals(0f, rec.dynamicBlurIntensityDp)
		assertFalse(rec.lessonCancelledGlowEnable)
		assertFalse(rec.enableSharedTransitions)
		assertTrue(rec.fastAnimations)
		assertTrue(rec.summary.contains("Half-Rate Glass"))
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
