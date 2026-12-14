package com.sapuseven.untis.core.data.service

import com.sapuseven.untis.core.api.mobile.client.base.BaseHttpClientConfig
import com.sapuseven.untis.core.data.service.config.AuthHttpClientConfig
import com.sapuseven.untis.core.domain.auth.TokenProvider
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
import io.ktor.http.content.TextContent
import io.ktor.http.headersOf
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class MessagesWriteClientTest {

	private val json = Json {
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
}
