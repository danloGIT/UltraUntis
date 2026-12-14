package com.sapuseven.untis.feature.notifications.infocenter

import com.sapuseven.untis.core.datastore.UserSettingsDataSource
import com.sapuseven.untis.core.domain.repository.DirectMessageRepository
import com.sapuseven.untis.core.domain.repository.InfoCenterRepository
import com.sapuseven.untis.core.domain.repository.UserRepository
import com.sapuseven.untis.core.domain.service.InfoCenterNotificationService
import com.sapuseven.untis.core.domain.util.runSuspendCatching
import com.sapuseven.untis.core.model.user.User
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InfoCenterNotificationServiceImpl @Inject constructor(
	private val userRepository: UserRepository,
	private val userSettingsDataSource: UserSettingsDataSource,
	private val directMessageRepository: DirectMessageRepository,
	private val infoCenterRepository: InfoCenterRepository,
	private val infoCenterNotificationRepository: InfoCenterNotificationRepository,
	private val clock: Clock = Clock.System,
	private val zone: TimeZone = TimeZone.currentSystemDefault(),
) : InfoCenterNotificationService {

	override suspend fun syncAllUsers() {
		val users = runSuspendCatching { userRepository.observeAllUsers().first() }.getOrDefault(emptyList())
		var anyEnabled = false
		users.forEach { user ->
			val settings = runSuspendCatching { userSettingsDataSource.getSettings(user.id).first() }.getOrNull()
			if (settings?.infoCenterNotificationsEnable == true) {
				anyEnabled = true
				runSuspendCatching { syncInfoCenterForUser(user) }
			}
		}
		if (!anyEnabled) {
			infoCenterNotificationRepository.cancelPeriodicSync()
		}
	}

	override suspend fun syncInfoCenterForUser(user: User): Int {
		val settings = userSettingsDataSource.getSettings(user.id).first()
		if (!settings.infoCenterNotificationsEnable) {
			infoCenterNotificationRepository.cancelForUser(user.id)
			syncPeriodicWorkAcrossUsers()
			return 0
		}

		infoCenterNotificationRepository.schedulePeriodicSync()

		val unreadDirect = if (user.isAnonymous) {
			emptyList()
		} else {
			runSuspendCatching {
				directMessageRepository.getMessages(user, forceRefresh = true).firstOrNull()
			}.getOrNull().orEmpty().filter { it.unread }
		}

		val today = clock.todayIn(zone)
		val messagesOfDay = runSuspendCatching {
			infoCenterRepository.getMessagesOfDay(user, today).firstOrNull()
		}.getOrNull().orEmpty()

		return infoCenterNotificationRepository.processUpdates(
			userId = user.id,
			unreadDirectMessages = unreadDirect,
			messagesOfDay = messagesOfDay,
		)
	}

	override suspend fun cancelForUser(userId: Long) {
		infoCenterNotificationRepository.cancelForUser(userId)
		syncPeriodicWorkAcrossUsers()
	}

	private suspend fun syncPeriodicWorkAcrossUsers() {
		val users = runSuspendCatching { userRepository.observeAllUsers().first() }.getOrDefault(emptyList())
		val anyEnabled = users.any { user ->
			runSuspendCatching { userSettingsDataSource.getSettings(user.id).first().infoCenterNotificationsEnable }
				.getOrDefault(false)
		}
		if (anyEnabled) {
			infoCenterNotificationRepository.schedulePeriodicSync()
		} else {
			infoCenterNotificationRepository.cancelPeriodicSync()
		}
	}
}
