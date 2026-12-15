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
	val hasAttachments: Boolean = false,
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
	val maxFileSizeBytes: Long? = null,
	val maxFileCount: Int? = null,
)

data class OutgoingAttachment(
	val fileName: String,
	val mimeType: String,
	val bytes: ByteArray,
) {
	val sizeBytes: Int get() = bytes.size

	override fun equals(other: Any?): Boolean {
		if (this === other) return true
		if (other !is OutgoingAttachment) return false
		return fileName == other.fileName &&
			mimeType == other.mimeType &&
			bytes.contentEquals(other.bytes)
	}

	override fun hashCode(): Int {
		var result = fileName.hashCode()
		result = 31 * result + mimeType.hashCode()
		result = 31 * result + bytes.contentHashCode()
		return result
	}
}
