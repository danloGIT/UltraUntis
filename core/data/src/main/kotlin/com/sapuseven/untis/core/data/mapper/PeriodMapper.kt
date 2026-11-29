package com.sapuseven.untis.core.data.mapper

import com.sapuseven.untis.core.api.mobile.model.untis.timetable.Period
import com.sapuseven.untis.core.model.timetable.Element
import com.sapuseven.untis.core.model.timetable.ElementKey
import com.sapuseven.untis.core.model.timetable.InfoTextType
import com.sapuseven.untis.core.model.timetable.PeriodInfoText
import com.sapuseven.untis.core.model.timetable.Period as DomainPeriod

internal fun Period.toDomain(
	allElements: Map<ElementKey, Element>
): DomainPeriod {
	val resolvedElements = elements.flatMap { it.toDomainElements(allElements) }
	return DomainPeriod(
		id = id,
		lessonId = lessonId,
		startDateTime = startDateTime,
		endDateTime = endDateTime,
		foreColor = foreColor,
		backColor = backColor,
		innerForeColor = innerForeColor,
		innerBackColor = innerBackColor,
		infoTexts = listOfNotNull(
			text.lesson.toPeriodInfoTextOrNull(InfoTextType.LESSON_INFO),
			text.substitution.toPeriodInfoTextOrNull(InfoTextType.SUBSTITUTION_INFO),
			text.info.toPeriodInfoTextOrNull(InfoTextType.PERIOD_INFO),
		),
		elements = resolvedElements,
		rights = can.map { it.toDomain() },
		states = `is`.map { it.toDomain() },
		attachments = text.attachments?.map { it.toDomain() } ?: emptyList(),
		homeworks = homeWorks?.map { it.toDomain(allElements) } ?: emptyList(),
		exam = exam?.toDomain(
			startDateTime = startDateTime,
			endDateTime = endDateTime,
			elements = resolvedElements,
		),
		onlinePeriod = isOnlinePeriod,
		onlinePeriodLink = onlinePeriodLink,
	)
}

private fun String.toPeriodInfoTextOrNull(type: InfoTextType) =
	takeIf { it.isNotBlank() }?.let { PeriodInfoText(type, it) }
