package com.sapuseven.untis.feature.settings.fragments

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Build
import android.provider.Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import com.sapuseven.untis.core.ui.branding.LocalAppBrand
import com.sapuseven.untis.core.ui.branding.displayName
import com.sapuseven.untis.core.ui.locale.AppLocaleManager
import com.sapuseven.untis.core.ui.preferences.ListPreference
import com.sapuseven.untis.core.ui.preferences.Preference
import com.sapuseven.untis.core.ui.preferences.PreferenceGroup
import com.sapuseven.untis.core.ui.preferences.SwitchPreference
import com.sapuseven.untis.feature.settings.R
import com.sapuseven.untis.feature.settings.SettingsViewModel
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.theme.MiuixTheme

@SuppressLint("InlinedApi")
@Composable
fun SettingsCategoryGeneral(viewModel: SettingsViewModel) {
	if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
		val visible by viewModel.userSettingsDataSource.getSettings().map { it.automuteEnable }
			.collectAsState(initial = false)
		ScheduleExactAlarmInfoMessage(
			visible = visible,
			primaryText = R.string.feature_settings_preference_automute_exact_alarms_unavailable,
			secondaryText = stringResource(
				R.string.feature_settings_preference_automute_exact_alarms_unavailable_desc,
				LocalAppBrand.current.displayName()
			)
		)
	}

	PreferenceGroup(stringResource(id = R.string.feature_settings_preference_category_general_automute)) {
		val context = LocalContext.current
		val scope = rememberCoroutineScope()
		val permissionLauncher =
			rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
				if (viewModel.autoMuteService.isPermissionGranted()) {
					scope.launch {
						viewModel.userSettingsDataSource.updateSettings {
							automuteEnable = true
						}
						viewModel.autoMuteService.autoMuteEnable()
					}
				}
			}

		LaunchedEffect(Unit) {
			viewModel.userSettingsDataSource.updateSettings {
				automuteEnable = viewModel.autoMuteService.isAutoMuteEnabled()
			}
		}

		SwitchPreference(
			title = stringResource(R.string.feature_settings_preference_automute_enable),
			summary = stringResource(R.string.feature_settings_preference_automute_enable_summary),
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.automuteEnable },
			onValueChange = {
				if (it) {
					if (viewModel.autoMuteService.isPermissionGranted()) {
						viewModel.autoMuteService.autoMuteEnable()
						automuteEnable = true
					} else {
						permissionLauncher.launch(Intent(ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS))
						automuteEnable = false
					}
				} else {
					viewModel.autoMuteService.autoMuteDisable()
					automuteEnable = false
				}
			}
		)

		Preference(
			title = stringResource(R.string.feature_settings_preference_automute_preferences),
			endActions = {
				Icon(
					painter = painterResource(R.drawable.settings_external),
					contentDescription = null,
					tint = MiuixTheme.colorScheme.onSurfaceVariantActions
				)
			},
			onClick = {
				val uri = "ultrauntis://automute/configure".toUri()
					.buildUpon()
					.build()

				context.startActivity(Intent(Intent.ACTION_VIEW, uri))
			}
		)
	}

	PreferenceGroup(stringResource(id = R.string.feature_settings_preference_category_animations)) {
		SwitchPreference(
			title = stringResource(R.string.feature_settings_preference_fast_animations_enable),
			summary = stringResource(R.string.feature_settings_preference_fast_animations_enable_desc),
			leadingContent = { Icon(painterResource(R.drawable.feature_settings_general_animation), null, tint = Color(0xFFFF8A1F)) },
			settingsDataSource = viewModel.globalSettingsDataSource,
			value = { it.fastAnimations },
			onValueChange = { fastAnimations = it },
		)

		SwitchPreference(
			title = stringResource(R.string.feature_settings_preference_shared_transitions_enable),
			summary = stringResource(R.string.feature_settings_preference_shared_transitions_enable_desc),
			leadingContent = { Icon(painterResource(R.drawable.feature_settings_general_animation), null, tint = Color(0xFFAF52DE)) },
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.enableSharedTransitions },
			onValueChange = { enableSharedTransitions = it },
			enabledCondition = { false }
		)
	}

	val context = LocalContext.current
	val systemLabel = stringResource(R.string.feature_settings_preference_language_system)
	val currentTag = AppLocaleManager.getCurrentLanguageTag(context)
	val langEntries = (listOf("") + AppLocaleManager.supportedLanguages.map { it.tag }).toTypedArray()
	val langLabels = (listOf(systemLabel) + AppLocaleManager.supportedLanguages.map { it.nativeLabel }).toTypedArray()

	PreferenceGroup(stringResource(id = R.string.feature_settings_preference_category_language)) {
		ListPreference(
			title = stringResource(id = R.string.feature_settings_preference_app_language),
			leadingContent = { Icon(painterResource(R.drawable.feature_settings_general_language), null, tint = Color(0xFF00B894)) },
			entries = langEntries,
			entryLabels = langLabels,
			settingsDataSource = viewModel.globalSettingsDataSource,
			value = { it.appLanguage.ifBlank { currentTag } },
			onValueChange = { tag ->
				appLanguage = tag
				AppLocaleManager.applyLanguage(context, tag)
			}
		)
	}
}
