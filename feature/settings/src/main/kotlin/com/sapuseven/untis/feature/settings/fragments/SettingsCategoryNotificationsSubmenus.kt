package com.sapuseven.untis.feature.settings.fragments

import android.Manifest
import android.os.Build
import com.sapuseven.untis.core.ui.common.LocalUltraToast
import com.sapuseven.untis.core.ui.common.UltraToastTone
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.sapuseven.untis.feature.settings.R
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.sapuseven.untis.core.datastore.model.NotificationVisibility
import com.sapuseven.untis.core.ui.preferences.AnimatedPreferenceVisibility
import com.sapuseven.untis.core.ui.preferences.Preference
import com.sapuseven.untis.core.ui.preferences.PreferenceGroup
import com.sapuseven.untis.core.ui.preferences.SegmentedControlPreference
import com.sapuseven.untis.core.ui.preferences.SliderPreference
import com.sapuseven.untis.core.ui.preferences.SwitchPreference
import com.sapuseven.untis.feature.settings.SettingsViewModel
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon
import kotlin.math.roundToInt

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun SettingsCategoryWakeUpAlarms(viewModel: SettingsViewModel) {
	val context = LocalContext.current
	val ultraToast = LocalUltraToast.current
	val scope = rememberCoroutineScope()
	val userSettings by viewModel.userSettingsDataSource.getSettings().collectAsStateWithLifecycle(initialValue = null)
	val autoAlarmEnabled = userSettings?.autoAlarmEnable ?: false
	val autoAlarmSummary = userSettings?.autoAlarmScheduledSummary.orEmpty()

	val eventPermissionsState = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
		rememberPermissionState(Manifest.permission.POST_NOTIFICATIONS) { granted ->
			if (granted) {
				scope.launch { viewModel.refreshAutoAlarm() }
			}
		}
	} else null

	LaunchedEffect(autoAlarmEnabled) {
		if (autoAlarmEnabled) {
			viewModel.refreshAutoAlarm()
		}
	}

	PreferenceGroup {
		SwitchPreference(
			title = stringResource(R.string.feature_settings_pref_smart_wakeup_alarm),
			summary = stringResource(R.string.feature_settings_pref_smart_wakeup_alarm_desc),
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.autoAlarmEnable },
			onValueChange = { enabled ->
				autoAlarmEnable = enabled
				scope.launch { viewModel.toggleAutoAlarm(enabled) }
			},
		)

		AnimatedPreferenceVisibility(visible = autoAlarmEnabled) {
			Preference(
				title = stringResource(R.string.feature_settings_pref_next_clock_alarm),
				summary = autoAlarmSummary.ifBlank { stringResource(R.string.feature_settings_pref_tap_sync_clock) },
				onClick = {
					scope.launch {
						viewModel.refreshAutoAlarm(forceSystemClockSync = true)
						ultraToast?.show(
							context.getString(R.string.feature_settings_toast_alarms_synced),
							tone = UltraToastTone.Success,
						)
					}
				},
			)
		}

		AnimatedPreferenceVisibility(visible = autoAlarmEnabled) {
			SliderPreference(
				valueRange = 15f..180f,
				steps = 32,
				stepSize = 5f,
				title = stringResource(R.string.feature_settings_pref_wakeup_before_first),
				showSeekBarValue = true,
				unit = " min",
				defaultValue = 60f,
				settingsDataSource = viewModel.userSettingsDataSource,
				value = { it.autoAlarmMinutesBefore.coerceIn(15, 180).toFloat() },
				onValueChange = { minutes ->
					autoAlarmMinutesBefore = minutes.roundToInt().coerceIn(15, 180)
					scope.launch { viewModel.refreshAutoAlarm() }
				},
			)
		}

		AnimatedPreferenceVisibility(visible = autoAlarmEnabled) {
			SliderPreference(
				valueRange = 1f..12f,
				steps = 10,
				stepSize = 1f,
				title = stringResource(R.string.feature_settings_pref_alarm_recheck_interval),
				showSeekBarValue = true,
				unit = " h",
				defaultValue = 2f,
				settingsDataSource = viewModel.userSettingsDataSource,
				value = {
					val hours = if (it.hasAutoAlarmCheckIntervalHours()) it.autoAlarmCheckIntervalHours else 2
					hours.coerceIn(1, 12).toFloat()
				},
				onValueChange = { hours ->
					val clamped = hours.roundToInt().coerceIn(1, 12)
					autoAlarmCheckIntervalHours = clamped
					scope.launch { viewModel.updateAutoAlarmCheckInterval(clamped) }
				},
			)
		}

		AnimatedPreferenceVisibility(visible = autoAlarmEnabled) {
			SwitchPreference(
				title = stringResource(R.string.feature_settings_pref_skip_cancelled_first),
				settingsDataSource = viewModel.userSettingsDataSource,
				value = { if (it.hasAutoAlarmSkipCancelled()) it.autoAlarmSkipCancelled else true },
				onValueChange = { skipCancelled ->
					autoAlarmSkipCancelled = skipCancelled
					scope.launch { viewModel.refreshAutoAlarm() }
				},
			)
		}

		AnimatedPreferenceVisibility(visible = autoAlarmEnabled) {
			SwitchPreference(
				title = stringResource(R.string.feature_settings_pref_persistent_alarm_notif),
				settingsDataSource = viewModel.userSettingsDataSource,
				value = { it.autoAlarmNextNotificationEnable },
				onValueChange = { enabled ->
					if (enabled && eventPermissionsState?.status?.isGranted == false) {
						eventPermissionsState.launchPermissionRequest()
					}
					autoAlarmNextNotificationEnable = enabled
					scope.launch { viewModel.toggleAutoAlarmNextNotification(enabled) }
				},
			)
		}
	}
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun SettingsCategoryBreakNotifications(viewModel: SettingsViewModel) {
	val scope = rememberCoroutineScope()
	val userSettings by viewModel.userSettingsDataSource.getSettings().collectAsStateWithLifecycle(initialValue = null)
	val notificationsEnabled = userSettings?.notificationsEnable ?: false
	val beforeFirst = userSettings?.notificationsBeforeFirst ?: false

	val permissionState = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
		rememberPermissionState(Manifest.permission.POST_NOTIFICATIONS) { granted ->
			scope.launch { viewModel.toggleNotifications(granted) }
		}
	} else null

	LaunchedEffect(Unit) {
		permissionState?.let {
			if (!it.status.isGranted) {
				viewModel.toggleNotifications(false)
			}
		}
	}

	PreferenceGroup {
		SwitchPreference(
			title = stringResource(R.string.feature_settings_pref_enable_break_notif),
			summary = stringResource(R.string.feature_settings_pref_enable_break_notif_desc),
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.notificationsEnable },
			onValueChange = { enabled ->
				if (enabled && permissionState?.status?.isGranted == false) {
					permissionState.launchPermissionRequest()
				} else {
					scope.launch { viewModel.toggleNotifications(enabled) }
				}
			},
		)
	}

	AnimatedPreferenceVisibility(visible = notificationsEnabled) {
		PreferenceGroup(stringResource(R.string.feature_settings_group_timing)) {
			SwitchPreference(
				title = stringResource(R.string.feature_settings_pref_notify_multihour),
				settingsDataSource = viewModel.userSettingsDataSource,
				value = { it.notificationsInMultiple },
				onValueChange = {
					notificationsInMultiple = it
					scope.launch { viewModel.toggleNotifications(true) }
				},
			)

			SwitchPreference(
				title = stringResource(R.string.feature_settings_pref_morning_notif),
				settingsDataSource = viewModel.userSettingsDataSource,
				value = { it.notificationsBeforeFirst },
				onValueChange = {
					notificationsBeforeFirst = it
					scope.launch { viewModel.toggleNotifications(true) }
				},
			)

			AnimatedPreferenceVisibility(visible = beforeFirst) {
				SliderPreference(
					valueRange = 5f..120f,
					steps = 22,
					stepSize = 5f,
					title = stringResource(R.string.feature_settings_pref_lead_time_first),
					showSeekBarValue = true,
					unit = " min",
					defaultValue = 30f,
					settingsDataSource = viewModel.userSettingsDataSource,
					value = {
						(if (it.hasNotificationsBeforeFirstTime()) it.notificationsBeforeFirstTime else 30)
							.coerceIn(5, 120).toFloat()
					},
					onValueChange = { minutes ->
						notificationsBeforeFirstTime = minutes.roundToInt().coerceIn(5, 120)
						scope.launch { viewModel.toggleNotifications(true) }
					},
				)
			}
		}
	}

	AnimatedPreferenceVisibility(visible = notificationsEnabled) {
		val visibilityOptions = listOf(
			NotificationVisibility.NONE.number.toString() to stringResource(R.string.feature_settings_vis_hidden),
			NotificationVisibility.SHORT.number.toString() to stringResource(R.string.feature_settings_vis_short),
			NotificationVisibility.LONG.number.toString() to stringResource(R.string.feature_settings_vis_long),
		)
		PreferenceGroup(stringResource(R.string.feature_settings_group_visible_fields)) {
			SegmentedControlPreference(
				title = stringResource(R.string.feature_settings_field_subjects),
				leadingContent = {
					Icon(
						painter = painterResource(com.sapuseven.untis.core.ui.R.drawable.core_ui_subject),
						contentDescription = null,
						tint = Color(0xFF2F7CF6),
					)
				},
				options = visibilityOptions,
				settingsDataSource = viewModel.userSettingsDataSource,
				value = { it.notificationsVisibilitySubjects.number.toString() },
				onValueChange = { notificationsVisibilitySubjects = NotificationVisibility.forNumber(it.toInt()) },
			)

			SegmentedControlPreference(
				title = stringResource(R.string.feature_settings_field_rooms),
				leadingContent = {
					Icon(
						painter = painterResource(com.sapuseven.untis.core.ui.R.drawable.core_ui_rooms),
						contentDescription = null,
						tint = Color(0xFF1DB974),
					)
				},
				options = visibilityOptions,
				settingsDataSource = viewModel.userSettingsDataSource,
				value = { it.notificationsVisibilityRooms.number.toString() },
				onValueChange = { notificationsVisibilityRooms = NotificationVisibility.forNumber(it.toInt()) },
			)

			SegmentedControlPreference(
				title = stringResource(R.string.feature_settings_field_teachers),
				leadingContent = {
					Icon(
						painter = painterResource(com.sapuseven.untis.core.ui.R.drawable.core_ui_teachers),
						contentDescription = null,
						tint = Color(0xFFFF8A1F),
					)
				},
				options = visibilityOptions,
				settingsDataSource = viewModel.userSettingsDataSource,
				value = { it.notificationsVisibilityTeachers.number.toString() },
				onValueChange = { notificationsVisibilityTeachers = NotificationVisibility.forNumber(it.toInt()) },
			)

			SegmentedControlPreference(
				title = stringResource(R.string.feature_settings_field_classes),
				leadingContent = {
					Icon(
						painter = painterResource(com.sapuseven.untis.core.ui.R.drawable.core_ui_classes),
						contentDescription = null,
						tint = Color(0xFFAF52DE),
					)
				},
				options = visibilityOptions,
				settingsDataSource = viewModel.userSettingsDataSource,
				value = { it.notificationsVisibilityClasses.number.toString() },
				onValueChange = { notificationsVisibilityClasses = NotificationVisibility.forNumber(it.toInt()) },
			)
		}
	}
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun SettingsCategoryLessonAlerts(viewModel: SettingsViewModel) {
	val scope = rememberCoroutineScope()
	val userSettings by viewModel.userSettingsDataSource.getSettings().collectAsStateWithLifecycle(initialValue = null)
	val examEnabled = userSettings?.examNotificationsEnable ?: false

	val eventPermissionsState = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
		rememberPermissionState(Manifest.permission.POST_NOTIFICATIONS) { granted ->
			if (granted) {
				scope.launch { viewModel.syncEventNotificationsNow() }
			}
		}
	} else null

	val sameDayLabel = stringResource(R.string.feature_settings_day_same)
	val oneDayLabel = stringResource(R.string.feature_settings_day_one)
	val daysFmt = stringResource(R.string.feature_settings_days_count)

	PreferenceGroup(stringResource(R.string.feature_settings_group_exams_tests)) {
		SwitchPreference(
			title = stringResource(R.string.feature_settings_pref_exam_reminders),
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.examNotificationsEnable },
			onValueChange = { enabled ->
				if (enabled && eventPermissionsState?.status?.isGranted == false) {
					eventPermissionsState.launchPermissionRequest()
				}
				examNotificationsEnable = enabled
				scope.launch { viewModel.toggleExamNotifications(enabled) }
			},
		)

		AnimatedPreferenceVisibility(visible = examEnabled) {
			SliderPreference(
				valueRange = 0f..3f,
				steps = 2,
				stepSize = 1f,
				title = stringResource(R.string.feature_settings_pref_days_before_exam),
				showSeekBarValue = true,
				defaultValue = 1f,
				valueFormatter = { v ->
					val d = v.roundToInt()
					when (d) {
						0 -> sameDayLabel
						1 -> oneDayLabel
						else -> String.format(daysFmt, d)
					}
				},
				settingsDataSource = viewModel.userSettingsDataSource,
				value = {
					(if (it.hasExamNotificationsDaysBefore()) it.examNotificationsDaysBefore else 1)
						.coerceIn(0, 3).toFloat()
				},
				onValueChange = { days ->
					examNotificationsDaysBefore = days.roundToInt().coerceIn(0, 3)
					scope.launch { viewModel.syncEventNotificationsNow() }
				},
			)
		}

		AnimatedPreferenceVisibility(visible = examEnabled) {
			SliderPreference(
				valueRange = 7f..21f,
				steps = 13,
				stepSize = 1f,
				title = stringResource(R.string.feature_settings_pref_reminder_hour),
				showSeekBarValue = true,
				unit = ":00",
				defaultValue = 17f,
				settingsDataSource = viewModel.userSettingsDataSource,
				value = {
					(if (it.hasExamNotificationsHour()) it.examNotificationsHour else 17)
						.coerceIn(7, 21).toFloat()
				},
				onValueChange = { hour ->
					examNotificationsHour = hour.roundToInt().coerceIn(7, 21)
					scope.launch { viewModel.syncEventNotificationsNow() }
				},
			)
		}
	}

	PreferenceGroup(stringResource(R.string.feature_settings_group_schedule_changes)) {
		SwitchPreference(
			title = stringResource(R.string.feature_settings_pref_cancelled_lesson_alerts),
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.cancelledNotificationsEnable },
			onValueChange = { enabled ->
				if (enabled && eventPermissionsState?.status?.isGranted == false) {
					eventPermissionsState.launchPermissionRequest()
				}
				cancelledNotificationsEnable = enabled
				scope.launch { viewModel.toggleCancelledNotifications(enabled) }
			},
		)

		SwitchPreference(
			title = stringResource(R.string.feature_settings_pref_substitution_alerts),
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.irregularNotificationsEnable },
			onValueChange = { enabled ->
				if (enabled && eventPermissionsState?.status?.isGranted == false) {
					eventPermissionsState.launchPermissionRequest()
				}
				irregularNotificationsEnable = enabled
				scope.launch { viewModel.toggleIrregularNotifications(enabled) }
			},
		)
	}
}

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun SettingsCategoryHomeworkReminders(viewModel: SettingsViewModel) {
	val scope = rememberCoroutineScope()
	val userSettings by viewModel.userSettingsDataSource.getSettings().collectAsStateWithLifecycle(initialValue = null)
	val homeworkEnabled = userSettings?.homeworkNotificationsEnable ?: false

	val homeworkPermissionsState = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
		rememberPermissionState(Manifest.permission.POST_NOTIFICATIONS) { granted ->
			scope.launch { viewModel.toggleHomeworkNotifications(granted) }
		}
	} else null

	val sameDayLabel = stringResource(R.string.feature_settings_day_same)
	val oneDayLabel = stringResource(R.string.feature_settings_day_one)
	val daysFmt = stringResource(R.string.feature_settings_days_count)

	PreferenceGroup {
		SwitchPreference(
			title = stringResource(R.string.feature_settings_pref_incomplete_homework),
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.homeworkNotificationsEnable },
			onValueChange = { enabled ->
				if (enabled && homeworkPermissionsState?.status?.isGranted == false) {
					homeworkPermissionsState.launchPermissionRequest()
				} else {
					homeworkNotificationsEnable = enabled
					scope.launch { viewModel.toggleHomeworkNotifications(enabled) }
				}
			},
		)

		AnimatedPreferenceVisibility(visible = homeworkEnabled) {
			SliderPreference(
				valueRange = 0f..2f,
				steps = 1,
				stepSize = 1f,
				title = stringResource(R.string.feature_settings_pref_days_before_due),
				showSeekBarValue = true,
				defaultValue = 1f,
				valueFormatter = { v ->
					val d = v.roundToInt()
					when (d) {
						0 -> sameDayLabel
						1 -> oneDayLabel
						else -> String.format(daysFmt, d)
					}
				},
				settingsDataSource = viewModel.userSettingsDataSource,
				value = {
					(if (it.hasHomeworkNotificationsDaysBefore()) it.homeworkNotificationsDaysBefore else 1)
						.coerceIn(0, 2).toFloat()
				},
				onValueChange = { days ->
					homeworkNotificationsDaysBefore = days.roundToInt().coerceIn(0, 2)
					scope.launch { viewModel.syncHomeworkRemindersNow() }
				},
			)
		}

		AnimatedPreferenceVisibility(visible = homeworkEnabled) {
			SliderPreference(
				valueRange = 7f..21f,
				steps = 13,
				stepSize = 1f,
				title = stringResource(R.string.feature_settings_pref_reminder_hour),
				showSeekBarValue = true,
				unit = ":00",
				defaultValue = 17f,
				settingsDataSource = viewModel.userSettingsDataSource,
				value = {
					(if (it.hasHomeworkNotificationsHour()) it.homeworkNotificationsHour else 17)
						.coerceIn(7, 21).toFloat()
				},
				onValueChange = { hour ->
					homeworkNotificationsHour = hour.roundToInt().coerceIn(7, 21)
					scope.launch { viewModel.syncHomeworkRemindersNow() }
				},
			)
		}
	}
}
