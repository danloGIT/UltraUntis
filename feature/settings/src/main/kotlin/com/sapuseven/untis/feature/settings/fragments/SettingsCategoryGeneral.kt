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
import com.sapuseven.untis.core.ui.branding.LocalAppBrand
import com.sapuseven.untis.core.ui.branding.displayName
import com.sapuseven.untis.core.ui.common.animationSpeedMultiplierLabel
import com.sapuseven.untis.core.ui.common.snapAnimationSpeedMultiplier
import com.sapuseven.untis.core.ui.locale.AppLocaleManager
import com.sapuseven.untis.core.ui.preferences.AnimatedPreferenceVisibility
import com.sapuseven.untis.core.ui.preferences.ListPreference
import com.sapuseven.untis.core.ui.preferences.PreferenceGroup
import com.sapuseven.untis.core.ui.preferences.SliderPreference
import com.sapuseven.untis.core.ui.preferences.SwitchPreference
import com.sapuseven.untis.feature.settings.R
import com.sapuseven.untis.feature.settings.SettingsViewModel
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon

@SuppressLint("InlinedApi")
@Composable
fun SettingsCategoryGeneral(viewModel: SettingsViewModel) {
	val context = LocalContext.current
	val scope = rememberCoroutineScope()
	val automuteEnabled by viewModel.userSettingsDataSource.getSettings()
		.map { it.automuteEnable }
		.collectAsState(initial = false)

	if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
		ScheduleExactAlarmInfoMessage(
			visible = automuteEnabled,
			primaryText = R.string.feature_settings_preference_automute_exact_alarms_unavailable,
			secondaryText = stringResource(
				R.string.feature_settings_preference_automute_exact_alarms_unavailable_desc,
				LocalAppBrand.current.displayName()
			)
		)
	}

	val systemLabel = stringResource(R.string.feature_settings_preference_language_system)
	val currentTag = AppLocaleManager.getCurrentLanguageTag(context)
	val langEntries = (listOf("") + AppLocaleManager.supportedLanguages.map { it.tag }).toTypedArray()
	val langLabels = (listOf(systemLabel) + AppLocaleManager.supportedLanguages.map { it.nativeLabel }).toTypedArray()

	val speedLabelSnappy = stringResource(R.string.feature_settings_anim_speed_snappy)
	val speedLabelFast = stringResource(R.string.feature_settings_anim_speed_fast)
	val speedLabelDefault = stringResource(R.string.feature_settings_anim_speed_default)
	val speedLabelRelaxed = stringResource(R.string.feature_settings_anim_speed_relaxed)
	val speedLabelSlow = stringResource(R.string.feature_settings_anim_speed_slow)

	PreferenceGroup(stringResource(R.string.feature_settings_group_language_motion)) {
		ListPreference(
			title = stringResource(id = R.string.feature_settings_preference_app_language),
			leadingContent = {
				Icon(
					painter = painterResource(R.drawable.feature_settings_general_language),
					contentDescription = null,
					tint = Color(0xFF00B894),
				)
			},
			entries = langEntries,
			entryLabels = langLabels,
			settingsDataSource = viewModel.globalSettingsDataSource,
			value = { it.appLanguage.ifBlank { currentTag } },
			onValueChange = { tag ->
				appLanguage = tag
				AppLocaleManager.applyLanguage(context, tag)
			},
		)

		SliderPreference(
			valueRange = 0.5f..1.5f,
			steps = 3,
			stepSize = 0.25f,
			title = stringResource(R.string.feature_settings_pref_animation_speed),
			summary = stringResource(R.string.feature_settings_pref_animation_speed_desc),
			leadingContent = {
				Icon(
					painter = painterResource(R.drawable.feature_settings_general_animation),
					contentDescription = null,
					tint = Color(0xFFFF8A1F),
				)
			},
			showSeekBarValue = true,
			defaultValue = 1.0f,
			valueFormatter = { v ->
				when (snapAnimationSpeedMultiplier(v)) {
					0.5f -> speedLabelSnappy
					0.75f -> speedLabelFast
					1.0f -> speedLabelDefault
					1.25f -> speedLabelRelaxed
					else -> speedLabelSlow
				}
			},
			settingsDataSource = viewModel.globalSettingsDataSource,
			value = {
				if (it.hasAnimationSpeedScale() && it.animationSpeedScale > 0f) {
					snapAnimationSpeedMultiplier(it.animationSpeedScale)
				} else if (it.fastAnimations) {
					0.75f
				} else {
					1.0f
				}
			},
			onValueChange = { value ->
				val snapped = snapAnimationSpeedMultiplier(value)
				animationSpeedScale = snapped
				fastAnimations = snapped < 1.0f
			},
		)
	}

	PreferenceGroup(stringResource(R.string.feature_settings_group_automute)) {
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
			title = stringResource(R.string.feature_settings_pref_mute_during_lessons),
			summary = stringResource(R.string.feature_settings_pref_mute_during_lessons_desc),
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
			},
		)

		AnimatedPreferenceVisibility(visible = automuteEnabled) {
			SwitchPreference(
				title = stringResource(R.string.feature_settings_pref_mute_cancelled),
				settingsDataSource = viewModel.userSettingsDataSource,
				value = { if (it.hasAutomuteCancelledLessons()) it.automuteCancelledLessons else true },
				onValueChange = { automuteCancelledLessons = it },
			)
		}

		AnimatedPreferenceVisibility(visible = automuteEnabled) {
			SliderPreference(
				valueRange = 0f..20f,
				steps = 19,
				title = stringResource(R.string.feature_settings_pref_mute_short_breaks),
				summary = stringResource(R.string.feature_settings_pref_mute_short_breaks_desc),
				showSeekBarValue = true,
				unit = " min",
				defaultValue = 5f,
				settingsDataSource = viewModel.userSettingsDataSource,
				value = {
					(if (it.hasAutomuteMinimumBreakLength()) it.automuteMinimumBreakLength else 5f).coerceIn(0f, 20f)
				},
				onValueChange = { automuteMinimumBreakLength = it.coerceIn(0f, 20f) },
			)
		}
	}
}
