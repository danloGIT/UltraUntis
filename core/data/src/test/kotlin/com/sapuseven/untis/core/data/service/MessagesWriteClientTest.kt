package com.sapuseven.untis.core.data.service

import com.sapuseven.untis.core.api.mobile.client.base.BaseHttpClientConfig
import com.sapuseven.untis.core.api.serializer.RestSerializersModule
import com.sapuseven.untis.core.data.service.config.AuthHttpClientConfig
import com.sapuseven.untis.core.domain.auth.TokenProvider
import com.sapuseven.untis.core.model.messages.OutgoingAttachment
import com.sapuseven.untis.core.model.timetable.Attachment
import com.sapuseven.untis.core.model.timetable.School
import com.sapuseven.untis.core.model.timetable.SchoolApi
import com.sapuseven.untis.core.model.timetable.TimeGrid
import com.sapuseven.untis.core.model.user.User
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.respond
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpMethod
import io.ktor.http.HttpStatusCode
import io.ktor.http.content.OutgoingContent
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class MessagesWriteClientTest {

	private val json = Json {
		serializersModule = RestSerializersModule
		ignoreUnknownKeys = true
		encodeDefaults = true
	}

	private val testUser = User(
		id = 42L,
		name = "student",
		displayName = "Student",
		school = School(
			name = "testschool",
			displayName = "Test School",
			api = SchoolApi(
				base = "https://school.example.invalid/WebUntis",
				jsonRpc = "https://school.example.invalid/WebUntis/jsonrpc.do",
				rest = "https://school.example.invalid/WebUntis/api/rest/",
				restAuth = "https://school.example.invalid/WebUntis/api/token/new",
			),
		),
		credentials = null,
		element = null,
		rights = emptyList(),
		timeGrid = TimeGrid(emptyList()),
	)

	private fun mockEngineFactory(engine: MockEngine): HttpClientEngineFactory<MockEngineConfig> =
		object : HttpClientEngineFactory<MockEngineConfig> {
			override fun create(block: MockEngineConfig.() -> Unit): HttpClientEngine = engine
		}

	private fun createClient(engine: MockEngine): MessagesWriteClient {
		val tokenProvider = object : TokenProvider {
			override suspend fun getValidToken(user: User, forceRefresh: Boolean): String = "jwt-test-token"
		}
		return MessagesWriteClient(
			engineFactory = mockEngineFactory(engine),
			authConfig = AuthHttpClientConfig(BaseHttpClientConfig(json)),
			tokenProvider = tokenProvider,
			json = json,
		)
	}

	@Test
	fun sendMessage_postsToExpectedEndpointWithBearerHeaderAndPayload() = runTest {
		var capturedPath = ""
		var capturedAuth = ""
		var capturedMethod: HttpMethod? = null
		var capturedBody = ""

		val engine = MockEngine { request ->
			capturedPath = request.url.encodedPath
			capturedAuth = request.headers[HttpHeaders.Authorization].orEmpty()
			capturedMethod = request.method
			capturedBody = (request.body as? TextContent)?.text.orEmpty()
			respond(
				content = """{"id": 9001, "subject": "Absence notice", "content": "Will arrive late", "isReplyAllowed": true}""",
				status = HttpStatusCode.OK,
				headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
			)
		}

		val result = createClient(engine).sendMessage(
			user = testUser,
			recipientIds = listOf(12L),
			subject = "Absence notice",
			content = "Will arrive late",
			allowReplies = true,
		)

		assertTrue(result.isSuccess)
		assertEquals(HttpMethod.Post, capturedMethod)
		assertTrue(capturedPath.endsWith("/view/v1/messages"))
		assertEquals("Bearer jwt-test-token", capturedAuth)
		assertTrue(capturedBody.contains(""""subject":"Absence notice""""))
		assertTrue(capturedBody.contains(""""forbidReply":false"""))
		assertEquals(9001L, result.getOrNull()?.id)
	}

	@Test
	fun replyToMessage_surfacesValidationErrorsFromHttp400() = runTest {
		var capturedPath = ""
		val engine = MockEngine { request ->
			capturedPath = request.url.encodedPath
			respond(
				content = """
					{
						"errorCode": "VALIDATION_ERROR",
						"errorMessage": "Generic error",
						"validationErrors": [
							{"path": "content", "errorMessage": "Message replies are closed for this thread"}
						]
					}
				""".trimIndent(),
				status = HttpStatusCode.BadRequest,
				headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
			)
		}

		val result = createClient(engine).replyToMessage(
			user = testUser,
			messageId = 555L,
			content = "Thank you!",
		)

		assertTrue(capturedPath.endsWith("/view/v1/messages/555/reply"))
		assertTrue(result.isFailure)
		val message = result.exceptionOrNull()?.message.orEmpty()
		assertTrue(
			message.contains("Message replies are closed for this thread"),
			"Expected validationErrors message, got: $message",
		)
	}

	@Test
	fun downloadAttachment_usesBearerAuthFallsBackOn404AndSanitizesFilename() = runTest {
		val destDir = Files.createTempDirectory("msg-attach-dl").toFile()
		try {
			val requestedPaths = mutableListOf<String>()
			val authHeaders = mutableListOf<String>()
			val payloadBytes = "PDF-BINARY-DATA".encodeToByteArray()

			val engine = MockEngine { request ->
				requestedPaths += request.url.encodedPath
				authHeaders += request.headers[HttpHeaders.Authorization].orEmpty()
				if (request.url.encodedPath.endsWith("/attachment/att-9")) {
					respond(
						content = "Not Found",
						status = HttpStatusCode.NotFound,
					)
				} else {
					respond(
						content = payloadBytes,
						status = HttpStatusCode.OK,
						headers = headersOf(
							HttpHeaders.ContentDisposition to listOf("""attachment; filename="../../secret_report.pdf""""),
							HttpHeaders.ContentType to listOf(ContentType.Application.Pdf.toString()),
						),
					)
				}
			}

			val attachment = Attachment(
				id = 9L,
				name = "report.pdf",
				url = "https://school.example.invalid/WebUntis/api/rest/view/v1/messages/77/attachment/att-9",
				storageId = "att-9",
				attachmentType = "STORAGE_ATTACHMENT",
				messageId = 77L,
				requiresAuth = true,
			)

			val result = createClient(engine).downloadAttachment(
				user = testUser,
				attachment = attachment,
				destinationDir = destDir,
			)

			assertTrue(result.isSuccess)
			val savedFile = result.getOrThrow()
			assertEquals(destDir.canonicalPath, savedFile.parentFile?.canonicalPath)
			assertFalse(savedFile.name.contains(".."))
			assertTrue(savedFile.name.endsWith("secret_report.pdf"))
			assertContentEquals(payloadBytes, savedFile.readBytes())
			assertTrue(requestedPaths.size >= 2)
			assertTrue(authHeaders.all { it == "Bearer jwt-test-token" })
		} finally {
			destDir.deleteRecursively()
		}
	}

	@Test
	fun sendMessage_withAttachments_sendsMultipartAndFallsBackToStorageUploadOn415() = runTest {
		val seenSteps = mutableListOf<String>()
		val authHeaders = mutableListOf<String>()
		var capturedFallbackJson = ""

		val engine = MockEngine { request ->
			authHeaders += request.headers[HttpHeaders.Authorization].orEmpty()
			val path = request.url.encodedPath
			val contentType = request.body.contentType?.toString().orEmpty()
			when {
				path.endsWith("/view/v1/messages") && contentType.startsWith("multipart/") -> {
					seenSteps += "multipart"
					respond(
						content = """{"errorMessage": "Unsupported media type"}""",
						status = HttpStatusCode.UnsupportedMediaType,
						headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
					)
				}
				path.endsWith("/view/v1/messages/attachments") -> {
					seenSteps += "upload"
					assertTrue(contentType.startsWith("multipart/"))
					respond(
						content = """{"id": "uploaded-42", "fileName": "homework.png", "attachmentType": "STORAGE_ATTACHMENT"}""",
						status = HttpStatusCode.OK,
						headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
					)
				}
				path.endsWith("/view/v1/messages") && contentType.startsWith("application/json") -> {
					seenSteps += "json-fallback"
					capturedFallbackJson = (request.body as? TextContent)?.text.orEmpty()
					respond(
						content = """{"id": 9002, "subject": "Homework", "content": "Attached", "storageAttachments": [{"id": "uploaded-42", "fileName": "homework.png", "attachmentType": "STORAGE_ATTACHMENT"}]}""",
						status = HttpStatusCode.OK,
						headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
					)
				}
				else -> error("Unexpected request: $path ($contentType)")
			}
		}

		val result = createClient(engine).sendMessage(
			user = testUser,
			recipientIds = listOf(15L),
			subject = "Homework",
			content = "Attached",
			attachments = listOf(
				OutgoingAttachment(
					fileName = "homework.png",
					mimeType = "image/png",
					bytes = byteArrayOf(1, 2, 3, 4),
				)
			),
		)

		assertTrue(result.isSuccess)
		assertEquals(listOf("multipart", "upload", "json-fallback"), seenSteps)
		assertTrue(capturedFallbackJson.contains("uploaded-42"))
		assertEquals(1, result.getOrNull()?.attachments?.size)
		assertEquals("homework.png", result.getOrNull()?.attachments?.single()?.name)
		assertTrue(authHeaders.all { it == "Bearer jwt-test-token" })
	}

	@Test
	fun replyToMessage_withAttachment_postsMultipartToReplyEndpoint() = runTest {
		var capturedPath = ""
		var capturedContentType = ""

		val engine = MockEngine { request ->
			capturedPath = request.url.encodedPath
			capturedContentType = (request.body as? OutgoingContent)?.contentType?.toString().orEmpty()
			assertEquals(HttpMethod.Post, request.method)
			respond(
				content = """{"id": 555, "subject": "Re: Task", "content": "Done"}""",
				status = HttpStatusCode.OK,
				headers = headersOf(HttpHeaders.ContentType, ContentType.Application.Json.toString()),
			)
		}

		val result = createClient(engine).replyToMessage(
			user = testUser,
			messageId = 555L,
			content = "",
			attachments = listOf(
				OutgoingAttachment(
					fileName = "reply.pdf",
					mimeType = "application/pdf",
					bytes = "ok".encodeToByteArray(),
				)
			),
		)

		assertTrue(result.isSuccess)
		assertTrue(capturedPath.endsWith("/view/v1/messages/555/reply"))
		assertTrue(capturedContentType.startsWith("multipart/"))
	}
}
