package com.sapuseven.untis.feature.infocenter.pages.messages

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sapuseven.untis.core.model.messages.MessageRecipientOption
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.SmallCircularProgressIndicator
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraBottomSheet
import com.sapuseven.untis.core.ui.common.UltraHaptic
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.UltraSurfaceCard
import com.sapuseven.untis.core.ui.common.UltraSwitch
import com.sapuseven.untis.core.ui.common.rememberUltraHaptics
import com.sapuseven.untis.core.ui.common.ultraButtonEdgeGlow
import com.sapuseven.untis.feature.infocenter.R
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.Close
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun ComposeMessageSheet(
	show: Boolean,
	recipients: List<MessageRecipientOption>,
	isLoadingRecipients: Boolean,
	isSending: Boolean,
	errorMessage: String?,
	allowForbidReplies: Boolean,
	onDismiss: () -> Unit,
	onSend: (recipientIds: List<Long>, subject: String, content: String, allowReplies: Boolean) -> Unit,
) {
	val isDark = LocalIsDarkTheme.current
	val performHaptic = rememberUltraHaptics()
	var searchQuery by remember(show) { mutableStateOf("") }
	var selectedIds by remember(show) { mutableStateOf(emptySet<Long>()) }
	var subject by remember(show) { mutableStateOf("") }
	var body by remember(show) { mutableStateOf("") }
	var allowReplies by remember(show) { mutableStateOf(true) }

	val filteredRecipients = remember(recipients, searchQuery) {
		val q = searchQuery.trim()
		if (q.isEmpty()) recipients
		else recipients.filter {
			it.displayName.contains(q, ignoreCase = true) ||
				it.subtitle.orEmpty().contains(q, ignoreCase = true)
		}
	}

	val canSubmit = selectedIds.isNotEmpty() && subject.isNotBlank() && body.isNotBlank() && !isSending

	UltraBottomSheet(
		show = show,
		onDismissRequest = onDismiss,
		title = stringResource(id = R.string.feature_infocenter_messages_compose),
		endAction = {
			IconButton(onClick = onDismiss) {
				Icon(
					imageVector = MiuixIcons.Glass.Close,
					contentDescription = stringResource(id = R.string.feature_infocenter_close),
					tint = UltraPalette.textPrimary(isDark),
				)
			}
		},
	) {
		Column(
			verticalArrangement = Arrangement.spacedBy(12.dp),
			modifier = Modifier
				.fillMaxWidth()
				.verticalScroll(rememberScrollState())
				.navigationBarsPadding()
				.padding(bottom = 12.dp)
		) {
			if (!errorMessage.isNullOrBlank()) {
				UltraSurfaceCard(
					cornerRadius = 12.dp,
					backgroundColor = MiuixTheme.colorScheme.error.copy(alpha = 0.14f),
					insideMargin = PaddingValues(12.dp),
					modifier = Modifier.fillMaxWidth()
				) {
					Text(
						text = errorMessage,
						fontSize = 13.sp,
						color = MiuixTheme.colorScheme.error,
					)
				}
			}

			Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
				Row(
					verticalAlignment = Alignment.CenterVertically,
					horizontalArrangement = Arrangement.SpaceBetween,
					modifier = Modifier.fillMaxWidth()
				) {
					Text(
						text = stringResource(id = R.string.feature_infocenter_messages_recipients),
						fontSize = 12.sp,
						fontWeight = FontWeight.Medium,
						color = UltraPalette.textSecondary(isDark),
					)
					if (isLoadingRecipients) {
						SmallCircularProgressIndicator(modifier = Modifier.size(16.dp))
					}
				}

				TextField(
					value = searchQuery,
					onValueChange = { searchQuery = it },
					label = stringResource(id = R.string.feature_infocenter_messages_recipients_search),
					useLabelAsPlaceholder = true,
					singleLine = true,
					cornerRadius = 14.dp,
					modifier = Modifier.fillMaxWidth(),
				)

				if (filteredRecipients.isEmpty() && !isLoadingRecipients) {
					Text(
						text = stringResource(id = R.string.feature_infocenter_messages_recipients_empty),
						fontSize = 12.5.sp,
						color = UltraPalette.textMuted(isDark),
						modifier = Modifier.padding(vertical = 4.dp)
					)
				} else {
					Row(
						horizontalArrangement = Arrangement.spacedBy(8.dp),
						modifier = Modifier
							.fillMaxWidth()
							.horizontalScroll(rememberScrollState())
					) {
						filteredRecipients.take(40).forEach { person ->
							val selected = person.id in selectedIds
							val chipShape = SquircleShape(12.dp)
							Column(
								modifier = Modifier
									.clip(chipShape)
									.background(
										if (selected) MiuixTheme.colorScheme.primary
										else UltraPalette.raised(isDark)
									)
									.border(
										width = 1.dp,
										color = if (selected) MiuixTheme.colorScheme.primary else UltraPalette.hairline(isDark),
										shape = chipShape,
									)
									.clickable {
										performHaptic(UltraHaptic.Tick)
										selectedIds = if (selected) selectedIds - person.id else selectedIds + person.id
									}
									.padding(horizontal = 12.dp, vertical = 8.dp)
							) {
								Text(
									text = person.displayName,
									fontSize = 13.sp,
									fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
									color = if (selected) MiuixTheme.colorScheme.onPrimary else UltraPalette.textPrimary(isDark),
									maxLines = 1,
									overflow = TextOverflow.Ellipsis,
								)
								person.subtitle?.let { sub ->
									Text(
										text = sub,
										fontSize = 11.sp,
										color = if (selected) MiuixTheme.colorScheme.onPrimary.copy(alpha = 0.8f) else UltraPalette.textMuted(isDark),
										maxLines = 1,
										overflow = TextOverflow.Ellipsis,
									)
								}
							}
						}
					}
				}
			}

			TextField(
				value = subject,
				onValueChange = { subject = it },
				label = stringResource(id = R.string.feature_infocenter_messages_subject_hint),
				useLabelAsPlaceholder = true,
				singleLine = true,
				cornerRadius = 14.dp,
				modifier = Modifier.fillMaxWidth(),
			)

			TextField(
				value = body,
				onValueChange = { body = it },
				label = stringResource(id = R.string.feature_infocenter_messages_body_hint),
				useLabelAsPlaceholder = true,
				singleLine = false,
				maxLines = 6,
				cornerRadius = 14.dp,
				modifier = Modifier.fillMaxWidth(),
			)

			if (allowForbidReplies) {
				Row(
					verticalAlignment = Alignment.CenterVertically,
					horizontalArrangement = Arrangement.SpaceBetween,
					modifier = Modifier
						.fillMaxWidth()
						.clip(SquircleShape(14.dp))
						.background(UltraPalette.raised(isDark))
						.padding(horizontal = 14.dp, vertical = 10.dp)
				) {
					Text(
						text = stringResource(id = R.string.feature_infocenter_messages_allow_replies),
						fontSize = 14.sp,
						fontWeight = FontWeight.Medium,
						color = UltraPalette.textPrimary(isDark),
					)
					UltraSwitch(
						checked = allowReplies,
						onCheckedChange = { allowReplies = it },
					)
				}
			}

			Spacer(Modifier.height(4.dp))

			val sendShape = SquircleShape(16.dp)
			Box(
				contentAlignment = Alignment.Center,
				modifier = Modifier
					.fillMaxWidth()
					.height(48.dp)
					.clip(sendShape)
					.background(
						if (canSubmit) MiuixTheme.colorScheme.primary
						else UltraPalette.raised(isDark)
					)
					.ultraButtonEdgeGlow(
						shape = sendShape,
						glowColor = MiuixTheme.colorScheme.primary,
						isDark = isDark,
						enabled = canSubmit,
						intensity = if (canSubmit) 1.15f else 0.35f,
					)
					.clickable(enabled = canSubmit) {
						performHaptic(UltraHaptic.Confirm)
						onSend(selectedIds.toList(), subject, body, allowReplies)
					}
			) {
				if (isSending) {
					Row(
						verticalAlignment = Alignment.CenterVertically,
						horizontalArrangement = Arrangement.spacedBy(8.dp),
					) {
						SmallCircularProgressIndicator(modifier = Modifier.size(16.dp))
						Text(
							text = stringResource(id = R.string.feature_infocenter_messages_send),
							fontSize = 15.sp,
							fontWeight = FontWeight.SemiBold,
							color = UltraPalette.textMuted(isDark),
						)
					}
				} else {
					Text(
						text = stringResource(id = R.string.feature_infocenter_messages_send),
						fontSize = 15.sp,
						fontWeight = FontWeight.SemiBold,
						color = if (canSubmit) MiuixTheme.colorScheme.onPrimary else UltraPalette.textMuted(isDark),
					)
				}
			}
		}
	}
}
