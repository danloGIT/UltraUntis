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
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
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

@Singleton
class GitHubAppUpdater @Inject constructor(
	@param:ApplicationContext private val context: Context,
	private val globalSettingsDataSource: GlobalSettingsDataSource,
) : AppUpdater {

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
	private val startupCheckStarted = AtomicBoolean(false)
	private val _state = MutableStateFlow<AppUpdateState>(AppUpdateState.Idle)
	private var pendingApkFile: File? = null
	private var pendingUpdateInfo: AppUpdateInfo? = null

	override val state: StateFlow<AppUpdateState> = _state.asStateFlow()
	override val currentVersionName: String = BuildConfig.VERSION_NAME
	override val currentFlavor: String = BuildConfig.FLAVOR.lowercase().ifBlank { "gms" }

	override suspend fun checkForUpdatesIfDue() {
		if (!startupCheckStarted.compareAndSet(false, true)) return
		val settings = runCatching { globalSettingsDataSource.getSettings().first() }.getOrNull() ?: return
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

		val includePreReleases = runCatching {
			val settings = globalSettingsDataSource.getSettings().first()
			if (settings.hasUpdateIncludePreReleases()) settings.updateIncludePreReleases else false
		}.getOrDefault(false)

		val resultState = withContext(Dispatchers.IO) {
			runCatching {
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
		if (_state.value is AppUpdateState.Downloading) return

		_state.value = AppUpdateState.Downloading(
			update = update,
			progressFraction = if (update.assetSizeBytes > 0L) 0f else null,
			downloadedBytes = 0L,
			totalBytes = update.assetSizeBytes,
		)

		withContext(Dispatchers.IO) {
			runCatching {
				val updatesDir = File(context.cacheDir, "updates").apply { mkdirs() }
				updatesDir.listFiles()?.forEach { file ->
					if (file.isFile && file.name.endsWith(".apk", ignoreCase = true)) {
						file.delete()
					}
				}

				val safeName = sanitizeApkFileName(update.assetName)
				val partFile = File(updatesDir, "$safeName.part")
				val apkFile = File(updatesDir, safeName)
				if (partFile.exists()) partFile.delete()
				if (apkFile.exists()) apkFile.delete()

				val connection = openFollowingRedirects(
					url = update.assetDownloadUrl,
					acceptHeader = "application/octet-stream",
				)
				try {
					val code = connection.responseCode
					if (code !in 200..299) {
						error("Download failed (HTTP $code)")
					}
					val totalBytes = connection.contentLengthLong.takeIf { it > 0L } ?: update.assetSizeBytes
					var downloaded = 0L
					var lastUiEmitMs = 0L
					val buffer = ByteArray(16 * 1024)

					connection.inputStream.use { input ->
						FileOutputStream(partFile).use { output ->
							while (true) {
								val read = input.read(buffer)
								if (read == -1) break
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
				} finally {
					connection.disconnect()
				}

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
				_state.value = AppUpdateState.Error(
					message = error.message ?: "APK download failed",
					failedUpdate = update,
				)
			}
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
		runCatching {
			globalSettingsDataSource.updateSettings {
				lastUpdateCheckEpochMillis = System.currentTimeMillis()
			}
		}
	}

	private fun fetchLatestMatchingRelease(includePreReleases: Boolean): AppUpdateInfo? {
		val endpoint = if (includePreReleases) GITHUB_RELEASES_URL else GITHUB_LATEST_RELEASE_URL
		val connection = openFollowingRedirects(
			url = endpoint,
			acceptHeader = "application/vnd.github+json",
		)
		try {
			val responseCode = connection.responseCode
			if (!includePreReleases && responseCode == 404) {
				return null
			}
			if (responseCode !in 200..299) {
				error("GitHub API returned HTTP $responseCode")
			}
			val bodyText = connection.inputStream.bufferedReader().use { it.readText() }
			return if (includePreReleases) {
				val array = JSONArray(bodyText)
				var bestCandidate: AppUpdateInfo? = null
				for (i in 0 until array.length()) {
					val obj = array.optJSONObject(i) ?: continue
					val parsed = parseReleaseObject(obj, allowPreRelease = true) ?: continue
					if (bestCandidate == null || SemVerParser.isNewer(parsed.tagName, bestCandidate.tagName)) {
						bestCandidate = parsed
					}
				}
				bestCandidate
			} else {
				val obj = JSONObject(bodyText)
				parseReleaseObject(obj, allowPreRelease = false)
			}
		} finally {
			connection.disconnect()
		}
	}

	private fun parseReleaseObject(obj: JSONObject, allowPreRelease: Boolean): AppUpdateInfo? {
		if (obj.optBoolean("draft", false)) return null
		val tagName = obj.optString("tag_name").trim()
		if (tagName.isBlank()) return null
		val title = obj.optString("name").trim().ifBlank { tagName }
		val isPreRelease = obj.optBoolean("prerelease", false) || SemVerParser.isPreReleaseTag(tagName, title)
		if (!allowPreRelease && isPreRelease) return null

		val parsedSemVer = SemVerParser.parse(tagName) ?: return null
		val assets = obj.optJSONArray("assets") ?: return null
		val expectedSuffix = "-$currentFlavor.apk"
		var matchedName: String? = null
		var matchedUrl: String? = null
		var matchedSize = 0L

		for (i in 0 until assets.length()) {
			val asset = assets.optJSONObject(i) ?: continue
			val name = asset.optString("name").trim()
			val downloadUrl = asset.optString("browser_download_url").trim()
			if (name.endsWith(expectedSuffix, ignoreCase = true) && downloadUrl.isNotBlank()) {
				matchedName = name
				matchedUrl = downloadUrl
				matchedSize = asset.optLong("size", 0L)
				break
			}
		}

		if (matchedName == null || matchedUrl == null) return null

		return AppUpdateInfo(
			tagName = tagName,
			versionName = "${parsedSemVer.major}.${parsedSemVer.minor}.${parsedSemVer.patch}" +
				(parsedSemVer.preRelease?.let { "-$it" } ?: ""),
			title = title,
			releaseNotes = obj.optString("body").trim(),
			isPreRelease = isPreRelease,
			htmlUrl = obj.optString("html_url").trim(),
			assetName = matchedName,
			assetDownloadUrl = matchedUrl,
			assetSizeBytes = matchedSize,
		)
	}

	private fun openFollowingRedirects(url: String, acceptHeader: String): HttpURLConnection {
		var currentUrl = url
		repeat(MAX_REDIRECTS) {
			val connection = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
				instanceFollowRedirects = false
				connectTimeout = CONNECT_TIMEOUT_MS
				readTimeout = READ_TIMEOUT_MS
				requestMethod = "GET"
				setRequestProperty("Accept", acceptHeader)
				setRequestProperty("User-Agent", "UltraUntis/$currentVersionName")
			}
			val code = connection.responseCode
			if (code == HttpURLConnection.HTTP_MOVED_PERM ||
				code == HttpURLConnection.HTTP_MOVED_TEMP ||
				code == HttpURLConnection.HTTP_SEE_OTHER ||
				code == 307 ||
				code == 308
			) {
				val location = connection.getHeaderField("Location")
				connection.disconnect()
				if (location.isNullOrBlank()) {
					error("Redirect response missing Location header")
				}
				currentUrl = URL(URL(currentUrl), location).toString()
			} else {
				return connection
			}
		}
		error("Too many redirects while contacting GitHub")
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
