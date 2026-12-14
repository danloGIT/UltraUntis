package com.sapuseven.untis.core.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.basic.InfiniteProgressIndicator

@Composable
fun SmallCircularProgressIndicator(
	color: Color = UltraTheme.colorScheme.primary,
	modifier: Modifier = Modifier
) {
	InfiniteProgressIndicator(
		color = color,
		size = 24.dp,
		strokeWidth = 2.5.dp,
		modifier = modifier
	)
}
