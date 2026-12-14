package com.sapuseven.untis.feature.notifications

import com.sapuseven.untis.core.domain.service.AutoAlarmService
import com.sapuseven.untis.core.domain.service.EventNotificationService
import com.sapuseven.untis.core.domain.service.HomeworkNotificationService
import com.sapuseven.untis.core.domain.service.InfoCenterNotificationService
import com.sapuseven.untis.core.domain.worker.TimetableHandler
import com.sapuseven.untis.feature.notifications.alarm.AutoAlarmScheduler
import com.sapuseven.untis.feature.notifications.alarm.AutoAlarmServiceImpl
import com.sapuseven.untis.feature.notifications.events.EventNotificationScheduler
import com.sapuseven.untis.feature.notifications.events.EventNotificationServiceImpl
import com.sapuseven.untis.feature.notifications.homework.HomeworkNotificationScheduler
import com.sapuseven.untis.feature.notifications.homework.HomeworkNotificationServiceImpl
import com.sapuseven.untis.feature.notifications.infocenter.InfoCenterNotificationScheduler
import com.sapuseven.untis.feature.notifications.infocenter.InfoCenterNotificationServiceImpl
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet

@Module
@InstallIn(SingletonComponent::class)
interface NotificationModule {
	@Binds
	@IntoSet
	fun bindNotificationScheduler(impl: NotificationScheduler): TimetableHandler

	@Binds
	@IntoSet
	fun bindAutoAlarmScheduler(impl: AutoAlarmScheduler): TimetableHandler

	@Binds
	@IntoSet
	fun bindHomeworkNotificationScheduler(impl: HomeworkNotificationScheduler): TimetableHandler

	@Binds
	@IntoSet
	fun bindEventNotificationScheduler(impl: EventNotificationScheduler): TimetableHandler

	@Binds
	@IntoSet
	fun bindInfoCenterNotificationScheduler(impl: InfoCenterNotificationScheduler): TimetableHandler

	@Binds
	fun bindAutoAlarmService(impl: AutoAlarmServiceImpl): AutoAlarmService

	@Binds
	fun bindHomeworkNotificationService(impl: HomeworkNotificationServiceImpl): HomeworkNotificationService

	@Binds
	fun bindEventNotificationService(impl: EventNotificationServiceImpl): EventNotificationService

	@Binds
	fun bindInfoCenterNotificationService(impl: InfoCenterNotificationServiceImpl): InfoCenterNotificationService
}
