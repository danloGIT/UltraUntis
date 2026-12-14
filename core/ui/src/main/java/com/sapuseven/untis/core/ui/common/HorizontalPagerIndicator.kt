package com.sapuseven.untis.core.ui.common

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.theme.LocalContentColor
import kotlin.math.abs
import kotlin.math.absoluteValue
import kotlin.math.sign

@Composable
fun HorizontalPagerIndicator(
	pagerState: PagerState,
	modifier: Modifier = Modifier,
	pageCount: Int = pagerState.pageCount,
	pageIndexMapping: (Int) -> Int = { it },
	activeColor: Color = LocalContentColor.current,
	inactiveColor: Color = activeColor.copy(alpha = 0.38f),
	indicatorWidth: Dp = 8.dp,
	indicatorHeight: Dp = indicatorWidth,
	spacing: Dp = indicatorWidth,
	@Suppress("UNUSED_PARAMETER") indicatorShape: Shape = CircleShape,
) {
	if (pageCount <= 0) return

	val density = LocalDensity.current
	val extraWidth = indicatorWidth * 1.6f
	val totalWidthDp = indicatorWidth * pageCount + extraWidth + spacing * (pageCount - 1).coerceAtLeast(0)

	val dotWidthPx = with(density) { indicatorWidth.toPx() }
	val dotHeightPx = with(density) { indicatorHeight.toPx() }
	val extraWidthPx = with(density) { extraWidth.toPx() }
	val spacingPx = with(density) { spacing.toPx() }
	val cornerRadius = CornerRadius(dotHeightPx / 2f, dotHeightPx / 2f)

	Canvas(
		modifier = modifier
			.width(totalWidthDp)
			.height(indicatorHeight)
	) {
		val currentMapped = pageIndexMapping(pagerState.currentPage)
		val offset = pagerState.currentPageOffsetFraction
		val nextPage = (pagerState.currentPage + offset.sign.toInt())
			.coerceIn(0, (pagerState.pageCount - 1).coerceAtLeast(0))
		val nextMapped = pageIndexMapping(nextPage)
		val scrollPosition = (currentMapped + (nextMapped - currentMapped) * offset.absoluteValue)
			.coerceIn(0f, (pageCount - 1).coerceAtLeast(0).toFloat())

		var x = 0f
		for (i in 0 until pageCount) {
			val activeFraction = (1f - abs(scrollPosition - i)).coerceIn(0f, 1f)
			val eased = activeFraction * activeFraction * (3f - 2f * activeFraction)
			val widthPx = dotWidthPx + extraWidthPx * eased
			val dotColor = lerp(inactiveColor, activeColor, eased)

			drawRoundRect(
				color = dotColor,
				topLeft = Offset(x, (size.height - dotHeightPx) / 2f),
				size = Size(widthPx, dotHeightPx),
				cornerRadius = cornerRadius,
			)
			x += widthPx + spacingPx
		}
	}
}
