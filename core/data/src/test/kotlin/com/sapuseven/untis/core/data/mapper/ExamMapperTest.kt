package com.sapuseven.untis.core.data.mapper

import com.sapuseven.untis.core.api.mobile.model.untis.enumeration.ElementType as ApiElementType
import com.sapuseven.untis.core.api.mobile.model.untis.enumeration.PeriodState
import com.sapuseven.untis.core.api.mobile.model.untis.timetable.Period
import com.sapuseven.untis.core.api.mobile.model.untis.timetable.PeriodElement
import com.sapuseven.untis.core.api.mobile.model.untis.timetable.PeriodExam
import com.sapuseven.untis.core.api.mobile.model.untis.timetable.PeriodText
import com.sapuseven.untis.core.model.timetable.Element
import com.sapuseven.untis.core.model.timetable.ElementKey
import com.sapuseven.untis.core.model.timetable.ElementType
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull

internal class ExamMapperTest {
	@Test
	fun periodToDomain_mapsPeriodExamWithoutNotImplementedError() {
		val subject = Element(1L, ElementType.SUBJECT, "MAT", "Mathematics", timetableAllowed = true)
		val clazz = Element(2L, ElementType.CLASS, "10A", "Class 10A", timetableAllowed = true)
		val room = Element(3L, ElementType.ROOM, "204", "Room 204", timetableAllowed = true)
		val teacher = Element(4L, ElementType.TEACHER, "MUE", "Mueller", timetableAllowed = true)

		val allElements = mapOf(
			ElementKey(1L, ElementType.SUBJECT) to subject,
			ElementKey(2L, ElementType.CLASS) to clazz,
			ElementKey(3L, ElementType.ROOM) to room,
			ElementKey(4L, ElementType.TEACHER) to teacher,
		)

		val start = LocalDateTime(2026, 11, 25, 8, 0)
		val end = LocalDateTime(2026, 11, 25, 9, 30)

		val apiPeriod = Period(
			id = 42L,
			lessonId = 99L,
			startDateTime = start,
			endDateTime = end,
			foreColor = "#000000",
			backColor = "#FFFFFF",
			innerForeColor = "#000000",
			innerBackColor = "#FFFFFF",
			text = PeriodText(lesson = "", substitution = "", info = ""),
			elements = listOf(
				PeriodElement(ApiElementType.SUBJECT, 1L, 1L),
				PeriodElement(ApiElementType.CLASS, 2L, 2L),
				PeriodElement(ApiElementType.ROOM, 3L, 3L),
				PeriodElement(ApiElementType.TEACHER, 4L, 4L),
			),
			can = emptyList(),
			`is` = listOf(PeriodState.EXAM),
			homeWorks = emptyList(),
			exam = PeriodExam(
				id = 777L,
				examtype = "Klausur",
				name = "Math Exam 1",
				text = "Chapters 1-3",
			),
		)

		val domain = apiPeriod.toDomain(allElements)
		val mappedExam = assertNotNull(domain.exam)
		assertEquals(777L, mappedExam.id)
		assertEquals("Klausur", mappedExam.type)
		assertEquals("Math Exam 1", mappedExam.name)
		assertEquals("Chapters 1-3", mappedExam.text)
		assertEquals(start, mappedExam.startDateTime)
		assertEquals(end, mappedExam.endDateTime)
		assertEquals(subject, mappedExam.subject)
		assertEquals(listOf(clazz), mappedExam.classes)
		assertEquals(listOf(room), mappedExam.rooms)
		assertEquals(listOf(teacher), mappedExam.teachers)
	}
}
