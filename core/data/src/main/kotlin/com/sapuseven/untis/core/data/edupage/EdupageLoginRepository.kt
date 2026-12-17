package com.sapuseven.untis.core.data.edupage

import com.sapuseven.untis.core.api.mobile.model.untis.MasterData
import com.sapuseven.untis.core.api.mobile.model.untis.masterdata.Klasse
import com.sapuseven.untis.core.api.mobile.model.untis.masterdata.Room
import com.sapuseven.untis.core.api.mobile.model.untis.masterdata.SchoolYear
import com.sapuseven.untis.core.api.mobile.model.untis.masterdata.Subject
import com.sapuseven.untis.core.api.mobile.model.untis.masterdata.Teacher
import com.sapuseven.untis.core.api.mobile.model.untis.masterdata.TimeGrid as ApiTimeGrid
import com.sapuseven.untis.core.api.mobile.model.untis.masterdata.timegrid.Day
import com.sapuseven.untis.core.api.mobile.model.untis.masterdata.timegrid.Unit
import com.sapuseven.untis.core.database.dao.UserDao
import com.sapuseven.untis.core.domain.exception.LoginException
import com.sapuseven.untis.core.domain.repository.LoginRepository
import com.sapuseven.untis.core.domain.repository.UserRepository
import com.sapuseven.untis.core.model.timetable.Element
import com.sapuseven.untis.core.model.timetable.ElementType
import com.sapuseven.untis.core.model.timetable.School
import com.sapuseven.untis.core.model.timetable.SchoolApi
import com.sapuseven.untis.core.model.timetable.TimeGrid
import com.sapuseven.untis.core.model.timetable.TimeGridDay
import com.sapuseven.untis.core.model.timetable.TimeGridUnit
import com.sapuseven.untis.core.model.user.User
import com.sapuseven.untis.core.model.user.UserCredentials
import com.sapuseven.untis.core.model.user.UserRight
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonPrimitive
import javax.inject.Inject

class EdupageLoginRepository @Inject constructor(
	private val userDao: UserDao,
	private val edupageClient: EdupageClient,
	private val userRepository: UserRepository,
) : LoginRepository {
	override suspend fun getAppSharedSecret(
		apiUrl: String,
		username: String?,
		password: String?,
		secondFactor: String?,
	): Result<String> = runCatching {
		val cleanPassword = password?.takeIf { it.isNotEmpty() }
			?: throw LoginException(LoginException.Type.UNKNOWN, "EduPage password is required")
		cleanPassword
	}

	override suspend fun persistUser(
		existingUserId: Long?,
		displayName: String?,
		school: School,
		credentials: UserCredentials?,
	): Result<Long> = runCatching {
		val creds = credentials
			?: if (edupageClient.normalizeSubdomain(school.name) == EdupageFakeData.DEMO_SUBDOMAIN) {
				UserCredentials("demo", "demo")
			} else {
				throw LoginException(LoginException.Type.UNKNOWN, "Anonymous mode is not supported on EduPage; please sign in.")
			}
		val subdomain = edupageClient.normalizeSubdomain(school.name.ifBlank { school.api.base })
		val session = edupageClient.authenticateAndFetchSession(
			subdomainInput = subdomain,
			username = creds.user,
			password = creds.key,
			cacheForUserId = existingUserId?.takeIf { it > 0L },
		)

		val finalBase = "https://${session.subdomain}.edupage.org"
		val finalSchool = School(
			name = session.subdomain,
			displayName = "${session.subdomain}.edupage.org",
			address = school.address ?: "EduPage Cloud",
			api = SchoolApi(
				base = finalBase,
				jsonRpc = finalBase,
				rest = finalBase,
				restAuth = finalBase,
			),
		)

		val (domainTimeGrid, apiTimeGrid) = buildTimeGrids(session.dbi)
		val elementType = when {
			session.isTeacher -> ElementType.TEACHER
			else -> ElementType.STUDENT
		}
		val personalId = session.selectedChildId ?: session.numericUserId

		val user = User(
			id = existingUserId ?: 0L,
			name = session.displayName,
			displayName = displayName?.takeIf { it.isNotBlank() } ?: session.displayName,
			school = finalSchool,
			credentials = creds,
			element = Element.personal(personalId, elementType, session.displayName),
			rights = UserRight.entries.toList(),
			timeGrid = domainTimeGrid,
			classIds = emptyList(),
		)

		val savedUserId = userRepository.updateUser(user)
		val masterData = buildMasterData(session, apiTimeGrid)
		userDao.deleteMasterData(savedUserId)
		userDao.insertMasterData(savedUserId, masterData)
		savedUserId
	}

	private fun buildMasterData(session: EdupageClient.EdupageSession, apiTimeGrid: ApiTimeGrid): MasterData {
		val dbi = session.dbi
		val classes = parseDbiMap(dbi["classes"] as? JsonObject) { id, obj ->
			val short = obj["short"]?.jsonPrimitive?.contentOrNull.orEmpty()
			val name = obj["name"]?.jsonPrimitive?.contentOrNull ?: short
			Klasse(id = id, name = short.ifBlank { name }, longName = name, active = true, displayable = true)
		}
		val subjects = parseDbiMap(dbi["subjects"] as? JsonObject) { id, obj ->
			val short = obj["short"]?.jsonPrimitive?.contentOrNull.orEmpty()
			val name = obj["name"]?.jsonPrimitive?.contentOrNull ?: short
			Subject(id = id, name = short.ifBlank { name }, longName = name, active = true, displayAllowed = true)
		}
		val rooms = parseDbiMap(dbi["classrooms"] as? JsonObject) { id, obj ->
			val short = obj["short"]?.jsonPrimitive?.contentOrNull.orEmpty()
			val name = obj["name"]?.jsonPrimitive?.contentOrNull ?: short
			Room(id = id, name = short.ifBlank { name }, longName = name, active = true, displayAllowed = true)
		}
		val teachers = parseDbiMap(dbi["teachers"] as? JsonObject) { id, obj ->
			val first = obj["firstname"]?.jsonPrimitive?.contentOrNull.orEmpty()
			val last = obj["lastname"]?.jsonPrimitive?.contentOrNull.orEmpty()
			val short = obj["short"]?.jsonPrimitive?.contentOrNull?.takeIf { it.isNotBlank() }
				?: "$first $last".trim()
			Teacher(
				id = id,
				name = short,
				firstName = first,
				lastName = last,
				active = true,
				displayAllowed = true,
			)
		}
		val schoolYear = SchoolYear(
			id = session.schoolYear.toLong(),
			name = "${session.schoolYear}/${session.schoolYear + 1}",
			startDate = session.schoolYearStart,
			endDate = session.schoolYearEnd,
		)
		return MasterData(
			timeStamp = System.currentTimeMillis(),
			absenceReasons = emptyList(),
			departments = emptyList(),
			duties = emptyList(),
			eventReasons = emptyList(),
			eventReasonGroups = emptyList(),
			excuseStatuses = emptyList(),
			holidays = emptyList(),
			klassen = classes,
			rooms = rooms,
			subjects = subjects,
			teachers = teachers,
			teachingMethods = emptyList(),
			schoolyears = listOf(schoolYear),
			timeGrid = apiTimeGrid,
		)
	}

	private inline fun <T> parseDbiMap(
		group: JsonObject?,
		mapper: (Long, JsonObject) -> T,
	): List<T> {
		if (group == null) return emptyList()
		return group.entries.mapNotNull { (key, value) ->
			val id = key.toLongOrNull() ?: return@mapNotNull null
			val obj = value as? JsonObject ?: return@mapNotNull null
			mapper(id, obj)
		}
	}

	private fun buildTimeGrids(dbi: JsonObject): Pair<TimeGrid, ApiTimeGrid> {
		val bells = (dbi["zvonenia"] as? JsonArray)
			?.mapNotNull { item ->
				val obj = item as? JsonObject ?: return@mapNotNull null
				val id = obj["id"]?.jsonPrimitive?.contentOrNull ?: ""
				val name = obj["name"]?.jsonPrimitive?.contentOrNull ?: id
				val start = parseTimeOrNull(obj["starttime"]?.jsonPrimitive?.contentOrNull) ?: return@mapNotNull null
				val end = parseTimeOrNull(obj["endtime"]?.jsonPrimitive?.contentOrNull) ?: return@mapNotNull null
				Triple(name.ifBlank { id }, start, end)
			}
			.orEmpty()

		val units = if (bells.isNotEmpty()) {
			bells.map { (label, s, e) -> TimeGridUnit(label, s, e) }
		} else {
			(8..15).map { h ->
				TimeGridUnit((h - 7).toString(), LocalTime(h, 0), LocalTime(h, 45))
			}
		}

		val days = (1..5).map { TimeGridDay(DayOfWeek(it), units) }
		val domainGrid = TimeGrid(days)
		val apiGrid = ApiTimeGrid(
			days = (1..5).map { dayIdx ->
				Day(
					day = DayOfWeek(dayIdx),
					units = units.map { u -> Unit(u.label, u.startTime, u.endTime) },
				)
			}
		)
		return domainGrid to apiGrid
	}

	private fun parseTimeOrNull(raw: String?): LocalTime? {
		if (raw.isNullOrBlank()) return null
		val parts = raw.split(":")
		if (parts.size < 2) return null
		val h = parts[0].toIntOrNull()?.coerceIn(0, 23) ?: return null
		val m = parts[1].toIntOrNull()?.coerceIn(0, 59) ?: return null
		return LocalTime(h, m)
	}
}
