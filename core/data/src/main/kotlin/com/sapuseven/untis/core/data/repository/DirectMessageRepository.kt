package com.sapuseven.untis.core.data.repository

import com.sapuseven.untis.core.api.rest.client.MessagesApi
import com.sapuseven.untis.core.api.rest.model.Message
import com.sapuseven.untis.core.api.rest.model.MessagesDraftsResponse
import com.sapuseven.untis.core.api.rest.model.MessagesPermissionsResponse
import com.sapuseven.untis.core.api.rest.model.MessagesResponse
import com.sapuseven.untis.core.api.rest.model.MessagesSentResponse
import com.sapuseven.untis.core.data.mapper.toDomain
import com.sapuseven.untis.core.data.service.MessagesWriteClient
import com.sapuseven.untis.core.data.service.factory.MessagesApiFactory
import com.sapuseven.untis.core.domain.auth.TokenProvider
import com.sapuseven.untis.core.domain.repository.DirectMessageRepository
import com.sapuseven.untis.core.model.messages.DirectMessage
import com.sapuseven.untis.core.model.messages.MessageRecipientOption
import com.sapuseven.untis.core.model.messages.MessagingPermissions
import com.sapuseven.untis.core.model.messages.OutgoingAttachment
import com.sapuseven.untis.core.model.timetable.Attachment
import com.sapuseven.untis.core.model.user.User
import crocodile8.universal_cache.FromCache
import crocodile8.universal_cache.time.TimeProvider
import io.ktor.client.plugins.ClientRequestException
import io.ktor.http.HttpStatusCode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.io.File
import javax.inject.Inject
import javax.inject.Named

class UntisDirectMessageRepository @Inject constructor(
	private val apiFactory: MessagesApiFactory,
	private val writeClient: MessagesWriteClient,
	private val tokenProvider: TokenProvider,
	@Named("cacheDir") cacheDir: File,
	timeProvider: TimeProvider,
) : BaseCachedRepository(cacheDir, timeProvider), DirectMessageRepository {
	private suspend fun <T> withAuthRetry(user: User, block: suspend (MessagesApi) -> T): T {
		return try {
			block(apiFactory.create(user))
		} catch (e: ClientRequestException) {
			if (e.response.status == HttpStatusCode.Unauthorized) {
				tokenProvider.invalidateToken(user.id)
				apiFactory.invalidate(user.id)
				block(apiFactory.create(user))
			} else {
				throw e
			}
		}
	}

	override fun getMessage(user: User, id: Long, forceRefresh: Boolean): Flow<DirectMessage> {
		val restBase = user.school.api.rest.trimEnd('/')
		return cached<Long, Message>(
			segment = "messenger/message",
			fromCache = if (forceRefresh) FromCache.NEVER else strategy,
		) { withAuthRetry(user) { api -> api.getMessage(it).body() } }
			.invoke(id, user.id)
			.map { it.toDomain(restBase) }
	}

	override fun getMessages(user: User, forceRefresh: Boolean): Flow<List<DirectMessage>> {
		val restBase = user.school.api.rest.trimEnd('/')
		return cached<MessagesResponse>(
			segment = "messenger/messages",
			fromCache = if (forceRefresh) FromCache.NEVER else strategy,
		) { withAuthRetry(user) { api -> api.getMessages().body() } }
			.invoke(user.id)
			.map { result ->
				result.incomingMessages?.map { it.toDomain(restBase) } ?: emptyList()
			}
	}

	override fun getMessagesSent(user: User, forceRefresh: Boolean): Flow<List<DirectMessage>> {
		val restBase = user.school.api.rest.trimEnd('/')
		return cached<MessagesSentResponse>(
			segment = "messenger/messagesSent",
			fromCache = if (forceRefresh) FromCache.NEVER else strategy,
		) { withAuthRetry(user) { api -> api.getMessagesSent().body() } }
			.invoke(user.id)
			.map { result ->
				result.sentMessages?.map { it.toDomain(restBase) } ?: emptyList()
			}
	}

	override fun getMessagesDrafts(user: User): Flow<List<DirectMessage>> {
		val restBase = user.school.api.rest.trimEnd('/')
		return cached<MessagesDraftsResponse>("messenger/messagesDrafts") {
			withAuthRetry(user) { api -> api.getMessagesDrafts().body() }
		}
			.invoke(user.id)
			.map { result ->
				result.draftMessages?.map { it.toDomain(restBase) } ?: emptyList()
			}
	}

	override suspend fun getPermissions(user: User): MessagingPermissions {
		val resp = runCatching { withAuthRetry(user) { api -> api.getMessagesPermissions().body() } }.getOrNull()
			?: return MessagingPermissions()
		val canSend = resp.recipientOptions != null &&
			resp.recipientOptions != MessagesPermissionsResponse.RecipientOptions.REPLY
		return MessagingPermissions(
			canSend = canSend,
			canReply = true,
			canDelete = true,
			canForbidReplies = resp.canForbidReplies == true,
			maxFileSizeBytes = resp.maxFileSize?.toLong()?.takeIf { it > 0L },
			maxFileCount = resp.maxFileCount?.toInt()?.takeIf { it > 0 },
		)
	}

	override suspend fun getRecipients(user: User): List<MessageRecipientOption> {
		val tolerant = runCatching { writeClient.fetchRecipients(user) }.getOrDefault(emptyList())
		if (tolerant.isNotEmpty()) return tolerant
		val groups = runCatching { withAuthRetry(user) { api -> api.getMessagesRecipientsStaticPersons().body() } }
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
		attachments: List<OutgoingAttachment>,
	): Result<DirectMessage?> {
		val result = writeClient.sendMessage(
			user = user,
			recipientIds = recipientIds,
			subject = subject,
			content = content,
			allowReplies = allowReplies,
			attachments = attachments,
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
		attachments: List<OutgoingAttachment>,
	): Result<DirectMessage?> {
		val result = writeClient.replyToMessage(
			user = user,
			messageId = messageId,
			content = content,
			attachments = attachments,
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

	override suspend fun downloadAttachment(
		user: User,
		attachment: Attachment,
	): Result<File> = writeClient.downloadAttachment(
		user = user,
		attachment = attachment,
		destinationDir = File(cacheDir, "attachments"),
	)

	override suspend fun getUnreadCount(user: User): Int =
		runCatching { withAuthRetry(user) { api -> api.getMessagesStatus().body() }.unreadMessagesCount?.toInt() ?: 0 }
			.getOrDefault(0)
}
