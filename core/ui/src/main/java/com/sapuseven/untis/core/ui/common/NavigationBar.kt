package com.sapuseven.untis.core.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.unit.dp
import com.sapuseven.untis.core.ui.functional.bottomInsets
import com.sapuseven.untis.core.ui.glass.EdgeSpecular
import com.sapuseven.untis.core.ui.glass.LocalBackdrop
import com.sapuseven.untis.core.ui.glass.ultraFrostedBar
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun NavigationBarInset(
	modifier: Modifier = Modifier,
	@Suppress("UNUSED_PARAMETER") containerColor: Color = MiuixTheme.colorScheme.surface,
	content: @Composable RowScope.() -> Unit
) {
	Box(
		modifier = Modifier
			.fillMaxWidth()
			.ultraFrostedBar(
				backdrop = LocalBackdrop.current,
				shape = RectangleShape,
				blurRadius = 22.dp,
				darkAlpha = 0.72f,
				lightAlpha = 0.78f,
				edge = EdgeSpecular.Top,
			)
	) {
		Row(
			modifier = modifier
				.fillMaxWidth()
				.bottomInsets()
				.heightIn(min = 64.dp)
				.padding(horizontal = 8.dp, vertical = 4.dp)
				.selectableGroup(),
			horizontalArrangement = Arrangement.SpaceEvenly,
			verticalAlignment = Alignment.CenterVertically,
			content = content,
		)
	}
}
