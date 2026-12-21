package com.sapuseven.untis.feature.infocenter.pages.messages

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sapuseven.untis.core.model.messages.DirectMessage
import com.sapuseven.untis.core.model.messages.MessageOfDay
import com.sapuseven.untis.core.model.timetable.Attachment
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.LocalAnimationSpeedScale
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraHaptic
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.UltraSurfaceCard
import com.sapuseven.untis.core.ui.common.rememberUltraHaptics
import com.sapuseven.untis.core.ui.common.ultraButtonEdgeGlow
import com.sapuseven.untis.core.ui.common.ultraDuration
import com.sapuseven.untis.core.ui.common.ultraEntrance
import com.sapuseven.untis.core.ui.common.ultraGlowGradientSurface
import com.sapuseven.untis.core.ui.common.ultraNoBounceSpring
import com.sapuseven.untis.core.ui.common.ultraPressScale
import com.sapuseven.untis.core.ui.common.ultraSmoothSpring
import com.sapuseven.untis.core.ui.common.ultraSpring
import com.sapuseven.untis.core.ui.common.ultraTween
import com.sapuseven.untis.core.ui.dev.DeveloperStressCoordinator
import com.sapuseven.untis.core.ui.dev.StressTestTarget
import com.sapuseven.untis.core.ui.dialogs.AttachmentsDialog
import com.sapuseven.untis.feature.infocenter.InfoCenterViewModel
import com.sapuseven.untis.feature.infocenter.LocalInfoCenterContentPadding
import com.sapuseven.untis.feature.infocenter.LocalInfoCenterScrollBehavior
import com.sapuseven.untis.feature.infocenter.MessageFolder
import com.sapuseven.untis.feature.infocenter.R
import com.sapuseven.untis.feature.infocenter.pages.CardLoading
import com.sapuseven.untis.feature.infocenter.pages.EditorialKickerText
import com.sapuseven.untis.feature.infocenter.pages.InfoCenterCard
import com.sapuseven.untis.feature.infocenter.pages.InfoCenterError
import com.sapuseven.untis.feature.infocenter.pages.TabularMetricText
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalDateTime
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.Edit
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun InfoCenterMessages(viewModel: InfoCenterViewModel = hiltViewModel()) {
	val uiState by viewModel.messagesState.collectAsStateWithLifecycle()
	val selectedFolder by viewModel.selectedFolder.collectAsStateWithLifecycle()
	val permissions by viewModel.messagingPermissions.collectAsStateWithLifecycle()
	val recipients by viewModel.recipients.collectAsStateWithLifecycle()
	val isLoadingRecipients by viewModel.isLoadingRecipients.collectAsStateWithLifecycle()
	val isSendingMessage by viewModel.isSendingMessage.collectAsStateWithLifecycle()
	val sendMessageError by viewModel.sendMessageError.collectAsStateWithLifecycle()
	val downloadingAttachmentKey by viewModel.downloadingAttachmentKey.collectAsStateWithLifecycle()
	val attachmentError by viewModel.attachmentError.collectAsStateWithLifecycle()

	var attachmentsDialog by remember { mutableStateOf<List<Attachment>?>(null) }
	var showComposeSheet by remember { mutableStateOf(false) }

	val context = LocalContext.current
	val uriHandler = LocalUriHandler.current
	val infoPadding = LocalInfoCenterContentPadding.current
	val scrollBehavior = LocalInfoCenterScrollBehavior.current
	val scrollModifier = scrollBehavior?.let { Modifier.nestedScroll(it.nestedScrollConnection) } ?: Modifier
	val devState by DeveloperStressCoordinator.state.collectAsStateWithLifecycle()
	val inboxListState = rememberLazyListState()
	val sentListState = rememberLazyListState()
	val isDark = LocalIsDarkTheme.current
	val performHaptic = rememberUltraHaptics()
	val speedScale = LocalAnimationSpeedScale.current
	val isStressRunning = devState.activeTest == StressTestTarget.INFOCENTER

	LaunchedEffect(showComposeSheet) {
		if (showComposeSheet) {
			viewModel.loadComposerMetadata()
		}
	}

	LaunchedEffect(attachmentError) {
		val err = attachmentError?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
		Toast.makeText(context, err, Toast.LENGTH_LONG).show()
	}

	val handleOpenAttachment: (Attachment) -> Unit = { attachment ->
		if (!attachment.requiresAuth && attachment.url.startsWith("http", ignoreCase = true)) {
			val opened = runCatching { uriHandler.openUri(attachment.url); true }.getOrDefault(false)
			if (!opened) {
				Toast.makeText(context, R.string.feature_infocenter_messages_attachment_open_error, Toast.LENGTH_SHORT).show()
			}
		} else {
			viewModel.downloadAttachment(attachment, attachmentKey(attachment)) { file ->
				val saved = saveAttachmentToDownloads(context, file, attachment.name)
				if (saved) {
					Toast.makeText(context, "Saved to Downloads: ${attachment.name}", Toast.LENGTH_SHORT).show()
				}
				if (!openDownloadedAttachment(context, file) && !saved) {
					Toast.makeText(context, R.string.feature_infocenter_messages_attachment_open_error, Toast.LENGTH_SHORT).show()
				}
			}
		}
	}

	BackHandler(enabled = uiState is MessagesUiState.Details) {
		viewModel.onMessageDismiss()
	}

	LaunchedEffect(devState.activeTest, uiState) {
		if (devState.activeTest != StressTestTarget.INFOCENTER) return@LaunchedEffect
		if (uiState !is MessagesUiState.Success) return@LaunchedEffect
		val sweeps = 5
		val totalSteps = sweeps * 2
		try {
			var step = 0
			repeat(sweeps) {
				if (DeveloperStressCoordinator.state.value.activeTest != StressTestTarget.INFOCENTER) {
					return@LaunchedEffect
				}
				inboxListState.animateScrollBy(
					value = 3400f,
					animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
				)
				step++
				DeveloperStressCoordinator.updateProgress(step.toFloat() / totalSteps.toFloat())
				delay(40L)

				if (DeveloperStressCoordinator.state.value.activeTest != StressTestTarget.INFOCENTER) {
					return@LaunchedEffect
				}
				inboxListState.animateScrollBy(
					value = -3400f,
					animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
				)
				step++
				DeveloperStressCoordinator.updateProgress(step.toFloat() / totalSteps.toFloat())
				delay(40L)
			}
			DeveloperStressCoordinator.finishStressTest()
		} finally {
			runCatching { inboxListState.animateScrollToItem(0) }
		}
	}

	Box(modifier = Modifier.fillMaxSize()) {
		AnimatedContent(
			targetState = uiState,
			contentKey = { state ->
				when (state) {
					MessagesUiState.Loading -> "loading"
					is MessagesUiState.Success -> "list-${state.folder}"
					is MessagesUiState.Details -> "details-${state.detailsState.message.id}"
				}
			},
			label = "InfoCenter Messages Content",
			transitionSpec = {
				if (targetState is MessagesUiState.Details) {
					(fadeIn(tween(ultraDuration(220, speedScale), easing = FastOutSlowInEasing)) +
						slideInVertically(ultraSpring(dampingRatio = 0.82f, baseStiffness = 380f, speedScale = speedScale)) { it / 18 }) togetherWith
						fadeOut(tween(ultraDuration(150, speedScale)))
				} else {
					(fadeIn(tween(ultraDuration(220, speedScale), easing = FastOutSlowInEasing)) +
						scaleIn(ultraSpring(dampingRatio = 0.84f, baseStiffness = 400f, speedScale = speedScale), initialScale = 0.98f)) togetherWith
						(fadeOut(tween(ultraDuration(160, speedScale))) +
							slideOutVertically(tween(ultraDuration(180, speedScale))) { it / 20 })
				}
			},
			modifier = Modifier.fillMaxSize(),
		) { state ->
			when (state) {
				MessagesUiState.Loading -> {
					LazyColumn(
						horizontalAlignment = Alignment.CenterHorizontally,
						verticalArrangement = Arrangement.spacedBy(8.dp),
						contentPadding = PaddingValues(
							start = 12.dp,
							end = 12.dp,
							top = infoPadding.calculateTopPadding() + 8.dp,
							bottom = infoPadding.calculateBottomPadding() + 16.dp
						),
						modifier = Modifier
							.fillMaxSize()
							.then(scrollModifier)
					) {
						items(3) { CardLoading() }
					}
				}

				is MessagesUiState.Success -> {
					val displayMessages = remember(state.messages, devState.activeTest) {
						if (devState.activeTest != StressTestTarget.INFOCENTER || state.messages.size >= 28) {
							state.messages
						} else {
							val fillerCount = 28 - state.messages.size
							state.messages + List(fillerCount) { idx ->
								Message.Direct(
									DirectMessage(
										id = -10_000L - idx,
										timestamp = null,
										subject = "Stress Benchmark Item #${idx + 1}",
										body = "Automated scroll-jank & hairline card border throughput pass for UltraUntis.",
										unread = idx % 3 == 0,
										sender = null,
										recipients = emptyList(),
									)
								)
							}
						}
					}

					val featuredMessage = remember(displayMessages) {
						displayMessages.firstOrNull { it.unread } ?: displayMessages.firstOrNull()
					}
					val unreadCount = remember(displayMessages) {
						displayMessages.count { it.unread }
					}
					val listMessages = remember(displayMessages, featuredMessage) {
						if (featuredMessage != null && displayMessages.size > 1) {
							displayMessages.filterNot { it.id == featuredMessage.id }
						} else {
							displayMessages
						}
					}

					val activeListState = if (state.folder == MessageFolder.SENT) sentListState else inboxListState
					LazyColumn(
						state = activeListState,
						horizontalAlignment = Alignment.CenterHorizontally,
						verticalArrangement = Arrangement.spacedBy(8.dp),
						contentPadding = PaddingValues(
							start = 12.dp,
							end = 12.dp,
							top = infoPadding.calculateTopPadding() + 8.dp,
							bottom = infoPadding.calculateBottomPadding() + 16.dp
						),
						modifier = Modifier
							.fillMaxSize()
							.then(scrollModifier)
					) {
						item(key = "messages-asymmetric-header") {
							MessagesAsymmetricHeader(
								featured = featuredMessage,
								unreadCount = unreadCount,
								selectedFolder = selectedFolder,
								isDark = isDark,
								onOpenFeatured = { msg -> viewModel.onMessageClicked(msg) },
								onSelectFolder = { folder ->
									performHaptic(UltraHaptic.Tick)
									viewModel.selectMessageFolder(folder)
								},
								onOpenCompose = {
									performHaptic(UltraHaptic.Tap)
									viewModel.loadComposerMetadata()
									showComposeSheet = true
								},
								modifier = if (isStressRunning) Modifier else Modifier.ultraEntrance(index = 0),
							)
						}

						items(state.errors) {
							InfoCenterError(it, onRetry = viewModel::refreshAll)
						}

						if (state.isLoading && displayMessages.isEmpty()) {
							items(3) { CardLoading() }
						} else if (displayMessages.isEmpty()) {
							item {
								Text(
									text = stringResource(R.string.feature_infocenter_messages_empty),
									style = MiuixTheme.textStyles.body1,
									color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
									textAlign = TextAlign.Center,
									modifier = Modifier
										.fillMaxWidth()
										.padding(24.dp)
								)
							}
						} else {
							itemsIndexed(listMessages, key = { _, msg -> "${state.folder}-${msg.id}" }) { idx, message ->
								val entranceModifier = if (!isStressRunning && idx < 6) {
									Modifier.ultraEntrance(index = idx + 1)
								} else {
									Modifier
								}
								InfoCenterCard(
									onClick = { viewModel.onMessageClicked(message) },
									modifier = Modifier
										.fillMaxWidth()
										.animateItem(
											fadeInSpec = tween(ultraDuration(220, speedScale)),
											fadeOutSpec = tween(ultraDuration(160, speedScale)),
											placementSpec = ultraSpring(dampingRatio = 0.80f, baseStiffness = 380f, speedScale = speedScale),
										)
										.then(entranceModifier)
								) {
									val senderName = (message as? Message.Direct)?.sender?.name
									val avatarUrl = (message as? Message.Direct)?.sender?.avatarUrl
									val hasAttachments = (message as? Message.Direct)?.directMessage?.hasAttachments == true ||
										!message.attachments.isNullOrEmpty()
									MessagePreview(
										subject = message.subject ?: "(no subject)",
										body = message.content,
										sender = senderName,
										imageUrl = avatarUrl,
										time = message.dateTime,
										unread = message.unread,
										attachments = message.attachments,
										hasAttachments = hasAttachments,
										onShowAttachments = {
											val list = message.attachments.orEmpty()
											if (list.isNotEmpty()) {
												attachmentsDialog = list
											} else {
												viewModel.onMessageClicked(message)
											}
										},
									)
								}
							}
						}
					}
				}

				is MessagesUiState.Details -> {
					MessageDetailsCard(
						messageState = state.detailsState,
						isSendingReply = isSendingMessage,
						replyError = sendMessageError,
						downloadingAttachmentKey = downloadingAttachmentKey,
						attachmentError = attachmentError,
						maxFileSizeBytes = permissions.maxFileSizeBytes,
						maxFileCount = permissions.maxFileCount,
						onDismiss = viewModel::onMessageDismiss,
						onOpenAttachment = handleOpenAttachment,
						onSendReply = { messageId, content, attachments, onSent ->
							viewModel.replyToMessage(
								messageId = messageId,
								content = content,
								attachments = attachments,
								onSuccess = onSent,
							)
						},
						onDelete = { messageId -> viewModel.deleteMessage(messageId) },
						modifier = Modifier.padding(infoPadding)
					)
				}
			}
		}
	}

	ComposeMessageSheet(
		show = showComposeSheet,
		recipients = recipients,
		isLoadingRecipients = isLoadingRecipients,
		isSending = isSendingMessage,
		errorMessage = sendMessageError,
		allowForbidReplies = permissions.canForbidReplies,
		maxFileSizeBytes = permissions.maxFileSizeBytes,
		maxFileCount = permissions.maxFileCount,
		onDismiss = {
			viewModel.clearSendMessageError()
			showComposeSheet = false
		},
		onSend = { recipientIds, subject, body, allowReplies, outgoingAttachments ->
			viewModel.sendNewMessage(
				recipientIds = recipientIds,
				subject = subject,
				content = body,
				allowReplies = allowReplies,
				attachments = outgoingAttachments,
				onSuccess = { showComposeSheet = false },
			)
		},
	)

	attachmentsDialog?.let { attachments ->
		AttachmentsDialog(
			attachments = attachments,
			onDismiss = { attachmentsDialog = null },
			onAttachmentClick = handleOpenAttachment,
		)
	}
}

@Composable
private fun MessagesAsymmetricHeader(
	featured: Message?,
	unreadCount: Int,
	selectedFolder: MessageFolder,
	isDark: Boolean,
	onOpenFeatured: (Message) -> Unit,
	onSelectFolder: (MessageFolder) -> Unit,
	onOpenCompose: () -> Unit,
	modifier: Modifier = Modifier,
) {
	val speedScale = LocalAnimationSpeedScale.current
	Row(
		horizontalArrangement = Arrangement.spacedBy(8.dp),
		modifier = modifier
			.fillMaxWidth()
			.height(IntrinsicSize.Min)
	) {
		InfoCenterCard(
			onClick = featured?.let { msg -> { onOpenFeatured(msg) } },
			modifier = Modifier
				.weight(1.55f)
				.fillMaxHeight()
		) {
			Column(
				verticalArrangement = Arrangement.SpaceBetween,
				modifier = Modifier
					.fillMaxSize()
					.padding(horizontal = 14.dp, vertical = 12.dp)
			) {
				Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
					Row(
						verticalAlignment = Alignment.CenterVertically,
						horizontalArrangement = Arrangement.SpaceBetween,
						modifier = Modifier.fillMaxWidth()
					) {
						EditorialKickerText(
							text = stringResource(id = R.string.feature_infocenter_messages_featured_kicker),
							isDark = isDark,
							color = MiuixTheme.colorScheme.primary,
						)
						AnimatedContent(
							targetState = unreadCount,
							transitionSpec = {
								(fadeIn(tween(ultraDuration(180, speedScale))) + scaleIn(initialScale = 0.85f)) togetherWith
									(fadeOut(tween(ultraDuration(120, speedScale))) + scaleOut(targetScale = 0.85f))
							},
							label = "unreadCountBadge",
						) { count ->
							if (count > 0) {
								TabularMetricText(
									text = stringResource(id = R.string.feature_infocenter_messages_unread_count, count),
									color = MiuixTheme.colorScheme.primary,
									fontSize = 11.sp,
									fontWeight = FontWeight.SemiBold,
								)
							}
						}
					}

					if (featured != null) {
						val sender = (featured as? Message.Direct)?.sender?.name
							?: stringResource(id = R.string.feature_infocenter_page_messagesofday)
						Text(
							text = featured.subject?.takeIf { it.isNotBlank() } ?: sender,
							fontSize = 15.sp,
							fontWeight = FontWeight.SemiBold,
							color = UltraPalette.textPrimary(isDark),
							maxLines = 2,
							overflow = TextOverflow.Ellipsis,
						)
						featured.content?.takeIf { it.isNotBlank() }?.let { raw ->
							Text(
								text = AnnotatedString.fromHtml(raw),
								fontSize = 12.5.sp,
								lineHeight = 17.sp,
								color = UltraPalette.textSecondary(isDark),
								maxLines = 2,
								overflow = TextOverflow.Ellipsis,
							)
						}
					} else {
						Text(
							text = stringResource(id = R.string.feature_infocenter_messages_empty),
							fontSize = 14.sp,
							color = UltraPalette.textMuted(isDark),
						)
					}
				}
			}
		}

		Column(
			verticalArrangement = Arrangement.spacedBy(8.dp),
			modifier = Modifier
				.weight(1f)
				.fillMaxHeight()
		) {
			UltraSurfaceCard(
				cornerRadius = 16.dp,
				insideMargin = PaddingValues(10.dp),
				modifier = Modifier.fillMaxWidth()
			) {
				Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
					FolderTogglePill(
						label = stringResource(id = R.string.feature_infocenter_messages_inbox),
						selected = selectedFolder == MessageFolder.INBOX,
						isDark = isDark,
						onClick = { onSelectFolder(MessageFolder.INBOX) },
					)
					FolderTogglePill(
						label = stringResource(id = R.string.feature_infocenter_messages_sent),
						selected = selectedFolder == MessageFolder.SENT,
						isDark = isDark,
						onClick = { onSelectFolder(MessageFolder.SENT) },
					)
				}
			}

			val composeShape = SquircleShape(16.dp)
			val composeInteraction = remember { MutableInteractionSource() }
			Row(
				verticalAlignment = Alignment.CenterVertically,
				horizontalArrangement = Arrangement.Center,
				modifier = Modifier
					.fillMaxWidth()
					.weight(1f, fill = false)
					.ultraPressScale(composeInteraction, pressedScale = 0.96f)
					.clip(composeShape)
					.background(MiuixTheme.colorScheme.primary)
					.ultraButtonEdgeGlow(
						shape = composeShape,
						glowColor = MiuixTheme.colorScheme.primary,
						isDark = isDark,
						intensity = 1.1f,
					)
					.clickable(
						interactionSource = composeInteraction,
						indication = LocalIndication.current,
						onClick = onOpenCompose,
					)
					.padding(horizontal = 12.dp, vertical = 12.dp)
			) {
				Icon(
					imageVector = MiuixIcons.Glass.Edit,
					contentDescription = null,
					tint = MiuixTheme.colorScheme.onPrimary,
					modifier = Modifier.size(16.dp),
				)
				Spacer(Modifier.size(6.dp))
				Text(
					text = stringResource(id = R.string.feature_infocenter_messages_compose),
					fontSize = 13.sp,
					fontWeight = FontWeight.SemiBold,
					color = MiuixTheme.colorScheme.onPrimary,
					maxLines = 1,
					overflow = TextOverflow.Ellipsis,
				)
			}
		}
	}
}

@Composable
private fun FolderTogglePill(
	label: String,
	selected: Boolean,
	isDark: Boolean,
	onClick: () -> Unit,
) {
	val speedScale = LocalAnimationSpeedScale.current
	val shape = SquircleShape(10.dp)
	val interactionSource = remember { MutableInteractionSource() }
	val bgColor by animateColorAsState(
		targetValue = if (selected) MiuixTheme.colorScheme.primary.copy(alpha = 0.14f) else UltraPalette.raised(isDark),
		animationSpec = ultraTween(180, speedScale),
		label = "folderPillBg",
	)
	val labelColor by animateColorAsState(
		targetValue = if (selected) MiuixTheme.colorScheme.primary else UltraPalette.textSecondary(isDark),
		animationSpec = ultraTween(180, speedScale),
		label = "folderPillText",
	)
	Row(
		verticalAlignment = Alignment.CenterVertically,
		horizontalArrangement = Arrangement.SpaceBetween,
		modifier = Modifier
			.fillMaxWidth()
			.ultraPressScale(interactionSource, pressedScale = 0.96f)
			.clip(shape)
			.background(bgColor)
			.ultraGlowGradientSurface(
				shape = shape,
				isPrimary = selected,
				isDark = isDark,
				intensity = if (selected) 0.90f else 0.72f,
			)
			.clickable(
				interactionSource = interactionSource,
				indication = LocalIndication.current,
				onClick = onClick,
			)
			.padding(horizontal = 10.dp, vertical = 7.dp)
	) {
		Text(
			text = label,
			fontSize = 12.5.sp,
			fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
			color = labelColor,
			maxLines = 1,
			overflow = TextOverflow.Ellipsis,
			modifier = Modifier.weight(1f),
		)
		AnimatedVisibility(
			visible = selected,
			enter = scaleIn(ultraNoBounceSpring(speedScale = speedScale), initialScale = 0.92f) + fadeIn(ultraTween(160, speedScale)),
			exit = scaleOut(ultraTween(130, speedScale), targetScale = 0.5f) + fadeOut(ultraTween(130, speedScale)),
		) {
			Box(
				modifier = Modifier
					.size(6.dp)
					.clip(CircleShape)
					.background(MiuixTheme.colorScheme.primary)
			)
		}
	}
}

sealed interface Message {
	val id: String
	val subject: String?
	val content: String?
	val attachments: List<Attachment>?
	val dateTime: LocalDateTime?
	val unread: Boolean
		get() = false

	data class Day(val messageOfDay: MessageOfDay) : Message {
		override val id = "day-${messageOfDay.id}"
		override val subject = messageOfDay.subject
		override val content = messageOfDay.body
		override val attachments = messageOfDay.attachments
		override val dateTime = null
	}

	data class Direct(val directMessage: DirectMessage) : Message {
		override val id = "direct-${directMessage.id}"
		override val subject = directMessage.subject
		override val content = directMessage.body
		override val attachments = directMessage.attachments
		override val dateTime = directMessage.timestamp
		override val unread = directMessage.unread
		val sender = directMessage.sender
	}
}

sealed interface MessagesUiState {
	data object Loading : MessagesUiState

	data class Success(
		val errors: List<Throwable>,
		val messages: List<Message>,
		val folder: MessageFolder = MessageFolder.INBOX,
		val isLoading: Boolean = false,
	) : MessagesUiState

	data class Details(
		val detailsState: MessageDetailsState,
	) : MessagesUiState
}

sealed interface MessageDetailsState {
	val message: Message

	data class Loading(override val message: Message) : MessageDetailsState
	data class Success(
		override val message: Message,
		val fullContent: String?,
		val fullDirectMessage: DirectMessage? = null,
	) : MessageDetailsState
	data class Error(override val message: Message, val error: String) : MessageDetailsState
}
