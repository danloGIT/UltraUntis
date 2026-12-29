package com.sapuseven.untis.core.ui.common

import com.sapuseven.untis.core.ui.preferences.formatHourRange
import com.sapuseven.untis.core.ui.preferences.parseHourRange
import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsControlsHelperTest {

	@Test
	fun snapAnimationSpeedMultiplierClampsAndQuantizesToQuarterSteps() {
		assertEquals(0.5f, snapAnimationSpeedMultiplier(0.2f), 0.0001f)
		assertEquals(0.5f, snapAnimationSpeedMultiplier(0.52f), 0.0001f)
		assertEquals(0.75f, snapAnimationSpeedMultiplier(0.74f), 0.0001f)
		assertEquals(1.0f, snapAnimationSpeedMultiplier(1.0f), 0.0001f)
		assertEquals(1.25f, snapAnimationSpeedMultiplier(1.20f), 0.0001f)
		assertEquals(1.5f, snapAnimationSpeedMultiplier(1.9f), 0.0001f)
	}

	@Test
	fun animationSpeedScaleMatchesDefaultAtOneX() {
		assertEquals(DEFAULT_ANIMATION_SPEED_SCALE, animationSpeedScaleFromMultiplier(1.0f), 0.0001f)
		assertEquals(DEFAULT_ANIMATION_SPEED_SCALE * 0.5f, animationSpeedScaleFromMultiplier(0.5f), 0.0001f)
		assertEquals("1.0× (Default)", animationSpeedMultiplierLabel(1.0f))
		assertEquals("0.5× (Snappy)", animationSpeedMultiplierLabel(0.5f))
		assertEquals("1.5× (Slow)", animationSpeedMultiplierLabel(1.5f))
	}

	@Test
	fun hourRangeParsesAndFormatsCleanly() {
		assertEquals(1 to 10, parseHourRange("", 10))
		assertEquals(2 to 8, parseHourRange("2-8", 10))
		assertEquals(1 to 6, parseHourRange("0-6", 10))
		assertEquals(3 to 10, parseHourRange("3-99", 10))
		assertEquals("", formatHourRange(1, 10, 10))
		assertEquals("2-8", formatHourRange(2, 8, 10))
	}
}
