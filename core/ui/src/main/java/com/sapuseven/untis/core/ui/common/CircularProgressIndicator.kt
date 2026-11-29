package com.sapuseven.untis.core.ui.common

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.InfiniteProgressIndicator
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun SmallCircularProgressIndicator(
	color: Color = MiuixTheme.colorScheme.primary,
	modifier: Modifier = Modifier
) {
	InfiniteProgressIndicator(
		color = color,
		size = 24.dp,
		strokeWidth = 2.5.dp,
		orbitingDotSize = 4.dp,
		modifier = modifier
	)
}
