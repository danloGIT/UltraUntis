package com.sapuseven.untis.core.domain.infocenter

import com.sapuseven.untis.core.domain.repository.CustomHomeworkRepository
import com.sapuseven.untis.core.domain.repository.InfoCenterRepository
import com.sapuseven.untis.core.model.timetable.ElementType
import com.sapuseven.untis.core.model.timetable.Homework
import com.sapuseven.untis.core.model.user.User
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import javax.inject.Inject

class GetHomeworkUseCase @Inject constructor(
	private val infoCenterRepository: InfoCenterRepository,
	private val customHomeworkRepository: CustomHomeworkRepository,
	private val getCurrentSchoolYear: GetCurrentSchoolYearUseCase,
	private val clock: Clock = Clock.System,
	private val zone: TimeZone = TimeZone.currentSystemDefault(),
) {
	suspend operator fun invoke(user: User): Flow<Result<List<Homework>>> = getCurrentSchoolYear(user).let { currentSchoolYear ->
		val today = clock.todayIn(zone)

		val remoteFlow = infoCenterRepository.getHomework(
			user,
			InfoCenterRepository.EventsParams(
				user.element?.id ?: 0,
				user.element?.type ?: ElementType.STUDENT,
				today,
				currentSchoolYear?.endDate ?: today,
			)
		)
			.map { Result.success(it) }
			.catch { emit(Result.failure(it)) }

		val customFlow = customHomeworkRepository.observeCustomHomework(user.id)
		val completedIdsFlow = customHomeworkRepository.observeCompletedHomeworkIds(user.id)

		combine(remoteFlow, customFlow, completedIdsFlow) { remoteResult, customItems, completedIds ->
			val sortOrder = compareBy<Homework>({ it.completed }, { it.endDate })
			remoteResult.fold(
				onSuccess = { remoteItems ->
					val mergedRemote = remoteItems.map { hw ->
						val isDone = hw.completed || completedIds.contains(hw.id)
						if (isDone != hw.completed) hw.copy(completed = isDone) else hw
					}
					Result.success((customItems + mergedRemote).sortedWith(sortOrder))
				},
				onFailure = { error ->
					if (customItems.isNotEmpty()) {
						Result.success(customItems.sortedWith(sortOrder))
					} else {
						Result.failure(error)
					}
				}
			)
		}
	}
}
