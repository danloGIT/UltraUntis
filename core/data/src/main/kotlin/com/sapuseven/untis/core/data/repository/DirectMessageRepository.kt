package com.sapuseven.untis.core.data.repository

import com.sapuseven.untis.core.api.rest.model.Message
import com.sapuseven.untis.core.api.rest.model.MessagesDraftsResponse
import com.sapuseven.untis.core.api.rest.model.MessagesPermissionsResponse
import com.sapuseven.untis.core.api.rest.model.MessagesResponse
import com.sapuseven.untis.core.api.rest.model.MessagesSentResponse
import com.sapuseven.untis.core.data.mapper.toDomain
import com.sapuseven.untis.core.data.service.MessagesWriteClient
import com.sapuseven.untis.core.data.service.factory.MessagesApiFactory
import com.sapuseven.untis.core.domain.repository.DirectMessageRepository
import com.sapuseven.untis.core.model.messages.DirectMessage
import com.sapuseven.untis.core.model.messages.MessageRecipientOption
import com.sapuseven.untis.core.model.messages.MessagingPermissions
import com.sapuseven.untis.core.model.user.User
import crocodile8.universal_cache.FromCache
import crocodile8.universal_cache.time.TimeProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File
import javax.inject.Inject
import javax.inject.Named

class UntisDirectMessageRepository @Inject constructor(
	private val apiFactory: MessagesApiFactory,
	private val writeClient: MessagesWriteClient,
	@Named("cacheDir") cacheDir: File,
	timeProvider: TimeProvider,
) : BaseCachedRepository(cacheDir, timeProvider), DirectMessageRepository {
	override fun getMessage(user: User, id: Long, forceRefresh: Boolean): Flow<DirectMessage> =
		cached<Long, Message>(
			segment = "messenger/message",
			fromCache = if (forceRefresh) FromCache.NEVER else strategy,
		) { apiFactory.create(user).getMessage(it).body() }
			.invoke(id, user.id)
			.map(Message::toDomain)

	override fun getMessages(user: User, forceRefresh: Boolean): Flow<List<DirectMessage>> =
		cached<MessagesResponse>(
			segment = "messenger/messages",
			fromCache = if (forceRefresh) FromCache.NEVER else strategy,
		) { apiFactory.create(user).getMessages().body() }
			.invoke(user.id)
			.map { result ->
				result.incomingMessages?.map { it.toDomain() } ?: emptyList()
			}

	override fun getMessagesSent(user: User, forceRefresh: Boolean): Flow<List<DirectMessage>> =
		cached<MessagesSentResponse>(
			segment = "messenger/messagesSent",
			fromCache = if (forceRefresh) FromCache.NEVER else strategy,
		) { apiFactory.create(user).getMessagesSent().body() }
			.invoke(user.id)
			.map { result ->
				result.sentMessages?.map { it.toDomain() } ?: emptyList()
			}

	override fun getMessagesDrafts(user: User): Flow<List<DirectMessage>> =
		cached<MessagesDraftsResponse>("messenger/messagesDrafts") { apiFactory.create(user).getMessagesDrafts().body() }
			.invoke(user.id)
			.map { result ->
				result.draftMessages?.map { it.toDomain() } ?: emptyList()
			}

	override suspend fun getPermissions(user: User): MessagingPermissions {
		val resp = runCatching { apiFactory.create(user).getMessagesPermissions().body() }.getOrNull()
			?: return MessagingPermissions()
		val canSend = resp.recipientOptions != null &&
			resp.recipientOptions != MessagesPermissionsResponse.RecipientOptions.REPLY
		return MessagingPermissions(
			canSend = canSend,
			canReply = true,
			canDelete = true,
			canForbidReplies = resp.canForbidReplies == true,
		)
	}

	override suspend fun getRecipients(user: User): List<MessageRecipientOption> {
		val groups = runCatching { apiFactory.create(user).getMessagesRecipientsStaticPersons().body() }
			.getOrDefault(emptyList())
		val seenIds = HashSet<Long>()
		return buildList {
			groups.forEach { group ->
				group.persons.orEmpty().forEach { recipient ->
					val recipientId = recipient.userId ?: recipient.personId ?: recipient.id ?: return@forEach
					if (!seenIds.add(recipientId)) return@forEach
					val displayName = recipient.displayName?.takeIf { it.isNotBlank() } ?: return@forEach
					add(
						MessageRecipientOption(
							id = recipientId,
							displayName = displayName,
							type = group.type?.value ?: recipient.role?.value ?: "PERSON",
							subtitle = recipient.subtitle?.takeIf { it.isNotBlank() }
								?: recipient.className?.takeIf { it.isNotBlank() },
							avatarUrl = recipient.imageUrl,
						)
					)
				}
			}
		}.sortedBy { it.displayName.lowercase() }
	}

	override suspend fun sendMessage(
		user: User,
		recipientIds: List<Long>,
		subject: String,
		content: String,
		allowReplies: Boolean,
	): Result<DirectMessage?> {
		val result = writeClient.sendMessage(
			user = user,
			recipientIds = recipientIds,
			subject = subject,
			content = content,
			allowReplies = allowReplies,
		)
		if (result.isSuccess) {
			invalidateSegment("messenger/messagesSent")
			invalidateSegment("messenger/messages")
		}
		return result
	}

	override suspend fun replyToMessage(
		user: User,
		messageId: Long,
		content: String,
	): Result<DirectMessage?> {
		val result = writeClient.replyToMessage(
			user = user,
			messageId = messageId,
			content = content,
		)
		if (result.isSuccess) {
			invalidateSegment("messenger/message")
			invalidateSegment("messenger/messages")
			invalidateSegment("messenger/messagesSent")
		}
		return result
	}

	override suspend fun deleteMessage(
		user: User,
		messageId: Long,
	): Result<Unit> {
		val result = writeClient.deleteMessage(user, messageId)
		if (result.isSuccess) {
			invalidateSegment("messenger/message")
			invalidateSegment("messenger/messages")
			invalidateSegment("messenger/messagesSent")
		}
		return result
	}

	override suspend fun getUnreadCount(user: User): Int =
		runCatching { apiFactory.create(user).getMessagesStatus().body().unreadMessagesCount?.toInt() ?: 0 }
			.getOrDefault(0)
}
