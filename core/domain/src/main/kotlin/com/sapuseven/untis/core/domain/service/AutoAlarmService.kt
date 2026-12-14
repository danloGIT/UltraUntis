package com.sapuseven.untis.core.domain.service

import com.sapuseven.untis.core.model.user.User

data class ScheduledAlarmInfo(
	val triggerEpochMillis: Long,
	val calendarDayOfWeek: Int,
	val hour: Int,
	val minute: Int,
	val dayLabel: String,
	val lessonSummary: String,
	val formattedTime: String,
)

interface AutoAlarmService {
	suspend fun syncAlarmForUser(
		user: User,
		forceSystemClockSync: Boolean = false,
	): List<ScheduledAlarmInfo>

	suspend fun cancelAlarmForUser(userId: Long)

	suspend fun updateCheckIntervalHours(intervalHours: Int)

	suspend fun ensurePeriodicSyncScheduled()
}
