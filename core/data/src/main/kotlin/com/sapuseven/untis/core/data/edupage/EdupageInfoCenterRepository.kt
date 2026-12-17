package com.sapuseven.untis.core.data.edupage

import com.sapuseven.untis.core.database.dao.ExcuseDao
import com.sapuseven.untis.core.database.entity.ExcuseStatusEntity
import com.sapuseven.untis.core.data.mapper.toDomain
import com.sapuseven.untis.core.domain.repository.ElementRepository
import com.sapuseven.untis.core.domain.repository.InfoCenterRepository
import com.sapuseven.untis.core.model.absences.Absence
import com.sapuseven.untis.core.model.absences.Excuse
import com.sapuseven.untis.core.model.messages.MessageOfDay
import com.sapuseven.untis.core.model.officehours.OfficeHour
import com.sapuseven.untis.core.model.officehours.OfficeHourRegistrationInfo
import com.sapuseven.untis.core.model.timetable.Element
import com.sapuseven.untis.core.model.timetable.ElementType
import com.sapuseven.untis.core.model.timetable.Exam
import com.sapuseven.untis.core.model.timetable.Homework
import com.sapuseven.untis.core.model.user.User
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Clock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.todayIn
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EdupageInfoCenterRepository @Inject constructor(
	private val edupageClient: EdupageClient,
	private val elementRepository: ElementRepository,
	private val excuseDao: ExcuseDao,
	private val json: Json,
) : InfoCenterRepository {
	private val examTypes = setOf("bexam", "oexam", "rexam", "pexam", "sexam", "testing", "testme")
	private val homeworkTypes = setOf("homework", "etesthw")

	override fun getMessagesOfDay(user: User, day: LocalDate): Flow<List<MessageOfDay>> = flow {
		val (items, _) = edupageClient.fetchTimeline(user, day.minus(DatePeriod(days = 14)))
		val news = items.mapNotNull { obj ->
			val typ = obj["typ"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
			if (typ != "news" && typ != "genotif") return@mapNotNull null
			val id = obj["timelineid"]?.jsonPrimitive?.contentOrNull?.toLongOrNull() ?: return@mapNotNull null
			val author = obj["vlastnik_meno"]?.jsonPrimitive?.contentOrNull.orEmpty()
			val text = extractItemText(obj)
			MessageOfDay(
				id = id,
				subject = author.ifBlank { "EduPage Notice" },
				body = text,
				attachments = emptyList(),
			)
		}
		emit(news)
	}.flowOn(Dispatchers.IO)

	override fun getExams(user: User, params: InfoCenterRepository.EventsParams): Flow<List<Exam>> = flow {
		val elements = elementRepository.getAllElements().associateBy { it.id to it.type }
		val (items, _) = edupageClient.fetchTimeline(user, params.startDate.minus(DatePeriod(days = 30)))
		val exams = items.mapNotNull { obj ->
			val typ = obj["typ"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
			if (typ !in examTypes) return@mapNotNull null
			val id = obj["timelineid"]?.jsonPrimitive?.contentOrNull?.toLongOrNull() ?: return@mapNotNull null
			val dataObj = parseDataObject(obj)
			val eventTime = parseEdupageDateTime(obj["cas_udalosti"]?.jsonPrimitive?.contentOrNull)
				?: parseEdupageDateTime(obj["timestamp"]?.jsonPrimitive?.contentOrNull)
				?: LocalDateTime(params.startDate, LocalTime(9, 0))
			val subjectId = dataObj?.get("predmetid")?.jsonPrimitive?.contentOrNull?.toLongOrNull()
			val subject = subjectId?.let { elements[it to ElementType.SUBJECT] }
			val title = dataObj?.get("nazov")?.jsonPrimitive?.contentOrNull
				?: extractItemText(obj).lineSequence().firstOrNull()
				?: typ.uppercase()
			Exam(
				id = id,
				type = typ,
				name = title,
				text = extractItemText(obj),
				startDateTime = eventTime,
				endDateTime = LocalDateTime(eventTime.date, LocalTime((eventTime.hour + 1).coerceAtMost(23), eventTime.minute)),
				subject = subject,
			)
		}
		emit(exams)
	}.flowOn(Dispatchers.IO)

	override fun getHomework(user: User, params: InfoCenterRepository.EventsParams): Flow<List<Homework>> = flow {
		val elements = elementRepository.getAllElements().associateBy { it.id to it.type }
		val (items, userProps) = edupageClient.fetchTimeline(user, params.startDate.minus(DatePeriod(days = 45)))
		val homeworks = items.mapNotNull { obj ->
			val typ = obj["typ"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
			if (typ !in homeworkTypes) return@mapNotNull null
			val idStr = obj["timelineid"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
			val id = idStr.toLongOrNull() ?: return@mapNotNull null
			val dataObj = parseDataObject(obj)
			val created = parseEdupageDateTime(obj["cas_pridania"]?.jsonPrimitive?.contentOrNull)
				?: parseEdupageDateTime(obj["timestamp"]?.jsonPrimitive?.contentOrNull)
			val due = parseEdupageDateTime(obj["cas_udalosti"]?.jsonPrimitive?.contentOrNull)
			val props = userProps[idStr] as? JsonObject
			val completed = !props?.get("doneMaxCas")?.jsonPrimitive?.contentOrNull.isNullOrBlank()
			val subjectId = dataObj?.get("predmetid")?.jsonPrimitive?.contentOrNull?.toLongOrNull()
			Homework(
				id = id,
				text = extractItemText(obj),
				subject = subjectId?.let { elements[it to ElementType.SUBJECT] },
				startDate = created?.date ?: params.startDate,
				endDate = due?.date ?: params.endDate,
				attachments = emptyList(),
				completed = completed,
			)
		}
		emit(homeworks)
	}.flowOn(Dispatchers.IO)

	override fun getAbsences(user: User, params: InfoCenterRepository.AbsencesParams): Flow<List<Absence>> = flow {
		val (items, _) = edupageClient.fetchTimeline(user, params.startDate)
		val absences = items.mapNotNull { obj ->
			val typ = obj["typ"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
			if (typ != "student_absent" && typ != "ospravedlnenka") return@mapNotNull null
			val id = obj["timelineid"]?.jsonPrimitive?.contentOrNull?.toLongOrNull() ?: return@mapNotNull null
			val dt = parseEdupageDateTime(obj["cas_udalosti"]?.jsonPrimitive?.contentOrNull)
				?: parseEdupageDateTime(obj["timestamp"]?.jsonPrimitive?.contentOrNull)
				?: LocalDateTime(params.startDate, LocalTime(8, 0))
			val excused = typ == "ospravedlnenka"
			Absence(
				id = id,
				text = extractItemText(obj),
				absentStudent = user.element,
				absentClass = null,
				startDateTime = dt,
				endDateTime = LocalDateTime(dt.date, LocalTime((dt.hour + 1).coerceAtMost(23), dt.minute)),
				owner = true,
				absenceReason = obj["vlastnik_meno"]?.jsonPrimitive?.contentOrNull.orEmpty(),
				excuse = Excuse(
					id = id,
					text = if (excused) "Excused (EduPage)" else "Unexcused",
					excused = excused,
					active = true,
				),
			)
		}
		emit(absences)
	}.flowOn(Dispatchers.IO)

	override fun getExcuses(user: User): Flow<List<Excuse>> =
		excuseDao.getByUserId(user.id).map { it.map(ExcuseStatusEntity::toDomain) }

	override fun getOfficeHours(user: User, params: InfoCenterRepository.OfficeHoursParams): Flow<List<OfficeHour>> = flow {
		val today = Clock.System.todayIn(TimeZone.currentSystemDefault())
		val (items, _) = edupageClient.fetchTimeline(user, today.minus(DatePeriod(days = 30)))
		val consultations = items.mapNotNull { obj ->
			val typ = obj["typ"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null
			if (typ != "konzultaciemsg") return@mapNotNull null
			val id = obj["timelineid"]?.jsonPrimitive?.contentOrNull?.toLongOrNull() ?: return@mapNotNull null
			val dt = parseEdupageDateTime(obj["cas_udalosti"]?.jsonPrimitive?.contentOrNull)
				?: parseEdupageDateTime(obj["timestamp"]?.jsonPrimitive?.contentOrNull)
				?: LocalDateTime(today, LocalTime(14, 0))
			val teacherName = obj["vlastnik_meno"]?.jsonPrimitive?.contentOrNull.orEmpty().ifBlank { "EduPage Teacher" }
			OfficeHour(
				id = id,
				teacher = Element(id = id, type = ElementType.TEACHER, shortName = teacherName, longName = teacherName, timetableAllowed = false),
				startDateTime = dt,
				endDateTime = LocalDateTime(dt.date, LocalTime((dt.hour + 1).coerceAtMost(23), dt.minute)),
				displayNameRooms = extractItemText(obj).take(80),
				registrationInfo = OfficeHourRegistrationInfo(
					registrationPossible = false,
					registered = false,
					email = null,
					phone = null,
				),
			)
		}
		emit(consultations)
	}.flowOn(Dispatchers.IO)

	private fun parseDataObject(obj: JsonObject): JsonObject? {
		val raw = obj["data"] ?: return null
		if (raw is JsonObject) return raw
		val str = raw.jsonPrimitive.contentOrNull ?: return null
		return runCatching { json.parseToJsonElement(str) as? JsonObject }.getOrNull()
	}

	private fun extractItemText(obj: JsonObject): String {
		val dataObj = parseDataObject(obj)
		val direct = obj["text"]?.jsonPrimitive?.contentOrNull.orEmpty()
		if (direct.isNotBlank()) return direct
		return dataObj?.get("messageContent")?.jsonPrimitive?.contentOrNull
			?: dataObj?.get("nazov")?.jsonPrimitive?.contentOrNull
			?: ""
	}

	private fun parseEdupageDateTime(raw: String?): LocalDateTime? {
		if (raw.isNullOrBlank()) return null
		val normalized = raw.trim().replace(" ", "T")
		return runCatching { LocalDateTime.parse(normalized) }.getOrNull()
	}
}
