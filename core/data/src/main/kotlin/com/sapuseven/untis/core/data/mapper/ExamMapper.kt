package com.sapuseven.untis.core.data.mapper

import com.sapuseven.untis.core.api.mobile.model.untis.classreg.Exam
import com.sapuseven.untis.core.api.mobile.model.untis.timetable.PeriodExam
import com.sapuseven.untis.core.model.timetable.Element
import com.sapuseven.untis.core.model.timetable.ElementKey
import com.sapuseven.untis.core.model.timetable.ElementType
import kotlinx.datetime.LocalDateTime
import com.sapuseven.untis.core.model.timetable.Exam as DomainExam

internal fun PeriodExam.toDomain(
	startDateTime: LocalDateTime,
	endDateTime: LocalDateTime,
	elements: List<Element> = emptyList(),
) = DomainExam(
	id = id,
	type = examtype,
	name = name,
	text = text,
	startDateTime = startDateTime,
	endDateTime = endDateTime,
	subject = elements.firstOrNull { it.type == ElementType.SUBJECT && !it.replaced }
		?: elements.firstOrNull { it.type == ElementType.SUBJECT },
	classes = elements.filter { it.type == ElementType.CLASS && !it.replaced },
	rooms = elements.filter { it.type == ElementType.ROOM && !it.replaced },
	teachers = elements.filter { it.type == ElementType.TEACHER && !it.replaced },
)

internal fun Exam.toDomain(
	allElements: Map<ElementKey, Element>
) = DomainExam(
	id = id,
	type = examType,
	startDateTime = startDateTime,
	endDateTime = endDateTime,
	subject = allElements[ElementKey(subjectId, ElementType.SUBJECT)],
	classes = klasseIds.mapNotNull { allElements[ElementKey(it, ElementType.CLASS)] },
	rooms = roomIds.mapNotNull { allElements[ElementKey(it, ElementType.ROOM)] },
	teachers = teacherIds.mapNotNull { allElements[ElementKey(it, ElementType.TEACHER)] },
	//invigilators = invigilators,
	name = name,
	text = text,
)
