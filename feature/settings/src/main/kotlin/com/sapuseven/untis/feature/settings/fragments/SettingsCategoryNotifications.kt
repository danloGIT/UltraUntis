package com.sapuseven.untis.feature.settings.fragments

import android.Manifest
import android.os.Build
import com.sapuseven.untis.core.ui.common.LocalUltraToast
import com.sapuseven.untis.core.ui.common.UltraToastTone
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.sapuseven.untis.core.ui.branding.LocalAppBrand
import com.sapuseven.untis.core.ui.branding.displayName
import com.sapuseven.untis.core.ui.preferences.AnimatedPreferenceVisibility
import com.sapuseven.untis.core.ui.preferences.Preference
import com.sapuseven.untis.core.ui.preferences.PreferenceGroup
import com.sapuseven.untis.core.ui.preferences.SwitchPreference
import com.sapuseven.untis.feature.settings.R
import com.sapuseven.untis.feature.settings.SettingsOptionPreviewDialog
import com.sapuseven.untis.feature.settings.SettingsViewModel
import com.sapuseven.untis.feature.settings.navigation.SettingsRoute
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun SettingsCategoryNotifications(
	navController: NavController,
	viewModel: SettingsViewModel,
) {
	val context = LocalContext.current
	val scope = rememberCoroutineScope()
	val ultraToast = LocalUltraToast.current
	val userSettings by viewModel.userSettingsDataSource.getSettings().collectAsStateWithLifecycle(initialValue = null)
	var notificationsMessageVisible by rememberSaveable { mutableStateOf(false) }
	var previewRoute by remember { mutableStateOf<Any?>(null) }
	var previewOriginBounds by remember { mutableStateOf<Rect?>(null) }
	var wakeUpBounds by remember { mutableStateOf<Rect?>(null) }
	var breakBounds by remember { mutableStateOf<Rect?>(null) }
	var lessonAlertsBounds by remember { mutableStateOf<Rect?>(null) }
	var homeworkBounds by remember { mutableStateOf<Rect?>(null) }

	val infoCenterPermissionsState = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
		rememberPermissionState(Manifest.permission.POST_NOTIFICATIONS) { granted ->
			notificationsMessageVisible = !granted
			scope.launch {
				viewModel.toggleInfoCenterNotifications(granted)
			}
		}
	} else null

	val autoAlarmEnabled = userSettings?.autoAlarmEnable ?: false
	val autoAlarmMinutes = (userSettings?.let { if (it.hasAutoAlarmMinutesBefore()) it.autoAlarmMinutesBefore else 60 } ?: 60).coerceIn(15, 180)
	val breakEnabled = userSettings?.notificationsEnable ?: false
	val breakBeforeFirst = userSettings?.notificationsBeforeFirst ?: false
	val examEnabled = userSettings?.examNotificationsEnable ?: false
	val examDays = (userSettings?.let { if (it.hasExamNotificationsDaysBefore()) it.examNotificationsDaysBefore else 1 } ?: 1).coerceIn(0, 3)
	val examHour = (userSettings?.let { if (it.hasExamNotificationsHour()) it.examNotificationsHour else 17 } ?: 17).coerceIn(7, 21)
	val cancelledEnabled = userSettings?.cancelledNotificationsEnable ?: false
	val irregularEnabled = userSettings?.irregularNotificationsEnable ?: false
	val homeworkEnabled = userSettings?.homeworkNotificationsEnable ?: false
	val homeworkDays = (userSettings?.let { if (it.hasHomeworkNotificationsDaysBefore()) it.homeworkNotificationsDaysBefore else 1 } ?: 1).coerceIn(0, 2)
	val homeworkHour = (userSettings?.let { if (it.hasHomeworkNotificationsHour()) it.homeworkNotificationsHour else 17 } ?: 17).coerceIn(7, 21)
	val infoCenterEnabled = userSettings?.infoCenterNotificationsEnable ?: false

	val anyEnabled = autoAlarmEnabled || breakEnabled || examEnabled || cancelledEnabled || irregularEnabled || homeworkEnabled || infoCenterEnabled

	if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
		ScheduleExactAlarmInfoMessage(
			visible = breakEnabled || homeworkEnabled || examEnabled,
			primaryText = R.string.feature_settings_preference_notifications_exact_alarms_unavailable,
			secondaryText = stringResource(
				R.string.feature_settings_preference_notifications_exact_alarms_unavailable_desc,
				LocalAppBrand.current.displayName(),
			),
		)
	}

	if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
		NotificationsInfoMessage(visible = !breakEnabled && notificationsMessageVisible)
	}

	val labelOff = stringResource(R.string.feature_settings_status_off)
	val labelWakeUpAlarms = stringResource(R.string.feature_settings_pref_wakeup_alarms)
	val labelBreakNotifications = stringResource(R.string.feature_settings_pref_break_notifications)
	val labelLessonAlerts = stringResource(R.string.feature_settings_pref_lesson_alerts)
	val labelHomeworkReminders = stringResource(R.string.feature_settings_pref_homework_reminders)

	PreferenceGroup(stringResource(R.string.feature_settings_group_daily_schedule)) {
		val alarmSummary = if (autoAlarmEnabled) {
			stringResource(R.string.feature_settings_status_alarm_on, autoAlarmMinutes)
		} else {
			labelOff
		}
		Preference(
			title = labelWakeUpAlarms,
			summary = alarmSummary,
			modifier = Modifier.onGloballyPositioned { wakeUpBounds = it.boundsInRoot() },
			leadingContent = {
				Icon(
					painter = painterResource(R.drawable.settings_notifications_active),
					contentDescription = null,
					tint = Color(0xFFFF8A1F),
				)
			},
			onHoldPreview = {
				previewOriginBounds = wakeUpBounds
				previewRoute = SettingsRoute.Notifications.WakeUpAlarms
			},
			onClick = { navController.navigate(SettingsRoute.Notifications.WakeUpAlarms) },
		)

		val breakSummary = when {
			breakEnabled && breakBeforeFirst -> stringResource(R.string.feature_settings_status_break_first)
			breakEnabled -> stringResource(R.string.feature_settings_status_break_on)
			else -> labelOff
		}
		Preference(
			title = labelBreakNotifications,
			summary = breakSummary,
			modifier = Modifier.onGloballyPositioned { breakBounds = it.boundsInRoot() },
			leadingContent = {
				Icon(
					painter = painterResource(R.drawable.settings_notifications),
					contentDescription = null,
					tint = Color(0xFF2F7CF6),
				)
			},
			onHoldPreview = {
				previewOriginBounds = breakBounds
				previewRoute = SettingsRoute.Notifications.BreakNotifications
			},
			onClick = { navController.navigate(SettingsRoute.Notifications.BreakNotifications) },
		)
	}

	PreferenceGroup(stringResource(R.string.feature_settings_group_school_alerts)) {
		val examsBadge = stringResource(R.string.feature_settings_badge_exams, examDays, examHour)
		val cancelBadge = stringResource(R.string.feature_settings_badge_cancellations)
		val subBadge = stringResource(R.string.feature_settings_badge_substitutions)
		val lessonAlertParts = buildList {
			if (examEnabled) add(examsBadge)
			if (cancelledEnabled) add(cancelBadge)
			if (irregularEnabled) add(subBadge)
		}
		Preference(
			title = labelLessonAlerts,
			summary = if (lessonAlertParts.isNotEmpty()) lessonAlertParts.joinToString(" · ") else labelOff,
			modifier = Modifier.onGloballyPositioned { lessonAlertsBounds = it.boundsInRoot() },
			leadingContent = {
				Icon(
					painter = painterResource(R.drawable.settings_detect_irregular),
					contentDescription = null,
					tint = Color(0xFFAF52DE),
				)
			},
			onHoldPreview = {
				previewOriginBounds = lessonAlertsBounds
				previewRoute = SettingsRoute.Notifications.LessonAlerts
			},
			onClick = { navController.navigate(SettingsRoute.Notifications.LessonAlerts) },
		)

		val homeworkSummary = if (homeworkEnabled) {
			val dayLabel = when (homeworkDays) {
				0 -> stringResource(R.string.feature_settings_day_same)
				1 -> stringResource(R.string.feature_settings_day_one_before)
				else -> stringResource(R.string.feature_settings_days_before, homeworkDays)
			}
			stringResource(R.string.feature_settings_status_homework_on, dayLabel, homeworkHour)
		} else {
			labelOff
		}
		Preference(
			title = labelHomeworkReminders,
			summary = homeworkSummary,
			modifier = Modifier.onGloballyPositioned { homeworkBounds = it.boundsInRoot() },
			leadingContent = {
				Icon(
					painter = painterResource(R.drawable.settings_timetable),
					contentDescription = null,
					tint = Color(0xFF1DB974),
				)
			},
			onHoldPreview = {
				previewOriginBounds = homeworkBounds
				previewRoute = SettingsRoute.Notifications.Homework
			},
			onClick = { navController.navigate(SettingsRoute.Notifications.Homework) },
		)

		SwitchPreference(
			title = stringResource(R.string.feature_settings_pref_infocenter_messages),
			summary = stringResource(R.string.feature_settings_pref_infocenter_messages_desc),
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
			},
		)
	}

	PreferenceGroup(stringResource(R.string.feature_settings_group_actions)) {
		AnimatedPreferenceVisibility(visible = anyEnabled) {
			Preference(
				title = stringResource(R.string.feature_settings_pref_sync_all_alerts),
				summary = stringResource(R.string.feature_settings_pref_sync_all_alerts_desc),
				onClick = {
					scope.launch {
						val count = viewModel.syncAllEnabledAlertsAndAlarms()
						ultraToast?.show(
							context.getString(R.string.feature_settings_toast_synced_count, count),
							tone = UltraToastTone.Success,
						)
					}
				},
			)
		}

		Preference(
			title = stringResource(R.string.feature_settings_pref_clear_all_notifications),
			onClick = {
				viewModel.clearNotifications()
				ultraToast?.show(
					context.getString(R.string.feature_settings_toast_notifications_cleared),
					tone = UltraToastTone.Info,
				)
			},
			leadingContent = {
				Icon(
					painter = painterResource(R.drawable.settings_notifications_clear_all),
					contentDescription = null,
					tint = Color(0xFFFF453A),
				)
			},
		)
	}

	SettingsOptionPreviewDialog(
		show = previewRoute != null,
		title = when (previewRoute) {
			SettingsRoute.Notifications.WakeUpAlarms -> labelWakeUpAlarms
			SettingsRoute.Notifications.BreakNotifications -> labelBreakNotifications
			SettingsRoute.Notifications.LessonAlerts -> labelLessonAlerts
			SettingsRoute.Notifications.Homework -> labelHomeworkReminders
			else -> ""
		},
		iconColor = when (previewRoute) {
			SettingsRoute.Notifications.WakeUpAlarms -> Color(0xFFFF8A1F)
			SettingsRoute.Notifications.BreakNotifications -> Color(0xFF2F7CF6)
			SettingsRoute.Notifications.LessonAlerts -> Color(0xFFAF52DE)
			SettingsRoute.Notifications.Homework -> Color(0xFF1DB974)
			else -> null
		},
		icon = when (previewRoute) {
			SettingsRoute.Notifications.WakeUpAlarms -> {
				{ Icon(painter = painterResource(R.drawable.settings_notifications_active), contentDescription = null) }
			}
			SettingsRoute.Notifications.BreakNotifications -> {
				{ Icon(painter = painterResource(R.drawable.settings_notifications), contentDescription = null) }
			}
			SettingsRoute.Notifications.LessonAlerts -> {
				{ Icon(painter = painterResource(R.drawable.settings_detect_irregular), contentDescription = null) }
			}
			SettingsRoute.Notifications.Homework -> {
				{ Icon(painter = painterResource(R.drawable.settings_timetable), contentDescription = null) }
			}
			else -> null
		},
		originBounds = previewOriginBounds,
		originCornerRadius = 18.dp,
		onDismiss = { previewRoute = null },
		onOpen = {
			previewRoute?.let { navController.navigate(it) }
		},
	) {
		when (previewRoute) {
			SettingsRoute.Notifications.WakeUpAlarms -> SettingsCategoryWakeUpAlarms(viewModel)
			SettingsRoute.Notifications.BreakNotifications -> SettingsCategoryBreakNotifications(viewModel)
			SettingsRoute.Notifications.LessonAlerts -> SettingsCategoryLessonAlerts(viewModel)
			SettingsRoute.Notifications.Homework -> SettingsCategoryHomeworkReminders(viewModel)
			else -> {}
		}
	}
}
