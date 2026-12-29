package com.sapuseven.untis.feature.infocenter.pages.messages

import android.os.Build
import androidx.activity.compose.PredictiveBackHandler
import kotlinx.coroutines.CancellationException
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sapuseven.untis.core.model.messages.DirectMessage
import com.sapuseven.untis.core.model.messages.MessageOfDay
import com.sapuseven.untis.core.model.timetable.Attachment
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.LocalAnimationSpeedScale
import com.sapuseven.untis.core.ui.common.LocalUltraToast
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraHaptic
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.UltraSurfaceCard
import com.sapuseven.untis.core.ui.common.UltraToastTone
import com.sapuseven.untis.core.ui.common.computeOHealthMorphBounds
import com.sapuseven.untis.core.ui.common.computeOHealthPredictiveSway
import com.sapuseven.untis.core.ui.common.oHealthCardCloseProgressSpring
import com.sapuseven.untis.core.ui.common.oHealthCardOpenProgressSpring
import com.sapuseven.untis.core.ui.common.oHealthMorphCornerRadius
import com.sapuseven.untis.core.ui.common.oHealthPredictiveSwayReleaseSpring
import com.sapuseven.untis.core.ui.common.oHealthPredictiveSwayReleaseVelocityPx
import com.sapuseven.untis.core.ui.common.rememberDeviceCornerRadii
import com.sapuseven.untis.core.ui.common.rememberUltraHaptics
import com.sapuseven.untis.core.ui.common.ultraButtonEdgeGlow
import com.sapuseven.untis.core.ui.common.ultraDuration
import com.sapuseven.untis.core.ui.common.ultraEntrance
import com.sapuseven.untis.core.ui.common.ultraGlowGradientSurface
import com.sapuseven.untis.core.ui.common.ultraNoBounceSpring
import com.sapuseven.untis.core.ui.common.ultraPressScale
import com.sapuseven.untis.core.ui.common.ultraSpring
import com.sapuseven.untis.core.ui.common.ultraTween
import kotlin.math.abs
import kotlin.math.roundToInt
import com.sapuseven.untis.core.ui.dev.DeveloperStressCoordinator
import com.sapuseven.untis.core.ui.dev.StressTestTarget
import com.sapuseven.untis.core.ui.dialogs.AttachmentsDialog
import com.sapuseven.untis.feature.infocenter.InfoCenterViewModel
import com.sapuseven.untis.feature.infocenter.LocalInfoCenterContentPadding
import com.sapuseven.untis.feature.infocenter.LocalInfoCenterScrollBehavior
import com.sapuseven.untis.feature.infocenter.LocalInfoCenterScrollToTopSignal
import com.sapuseven.untis.feature.infocenter.MessageFolder
import com.sapuseven.untis.feature.infocenter.R
import com.sapuseven.untis.feature.infocenter.pages.CardLoading
import com.sapuseven.untis.feature.infocenter.pages.EditorialKickerText
import com.sapuseven.untis.feature.infocenter.pages.InfoCenterCard
import com.sapuseven.untis.feature.infocenter.pages.InfoCenterError
import com.sapuseven.untis.feature.infocenter.pages.TabularMetricText
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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
	val ultraToast = LocalUltraToast.current
	val infoPadding = LocalInfoCenterContentPadding.current
	val scrollBehavior = LocalInfoCenterScrollBehavior.current
	val scrollToTopSignal = LocalInfoCenterScrollToTopSignal.current
	val scrollModifier = scrollBehavior?.let { Modifier.nestedScroll(it.nestedScrollConnection) } ?: Modifier
	val devState by DeveloperStressCoordinator.state.collectAsStateWithLifecycle()
	val inboxListState = rememberLazyListState()
	val sentListState = rememberLazyListState()
	val isDark = LocalIsDarkTheme.current
	val performHaptic = rememberUltraHaptics()
	val speedScale = LocalAnimationSpeedScale.current
	val isStressRunning = devState.activeTest == StressTestTarget.INFOCENTER

	LaunchedEffect(scrollToTopSignal) {
		if (scrollToTopSignal > 0 && uiState !is MessagesUiState.Details) {
			val target = if (selectedFolder == MessageFolder.SENT) sentListState else inboxListState
			target.animateScrollToItem(0)
		}
	}

	LaunchedEffect(showComposeSheet) {
		if (showComposeSheet) {
			viewModel.loadComposerMetadata()
		}
	}

	LaunchedEffect(attachmentError) {
		val err = attachmentError?.takeIf { it.isNotBlank() } ?: return@LaunchedEffect
		ultraToast?.show(err, tone = UltraToastTone.Error, longDuration = true)
	}

	val handleOpenAttachment: (Attachment) -> Unit = { attachment ->
		if (!attachment.requiresAuth && attachment.url.startsWith("http", ignoreCase = true)) {
			val opened = runCatching { uriHandler.openUri(attachment.url); true }.getOrDefault(false)
			if (!opened) {
				ultraToast?.show(
					context.getString(R.string.feature_infocenter_messages_attachment_open_error),
					tone = UltraToastTone.Error,
				)
			}
		} else {
			viewModel.downloadAttachment(attachment, attachmentKey(attachment)) { file ->
				val saved = saveAttachmentToDownloads(context, file, attachment.name)
				if (saved) {
					ultraToast?.show(
						context.getString(R.string.feature_infocenter_messages_attachment_saved, attachment.name),
						tone = UltraToastTone.Success,
					)
				}
				if (!openDownloadedAttachment(context, file) && !saved) {
					ultraToast?.show(
						context.getString(R.string.feature_infocenter_messages_attachment_open_error),
						tone = UltraToastTone.Error,
					)
				}
			}
		}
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

	var lastSuccessState by remember { mutableStateOf<MessagesUiState.Success?>(null) }
	var activeDetailsState by remember { mutableStateOf<MessagesUiState.Details?>(null) }
	var originBounds by remember { mutableStateOf<Rect?>(null) }
	var originMessageId by remember { mutableStateOf<String?>(null) }
	var originPreview by remember { mutableStateOf<(@Composable () -> Unit)?>(null) }
	var rootOffset by remember { mutableStateOf(Offset.Zero) }
	val detailsMorphProgress = remember { Animatable(0f) }
	val swayX = remember { Animatable(0f) }
	val swayY = remember { Animatable(0f) }
	val swayRot = remember { Animatable(0f) }
	var containerWidthPx by remember { mutableFloatStateOf(1080f) }
	val density = LocalDensity.current
	val maxSwayYPx = with(density) { 38.dp.toPx() }
	var lastSwipeEdge by remember { mutableIntStateOf(0) }
	var lastBackProgress by remember { mutableFloatStateOf(0f) }
	val peakCornerDp = rememberDeviceCornerRadii().sheetTopRadius(
		inset = 0.dp,
		fallback = 34.dp,
		min = 24.dp,
		max = 42.dp,
	)

	val isDetailsOpen = uiState is MessagesUiState.Details
	SideEffect {
		if (uiState is MessagesUiState.Success) {
			lastSuccessState = uiState as MessagesUiState.Success
		} else if (uiState is MessagesUiState.Details) {
			activeDetailsState = uiState as MessagesUiState.Details
		}
	}

	var isPredictiveScrubbing by remember { mutableStateOf(false) }
	PredictiveBackHandler(enabled = isDetailsOpen) { progressFlow ->
		isPredictiveScrubbing = true
		var initialTouchY: Float? = null
		try {
			progressFlow.collect { backEvent ->
				val startY = initialTouchY ?: backEvent.touchY.also { initialTouchY = it }
				lastSwipeEdge = backEvent.swipeEdge
				lastBackProgress = backEvent.progress.coerceIn(0f, 1f)
				val sway = computeOHealthPredictiveSway(
					backProgress = backEvent.progress,
					swipeEdge = backEvent.swipeEdge,
					touchDeltaY = backEvent.touchY - startY,
					containerWidthPx = containerWidthPx,
					maxSwayYPx = maxSwayYPx,
				)
				detailsMorphProgress.snapTo(sway.morphProgress)
				swayX.snapTo(sway.offsetX)
				swayY.snapTo(sway.offsetY)
				swayRot.snapTo(sway.rotationZ)
			}
			isPredictiveScrubbing = false
			viewModel.onMessageDismiss()
		} catch (_: CancellationException) {
			isPredictiveScrubbing = false
			lastBackProgress = 0f
			val springSpec = oHealthCardOpenProgressSpring(speedScale)
			coroutineScope {
				launch { swayX.animateTo(0f, springSpec) }
				launch { swayY.animateTo(0f, springSpec) }
				launch { swayRot.animateTo(0f, springSpec) }
				detailsMorphProgress.animateTo(targetValue = 1f, animationSpec = springSpec)
			}
		}
	}

	LaunchedEffect(isDetailsOpen, speedScale, isPredictiveScrubbing) {
		if (isPredictiveScrubbing) return@LaunchedEffect
		if (isDetailsOpen) {
			val openSpring = oHealthCardOpenProgressSpring(speedScale)
			coroutineScope {
				launch { swayX.animateTo(0f, openSpring) }
				launch { swayY.animateTo(0f, openSpring) }
				launch { swayRot.animateTo(0f, openSpring) }
				detailsMorphProgress.animateTo(targetValue = 1f, animationSpec = openSpring)
			}
		} else if (activeDetailsState != null) {
			val closeSpring = oHealthCardCloseProgressSpring(speedScale)
			val releaseVelX = oHealthPredictiveSwayReleaseVelocityPx(
				swipeEdge = lastSwipeEdge,
				containerWidthPx = containerWidthPx,
				backProgress = lastBackProgress,
				speedScale = speedScale,
			)
			val swayReleaseSpring = if (lastBackProgress > 0.001f) {
				oHealthPredictiveSwayReleaseSpring(speedScale)
			} else {
				closeSpring
			}
			coroutineScope {
				launch { swayX.animateTo(0f, initialVelocity = releaseVelX, animationSpec = swayReleaseSpring) }
				launch { swayY.animateTo(0f, closeSpring) }
				launch { swayRot.animateTo(0f, closeSpring) }
				detailsMorphProgress.animateTo(targetValue = 0f, animationSpec = closeSpring)
			}
			lastBackProgress = 0f
			activeDetailsState = null
			originBounds = null
			originMessageId = null
			originPreview = null
		}
	}

	val listStateToRender = (uiState as? MessagesUiState.Success) ?: lastSuccessState
	val detailsToRender = (uiState as? MessagesUiState.Details) ?: activeDetailsState
	val showDetailsOverlay = detailsToRender != null && (isDetailsOpen || activeDetailsState != null)
	val bgProgress = if (showDetailsOverlay) detailsMorphProgress.value.coerceIn(0f, 1f) else 0f
	val isBgMorphing = showDetailsOverlay && bgProgress > 0.002f && bgProgress < 0.999f
	val blurCurve = (bgProgress / 0.75f).coerceIn(0f, 1f)
	val easedBlur = blurCurve * blurCurve * (3f - 2f * blurCurve)
	val bgBlurStep = if (isBgMorphing && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
		((10f * easedBlur) * 2f).roundToInt().coerceAtLeast(0)
	} else {
		0
	}
	val bgBlurEffect = remember(bgBlurStep, density) {
		if (bgBlurStep > 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
			val px = with(density) { (bgBlurStep * 0.5f).dp.toPx() }
			BlurEffect(px, px, TileMode.Clamp)
		} else {
			null
		}
	}

	BoxWithConstraints(
		modifier = Modifier
			.fillMaxSize()
			.background(UltraPalette.canvas(isDark))
			.onGloballyPositioned { rootOffset = it.positionInRoot() }
	) {
		val fullWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
		val fullHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
		SideEffect { containerWidthPx = fullWidthPx }
		val fullWidthDp = with(density) { fullWidthPx.toDp() }
		val fullHeightDp = with(density) { fullHeightPx.toDp() }

		Box(
			modifier = Modifier
				.fillMaxSize()
				.graphicsLayer {
					val bgScale = if (isBgMorphing) 1f - 0.03f * bgProgress else 1f
					scaleX = bgScale
					scaleY = bgScale
					renderEffect = bgBlurEffect
				}
		) {
			if (listStateToRender == null && uiState is MessagesUiState.Loading) {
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
			} else if (listStateToRender != null) {
				val state = listStateToRender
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
							hiddenMessageId = if (showDetailsOverlay) originMessageId else null,
							onOpenFeatured = { msg, bounds ->
								originBounds = bounds
								originMessageId = msg.id
								originPreview = {
									FeaturedMessageCardContent(
										featured = msg,
										unreadCount = unreadCount,
										isDark = isDark,
									)
								}
								viewModel.onMessageClicked(msg)
							},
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
							var cardBounds by remember { mutableStateOf<Rect?>(null) }
							val entranceModifier = if (!isStressRunning && idx < 6) {
								Modifier.ultraEntrance(index = idx + 1)
							} else {
								Modifier
							}
							val senderName = (message as? Message.Direct)?.sender?.name
							val avatarUrl = (message as? Message.Direct)?.sender?.avatarUrl
							val hasAttachments = (message as? Message.Direct)?.directMessage?.hasAttachments == true ||
								!message.attachments.isNullOrEmpty()
							val isOriginHidden = showDetailsOverlay && originMessageId == message.id
							InfoCenterCard(
								onClick = {
									originBounds = cardBounds
									originMessageId = message.id
									originPreview = {
										MessagePreview(
											subject = message.subject ?: "(no subject)",
											body = message.content,
											sender = senderName,
											imageUrl = avatarUrl,
											time = message.dateTime,
											unread = message.unread,
											attachments = message.attachments,
											hasAttachments = hasAttachments,
											onShowAttachments = {},
										)
									}
									viewModel.onMessageClicked(message)
								},
								modifier = Modifier
									.fillMaxWidth()
									.onGloballyPositioned { cardBounds = it.boundsInRoot() }
									.graphicsLayer { alpha = if (isOriginHidden) 0f else 1f }
									.animateItem(
										fadeInSpec = tween(ultraDuration(220, speedScale)),
										fadeOutSpec = tween(ultraDuration(160, speedScale)),
										placementSpec = ultraSpring(dampingRatio = 0.80f, baseStiffness = 380f, speedScale = speedScale),
									)
									.then(entranceModifier)
							) {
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
											originBounds = cardBounds
											originMessageId = message.id
											originPreview = {
												MessagePreview(
													subject = message.subject ?: "(no subject)",
													body = message.content,
													sender = senderName,
													imageUrl = avatarUrl,
													time = message.dateTime,
													unread = message.unread,
													attachments = message.attachments,
													hasAttachments = hasAttachments,
													onShowAttachments = {},
												)
											}
											viewModel.onMessageClicked(message)
										}
									},
								)
							}
						}
					}
				}
			}
		}

		val activeDetails = detailsToRender
		if (activeDetails != null && (isDetailsOpen || activeDetailsState != null)) {
			val pClamped = detailsMorphProgress.value.coerceIn(0f, 1f)
			val containerAlpha = if (originBounds != null) 1f else (pClamped / 0.14f).coerceIn(0f, 1f)
			val fallbackWidth = fullWidthPx * 0.92f
			val fallbackHeight = with(density) { 120.dp.toPx() }
			val startLeft = originBounds?.let { it.left - rootOffset.x } ?: ((fullWidthPx - fallbackWidth) * 0.5f)
			val startTop = originBounds?.let { it.top - rootOffset.y } ?: ((fullHeightPx - fallbackHeight) * 0.35f)
			val startWidth = originBounds?.width?.takeIf { it > 0f } ?: fallbackWidth
			val startHeight = originBounds?.height?.takeIf { it > 0f } ?: fallbackHeight

			val morphBounds = computeOHealthMorphBounds(
				startLeft = startLeft,
				startTop = startTop,
				startWidth = startWidth,
				startHeight = startHeight,
				fullWidth = fullWidthPx,
				fullHeight = fullHeightPx,
				rawProgress = detailsMorphProgress.value,
			)
			val cornerDp = oHealthMorphCornerRadius(16.dp, peakCornerDp, pClamped)
			val morphShape = SquircleShape(cornerDp)
			val surfaceColor = lerp(UltraPalette.card(isDark), UltraPalette.canvas(isDark), pClamped)
			val sourceAlpha = (1f - (pClamped / 0.40f)).coerceIn(0f, 1f)
			val previewScaleX = (morphBounds.width / startWidth).coerceIn(0.96f, 1f)
			val previewScaleY = (morphBounds.height / startHeight).coerceIn(0.96f, 1f)
			val contentAlpha = ((pClamped - 0.42f) / 0.42f).coerceIn(0f, 1f)
			val contentZoom = 0.92f + 0.08f * pClamped
			val scrimBaseAlpha = if (isDark) 0.24f else 0.14f

			Box(
				modifier = Modifier
					.fillMaxSize()
					.drawBehind {
						if (pClamped > 0.002f && pClamped < 0.998f) {
							val scrimAlpha = scrimBaseAlpha * (pClamped / 0.75f).coerceIn(0f, 1f)
							if (scrimAlpha > 0.001f) {
								drawRect(Color.Black.copy(alpha = scrimAlpha))
							}
						}
					}
			) {
				Box(
					modifier = Modifier
						.offset { IntOffset(morphBounds.left.roundToInt(), morphBounds.top.roundToInt()) }
						.size(
							width = with(density) { morphBounds.width.toDp() },
							height = with(density) { morphBounds.height.toDp() },
						)
						.graphicsLayer {
							alpha = containerAlpha
							translationX = swayX.value
							translationY = swayY.value
							rotationZ = swayRot.value
							transformOrigin = TransformOrigin(0.5f, 0.55f)
							clip = pClamped < 0.998f || abs(swayX.value) > 0.5f
							shape = morphShape
						}
						.background(surfaceColor)
				) {
					val preview = originPreview
					if (preview != null && sourceAlpha > 0.005f) {
						Box(
							contentAlignment = Alignment.Center,
							modifier = Modifier
								.fillMaxSize()
								.graphicsLayer {
									alpha = sourceAlpha
									scaleX = previewScaleX
									scaleY = previewScaleY
								}
						) {
							Box(
								contentAlignment = Alignment.CenterStart,
								modifier = Modifier.requiredSize(
									width = with(density) { startWidth.toDp() },
									height = with(density) { startHeight.toDp() },
								)
							) {
								preview()
							}
						}
					}

					Box(
						contentAlignment = Alignment.TopCenter,
						modifier = Modifier
							.fillMaxSize()
							.graphicsLayer {
								alpha = contentAlpha
								scaleX = contentZoom
								scaleY = contentZoom
								transformOrigin = TransformOrigin(0.5f, 0.25f)
							}
					) {
						Box(
							modifier = Modifier.requiredSize(width = fullWidthDp, height = fullHeightDp)
						) {
							MessageDetailsCard(
								messageState = activeDetails.detailsState,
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
								modifier = Modifier
									.fillMaxSize()
									.padding(infoPadding)
							)
						}
					}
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
private fun FeaturedMessageCardContent(
	featured: Message?,
	unreadCount: Int,
	isDark: Boolean,
) {
	val speedScale = LocalAnimationSpeedScale.current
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
					val parsedFeatured = remember(raw) { AnnotatedString.fromHtml(raw) }
					Text(
						text = parsedFeatured,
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

@Composable
private fun MessagesAsymmetricHeader(
	featured: Message?,
	unreadCount: Int,
	selectedFolder: MessageFolder,
	isDark: Boolean,
	hiddenMessageId: String? = null,
	onOpenFeatured: (Message, Rect?) -> Unit,
	onSelectFolder: (MessageFolder) -> Unit,
	onOpenCompose: () -> Unit,
	modifier: Modifier = Modifier,
) {
	var featuredBounds by remember { mutableStateOf<Rect?>(null) }
	Row(
		horizontalArrangement = Arrangement.spacedBy(8.dp),
		modifier = modifier
			.fillMaxWidth()
			.height(IntrinsicSize.Min)
	) {
		InfoCenterCard(
			onClick = featured?.let { msg -> { onOpenFeatured(msg, featuredBounds) } },
			modifier = Modifier
				.weight(1.55f)
				.fillMaxHeight()
				.onGloballyPositioned { featuredBounds = it.boundsInRoot() }
				.graphicsLayer { alpha = if (featured != null && hiddenMessageId == featured.id) 0f else 1f }
		) {
			FeaturedMessageCardContent(
				featured = featured,
				unreadCount = unreadCount,
				isDark = isDark,
			)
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
