package com.sapuseven.untis.core.domain.service

import com.sapuseven.untis.core.model.user.User

interface EventNotificationService {
	suspend fun syncEventNotificationsForUser(user: User): Int
	suspend fun syncAllUsers()
	suspend fun cancelEventNotificationsForUser(userId: Long)
}
