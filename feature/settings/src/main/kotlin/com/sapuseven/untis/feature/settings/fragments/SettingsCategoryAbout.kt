package com.sapuseven.untis.feature.settings.fragments

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.sapuseven.untis.core.domain.updater.AppUpdateState
import com.sapuseven.untis.core.ui.branding.AppBrand
import com.sapuseven.untis.core.ui.branding.BrandHeroBanner
import com.sapuseven.untis.core.ui.common.LocalUltraToast
import com.sapuseven.untis.core.ui.common.SmallCircularProgressIndicator
import com.sapuseven.untis.core.ui.common.UltraDialog
import com.sapuseven.untis.core.ui.common.UltraHaptic
import com.sapuseven.untis.core.ui.common.UltraSwitchPreference
import com.sapuseven.untis.core.ui.common.UltraToastTone
import com.sapuseven.untis.core.ui.common.rememberUltraHaptics
import com.sapuseven.untis.core.ui.preferences.AnimatedPreferenceVisibility
import com.sapuseven.untis.core.ui.preferences.Preference
import com.sapuseven.untis.core.ui.preferences.PreferenceGroup
import com.sapuseven.untis.feature.settings.R
import com.sapuseven.untis.feature.settings.SettingsViewModel
import com.sapuseven.untis.feature.settings.model.GitHubApi.URL_GITHUB_MAINTAINER
import com.sapuseven.untis.feature.settings.model.GitHubApi.URL_GITHUB_PRIVACY_POLICY
import com.sapuseven.untis.feature.settings.model.GitHubApi.URL_GITHUB_REPOSITORY
import com.sapuseven.untis.feature.settings.navigation.SettingsRoute
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.TextButton

private const val DEVELOPER_UNLOCK_TAP_COUNT = 7
private const val DEVELOPER_TAP_WINDOW_MS = 2_500L

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsCategoryAbout(
	navController: NavController,
	viewModel: SettingsViewModel,
) {
	val context = LocalContext.current
	val uriHandler = LocalUriHandler.current
	val ultraToast = LocalUltraToast.current
	val externalSourceDialog = remember { mutableStateOf(false) }
	val performHaptic = rememberUltraHaptics()
	var headerTapCount by remember { mutableIntStateOf(0) }
	var lastHeaderTapMs by remember { mutableLongStateOf(0L) }
	var showEasterEgg by remember { mutableStateOf(false) }

	var versionTapCount by remember { mutableIntStateOf(0) }
	var lastVersionTapMs by remember { mutableLongStateOf(0L) }

	val updateState by viewModel.updateState.collectAsStateWithLifecycle()
	val includePreReleases by viewModel.includePreReleases.collectAsStateWithLifecycle()
	val developerUnlocked by viewModel.developerModeUnlocked.collectAsStateWithLifecycle()

	fun showStatusToast(message: String, tone: UltraToastTone = UltraToastTone.Info) {
		ultraToast?.show(message, tone = tone)
	}

	BrandHeroBanner(
		subtitle = stringResource(id = R.string.feature_settings_app_desc),
		brand = AppBrand.ULTRA_UNTIS,
		showChevron = false,
		onClick = {
			val now = System.currentTimeMillis()
			val nextCount = if (now - lastHeaderTapMs <= DEVELOPER_TAP_WINDOW_MS) headerTapCount + 1 else 1
			lastHeaderTapMs = now
			if (nextCount >= 5) {
				headerTapCount = 0
				performHaptic(UltraHaptic.Confirm)
				showEasterEgg = true
			} else {
				headerTapCount = nextCount
				performHaptic(UltraHaptic.Tick)
			}
		},
		modifier = Modifier
			.fillMaxWidth()
			.padding(horizontal = 12.dp, vertical = 4.dp),
	)

	Spacer(Modifier.height(4.dp))

	PreferenceGroup(stringResource(id = R.string.feature_settings_category_updates)) {
		val updateSummary = when (val state = updateState) {
			AppUpdateState.Checking -> stringResource(R.string.feature_settings_update_checking)
			is AppUpdateState.UpToDate -> stringResource(R.string.feature_settings_update_uptodate, state.currentVersion)
			is AppUpdateState.Available -> stringResource(R.string.feature_settings_update_available, state.update.versionName)
			is AppUpdateState.Downloading -> {
				val pct = state.progressFraction?.let { " ${(it * 100).toInt()}%" }.orEmpty()
				stringResource(R.string.feature_settings_update_downloading, pct)
			}
			is AppUpdateState.ReadyToInstall -> stringResource(R.string.feature_settings_update_ready, state.update.versionName)
			is AppUpdateState.Error -> stringResource(R.string.feature_settings_update_failed, state.message)
			AppUpdateState.Idle -> stringResource(id = R.string.feature_settings_preference_check_updates_desc)
		}

		Preference(
			title = stringResource(id = R.string.feature_settings_preference_check_updates),
			summary = updateSummary,
			onClick = {
				if (updateState !is AppUpdateState.Checking && updateState !is AppUpdateState.Downloading) {
					performHaptic(UltraHaptic.Tap)
					viewModel.checkForUpdatesManual()
				}
			},
			endActions = if (updateState is AppUpdateState.Checking || updateState is AppUpdateState.Downloading) {
				{ SmallCircularProgressIndicator() }
			} else {
				null
			},
			leadingContent = {
				Icon(
					painter = painterResource(R.drawable.feature_settings_info),
					contentDescription = null,
					tint = Color(0xFF30D158)
				)
			}
		)

		UltraSwitchPreference(
			title = stringResource(id = R.string.feature_settings_preference_include_prereleases),
			summary = stringResource(id = R.string.feature_settings_preference_include_prereleases_desc),
			checked = includePreReleases,
			onCheckedChange = { enabled ->
				performHaptic(if (enabled) UltraHaptic.ToggleOn else UltraHaptic.ToggleOff)
				viewModel.setIncludePreReleases(enabled)
			},
		)
	}

	Spacer(Modifier.height(4.dp))

	PreferenceGroup(stringResource(R.string.feature_settings_group_project_info)) {
		Preference(
			title = stringResource(R.string.feature_settings_preference_info_app_version),
			summary = "${viewModel.appUpdater.currentVersionName} (${viewModel.appUpdater.currentFlavor})",
			onClick = {
				if (developerUnlocked) {
					performHaptic(UltraHaptic.Tap)
					navController.navigate(SettingsRoute.DeveloperSuite)
				} else {
					val now = System.currentTimeMillis()
					val nextCount = if (now - lastVersionTapMs <= DEVELOPER_TAP_WINDOW_MS) versionTapCount + 1 else 1
					lastVersionTapMs = now
					if (nextCount >= DEVELOPER_UNLOCK_TAP_COUNT) {
						versionTapCount = 0
						performHaptic(UltraHaptic.Confirm)
						viewModel.setDeveloperModeUnlocked(true)
						showStatusToast(context.getString(R.string.feature_settings_developer_unlocked), UltraToastTone.Success)
						navController.navigate(SettingsRoute.DeveloperSuite)
					} else {
						versionTapCount = nextCount
						performHaptic(UltraHaptic.Tick)
						val remaining = DEVELOPER_UNLOCK_TAP_COUNT - nextCount
						if (nextCount >= 3) {
							showStatusToast(context.getString(R.string.feature_settings_developer_taps_remaining, remaining))
						}
					}
				}
			},
			leadingContent = {
				Icon(
					painter = painterResource(R.drawable.feature_settings_info),
					contentDescription = null,
					tint = Color(0xFF2F7CF6)
				)
			}
		)

		AnimatedPreferenceVisibility(visible = developerUnlocked) {
			Preference(
				title = stringResource(R.string.feature_settings_developer_suite_title),
				summary = stringResource(R.string.feature_settings_developer_suite_desc),
				onClick = {
					performHaptic(UltraHaptic.Tap)
					navController.navigate(SettingsRoute.DeveloperSuite)
				},
				leadingContent = {
					Icon(
						painter = painterResource(com.sapuseven.untis.core.ui.R.drawable.core_ui_debug),
						contentDescription = null,
						tint = Color(0xFFFF8A1F),
						modifier = Modifier.size(22.dp),
					)
				}
			)
		}

		Preference(
			title = stringResource(R.string.feature_settings_preference_info_maintainer),
			summary = "danloGIT / Kardani",
			onClick = { uriHandler.openUri(URL_GITHUB_MAINTAINER) },
			leadingContent = {
				Icon(
					painter = painterResource(R.drawable.settings_about_contributor),
					contentDescription = null,
					tint = Color(0xFFFF4F79)
				)
			}
		)

		Preference(
			title = stringResource(R.string.feature_settings_preference_info_github),
			summary = URL_GITHUB_REPOSITORY.removePrefix("https://github.com/"),
			onClick = { uriHandler.openUri(URL_GITHUB_REPOSITORY) },
			leadingContent = {
				Icon(
					painter = painterResource(R.drawable.settings_info_github),
					contentDescription = null,
					tint = Color(0xFF5856D6)
				)
			}
		)

		Preference(
			title = stringResource(R.string.feature_settings_preference_info_license),
			summary = stringResource(R.string.feature_settings_preference_info_license_desc),
			onClick = { uriHandler.openUri("$URL_GITHUB_REPOSITORY/blob/main/LICENSE") },
			leadingContent = {
				Icon(
					painter = painterResource(R.drawable.settings_info_github),
					contentDescription = null,
					tint = Color(0xFF1DB974)
				)
			}
		)

		Preference(
			title = stringResource(R.string.feature_settings_preference_info_contributors),
			summary = stringResource(R.string.feature_settings_preference_info_contributors_desc),
			onClick = { externalSourceDialog.value = true },
			leadingContent = {
				Icon(
					painter = painterResource(R.drawable.settings_about_contributor),
					contentDescription = null,
					tint = Color(0xFFAF52DE)
				)
			}
		)

		Preference(
			title = stringResource(R.string.feature_settings_preference_info_libraries),
			summary = stringResource(R.string.feature_settings_preference_info_libraries_desc),
			onClick = { navController.navigate(SettingsRoute.About.Libraries) },
			leadingContent = {
				Icon(
					painter = painterResource(R.drawable.settings_about_library),
					contentDescription = null,
					tint = Color(0xFF00B8D4)
				)
			}
		)
	}

	Spacer(Modifier.height(4.dp))

	PreferenceGroup(stringResource(id = R.string.feature_settings_preference_info_thanks)) {
		Preference(
			title = stringResource(R.string.feature_settings_preference_info_thanks_betteruntis_title),
			summary = stringResource(R.string.feature_settings_preference_info_thanks_betteruntis_desc),
			onClick = { uriHandler.openUri("https://github.com/SapuSeven/BetterUntis") },
			leadingContent = {
				Icon(
					painter = painterResource(R.drawable.settings_about_contributor),
					contentDescription = null,
					tint = Color(0xFFFF9F0A)
				)
			}
		)
	}

	UltraDialog(
		show = externalSourceDialog.value,
		title = stringResource(id = R.string.feature_settings_preference_info_privacy),
		summary = stringResource(id = R.string.feature_settings_preference_info_privacy_desc),
		onDismissRequest = { externalSourceDialog.value = false }
	) {
		FlowRow(
			horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
			verticalArrangement = Arrangement.spacedBy(8.dp),
			modifier = Modifier.fillMaxWidth()
		) {
			TextButton(
				text = stringResource(id = R.string.feature_settings_preference_info_privacy_policy),
				onClick = { uriHandler.openUri(URL_GITHUB_PRIVACY_POLICY) }
			)

			Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
				TextButton(
					text = stringResource(id = com.sapuseven.untis.core.ui.R.string.all_cancel),
					onClick = { externalSourceDialog.value = false }
				)
				TextButton(
					text = stringResource(id = com.sapuseven.untis.core.ui.R.string.all_ok),
					colors = ButtonDefaults.textButtonColorsPrimary(),
					onClick = {
						externalSourceDialog.value = false
						navController.navigate(SettingsRoute.About.Contributors)
					}
				)
			}
		}
	}

	AboutEasterEggOverlay(
		show = showEasterEgg,
		onDismiss = { showEasterEgg = false },
	)
}
