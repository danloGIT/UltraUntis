package com.sapuseven.untis.core.data.mapper

import com.sapuseven.untis.core.api.rest.model.Message
import com.sapuseven.untis.core.api.rest.model.Recipient
import com.sapuseven.untis.core.api.rest.model.Sender
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import com.sapuseven.untis.core.model.messages.DirectMessage as DomainDirectMessage
import com.sapuseven.untis.core.model.messages.MessageParticipant as DomainMessageParticipant

private fun LocalDateTime?.validTimestampOrNull(): LocalDateTime? {
	if (this == null) return null
	if (year < 2000) return null
	return if (toInstant(TimeZone.currentSystemDefault()).toEpochMilliseconds() > 0L) this else null
}

internal fun Message.toDomain(): DomainDirectMessage {
	val mappedRecipients = buildList {
		recipients?.forEach { add(it.toDomain()) }
		recipientPersons?.forEach { person ->
			val mapped = person.toDomain()
			if (none { it.id == mapped.id && it.name == mapped.name }) add(mapped)
		}
		recipientGroups?.forEach { group ->
			val mapped = group.toDomain()
			if (none { it.id == mapped.id && it.name == mapped.name }) add(mapped)
		}
	}
	return DomainDirectMessage(
		id = id,
		timestamp = sentDateTime.validTimestampOrNull(),
		subject = subject,
		body = content ?: contentPreview,
		attachments = emptyList(), // TODO attachments?.map { it.toDomain() } ?: emptyList()
		unread = isMessageRead == false,
		sender = sender?.toDomain(),
		recipients = mappedRecipients,
		isReplyAllowed = isReplyAllowed == true || (isReplyAllowed == null && @Suppress("DEPRECATION") isReplyForbidden == false),
		allowMessageDeletion = allowMessageDeletion == true,
		replyHistory = replyHistory?.map { it.toDomain() } ?: emptyList(),
	)
}

internal fun Sender.toDomain() = DomainMessageParticipant.User(
	id = userId ?: -1,
	name = displayName,
	avatarUrl = imageUrl,
)

internal fun Recipient.toDomain() = when (type) {
	Recipient.Type.GROUP -> DomainMessageParticipant.Group(
		id = groupId ?: -1,
		name = displayName,
		avatarUrl = imageUrl,
	)
	else -> DomainMessageParticipant.User(
		id = userId ?: -1,
		name = displayName,
		avatarUrl = imageUrl,
	)
}
