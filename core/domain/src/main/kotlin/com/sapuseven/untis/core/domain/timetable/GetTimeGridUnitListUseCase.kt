package com.sapuseven.untis.core.domain.timetable

import com.sapuseven.compose.protostore.ui.preferences.convertRangeToPair
import com.sapuseven.untis.core.datastore.UserSettingsDataSource
import com.sapuseven.untis.core.domain.repository.UserRepository
import com.sapuseven.untis.core.model.timetable.TimeGridUnit
import com.sapuseven.untis.core.model.user.User
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.datetime.LocalTime
import javax.inject.Inject

class GetTimeGridUnitListUseCase @Inject constructor(
	private val userRepository: UserRepository,
	private val userSettingsDataSource: UserSettingsDataSource
) {
	operator fun invoke(): Flow<List<TimeGridUnit>> {
		return combine(
			userRepository.observeActiveUser().filterNotNull(),
			userSettingsDataSource.getSettings(),
		) { user, settings ->
			buildHourList(
				user = user,
				range = settings.timetableRange.convertRangeToPair(),
				rangeIndexReset = settings.timetableRangeIndexReset
			).ifEmpty {
				defaultFallbackHourList()
			}
		}
	}

	private fun buildHourList(
		user: User, range: Pair<Int, Int>?, rangeIndexReset: Boolean
	): List<TimeGridUnit> = user.timeGrid.days
		.maxByOrNull { it.units.size }
		?.units
		?.mapIndexedNotNull { index, hour ->
			// Check if outside configured range
			if (range != null && index !in range.first - 1 until range.second) return@mapIndexedNotNull null

			// If label is empty, fill it according to preferences
			val label = if (rangeIndexReset) {
				(index + 2 - (range?.first ?: 1)).toString()
			} else {
				hour.label.ifEmpty { (index + 1).toString() }
			}

			TimeGridUnit(label, hour.startTime, hour.endTime)
		}.orEmpty()

	private fun defaultFallbackHourList(): List<TimeGridUnit> = (8 until 16).mapIndexed { idx, hour ->
		TimeGridUnit(
			label = (idx + 1).toString(),
			startTime = LocalTime(hour, 0),
			endTime = LocalTime(hour + 1, 0),
		)
	}
}
