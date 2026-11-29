package com.sapuseven.untis.core.data.service.factory

import com.sapuseven.untis.core.api.rest.client.UserApi
import com.sapuseven.untis.core.data.service.config.AuthHttpClientConfig
import com.sapuseven.untis.core.domain.auth.TokenProvider
import com.sapuseven.untis.core.model.user.User
import io.ktor.client.engine.HttpClientEngineFactory
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject

class UserApiFactory @Inject constructor(
	private val engineFactory: HttpClientEngineFactory<*>,
	private val authConfig: AuthHttpClientConfig,
	private val tokenProvider: TokenProvider,
) {
	private val cache = ConcurrentHashMap<Long, UserApi>()

	fun create(user: User): UserApi {
		return cache.getOrPut(user.id) {
			UserApi(user.school.api.rest, engineFactory.create()) {
				authConfig.apply(it) { forceRefresh ->
					tokenProvider.getValidToken(user, forceRefresh)
				}
			}
		}
	}
}
