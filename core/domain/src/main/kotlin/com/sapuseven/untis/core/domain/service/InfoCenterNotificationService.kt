package com.sapuseven.untis.core.domain.service

import com.sapuseven.untis.core.model.user.User

interface InfoCenterNotificationService {
	suspend fun syncAllUsers()

	suspend fun syncInfoCenterForUser(user: User): Int

	suspend fun cancelForUser(userId: Long)
}
