package com.sapuseven.untis.core.ui.common

import android.os.Build
import android.view.RoundedCorner
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Immutable
data class DeviceCornerRadii(
	val topStart: Dp = 0.dp,
	val topEnd: Dp = 0.dp,
	val bottomStart: Dp = 0.dp,
	val bottomEnd: Dp = 0.dp,
) {
	val hasRoundedDisplay: Boolean
		get() = bottomStart > 8.dp || bottomEnd > 8.dp

	val hasRoundedTop: Boolean
		get() = topStart > 8.dp || topEnd > 8.dp

	fun concentricBottomRadius(
		inset: Dp,
		min: Dp = 22.dp,
		max: Dp = 40.dp,
	): Dp {
		if (!hasRoundedDisplay) return (min + 4.dp).coerceAtMost(max)
		val base = minOf(bottomStart, bottomEnd)
		return (base - inset).coerceIn(min, max)
	}

	fun concentricTopRadius(
		inset: Dp,
		min: Dp = 20.dp,
		max: Dp = 36.dp,
	): Dp {
		val base = minOf(topStart, topEnd)
		if (base <= 8.dp) return (min + 4.dp).coerceAtMost(max)
		return (base - inset).coerceIn(min, max)
	}

	fun sheetTopRadius(
		inset: Dp = 6.dp,
		fallback: Dp = 30.dp,
		min: Dp = 24.dp,
		max: Dp = 44.dp,
	): Dp {
		if (!hasRoundedTop) return fallback.coerceIn(min, max)
		val base = minOf(topStart, topEnd)
		return (base - inset).coerceIn(min, max)
	}

	fun sheetBottomRadius(
		inset: Dp = 6.dp,
		fallback: Dp = 28.dp,
		min: Dp = 24.dp,
		max: Dp = 44.dp,
	): Dp {
		if (!hasRoundedDisplay) return fallback.coerceIn(min, max)
		val base = minOf(bottomStart, bottomEnd)
		return (base - inset).coerceIn(min, max)
	}
}

@Composable
fun rememberDeviceCornerRadii(): DeviceCornerRadii {
	if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
		return DeviceCornerRadii()
	}
	val view = LocalView.current
	val density = LocalDensity.current
	val insets = view.rootWindowInsets
	return remember(insets, density.density) {
		if (insets == null) {
			DeviceCornerRadii()
		} else {
			val tl = insets.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius ?: 0
			val tr = insets.getRoundedCorner(RoundedCorner.POSITION_TOP_RIGHT)?.radius ?: 0
			val bl = insets.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_LEFT)?.radius ?: 0
			val br = insets.getRoundedCorner(RoundedCorner.POSITION_BOTTOM_RIGHT)?.radius ?: 0
			with(density) {
				DeviceCornerRadii(
					topStart = tl.toDp(),
					topEnd = tr.toDp(),
					bottomStart = bl.toDp(),
					bottomEnd = br.toDp(),
				)
			}
		}
	}
}
