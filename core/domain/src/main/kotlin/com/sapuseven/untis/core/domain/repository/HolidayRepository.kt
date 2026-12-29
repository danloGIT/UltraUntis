package com.sapuseven.untis.core.domain.repository

import com.sapuseven.untis.core.model.timetable.Holiday
import kotlinx.coroutines.flow.Flow

interface HolidayRepository {
	fun observeHolidays(userId: Long): Flow<List<Holiday>>
}
