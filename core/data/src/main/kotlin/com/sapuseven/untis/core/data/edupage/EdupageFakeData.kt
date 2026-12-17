package com.sapuseven.untis.core.data.edupage

import com.sapuseven.untis.core.model.timetable.Element
import com.sapuseven.untis.core.model.timetable.ElementType
import com.sapuseven.untis.core.model.timetable.Homework
import com.sapuseven.untis.core.model.timetable.InfoTextType
import com.sapuseven.untis.core.model.timetable.Period
import com.sapuseven.untis.core.model.timetable.PeriodInfoText
import com.sapuseven.untis.core.model.timetable.PeriodState
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.plus
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.util.concurrent.atomic.AtomicLong

/**
 * Fully offline, synthetic EduPage account used by the "EduPage Test Mode" login button.
 * Nothing here talks to the network; every screen (timetable, Info Center, messages) is fed from this.
 */
object EdupageFakeData {
	const val DEMO_SUBDOMAIN = "demo"
	const val STUDENT_ID = 1000L
	const val STUDENT_NAME = "Alex Novak"

	fun isDemoSubdomain(subdomain: String): Boolean = subdomain.equals(DEMO_SUBDOMAIN, ignoreCase = true)

	private data class Person(val id: Long, val first: String, val last: String, val short: String)
	private data class Named(val id: Long, val short: String, val name: String, val color: String = "#1565C0")

	private val teachers = listOf(
		Person(101, "Eva", "Novotná", "NOV"),
		Person(102, "Martin", "Kovář", "KOV"),
		Person(103, "Lucie", "Dvořáková", "DVO"),
		Person(104, "Tomáš", "Svoboda", "SVO"),
		Person(105, "Hana", "Horáková", "HOR"),
	)
	private val subjects = listOf(
		Named(11, "MAT", "Mathematics", "#1E88E5"),
		Named(12, "ENG", "English", "#8E24AA"),
		Named(13, "PHY", "Physics", "#00897B"),
		Named(14, "HIS", "History", "#F4511E"),
		Named(15, "CHE", "Chemistry", "#7CB342"),
		Named(16, "PE", "Physical Education", "#FB8C00"),
		Named(17, "CS", "Computer Science", "#3949AB"),
	)
	private val rooms = listOf(
		Named(21, "A101", "Classroom A101"),
		Named(22, "A102", "Classroom A102"),
		Named(23, "LAB1", "Physics Lab"),
		Named(24, "GYM", "Gymnasium"),
		Named(25, "IT1", "Computer Room"),
	)
	private val classmates = listOf(
		Person(1001, "Sofia", "Marek", "SM"),
		Person(1002, "Jakub", "Dostál", "JD"),
		Person(1003, "Nela", "Beneš", "NB"),
	)
	private const val CLASS_ID = 31L

	/** (weekday 1..5) -> list of (period 1..8, subject, teacher, room) */
	private val template: Map<Int, List<List<Long>>> = mapOf(
		1 to listOf(listOf(1, 11, 101, 21), listOf(2, 12, 102, 22), listOf(3, 13, 103, 23), listOf(4, 14, 104, 21), listOf(6, 16, 105, 24)),
		2 to listOf(listOf(1, 12, 102, 22), listOf(2, 11, 101, 21), listOf(3, 15, 103, 23), listOf(5, 17, 104, 25), listOf(6, 17, 104, 25)),
		3 to listOf(listOf(1, 13, 103, 23), listOf(2, 14, 104, 21), listOf(3, 11, 101, 21), listOf(4, 12, 102, 22), listOf(5, 16, 105, 24)),
		4 to listOf(listOf(1, 11, 101, 21), listOf(2, 15, 103, 23), listOf(3, 12, 102, 22), listOf(4, 13, 103, 23), listOf(6, 14, 104, 21)),
		5 to listOf(listOf(1, 12, 102, 22), listOf(2, 11, 101, 21), listOf(3, 14, 104, 21), listOf(4, 16, 105, 24), listOf(5, 13, 103, 23)),
	)
	private val bells = listOf(
		"1" to ("08:00" to "08:45"), "2" to ("08:55" to "09:40"), "3" to ("10:00" to "10:45"),
		"4" to ("10:55" to "11:40"), "5" to ("11:50" to "12:35"), "6" to ("12:45" to "13:30"),
		"7" to ("13:40" to "14:25"), "8" to ("14:35" to "15:20"),
	)

	private fun el(type: ElementType, id: Long): Element = when (type) {
		ElementType.SUBJECT -> subjects.first { it.id == id }.let { Element(id = it.id, type = type, shortName = it.short, longName = it.name, timetableAllowed = true) }
		ElementType.ROOM -> rooms.first { it.id == id }.let { Element(id = it.id, type = type, shortName = it.short, longName = it.name, timetableAllowed = true) }
		ElementType.TEACHER -> teachers.first { it.id == id }.let { Element(id = it.id, type = type, shortName = it.short, longName = "${it.first} ${it.last}", timetableAllowed = true) }
		ElementType.CLASS -> Element(id = CLASS_ID, type = type, shortName = "10A", longName = "10A", timetableAllowed = true)
		else -> Element(id = id, type = type, shortName = STUDENT_NAME, longName = STUDENT_NAME, timetableAllowed = true)
	}

	fun dbi(): JsonObject = buildJsonObject {
		put("classes", buildJsonObject { put(CLASS_ID.toString(), buildJsonObject { put("short", "10A"); put("name", "10A") }) })
		put("subjects", buildJsonObject { subjects.forEach { put(it.id.toString(), buildJsonObject { put("short", it.short); put("name", it.name) }) } })
		put("classrooms", buildJsonObject { rooms.forEach { put(it.id.toString(), buildJsonObject { put("short", it.short); put("name", it.name) }) } })
		put("teachers", buildJsonObject {
			teachers.forEach {
				put(it.id.toString(), buildJsonObject { put("firstname", it.first); put("lastname", it.last); put("short", it.short) })
			}
		})
		put("students", buildJsonObject {
			put(STUDENT_ID.toString(), buildJsonObject { put("firstname", "Alex"); put("lastname", "Novak") })
			classmates.forEach { put(it.id.toString(), buildJsonObject { put("firstname", it.first); put("lastname", it.last) }) }
		})
		put("zvonenia", buildJsonArray {
			bells.forEach { (id, range) ->
				add(buildJsonObject { put("id", id); put("name", id); put("starttime", range.first); put("endtime", range.second) })
			}
		})
	}

	private fun ts(date: LocalDate, hour: Int, minute: Int = 0): String =
		"%s %02d:%02d:00".format(date.toString(), hour, minute)

	private fun item(
		id: Long, typ: String, owner: String, text: String, date: LocalDate, hour: Int,
		due: LocalDate? = null, dueHour: Int = 9, subjectId: Long? = null, recipient: String? = null,
		title: String? = null, reaction: String? = null,
	): JsonObject = buildJsonObject {
		put("timelineid", id.toString())
		put("typ", typ)
		put("vlastnik_meno", owner)
		put("text", text)
		put("timestamp", ts(date, hour))
		put("cas_pridania", ts(date, hour))
		if (due != null) put("cas_udalosti", ts(due, dueHour))
		if (recipient != null) put("user_meno", recipient)
		if (reaction != null) put("reakcia_na", reaction)
		put("data", buildJsonObject {
			if (subjectId != null) put("predmetid", subjectId.toString())
			if (title != null) put("nazov", title)
			put("messageContent", text)
		})
	}

	fun timelineItems(today: LocalDate): List<JsonObject> {
		fun d(offset: Int) = today.plus(DatePeriod(days = offset))
		val nov = "Eva Novotná"
		val kov = "Martin Kovář"
		val dvo = "Lucie Dvořáková"
		val hor = "Hana Horáková"
		return listOf(
			item(9001, "news", "School Office", "Parent–teacher evenings take place next Thursday from 16:00. Please sign up via the school office.", d(-1), 8),
			item(9002, "news", "Principal", "Reminder: the school will be closed for the winter break starting December 23rd. Happy holidays!", d(-3), 12),
			item(9003, "genotif", "EduPage", "Your timetable for this week has been updated.", d(0), 7),

			item(9101, "sprava", kov, "Hi Alex,\nGreat job on the presentation yesterday! Please send me the slides by Friday.", d(-1), 15, recipient = STUDENT_NAME),
			item(9102, "sprava", nov, "Math homework for Monday: exercises 4–9 on page 88. Bring your calculators to class.", d(-2), 9, recipient = STUDENT_NAME),
			item(9103, "sprava", hor, "PE: Please remember your indoor shoes on Wednesday.", d(-4), 13, recipient = STUDENT_NAME),
			item(9104, "sprava", STUDENT_NAME, "Hello Mr. Kovář,\nI will send the slides tomorrow morning. Thank you!", d(-1), 16, recipient = kov, reaction = "9101"),

			item(9201, "homework", nov, "Mathematics: exercises 4–9 on page 88.", d(-2), 9, due = d(2), subjectId = 11, title = "Exercises p. 88"),
			item(9202, "homework", kov, "English: write a 150 word essay about your dream holiday.", d(-1), 11, due = d(4), subjectId = 12, title = "Holiday essay"),
			item(9203, "homework", dvo, "Physics: finish the lab report on pendulum motion.", d(-5), 10, due = d(1), subjectId = 13, title = "Lab report"),

			item(9301, "bexam", nov, "Written test: quadratic equations.", d(-7), 8, due = d(3), dueHour = 8, subjectId = 11, title = "Test: Quadratic equations"),
			item(9302, "oexam", "Svoboda", "Oral exam: The Cold War.", d(-6), 8, due = d(8), dueHour = 10, subjectId = 14, title = "Oral exam: Cold War"),

			item(9401, "student_absent", "School Office", "Absent: Mathematics (1st period).", d(-6), 8, due = d(-6), dueHour = 8),
			item(9402, "ospravedlnenka", "School Office", "Excused: doctor's appointment.", d(-6), 14, due = d(-6), dueHour = 8),

			item(9501, "konzultaciemsg", nov, "Office hour with Ms. Novotná in room A101.", d(-1), 8, due = d(5), dueHour = 14),
		)
	}

	fun userProps(): JsonObject = buildJsonObject {
		put("9203", buildJsonObject { put("doneMaxCas", "2000-01-01 00:00:00") })
	}

	fun displayStartYear(today: LocalDate): Int = if (today.monthNumber >= 9) today.year else today.year - 1

	fun periods(startDate: LocalDate, endDate: LocalDate): List<Period> {
		val result = mutableListOf<Period>()
		var date = startDate
		var guard = 0
		while (date <= endDate && guard++ < 62) {
			val dow = date.dayOfWeek.ordinal + 1 // Mon = 1
			val weekOfYear = (date.dayOfYear - 1) / 7
			template[dow]?.forEach { row ->
				val (idx, subjId, teacherId, roomId) = row
				val bell = bells[idx.toInt() - 1].second
				val start = LocalTime.parse(bell.first)
				val end = LocalTime.parse(bell.second)
				val subject = subjects.first { it.id == subjId }
				val state: PeriodState = when {
					dow == 3 && idx == 3L -> PeriodState.CANCELLED
					dow == 4 && idx == 2L -> PeriodState.IRREGULAR
					dow == 5 && idx == 1L && weekOfYear % 2 == 0 -> PeriodState.IRREGULAR
					else -> PeriodState.REGULAR
				}
				val info = buildList {
					if (state == PeriodState.CANCELLED) add(PeriodInfoText(InfoTextType.LESSON_INFO, "Teacher ill, class cancelled"))
					if (dow == 4 && idx == 2L) add(PeriodInfoText(InfoTextType.LESSON_INFO, "Substitution: Ms. Dvořáková, lab moved to A102"))
					if (dow == 2 && idx == 1L) add(PeriodInfoText(InfoTextType.PERIOD_INFO, "Written test"))
				}
				val elements = listOf(
					el(ElementType.SUBJECT, subjId),
					el(ElementType.CLASS, CLASS_ID),
					el(ElementType.TEACHER, teacherId),
					el(ElementType.ROOM, roomId),
				)
				val online = dow == 5 && idx == 5L
				result += Period(
					id = (date.toEpochDays().toLong() * 100) + idx,
					lessonId = subjId * 10 + dow,
					startDateTime = LocalDateTime(date, start),
					endDateTime = LocalDateTime(date, end),
					foreColor = "#FFFFFF",
					backColor = subject.color,
					innerForeColor = "#FFFFFF",
					innerBackColor = subject.color,
					infoTexts = info,
					elements = elements,
					rights = emptyList(),
					states = listOf(state),
					attachments = emptyList(),
					homeworks = emptyList<Homework>(),
					exam = null,
					onlinePeriod = online,
					onlinePeriodLink = if (online) "https://meet.example.org/demo-class" else null,
				)
			}
			date = date.plus(DatePeriod(days = 1))
		}
		return result
	}

	private val sentCounter = AtomicLong(9900)
	private val sentItems = java.util.Collections.synchronizedList(mutableListOf<JsonObject>())

	fun items(today: LocalDate): List<JsonObject> = timelineItems(today) + synchronized(sentItems) { sentItems.toList() }

	/** Stores a sent message in memory so it appears in "Sent" and can be replied to. */
	fun send(recipientIds: List<Long>, text: String, today: LocalDate): Long {
		val id = sentCounter.incrementAndGet()
		val names = recipientIds.mapNotNull { rid ->
			teachers.firstOrNull { it.id == rid }?.let { "${it.first} ${it.last}" }
				?: classmates.firstOrNull { it.id == rid }?.let { "${it.first} ${it.last}" }
		}.joinToString(", ").ifBlank { "Eva Novotná" }
		sentItems += item(id, "sprava", STUDENT_NAME, text, today, 12, recipient = names)
		return id
	}

	fun clearSent() = sentItems.clear()
}
