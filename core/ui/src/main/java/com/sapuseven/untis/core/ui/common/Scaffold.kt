package com.sapuseven.untis.core.ui.common

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color

@Composable
fun AppScaffold(
	modifier: Modifier = Modifier,
	topBar: @Composable () -> Unit = {},
	bottomBar: @Composable () -> Unit = {},
	snackbarHost: @Composable () -> Unit = {},
	floatingActionButton: @Composable () -> Unit = {},
	floatingActionButtonPosition: UltraFabPosition = UltraFabPosition.End,
	containerColor: Color = UltraTheme.colorScheme.surface,
	contentWindowInsets: WindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout),
	content: @Composable (PaddingValues) -> Unit
) = UltraGlassScaffold(
	modifier = modifier,
	topBar = topBar,
	bottomBar = bottomBar,
	snackbarHost = snackbarHost,
	floatingActionButton = floatingActionButton,
	floatingActionButtonPosition = floatingActionButtonPosition,
	containerColor = containerColor,
	contentWindowInsets = contentWindowInsets,
	content = content
)
