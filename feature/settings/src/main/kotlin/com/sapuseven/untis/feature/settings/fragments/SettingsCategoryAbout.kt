package com.sapuseven.untis.feature.settings.fragments

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.sapuseven.untis.core.ui.branding.AppBrand
import com.sapuseven.untis.core.ui.branding.BrandHeroBanner
import com.sapuseven.untis.core.ui.common.UltraDialog
import com.sapuseven.untis.core.ui.common.UltraHaptic
import com.sapuseven.untis.core.ui.common.rememberUltraHaptics
import com.sapuseven.untis.core.ui.preferences.Preference
import com.sapuseven.untis.core.ui.preferences.PreferenceGroup
import com.sapuseven.untis.feature.settings.R
import com.sapuseven.untis.feature.settings.model.GitHubApi.URL_GITHUB_MAINTAINER
import com.sapuseven.untis.feature.settings.model.GitHubApi.URL_GITHUB_PRIVACY_POLICY
import com.sapuseven.untis.feature.settings.model.GitHubApi.URL_GITHUB_REPOSITORY
import com.sapuseven.untis.feature.settings.navigation.SettingsRoute
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.TextButton

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsCategoryAbout(navController: NavController) {
	val uriHandler = LocalUriHandler.current
	val externalSourceDialog = remember { mutableStateOf(false) }
	val performHaptic = rememberUltraHaptics()
	var headerTapCount by remember { mutableIntStateOf(0) }
	var lastHeaderTapMs by remember { mutableLongStateOf(0L) }
	var showEasterEgg by remember { mutableStateOf(false) }

	BrandHeroBanner(
		subtitle = stringResource(id = R.string.feature_settings_app_desc),
		brand = AppBrand.ULTRA_UNTIS,
		showChevron = false,
		onClick = {
			val now = System.currentTimeMillis()
			val nextCount = if (now - lastHeaderTapMs <= 2_500L) headerTapCount + 1 else 1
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

	PreferenceGroup(stringResource(id = R.string.feature_settings_preference_info_general)) {
		Preference(
			title = stringResource(R.string.feature_settings_preference_info_app_version),
			summary = "1.0.0",
			leadingContent = {
				Icon(
					painter = painterResource(R.drawable.feature_settings_info),
					contentDescription = null
				)
			}
		)

		Preference(
			title = "Maintainer",
			summary = "danloGIT / Kardani",
			onClick = { uriHandler.openUri(URL_GITHUB_MAINTAINER) },
			leadingContent = {
				Icon(
					painter = painterResource(R.drawable.settings_about_contributor),
					contentDescription = null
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
					contentDescription = null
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
					contentDescription = null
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
					contentDescription = null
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
					contentDescription = null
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
					contentDescription = null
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
