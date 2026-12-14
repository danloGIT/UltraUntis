package com.sapuseven.untis.core.model.messages

import com.sapuseven.untis.core.model.timetable.Attachment
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.Serializable

@Serializable
data class DirectMessage(
	val id: Long,
	val timestamp: LocalDateTime?,
	val subject: String?,
	val body: String?,
	val attachments: List<Attachment> = emptyList(),
	val unread: Boolean,
	val sender: MessageParticipant?,
	val recipients: List<MessageParticipant>?,
	val isReplyAllowed: Boolean = false,
	val allowMessageDeletion: Boolean = false,
	val replyHistory: List<DirectMessage> = emptyList(),
)

@Serializable
data class MessageRecipientOption(
	val id: Long,
	val displayName: String,
	val type: String = "PERSON",
	val subtitle: String? = null,
	val avatarUrl: String? = null,
)

@Serializable
data class MessagingPermissions(
	val canSend: Boolean = false,
	val canReply: Boolean = true,
	val canDelete: Boolean = false,
	val canForbidReplies: Boolean = false,
)
