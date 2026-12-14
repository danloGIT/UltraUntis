package com.sapuseven.untis.updater

import android.content.Context
import com.sapuseven.untis.core.datastore.GlobalSettingsDataSource
import com.sapuseven.untis.core.datastore.model.GlobalSettings
import com.sapuseven.untis.core.domain.updater.AppUpdateInfo
import com.sapuseven.untis.core.domain.updater.AppUpdateState
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockEngineConfig
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.utils.io.ByteChannel
import io.ktor.utils.io.writeFully
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import java.io.File
import java.nio.file.Files
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

internal class GitHubAppUpdaterTest {

	private lateinit var tempCacheDir: File
	private val json = Json {
		ignoreUnknownKeys = true
		coerceInputValues = true
	}

	@BeforeEach
	fun setUp() {
		tempCacheDir = Files.createTempDirectory("github-updater-test").toFile()
	}

	@AfterEach
	fun tearDown() {
		tempCacheDir.deleteRecursively()
	}

	private fun mockContext(): Context = mockk(relaxed = true) {
		every { cacheDir } returns tempCacheDir
	}

	private fun mockSettings(includePreReleases: Boolean = false): GlobalSettingsDataSource {
		val settings = GlobalSettings.newBuilder()
			.setUpdateIncludePreReleases(includePreReleases)
			.build()
		return mockk {
			every { getSettings() } returns flowOf(settings)
			coEvery { updateSettings(any()) } returns Unit
		}
	}

	private fun mockEngineFactory(engine: MockEngine): HttpClientEngineFactory<MockEngineConfig> =
		object : HttpClientEngineFactory<MockEngineConfig> {
			override fun create(block: MockEngineConfig.() -> Unit): HttpClientEngine = engine
		}

	private fun createUpdater(
		engine: MockEngine,
		versionName: String = "1.0.3",
		flavor: String = "gms",
		includePreReleases: Boolean = false,
	): GitHubAppUpdater = GitHubAppUpdater(
		context = mockContext(),
		globalSettingsDataSource = mockSettings(includePreReleases),
		httpClientEngineFactory = mockEngineFactory(engine),
		json = json,
		currentVersionName = versionName,
		currentFlavor = flavor,
	)

	@Test
	fun checkForUpdates_rejectsNonHttpsRedirect() = runTest {
		val engine = MockEngine {
			respond(
				content = "",
				status = HttpStatusCode.Found,
				headers = headersOf(HttpHeaders.Location, "http://insecure.example.com/release.json"),
			)
		}
		val updater = createUpdater(engine)

		val state = updater.checkForUpdates(manual = true)

		val errorState = assertIs<AppUpdateState.Error>(state)
		assertTrue(
			errorState.message.contains("Refusing non-HTTPS URL"),
			"Expected HTTPS error message, got: ${errorState.message}",
		)
	}

	@Test
	fun downloadAndInstall_rejectsNonHttpsRedirect() = runTest {
		val engine = MockEngine {
			respond(
				content = "",
				status = HttpStatusCode.Found,
				headers = headersOf(HttpHeaders.Location, "http://insecure.example.com/app.apk"),
			)
		}
		val update = AppUpdateInfo(
			tagName = "v1.0.4",
			versionName = "1.0.4",
			title = "UltraUntis v1.0.4",
			releaseNotes = "Notes",
			isPreRelease = false,
			htmlUrl = "https://github.com/danloGIT/UltraUntis/releases/tag/v1.0.4",
			assetName = "UltraUntis-v1.0.4-gms.apk",
			assetDownloadUrl = "https://github.com/danloGIT/UltraUntis/releases/download/v1.0.4/UltraUntis-v1.0.4-gms.apk",
			assetSizeBytes = 1024L,
		)
		val updater = createUpdater(engine)

		updater.downloadAndInstall(update)

		val errorState = assertIs<AppUpdateState.Error>(updater.state.value)
		assertTrue(errorState.message.contains("Refusing non-HTTPS URL"))
		assertEquals(update, errorState.failedUpdate)

		val updatesDir = File(tempCacheDir, "updates")
		assertFalse(File(updatesDir, "${update.assetName}.part").exists())
		assertFalse(File(updatesDir, update.assetName).exists())
	}

	@Test
	fun checkForUpdates_followsValidHttpsRedirectAndMatchesGmsAndFossAssets() = runTest {
		val releaseJson = """
			{
			  "tag_name": "v1.0.5",
			  "name": "UltraUntis v1.0.5",
			  "body": "Release notes",
			  "draft": false,
			  "prerelease": false,
			  "html_url": "https://github.com/danloGIT/UltraUntis/releases/tag/v1.0.5",
			  "assets": [
			    {
			      "name": "checksums.txt",
			      "browser_download_url": "https://github.com/danloGIT/UltraUntis/releases/download/v1.0.5/checksums.txt",
			      "size": 128
			    },
			    {
			      "name": "UltraUntis-v1.0.5-gms.apk",
			      "browser_download_url": "https://github.com/danloGIT/UltraUntis/releases/download/v1.0.5/UltraUntis-v1.0.5-gms.apk",
			      "size": 10400000
			    },
			    {
			      "name": "UltraUntis-v1.0.5-foss.apk",
			      "browser_download_url": "https://github.com/danloGIT/UltraUntis/releases/download/v1.0.5/UltraUntis-v1.0.5-foss.apk",
			      "size": 10100000
			    }
			  ]
			}
		""".trimIndent()

		fun redirectThenReleaseEngine() = MockEngine { request ->
			when (request.url.toString()) {
				"https://api.github.com/repos/danloGIT/UltraUntis/releases/latest" -> respond(
					content = "",
					status = HttpStatusCode.Found,
					headers = headersOf(HttpHeaders.Location, "https://cdn.github.example/releases/v1.0.5.json"),
				)
				"https://cdn.github.example/releases/v1.0.5.json" -> respond(
					content = releaseJson,
					status = HttpStatusCode.OK,
					headers = headersOf(HttpHeaders.ContentType, "application/json"),
				)
				else -> error("Unexpected request URL: ${request.url}")
			}
		}

		val gmsState = createUpdater(redirectThenReleaseEngine(), flavor = "gms").checkForUpdates(manual = true)
		val gmsAvailable = assertIs<AppUpdateState.Available>(gmsState)
		assertEquals("UltraUntis-v1.0.5-gms.apk", gmsAvailable.update.assetName)
		assertEquals(10400000L, gmsAvailable.update.assetSizeBytes)

		val fossState = createUpdater(redirectThenReleaseEngine(), flavor = "foss").checkForUpdates(manual = true)
		val fossAvailable = assertIs<AppUpdateState.Available>(fossState)
		assertEquals("UltraUntis-v1.0.5-foss.apk", fossAvailable.update.assetName)
		assertEquals(10100000L, fossAvailable.update.assetSizeBytes)

		val unmatchedJson = """
			{
			  "tag_name": "v1.0.5",
			  "name": "UltraUntis v1.0.5",
			  "draft": false,
			  "prerelease": false,
			  "assets": [
			    {
			      "name": "UltraUntis-v1.0.5-foss.apk",
			      "browser_download_url": "https://github.com/danloGIT/UltraUntis/releases/download/v1.0.5/UltraUntis-v1.0.5-foss.apk",
			      "size": 10100000
			    }
			  ]
			}
		""".trimIndent()
		val noMatchEngine = MockEngine {
			respond(
				content = unmatchedJson,
				status = HttpStatusCode.OK,
				headers = headersOf(HttpHeaders.ContentType, "application/json"),
			)
		}
		val gmsMissingState = createUpdater(noMatchEngine, flavor = "gms").checkForUpdates(manual = true)
		assertIs<AppUpdateState.UpToDate>(gmsMissingState)
	}

	@Test
	fun downloadAndInstall_cancellationCleansUpPartFileAndResetsState() = runTest {
		val channel = ByteChannel(autoFlush = true)
		val streamStarted = CompletableDeferred<Unit>()
		// GitHubAppUpdater throttles progress UI emissions every 100ms after the first 16 KB read.
		val chunk = ByteArray(16 * 1024) { 0x2A }

		val engine = MockEngine {
			streamStarted.complete(Unit)
			respond(
				content = channel,
				status = HttpStatusCode.OK,
				headers = headersOf(HttpHeaders.ContentLength, (128 * 1024).toString()),
			)
		}
		val update = AppUpdateInfo(
			tagName = "v1.0.4",
			versionName = "1.0.4",
			title = "UltraUntis v1.0.4",
			releaseNotes = "",
			isPreRelease = false,
			htmlUrl = "https://github.com/danloGIT/UltraUntis/releases/tag/v1.0.4",
			assetName = "UltraUntis-v1.0.4-gms.apk",
			assetDownloadUrl = "https://github.com/danloGIT/UltraUntis/releases/download/v1.0.4/UltraUntis-v1.0.4-gms.apk",
			assetSizeBytes = 128L * 1024L,
		)
		val updater = createUpdater(engine)
		val updatesDir = File(tempCacheDir, "updates")
		val partFile = File(updatesDir, "${update.assetName}.part")
		val apkFile = File(updatesDir, update.assetName)

		try {
			val downloadJob = launch {
				updater.downloadAndInstall(update)
			}

			streamStarted.await()
			channel.writeFully(chunk)

			val activeState = updater.state.first { state ->
				state is AppUpdateState.Downloading && state.downloadedBytes > 0L
			}
			assertIs<AppUpdateState.Downloading>(activeState)
			assertTrue(partFile.exists() && partFile.length() > 0L)

			downloadJob.cancelAndJoin()
		} finally {
			channel.close()
		}

		assertFalse(partFile.exists(), "Expected .part file to be deleted after cancellation")
		assertFalse(apkFile.exists(), "Expected no .apk file after cancellation")
		assertEquals(AppUpdateState.Available(update), updater.state.value)
	}
}
