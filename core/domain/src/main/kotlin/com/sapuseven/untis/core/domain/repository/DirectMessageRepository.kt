package com.sapuseven.untis.core.domain.repository

import com.sapuseven.untis.core.model.messages.DirectMessage
import com.sapuseven.untis.core.model.messages.MessageRecipientOption
import com.sapuseven.untis.core.model.messages.MessagingPermissions
import com.sapuseven.untis.core.model.user.User
import kotlinx.coroutines.flow.Flow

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
	): Result<DirectMessage?>

	suspend fun replyToMessage(
		user: User,
		messageId: Long,
		content: String,
	): Result<DirectMessage?>

	suspend fun deleteMessage(
		user: User,
		messageId: Long,
	): Result<Unit>

	suspend fun getUnreadCount(user: User): Int
}
