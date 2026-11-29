package com.sapuseven.untis.feature.notifications.events

import com.sapuseven.untis.core.datastore.UserSettingsDataSource
import com.sapuseven.untis.core.domain.service.EventNotificationService
import com.sapuseven.untis.core.domain.worker.TimetableHandler
import com.sapuseven.untis.core.model.timetable.Timetable
import com.sapuseven.untis.core.model.user.User
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EventNotificationScheduler @Inject constructor(
	private val userSettingsDataSource: UserSettingsDataSource,
	private val eventNotificationService: EventNotificationService,
) : TimetableHandler {
	override suspend fun isEnabled(user: User): Boolean {
		val settings = userSettingsDataSource.getSettings(user.id).first()
		return settings.examNotificationsEnable ||
			settings.cancelledNotificationsEnable ||
			settings.irregularNotificationsEnable
	}

	override suspend fun onNewTimetable(user: User, timetable: Timetable) {
		if (!isEnabled(user)) return
		eventNotificationService.syncEventNotificationsForUser(user)
	}
}
