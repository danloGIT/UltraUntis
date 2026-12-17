package com.sapuseven.untis.core.ui.glass

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class UltraLiquidGlassScaleTest {

	@Test
	fun computeGlassBackdropScale_downscalesProgressivelyWithHigherBlur() {
		val radii = listOf(0f, 2f, 5f, 12f, 20f, 28f)
		val scales = radii.map(::computeGlassBackdropScale)

		assertEquals(1.0f, scales[0])
		assertEquals(0.70f, scales[1])
		assertEquals(0.50f, scales[2])
		assertEquals(0.35f, scales[3])
		assertEquals(0.25f, scales[4])
		assertEquals(0.18f, scales[5])

		for (i in 1 until scales.size) {
			assertTrue(scales[i] <= scales[i - 1], "Expected scale to monotonically decrease as blur rises")
		}
		assertTrue(scales.all { it in 0.18f..1.0f })
	}

	@Test
	fun computeFrostedBarBackdropScale_downscalesProgressivelyWithHigherBlur() {
		val radii = listOf(0f, 5f, 14f, 24f)
		val scales = radii.map(::computeFrostedBarBackdropScale)

		assertEquals(1.0f, scales[0])
		assertEquals(0.50f, scales[1])
		assertEquals(0.35f, scales[2])
		assertEquals(0.25f, scales[3])
	}
}
