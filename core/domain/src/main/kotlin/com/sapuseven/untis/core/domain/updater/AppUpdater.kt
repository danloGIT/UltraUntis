package com.sapuseven.untis.core.domain.updater

import kotlinx.coroutines.flow.StateFlow

data class AppUpdateInfo(
	val tagName: String,
	val versionName: String,
	val title: String,
	val releaseNotes: String,
	val isPreRelease: Boolean,
	val htmlUrl: String,
	val assetName: String,
	val assetDownloadUrl: String,
	val assetSizeBytes: Long,
)

sealed interface AppUpdateState {
	data object Idle : AppUpdateState

	data object Checking : AppUpdateState

	data class UpToDate(val currentVersion: String) : AppUpdateState

	data class Available(val update: AppUpdateInfo) : AppUpdateState

	data class Downloading(
		val update: AppUpdateInfo,
		val progressFraction: Float?,
		val downloadedBytes: Long,
		val totalBytes: Long,
	) : AppUpdateState

	data class ReadyToInstall(
		val update: AppUpdateInfo,
		val needsInstallPermission: Boolean = false,
	) : AppUpdateState

	data class Error(
		val message: String,
		val failedUpdate: AppUpdateInfo? = null,
	) : AppUpdateState
}

interface AppUpdater {
	val state: StateFlow<AppUpdateState>
	val currentVersionName: String
	val currentFlavor: String

	suspend fun checkForUpdatesIfDue()
	suspend fun checkForUpdates(manual: Boolean = true): AppUpdateState
	suspend fun downloadAndInstall(update: AppUpdateInfo)
	fun launchPendingInstaller(): Boolean
	fun dismissUpdateDialog()
}

data class SemVer(
	val major: Int,
	val minor: Int,
	val patch: Int,
	val preRelease: String? = null,
) : Comparable<SemVer> {
	val isPreRelease: Boolean get() = !preRelease.isNullOrBlank()

	override fun compareTo(other: SemVer): Int {
		if (major != other.major) return major.compareTo(other.major)
		if (minor != other.minor) return minor.compareTo(other.minor)
		if (patch != other.patch) return patch.compareTo(other.patch)

		val aPre = preRelease
		val bPre = other.preRelease
		if (aPre == null && bPre == null) return 0
		if (aPre == null) return 1
		if (bPre == null) return -1

		val aParts = aPre.split('.')
		val bParts = bPre.split('.')
		val max = maxOf(aParts.size, bParts.size)
		for (i in 0 until max) {
			val aToken = aParts.getOrNull(i) ?: return -1
			val bToken = bParts.getOrNull(i) ?: return 1
			val aNum = aToken.toIntOrNull()
			val bNum = bToken.toIntOrNull()
			val cmp = when {
				aNum != null && bNum != null -> aNum.compareTo(bNum)
				aNum != null -> -1
				bNum != null -> 1
				else -> aToken.compareTo(bToken, ignoreCase = true)
			}
			if (cmp != 0) return cmp
		}
		return 0
	}
}

object SemVerParser {
	private val debugSuffixRegex = Regex("-DEBUG$", RegexOption.IGNORE_CASE)

	fun parse(rawVersion: String): SemVer? {
		val cleaned = rawVersion
			.trim()
			.substringBefore('+')
			.replace(debugSuffixRegex, "")
			.removePrefix("v")
			.removePrefix("V")
		if (cleaned.isBlank()) return null

		val dashIndex = cleaned.indexOf('-')
		val core = if (dashIndex >= 0) cleaned.substring(0, dashIndex) else cleaned
		val preRelease = if (dashIndex >= 0) cleaned.substring(dashIndex + 1).takeIf { it.isNotBlank() } else null

		val segments = core.split('.')
		if (segments.isEmpty() || segments.size > 3) return null
		val major = segments.getOrNull(0)?.toIntOrNull() ?: return null
		val minor = segments.getOrNull(1)?.toIntOrNull() ?: 0
		val patch = segments.getOrNull(2)?.toIntOrNull() ?: 0
		return SemVer(major = major, minor = minor, patch = patch, preRelease = preRelease)
	}

	fun isPreReleaseTag(rawVersion: String, releaseName: String = ""): Boolean {
		val parsed = parse(rawVersion)
		if (parsed?.isPreRelease == true) return true
		val combined = "$rawVersion $releaseName".lowercase()
		return combined.contains("-alpha") ||
			combined.contains("-beta") ||
			combined.contains("-rc") ||
			combined.contains("prerelease")
	}

	fun isNewer(candidateRaw: String, currentRaw: String): Boolean {
		val candidate = parse(candidateRaw) ?: return false
		val current = parse(currentRaw) ?: return false
		return candidate > current
	}
}
