package com.sapuseven.untis.core.data.service

import com.sapuseven.untis.core.api.mobile.client.jsonrpc.UserDataJsonrpcApi
import com.sapuseven.untis.core.domain.auth.TokenProvider
import com.sapuseven.untis.core.model.user.User
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TokenProviderImpl @Inject constructor(
	private val api: UserDataJsonrpcApi,
	private val clock: Clock,
	private val zone: TimeZone,
) : TokenProvider {

	private data class CachedToken(
		val value: String,
		val fetchedAtEpochSeconds: Long,
	)

	private val mutex = Mutex()
	private val tokens = mutableMapOf<Long, CachedToken>()

	override suspend fun getValidToken(user: User, forceRefresh: Boolean): String =
		mutex.withLock {
			val nowEpochSeconds = clock.now().epochSeconds
			val cached = tokens[user.id]
			if (!forceRefresh && cached != null && (nowEpochSeconds - cached.fetchedAtEpochSeconds) < TOKEN_TTL_SECONDS) {
				return@withLock cached.value
			}
			val refreshed = loadToken(user).getOrThrow()
			tokens[user.id] = CachedToken(refreshed, nowEpochSeconds)
			refreshed
		}

	override suspend fun invalidateToken(userId: Long) {
		mutex.withLock {
			tokens.remove(userId)
		}
	}

	private suspend fun loadToken(user: User) = runCatching {
		api.getAuthToken(user.school.api.jsonRpc, user.credentials?.user, user.credentials?.key)
	}

	private companion object {
		const val TOKEN_TTL_SECONDS = 600L
	}
}
