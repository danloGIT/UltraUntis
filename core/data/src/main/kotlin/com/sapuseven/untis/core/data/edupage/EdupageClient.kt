package com.sapuseven.untis.core.data.edupage

import com.sapuseven.untis.core.domain.exception.LoginException
import com.sapuseven.untis.core.model.timetable.Element
import com.sapuseven.untis.core.model.timetable.ElementType
import com.sapuseven.untis.core.model.timetable.Homework
import com.sapuseven.untis.core.model.timetable.InfoTextType
import com.sapuseven.untis.core.model.timetable.Period
import com.sapuseven.untis.core.model.timetable.PeriodInfoText
import com.sapuseven.untis.core.model.timetable.PeriodState
import com.sapuseven.untis.core.model.timetable.School
import com.sapuseven.untis.core.model.timetable.SchoolApi
import com.sapuseven.untis.core.model.user.User
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.cookies.AcceptAllCookiesStorage
import io.ktor.client.plugins.cookies.HttpCookies
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsText
import io.ktor.client.statement.request
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.minus
import kotlinx.datetime.todayIn
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import java.net.URI
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

@Singleton
class EdupageClient @Inject constructor(
	private val engineFactory: HttpClientEngineFactory<*>,
	private val json: Json,
) {
	data class EdupageSession(
		val subdomain: String,
		val userId: String,
		val numericUserId: Long,
		val displayName: String,
		val isTeacher: Boolean,
		val isParent: Boolean,
		val selectedChildId: Long?,
		val gsecHash: String?,
		val schoolYear: Int,
		val schoolYearStart: LocalDate,
		val schoolYearEnd: LocalDate,
		val dbi: JsonObject,
		val initialItems: List<JsonObject>,
		val userProps: JsonObject,
	)

	private val httpClients = ConcurrentHashMap<Long, HttpClient>()
	private val sessions = ConcurrentHashMap<Long, EdupageSession>()
	private val loginLocks = ConcurrentHashMap<Long, Mutex>()

	private fun createHttpClient(): HttpClient = HttpClient(engineFactory.create()) {
		followRedirects = true
		expectSuccess = false
		install(HttpCookies) {
			storage = AcceptAllCookiesStorage()
		}
		install(HttpTimeout) {
			connectTimeoutMillis = 15_000
			requestTimeoutMillis = 25_000
			socketTimeoutMillis = 20_000
		}
	}

	private fun clientFor(userId: Long): HttpClient =
		httpClients.getOrPut(userId) { createHttpClient() }

	fun normalizeSubdomain(rawInput: String): String {
		val trimmed = rawInput.trim().lowercase()
		if (trimmed.isEmpty()) return "login1"
		val withoutScheme = trimmed
			.removePrefix("https://")
			.removePrefix("http://")
			.substringBefore('/')
		return when {
			withoutScheme.endsWith(".edupage.org") ->
				withoutScheme.removeSuffix(".edupage.org").ifBlank { "login1" }
			'.' in withoutScheme ->
				withoutScheme.substringBefore('.').ifBlank { "login1" }
			else -> withoutScheme
		}
	}

	fun resolveSchool(rawQuery: String): School {
		val clean = rawQuery.trim()
		val subdomain = normalizeSubdomain(clean)
		val baseUrl = "https://$subdomain.edupage.org"
		val display = if (subdomain == "login1") {
			"Auto-detect EduPage (login1.edupage.org)"
		} else {
			"$subdomain.edupage.org"
		}
		return School(
			name = subdomain,
			displayName = display,
			address = "EduPage Cloud ($subdomain.edupage.org)",
			api = SchoolApi(
				base = baseUrl,
				jsonRpc = baseUrl,
				rest = baseUrl,
				restAuth = baseUrl,
			),
		)
	}

	suspend fun authenticateAndFetchSession(
		subdomainInput: String,
		username: String,
		password: String,
		cacheForUserId: Long? = null,
	): EdupageSession {
		if (EdupageFakeData.isDemoSubdomain(normalizeSubdomain(subdomainInput))) {
			val fake = fakeSession()
			if (cacheForUserId != null) sessions[cacheForUserId] = fake
			return fake
		}
		val key = cacheForUserId ?: -(abs(("$subdomainInput|$username").hashCode().toLong()) + 1L)
		val client = if (cacheForUserId != null) clientFor(cacheForUserId) else createHttpClient()
		return try {
			val session = performLogin(client, normalizeSubdomain(subdomainInput), username, password)
			if (cacheForUserId != null) {
				sessions[cacheForUserId] = session
			}
			session
		} finally {
			if (cacheForUserId == null) {
				runCatching { client.close() }
			}
		}
	}

	suspend fun ensureSession(user: User): EdupageSession {
		if (EdupageFakeData.isDemoSubdomain(normalizeSubdomain(user.school.name.ifBlank { user.school.api.base }))) {
			return sessions.getOrPut(user.id) { fakeSession() }
		}
		sessions[user.id]?.let { return it }
		val lock = loginLocks.getOrPut(user.id) { Mutex() }
		return lock.withLock {
			sessions[user.id]?.let { return it }
			val creds = user.credentials
				?: throw LoginException(LoginException.Type.UNKNOWN, "EduPage requires username and password credentials.")
			val subdomain = normalizeSubdomain(user.school.name.ifBlank { user.school.api.base })
			val client = clientFor(user.id)
			val session = performLogin(client, subdomain, creds.user, creds.key)
			sessions[user.id] = session
			session
		}
	}

	private fun todayDate(): LocalDate =
		kotlinx.datetime.Clock.System.todayIn(kotlinx.datetime.TimeZone.currentSystemDefault())

	private fun fakeSession(): EdupageSession {
		val today = todayDate()
		val year = EdupageFakeData.displayStartYear(today)
		return EdupageSession(
			subdomain = EdupageFakeData.DEMO_SUBDOMAIN,
			userId = "Student${EdupageFakeData.STUDENT_ID}",
			numericUserId = EdupageFakeData.STUDENT_ID,
			displayName = EdupageFakeData.STUDENT_NAME,
			isTeacher = false,
			isParent = false,
			selectedChildId = null,
			gsecHash = null,
			schoolYear = year,
			schoolYearStart = LocalDate(year, 9, 1),
			schoolYearEnd = LocalDate(year + 1, 6, 30),
			dbi = EdupageFakeData.dbi(),
			initialItems = EdupageFakeData.items(today),
			userProps = EdupageFakeData.userProps(),
		)
	}

	fun invalidateSession(userId: Long) {
		sessions.remove(userId)
		httpClients.remove(userId)?.let { runCatching { it.close() } }
	}

	private suspend fun performLogin(
		client: HttpClient,
		initialSubdomain: String,
		username: String,
		password: String,
	): EdupageSession {
		val baseUrl = "https://$initialSubdomain.edupage.org"
		val rpcResult = tryRpcLogin(client, baseUrl, username, password)
		val finalResponse = rpcResult ?: fallbackFormLogin(client, baseUrl, username, password)
		val finalUrl = finalResponse.request.url.toString()
		val body = finalResponse.bodyAsText()

		val resolvedSubdomain = extractSubdomainFromUrl(finalUrl) ?: initialSubdomain
		if ("twofactor" in finalUrl) {
			throw LoginException(
				LoginException.Type.REQUIRE_2_FACTOR,
				"Confirm two-factor authentication in the official EduPage mobile app, then retry."
			)
		}
		if ("cap=1" in finalUrl || "lerr=b43b43" in finalUrl) {
			throw LoginException(LoginException.Type.UNKNOWN, "EduPage requires CAPTCHA verification in a browser.")
		}
		if ("bad=1" in finalUrl) {
			throw LoginException(LoginException.Type.UNKNOWN, "Invalid EduPage username or password.")
		}

		return parsePortalHtml(resolvedSubdomain, body, username)
	}

	private suspend fun tryRpcLogin(
		client: HttpClient,
		baseUrl: String,
		username: String,
		password: String,
	): HttpResponse? = runCatching {
		val mainPage = client.get("$baseUrl/login/?cmd=MainLogin")
		if (mainPage.status != HttpStatusCode.OK) return@runCatching null

		val tokenParams = buildJsonObject {
			put("username", username)
			put("edupage", "")
		}.toString()
		val tokenResp = client.post("$baseUrl/login/?cmd=MainLogin&akcia=getToken") {
			contentType(ContentType.Application.FormUrlEncoded)
			setBody(EdupageCompression.encodeRequestBody(mapOf("rpcparams" to tokenParams)))
		}
		if (tokenResp.status != HttpStatusCode.OK) return@runCatching null

		val decodedTokenJson = json.parseToJsonElement(
			EdupageCompression.decodeResponse(tokenResp.bodyAsText())
		).jsonObject
		val token = decodedTokenJson["token"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
			?: return@runCatching null

		val loginParams = buildJsonObject {
			put("username", username)
			put("password", password)
			put("userToken", token)
			put("edupage", "")
			put("ctxt", "")
			put("tu", JsonPrimitive(null as String?))
			put("gu", JsonPrimitive(null as String?))
			put("au", JsonPrimitive(null as String?))
		}.toString()
		val loginResp = client.post("$baseUrl/login/?cmd=MainLogin&akcia=login") {
			contentType(ContentType.Application.FormUrlEncoded)
			setBody(EdupageCompression.encodeRequestBody(mapOf("rpcparams" to loginParams)))
		}
		if (loginResp.status != HttpStatusCode.OK) return@runCatching null

		val decodedLogin = json.parseToJsonElement(
			EdupageCompression.decodeResponse(loginResp.bodyAsText())
		).jsonObject
		val errId = decodedLogin["err"]?.let { it as? JsonObject }?.get("error_id")?.jsonPrimitive?.contentOrNull
		val redirectUrl = decodedLogin["redirectUrl"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
			?: return@runCatching null
		if (errId == "invalid_token") return@runCatching null
		if (!errId.isNullOrBlank()) {
			throw LoginException(LoginException.Type.UNKNOWN, "EduPage login rejected ($errId)")
		}

		val resolvedTarget = URI(baseUrl).resolve(redirectUrl).toString()
		client.get(resolvedTarget)
	}.getOrNull()

	private suspend fun fallbackFormLogin(
		client: HttpClient,
		baseUrl: String,
		username: String,
		password: String,
	): HttpResponse {
		val getPage = client.get("$baseUrl/login/?cmd=MainLogin")
		val html = getPage.bodyAsText()
		val csrfToken = Regex(""""csrftoken"\s*:\s*"([^"]+)"""").find(html)?.groupValues?.getOrNull(1)
			?: Regex("""name=["']csrfauth["'][^>]*value=["']([^"']+)["']""").find(html)?.groupValues?.getOrNull(1)
			?: throw LoginException(LoginException.Type.UNKNOWN, "EduPage login page did not return CSRF token")

		val formBody = EdupageCompression.encodeFormData(
			mapOf(
				"csrfauth" to csrfToken,
				"username" to username,
				"password" to password,
			)
		)
		return client.post("$baseUrl/login/edubarLogin.php") {
			contentType(ContentType.Application.FormUrlEncoded)
			setBody(formBody)
		}
	}

	private fun parsePortalHtml(subdomain: String, html: String, fallbackUsername: String): EdupageSession {
		val userHomeJsonStr = extractUserHomeJson(html)
			?: throw LoginException(LoginException.Type.UNKNOWN, "Invalid EduPage response (userhome missing; check credentials or school domain)")
		val root = json.parseToJsonElement(userHomeJsonStr).jsonObject

		val gsecHash = Regex("""ASC\.gsechash\s*=\s*"([^"]*)"""").find(html)?.groupValues?.getOrNull(1)
		val reqProps = extractInlineJson(html, "ASC.req_props=")

		val rawUserId = root["userid"]?.jsonPrimitive?.contentOrNull.orEmpty()
		val numericId = parseNumericId(rawUserId)
		val dbi = root["dbi"] as? JsonObject ?: JsonObject(emptyMap())
		val dp = root["dp"] as? JsonObject
		val currentYear = dp?.get("year")?.jsonPrimitive?.intOrNull ?: LocalDate(2026, 9, 1).year
		val (yearStart, yearEnd) = computeSchoolYearRange(currentYear, reqProps)

		val isParent = "Rodic" in rawUserId
		val isTeacher = "Ucitel" in rawUserId
		val selectedChildId = if (isParent) {
			Regex(""""loggedChild"\s*:\s*(-?\d+)""").find(html)?.groupValues?.getOrNull(1)?.toLongOrNull()
		} else {
			null
		}

		val displayName = resolveAccountDisplayName(dbi, rawUserId, fallbackUsername)
		val initialItems = (root["items"] as? JsonArray)
			?.mapNotNull { it as? JsonObject }
			?: emptyList()
		val userProps = root["userProps"] as? JsonObject ?: JsonObject(emptyMap())

		return EdupageSession(
			subdomain = subdomain,
			userId = rawUserId,
			numericUserId = numericId,
			displayName = displayName,
			isTeacher = isTeacher,
			isParent = isParent,
			selectedChildId = selectedChildId,
			gsecHash = gsecHash,
			schoolYear = currentYear,
			schoolYearStart = yearStart,
			schoolYearEnd = yearEnd,
			dbi = dbi,
			initialItems = initialItems,
			userProps = userProps,
		)
	}

	private fun computeSchoolYearRange(year: Int, reqProps: JsonObject?): Pair<LocalDate, LocalDate> {
		val customTurnovers = reqProps?.get("custom_turnover") as? JsonObject
		val defaultTurnover = reqProps?.get("schoolyear_turnover")?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
			?: "08-01"
		val startStr = customTurnovers?.get(year.toString())?.jsonPrimitive?.contentOrNull ?: "$year-$defaultTurnover"
		val nextStr = customTurnovers?.get((year + 1).toString())?.jsonPrimitive?.contentOrNull ?: "${year + 1}-$defaultTurnover"
		val start = runCatching { LocalDate.parse(startStr) }.getOrElse { LocalDate(year, 9, 1) }
		val nextStart = runCatching { LocalDate.parse(nextStr) }.getOrElse { LocalDate(year + 1, 9, 1) }
		val end = nextStart.minus(DatePeriod(days = 1))
		return start to end
	}

	private fun resolveAccountDisplayName(dbi: JsonObject, rawUserId: String, fallback: String): String {
		val numericKey = rawUserId.replace(Regex("[^-0-9]"), "")
		val groups = listOf("teachers", "students", "parents")
		for (group in groups) {
			val entry = (dbi[group] as? JsonObject)?.get(numericKey) as? JsonObject ?: continue
			val first = entry["firstname"]?.jsonPrimitive?.contentOrNull.orEmpty()
			val last = entry["lastname"]?.jsonPrimitive?.contentOrNull.orEmpty()
			val combined = "$first $last".trim()
			if (combined.isNotEmpty()) return combined
		}
		return fallback
	}

	suspend fun fetchTimetable(
		user: User,
		elementType: ElementType,
		elementId: Long,
		startDate: LocalDate,
		endDate: LocalDate,
		allElementsByKey: Map<Pair<Long, ElementType>, Element>,
	): List<Period> {
		val demoSession = ensureSession(user)
		if (EdupageFakeData.isDemoSubdomain(demoSession.subdomain)) return EdupageFakeData.periods(startDate, endDate)
		val session = ensureSession(user)
		val client = clientFor(user.id)
		val ownElementId = user.element?.id ?: session.numericUserId
		val isOwnRequest = elementId == ownElementId || elementId <= 0L

		if (isOwnRequest && !session.isParent) {
			val personalResult = runCatching {
				fetchPersonalDatePlan(client, session, startDate, endDate, allElementsByKey)
			}
			if (personalResult.isSuccess) {
				return personalResult.getOrThrow()
			}
		}

		val table = when (elementType) {
			ElementType.CLASS -> "classes"
			ElementType.TEACHER -> "teachers"
			ElementType.ROOM -> "classrooms"
			ElementType.STUDENT -> "students"
			ElementType.SUBJECT -> "subjects"
		}
		val targetId = if (isOwnRequest && session.selectedChildId != null) {
			session.selectedChildId
		} else {
			elementId
		}
		return fetchCurrentTtData(
			client = client,
			session = session,
			targetId = targetId,
			table = if (isOwnRequest && session.selectedChildId != null) "students" else table,
			startDate = startDate,
			endDate = endDate,
			allElementsByKey = allElementsByKey,
		)
	}

	private suspend fun fetchPersonalDatePlan(
		client: HttpClient,
		session: EdupageSession,
		startDate: LocalDate,
		endDate: LocalDate,
		allElementsByKey: Map<Pair<Long, ElementType>, Element>,
	): List<Period> {
		val baseUrl = "https://${session.subdomain}.edupage.org"
		val dashHtml = client.get("$baseUrl/dashboard/eb.php?mode=ttday").bodyAsText()
		val gpid = Regex("""gpid=([0-9]+)""").find(dashHtml)?.groupValues?.getOrNull(1)?.toIntOrNull()
			?: error("EduPage dashboard gpid not found")
		val gsh = Regex("""gsh=([^"&]+)""").find(dashHtml)?.groupValues?.getOrNull(1)
			?: error("EduPage dashboard gsh not found")

		val gcallBody = EdupageCompression.encodeFormData(
			mapOf(
				"gpid" to (gpid + 1).toString(),
				"gsh" to gsh,
				"action" to "loadData",
				"user" to session.userId,
				"changes" to "{}",
				"date" to startDate.toString(),
				"dateto" to endDate.toString(),
				"_LJSL" to "4096",
			)
		)
		val resp = client.post("$baseUrl/gcall") {
			contentType(ContentType.Application.FormUrlEncoded)
			setBody(gcallBody)
		}.bodyAsText()

		val marker = "${session.userId}\","
		val idx = resp.indexOf(marker)
		if (idx < 0) error("EduPage gcall response missing user plan")
		val afterMarker = resp.substring(idx + marker.length)
		val endIdx = afterMarker.lastIndexOf(",[")
		val jsonSlice = if (endIdx > 0) afterMarker.substring(0, endIdx) else afterMarker
		val dataObj = json.parseToJsonElement(jsonSlice).jsonObject
		val datesObj = dataObj["dates"] as? JsonObject ?: return emptyList()

		val periods = mutableListOf<Period>()
		datesObj.entries.forEach { (dateStr, datePayload) ->
			val dayDate = runCatching { LocalDate.parse(dateStr) }.getOrNull() ?: return@forEach
			val plan = (datePayload as? JsonObject)?.get("plan") as? JsonArray ?: return@forEach
			plan.mapNotNull { it as? JsonObject }.forEach { lesson ->
				parseLessonObject(lesson, dayDate, allElementsByKey, session.dbi)?.let(periods::add)
			}
		}
		return periods
	}

	private suspend fun fetchCurrentTtData(
		client: HttpClient,
		session: EdupageSession,
		targetId: Long,
		table: String,
		startDate: LocalDate,
		endDate: LocalDate,
		allElementsByKey: Map<Pair<Long, ElementType>, Element>,
	): List<Period> {
		val baseUrl = "https://${session.subdomain}.edupage.org"
		val argsPayload = buildJsonObject {
			put("year", session.schoolYear)
			put("datefrom", startDate.toString())
			put("dateto", endDate.toString())
			put("table", table)
			put("id", targetId.toString())
			put("showColors", true)
			put("showIgroupsInClasses", true)
			put("showOrig", true)
			put("log_module", "CurrentTTView")
		}
		val requestJson = buildJsonObject {
			put("__args", kotlinx.serialization.json.JsonArray(listOf(kotlinx.serialization.json.JsonNull, argsPayload)))
			put("__gsh", session.gsecHash ?: "")
		}.toString()

		val respText = client.post("$baseUrl/timetable/server/currenttt.js?__func=curentttGetData") {
			contentType(ContentType.Application.Json)
			setBody(requestJson)
		}.bodyAsText()

		val respObj = json.parseToJsonElement(respText).jsonObject
		val rObj = respObj["r"] as? JsonObject ?: return emptyList()
		val errMsg = rObj["error"]?.let { it as? JsonPrimitive }?.contentOrNull
		if (!errMsg.isNullOrBlank()) {
			error("EduPage timetable error: $errMsg")
		}

		val ttItems = rObj["ttitems"] as? JsonArray ?: return emptyList()
		val periods = mutableListOf<Period>()
		ttItems.mapNotNull { it as? JsonObject }.forEach { item ->
			val dateStr = item["date"]?.jsonPrimitive?.contentOrNull
			val itemDate = dateStr?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: startDate
			parseLessonObject(item, itemDate, allElementsByKey, session.dbi)?.let(periods::add)
		}
		return periods
	}

	private fun parseLessonObject(
		lesson: JsonObject,
		date: LocalDate,
		elementsByKey: Map<Pair<Long, ElementType>, Element>,
		dbi: JsonObject,
	): Period? {
		val headerArr = lesson["header"] as? JsonArray
		if (headerArr != null) {
			if (headerArr.isEmpty()) return null
			val cmd = (headerArr.firstOrNull() as? JsonObject)?.get("cmd")?.jsonPrimitive?.contentOrNull
			if (cmd == "addlesson_t") return null
		}

		val startStr = lesson["starttime"]?.jsonPrimitive?.contentOrNull?.replace("24:00", "23:59") ?: return null
		val endStr = lesson["endtime"]?.jsonPrimitive?.contentOrNull?.replace("24:00", "23:59") ?: return null
		val startTime = parseLocalTimeOrNull(startStr) ?: return null
		val endTime = parseLocalTimeOrNull(endStr) ?: return null

		val elements = mutableListOf<Element>()
		lesson["subjectid"]?.jsonPrimitive?.contentOrNull?.toLongOrNull()?.let { sid ->
			findOrCreateElement(sid, ElementType.SUBJECT, elementsByKey, dbi)?.let(elements::add)
		}
		(lesson["classids"] as? JsonArray)?.forEach { el ->
			el.jsonPrimitive.contentOrNull?.toLongOrNull()?.let { cid ->
				findOrCreateElement(cid, ElementType.CLASS, elementsByKey, dbi)?.let(elements::add)
			}
		}
		(lesson["teacherids"] as? JsonArray)?.forEach { el ->
			el.jsonPrimitive.contentOrNull?.toLongOrNull()?.let { tid ->
				findOrCreateElement(tid, ElementType.TEACHER, elementsByKey, dbi)?.let(elements::add)
			}
		}
		(lesson["classroomids"] as? JsonArray)?.forEach { el ->
			el.jsonPrimitive.contentOrNull?.toLongOrNull()?.let { rid ->
				findOrCreateElement(rid, ElementType.ROOM, elementsByKey, dbi)?.let(elements::add)
			}
		}

		val removedFlag = lesson["removed"]?.jsonPrimitive?.booleanOrNull == true ||
			lesson["removed"]?.jsonPrimitive?.contentOrNull == "1"
		val lessonType = lesson["type"]?.jsonPrimitive?.contentOrNull
		val isCancelled = removedFlag || lessonType == "absent" || lessonType == ""
		val isEvent = lessonType == "event" || lessonType == "out" ||
			lesson["main"]?.jsonPrimitive?.booleanOrNull == true
		val hasChanges = (lesson["changes"] as? JsonObject)?.isNotEmpty() == true

		val flags = lesson["flags"] as? JsonObject
		val dp0Note = (flags?.get("dp0") as? JsonObject)?.get("note_wd")?.jsonPrimitive?.contentOrNull
		val eventTitle = (flags?.get("event") as? JsonObject)?.get("name")?.jsonPrimitive?.contentOrNull
			?: lesson["name"]?.jsonPrimitive?.contentOrNull?.takeIf { isEvent && it.isNotBlank() }

		val infoTexts = buildList {
			dp0Note?.takeIf { it.isNotBlank() }?.let {
				add(PeriodInfoText(InfoTextType.LESSON_INFO, it))
			}
			eventTitle?.takeIf { it.isNotBlank() }?.let {
				add(PeriodInfoText(InfoTextType.PERIOD_INFO, it))
			}
		}

		val states = buildList {
			when {
				isCancelled -> add(PeriodState.CANCELLED)
				isEvent || hasChanges -> add(PeriodState.IRREGULAR)
				else -> add(PeriodState.REGULAR)
			}
		}

		val customColor = lesson["colors"]?.let { it as? JsonArray }?.firstOrNull()?.jsonPrimitive?.contentOrNull
		val bgHex = customColor?.takeIf { it.startsWith("#") } ?: "#1565C0"
		val fgHex = "#FFFFFF"

		val onlineUrl = lesson["ol_url"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
		val lessonId = lesson["lid"]?.jsonPrimitive?.contentOrNull?.toLongOrNull()
			?: abs(("$date|$startStr|${elements.firstOrNull()?.id ?: 0}").hashCode().toLong())
		val periodId = abs(("$date|$startStr|$endStr|${elements.joinToString(",") { "${it.type}:${it.id}" }}").hashCode().toLong())

		return Period(
			id = periodId,
			lessonId = lessonId,
			startDateTime = LocalDateTime(date, startTime),
			endDateTime = LocalDateTime(date, endTime),
			foreColor = fgHex,
			backColor = bgHex,
			innerForeColor = fgHex,
			innerBackColor = bgHex,
			infoTexts = infoTexts,
			elements = elements,
			rights = emptyList(),
			states = states,
			attachments = emptyList(),
			homeworks = emptyList<Homework>(),
			exam = null,
			onlinePeriod = onlineUrl != null,
			onlinePeriodLink = onlineUrl,
		)
	}

	private fun findOrCreateElement(
		id: Long,
		type: ElementType,
		elementsByKey: Map<Pair<Long, ElementType>, Element>,
		dbi: JsonObject,
	): Element? {
		elementsByKey[id to type]?.let { return it }
		val groupKey = when (type) {
			ElementType.CLASS -> "classes"
			ElementType.TEACHER -> "teachers"
			ElementType.SUBJECT -> "subjects"
			ElementType.ROOM -> "classrooms"
			ElementType.STUDENT -> "students"
		}
		val rawObj = (dbi[groupKey] as? JsonObject)?.get(id.toString()) as? JsonObject ?: return null
		val short = rawObj["short"]?.jsonPrimitive?.contentOrNull
			?: rawObj["lastname"]?.jsonPrimitive?.contentOrNull
			?: rawObj["name"]?.jsonPrimitive?.contentOrNull
			?: return null
		val longName = rawObj["name"]?.jsonPrimitive?.contentOrNull
			?: listOfNotNull(
				rawObj["firstname"]?.jsonPrimitive?.contentOrNull,
				rawObj["lastname"]?.jsonPrimitive?.contentOrNull,
			).joinToString(" ").ifBlank { short }
		return Element(
			id = id,
			type = type,
			shortName = short,
			longName = longName,
			timetableAllowed = true,
		)
	}

	suspend fun fetchTimeline(
		user: User,
		dateFrom: LocalDate,
	): Pair<List<JsonObject>, JsonObject> {
		val session = ensureSession(user)
		if (EdupageFakeData.isDemoSubdomain(session.subdomain)) {
			return EdupageFakeData.items(todayDate()) to EdupageFakeData.userProps()
		}
		val client = clientFor(user.id)
		val baseUrl = "https://${session.subdomain}.edupage.org"

		val historyResult = runCatching {
			val resp = client.post("$baseUrl/timeline/?module=todo&filterTab=&akcia=getData&filterTab=messages") {
				contentType(ContentType.Application.FormUrlEncoded)
				setBody(EdupageCompression.encodeFormData(mapOf("datefrom" to dateFrom.toString())))
			}
			if (resp.status != HttpStatusCode.OK) {
				error("EduPage timeline returned HTTP ${resp.status.value}")
			}
			val root = json.parseToJsonElement(resp.bodyAsText()).jsonObject
			val items = (root["timelineItems"] as? JsonArray)?.mapNotNull { it as? JsonObject }
				?: error("EduPage timeline missing timelineItems")
			val props = root["timelineUserProps"] as? JsonObject ?: session.userProps
			items to props
		}

		return historyResult.getOrElse {
			session.initialItems to session.userProps
		}
	}

	suspend fun sendTimelineMessage(
		user: User,
		recipientIds: List<Long>,
		content: String,
	): Long {
		val session = ensureSession(user)
		if (EdupageFakeData.isDemoSubdomain(session.subdomain)) {
			return EdupageFakeData.send(recipientIds, content, todayDate())
		}
		val client = clientFor(user.id)
		val baseUrl = "https://${session.subdomain}.edupage.org"

		val recipientsStr = recipientIds.joinToString(";") { id ->
			resolveEdupageRecipientKey(session.dbi, id)
		}
		require(recipientsStr.isNotBlank()) { "At least one valid EduPage recipient must be selected" }

		val encodedBody = EdupageCompression.encodeRequestBody(
			mapOf(
				"selectedUser" to recipientsStr,
				"text" to content,
				"attachements" to "{}",
				"receipt" to "0",
				"typ" to "sprava",
			)
		)

		val response = client.post("$baseUrl/timeline/?=&akcia=createItem&eqav=1&maxEqav=7") {
			contentType(ContentType.Application.FormUrlEncoded)
			header(HttpHeaders.Accept, "*/*")
			setBody(encodedBody)
		}
		val decoded = EdupageCompression.decodeResponse(response.bodyAsText())
		if (decoded == "0" || decoded.isBlank()) {
			error("EduPage rejected message creation")
		}
		val obj = json.parseToJsonElement(decoded).jsonObject
		val changes = obj["changes"] as? JsonArray ?: error("EduPage returned empty changes array")
		val first = changes.firstOrNull() as? JsonObject ?: error("EduPage did not confirm sent message")
		return first["timelineid"]?.jsonPrimitive?.contentOrNull?.toLongOrNull() ?: 0L
	}

	private fun resolveEdupageRecipientKey(dbi: JsonObject, id: Long): String {
		val keyStr = id.toString()
		if ((dbi["teachers"] as? JsonObject)?.containsKey(keyStr) == true) return "Ucitel$keyStr"
		if ((dbi["students"] as? JsonObject)?.containsKey(keyStr) == true) return "Student$keyStr"
		if ((dbi["parents"] as? JsonObject)?.containsKey(keyStr) == true) return "Rodic$keyStr"
		return "Ucitel$keyStr"
	}

	private fun extractUserHomeJson(html: String): String? {
		val idx = html.indexOf("userhome(")
		if (idx < 0) return null
		val afterOpen = html.substring(idx + "userhome(".length)
		val endIdx = afterOpen.indexOf(");")
		val slice = if (endIdx >= 0) afterOpen.substring(0, endIdx) else afterOpen
		return slice.replace("\t", "").replace("\n", "").replace("\r", "").trim()
	}

	private fun extractInlineJson(html: String, prefix: String): JsonObject? {
		val idx = html.indexOf(prefix)
		if (idx < 0) return null
		val after = html.substring(idx + prefix.length).trimStart()
		if (!after.startsWith("{")) return null
		var depth = 0
		var inString = false
		var escaped = false
		for (i in after.indices) {
			val ch = after[i]
			if (escaped) {
				escaped = false
				continue
			}
			if (ch == '\\' && inString) {
				escaped = true
				continue
			}
			if (ch == '"') {
				inString = !inString
				continue
			}
			if (!inString) {
				if (ch == '{') depth++
				else if (ch == '}') {
					depth--
					if (depth == 0) {
						return runCatching { json.parseToJsonElement(after.substring(0, i + 1)).jsonObject }.getOrNull()
					}
				}
			}
		}
		return null
	}

	private fun extractSubdomainFromUrl(url: String): String? = runCatching {
		val host = URI(url).host?.lowercase() ?: return@runCatching null
		if (host.endsWith(".edupage.org")) host.removeSuffix(".edupage.org") else null
	}.getOrNull()

	private fun parseNumericId(rawUserId: String): Long {
		val digits = rawUserId.replace(Regex("[^-0-9]"), "")
		return digits.toLongOrNull() ?: 1L
	}

	private fun parseLocalTimeOrNull(raw: String): LocalTime? {
		val parts = raw.split(":")
		if (parts.size < 2) return null
		val h = parts[0].toIntOrNull()?.coerceIn(0, 23) ?: return null
		val m = parts[1].toIntOrNull()?.coerceIn(0, 59) ?: return null
		return LocalTime(h, m)
	}
}
