package com.sapuseven.untis.core.ui.common

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceCornersAndSquircleTest {

	@Test
	fun squareDisplayUsesFallbackSquircleRadii() {
		val square = DeviceCornerRadii()
		assertFalse(square.hasRoundedDisplay)
		assertFalse(square.hasRoundedTop)
		assertEquals(30.dp, square.sheetTopRadius(inset = 10.dp, fallback = 30.dp))
		assertEquals(28.dp, square.sheetBottomRadius(inset = 10.dp, fallback = 28.dp))
	}

	@Test
	fun roundedDisplayComputesConcentricTopAndBottomSheetRadii() {
		val rounded = DeviceCornerRadii(
			topStart = 44.dp,
			topEnd = 44.dp,
			bottomStart = 40.dp,
			bottomEnd = 40.dp,
		)
		assertTrue(rounded.hasRoundedDisplay)
		assertTrue(rounded.hasRoundedTop)
		assertEquals(34.dp, rounded.sheetTopRadius(inset = 10.dp, min = 24.dp, max = 44.dp))
		assertEquals(30.dp, rounded.sheetBottomRadius(inset = 10.dp, min = 24.dp, max = 44.dp))
	}

	@Test
	fun squircleShapeResolvesRtlCornersClampsToHalfMinAndPreservesValueEquality() {
		val shape = SquircleShape(topStart = 20.dp, topEnd = 10.dp, bottomEnd = 30.dp, bottomStart = 40.dp)
		val same = SquircleShape(topStart = 20.dp, topEnd = 10.dp, bottomEnd = 30.dp, bottomStart = 40.dp)
		val different = SquircleShape(20.dp)
		assertEquals(shape, same)
		assertEquals(shape.hashCode(), same.hashCode())
		assertNotEquals(shape, different)

		val density = Density(2f)
		val size = Size(width = 200f, height = 100f) // maxRadius = 50px = 25dp
		val ltrRadii = shape.resolveCornerRadiiPx(size, LayoutDirection.Ltr, density)
		assertArrayEquals(floatArrayOf(40f, 20f, 50f, 50f), ltrRadii, 0.01f)

		val rtlRadii = shape.resolveCornerRadiiPx(size, LayoutDirection.Rtl, density)
		assertArrayEquals(floatArrayOf(20f, 40f, 50f, 50f), rtlRadii, 0.01f)

		val emptyOutline = shape.createOutline(Size.Zero, LayoutDirection.Ltr, density)
		assertTrue(emptyOutline is Outline.Rectangle)
	}
}
