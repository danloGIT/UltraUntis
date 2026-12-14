package com.sapuseven.untis.feature.infocenter.pages.messages

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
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
import com.sapuseven.untis.core.ui.common.ultraPressScale
import com.sapuseven.untis.core.ui.common.ultraShimmer
import com.sapuseven.untis.core.ui.common.ultraSpring
import com.sapuseven.untis.core.ui.dev.DemoDataMasker
import com.sapuseven.untis.core.ui.dev.LocalDemoMode
import com.sapuseven.untis.feature.infocenter.R
import com.sapuseven.untis.feature.infocenter.pages.InfoCenterCard
import com.sapuseven.untis.feature.infocenter.pages.TabularMetricText
import com.sapuseven.untis.feature.infocenter.pages.isValidDisplayTimestamp
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.toJavaLocalDateTime
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun SharedTransitionScope.MessageDetailsCard(
	messageState: MessageDetailsState?,
	modifier: Modifier = Modifier,
	isSendingReply: Boolean = false,
	replyError: String? = null,
	onSendReply: (messageId: Long, content: String, onSent: () -> Unit) -> Unit = { _, _, _ -> },
	onDelete: (messageId: Long) -> Unit = {},
) {
	val uriHandler = LocalUriHandler.current
	val isDark = LocalIsDarkTheme.current
	val performHaptic = rememberUltraHaptics()
	val speedScale = LocalAnimationSpeedScale.current

	AnimatedContent(
		modifier = modifier.fillMaxSize(),
		targetState = messageState,
		label = "MessageDetails"
	) { targetState ->
		Box(modifier = Modifier.fillMaxSize()) {
			targetState?.let { state ->
				val directMsg = (state as? MessageDetailsState.Success)?.fullDirectMessage
					?: (state.message as? Message.Direct)?.directMessage
				val canReply = directMsg?.isReplyAllowed == true
				val canDelete = directMsg?.allowMessageDeletion == true
				val replyHistory = directMsg?.replyHistory.orEmpty()
				var replyDraft by remember(state.message.id) { mutableStateOf("") }
				var showDeleteConfirmation by remember(state.message.id) { mutableStateOf(false) }

				Surface(
					color = Color.Transparent,
					modifier = Modifier.fillMaxSize()
				) {
					Column(modifier = Modifier.fillMaxSize()) {
						InfoCenterCard(
							modifier = Modifier
								.fillMaxWidth()
								.weight(1f, fill = false)
								.padding(horizontal = 12.dp, vertical = 8.dp)
								.animateContentSize(ultraSpring(dampingRatio = 0.82f, baseStiffness = 380f, speedScale = speedScale))
								.sharedBounds(
									sharedContentState = rememberSharedContentState(key = "${state.message.id}-bounds"),
									animatedVisibilityScope = this@AnimatedContent,
									clipInOverlayDuringTransition = OverlayClip(SquircleShape(16.dp)),
									resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds
								)
						) {
							val isDemoMode = LocalDemoMode.current
							val sender = (state.message as? Message.Direct)?.sender
							val maskedSenderName = sender?.let {
								if (isDemoMode) DemoDataMasker.maskTeacherDisplayName(it.name, it.id)
								else it.name
							}

							MessagePreview(
								subject = state.message.subject ?: "",
								modifier = Modifier.sharedElement(
									sharedContentState = rememberSharedContentState(key = state.message.id),
									animatedVisibilityScope = this@AnimatedContent,
								),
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

							AnimatedVisibility(
								visible = state !is MessageDetailsState.Error,
								modifier = Modifier.weight(1f, fill = false),
							) {
								UltraProgressiveBlurContainer(
									modifier = Modifier.fillMaxWidth(),
									topBlurHeight = 12.dp,
									bottomBlurHeight = 14.dp,
								) {
									// Single LazyColumn prevents nested scrollable-container measurement crashes.
									LazyColumn(
										contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
										verticalArrangement = Arrangement.spacedBy(12.dp),
										modifier = Modifier.fillMaxWidth()
									) {
										item(key = "body") {
											Text(
												modifier = Modifier
													.fillMaxWidth()
													.ultraShimmer(visible = state is MessageDetailsState.Loading, cornerRadius = 8.dp),
												style = MiuixTheme.textStyles.body2.copy(lineHeight = 20.sp),
												color = UltraPalette.textPrimary(isDark),
												text = AnnotatedString.fromHtml((state as? MessageDetailsState.Success)?.fullContent ?: "")
											)
										}

										val attachments = state.message.attachments.orEmpty()
										if (attachments.isNotEmpty()) {
											items(attachments, key = { "att-${it.id}-${it.name}" }) { attachment ->
												Row(
													verticalAlignment = Alignment.CenterVertically,
													modifier = Modifier
														.fillMaxWidth()
														.clip(RoundedCornerShape(10.dp))
														.background(UltraPalette.raised(isDark))
														.clickable { uriHandler.openUri(attachment.url) }
														.padding(horizontal = 12.dp, vertical = 10.dp)
												) {
													Icon(
														painter = painterResource(id = com.sapuseven.untis.core.ui.R.drawable.core_ui_document),
														tint = MiuixTheme.colorScheme.primary,
														contentDescription = null
													)
													Spacer(Modifier.width(10.dp))
													Text(
														style = MiuixTheme.textStyles.body1,
														fontWeight = FontWeight.Medium,
														color = UltraPalette.textPrimary(isDark),
														text = attachment.name
													)
												}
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
													verticalArrangement = Arrangement.spacedBy(4.dp),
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
														.border(0.75.dp, UltraPalette.hairline(isDark), replyShape)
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
													Text(
														text = AnnotatedString.fromHtml(reply.body.orEmpty()),
														fontSize = 13.5.sp,
														lineHeight = 19.sp,
														color = UltraPalette.textSecondary(isDark),
													)
												}
											}
										}
									}
								}
							}

							AnimatedVisibility(
								visible = !replyError.isNullOrBlank(),
								enter = fadeIn(tween(ultraDuration(180, speedScale))) +
									expandVertically(ultraSpring(dampingRatio = 0.84f, baseStiffness = 420f, speedScale = speedScale)),
								exit = fadeOut(tween(ultraDuration(140, speedScale))) +
									shrinkVertically(ultraSpring(dampingRatio = 0.88f, baseStiffness = 460f, speedScale = speedScale)),
							) {
								Text(
									text = replyError.orEmpty(),
									fontSize = 12.5.sp,
									color = MiuixTheme.colorScheme.error,
									modifier = Modifier
										.fillMaxWidth()
										.padding(horizontal = 16.dp, vertical = 4.dp)
								)
							}

							if (directMsg != null && (canReply || canDelete)) {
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
									if (canReply) {
										Row(
											verticalAlignment = Alignment.Bottom,
											horizontalArrangement = Arrangement.spacedBy(8.dp),
											modifier = Modifier.fillMaxWidth()
										) {
											TextField(
												value = replyDraft,
												onValueChange = { replyDraft = it },
												label = stringResource(id = R.string.feature_infocenter_messages_reply_hint),
												useLabelAsPlaceholder = true,
												singleLine = false,
												maxLines = 4,
												cornerRadius = 14.dp,
												modifier = Modifier.weight(1f),
											)
											val sendEnabled = replyDraft.isNotBlank() && !isSendingReply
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
														onSendReply(directMsg.id, replyDraft) { replyDraft = "" }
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

									if (canDelete) {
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
		}
	}
}

@Preview
@Composable
private fun MessageDetailsCardDirectMessageWithAttachmentPreview() {
	SharedTransitionLayout {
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
}
