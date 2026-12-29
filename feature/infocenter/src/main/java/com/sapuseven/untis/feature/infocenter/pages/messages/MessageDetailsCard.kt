package com.sapuseven.untis.feature.infocenter.pages.messages

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sapuseven.untis.core.model.messages.DirectMessage
import com.sapuseven.untis.core.model.messages.MessageParticipant
import com.sapuseven.untis.core.model.messages.OutgoingAttachment
import com.sapuseven.untis.core.model.timetable.Attachment
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.LocalAnimationSpeedScale
import com.sapuseven.untis.core.ui.common.MessageBubble
import com.sapuseven.untis.core.ui.common.MessageBubbleDefaults
import com.sapuseven.untis.core.ui.common.SmallCircularProgressIndicator
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraHaptic
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.UltraProgressiveBlurContainer
import com.sapuseven.untis.core.ui.common.rememberUltraHaptics
import com.sapuseven.untis.core.ui.common.ultraButtonEdgeGlow
import com.sapuseven.untis.core.ui.common.ultraDuration
import com.sapuseven.untis.core.ui.common.ultraEntrance
import com.sapuseven.untis.core.ui.common.ultraGlowGradientSurface
import com.sapuseven.untis.core.ui.common.ultraPressScale
import com.sapuseven.untis.core.ui.common.ultraShimmer
import com.sapuseven.untis.core.ui.common.ultraSpring
import com.sapuseven.untis.core.ui.dev.DemoDataMasker
import com.sapuseven.untis.core.ui.dev.LocalDemoMode
import com.sapuseven.untis.feature.infocenter.R
import com.sapuseven.untis.feature.infocenter.pages.EditorialKickerText
import com.sapuseven.untis.feature.infocenter.pages.InfoCenterCard
import com.sapuseven.untis.feature.infocenter.pages.TabularMetricText
import com.sapuseven.untis.feature.infocenter.pages.isValidDisplayTimestamp
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.toJavaLocalDateTime
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.Back
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun MessageDetailsCard(
	messageState: MessageDetailsState?,
	modifier: Modifier = Modifier,
	isSendingReply: Boolean = false,
	replyError: String? = null,
	downloadingAttachmentKey: String? = null,
	attachmentError: String? = null,
	maxFileSizeBytes: Long? = null,
	maxFileCount: Int? = null,
	onDismiss: () -> Unit = {},
	onOpenAttachment: ((Attachment) -> Unit)? = null,
	onSendReply: (
		messageId: Long,
		content: String,
		attachments: List<OutgoingAttachment>,
		onSent: () -> Unit,
	) -> Unit = { _, _, _, onSent -> onSent() },
	onDelete: (messageId: Long) -> Unit = {},
) {
	val context = LocalContext.current
	val uriHandler = LocalUriHandler.current
	val coroutineScope = rememberCoroutineScope()
	val isDark = LocalIsDarkTheme.current
	val performHaptic = rememberUltraHaptics()
	val speedScale = LocalAnimationSpeedScale.current

	val state = messageState ?: return
	val directMsg = (state as? MessageDetailsState.Success)?.fullDirectMessage
		?: (state.message as? Message.Direct)?.directMessage
	val canReply = directMsg?.isReplyAllowed == true
	val canDelete = directMsg?.allowMessageDeletion == true
	val replyHistory = directMsg?.replyHistory.orEmpty()
	val effectiveAttachments = directMsg?.attachments?.takeIf { it.isNotEmpty() }
		?: state.message.attachments.orEmpty()

	var showDeleteConfirmation by remember(state.message.id) { mutableStateOf(false) }

	val effectiveMaxCount = maxFileCount ?: DEFAULT_MAX_ATTACHMENT_COUNT
	val effectiveMaxSize = maxFileSizeBytes ?: DEFAULT_MAX_ATTACHMENT_BYTES

	val handleAttachmentClick: (Attachment) -> Unit = { attachment ->
		if (onOpenAttachment != null) {
			onOpenAttachment(attachment)
		} else if (attachment.url.isNotBlank()) {
			runCatching { uriHandler.openUri(attachment.url) }
		}
	}

	Surface(
		color = Color.Transparent,
		modifier = modifier.fillMaxSize()
	) {
		Column(modifier = Modifier.fillMaxSize()) {
			InfoCenterCard(
				modifier = Modifier
					.fillMaxWidth()
					.heightIn(min = 320.dp)
					.weight(1f, fill = false)
					.padding(horizontal = 12.dp, vertical = 8.dp)
			) {
				val backShape = remember { SquircleShape(10.dp) }
				val backInteraction = remember { MutableInteractionSource() }
				Row(
					verticalAlignment = Alignment.CenterVertically,
					horizontalArrangement = Arrangement.SpaceBetween,
					modifier = Modifier
						.fillMaxWidth()
						.padding(horizontal = 12.dp, vertical = 10.dp)
				) {
					Row(
						verticalAlignment = Alignment.CenterVertically,
						horizontalArrangement = Arrangement.spacedBy(4.dp),
						modifier = Modifier
							.ultraPressScale(backInteraction, pressedScale = 0.96f)
							.clip(backShape)
							.background(UltraPalette.raised(isDark))
							.clickable(
								interactionSource = backInteraction,
								indication = LocalIndication.current,
							) {
								performHaptic(UltraHaptic.Tap)
								onDismiss()
							}
							.padding(horizontal = 10.dp, vertical = 6.dp)
					) {
						Icon(
							imageVector = MiuixIcons.Glass.Back,
							contentDescription = stringResource(id = R.string.feature_infocenter_back),
							tint = MiuixTheme.colorScheme.primary,
							modifier = Modifier.size(16.dp),
						)
						Text(
							text = stringResource(id = R.string.feature_infocenter_back),
							fontSize = 12.5.sp,
							fontWeight = FontWeight.SemiBold,
							color = UltraPalette.textPrimary(isDark),
						)
					}
				}

				val isDemoMode = LocalDemoMode.current
				val sender = (state.message as? Message.Direct)?.sender
				val maskedSenderName = sender?.let {
					if (isDemoMode) DemoDataMasker.maskTeacherDisplayName(it.name, it.id)
					else it.name
				}

				MessagePreview(
					subject = state.message.subject ?: "",
					sender = maskedSenderName,
					imageUrl = if (isDemoMode) null else sender?.avatarUrl,
					time = state.message.dateTime,
					unread = state.message.unread,
				)

				HorizontalDivider(
					color = UltraPalette.hairline(isDark),
					modifier = Modifier.padding(horizontal = 16.dp)
				)

				MessageBubble(
					modifier = Modifier
						.fillMaxWidth()
						.padding(horizontal = 16.dp, vertical = 8.dp),
					icon = {
						Icon(
							painter = painterResource(id = com.sapuseven.untis.core.ui.R.drawable.core_ui_error),
							contentDescription = stringResource(id = com.sapuseven.untis.core.ui.R.string.all_error)
						)
					},
					colors = MessageBubbleDefaults.errorColors(),
					messageText = R.string.feature_infocenter_messages_details_error.takeIf { state is MessageDetailsState.Error },
					messageTextRaw = (state as? MessageDetailsState.Error)?.error
				)

				val bodyListState = rememberLazyListState()
				AnimatedVisibility(
					visible = state !is MessageDetailsState.Error,
					modifier = Modifier.weight(1f, fill = false),
				) {
					UltraProgressiveBlurContainer(
						modifier = Modifier
							.fillMaxWidth()
							.heightIn(min = 180.dp),
						topBlurHeight = 26.dp,
						bottomBlurHeight = 30.dp,
						showTopBlur = bodyListState.canScrollBackward,
						showBottomBlur = bodyListState.canScrollForward,
					) {
						// Single LazyColumn prevents nested scrollable-container measurement crashes.
						LazyColumn(
							state = bodyListState,
							contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 20.dp),
							verticalArrangement = Arrangement.spacedBy(12.dp),
							modifier = Modifier.fillMaxWidth()
						) {
							item(key = "body") {
								val fullContentRaw = (state as? MessageDetailsState.Success)?.fullContent ?: ""
								val parsedFullContent = remember(fullContentRaw) { AnnotatedString.fromHtml(fullContentRaw) }
								Text(
									modifier = Modifier
										.fillMaxWidth()
										.ultraShimmer(visible = state is MessageDetailsState.Loading, cornerRadius = 8.dp),
									style = MiuixTheme.textStyles.body2.copy(lineHeight = 20.sp),
									color = UltraPalette.textPrimary(isDark),
									text = parsedFullContent
								)
							}

							if (!attachmentError.isNullOrBlank()) {
								item(key = "attachment-error") {
									Text(
										text = attachmentError,
										fontSize = 12.5.sp,
										color = MiuixTheme.colorScheme.error,
										modifier = Modifier.fillMaxWidth()
									)
								}
							}

							if (effectiveAttachments.isNotEmpty()) {
								item(key = "attachments-header") {
									EditorialKickerText(
										text = stringResource(id = R.string.feature_infocenter_messages_attachments),
										isDark = isDark,
										color = MiuixTheme.colorScheme.primary,
									)
								}
								items(
									items = effectiveAttachments,
									key = { "att-${attachmentKey(it)}" }
								) { attachment ->
									val key = attachmentKey(attachment)
									MessageAttachmentRow(
										attachment = attachment,
										isDownloading = downloadingAttachmentKey == key,
										isDark = isDark,
										onClick = { handleAttachmentClick(attachment) },
									)
								}
							}

							if (replyHistory.isNotEmpty()) {
								item(key = "thread-header") {
									Text(
										text = stringResource(id = R.string.feature_infocenter_messages_thread_title),
										fontSize = 12.sp,
										fontWeight = FontWeight.SemiBold,
										color = UltraPalette.textMuted(isDark),
										modifier = Modifier.padding(top = 4.dp)
									)
								}

								itemsIndexed(replyHistory, key = { _, it -> "reply-${it.id}-${it.timestamp}" }) { idx, reply ->
									val replyShape = remember { SquircleShape(12.dp) }
									val replyModifier = if (idx < 6) Modifier.ultraEntrance(index = idx) else Modifier
									Column(
										verticalArrangement = Arrangement.spacedBy(6.dp),
										modifier = Modifier
											.fillMaxWidth()
											.animateItem(
												fadeInSpec = tween(ultraDuration(200, speedScale)),
												fadeOutSpec = tween(ultraDuration(140, speedScale)),
												placementSpec = ultraSpring(dampingRatio = 0.80f, baseStiffness = 380f, speedScale = speedScale),
											)
											.then(replyModifier)
											.clip(replyShape)
											.background(UltraPalette.raised(isDark))
											.padding(12.dp)
									) {
										Row(
											horizontalArrangement = Arrangement.SpaceBetween,
											verticalAlignment = Alignment.CenterVertically,
											modifier = Modifier.fillMaxWidth()
										) {
											val replySender = reply.sender?.name?.let { name ->
												if (isDemoMode) DemoDataMasker.maskTeacherDisplayName(name, reply.sender?.id ?: 0L)
												else name
											} ?: "—"
											Text(
												text = replySender,
												fontSize = 12.sp,
												fontWeight = FontWeight.SemiBold,
												color = UltraPalette.textPrimary(isDark),
											)
											reply.timestamp?.takeIf(::isValidDisplayTimestamp)?.let { ts ->
												TabularMetricText(
													text = ts.toJavaLocalDateTime().format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT)),
													fontSize = 11.sp,
													color = UltraPalette.textMuted(isDark),
												)
											}
										}
										val replyBodyRaw = reply.body.orEmpty()
										val parsedReplyBody = remember(replyBodyRaw) { AnnotatedString.fromHtml(replyBodyRaw) }
										Text(
											text = parsedReplyBody,
											fontSize = 13.5.sp,
											lineHeight = 19.sp,
											color = UltraPalette.textSecondary(isDark),
										)
										if (reply.attachments.isNotEmpty()) {
											Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
												reply.attachments.forEach { replyAttachment ->
													val replyAttKey = attachmentKey(replyAttachment)
													MessageAttachmentRow(
														attachment = replyAttachment,
														isDownloading = downloadingAttachmentKey == replyAttKey,
														isDark = isDark,
														onClick = { handleAttachmentClick(replyAttachment) },
													)
												}
											}
										}
									}
								}
							}
						}
					}
				}

				if (directMsg != null && (canReply || canDelete)) {
					if (canReply) {
						MessageReplyComposer(
							messageId = directMsg.id,
							isSendingReply = isSendingReply,
							replyError = replyError,
							maxFileCount = effectiveMaxCount,
							maxFileSizeBytes = effectiveMaxSize,
							isDark = isDark,
							onSendReply = onSendReply,
						)
					} else {
						HorizontalDivider(
							color = UltraPalette.hairline(isDark),
							modifier = Modifier.padding(horizontal = 16.dp)
						)
					}

					if (canDelete) {
						Column(
							modifier = Modifier
								.fillMaxWidth()
								.padding(
									start = 16.dp,
									end = 16.dp,
									top = if (canReply) 0.dp else 12.dp,
									bottom = 12.dp,
								)
						) {
							val deleteShape = SquircleShape(12.dp)
							val deleteInteraction = remember { MutableInteractionSource() }
							val deleteBg by animateColorAsState(
								targetValue = if (showDeleteConfirmation) {
									MiuixTheme.colorScheme.error
								} else {
									MiuixTheme.colorScheme.error.copy(alpha = 0.14f)
								},
								animationSpec = tween(ultraDuration(180, speedScale)),
								label = "deleteMsgBg",
							)
							Box(
								contentAlignment = Alignment.Center,
								modifier = Modifier
									.fillMaxWidth()
									.ultraPressScale(deleteInteraction, pressedScale = 0.97f)
									.clip(deleteShape)
									.background(deleteBg)
									.ultraButtonEdgeGlow(
										shape = deleteShape,
										glowColor = MiuixTheme.colorScheme.error,
										isDark = isDark,
										intensity = if (showDeleteConfirmation) 1.15f else 0.72f,
									)
									.clickable(
										interactionSource = deleteInteraction,
										indication = LocalIndication.current,
										enabled = !isSendingReply,
									) {
										if (showDeleteConfirmation) {
											performHaptic(UltraHaptic.Confirm)
											onDelete(directMsg.id)
										} else {
											performHaptic(UltraHaptic.Tap)
											showDeleteConfirmation = true
										}
									}
									.padding(vertical = 10.dp)
							) {
								Text(
									text = stringResource(
										id = if (showDeleteConfirmation) {
											R.string.feature_infocenter_messages_confirm_delete
										} else {
											R.string.feature_infocenter_delete
										}
									),
									fontSize = 13.5.sp,
									fontWeight = FontWeight.SemiBold,
									color = if (showDeleteConfirmation) MiuixTheme.colorScheme.onError else MiuixTheme.colorScheme.error,
								)
							}
						}
					}
				}
			}
		}
	}
}

@Composable
private fun MessageReplyComposer(
	messageId: Long,
	isSendingReply: Boolean,
	replyError: String?,
	maxFileCount: Int,
	maxFileSizeBytes: Long,
	isDark: Boolean,
	onSendReply: (
		messageId: Long,
		content: String,
		attachments: List<OutgoingAttachment>,
		onSent: () -> Unit,
	) -> Unit,
) {
	val context = LocalContext.current
	val coroutineScope = rememberCoroutineScope()
	val performHaptic = rememberUltraHaptics()
	val speedScale = LocalAnimationSpeedScale.current

	var replyDraft by remember(messageId) { mutableStateOf("") }
	var replyAttachments by remember(messageId) { mutableStateOf<List<OutgoingAttachment>>(emptyList()) }
	var replyAttachmentPickerError by remember(messageId) { mutableStateOf<String?>(null) }

	val replyDocumentPicker = rememberLauncherForActivityResult(
		contract = ActivityResultContracts.OpenMultipleDocuments()
	) { uris ->
		if (uris.isEmpty()) return@rememberLauncherForActivityResult
		coroutineScope.launch {
			val (updated, err) = readOutgoingAttachments(
				context = context,
				uris = uris,
				existing = replyAttachments,
				maxFileCount = maxFileCount,
				maxFileSizeBytes = maxFileSizeBytes,
			)
			replyAttachments = updated
			replyAttachmentPickerError = err
		}
	}

	val displayReplyError = replyError?.takeIf { it.isNotBlank() } ?: replyAttachmentPickerError
	AnimatedVisibility(
		visible = !displayReplyError.isNullOrBlank(),
		enter = fadeIn(tween(ultraDuration(180, speedScale))) +
			expandVertically(ultraSpring(dampingRatio = 0.84f, baseStiffness = 420f, speedScale = speedScale)),
		exit = fadeOut(tween(ultraDuration(140, speedScale))) +
			shrinkVertically(ultraSpring(dampingRatio = 0.88f, baseStiffness = 460f, speedScale = speedScale)),
	) {
		Text(
			text = displayReplyError.orEmpty(),
			fontSize = 12.5.sp,
			color = MiuixTheme.colorScheme.error,
			modifier = Modifier
				.fillMaxWidth()
				.padding(horizontal = 16.dp, vertical = 4.dp)
		)
	}

	HorizontalDivider(
		color = UltraPalette.hairline(isDark),
		modifier = Modifier.padding(horizontal = 16.dp)
	)
	Column(
		verticalArrangement = Arrangement.spacedBy(8.dp),
		modifier = Modifier
			.fillMaxWidth()
			.padding(horizontal = 16.dp, vertical = 12.dp)
	) {
		PickedAttachmentsRow(
			attachments = replyAttachments,
			isDark = isDark,
			onRemove = { removeIdx ->
				replyAttachments = replyAttachments.filterIndexed { i, _ -> i != removeIdx }
				replyAttachmentPickerError = null
			},
		)

		Row(
			verticalAlignment = Alignment.Bottom,
			horizontalArrangement = Arrangement.spacedBy(8.dp),
			modifier = Modifier.fillMaxWidth()
		) {
			val attachBtnShape = remember { SquircleShape(14.dp) }
			val attachInteraction = remember { MutableInteractionSource() }
			Box(
				contentAlignment = Alignment.Center,
				modifier = Modifier
					.size(48.dp)
					.ultraPressScale(attachInteraction, pressedScale = 0.94f)
					.clip(attachBtnShape)
					.background(UltraPalette.raised(isDark))
					.clickable(
						interactionSource = attachInteraction,
						indication = LocalIndication.current,
						enabled = !isSendingReply && replyAttachments.size < maxFileCount,
					) {
						performHaptic(UltraHaptic.Tap)
						replyDocumentPicker.launch(arrayOf("*/*"))
					}
			) {
				Icon(
					painter = painterResource(id = R.drawable.feature_infocenter_attachments),
					contentDescription = stringResource(id = R.string.feature_infocenter_messages_attach_files),
					tint = if (replyAttachments.isNotEmpty()) MiuixTheme.colorScheme.primary else UltraPalette.textSecondary(isDark),
					modifier = Modifier.size(20.dp),
				)
			}

			val replyFieldShape = remember { SquircleShape(14.dp) }
			TextField(
				value = replyDraft,
				onValueChange = { replyDraft = it },
				label = stringResource(id = R.string.feature_infocenter_messages_reply_hint),
				useLabelAsPlaceholder = true,
				singleLine = false,
				maxLines = 4,
				cornerRadius = 14.dp,
				modifier = Modifier
					.weight(1f)
					.ultraGlowGradientSurface(
						shape = replyFieldShape,
						isPrimary = false,
						hasStarkContrast = true,
						isDark = isDark,
						intensity = 0.70f,
					),
			)
			val sendEnabled = (replyDraft.isNotBlank() || replyAttachments.isNotEmpty()) && !isSendingReply
			val replyBtnShape = SquircleShape(14.dp)
			val replyInteraction = remember { MutableInteractionSource() }
			val replyBtnBg by animateColorAsState(
				targetValue = if (sendEnabled) MiuixTheme.colorScheme.primary else UltraPalette.raised(isDark),
				animationSpec = tween(ultraDuration(180, speedScale)),
				label = "replySendBg",
			)
			val replyBtnScale by animateFloatAsState(
				targetValue = if (sendEnabled) 1f else 0.94f,
				animationSpec = ultraSpring(dampingRatio = 0.72f, baseStiffness = 440f, speedScale = speedScale),
				label = "replySendScale",
			)
			Box(
				contentAlignment = Alignment.Center,
				modifier = Modifier
					.height(48.dp)
					.graphicsLayer {
						scaleX = replyBtnScale
						scaleY = replyBtnScale
					}
					.ultraPressScale(replyInteraction, pressedScale = 0.95f)
					.clip(replyBtnShape)
					.background(replyBtnBg)
					.ultraButtonEdgeGlow(
						shape = replyBtnShape,
						glowColor = MiuixTheme.colorScheme.primary,
						isDark = isDark,
						enabled = sendEnabled,
					)
					.clickable(
						interactionSource = replyInteraction,
						indication = LocalIndication.current,
						enabled = sendEnabled,
					) {
						performHaptic(UltraHaptic.Confirm)
						onSendReply(messageId, replyDraft, replyAttachments) {
							replyDraft = ""
							replyAttachments = emptyList()
							replyAttachmentPickerError = null
						}
					}
					.padding(horizontal = 16.dp)
			) {
				if (isSendingReply) {
					SmallCircularProgressIndicator(modifier = Modifier.size(16.dp))
				} else {
					Text(
						text = stringResource(id = R.string.feature_infocenter_messages_send),
						fontSize = 13.5.sp,
						fontWeight = FontWeight.SemiBold,
						color = if (sendEnabled) MiuixTheme.colorScheme.onPrimary else UltraPalette.textMuted(isDark),
					)
				}
			}
		}
	}
}

@Preview
@Composable
private fun MessageDetailsCardDirectMessageWithAttachmentPreview() {
	MessageDetailsCard(
		messageState = MessageDetailsState.Success(
			message = Message.Direct(
				DirectMessage(
					id = 1L,
					timestamp = LocalDateTime(2024, 6, 1, 12, 0),
					subject = "Subject: Direct message with attachment",
					body = "This is the preview content of the message.",
					attachments = listOf(
						Attachment(
							id = 1L,
							name = "Attachment.pdf",
							url = "https://example.com/homework.pdf"
						),
					),
					unread = true,
					sender = MessageParticipant.User(
						id = 1L,
						name = "Message Sender",
						avatarUrl = null
					),
					recipients = listOf(
						MessageParticipant.User(
							id = 2L,
							name = "Message Recipient",
							avatarUrl = null
						),
					),
					isReplyAllowed = true,
				)
			),
			fullContent = "This is the full content of the message.<br>It can be quite long and include multiple paragraphs, attachments, and other information.",
		),
	)
}
