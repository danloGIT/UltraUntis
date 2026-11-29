package com.sapuseven.untis.core.ui.common

import android.content.ClipData
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.sapuseven.untis.core.ui.R
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun DebugInfoAction(
	title: String = "Debug information",
	content: @Composable () -> Unit = {},
) {
	var showInfoDialog by remember { mutableStateOf(false) }

	IconButton(onClick = { showInfoDialog = true }) {
		Icon(
			painter = painterResource(R.drawable.core_ui_debug),
			contentDescription = "Debug info",
			tint = MiuixTheme.colorScheme.onSurface
		)
	}

	UltraDialog(
		show = showInfoDialog,
		title = title,
		onDismissRequest = { showInfoDialog = false }
	) {
		Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
			content()
			TextButton(
				text = stringResource(R.string.core_ui_button_ok),
				onClick = { showInfoDialog = false },
				colors = ButtonDefaults.textButtonColorsPrimary(),
				modifier = Modifier.fillMaxWidth()
			)
		}
	}
}

@Composable
fun DebugDisclaimerAction(
	colorSchemeDebugInfo: String
) {
	DebugInfoAction(
		title = "Debug information"
	) {
		Column(
			verticalArrangement = Arrangement.spacedBy(8.dp),
			modifier = Modifier.verticalScroll(rememberScrollState())
		) {
			Text(
				"You are running a debug build of the app.\n\n" +
					"This means that the app is not optimized and you will see some additional settings and functions.\n" +
					"It is only recommended to use this variant when developing or gathering information about specific issues.\n" +
					"For normal daily use, you should switch to a stable release build of the app.\n\n" +
					"Please remember that diagnostic data may include personal details, " +
					"so it is your responsibility to check and obfuscate any gathered data before uploading."
			)
			Text(style = MiuixTheme.textStyles.title3, text = "Debug Data")
			Text(style = MiuixTheme.textStyles.title4, text = "ColorScheme")
			RawText(item = colorSchemeDebugInfo)
		}
	}
}

@Composable
private inline fun <reified T> RawText(item: T) {
	val clipboard: Clipboard = LocalClipboard.current
	val scope = rememberCoroutineScope()
	val itemText = remember { item.toString() }

	Column(
		horizontalAlignment = Alignment.End,
		modifier = Modifier
			.clip(RoundedCornerShape(10.dp))
			.background(MiuixTheme.colorScheme.surfaceContainer)
			.padding(8.dp)
	) {
		Text(
			color = MiuixTheme.colorScheme.onSurface,
			fontFamily = FontFamily.Monospace,
			text = itemText,
			modifier = Modifier.horizontalScroll(rememberScrollState())
		)
		TextButton(
			text = stringResource(android.R.string.copy),
			onClick = {
				scope.launch {
					clipboard.setClipEntry(
						ClipEntry(
							ClipData.newPlainText(
								"UltraUntis debug info",
								AnnotatedString(itemText)
							)
						)
					)
				}
			}
		)
	}
}
