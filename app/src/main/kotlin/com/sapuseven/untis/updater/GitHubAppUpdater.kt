package com.sapuseven.untis.updater

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import com.sapuseven.untis.BuildConfig
import com.sapuseven.untis.core.datastore.GlobalSettingsDataSource
import com.sapuseven.untis.core.domain.updater.AppUpdateInfo
import com.sapuseven.untis.core.domain.updater.AppUpdateState
import com.sapuseven.untis.core.domain.updater.AppUpdater
import com.sapuseven.untis.core.domain.updater.SemVerParser
import com.sapuseven.untis.core.domain.util.runSuspendCatching
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import io.ktor.client.HttpClient
import io.ktor.client.engine.HttpClientEngineFactory
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.HttpTimeoutConfig
import io.ktor.client.plugins.timeout
import io.ktor.client.request.header
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.HttpResponse
import io.ktor.client.statement.bodyAsChannel
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.contentLength
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.net.URL
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AppUpdaterModule {
	@Binds
	@Singleton
	abstract fun bindAppUpdater(impl: GitHubAppUpdater): AppUpdater
}

@Serializable
private data class GitHubReleaseDto(
	@SerialName("tag_name") val tagName: String = "",
	val name: String = "",
	val body: String = "",
	val draft: Boolean = false,
	val prerelease: Boolean = false,
	@SerialName("html_url") val htmlUrl: String = "",
	val assets: List<GitHubAssetDto> = emptyList(),
)

@Serializable
private data class GitHubAssetDto(
	val name: String = "",
	@SerialName("browser_download_url") val browserDownloadUrl: String = "",
	val size: Long = 0L,
)

private sealed interface RedirectStep<out T> {
	data class Redirect(val url: String) : RedirectStep<Nothing>
	data class Completed<T>(val value: T) : RedirectStep<T>
}

@Singleton
class GitHubAppUpdater internal constructor(
	private val context: Context,
	private val globalSettingsDataSource: GlobalSettingsDataSource,
	private val httpClientEngineFactory: HttpClientEngineFactory<*>,
	private val json: Json,
	override val currentVersionName: String,
	override val currentFlavor: String,
) : AppUpdater {
	@Inject
	constructor(
		@ApplicationContext context: Context,
		globalSettingsDataSource: GlobalSettingsDataSource,
		httpClientEngineFactory: HttpClientEngineFactory<*>,
		json: Json,
	) : this(
		context = context,
		globalSettingsDataSource = globalSettingsDataSource,
		httpClientEngineFactory = httpClientEngineFactory,
		json = json,
		currentVersionName = BuildConfig.VERSION_NAME,
		currentFlavor = BuildConfig.FLAVOR.lowercase().ifBlank { "gms" },
	)

	companion object {
		private const val GITHUB_LATEST_RELEASE_URL =
			"https://api.github.com/repos/danloGIT/UltraUntis/releases/latest"
		private const val GITHUB_RELEASES_URL =
			"https://api.github.com/repos/danloGIT/UltraUntis/releases?per_page=15"
		private const val CHECK_THROTTLE_MILLIS = 4L * 60L * 60L * 1000L
		private const val CONNECT_TIMEOUT_MS = 12_000
		private const val READ_TIMEOUT_MS = 30_000
		private const val MAX_REDIRECTS = 6
	}

	private val checkMutex = Mutex()
	private val downloadMutex = Mutex()
	private val startupCheckStarted = AtomicBoolean(false)
	private val _state = MutableStateFlow<AppUpdateState>(AppUpdateState.Idle)
	private var pendingApkFile: File? = null
	private var pendingUpdateInfo: AppUpdateInfo? = null

	private val httpClient: HttpClient by lazy {
		HttpClient(httpClientEngineFactory) {
			followRedirects = false
			expectSuccess = false
			install(HttpTimeout) {
				connectTimeoutMillis = CONNECT_TIMEOUT_MS.toLong()
				socketTimeoutMillis = READ_TIMEOUT_MS.toLong()
				requestTimeoutMillis = HttpTimeoutConfig.INFINITE_TIMEOUT_MS
			}
		}
	}

	override val state: StateFlow<AppUpdateState> = _state.asStateFlow()

	override suspend fun checkForUpdatesIfDue() {
		if (!startupCheckStarted.compareAndSet(false, true)) return
		val settings = runSuspendCatching { globalSettingsDataSource.getSettings().first() }.getOrNull() ?: return
		val lastCheck = if (settings.hasLastUpdateCheckEpochMillis()) settings.lastUpdateCheckEpochMillis else 0L
		val elapsed = System.currentTimeMillis() - lastCheck
		if (elapsed in 0 until CHECK_THROTTLE_MILLIS) return
		checkForUpdates(manual = false)
	}

	override suspend fun checkForUpdates(manual: Boolean): AppUpdateState = checkMutex.withLock {
		val currentActive = _state.value
		if (currentActive is AppUpdateState.Downloading) return@withLock currentActive
		if (manual) {
			_state.value = AppUpdateState.Checking
		}

		val includePreReleases = runSuspendCatching {
			val settings = globalSettingsDataSource.getSettings().first()
			if (settings.hasUpdateIncludePreReleases()) settings.updateIncludePreReleases else false
		}.getOrDefault(false)

		val resultState = withContext(Dispatchers.IO) {
			runSuspendCatching {
				val candidate = fetchLatestMatchingRelease(includePreReleases)
				recordCheckTimestamp()
				if (candidate != null && SemVerParser.isNewer(candidate.tagName, currentVersionName)) {
					AppUpdateState.Available(candidate)
				} else if (manual) {
					AppUpdateState.UpToDate(currentVersionName)
				} else {
					AppUpdateState.Idle
				}
			}.getOrElse { error ->
				if (manual) {
					AppUpdateState.Error(error.message ?: "Unable to check GitHub Releases")
				} else {
					AppUpdateState.Idle
				}
			}
		}

		_state.value = resultState
		return@withLock resultState
	}

	override suspend fun downloadAndInstall(update: AppUpdateInfo) {
		if (!downloadMutex.tryLock()) return
		try {
			if (_state.value is AppUpdateState.Downloading) return

			_state.value = AppUpdateState.Downloading(
				update = update,
				progressFraction = if (update.assetSizeBytes > 0L) 0f else null,
				downloadedBytes = 0L,
				totalBytes = update.assetSizeBytes,
			)

			val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
			val safeName = sanitizeApkFileName(update.assetName)
			val partFile = File(updatesDir, "$safeName.part")
			val apkFile = File(updatesDir, safeName)

			withContext(Dispatchers.IO) {
				try {
					runSuspendCatching {
						updatesDir.listFiles()?.forEach { file ->
							if (file.isFile && file.name.endsWith(".apk", ignoreCase = true)) {
								file.delete()
							}
						}

						if (partFile.exists()) partFile.delete()
						if (apkFile.exists()) apkFile.delete()

						executeFollowingHttpsRedirects(
							url = update.assetDownloadUrl,
							acceptHeader = "application/octet-stream",
						) { response ->
							val code = response.status.value
							if (code !in 200..299) {
								error("Download failed (HTTP $code)")
							}
							val totalBytes = response.contentLength()?.takeIf { it > 0L } ?: update.assetSizeBytes
							var downloaded = 0L
							var lastUiEmitMs = 0L
							val buffer = ByteArray(16 * 1024)
							val channel = response.bodyAsChannel()

							FileOutputStream(partFile).use { output ->
								while (true) {
									currentCoroutineContext().ensureActive()
									val read = channel.readAvailable(buffer, 0, buffer.size)
									if (read == -1) break
									if (read == 0) continue
									output.write(buffer, 0, read)
									downloaded += read
									val now = System.currentTimeMillis()
									if (now - lastUiEmitMs >= 100L || (totalBytes > 0L && downloaded >= totalBytes)) {
										lastUiEmitMs = now
										val fraction = if (totalBytes > 0L) {
											(downloaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f)
										} else {
											null
										}
										_state.value = AppUpdateState.Downloading(
											update = update,
											progressFraction = fraction,
											downloadedBytes = downloaded,
											totalBytes = totalBytes,
										)
									}
								}
								output.flush()
							}
						}

						if (!partFile.renameTo(apkFile)) {
							partFile.copyTo(apkFile, overwrite = true)
							partFile.delete()
						}

						pendingApkFile = apkFile
						pendingUpdateInfo = update

						withContext(Dispatchers.Main) {
							val apk = pendingApkFile
							if (apk == null || !apk.exists()) {
								_state.value = AppUpdateState.Error("Downloaded APK file missing", failedUpdate = update)
							} else if (needsInstallPermissionPrompt()) {
								_state.value = AppUpdateState.ReadyToInstall(update, needsInstallPermission = true)
								openUnknownSourcesSettings()
							} else {
								launchInstallerIntent(apk)
								_state.value = AppUpdateState.ReadyToInstall(update, needsInstallPermission = false)
							}
						}
					}.onFailure { error ->
						partFile.delete()
						_state.value = AppUpdateState.Error(
							message = error.message ?: "APK download failed",
							failedUpdate = update,
						)
					}
				} catch (e: CancellationException) {
					partFile.delete()
					if (_state.value is AppUpdateState.Downloading) {
						_state.value = AppUpdateState.Available(update)
					}
					throw e
				}
			}
		} finally {
			downloadMutex.unlock()
		}
	}

	override fun launchPendingInstaller(): Boolean {
		val apk = pendingApkFile?.takeIf { it.exists() } ?: return false
		val info = pendingUpdateInfo ?: return false
		if (needsInstallPermissionPrompt()) {
			_state.value = AppUpdateState.ReadyToInstall(info, needsInstallPermission = true)
			openUnknownSourcesSettings()
			return false
		}
		launchInstallerIntent(apk)
		_state.value = AppUpdateState.ReadyToInstall(info, needsInstallPermission = false)
		return true
	}

	override fun dismissUpdateDialog() {
		if (_state.value !is AppUpdateState.Downloading) {
			_state.value = AppUpdateState.Idle
		}
	}

	private suspend fun recordCheckTimestamp() {
		runSuspendCatching {
			globalSettingsDataSource.updateSettings {
				lastUpdateCheckEpochMillis = System.currentTimeMillis()
			}
		}
	}

	private suspend fun fetchLatestMatchingRelease(includePreReleases: Boolean): AppUpdateInfo? {
		val endpoint = if (includePreReleases) GITHUB_RELEASES_URL else GITHUB_LATEST_RELEASE_URL
		return executeFollowingHttpsRedirects(
			url = endpoint,
			acceptHeader = "application/vnd.github+json",
			requestTimeoutMs = READ_TIMEOUT_MS.toLong(),
		) { response ->
			val responseCode = response.status.value
			if (!includePreReleases && responseCode == 404) {
				return@executeFollowingHttpsRedirects null
			}
			if (responseCode !in 200..299) {
				error("GitHub API returned HTTP $responseCode")
			}
			val bodyText = response.bodyAsText()
			if (includePreReleases) {
				val releases = json.decodeFromString<List<GitHubReleaseDto>>(bodyText)
				var bestCandidate: AppUpdateInfo? = null
				for (release in releases) {
					val parsed = parseReleaseDto(release, allowPreRelease = true) ?: continue
					if (bestCandidate == null || SemVerParser.isNewer(parsed.tagName, bestCandidate.tagName)) {
						bestCandidate = parsed
					}
				}
				bestCandidate
			} else {
				val release = json.decodeFromString<GitHubReleaseDto>(bodyText)
				parseReleaseDto(release, allowPreRelease = false)
			}
		}
	}

	private fun parseReleaseDto(release: GitHubReleaseDto, allowPreRelease: Boolean): AppUpdateInfo? {
		if (release.draft) return null
		val tagName = release.tagName.trim()
		if (tagName.isBlank()) return null
		val title = release.name.trim().ifBlank { tagName }
		val isPreRelease = release.prerelease || SemVerParser.isPreReleaseTag(tagName, title)
		if (!allowPreRelease && isPreRelease) return null

		val parsedSemVer = SemVerParser.parse(tagName) ?: return null
		val expectedSuffix = "-$currentFlavor.apk"
		var matchedName: String? = null
		var matchedUrl: String? = null
		var matchedSize = 0L

		for (asset in release.assets) {
			val name = asset.name.trim()
			val downloadUrl = asset.browserDownloadUrl.trim()
			if (name.endsWith(expectedSuffix, ignoreCase = true) && downloadUrl.isNotBlank()) {
				matchedName = name
				matchedUrl = requireHttpsUrl(downloadUrl)
				matchedSize = asset.size
				break
			}
		}

		if (matchedName == null || matchedUrl == null) return null

		return AppUpdateInfo(
			tagName = tagName,
			versionName = "${parsedSemVer.major}.${parsedSemVer.minor}.${parsedSemVer.patch}" +
				(parsedSemVer.preRelease?.let { "-$it" } ?: ""),
			title = title,
			releaseNotes = release.body.trim(),
			isPreRelease = isPreRelease,
			htmlUrl = release.htmlUrl.trim(),
			assetName = matchedName,
			assetDownloadUrl = matchedUrl,
			assetSizeBytes = matchedSize,
		)
	}

	private suspend fun <T> executeFollowingHttpsRedirects(
		url: String,
		acceptHeader: String,
		requestTimeoutMs: Long? = null,
		block: suspend (HttpResponse) -> T,
	): T {
		var currentUrl = requireHttpsUrl(url)
		repeat(MAX_REDIRECTS) {
			val step = httpClient.prepareGet(currentUrl) {
				header(HttpHeaders.Accept, acceptHeader)
				header(HttpHeaders.UserAgent, "UltraUntis/$currentVersionName")
				if (requestTimeoutMs != null) {
					timeout {
						this.requestTimeoutMillis = requestTimeoutMs
					}
				}
			}.execute { response ->
				val code = response.status.value
				if (code == 301 || code == 302 || code == 303 || code == 307 || code == 308) {
					val location = response.headers[HttpHeaders.Location]
					if (location.isNullOrBlank()) {
						error("Redirect response missing Location header")
					}
					val resolved = requireHttpsUrl(URL(URL(currentUrl), location).toString())
					RedirectStep.Redirect(resolved)
				} else {
					RedirectStep.Completed(block(response))
				}
			}
			when (step) {
				is RedirectStep.Redirect -> currentUrl = step.url
				is RedirectStep.Completed -> return step.value
			}
		}
		error("Too many redirects while contacting GitHub")
	}

	private fun requireHttpsUrl(rawUrl: String): String {
		val parsed = runCatching { URL(rawUrl) }.getOrElse {
			error("Invalid update URL: $rawUrl")
		}
		if (!parsed.protocol.equals("https", ignoreCase = true) || parsed.host.isNullOrBlank()) {
			error("Refusing non-HTTPS URL: $rawUrl")
		}
		return parsed.toString()
	}

	private fun needsInstallPermissionPrompt(): Boolean =
		Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && !context.packageManager.canRequestPackageInstalls()

	private fun openUnknownSourcesSettings() {
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
			val intent = Intent(
				Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
				Uri.parse("package:${context.packageName}")
			).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
			context.startActivity(intent)
		}
	}

	private fun launchInstallerIntent(apkFile: File) {
		val apkUri = FileProvider.getUriForFile(
			context,
			"${context.packageName}.fileprovider",
			apkFile,
		)
		val intent = Intent(Intent.ACTION_VIEW).apply {
			setDataAndType(apkUri, "application/vnd.android.package-archive")
			addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_GRANT_READ_URI_PERMISSION)
		}
		context.startActivity(intent)
	}

	private fun sanitizeApkFileName(rawName: String): String {
		val base = rawName.substringAfterLast('/').replace(Regex("[^A-Za-z0-9._-]"), "_")
		return if (base.endsWith(".apk", ignoreCase = true)) base else "$base.apk"
	}
}
