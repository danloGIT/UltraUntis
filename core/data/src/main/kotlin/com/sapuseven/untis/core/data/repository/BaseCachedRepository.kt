package com.sapuseven.untis.core.data.repository

import com.sapuseven.untis.core.data.cache.DiskCache
import crocodile8.universal_cache.CachedSource
import crocodile8.universal_cache.FromCache
import crocodile8.universal_cache.time.TimeProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import kotlinx.serialization.serializer
import java.io.File
import java.util.concurrent.ConcurrentHashMap

abstract class BaseCachedRepository(
	protected val cacheDir: File,
	protected val timeProvider: TimeProvider,
	protected val maxAge: Long = 60 * 60 * 1000, // 1 Hour
	protected val strategy: FromCache = FromCache.CACHED_THEN_LOAD
) {
	@PublishedApi
	internal val diskCaches = ConcurrentHashMap<String, DiskCache<*, *>>()

	protected inline fun <reified T : Any> cached(
		segment: String,
		fromCache: FromCache = strategy,
		crossinline apiCall: suspend () -> T,
	): (userId: Long) -> Flow<T> {
		val fetcher = cached<Unit, T>(segment, fromCache) { apiCall() }
		return { userId -> fetcher(Unit, userId) }
	}

	@Suppress("UNCHECKED_CAST")
	protected inline fun <P : Any, reified T : Any> cached(
		segment: String,
		fromCache: FromCache = strategy,
		crossinline apiCall: suspend (P) -> T,
	): (params: P, userId: Long) -> Flow<T> {
		val valueSerializer = serializer<T>()
		val cacheKey = "$segment:${valueSerializer.descriptor.serialName}"
		val diskCache = diskCaches.computeIfAbsent(cacheKey) {
			DiskCache<P, T>(File(cacheDir, segment), valueSerializer)
		} as DiskCache<P, T>
		val source = CachedSource<P, T>(
			source = { params -> apiCall(params) },
			cache = diskCache,
			timeProvider = timeProvider
		)

		return { params, userId ->
			source.get(
				params = params,
				fromCache = fromCache,
				maxAge = maxAge,
				additionalKey = userId
			)
		}
	}

	protected suspend fun invalidateSegment(segment: String) = withContext(Dispatchers.IO) {
		val dir = File(cacheDir, segment)
		if (dir.exists()) {
			dir.listFiles()?.forEach { runCatching { it.delete() } }
		}
	}
}
