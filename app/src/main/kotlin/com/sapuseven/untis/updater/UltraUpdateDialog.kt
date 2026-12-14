package com.sapuseven.untis.updater

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sapuseven.untis.core.domain.updater.AppUpdateInfo
import com.sapuseven.untis.core.domain.updater.AppUpdateState
import com.sapuseven.untis.core.domain.updater.AppUpdater
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraDialog
import com.sapuseven.untis.core.ui.common.UltraPalette
import kotlinx.coroutines.launch
import com.sapuseven.untis.core.ui.common.UltraButtonDefaults
import com.sapuseven.untis.core.ui.common.UltraLinearProgressIndicator
import com.sapuseven.untis.core.ui.common.UltraTheme
import com.sapuseven.untis.core.ui.common.UltraText
import com.sapuseven.untis.core.ui.common.UltraTextButton
import java.util.Locale

@Composable
fun UltraUpdateDialog(
	state: AppUpdateState,
	updater: AppUpdater,
) {
	val update: AppUpdateInfo? = when (state) {
		is AppUpdateState.Available -> state.update
		is AppUpdateState.Downloading -> state.update
		is AppUpdateState.ReadyToInstall -> state.update
		is AppUpdateState.Error -> state.failedUpdate
		else -> null
	}
	if (update == null) return

	val isDark = LocalIsDarkTheme.current
	val scope = rememberCoroutineScope()
	val canDismiss = state !is AppUpdateState.Downloading

	UltraDialog(
		show = true,
		title = "Update available • v${update.versionName}",
		summary = buildString {
			append("Installed: v${updater.currentVersionName} (${updater.currentFlavor})")
			if (update.isPreRelease) append(" • Pre-release")
		},
		onDismissRequest = {
			if (canDismiss) updater.dismissUpdateDialog()
		},
	) {
		Column(
			verticalArrangement = Arrangement.spacedBy(12.dp),
			modifier = Modifier.fillMaxWidth(),
		) {
			if (update.releaseNotes.isNotBlank()) {
				val notesShape = SquircleShape(12.dp)
				Box(
					modifier = Modifier
						.fillMaxWidth()
						.heightIn(min = 64.dp, max = 220.dp)
						.clip(notesShape)
						.background(UltraPalette.raised(isDark).copy(alpha = 0.72f))
						.border(1.dp, UltraPalette.hairline(isDark), notesShape)
						.padding(12.dp)
						.verticalScroll(rememberScrollState()),
				) {
					UltraText(
						text = formatReadableChangelog(update.releaseNotes),
						fontSize = 13.sp,
						lineHeight = 19.sp,
						color = UltraPalette.textPrimary(isDark),
					)
				}
			}

			UltraText(
				text = buildString {
					append(update.assetName)
					if (update.assetSizeBytes > 0L) {
						append(" (${formatMegabytes(update.assetSizeBytes)})")
					}
				},
				style = TextStyle(fontFeatureSettings = "tnum", fontSize = 12.sp),
				color = UltraPalette.textMuted(isDark),
			)

			when (state) {
				is AppUpdateState.Downloading -> {
					Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
						UltraLinearProgressIndicator(
							progress = state.progressFraction,
							modifier = Modifier.fillMaxWidth(),
						)
						val percent = state.progressFraction?.let { "${(it * 100).toInt()}%" } ?: "…"
						val totalText = if (state.totalBytes > 0L) " / ${formatMegabytes(state.totalBytes)}" else ""
						UltraText(
							text = "Downloading APK… $percent (${formatMegabytes(state.downloadedBytes)}$totalText)",
							style = TextStyle(fontFeatureSettings = "tnum", fontSize = 12.sp),
							color = UltraPalette.textSecondary(isDark),
						)
					}
				}

				is AppUpdateState.ReadyToInstall -> {
					UltraText(
						text = if (state.needsInstallPermission) {
							"Allow \"Install unknown apps\" for UltraUntis, then tap Install APK."
						} else {
							"APK downloaded and ready. Tap Install APK if the system installer did not open."
						},
						fontSize = 13.sp,
						fontWeight = FontWeight.Medium,
						color = UltraTheme.colorScheme.primary,
					)
				}

				is AppUpdateState.Error -> {
					UltraText(
						text = state.message,
						fontSize = 13.sp,
						color = UltraTheme.colorScheme.error,
					)
				}

				else -> Unit
			}

			Spacer(Modifier.height(2.dp))

			Row(
				horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
				modifier = Modifier.fillMaxWidth(),
			) {
				if (canDismiss) {
					UltraTextButton(
						text = "Later",
						onClick = { updater.dismissUpdateDialog() },
					)
				}
				when (state) {
					is AppUpdateState.Downloading -> {
						UltraTextButton(
							text = "Downloading…",
							enabled = false,
							onClick = {},
						)
					}

					is AppUpdateState.ReadyToInstall -> {
						UltraTextButton(
							text = "Install APK",
							colors = UltraButtonDefaults.textButtonColorsPrimary(),
							onClick = { updater.launchPendingInstaller() },
						)
					}

					else -> {
						UltraTextButton(
							text = "Download & Install",
							colors = UltraButtonDefaults.textButtonColorsPrimary(),
							onClick = {
								scope.launch { updater.downloadAndInstall(update) }
							},
						)
					}
				}
			}
		}
	}
}

private fun formatReadableChangelog(rawMarkdown: String): String =
	rawMarkdown
		.lines()
		.joinToString("\n") { line ->
			val trimmed = line.trim()
			when {
				trimmed.startsWith("### ") -> trimmed.removePrefix("### ").trim()
				trimmed.startsWith("## ") -> trimmed.removePrefix("## ").trim()
				trimmed.startsWith("# ") -> trimmed.removePrefix("# ").trim()
				trimmed.startsWith("- ") -> "• " + trimmed.removePrefix("- ").trim()
				trimmed.startsWith("* ") -> "• " + trimmed.removePrefix("* ").trim()
				else -> trimmed
			}.replace("**", "")
		}
		.trim()

private fun formatMegabytes(bytes: Long): String =
	String.format(Locale.US, "%.1f MB", bytes.toDouble() / (1024.0 * 1024.0))
