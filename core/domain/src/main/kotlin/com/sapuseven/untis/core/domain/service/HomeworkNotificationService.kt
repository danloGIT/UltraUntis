package com.sapuseven.untis.core.domain.service

import com.sapuseven.untis.core.model.user.User

interface HomeworkNotificationService {
	suspend fun syncHomeworkRemindersForUser(user: User): Int

	suspend fun syncAllUsers()

	suspend fun cancelRemindersForUser(userId: Long)
}
