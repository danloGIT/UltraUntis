package com.sapuseven.untis.core.data.mapper

import com.sapuseven.untis.core.api.rest.model.Message
import com.sapuseven.untis.core.api.rest.model.MessageAttachment
import com.sapuseven.untis.core.api.rest.model.MessageAttachmentType
import com.sapuseven.untis.core.api.rest.model.Recipient
import com.sapuseven.untis.core.api.rest.model.Sender
import com.sapuseven.untis.core.model.timetable.Attachment
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import java.net.URI
import com.sapuseven.untis.core.model.messages.DirectMessage as DomainDirectMessage
import com.sapuseven.untis.core.model.messages.MessageParticipant as DomainMessageParticipant

private fun LocalDateTime?.validTimestampOrNull(): LocalDateTime? {
	if (this == null) return null
	if (year < 2000) return null
	return if (toInstant(TimeZone.currentSystemDefault()).toEpochMilliseconds() > 0L) this else null
}

internal fun Message.toDomain(restBaseUrl: String? = null): DomainDirectMessage {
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

	val mappedAttachments = buildList {
		val seenKeys = HashSet<String>()
		val allRaw = buildList {
			attachments?.let(::addAll)
			storageAttachments?.let(::addAll)
			blobAttachment?.let(::add)
		}
		allRaw.forEach { raw ->
			val mapped = raw.toDomain(messageId = id, restBaseUrl = restBaseUrl) ?: return@forEach
			val dedupKey = mapped.storageId?.takeIf { it.isNotBlank() }
				?: mapped.url.takeIf { it.isNotBlank() }
				?: mapped.name
			if (seenKeys.add(dedupKey)) {
				add(mapped)
			}
		}
	}

	return DomainDirectMessage(
		id = id,
		timestamp = sentDateTime.validTimestampOrNull(),
		subject = subject,
		body = content ?: contentPreview,
		attachments = mappedAttachments,
		hasAttachments = (hasAttachments == true) || mappedAttachments.isNotEmpty(),
		unread = isMessageRead == false,
		sender = sender?.toDomain(),
		recipients = mappedRecipients,
		isReplyAllowed = isReplyAllowed == true || (isReplyAllowed == null && @Suppress("DEPRECATION") isReplyForbidden == false),
		allowMessageDeletion = allowMessageDeletion == true,
		replyHistory = replyHistory?.map { it.toDomain(restBaseUrl) } ?: emptyList(),
	)
}

private fun MessageAttachment.toDomain(
	messageId: Long,
	restBaseUrl: String?,
): Attachment? {
	val cleanStorageId = id?.takeIf { it.isNotBlank() }
	val resolvedType = attachmentType?.value
	val displayName = fileName?.takeIf { it.isNotBlank() }
		?: name?.takeIf { it.isNotBlank() }
		?: cleanStorageId
		?: if (attachmentType == MessageAttachmentType.BLOB_ATTACHMENT) "attachment" else return null

	val normalizedBase = restBaseUrl?.trimEnd('/')?.takeIf { it.isNotBlank() }
	val rawUrl = downloadUrl?.trim()?.takeIf { it.isNotEmpty() }
	val resolvedUrl = when {
		rawUrl != null -> resolveAttachmentUrl(rawUrl, normalizedBase)
		normalizedBase != null && attachmentType == MessageAttachmentType.BLOB_ATTACHMENT ->
			"$normalizedBase/view/v1/messages/$messageId/attachment/blob"
		normalizedBase != null && cleanStorageId != null ->
			"$normalizedBase/view/v1/messages/$messageId/attachment/$cleanStorageId"
		else -> ""
	}

	if (resolvedUrl.isBlank() && cleanStorageId == null && attachmentType != MessageAttachmentType.BLOB_ATTACHMENT) {
		return null
	}

	val requiresAuth = attachmentType != MessageAttachmentType.ONE_DRIVE &&
		(resolvedUrl.isBlank() || normalizedBase == null || isSameOriginOrRelative(resolvedUrl, normalizedBase))

	val stableId = cleanStorageId?.toLongOrNull()
		?: cleanStorageId?.hashCode()?.toLong()
		?: "${displayName}_${resolvedUrl}".hashCode().toLong()

	return Attachment(
		id = stableId,
		name = displayName,
		url = resolvedUrl,
		storageId = cleanStorageId,
		attachmentType = resolvedType,
		messageId = messageId,
		requiresAuth = requiresAuth,
	)
}

private fun resolveAttachmentUrl(rawUrl: String, normalizedRestBase: String?): String {
	if (rawUrl.startsWith("http://", ignoreCase = true) || rawUrl.startsWith("https://", ignoreCase = true)) {
		return rawUrl
	}
	if (normalizedRestBase == null) return rawUrl
	return if (rawUrl.startsWith("/")) {
		val origin = runCatching {
			val uri = URI(normalizedRestBase)
			val portPart = if (uri.port != -1) ":${uri.port}" else ""
			"${uri.scheme}://${uri.host}$portPart"
		}.getOrNull()
		if (origin != null) "$origin$rawUrl" else "$normalizedRestBase$rawUrl"
	} else {
		"$normalizedRestBase/${rawUrl.trimStart('/')}"
	}
}

private fun isSameOriginOrRelative(url: String, normalizedRestBase: String): Boolean {
	if (!url.startsWith("http://", ignoreCase = true) && !url.startsWith("https://", ignoreCase = true)) {
		return true
	}
	val urlHost = runCatching { URI(url).host?.lowercase() }.getOrNull()
	val baseHost = runCatching { URI(normalizedRestBase).host?.lowercase() }.getOrNull()
	return urlHost != null && urlHost == baseHost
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
