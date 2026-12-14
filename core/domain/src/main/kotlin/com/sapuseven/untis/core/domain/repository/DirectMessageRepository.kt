package com.sapuseven.untis.core.domain.repository

import com.sapuseven.untis.core.model.messages.DirectMessage
import com.sapuseven.untis.core.model.messages.MessageRecipientOption
import com.sapuseven.untis.core.model.messages.MessagingPermissions
import com.sapuseven.untis.core.model.messages.OutgoingAttachment
import com.sapuseven.untis.core.model.timetable.Attachment
import com.sapuseven.untis.core.model.user.User
import kotlinx.coroutines.flow.Flow
import java.io.File

interface DirectMessageRepository {
	fun getMessage(user: User, id: Long, forceRefresh: Boolean = false): Flow<DirectMessage>

	fun getMessages(user: User, forceRefresh: Boolean = false): Flow<List<DirectMessage>>

	fun getMessagesSent(user: User, forceRefresh: Boolean = false): Flow<List<DirectMessage>>

	fun getMessagesDrafts(user: User): Flow<List<DirectMessage>>

	suspend fun getPermissions(user: User): MessagingPermissions

	suspend fun getRecipients(user: User): List<MessageRecipientOption>

	suspend fun sendMessage(
		user: User,
		recipientIds: List<Long>,
		subject: String,
		content: String,
		allowReplies: Boolean = true,
		attachments: List<OutgoingAttachment> = emptyList(),
	): Result<DirectMessage?>

	suspend fun replyToMessage(
		user: User,
		messageId: Long,
		content: String,
		attachments: List<OutgoingAttachment> = emptyList(),
	): Result<DirectMessage?>

	suspend fun deleteMessage(
		user: User,
		messageId: Long,
	): Result<Unit>

	suspend fun downloadAttachment(
		user: User,
		attachment: Attachment,
	): Result<File>

	suspend fun getUnreadCount(user: User): Int
}
