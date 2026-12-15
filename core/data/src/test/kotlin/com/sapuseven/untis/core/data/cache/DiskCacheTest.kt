package com.sapuseven.untis.core.data.cache

import com.sapuseven.untis.core.api.rest.model.Message
import com.sapuseven.untis.core.api.rest.model.MessageAttachment
import com.sapuseven.untis.core.api.rest.model.MessageAttachmentType
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.serializer
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class DiskCacheTest {
	private lateinit var tempDir: File

	@Serializable
	data class SamplePayload(val title: String, val count: Int)

	@BeforeTest
	fun setUp() {
		tempDir = Files.createTempDirectory("disk-cache-test").toFile()
	}

	@AfterTest
	fun tearDown() {
		tempDir.deleteRecursively()
	}

	@Test
	fun putAndGet_returnsFromMemoryAndPersistsAcrossInstances() = runTest {
		val firstInstance = DiskCache<String, SamplePayload>(
			cacheDir = tempDir,
			valueSerializer = SamplePayload.serializer(),
			maxMemoryEntries = 4,
		)
		val payload = SamplePayload("Math", 3)

		firstInstance.put(payload, params = "week-1", additionalKey = 7L, time = 1_700_000_000_000L)

		val memoryHit = assertNotNull(firstInstance.get("week-1", additionalKey = 7L))
		assertEquals(payload, memoryHit.value)

		val secondInstance = DiskCache<String, SamplePayload>(
			cacheDir = tempDir,
			valueSerializer = SamplePayload.serializer(),
			maxMemoryEntries = 4,
		)
		val diskHit = assertNotNull(secondInstance.get("week-1", additionalKey = 7L))
		assertEquals(payload, diskHit.value)
	}

	@Test
	fun lruCap_evictsOldestMemoryEntriesWhilePreservingDiskPersistence() = runTest {
		val cache = DiskCache<String, String>(
			cacheDir = tempDir,
			valueSerializer = String.serializer(),
			maxMemoryEntries = 2,
		)

		cache.put("v1", params = "k1", additionalKey = null, time = 100L)
		cache.put("v2", params = "k2", additionalKey = null, time = 200L)
		// Touch k1 so k2 becomes least-recently-used
		assertEquals("v1", cache.get("k1", additionalKey = null)?.value)
		cache.put("v3", params = "k3", additionalKey = null, time = 300L)

		assertTrue(cache.memoryCacheSize() <= 2)
		assertEquals("v2", cache.get("k2", additionalKey = null)?.value)
		assertEquals("v1", cache.get("k1", additionalKey = null)?.value)
		assertEquals("v3", cache.get("k3", additionalKey = null)?.value)
		assertTrue(cache.memoryCacheSize() <= 2)
	}

	@Test
	fun setKeys_hashIndependentOfIterationOrder() = runTest {
		val cache = DiskCache<Set<String>, String>(
			cacheDir = tempDir,
			valueSerializer = String.serializer(),
			maxMemoryEntries = 2,
		)
		val setA = linkedSetOf("alpha", "beta", "gamma")
		val setB = linkedSetOf("gamma", "alpha", "beta")

		cache.put("shared-value", params = setA, additionalKey = 1L, time = 500L)

		// Fresh instance forces disk lookup via canonical key hash
		val freshCache = DiskCache<Set<String>, String>(
			cacheDir = tempDir,
			valueSerializer = String.serializer(),
			maxMemoryEntries = 2,
		)
		val loaded = assertNotNull(freshCache.get(setB, additionalKey = 1L))
		assertEquals("shared-value", loaded.value)
	}

	@Test
	fun clear_removesBothMemoryAndDiskEntries() = runTest {
		val cache = DiskCache<String, String>(
			cacheDir = tempDir,
			valueSerializer = String.serializer(),
			maxMemoryEntries = 4,
		)
		cache.put("value", params = "key", additionalKey = null, time = 100L)
		assertNotNull(cache.get("key", additionalKey = null))

		cache.clear()

		assertEquals(0, cache.memoryCacheSize())
		assertNull(cache.get("key", additionalKey = null))
		val fresh = DiskCache<String, String>(
			cacheDir = tempDir,
			valueSerializer = String.serializer(),
			maxMemoryEntries = 4,
		)
		assertNull(fresh.get("key", additionalKey = null))
	}

	@Test
	fun get_rethrowsCancellationExceptionFromKeyHasher() = runTest {
		val cache = DiskCache<String, String>(
			cacheDir = tempDir,
			valueSerializer = String.serializer(),
			keyHasher = { throw CancellationException("cancelled during key hash") },
		)

		assertFailsWith<CancellationException> {
			cache.get("any", additionalKey = null)
		}
	}

	@Test
	fun get_deletesCorruptCacheFileOnDecodeFailure() = runTest {
		val firstCache = DiskCache<String, SamplePayload>(
			cacheDir = tempDir,
			valueSerializer = SamplePayload.serializer(),
			maxMemoryEntries = 4,
		)
		firstCache.put(SamplePayload("Physics", 2), params = "week-2", additionalKey = 9L, time = 1_700_000_000_000L)

		val cacheFiles = tempDir.listFiles()?.filter { it.isFile && !it.name.endsWith(".tmp") }.orEmpty()
		assertEquals(1, cacheFiles.size)
		val corruptFile = cacheFiles.single()
		corruptFile.writeBytes(byteArrayOf(0xFF.toByte(), 0xFF.toByte(), 0x01, 0x02))
		assertTrue(corruptFile.exists())

		val freshCache = DiskCache<String, SamplePayload>(
			cacheDir = tempDir,
			valueSerializer = SamplePayload.serializer(),
			maxMemoryEntries = 4,
		)

		val result = freshCache.get("week-2", additionalKey = 9L)

		assertNull(result)
		assertFalse(corruptFile.exists())
	}

	@Test
	fun putAndGet_roundTripsMessageWithContextualAttachmentsViaCbor() = runTest {
		val firstCache = DiskCache<Long, Message>(
			cacheDir = tempDir,
			valueSerializer = Message.serializer(),
			maxMemoryEntries = 4,
		)
		val payload = Message(
			id = 42L,
			subject = "With attachment",
			hasAttachments = true,
			storageAttachments = listOf(
				MessageAttachment(
					id = "file-7",
					attachmentType = MessageAttachmentType.STORAGE_ATTACHMENT,
					fileName = "sheet.pdf",
				)
			),
		)

		firstCache.put(payload, params = 42L, additionalKey = 1L, time = 1_700_000_000_000L)

		val freshCache = DiskCache<Long, Message>(
			cacheDir = tempDir,
			valueSerializer = Message.serializer(),
			maxMemoryEntries = 4,
		)
		val loaded = assertNotNull(freshCache.get(42L, additionalKey = 1L))
		assertEquals(MessageAttachmentType.STORAGE_ATTACHMENT, loaded.value.storageAttachments?.single()?.attachmentType)
		assertEquals("sheet.pdf", loaded.value.storageAttachments?.single()?.fileName)
	}
}
