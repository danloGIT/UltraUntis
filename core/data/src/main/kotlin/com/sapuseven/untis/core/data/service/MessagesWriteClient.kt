package com.sapuseven.untis.core.data.service

import com.sapuseven.untis.core.api.rest.model.ErrorResponse
import com.sapuseven.untis.core.api.rest.model.Message
import com.sapuseven.untis.core.data.mapper.toDomain
import com.sapuseven.untis.core.data.service.config.AuthHttpClientConfig
import com.sapuseven.untis.core.domain.auth.TokenProvider
import com.sapuseven.untis.core.domain.util.runSuspendCatching
import com.sapuseven.untis.core.model.messages.DirectMessage
import com.sapuseven.untis.core.model.user.User
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.request.delete
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Handles WebUntis REST v1 message write operations (send, reply, delete) that are not present
 * in the read-only OpenAPI specification.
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

	private fun restBaseUrl(user: User): String = user.school.api.rest.trimEnd('/')

	suspend fun sendMessage(
		user: User,
		recipientIds: List<Long>,
		subject: String,
		content: String,
		allowReplies: Boolean = true,
	): Result<DirectMessage?> = runSuspendCatching {
		val cleanSubject = subject.trim()
		val cleanContent = content.trim()
		require(recipientIds.isNotEmpty()) { "At least one recipient must be selected" }
		require(cleanSubject.isNotEmpty()) { "Subject cannot be empty" }
		require(cleanContent.isNotEmpty()) { "Message content cannot be empty" }

		val payload = SendMessageRequest(
			subject = cleanSubject,
			content = cleanContent,
			recipientUserIds = recipientIds,
			recipientPersons = recipientIds.map { RecipientIdRef(id = it, userId = it, personId = it) },
			forbidReply = !allowReplies,
			requestReadConfirmation = false,
		)
		val response = clientFor(user).post("${restBaseUrl(user)}/view/v1/messages") {
			contentType(ContentType.Application.Json)
			setBody(json.encodeToString(SendMessageRequest.serializer(), payload))
		}
		parseMessageResponse(response)
	}

	suspend fun replyToMessage(
		user: User,
		messageId: Long,
		content: String,
	): Result<DirectMessage?> = runSuspendCatching {
		val cleanContent = content.trim()
		require(cleanContent.isNotEmpty()) { "Reply cannot be empty" }

		val payload = ReplyMessageRequest(content = cleanContent)
		val response = clientFor(user).post("${restBaseUrl(user)}/view/v1/messages/$messageId/reply") {
			contentType(ContentType.Application.Json)
			setBody(json.encodeToString(ReplyMessageRequest.serializer(), payload))
		}
		parseMessageResponse(response)
	}

	suspend fun deleteMessage(
		user: User,
		messageId: Long,
	): Result<Unit> = runSuspendCatching {
		val response = clientFor(user).delete("${restBaseUrl(user)}/view/v1/messages/$messageId")
		if (!response.status.isSuccess()) {
			throw IllegalStateException(extractErrorMessage(response))
		}
	}

	private suspend fun parseMessageResponse(response: HttpResponse): DirectMessage? {
		val rawBody = response.bodyAsText().trim()
		if (!response.status.isSuccess()) {
			throw IllegalStateException(formatError(response.status.value, rawBody))
		}
		if (rawBody.isBlank()) return null
		return runCatching {
			json.decodeFromString(Message.serializer(), rawBody).toDomain()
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
	)
}
