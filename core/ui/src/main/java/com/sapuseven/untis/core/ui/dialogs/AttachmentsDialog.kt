package com.sapuseven.untis.core.ui.dialogs

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sapuseven.untis.core.model.timetable.Attachment
import com.sapuseven.untis.core.ui.R
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraDialog
import com.sapuseven.untis.core.ui.common.ultraGlowGradientSurface
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun AttachmentsDialog(
	attachments: List<Attachment>,
	onDismiss: () -> Unit,
	onAttachmentClick: ((Attachment) -> Unit)? = null,
) {
	val uriHandler = LocalUriHandler.current
	val isDark = LocalIsDarkTheme.current

	UltraDialog(
		show = true,
		title = stringResource(id = R.string.infocenter_messages_attachments),
		onDismissRequest = onDismiss
	) {
		Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
			LazyColumn(
				modifier = Modifier
					.fillMaxWidth()
					.heightIn(max = 320.dp)
			) {
				items(attachments) { attachment ->
					val rowShape = SquircleShape(12.dp)
					Row(
						verticalAlignment = Alignment.CenterVertically,
						modifier = Modifier
							.fillMaxWidth()
							.clip(rowShape)
							.ultraGlowGradientSurface(shape = rowShape, isPrimary = false, isDark = isDark, intensity = 0.68f)
							.clickable {
								if (onAttachmentClick != null) {
									onAttachmentClick(attachment)
									onDismiss()
								} else if (attachment.url.isNotBlank()) {
									uriHandler.openUri(attachment.url)
								}
							}
							.padding(horizontal = 12.dp, vertical = 12.dp)
					) {
						Icon(
							painter = painterResource(id = R.drawable.core_ui_document),
							contentDescription = null,
							tint = MiuixTheme.colorScheme.primary
						)
						Spacer(Modifier.width(12.dp))
						Text(
							text = attachment.name,
							style = MiuixTheme.textStyles.body1,
							color = MiuixTheme.colorScheme.onSurface
						)
					}
				}
			}

			TextButton(
				text = stringResource(id = R.string.all_close),
				onClick = onDismiss,
				colors = ButtonDefaults.textButtonColorsPrimary(),
				modifier = Modifier
					.fillMaxWidth()
					.ultraGlowGradientSurface(isPrimary = true, isDark = isDark)
			)
		}
	}
}
