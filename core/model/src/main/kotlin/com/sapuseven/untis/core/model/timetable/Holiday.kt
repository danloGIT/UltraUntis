package com.sapuseven.untis.core.model.timetable

import kotlinx.datetime.LocalDate

data class Holiday(
	val id: Long,
	val name: String,
	val longName: String,
	val startDate: LocalDate,
	val endDate: LocalDate,
)
