package com.sapuseven.untis.core.ui.glass

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class UltraLiquidGlassScaleTest {

	@Test
	fun computeGlassBackdropScale_nativeQualityKeepsFullResolutionAcrossAllBlurRadii() {
		val radii = listOf(0f, 2f, 5f, 12f, 20f, 28f)
		val scales = radii.map { computeGlassBackdropScale(it, renderScale = 1.0f) }
		assertTrue(scales.all { it == 1.0f }, "Expected native renderScale=1.0 to skip downscaling, got $scales")
	}

	@Test
	fun computeFrostedAndConstantBarScale_nativeQualityKeepsFullResolutionAcrossAllBlurRadii() {
		val radii = listOf(0f, 5f, 14f, 20f, 28f)
		val frostedScales = radii.map { computeFrostedBarBackdropScale(it, renderScale = 1.0f) }
		val constantScales = radii.map { computeConstantGlassBarBackdropScale(it, renderScale = 1.0f) }
		assertTrue(frostedScales.all { it == 1.0f }, "Expected native frosted bar scale 1.0, got $frostedScales")
		assertEquals(frostedScales, constantScales)
	}

	@Test
	fun computeGlassBackdropScale_lowRenderScaleDownscalesProgressivelyWithHigherBlur() {
		val radii = listOf(0f, 2f, 5f, 12f, 20f, 28f)
		val scales = radii.map { computeGlassBackdropScale(it, renderScale = 0.35f) }

		assertEquals(1.0f, scales[0])
		assertEquals(0.72f, scales[1], 1e-4f)
		assertEquals(0.50f, scales[2], 1e-4f)
		assertEquals(0.35f, scales[3], 1e-4f)
		assertEquals(0.25f, scales[4], 1e-4f)
		assertEquals(0.20f, scales[5], 1e-4f)

		for (i in 1 until scales.size) {
			assertTrue(scales[i] <= scales[i - 1], "Expected scale to monotonically decrease as blur rises")
		}
		assertTrue(scales.all { it in 0.20f..1.0f })
	}

	@Test
	fun computeFrostedBarBackdropScale_lowRenderScaleDownscalesProgressivelyWithHigherBlur() {
		val radii = listOf(0f, 5f, 14f, 24f)
		val scales = radii.map { computeFrostedBarBackdropScale(it, renderScale = 0.35f) }

		assertEquals(1.0f, scales[0])
		assertEquals(0.50f, scales[1], 1e-4f)
		assertEquals(0.35f, scales[2], 1e-4f)
		assertEquals(0.25f, scales[3], 1e-4f)
	}

	@Test
	fun computeBackdropScale_intermediateRenderScalesStayMonotonic() {
		val tiers = listOf(0.35f, 0.45f, 0.65f, 0.85f, 1.0f)
		val glassScalesAt5dp = tiers.map { computeGlassBackdropScale(effectiveBlurDp = 5f, renderScale = it) }
		val barScalesAt20dp = tiers.map { computeFrostedBarBackdropScale(maxBlurDp = 20f, renderScale = it) }

		assertTrue(glassScalesAt5dp[1] > 0.50f && glassScalesAt5dp[1] < 1.0f)
		assertTrue(glassScalesAt5dp[2] > glassScalesAt5dp[1] && glassScalesAt5dp[2] < 1.0f)
		assertTrue(glassScalesAt5dp[3] > glassScalesAt5dp[2] && glassScalesAt5dp[3] < 1.0f)

		for (i in 1 until tiers.size) {
			assertTrue(glassScalesAt5dp[i] > glassScalesAt5dp[i - 1])
			assertTrue(barScalesAt20dp[i] > barScalesAt20dp[i - 1])
		}
	}
}
