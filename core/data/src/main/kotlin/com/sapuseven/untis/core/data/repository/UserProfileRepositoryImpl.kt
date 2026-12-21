package com.sapuseven.untis.core.data.repository

import com.sapuseven.untis.core.data.service.factory.UserApiFactory
import com.sapuseven.untis.core.domain.repository.UserProfileRepository
import com.sapuseven.untis.core.model.user.User
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.net.URI
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class UserProfileRepositoryImpl @Inject constructor(
	private val userApiFactory: UserApiFactory,
) : UserProfileRepository {
	private val cachedImageUrls = ConcurrentHashMap<Long, String>()
	private val userMutexes = ConcurrentHashMap<Long, Mutex>()

	override suspend fun getProfileImageUrl(user: User): String? {
		if (user.isAnonymous) return null
		cachedImageUrls[user.id]?.let { return it }

		val mutex = userMutexes.computeIfAbsent(user.id) { Mutex() }
		return mutex.withLock {
			cachedImageUrls[user.id]?.let { return@withLock it }

			val rawUrl = runCatching {
				userApiFactory.create(user).getMobileData().body().user?.person?.imageUrl?.toString()
			}.getOrNull()?.trim()?.takeIf { it.isNotBlank() }

			val resolvedUrl = rawUrl?.let { resolveImageUrl(it, user.school.api.rest) }
			if (resolvedUrl != null) {
				cachedImageUrls[user.id] = resolvedUrl
			}
			resolvedUrl
		}
	}

	private fun resolveImageUrl(raw: String, restBaseUrl: String): String {
		if (raw.startsWith("http://", ignoreCase = true) || raw.startsWith("https://", ignoreCase = true)) {
			return raw
		}
		val uri = runCatching { URI(restBaseUrl) }.getOrNull() ?: return raw
		val scheme = uri.scheme ?: "https"
		val host = uri.host ?: return raw
		val portPart = if (uri.port > 0) ":${uri.port}" else ""
		val path = if (raw.startsWith("/")) raw else "/$raw"
		return "$scheme://$host$portPart$path"
	}
}
