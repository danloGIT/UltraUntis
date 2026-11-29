package com.sapuseven.untis.feature.notifications.alarm

import com.sapuseven.untis.core.datastore.UserSettingsDataSource
import com.sapuseven.untis.core.domain.service.AutoAlarmService
import com.sapuseven.untis.core.domain.worker.TimetableHandler
import com.sapuseven.untis.core.model.timetable.Timetable
import com.sapuseven.untis.core.model.user.User
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AutoAlarmScheduler @Inject constructor(
	private val userSettingsDataSource: UserSettingsDataSource,
	private val autoAlarmService: AutoAlarmService,
) : TimetableHandler {
	override suspend fun isEnabled(user: User): Boolean =
		userSettingsDataSource.getSettings(user.id).first().autoAlarmEnable

	override suspend fun onNewTimetable(user: User, timetable: Timetable) {
		if (!isEnabled(user)) return
		autoAlarmService.syncAlarmForUser(user)
	}
}
