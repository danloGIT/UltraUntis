package com.sapuseven.untis.core.data.service

import com.sapuseven.untis.core.api.rest.model.ErrorResponse
import com.sapuseven.untis.core.api.rest.model.Message
import com.sapuseven.untis.core.data.mapper.toDomain
import com.sapuseven.untis.core.data.service.config.AuthHttpClientConfig
import com.sapuseven.untis.core.domain.auth.TokenProvider
import com.sapuseven.untis.core.domain.util.runSuspendCatching
import com.sapuseven.untis.core.model.messages.DirectMessage
import com.sapuseven.untis.core.model.messages.OutgoingAttachment
import com.sapuseven.untis.core.model.timetable.Attachment
import com.sapuseven.untis.core.model.user.User
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.request.delete
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.client.statement.readRawBytes
import io.ktor.http.ContentType
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.net.URI
import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Handles WebUntis REST v1 message write & attachment operations (send, reply, delete, upload,
 * authenticated attachment download) that are not covered by the read-only OpenAPI client.
 */
@Singleton
class MessagesWriteClient @Inject constructor(
	private val engineFactory: HttpClientEngineFactory<*>,
	private val authConfig: AuthHttpClientConfig,
	private val tokenProvider: TokenProvider,
	private val json: Json,
) {
	private val clients = ConcurrentHashMap<Long, HttpClient>()

	private fun clientFor(user: User): HttpClient = clients.getOrPut(user.id) {
		HttpClient(engineFactory.create()) {
			authConfig.apply(this) { forceRefresh ->
				tokenProvider.getValidToken(user, forceRefresh)
			}
			// We parse WebUntis ErrorResponse / validationErrors manually on non-2xx responses.
			expectSuccess = false
		}
	}

	private fun invalidateClient(userId: Long) {
		clients.remove(userId)
	}

	private suspend fun executeWithAuthRetry(
		user: User,
		block: suspend (HttpClient) -> HttpResponse,
	): HttpResponse {
		val first = block(clientFor(user))
		if (first.status != HttpStatusCode.Unauthorized) return first
		tokenProvider.invalidateToken(user.id)
		invalidateClient(user.id)
		return block(clientFor(user))
	}

	private fun restBaseUrl(user: User): String = user.school.api.rest.trimEnd('/')

	suspend fun sendMessage(
		user: User,
		recipientIds: List<Long>,
		subject: String,
		content: String,
		allowReplies: Boolean = true,
		attachments: List<OutgoingAttachment> = emptyList(),
	): Result<DirectMessage?> = runSuspendCatching {
		val cleanSubject = subject.trim()
		val cleanContent = content.trim()
		require(recipientIds.isNotEmpty()) { "At least one recipient must be selected" }
		require(cleanSubject.isNotEmpty()) { "Subject cannot be empty" }
		require(cleanContent.isNotEmpty() || attachments.isNotEmpty()) { "Message content cannot be empty" }

		val baseUrl = restBaseUrl(user)
		val endpoint = "$baseUrl/view/v1/messages"
		val payload = SendMessageRequest(
			subject = cleanSubject,
			content = cleanContent.ifEmpty { " " },
			recipientUserIds = recipientIds,
			recipientPersons = recipientIds.map { RecipientIdRef(id = it, userId = it, personId = it) },
			forbidReply = !allowReplies,
			requestReadConfirmation = false,
		)

		if (attachments.isEmpty()) {
			val response = executeWithAuthRetry(user) { client ->
				client.post(endpoint) {
					contentType(ContentType.Application.Json)
					setBody(json.encodeToString(SendMessageRequest.serializer(), payload))
				}
			}
			return@runSuspendCatching parseMessageResponse(response, baseUrl)
		}

		val payloadJson = json.encodeToString(SendMessageRequest.serializer(), payload)
		val multipartResponse = executeWithAuthRetry(user) { client ->
			postMultipartMessage(
				client = client,
				endpoint = endpoint,
				messageJson = payloadJson,
				attachments = attachments,
			)
		}
		if (multipartResponse.status.isSuccess()) {
			return@runSuspendCatching parseMessageResponse(multipartResponse, baseUrl)
		}

		if (multipartResponse.status == HttpStatusCode.UnsupportedMediaType ||
			multipartResponse.status == HttpStatusCode.BadRequest
		) {
			val uploaded = uploadAttachments(clientFor(user), baseUrl, attachments)
			if (uploaded.isNotEmpty()) {
				val payloadWithStorage = payload.copy(storageAttachments = uploaded)
				val fallbackResponse = executeWithAuthRetry(user) { client ->
					client.post(endpoint) {
						contentType(ContentType.Application.Json)
						setBody(json.encodeToString(SendMessageRequest.serializer(), payloadWithStorage))
					}
				}
				return@runSuspendCatching parseMessageResponse(fallbackResponse, baseUrl)
			}
		}

		parseMessageResponse(multipartResponse, baseUrl)
	}

	suspend fun replyToMessage(
		user: User,
		messageId: Long,
		content: String,
		attachments: List<OutgoingAttachment> = emptyList(),
	): Result<DirectMessage?> = runSuspendCatching {
		val cleanContent = content.trim()
		require(cleanContent.isNotEmpty() || attachments.isNotEmpty()) { "Reply cannot be empty" }

		val baseUrl = restBaseUrl(user)
		val endpoint = "$baseUrl/view/v1/messages/$messageId/reply"
		val payload = ReplyMessageRequest(content = cleanContent.ifEmpty { " " })

		if (attachments.isEmpty()) {
			val response = executeWithAuthRetry(user) { client ->
				client.post(endpoint) {
					contentType(ContentType.Application.Json)
					setBody(json.encodeToString(ReplyMessageRequest.serializer(), payload))
				}
			}
			return@runSuspendCatching parseMessageResponse(response, baseUrl)
		}

		val payloadJson = json.encodeToString(ReplyMessageRequest.serializer(), payload)
		val multipartResponse = executeWithAuthRetry(user) { client ->
			postMultipartMessage(
				client = client,
				endpoint = endpoint,
				messageJson = payloadJson,
				attachments = attachments,
			)
		}
		if (multipartResponse.status.isSuccess()) {
			return@runSuspendCatching parseMessageResponse(multipartResponse, baseUrl)
		}

		if (multipartResponse.status == HttpStatusCode.UnsupportedMediaType ||
			multipartResponse.status == HttpStatusCode.BadRequest
		) {
			val uploaded = uploadAttachments(clientFor(user), baseUrl, attachments)
			if (uploaded.isNotEmpty()) {
				val payloadWithStorage = payload.copy(storageAttachments = uploaded)
				val fallbackResponse = executeWithAuthRetry(user) { client ->
					client.post(endpoint) {
						contentType(ContentType.Application.Json)
						setBody(json.encodeToString(ReplyMessageRequest.serializer(), payloadWithStorage))
					}
				}
				return@runSuspendCatching parseMessageResponse(fallbackResponse, baseUrl)
			}
		}

		parseMessageResponse(multipartResponse, baseUrl)
	}

	suspend fun deleteMessage(
		user: User,
		messageId: Long,
	): Result<Unit> = runSuspendCatching {
		val response = executeWithAuthRetry(user) { client ->
			client.delete("${restBaseUrl(user)}/view/v1/messages/$messageId")
		}
		if (!response.status.isSuccess()) {
			throw IllegalStateException(extractErrorMessage(response))
		}
	}

	suspend fun downloadAttachment(
		user: User,
		attachment: Attachment,
		destinationDir: File,
	): Result<File> = runSuspendCatching {
		val baseUrl = restBaseUrl(user)
		val candidates = buildDownloadCandidates(attachment, baseUrl)
		require(candidates.isNotEmpty()) { "Attachment has no downloadable URL" }

		var lastErrorResponse: HttpResponse? = null

		for ((index, candidateUrl) in candidates.withIndex()) {
			val response = executeWithAuthRetry(user) { client ->
				client.get(candidateUrl)
			}
			if (response.status.isSuccess()) {
				val bytes = response.readRawBytes()
				val headerFileName = extractFilenameFromContentDisposition(
					response.headers[HttpHeaders.ContentDisposition]
				)
				val safeFileName = sanitizeFileName(headerFileName ?: attachment.name)
				if (!destinationDir.exists()) {
					destinationDir.mkdirs()
				}
				val targetFile = File(destinationDir, "${attachment.id.toULong()}_$safeFileName")
				val tempFile = File(destinationDir, "${attachment.id.toULong()}_${safeFileName}.tmp")
				tempFile.writeBytes(bytes)
				if (!tempFile.renameTo(targetFile)) {
					targetFile.writeBytes(bytes)
					tempFile.delete()
				}
				return@runSuspendCatching targetFile
			}
			lastErrorResponse = response
			val hasMore = index < candidates.lastIndex
			val canRetryAlternateRoute = response.status == HttpStatusCode.NotFound ||
				response.status == HttpStatusCode.MethodNotAllowed
			if (!hasMore || !canRetryAlternateRoute) {
				break
			}
		}

		val errResp = lastErrorResponse ?: throw IllegalStateException("Download failed")
		throw IllegalStateException(extractErrorMessage(errResp))
	}

	private suspend fun postMultipartMessage(
		client: HttpClient,
		endpoint: String,
		messageJson: String,
		attachments: List<OutgoingAttachment>,
	): HttpResponse = client.post(endpoint) {
		setBody(
			MultiPartFormDataContent(
				formData {
					append(
						key = "message",
						value = messageJson,
						headers = Headers.build {
							append(HttpHeaders.ContentType, ContentType.Application.Json.toString())
						},
					)
					attachments.forEach { attachment ->
						val mime = attachment.mimeType.takeIf { it.contains('/') }
							?: ContentType.Application.OctetStream.toString()
						val safeHeaderName = sanitizeHeaderFilename(attachment.fileName)
						append(
							key = "attachments",
							value = attachment.bytes,
							headers = Headers.build {
								append(HttpHeaders.ContentType, mime)
								append(HttpHeaders.ContentDisposition, "filename=\"$safeHeaderName\"")
							},
						)
					}
				}
			)
		)
	}

	private suspend fun uploadAttachments(
		client: HttpClient,
		baseUrl: String,
		attachments: List<OutgoingAttachment>,
	): List<StorageAttachmentRef> {
		val uploadUrl = "$baseUrl/view/v1/messages/attachments"
		val uploaded = ArrayList<StorageAttachmentRef>(attachments.size)
		for (attachment in attachments) {
			val mime = attachment.mimeType.takeIf { it.contains('/') }
				?: ContentType.Application.OctetStream.toString()
			val safeHeaderName = sanitizeHeaderFilename(attachment.fileName)
			val response = client.post(uploadUrl) {
				setBody(
					MultiPartFormDataContent(
						formData {
							append(
								key = "file",
								value = attachment.bytes,
								headers = Headers.build {
									append(HttpHeaders.ContentType, mime)
									append(HttpHeaders.ContentDisposition, "filename=\"$safeHeaderName\"")
								},
							)
						}
					)
				)
			}
			if (!response.status.isSuccess()) {
				return emptyList()
			}
			val body = response.bodyAsText().trim()
			val ref = runCatching {
				json.decodeFromString(StorageAttachmentUploadResponse.serializer(), body)
			}.getOrNull() ?: return emptyList()
			val id = ref.id?.takeIf { it.isNotBlank() } ?: return emptyList()
			uploaded += StorageAttachmentRef(
				id = id,
				name = ref.name ?: attachment.fileName,
				fileName = ref.fileName ?: attachment.fileName,
				attachmentType = ref.attachmentType ?: "STORAGE_ATTACHMENT",
			)
		}
		return uploaded
	}

	private fun buildDownloadCandidates(attachment: Attachment, baseUrl: String): List<String> =
		buildList {
			val rawUrl = attachment.url.trim()
			if (rawUrl.isNotEmpty()) {
				add(resolveUrlAgainstRestBase(rawUrl, baseUrl))
			}
			val msgId = attachment.messageId
			val storageId = attachment.storageId?.takeIf { it.isNotBlank() }
			if (msgId != null && storageId != null) {
				add("$baseUrl/view/v1/messages/$msgId/attachment/$storageId")
				add("$baseUrl/view/v1/messages/$msgId/attachments/$storageId")
				add("$baseUrl/view/v1/messages/attachments/$storageId")
			}
			if (msgId != null && attachment.attachmentType == "BLOB_ATTACHMENT") {
				add("$baseUrl/view/v1/messages/$msgId/attachment/blob")
			}
		}.distinct()

	private fun resolveUrlAgainstRestBase(rawUrl: String, restBase: String): String {
		if (rawUrl.startsWith("http://", ignoreCase = true) || rawUrl.startsWith("https://", ignoreCase = true)) {
			return rawUrl
		}
		return if (rawUrl.startsWith("/")) {
			val origin = runCatching {
				val uri = URI(restBase)
				val portPart = if (uri.port != -1) ":${uri.port}" else ""
				"${uri.scheme}://${uri.host}$portPart"
			}.getOrNull()
			if (origin != null) "$origin$rawUrl" else "$restBase$rawUrl"
		} else {
			"$restBase/${rawUrl.trimStart('/')}"
		}
	}

	private fun extractFilenameFromContentDisposition(header: String?): String? {
		if (header.isNullOrBlank()) return null
		val utf8Match = Regex("""filename\*\s*=\s*(?:UTF-8''|utf-8'')([^;\r\n]+)""").find(header)
		if (utf8Match != null) {
			val decoded = runCatching {
				URLDecoder.decode(utf8Match.groupValues[1].trim().trim('"'), StandardCharsets.UTF_8.name())
			}.getOrNull()
			if (!decoded.isNullOrBlank()) return decoded
		}
		val plainMatch = Regex("""filename\s*=\s*"?([^";\r\n]+)"?""").find(header)
		return plainMatch?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.isNotEmpty() }
	}

	private fun sanitizeFileName(raw: String): String {
		val baseName = raw.substringAfterLast('/').substringAfterLast('\\').trim()
		val cleaned = baseName
			.replace(Regex("""[\\/:*?"<>|\u0000-\u001F]"""), "_")
			.trim('.')
			.trim()
		return cleaned.ifEmpty { "attachment" }
	}

	private fun sanitizeHeaderFilename(raw: String): String =
		sanitizeFileName(raw).replace('"', '_')

	private suspend fun parseMessageResponse(
		response: HttpResponse,
		restBaseUrl: String,
	): DirectMessage? {
		val rawBody = response.bodyAsText().trim()
		if (!response.status.isSuccess()) {
			throw IllegalStateException(formatError(response.status.value, rawBody))
		}
		if (rawBody.isBlank()) return null
		return runCatching {
			json.decodeFromString(Message.serializer(), rawBody).toDomain(restBaseUrl)
		}.getOrNull()
	}

	private suspend fun extractErrorMessage(response: HttpResponse): String {
		val rawBody = runCatching { response.bodyAsText().trim() }.getOrDefault("")
		return formatError(response.status.value, rawBody)
	}

	private fun formatError(statusCode: Int, rawBody: String): String {
		if (rawBody.isNotBlank()) {
			val parsed = runCatching { json.decodeFromString(ErrorResponse.serializer(), rawBody) }.getOrNull()
			if (parsed != null) {
				val validationMsg = parsed.validationErrors
					?.mapNotNull { err ->
						val msg = err.errorMessage.trim()
						if (msg.isEmpty()) null
						else if (err.path.isNotBlank()) "${err.path}: $msg" else msg
					}
					?.distinct()
					?.joinToString("; ")
					?.takeIf { it.isNotBlank() }
				if (validationMsg != null) return validationMsg

				parsed.errorMessage?.trim()?.takeIf { it.isNotBlank() }?.let { return it }
				parsed.errorCode?.value?.let { return "WebUntis error: $it (HTTP $statusCode)" }
			}
		}
		return "Request failed (HTTP $statusCode)"
	}

	@Serializable
	private data class SendMessageRequest(
		val subject: String,
		val content: String,
		val recipientUserIds: List<Long>,
		val recipientPersons: List<RecipientIdRef>,
		val forbidReply: Boolean,
		val requestReadConfirmation: Boolean,
		val storageAttachments: List<StorageAttachmentRef>? = null,
	)

	@Serializable
	private data class RecipientIdRef(
		val id: Long,
		val userId: Long,
		val personId: Long,
	)

	@Serializable
	private data class ReplyMessageRequest(
		val content: String,
		val storageAttachments: List<StorageAttachmentRef>? = null,
	)

	@Serializable
	private data class StorageAttachmentRef(
		val id: String,
		val name: String? = null,
		val fileName: String? = null,
		val attachmentType: String? = null,
	)

	@Serializable
	private data class StorageAttachmentUploadResponse(
		val id: String? = null,
		val name: String? = null,
		val fileName: String? = null,
		val attachmentType: String? = null,
	)
}
