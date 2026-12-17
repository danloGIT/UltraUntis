package com.sapuseven.untis.feature.infocenter.pages.messages

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sapuseven.untis.core.model.messages.MessageRecipientOption
import com.sapuseven.untis.core.model.messages.OutgoingAttachment
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.SmallCircularProgressIndicator
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraBottomSheet
import com.sapuseven.untis.core.ui.common.UltraHaptic
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.UltraProgressiveBlurContainer
import com.sapuseven.untis.core.ui.common.UltraSurfaceCard
import com.sapuseven.untis.core.ui.common.UltraSwitch
import com.sapuseven.untis.core.ui.common.rememberUltraHaptics
import com.sapuseven.untis.core.ui.common.ultraButtonEdgeGlow
import com.sapuseven.untis.core.ui.common.ultraGlowGradientSurface
import com.sapuseven.untis.core.ui.common.ultraPressScale
import com.sapuseven.untis.feature.infocenter.R
import kotlinx.coroutines.launch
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
	maxFileSizeBytes: Long? = null,
	maxFileCount: Int? = null,
	onDismiss: () -> Unit,
	onSend: (
		recipientIds: List<Long>,
		subject: String,
		content: String,
		allowReplies: Boolean,
		attachments: List<OutgoingAttachment>,
	) -> Unit,
) {
	val context = LocalContext.current
	val coroutineScope = rememberCoroutineScope()
	val isDark = LocalIsDarkTheme.current
	val performHaptic = rememberUltraHaptics()
	var searchQuery by remember(show) { mutableStateOf("") }
	var selectedIds by remember(show) { mutableStateOf(emptySet<Long>()) }
	var subject by remember(show) { mutableStateOf("") }
	var body by remember(show) { mutableStateOf("") }
	var allowReplies by remember(show) { mutableStateOf(true) }
	var attachedFiles by remember(show) { mutableStateOf<List<OutgoingAttachment>>(emptyList()) }
	var pickerError by remember(show) { mutableStateOf<String?>(null) }

	val effectiveMaxCount = maxFileCount ?: DEFAULT_MAX_ATTACHMENT_COUNT
	val effectiveMaxSize = maxFileSizeBytes ?: DEFAULT_MAX_ATTACHMENT_BYTES

	val documentPicker = rememberLauncherForActivityResult(
		contract = ActivityResultContracts.OpenMultipleDocuments()
	) { uris ->
		if (uris.isEmpty()) return@rememberLauncherForActivityResult
		coroutineScope.launch {
			val (updated, err) = readOutgoingAttachments(
				context = context,
				uris = uris,
				existing = attachedFiles,
				maxFileCount = effectiveMaxCount,
				maxFileSizeBytes = effectiveMaxSize,
			)
			attachedFiles = updated
			pickerError = err
		}
	}

	val filteredRecipients = remember(recipients, searchQuery) {
		val q = searchQuery.trim()
		if (q.isEmpty()) recipients
		else recipients.filter {
			it.displayName.contains(q, ignoreCase = true) ||
				it.subtitle.orEmpty().contains(q, ignoreCase = true)
		}
	}

	val canSubmit = selectedIds.isNotEmpty() &&
		subject.isNotBlank() &&
		(body.isNotBlank() || attachedFiles.isNotEmpty()) &&
		!isSending

	UltraBottomSheet(
		show = show,
		onDismissRequest = onDismiss,
		title = stringResource(id = R.string.feature_infocenter_messages_compose),
		showEdgeBlur = false,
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
		val scrollState = rememberScrollState()
		UltraProgressiveBlurContainer(
			modifier = Modifier.fillMaxWidth(),
			topBlurHeight = 20.dp,
			bottomBlurHeight = 24.dp,
			showTopBlur = scrollState.canScrollBackward,
			showBottomBlur = scrollState.canScrollForward,
		) {
			Column(
				verticalArrangement = Arrangement.spacedBy(12.dp),
				modifier = Modifier
					.fillMaxWidth()
					.verticalScroll(scrollState)
					.navigationBarsPadding()
					.padding(bottom = 12.dp)
			) {
			val displayError = errorMessage?.takeIf { it.isNotBlank() } ?: pickerError
			if (!displayError.isNullOrBlank()) {
				UltraSurfaceCard(
					cornerRadius = 12.dp,
					backgroundColor = MiuixTheme.colorScheme.error.copy(alpha = 0.14f),
					insideMargin = PaddingValues(12.dp),
					modifier = Modifier.fillMaxWidth()
				) {
					Text(
						text = displayError,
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

				val searchFieldShape = remember { SquircleShape(14.dp) }
				TextField(
					value = searchQuery,
					onValueChange = { searchQuery = it },
					label = stringResource(id = R.string.feature_infocenter_messages_recipients_search),
					useLabelAsPlaceholder = true,
					singleLine = true,
					cornerRadius = 14.dp,
					modifier = Modifier
						.fillMaxWidth()
						.ultraGlowGradientSurface(
							shape = searchFieldShape,
							isPrimary = false,
							hasStarkContrast = true,
							isDark = isDark,
							intensity = 0.70f,
						),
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
									.ultraGlowGradientSurface(
										shape = chipShape,
										isPrimary = selected,
										hasStarkContrast = selected,
										isDark = isDark,
										intensity = 0.82f,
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

			val msgFieldShape = remember { SquircleShape(14.dp) }
			TextField(
				value = subject,
				onValueChange = { subject = it },
				label = stringResource(id = R.string.feature_infocenter_messages_subject_hint),
				useLabelAsPlaceholder = true,
				singleLine = true,
				cornerRadius = 14.dp,
				modifier = Modifier
					.fillMaxWidth()
					.ultraGlowGradientSurface(
						shape = msgFieldShape,
						isPrimary = false,
						hasStarkContrast = true,
						isDark = isDark,
						intensity = 0.70f,
					),
			)

			TextField(
				value = body,
				onValueChange = { body = it },
				label = stringResource(id = R.string.feature_infocenter_messages_body_hint),
				useLabelAsPlaceholder = true,
				singleLine = false,
				maxLines = 6,
				cornerRadius = 14.dp,
				modifier = Modifier
					.fillMaxWidth()
					.ultraGlowGradientSurface(
						shape = msgFieldShape,
						isPrimary = false,
						hasStarkContrast = true,
						isDark = isDark,
						intensity = 0.70f,
					),
			)

			val attachInteraction = remember { MutableInteractionSource() }
			val attachShape = remember { SquircleShape(14.dp) }
			Row(
				verticalAlignment = Alignment.CenterVertically,
				horizontalArrangement = Arrangement.SpaceBetween,
				modifier = Modifier
					.fillMaxWidth()
					.ultraPressScale(attachInteraction, pressedScale = 0.98f)
					.clip(attachShape)
					.background(UltraPalette.raised(isDark))
					.clickable(
						interactionSource = attachInteraction,
						indication = LocalIndication.current,
						enabled = !isSending && attachedFiles.size < effectiveMaxCount,
					) {
						performHaptic(UltraHaptic.Tap)
						documentPicker.launch(arrayOf("*/*"))
					}
					.padding(horizontal = 14.dp, vertical = 11.dp)
			) {
				Row(
					verticalAlignment = Alignment.CenterVertically,
					horizontalArrangement = Arrangement.spacedBy(8.dp),
				) {
					Icon(
						painter = painterResource(id = R.drawable.feature_infocenter_attachments),
						contentDescription = null,
						tint = MiuixTheme.colorScheme.primary,
						modifier = Modifier.size(18.dp),
					)
					Text(
						text = stringResource(id = R.string.feature_infocenter_messages_attach_files),
						fontSize = 14.sp,
						fontWeight = FontWeight.Medium,
						color = UltraPalette.textPrimary(isDark),
					)
				}
				Text(
					text = "${attachedFiles.size}/$effectiveMaxCount",
					fontSize = 12.sp,
					fontWeight = FontWeight.Medium,
					color = UltraPalette.textMuted(isDark),
				)
			}

			PickedAttachmentsRow(
				attachments = attachedFiles,
				isDark = isDark,
				onRemove = { removeIdx ->
					attachedFiles = attachedFiles.filterIndexed { i, _ -> i != removeIdx }
					pickerError = null
				},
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
						onSend(selectedIds.toList(), subject, body, allowReplies, attachedFiles)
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
}
