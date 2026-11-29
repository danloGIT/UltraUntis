package com.sapuseven.untis.core.domain.service

import com.sapuseven.untis.core.model.user.User

data class ScheduledAlarmInfo(
	val triggerEpochMillis: Long,
	val hour: Int,
	val minute: Int,
	val dayLabel: String,
	val lessonSummary: String,
	val formattedTime: String,
)

interface AutoAlarmService {
	suspend fun syncAlarmForUser(user: User): ScheduledAlarmInfo?
	suspend fun cancelAlarmForUser(userId: Long)
	fun openSystemClockWithAlarm(info: ScheduledAlarmInfo): Boolean
}
