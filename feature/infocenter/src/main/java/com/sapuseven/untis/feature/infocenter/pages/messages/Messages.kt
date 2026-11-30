package com.sapuseven.untis.feature.infocenter.pages.messages

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sapuseven.untis.core.model.messages.DirectMessage
import com.sapuseven.untis.core.model.messages.MessageOfDay
import com.sapuseven.untis.core.model.timetable.Attachment
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.dev.DeveloperStressCoordinator
import com.sapuseven.untis.core.ui.dev.StressTestTarget
import com.sapuseven.untis.core.ui.dialogs.AttachmentsDialog
import com.sapuseven.untis.feature.infocenter.InfoCenterViewModel
import com.sapuseven.untis.feature.infocenter.LocalInfoCenterContentPadding
import com.sapuseven.untis.feature.infocenter.LocalInfoCenterScrollBehavior
import com.sapuseven.untis.feature.infocenter.R
import com.sapuseven.untis.feature.infocenter.pages.CardLoading
import com.sapuseven.untis.feature.infocenter.pages.InfoCenterCard
import com.sapuseven.untis.feature.infocenter.pages.InfoCenterError
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import kotlinx.coroutines.delay
import kotlinx.datetime.LocalDateTime
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun InfoCenterMessages(viewModel: InfoCenterViewModel = hiltViewModel()) {
	val uiState by viewModel.messagesState.collectAsStateWithLifecycle()
	var attachmentsDialog by remember { mutableStateOf<List<Attachment>?>(null) }
	val infoPadding = LocalInfoCenterContentPadding.current
	val scrollBehavior = LocalInfoCenterScrollBehavior.current
	val scrollModifier = scrollBehavior?.let { Modifier.nestedScroll(it.nestedScrollConnection) } ?: Modifier
	val devState by DeveloperStressCoordinator.state.collectAsStateWithLifecycle()
	val messageListState = rememberLazyListState()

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
				messageListState.animateScrollBy(
					value = 3400f,
					animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
				)
				step++
				DeveloperStressCoordinator.updateProgress(step.toFloat() / totalSteps.toFloat())
				delay(40L)

				if (DeveloperStressCoordinator.state.value.activeTest != StressTestTarget.INFOCENTER) {
					return@LaunchedEffect
				}
				messageListState.animateScrollBy(
					value = -3400f,
					animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
				)
				step++
				DeveloperStressCoordinator.updateProgress(step.toFloat() / totalSteps.toFloat())
				delay(40L)
			}
			DeveloperStressCoordinator.finishStressTest()
		} finally {
			runCatching { messageListState.animateScrollToItem(0) }
		}
	}

	SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
		AnimatedContent(
			targetState = uiState,
			label = "InfoCenter Messages Content",
			transitionSpec = { fadeIn() togetherWith fadeOut() }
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

					LazyColumn(
						state = messageListState,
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
						items(state.errors) {
							InfoCenterError(it)
						}

						if (displayMessages.isEmpty()) {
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
							items(displayMessages) { message ->
								InfoCenterCard(
									onClick = { viewModel.onMessageClicked(message) },
									modifier = Modifier
										.fillMaxWidth()
										.sharedBounds(
											sharedContentState = rememberSharedContentState(key = "${message.id}-bounds"),
											animatedVisibilityScope = this@AnimatedContent,
											clipInOverlayDuringTransition = OverlayClip(SquircleShape(16.dp)),
											resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds
										)
								) {
									MessagePreview(
										subject = message.subject ?: "(no subject)",
										body = message.content,
										time = message.dateTime,
										unread = message.unread,
										attachments = message.attachments,
									) { attachmentsDialog = message.attachments }
								}
							}
						}
					}
				}

				is MessagesUiState.Details -> {
					MessageDetailsCard(
						messageState = state.detailsState,
						canReply = false,
						canDelete = false,
						onReply = { viewModel.onMessageReply() },
						onDelete = { viewModel.onMessageDelete() },
						modifier = Modifier.padding(infoPadding)
					)
				}
			}
		}
	}

	attachmentsDialog?.let { attachments ->
		AttachmentsDialog(attachments = attachments, onDismiss = { attachmentsDialog = null })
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
	) : MessagesUiState

	data class Details(
		val detailsState: MessageDetailsState,
	) : MessagesUiState
}

sealed interface MessageDetailsState {
	val message: Message

	data class Loading(override val message: Message) : MessageDetailsState
	data class Success(override val message: Message, val fullContent: String?) : MessageDetailsState
	data class Error(override val message: Message, val error: String) : MessageDetailsState
}
