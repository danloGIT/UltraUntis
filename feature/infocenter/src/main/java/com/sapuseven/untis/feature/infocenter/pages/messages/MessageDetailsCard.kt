package com.sapuseven.untis.feature.infocenter.pages.messages

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.sapuseven.untis.core.model.messages.DirectMessage
import com.sapuseven.untis.core.model.messages.MessageParticipant
import com.sapuseven.untis.core.model.timetable.Attachment
import com.sapuseven.untis.core.ui.common.MessageBubble
import com.sapuseven.untis.core.ui.common.MessageBubbleDefaults
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.ultraShimmer
import com.sapuseven.untis.core.ui.dev.DemoDataMasker
import com.sapuseven.untis.core.ui.dev.LocalDemoMode
import com.sapuseven.untis.feature.infocenter.R
import com.sapuseven.untis.feature.infocenter.pages.InfoCenterCard
import kotlinx.datetime.LocalDateTime
import top.yukonga.miuix.kmp.basic.Button
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun SharedTransitionScope.MessageDetailsCard(
	messageState: MessageDetailsState?,
	modifier: Modifier = Modifier,
	canReply: Boolean = false,
	canDelete: Boolean = false,
	onReply: () -> Unit,
	onDelete: () -> Unit,
) {
	val uriHandler = LocalUriHandler.current

	AnimatedContent(
		modifier = modifier.fillMaxSize(),
		targetState = messageState,
		label = "MessageDetails"
	) { targetState ->
		Box(modifier = Modifier.fillMaxSize()) {
			targetState?.let {
				Surface(
					color = Color.Transparent,
					modifier = Modifier.fillMaxSize()
				) {
					Column {
						InfoCenterCard(
							modifier = Modifier
								.fillMaxWidth()
								.padding(horizontal = 12.dp, vertical = 8.dp)
								.sharedBounds(
									sharedContentState = rememberSharedContentState(key = "${targetState.message.id}-bounds"),
									animatedVisibilityScope = this@AnimatedContent,
									clipInOverlayDuringTransition = OverlayClip(SquircleShape(16.dp)),
									resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds
								)
						) {
							Column {
								val isDemoMode = LocalDemoMode.current
								val sender = (targetState.message as? Message.Direct)?.sender
								val maskedSenderName = sender?.let {
									if (isDemoMode) DemoDataMasker.maskTeacherDisplayName(it.name, it.id)
									else it.name
								}
								MessagePreview(
									subject = targetState.message.subject ?: "",
									modifier = Modifier.sharedElement(
										sharedContentState = rememberSharedContentState(key = targetState.message.id),
										animatedVisibilityScope = this@AnimatedContent,
									),
									sender = maskedSenderName,
									imageUrl = if (isDemoMode) null else sender?.avatarUrl,
									time = targetState.message.dateTime,
									unread = targetState.message.unread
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
									messageText = R.string.feature_infocenter_messages_details_error.takeIf { targetState is MessageDetailsState.Error },
									messageTextRaw = (targetState as? MessageDetailsState.Error)?.error
								)

								AnimatedVisibility(targetState !is MessageDetailsState.Error) {
									Column {
										Text(
											modifier = Modifier
												.fillMaxWidth()
												.padding(horizontal = 16.dp, vertical = 4.dp)
												.verticalScroll(rememberScrollState())
												.ultraShimmer(visible = targetState is MessageDetailsState.Loading, cornerRadius = 8.dp),
											style = MiuixTheme.textStyles.body2,
											color = MiuixTheme.colorScheme.onSurface,
											text = AnnotatedString.fromHtml((targetState as? MessageDetailsState.Success)?.fullContent ?: "")
										)
										Spacer(modifier = Modifier.height(12.dp))

										LazyColumn(modifier = Modifier.fillMaxWidth()) {
											items(messageState?.message?.attachments ?: emptyList()) {
												Row(
													verticalAlignment = Alignment.CenterVertically,
													modifier = Modifier
														.fillMaxWidth()
														.clip(RoundedCornerShape(10.dp))
														.clickable { uriHandler.openUri(it.url) }
														.padding(horizontal = 16.dp, vertical = 12.dp)
												) {
													Icon(
														painter = painterResource(id = com.sapuseven.untis.core.ui.R.drawable.core_ui_document),
														tint = MiuixTheme.colorScheme.primary,
														contentDescription = null
													)
													Spacer(Modifier.width(12.dp))
													Text(
														style = MiuixTheme.textStyles.body1,
														fontWeight = FontWeight.Medium,
														color = MiuixTheme.colorScheme.onSurface,
														text = it.name
													)
												}
											}
										}
									}
								}

								if (canReply || canDelete) {
									Row(
										modifier = Modifier
											.fillMaxWidth()
											.padding(horizontal = 16.dp, vertical = 12.dp),
										horizontalArrangement = Arrangement.spacedBy(12.dp)
									) {
										if (canReply) {
											Button(
												modifier = Modifier.weight(1f),
												onClick = { onReply() }
											) {
												Text(text = "Reply")
											}
										}
										if (canDelete) {
											var showDeleteConfirmation by remember { mutableStateOf(false) }

											Button(
												modifier = Modifier.weight(1f),
												colors = if (showDeleteConfirmation) {
													ButtonDefaults.buttonColors(
														color = MiuixTheme.colorScheme.error,
														contentColor = MiuixTheme.colorScheme.onError,
													)
												} else {
													ButtonDefaults.buttonColors()
												},
												onClick = {
													if (showDeleteConfirmation) onDelete()
													else showDeleteConfirmation = true
												}
											) {
												Text(text = if (showDeleteConfirmation) "Confirm" else "Delete")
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
					)
				),
				fullContent = "This is the full content of the message.<br>It can be quite long and include multiple paragraphs, attachments, and other information.",
			),
			canReply = false,
			canDelete = false,
			onReply = {},
			onDelete = {}
		)
	}
}
