package com.sapuseven.untis.core.data.edupage

import com.sapuseven.untis.core.domain.repository.DirectMessageRepository
import com.sapuseven.untis.core.model.messages.DirectMessage
import com.sapuseven.untis.core.model.messages.MessageParticipant
import com.sapuseven.untis.core.model.messages.MessageRecipientOption
import com.sapuseven.untis.core.model.messages.MessagingPermissions
import com.sapuseven.untis.core.model.messages.OutgoingAttachment
import com.sapuseven.untis.core.model.timetable.Attachment
import com.sapuseven.untis.core.model.user.User
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.datetime.Clock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.todayIn
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EdupageDirectMessageRepository @Inject constructor(
	private val edupageClient: EdupageClient,
	private val json: Json,
) : DirectMessageRepository {
	private val messageTypes = setOf("sprava", "chat")
	private val cachedByUser = ConcurrentHashMap<Long, List<DirectMessage>>()

	override fun getMessage(user: User, id: Long, forceRefresh: Boolean): Flow<DirectMessage> = flow {
		val all = loadAllMessages(user, forceRefresh)
		val found = all.firstOrNull { it.id == id }
			?: throw NoSuchElementException("EduPage message #$id not found")
		emit(found)
	}.flowOn(Dispatchers.IO)

	override fun getMessages(user: User, forceRefresh: Boolean): Flow<List<DirectMessage>> = flow {
		val session = edupageClient.ensureSession(user)
		val all = loadAllMessages(user, forceRefresh)
		val inbox = all.filter { msg ->
			val senderName = msg.sender?.name
			senderName == null || !senderName.equals(session.displayName, ignoreCase = true)
		}
		emit(inbox)
	}.flowOn(Dispatchers.IO)

	override fun getMessagesSent(user: User, forceRefresh: Boolean): Flow<List<DirectMessage>> = flow {
		val session = edupageClient.ensureSession(user)
		val all = loadAllMessages(user, forceRefresh)
		val sent = all.filter { msg ->
			msg.sender?.name?.equals(session.displayName, ignoreCase = true) == true
		}
		emit(sent)
	}.flowOn(Dispatchers.IO)

	override fun getMessagesDrafts(user: User): Flow<List<DirectMessage>> = flow {
		emit(emptyList())
	}

	override suspend fun getPermissions(user: User): MessagingPermissions =
		MessagingPermissions(
			canSend = true,
			canReply = true,
			canDelete = false,
			canForbidReplies = false,
		)

	override suspend fun getRecipients(user: User): List<MessageRecipientOption> {
		val session = edupageClient.ensureSession(user)
		val seen = HashSet<Long>()
		return buildList {
			fun collectGroup(groupName: String, roleLabel: String) {
				val obj = session.dbi[groupName] as? JsonObject ?: return
				obj.entries.forEach { (idStr, value) ->
					val id = idStr.toLongOrNull() ?: return@forEach
					if (!seen.add(id)) return@forEach
					val entry = value as? JsonObject ?: return@forEach
					val first = entry["firstname"]?.jsonPrimitive?.contentOrNull.orEmpty()
					val last = entry["lastname"]?.jsonPrimitive?.contentOrNull.orEmpty()
					val name = "$first $last".trim().ifBlank { return@forEach }
					add(
						MessageRecipientOption(
							id = id,
							displayName = name,
							type = roleLabel,
							subtitle = roleLabel,
						)
					)
				}
			}
			collectGroup("teachers", "Teacher")
			collectGroup("students", "Student")
		}.sortedBy { it.displayName.lowercase() }
	}

	override suspend fun sendMessage(
		user: User,
		recipientIds: List<Long>,
		subject: String,
		content: String,
		allowReplies: Boolean,
		attachments: List<OutgoingAttachment>,
	): Result<DirectMessage?> = runCatching {
		val bodyText = buildString {
			if (subject.isNotBlank()) {
				append(subject.trim())
				append("\n\n")
			}
			append(content.trim())
		}
		val newId = edupageClient.sendTimelineMessage(user, recipientIds, bodyText)
		cachedByUser.remove(user.id)
		DirectMessage(
			id = newId,
			timestamp = null,
			subject = subject.ifBlank { null },
			body = bodyText,
			unread = false,
			sender = null,
			recipients = emptyList(),
			isReplyAllowed = true,
		)
	}

	override suspend fun replyToMessage(
		user: User,
		messageId: Long,
		content: String,
		attachments: List<OutgoingAttachment>,
	): Result<DirectMessage?> = runCatching {
		val existing = cachedByUser[user.id]?.firstOrNull { it.id == messageId }
		val senderId = existing?.sender?.id
		val recipientIds = if (senderId != null && senderId > 0L) listOf(senderId) else emptyList()
		val replyBody = existing?.subject?.let { "Re: $it\n\n$content" } ?: content
		val newId = edupageClient.sendTimelineMessage(user, recipientIds, replyBody)
		cachedByUser.remove(user.id)
		DirectMessage(
			id = newId,
			timestamp = null,
			subject = existing?.subject,
			body = replyBody,
			unread = false,
			sender = null,
			recipients = emptyList(),
			isReplyAllowed = true,
		)
	}

	override suspend fun deleteMessage(user: User, messageId: Long): Result<Unit> =
		Result.failure(UnsupportedOperationException("Deleting EduPage timeline messages is not supported"))

	override suspend fun downloadAttachment(user: User, attachment: Attachment): Result<File> =
		Result.failure(UnsupportedOperationException("Direct attachment download not supported for EduPage"))

	override suspend fun getUnreadCount(user: User): Int =
		runCatching { loadAllMessages(user, forceRefresh = false).count { it.unread } }.getOrDefault(0)

	private suspend fun loadAllMessages(user: User, forceRefresh: Boolean): List<DirectMessage> {
		if (!forceRefresh) {
			cachedByUser[user.id]?.let { return it }
		}
		val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
		val session = edupageClient.ensureSession(user)
		val (items, _) = edupageClient.fetchTimeline(user, today.minus(DatePeriod(days = 45)))

		val parsed = items.mapNotNull { obj ->
			val typ = obj["typ"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
			if (typ !in messageTypes) return@mapNotNull null
			val id = obj["timelineid"]?.jsonPrimitive?.contentOrNull?.toLongOrNull() ?: return@mapNotNull null
			val dataObj = parseDataObject(obj)
			val messageContent = dataObj?.get("messageContent")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
			val rawText = messageContent
				?: obj["text"]?.jsonPrimitive?.contentOrNull
				?: dataObj?.get("nazov")?.jsonPrimitive?.contentOrNull
				?: ""
			val senderName = obj["vlastnik_meno"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
				?: "EduPage"
			val recipientName = obj["user_meno"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
			val senderId = lookupPersonIdByName(session.dbi, senderName) ?: 0L
			val ts = obj["timestamp"]?.jsonPrimitive?.contentOrNull?.let { raw ->
				runCatching { LocalDateTime.parse(raw.trim().replace(" ", "T")) }.getOrNull()
			}
			val firstLine = rawText.lineSequence().firstOrNull { it.isNotBlank() }?.take(68)
			DirectMessage(
				id = id,
				timestamp = ts,
				subject = firstLine ?: senderName,
				body = rawText,
				attachments = emptyList(),
				hasAttachments = false,
				unread = obj["reakcia_na"]?.jsonPrimitive?.contentOrNull.isNullOrBlank() &&
					!senderName.equals(session.displayName, ignoreCase = true),
				sender = MessageParticipant.User(id = senderId, name = senderName, avatarUrl = null),
				recipients = recipientName?.let {
					listOf(MessageParticipant.User(id = session.numericUserId, name = it, avatarUrl = null))
				} ?: emptyList(),
				isReplyAllowed = senderId > 0L,
				allowMessageDeletion = false,
			)
		}.sortedByDescending { it.timestamp?.toString() ?: "" }

		cachedByUser[user.id] = parsed
		return parsed
	}

	private fun parseDataObject(obj: JsonObject): JsonObject? {
		val raw = obj["data"] ?: return null
		if (raw is JsonObject) return raw
		val str = raw.jsonPrimitive.contentOrNull ?: return null
		return runCatching { json.parseToJsonElement(str) as? JsonObject }.getOrNull()
	}

	private fun lookupPersonIdByName(dbi: JsonObject, fullName: String): Long? {
		for (groupName in listOf("teachers", "students", "parents")) {
			val group = dbi[groupName] as? JsonObject ?: continue
			for ((idStr, value) in group.entries) {
				val obj = value as? JsonObject ?: continue
				val name = "${obj["firstname"]?.jsonPrimitive?.contentOrNull.orEmpty()} ${obj["lastname"]?.jsonPrimitive?.contentOrNull.orEmpty()}".trim()
				if (name.isNotEmpty() && fullName.contains(name, ignoreCase = true)) {
					return idStr.toLongOrNull()
				}
			}
		}
		return null
	}
}
