package com.sapuseven.untis.core.domain.repository

import com.sapuseven.untis.core.model.user.User

interface UserProfileRepository {
	suspend fun getProfileImageUrl(user: User): String?
}
