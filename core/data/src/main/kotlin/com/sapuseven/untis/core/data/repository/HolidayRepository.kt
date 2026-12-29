package com.sapuseven.untis.core.data.repository

import com.sapuseven.untis.core.database.dao.UserDao
import com.sapuseven.untis.core.domain.repository.HolidayRepository
import com.sapuseven.untis.core.model.timetable.Holiday
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class UntisHolidayRepository @Inject constructor(
	private val userDao: UserDao,
) : HolidayRepository {
	override fun observeHolidays(userId: Long): Flow<List<Holiday>> =
		userDao.getHolidaysFlow(userId).map { entities ->
			entities.mapNotNull { entity ->
				val start = entity.startDate ?: return@mapNotNull null
				val end = entity.endDate ?: return@mapNotNull null
				val (normalizedStart, normalizedEnd) = if (end < start) end to start else start to end
				Holiday(
					id = entity.id,
					name = entity.name,
					longName = entity.longName,
					startDate = normalizedStart,
					endDate = normalizedEnd,
				)
			}
		}
}
