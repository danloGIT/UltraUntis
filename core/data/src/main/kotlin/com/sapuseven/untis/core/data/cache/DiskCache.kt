package com.sapuseven.untis.core.data.cache

import com.sapuseven.untis.core.api.serializer.RestSerializersModule
import com.sapuseven.untis.core.domain.util.runSuspendCatching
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

class DiskCache<KeyType : Any, ValueType : Any>(
	private val cacheDir: File,
	private val valueSerializer: KSerializer<ValueType>,
	private val maxMemoryEntries: Int = DEFAULT_MAX_MEMORY_ENTRIES,
	private val keyHasher: ((CacheKey<KeyType>) -> String)? = null,
) : Cache<KeyType, ValueType> {

	companion object {
		private const val DEFAULT_MAX_MEMORY_ENTRIES = 64
		private const val LOCK_STRIPE_COUNT = 32

		@OptIn(ExperimentalSerializationApi::class)
		private val cbor = Cbor {
			serializersModule = RestSerializersModule
			ignoreUnknownKeys = true
		}
	}

	init {
		require(maxMemoryEntries > 0) { "maxMemoryEntries must be > 0" }
		if (!cacheDir.exists()) {
			cacheDir.mkdirs()
		}

		if (!cacheDir.isDirectory) {
			throw IllegalArgumentException("cacheDir must be a directory")
		}
	}

	private val memoryLock = Any()
	private val memoryCache = object : LinkedHashMap<CacheKey<KeyType>, CachedData<ValueType>>(
		maxMemoryEntries.coerceAtMost(64),
		0.75f,
		true,
	) {
		override fun removeEldestEntry(eldest: MutableMap.MutableEntry<CacheKey<KeyType>, CachedData<ValueType>>): Boolean =
			size > maxMemoryEntries
	}
	private val lockStripes = Array(LOCK_STRIPE_COUNT) { Mutex() }

	internal fun memoryCacheSize(): Int = synchronized(memoryLock) { memoryCache.size }

	@OptIn(ExperimentalSerializationApi::class)
	override suspend fun get(params: KeyType, additionalKey: Any?): CachedData<ValueType>? {
		val key = CacheKey(params, additionalKey)
		synchronized(memoryLock) { memoryCache[key] }?.let { return it }

		val cacheFile = getCacheFile(key, params, additionalKey)
		return withContext(Dispatchers.IO) {
			stripeFor(cacheFile).withLock {
				synchronized(memoryLock) { memoryCache[key] }?.let { return@withLock it }
				if (!cacheFile.exists()) return@withLock null

				runSuspendCatching {
					val decoded = cacheFile.readBytes().let { cbor.decodeFromByteArray(valueSerializer, it) }
					val entry = CachedData(decoded, cacheFile.lastModified())
					synchronized(memoryLock) { memoryCache[key] = entry }
					entry
				}.onFailure {
					runCatching { cacheFile.delete() }
				}.getOrNull()
			}
		}
	}

	@OptIn(ExperimentalSerializationApi::class)
	override suspend fun put(value: ValueType, params: KeyType, additionalKey: Any?, time: Long) {
		val key = CacheKey(params, additionalKey)
		val timestamp = if (time > 0L) time else System.currentTimeMillis()
		synchronized(memoryLock) { memoryCache[key] = CachedData(value, timestamp) }

		val target = getCacheFile(key, params, additionalKey)
		withContext(Dispatchers.IO) {
			stripeFor(target).withLock {
				runSuspendCatching {
					val encoded = cbor.encodeToByteArray(valueSerializer, value)
					val tmp = File(cacheDir, "${target.name}.tmp")
					tmp.writeBytes(encoded)
					if (!tmp.renameTo(target)) {
						target.writeBytes(encoded)
						tmp.delete()
					}
					target.setLastModified(timestamp)
				}
			}
		}
	}

	override suspend fun clear() {
		synchronized(memoryLock) { memoryCache.clear() }
		withContext(Dispatchers.IO) {
			withAllStripesLocked {
				synchronized(memoryLock) { memoryCache.clear() }
				cacheDir.listFiles()?.forEach { it.delete() }
			}
		}
	}

	private suspend fun withAllStripesLocked(index: Int = 0, action: suspend () -> Unit) {
		if (index >= lockStripes.size) {
			action()
		} else {
			lockStripes[index].withLock {
				withAllStripesLocked(index + 1, action)
			}
		}
	}

	private fun stripeFor(cacheFile: File): Mutex =
		lockStripes[(cacheFile.name.hashCode() and Int.MAX_VALUE) % LOCK_STRIPE_COUNT]

	private fun getCacheFile(key: CacheKey<KeyType>, params: KeyType, additionalKey: Any?): File {
		val fileName = keyHasher?.invoke(key)
			?: sha256Hex("CacheKey(${canonicalKeyString(params)},${canonicalKeyString(additionalKey)})")
		return File(cacheDir, fileName)
	}

	@OptIn(ExperimentalStdlibApi::class)
	private fun sha256Hex(input: String): String =
		MessageDigest.getInstance("SHA-256").digest(input.toByteArray()).toHexString()

	private fun canonicalKeyString(value: Any?): String = when (value) {
		null -> "null"
		is Boolean, is Number, is Char, is String, is Enum<*> -> "${value::class.qualifiedName}:$value"
		is Set<*> -> value.map(::canonicalKeyString).sorted().joinToString(prefix = "Set[", postfix = "]")
		is Collection<*> -> value.joinToString(prefix = "List[", postfix = "]", transform = ::canonicalKeyString)
		is Map<*, *> -> value.entries
			.map { (k, v) -> "${canonicalKeyString(k)}=${canonicalKeyString(v)}" }
			.sorted()
			.joinToString(prefix = "Map{", postfix = "}")
		is Array<*> -> value.joinToString(prefix = "Array[", postfix = "]", transform = ::canonicalKeyString)
		else -> "${value::class.qualifiedName}:$value"
	}
}
