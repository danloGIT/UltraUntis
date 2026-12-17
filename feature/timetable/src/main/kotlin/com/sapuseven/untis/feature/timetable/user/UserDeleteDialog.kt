package com.sapuseven.untis.feature.timetable.user

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.UltraDialog
import com.sapuseven.untis.core.ui.common.ultraGlowGradientSurface
import com.sapuseven.untis.feature.timetable.R
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun UserDeleteDialog(
	onConfirm: () -> Unit,
	onDismiss: () -> Unit
) {
	UltraDialog(
		show = true,
		title = stringResource(R.string.feature_timetable_dialog_user_delete_title),
		summary = stringResource(R.string.feature_timetable_dialog_user_delete_message),
		onDismissRequest = onDismiss
	) {
		Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
			val isDark = LocalIsDarkTheme.current
			Row(
				horizontalArrangement = Arrangement.spacedBy(8.dp),
				modifier = Modifier.fillMaxWidth()
			) {
				TextButton(
					text = stringResource(com.sapuseven.untis.core.ui.R.string.all_cancel),
					onClick = onDismiss,
					modifier = Modifier
						.weight(1f)
						.ultraGlowGradientSurface(isPrimary = false, isDark = isDark)
				)
				TextButton(
					text = stringResource(com.sapuseven.untis.core.ui.R.string.all_delete),
					colors = ButtonDefaults.textButtonColorsPrimary(),
					onClick = onConfirm,
					modifier = Modifier
						.weight(1f)
						.ultraGlowGradientSurface(
							accentColor = MiuixTheme.colorScheme.error,
							isPrimary = true,
							isDark = isDark,
						)
				)
			}
		}
	}
}
