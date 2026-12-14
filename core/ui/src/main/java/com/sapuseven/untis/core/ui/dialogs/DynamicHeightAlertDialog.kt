package com.sapuseven.untis.core.ui.dialogs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.sapuseven.untis.core.ui.common.UltraDialog
import com.sapuseven.untis.core.ui.common.UltraTheme

@Composable
fun DynamicHeightAlertDialog(
	onDismissRequest: () -> Unit,
	confirmButton: @Composable () -> Unit,
	modifier: Modifier = Modifier,
	dismissButton: @Composable (() -> Unit)? = null,
	icon: @Composable (() -> Unit)? = null,
	title: @Composable (() -> Unit)? = null,
	text: @Composable (() -> Unit)? = null,
	containerColor: Color = UltraTheme.colorScheme.surfaceContainer,
) {
	UltraDialog(
		show = true,
		onDismissRequest = onDismissRequest,
		modifier = modifier,
	) {
		Column(
			modifier = Modifier.fillMaxWidth(),
			verticalArrangement = Arrangement.spacedBy(12.dp)
		) {
			if (icon != null) {
				Box(
					modifier = Modifier.fillMaxWidth(),
					contentAlignment = Alignment.Center
				) {
					icon()
				}
			}

			if (title != null) {
				Box(modifier = Modifier.fillMaxWidth()) {
					title()
				}
			}

			if (text != null) {
				Box(modifier = Modifier.fillMaxWidth()) {
					text()
				}
			}

			Row(
				horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
				modifier = Modifier
					.fillMaxWidth()
					.padding(top = 4.dp)
			) {
				dismissButton?.invoke()
				confirmButton()
			}
		}
	}
}
