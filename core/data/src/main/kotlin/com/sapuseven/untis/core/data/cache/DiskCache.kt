package com.sapuseven.untis.core.data.cache

import crocodile8.universal_cache.keep.Cache
import crocodile8.universal_cache.keep.CacheKey
import crocodile8.universal_cache.keep.CachedData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.cbor.Cbor
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap

class DiskCache<KeyType : Any, ValueType : Any>(
	private val cacheDir: File,
	private val valueSerializer: KSerializer<ValueType>,
) : Cache<KeyType, ValueType> {
	init {
		if (!cacheDir.exists()) {
			cacheDir.mkdirs()
		}

		if (!cacheDir.isDirectory) {
			throw IllegalArgumentException("cacheDir must be a directory")
		}
	}

	private val memoryCache = ConcurrentHashMap<CacheKey<KeyType>, CachedData<ValueType>>()
	private val cacheLock = Mutex()

	@OptIn(ExperimentalSerializationApi::class)
	override suspend fun get(params: KeyType, additionalKey: Any?): CachedData<ValueType>? {
		val key = CacheKey(params, additionalKey)
		memoryCache[key]?.let { return it }

		return withContext(Dispatchers.IO) {
			cacheLock.withLock {
				memoryCache[key]?.let { return@withLock it }
				val cacheFile = getCacheFile(key)
				if (!cacheFile.exists()) return@withLock null

				runCatching {
					val decoded = cacheFile.readBytes().let { Cbor.decodeFromByteArray(valueSerializer, it) }
					val entry = CachedData(decoded, cacheFile.lastModified())
					memoryCache[key] = entry
					entry
				}.getOrNull()
			}
		}
	}

	@OptIn(ExperimentalSerializationApi::class)
	override suspend fun put(value: ValueType, params: KeyType, additionalKey: Any?, time: Long) {
		val key = CacheKey(params, additionalKey)
		val timestamp = if (time > 0L) time else System.currentTimeMillis()
		memoryCache[key] = CachedData(value, timestamp)

		withContext(Dispatchers.IO) {
			cacheLock.withLock {
				runCatching {
					val encoded = Cbor.encodeToByteArray(valueSerializer, value)
					val target = getCacheFile(key)
					val tmp = File(cacheDir, "${target.name}.tmp")
					tmp.writeBytes(encoded)
					if (!tmp.renameTo(target)) {
						target.writeBytes(encoded)
						tmp.delete()
					}
				}
			}
		}
	}

	override suspend fun clear() {
		memoryCache.clear()
		withContext(Dispatchers.IO) {
			cacheLock.withLock {
				cacheDir.listFiles()?.forEach { it.delete() }
			}
		}
	}

	@OptIn(ExperimentalStdlibApi::class)
	private fun getCacheFile(key: CacheKey<KeyType>): File {
		val md = MessageDigest.getInstance("MD5")
		return File(cacheDir, md.digest(key.toString().toByteArray()).toHexString())
	}
}
