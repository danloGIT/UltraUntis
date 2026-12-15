package com.sapuseven.untis.feature.settings.fragments

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.sapuseven.untis.core.datastore.model.NotificationVisibility
import com.sapuseven.untis.core.ui.branding.LocalAppBrand
import com.sapuseven.untis.core.ui.branding.displayName
import com.sapuseven.untis.core.ui.preferences.ListPreference
import com.sapuseven.untis.core.ui.preferences.NumericInputPreference
import com.sapuseven.untis.core.ui.preferences.Preference
import com.sapuseven.untis.core.ui.preferences.PreferenceGroup
import com.sapuseven.untis.core.ui.preferences.SliderPreference
import com.sapuseven.untis.core.ui.preferences.SwitchPreference
import com.sapuseven.untis.feature.settings.R
import com.sapuseven.untis.feature.settings.SettingsViewModel
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun SettingsCategoryNotifications(viewModel: SettingsViewModel) {
	val context = LocalContext.current
	val scope = rememberCoroutineScope()

	var notificationsMessageVisible by rememberSaveable { mutableStateOf(false) }

	val notificationPermissionsState = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
		rememberPermissionState(Manifest.permission.POST_NOTIFICATIONS) {
			notificationsMessageVisible = !it
			scope.launch {
				viewModel.toggleNotifications(it)
			}
		}
	} else null

	val autoAlarmEnabled by viewModel.autoAlarmEnabled.collectAsState()
	val autoAlarmSummary by viewModel.autoAlarmSummary.collectAsState()
	val homeworkNotificationsEnabled by viewModel.homeworkNotificationsEnabled.collectAsState()
	val examNotificationsEnabled by viewModel.examNotificationsEnabled.collectAsState()
	val cancelledNotificationsEnabled by viewModel.cancelledNotificationsEnabled.collectAsState()
	val irregularNotificationsEnabled by viewModel.irregularNotificationsEnabled.collectAsState()
	val infoCenterNotificationsEnabled by viewModel.infoCenterNotificationsEnabled.collectAsState()

	val infoCenterPermissionsState = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
		rememberPermissionState(Manifest.permission.POST_NOTIFICATIONS) { granted ->
			notificationsMessageVisible = !granted
			scope.launch {
				viewModel.toggleInfoCenterNotifications(granted)
			}
		}
	} else null

	val homeworkPermissionsState = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
		rememberPermissionState(Manifest.permission.POST_NOTIFICATIONS) { granted ->
			notificationsMessageVisible = !granted
			scope.launch {
				viewModel.toggleHomeworkNotifications(granted)
			}
		}
	} else null

	val eventPermissionsState = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
		rememberPermissionState(Manifest.permission.POST_NOTIFICATIONS) { granted ->
			notificationsMessageVisible = !granted
			if (granted) {
				scope.launch { viewModel.syncEventNotificationsNow() }
			}
		}
	} else null

	if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
		val notificationsEnabled by viewModel.notificationsEnabled.collectAsState()
		ScheduleExactAlarmInfoMessage(
			visible = notificationsEnabled || homeworkNotificationsEnabled || examNotificationsEnabled,
			primaryText = R.string.feature_settings_preference_notifications_exact_alarms_unavailable,
			secondaryText = stringResource(
				R.string.feature_settings_preference_notifications_exact_alarms_unavailable_desc,
				LocalAppBrand.current.displayName()
			)
		)
	}

	if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
		val notificationsEnabled by viewModel.notificationsEnabled.collectAsState()
		NotificationsInfoMessage(visible = !notificationsEnabled && notificationsMessageVisible)
	}

	PreferenceGroup(
		title = stringResource(R.string.feature_settings_preference_category_autoalarm)
	) {
		LaunchedEffect(autoAlarmEnabled) {
			if (autoAlarmEnabled) {
				viewModel.refreshAutoAlarm()
			}
		}

		SwitchPreference(
			title = stringResource(R.string.feature_settings_preference_autoalarm_enable),
			summary = stringResource(R.string.feature_settings_preference_autoalarm_enable_desc),
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.autoAlarmEnable },
			onValueChange = { enabled ->
				autoAlarmEnable = enabled
				scope.launch {
					viewModel.toggleAutoAlarm(enabled)
				}
			}
		)

		Preference(
			title = stringResource(R.string.feature_settings_preference_autoalarm_next),
			summary = autoAlarmSummary.ifBlank {
				stringResource(R.string.feature_settings_preference_autoalarm_next_none)
			},
			enabled = autoAlarmEnabled,
			onClick = {
				scope.launch {
					viewModel.refreshAutoAlarm(forceSystemClockSync = true)
					Toast.makeText(
						context,
						context.getString(R.string.feature_settings_preference_autoalarm_synced),
						Toast.LENGTH_SHORT
					).show()
				}
			}
		)

		SliderPreference(
			valueRange = 1f..12f,
			steps = 10,
			title = stringResource(R.string.feature_settings_preference_autoalarm_check_interval),
			summary = stringResource(R.string.feature_settings_preference_autoalarm_check_interval_desc),
			showSeekBarValue = true,
			unit = " h",
			enabledCondition = { it.autoAlarmEnable },
			settingsDataSource = viewModel.userSettingsDataSource,
			value = {
				val hours = if (it.hasAutoAlarmCheckIntervalHours()) it.autoAlarmCheckIntervalHours else 2
				hours.coerceIn(1, 12).toFloat()
			},
			onValueChange = { hours ->
				val clamped = hours.toInt().coerceIn(1, 12)
				autoAlarmCheckIntervalHours = clamped
				scope.launch { viewModel.updateAutoAlarmCheckInterval(clamped) }
			}
		)

		SliderPreference(
			valueRange = 15f..180f,
			steps = 32,
			title = stringResource(R.string.feature_settings_preference_autoalarm_minutes_before),
			summary = stringResource(R.string.feature_settings_preference_autoalarm_minutes_before_desc),
			showSeekBarValue = true,
			unit = " min",
			enabledCondition = { it.autoAlarmEnable },
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.autoAlarmMinutesBefore.coerceIn(15, 180).toFloat() },
			onValueChange = { minutes ->
				autoAlarmMinutesBefore = minutes.toInt().coerceIn(15, 180)
				scope.launch { viewModel.refreshAutoAlarm() }
			}
		)

		SwitchPreference(
			title = stringResource(R.string.feature_settings_preference_autoalarm_skip_cancelled),
			summary = stringResource(R.string.feature_settings_preference_autoalarm_skip_cancelled_desc),
			enabledCondition = { it.autoAlarmEnable },
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.autoAlarmSkipCancelled },
			onValueChange = { skipCancelled ->
				autoAlarmSkipCancelled = skipCancelled
				scope.launch { viewModel.refreshAutoAlarm() }
			}
		)

		SwitchPreference(
			title = stringResource(R.string.feature_settings_preference_autoalarm_next_notification),
			summary = stringResource(R.string.feature_settings_preference_autoalarm_next_notification_desc),
			enabledCondition = { it.autoAlarmEnable },
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.autoAlarmNextNotificationEnable },
			onValueChange = { enabled ->
				if (enabled && eventPermissionsState?.status?.isGranted == false) {
					eventPermissionsState.launchPermissionRequest()
				}
				autoAlarmNextNotificationEnable = enabled
				scope.launch { viewModel.toggleAutoAlarmNextNotification(enabled) }
			}
		)
	}

	PreferenceGroup(
		title = stringResource(R.string.feature_settings_preference_category_notifications_break)
	) {
		LaunchedEffect(Unit) {
			notificationPermissionsState?.let {
				if (!it.status.isGranted) {
					viewModel.toggleNotifications(false)
				}
			}
		}

		SwitchPreference(
			title = stringResource(R.string.feature_settings_preference_notifications_enable),
			summary = stringResource(R.string.feature_settings_preference_notifications_enable_desc),
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.notificationsEnable },
			onValueChange = {
				if (it && notificationPermissionsState?.status?.isGranted == false) {
					notificationPermissionsState.launchPermissionRequest()
				} else {
					scope.launch {
						viewModel.toggleNotifications(it)
					}
				}
			}
		)

		SwitchPreference(
			title = stringResource(R.string.feature_settings_preference_notifications_multiple),
			summary = stringResource(R.string.feature_settings_preference_notifications_multiple_desc),
			enabledCondition = { it.notificationsEnable },
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.notificationsInMultiple },
			onValueChange = {
				notificationsInMultiple = it
				scope.launch {
					viewModel.toggleNotifications(true)
				}
			}
		)

		SwitchPreference(
			title = stringResource(R.string.feature_settings_preference_notifications_first_lesson),
			summary = stringResource(R.string.feature_settings_preference_notifications_first_lesson_desc),
			enabledCondition = { it.notificationsEnable },
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.notificationsBeforeFirst },
			onValueChange = {
				notificationsBeforeFirst = it
				scope.launch {
					viewModel.toggleNotifications(true)
				}
			}
		)

		NumericInputPreference(
			title = stringResource(R.string.feature_settings_preference_notifications_first_lesson_time),
			unit = stringResource(R.string.feature_settings_preference_notifications_first_lesson_time_unit),
			enabledCondition = { it.notificationsEnable && it.notificationsBeforeFirst },
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.notificationsBeforeFirstTime },
			onValueChange = {
				notificationsBeforeFirstTime = it
				scope.launch {
					viewModel.toggleNotifications(true)
				}
			}
		)
	}

	PreferenceGroup(stringResource(id = R.string.feature_settings_preference_category_notifications_visible_fields)) {
		ListPreference(
			title = stringResource(com.sapuseven.untis.core.ui.R.string.all_subjects),
			leadingContent = {
				Icon(
					painter = painterResource(com.sapuseven.untis.core.ui.R.drawable.core_ui_subject),
					contentDescription = null,
					tint = Color(0xFF2F7CF6)
				)
			},
			entries = stringArrayResource(id = R.array.feature_settings_preference_notifications_visibility_values),
			entryLabels = stringArrayResource(id = R.array.feature_settings_preference_notifications_visibility),
			enabledCondition = { it.notificationsEnable },
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.notificationsVisibilitySubjects.number.toString() },
			onValueChange = { notificationsVisibilitySubjects = NotificationVisibility.forNumber(it.toInt()) }
		)

		ListPreference(
			title = stringResource(com.sapuseven.untis.core.ui.R.string.all_rooms),
			leadingContent = {
				Icon(
					painter = painterResource(com.sapuseven.untis.core.ui.R.drawable.core_ui_rooms),
					contentDescription = null,
					tint = Color(0xFF1DB974)
				)
			},
			entries = stringArrayResource(id = R.array.feature_settings_preference_notifications_visibility_values),
			entryLabels = stringArrayResource(id = R.array.feature_settings_preference_notifications_visibility),
			enabledCondition = { it.notificationsEnable },
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.notificationsVisibilityRooms.number.toString() },
			onValueChange = { notificationsVisibilityRooms = NotificationVisibility.forNumber(it.toInt()) }
		)

		ListPreference(
			title = stringResource(com.sapuseven.untis.core.ui.R.string.all_teachers),
			leadingContent = {
				Icon(
					painter = painterResource(com.sapuseven.untis.core.ui.R.drawable.core_ui_teachers),
					contentDescription = null,
					tint = Color(0xFFFF8A1F)
				)
			},
			entries = stringArrayResource(id = R.array.feature_settings_preference_notifications_visibility_values),
			entryLabels = stringArrayResource(id = R.array.feature_settings_preference_notifications_visibility),
			enabledCondition = { it.notificationsEnable },
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.notificationsVisibilityTeachers.number.toString() },
			onValueChange = { notificationsVisibilityTeachers = NotificationVisibility.forNumber(it.toInt()) }
		)

		ListPreference(
			title = stringResource(com.sapuseven.untis.core.ui.R.string.all_classes),
			leadingContent = {
				Icon(
					painter = painterResource(com.sapuseven.untis.core.ui.R.drawable.core_ui_classes),
					contentDescription = null,
					tint = Color(0xFFAF52DE)
				)
			},
			entries = stringArrayResource(id = R.array.feature_settings_preference_notifications_visibility_values),
			entryLabels = stringArrayResource(id = R.array.feature_settings_preference_notifications_visibility),
			enabledCondition = { it.notificationsEnable },
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.notificationsVisibilityClasses.number.toString() },
			onValueChange = { notificationsVisibilityClasses = NotificationVisibility.forNumber(it.toInt()) }
		)
	}

	PreferenceGroup(
		title = stringResource(R.string.feature_settings_preference_category_event_notifications)
	) {
		LaunchedEffect(examNotificationsEnabled, cancelledNotificationsEnabled, irregularNotificationsEnabled) {
			if (examNotificationsEnabled || cancelledNotificationsEnabled || irregularNotificationsEnabled) {
				viewModel.syncEventNotificationsNow()
			}
		}

		SwitchPreference(
			title = stringResource(R.string.feature_settings_preference_exam_notifications_enable),
			summary = stringResource(R.string.feature_settings_preference_exam_notifications_enable_desc),
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.examNotificationsEnable },
			onValueChange = { enabled ->
				if (enabled && eventPermissionsState?.status?.isGranted == false) {
					eventPermissionsState.launchPermissionRequest()
				}
				examNotificationsEnable = enabled
				scope.launch { viewModel.toggleExamNotifications(enabled) }
			}
		)

		ListPreference(
			title = stringResource(R.string.feature_settings_preference_exam_notifications_days_before),
			entries = arrayOf("0", "1", "2", "3"),
			entryLabels = arrayOf(
				stringResource(R.string.feature_settings_preference_homework_notifications_days_0),
				stringResource(R.string.feature_settings_preference_homework_notifications_days_1),
				stringResource(R.string.feature_settings_preference_homework_notifications_days_2),
				stringResource(R.string.feature_settings_preference_homework_notifications_days_3),
			),
			enabledCondition = { it.examNotificationsEnable },
			settingsDataSource = viewModel.userSettingsDataSource,
			value = {
				val current = if (it.hasExamNotificationsDaysBefore()) it.examNotificationsDaysBefore else 1
				current.coerceIn(0, 3).toString()
			},
			onValueChange = { selected ->
				examNotificationsDaysBefore = selected.toIntOrNull()?.coerceIn(0, 3) ?: 1
				scope.launch { viewModel.syncEventNotificationsNow() }
			}
		)

		SliderPreference(
			valueRange = 7f..21f,
			steps = 13,
			title = stringResource(R.string.feature_settings_preference_exam_notifications_hour),
			summary = stringResource(R.string.feature_settings_preference_exam_notifications_hour_desc),
			showSeekBarValue = true,
			unit = ":00",
			enabledCondition = { it.examNotificationsEnable },
			settingsDataSource = viewModel.userSettingsDataSource,
			value = {
				val h = if (it.hasExamNotificationsHour()) it.examNotificationsHour else 17
				h.coerceIn(7, 21).toFloat()
			},
			onValueChange = { value ->
				examNotificationsHour = value.toInt().coerceIn(7, 21)
				scope.launch { viewModel.syncEventNotificationsNow() }
			}
		)

		SwitchPreference(
			title = stringResource(R.string.feature_settings_preference_cancelled_notifications_enable),
			summary = stringResource(R.string.feature_settings_preference_cancelled_notifications_enable_desc),
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.cancelledNotificationsEnable },
			onValueChange = { enabled ->
				if (enabled && eventPermissionsState?.status?.isGranted == false) {
					eventPermissionsState.launchPermissionRequest()
				}
				cancelledNotificationsEnable = enabled
				scope.launch { viewModel.toggleCancelledNotifications(enabled) }
			}
		)

		SwitchPreference(
			title = stringResource(R.string.feature_settings_preference_irregular_notifications_enable),
			summary = stringResource(R.string.feature_settings_preference_irregular_notifications_enable_desc),
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.irregularNotificationsEnable },
			onValueChange = { enabled ->
				if (enabled && eventPermissionsState?.status?.isGranted == false) {
					eventPermissionsState.launchPermissionRequest()
				}
				irregularNotificationsEnable = enabled
				scope.launch { viewModel.toggleIrregularNotifications(enabled) }
			}
		)

		Preference(
			title = stringResource(R.string.feature_settings_preference_event_notifications_sync_now),
			summary = stringResource(R.string.feature_settings_preference_event_notifications_sync_now_desc),
			enabled = examNotificationsEnabled || cancelledNotificationsEnabled || irregularNotificationsEnabled,
			onClick = {
				scope.launch {
					val count = viewModel.syncEventNotificationsNow()
					Toast.makeText(
						context,
						context.resources.getQuantityString(
							R.plurals.feature_settings_toast_events_synced,
							count,
							count,
						),
						Toast.LENGTH_SHORT
					).show()
				}
			}
		)
	}

	PreferenceGroup(
		title = stringResource(R.string.feature_settings_preference_category_homework_notifications)
	) {
		LaunchedEffect(homeworkNotificationsEnabled) {
			if (homeworkNotificationsEnabled) {
				viewModel.syncHomeworkRemindersNow()
			}
		}

		SwitchPreference(
			title = stringResource(R.string.feature_settings_preference_homework_notifications_enable),
			summary = stringResource(R.string.feature_settings_preference_homework_notifications_enable_desc),
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.homeworkNotificationsEnable },
			onValueChange = { enabled ->
				if (enabled && homeworkPermissionsState?.status?.isGranted == false) {
					homeworkPermissionsState.launchPermissionRequest()
				} else {
					homeworkNotificationsEnable = enabled
					scope.launch {
						viewModel.toggleHomeworkNotifications(enabled)
					}
				}
			}
		)

		ListPreference(
			title = stringResource(R.string.feature_settings_preference_homework_notifications_days_before),
			entries = arrayOf("0", "1", "2"),
			entryLabels = arrayOf(
				stringResource(R.string.feature_settings_preference_homework_notifications_days_0),
				stringResource(R.string.feature_settings_preference_homework_notifications_days_1),
				stringResource(R.string.feature_settings_preference_homework_notifications_days_2),
			),
			enabledCondition = { it.homeworkNotificationsEnable },
			settingsDataSource = viewModel.userSettingsDataSource,
			value = {
				val current = if (it.hasHomeworkNotificationsDaysBefore()) it.homeworkNotificationsDaysBefore else 1
				current.coerceIn(0, 2).toString()
			},
			onValueChange = { selected ->
				homeworkNotificationsDaysBefore = selected.toIntOrNull()?.coerceIn(0, 2) ?: 1
				scope.launch { viewModel.syncHomeworkRemindersNow() }
			}
		)

		SliderPreference(
			valueRange = 7f..21f,
			steps = 13,
			title = stringResource(R.string.feature_settings_preference_homework_notifications_hour),
			summary = stringResource(R.string.feature_settings_preference_homework_notifications_hour_desc),
			showSeekBarValue = true,
			unit = ":00",
			enabledCondition = { it.homeworkNotificationsEnable },
			settingsDataSource = viewModel.userSettingsDataSource,
			value = {
				val h = if (it.hasHomeworkNotificationsHour()) it.homeworkNotificationsHour else 17
				h.coerceIn(7, 21).toFloat()
			},
			onValueChange = { value ->
				homeworkNotificationsHour = value.toInt().coerceIn(7, 21)
				scope.launch { viewModel.syncHomeworkRemindersNow() }
			}
		)

		Preference(
			title = stringResource(R.string.feature_settings_preference_homework_notifications_sync_now),
			summary = stringResource(R.string.feature_settings_preference_homework_notifications_sync_now_desc),
			enabled = homeworkNotificationsEnabled,
			onClick = {
				scope.launch {
					val count = viewModel.syncHomeworkRemindersNow()
					Toast.makeText(
						context,
						context.resources.getQuantityString(
							R.plurals.feature_settings_toast_homework_synced,
							count,
							count,
						),
						Toast.LENGTH_SHORT
					).show()
				}
			}
		)
	}

	PreferenceGroup(
		title = stringResource(R.string.feature_settings_preference_infocenter_notifications_enable)
	) {
		SwitchPreference(
			title = stringResource(R.string.feature_settings_preference_infocenter_notifications_enable),
			summary = stringResource(R.string.feature_settings_preference_infocenter_notifications_enable_desc),
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.infoCenterNotificationsEnable },
			onValueChange = { enabled ->
				if (enabled && infoCenterPermissionsState?.status?.isGranted == false) {
					infoCenterPermissionsState.launchPermissionRequest()
				} else {
					infoCenterNotificationsEnable = enabled
					scope.launch {
						viewModel.toggleInfoCenterNotifications(enabled)
					}
				}
			}
		)

		Preference(
			title = stringResource(R.string.feature_settings_preference_infocenter_notifications_sync_now),
			summary = stringResource(R.string.feature_settings_preference_infocenter_notifications_sync_now_desc),
			enabled = infoCenterNotificationsEnabled,
			onClick = {
				scope.launch {
					val count = viewModel.syncInfoCenterNotificationsNow()
					Toast.makeText(
						context,
						context.resources.getQuantityString(
							R.plurals.feature_settings_toast_events_synced,
							count,
							count,
						),
						Toast.LENGTH_SHORT
					).show()
				}
			}
		)
	}

	PreferenceGroup {
		Preference(
			title = stringResource(R.string.feature_settings_preference_notifications_clear),
			onClick = { viewModel.clearNotifications() },
			leadingContent = {
				Icon(
					painter = painterResource(R.drawable.settings_notifications_clear_all),
					contentDescription = null,
					tint = Color(0xFFFF453A)
				)
			}
		)
	}
}
