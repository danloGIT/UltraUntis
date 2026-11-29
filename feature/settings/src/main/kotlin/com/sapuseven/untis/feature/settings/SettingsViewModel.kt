package com.sapuseven.untis.feature.settings

import android.annotation.SuppressLint
import android.app.NotificationManager
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sapuseven.untis.core.datastore.GlobalSettingsDataSource
import com.sapuseven.untis.core.datastore.UserSettingsDataSource
import com.sapuseven.untis.core.domain.repository.ElementRepository
import com.sapuseven.untis.core.domain.repository.UserRepository
import com.sapuseven.untis.core.domain.service.AutoAlarmService
import com.sapuseven.untis.core.domain.service.AutoMuteService
import com.sapuseven.untis.core.domain.service.EventNotificationService
import com.sapuseven.untis.core.domain.service.HomeworkNotificationService
import com.sapuseven.untis.core.domain.worker.TimetableActionService
import com.sapuseven.untis.core.model.timetable.Element
import com.sapuseven.untis.core.model.timetable.ElementType
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@SuppressLint("NewApi")
@HiltViewModel
class SettingsViewModel @Inject constructor(
	@param:ApplicationContext private val context: Context,
	internal val globalSettingsDataSource: GlobalSettingsDataSource,
	internal val userSettingsDataSource: UserSettingsDataSource,
	elementRepository: ElementRepository,
	internal val autoMuteService: AutoMuteService,
	internal val autoAlarmService: AutoAlarmService,
	internal val homeworkNotificationService: HomeworkNotificationService,
	internal val eventNotificationService: EventNotificationService,
	private val timetableActionService: TimetableActionService,
	private val userRepository: UserRepository,
) : ViewModel() {
	init {
		autoMuteService.setUser(userRepository.getActiveUser())
	}

	val elements: StateFlow<Map<ElementType, List<Element>>> = elementRepository.timetableElements.stateIn(
		scope = viewModelScope,
		started = SharingStarted.WhileSubscribed(5_000),
		initialValue = emptyMap()
	)

	val disguiseAsUntis: StateFlow<Boolean> = globalSettingsDataSource.getSettings()
		.map { it.disguiseAsUntis }
		.stateIn(
			scope = viewModelScope,
			started = SharingStarted.WhileSubscribed(5_000),
			initialValue = false
		)

	val notificationsEnabled: StateFlow<Boolean> = userSettingsDataSource.getSettings()
		.map { it.notificationsEnable }
		.stateIn(
			scope = viewModelScope,
			started = SharingStarted.WhileSubscribed(5_000),
			initialValue = false
		)

	val untisLogoVariant: StateFlow<Int> = globalSettingsDataSource.getSettings()
		.map { if (it.hasUntisLogoVariant()) it.untisLogoVariant else 2 }
		.stateIn(
			scope = viewModelScope,
			started = SharingStarted.WhileSubscribed(5_000),
			initialValue = 2
		)

	val autoAlarmEnabled: StateFlow<Boolean> = userSettingsDataSource.getSettings()
		.map { it.autoAlarmEnable }
		.stateIn(
			scope = viewModelScope,
			started = SharingStarted.WhileSubscribed(5_000),
			initialValue = false
		)

	val autoAlarmSummary: StateFlow<String> = userSettingsDataSource.getSettings()
		.map { it.autoAlarmScheduledSummary }
		.stateIn(
			scope = viewModelScope,
			started = SharingStarted.WhileSubscribed(5_000),
			initialValue = ""
		)

	val homeworkNotificationsEnabled: StateFlow<Boolean> = userSettingsDataSource.getSettings()
		.map { it.homeworkNotificationsEnable }
		.stateIn(
			scope = viewModelScope,
			started = SharingStarted.WhileSubscribed(5_000),
			initialValue = false
		)

	val examNotificationsEnabled: StateFlow<Boolean> = userSettingsDataSource.getSettings()
		.map { it.examNotificationsEnable }
		.stateIn(
			scope = viewModelScope,
			started = SharingStarted.WhileSubscribed(5_000),
			initialValue = false
		)

	val cancelledNotificationsEnabled: StateFlow<Boolean> = userSettingsDataSource.getSettings()
		.map { it.cancelledNotificationsEnable }
		.stateIn(
			scope = viewModelScope,
			started = SharingStarted.WhileSubscribed(5_000),
			initialValue = false
		)

	val irregularNotificationsEnabled: StateFlow<Boolean> = userSettingsDataSource.getSettings()
		.map { it.irregularNotificationsEnable }
		.stateIn(
			scope = viewModelScope,
			started = SharingStarted.WhileSubscribed(5_000),
			initialValue = false
		)

	fun setDisguiseAsUntis(enabled: Boolean) = viewModelScope.launch {
		globalSettingsDataSource.updateSettings {
			disguiseAsUntis = enabled
		}
	}

	fun setUntisLogoVariant(variant: Int) = viewModelScope.launch {
		globalSettingsDataSource.updateSettings {
			untisLogoVariant = variant
		}
	}

	fun setBrandThemeColor(colorArgb: Int) = viewModelScope.launch {
		userSettingsDataSource.updateSettings {
			useSystemThemeColor = false
			themeColor = colorArgb
		}
	}

	suspend fun toggleAutoAlarmNextNotification(enabled: Boolean) {
		val user = userRepository.observeActiveUser().firstOrNull() ?: return
		userSettingsDataSource.updateSettings {
			autoAlarmNextNotificationEnable = enabled
		}
		autoAlarmService.syncAlarmForUser(user)
	}

	suspend fun syncEventNotificationsNow(): Int {
		val user = userRepository.observeActiveUser().firstOrNull() ?: return 0
		return eventNotificationService.syncEventNotificationsForUser(user)
	}

	suspend fun toggleExamNotifications(enabled: Boolean): Int {
		val user = userRepository.observeActiveUser().firstOrNull() ?: return 0
		userSettingsDataSource.updateSettings { examNotificationsEnable = enabled }
		return eventNotificationService.syncEventNotificationsForUser(user)
	}

	suspend fun toggleCancelledNotifications(enabled: Boolean): Int {
		val user = userRepository.observeActiveUser().firstOrNull() ?: return 0
		userSettingsDataSource.updateSettings { cancelledNotificationsEnable = enabled }
		return eventNotificationService.syncEventNotificationsForUser(user)
	}

	suspend fun toggleIrregularNotifications(enabled: Boolean): Int {
		val user = userRepository.observeActiveUser().firstOrNull() ?: return 0
		userSettingsDataSource.updateSettings { irregularNotificationsEnable = enabled }
		return eventNotificationService.syncEventNotificationsForUser(user)
	}

	suspend fun toggleAutoAlarm(enabled: Boolean) {
		val user = userRepository.observeActiveUser().firstOrNull() ?: return
		userSettingsDataSource.updateSettings {
			autoAlarmEnable = enabled
		}
		if (enabled) {
			autoAlarmService.syncAlarmForUser(user)
		} else {
			autoAlarmService.cancelAlarmForUser(user.id)
		}
	}

	suspend fun refreshAutoAlarm(): Boolean {
		val user = userRepository.observeActiveUser().firstOrNull() ?: return false
		return autoAlarmService.syncAlarmForUser(user) != null
	}

	suspend fun syncToSystemClock(): Boolean {
		val user = userRepository.observeActiveUser().firstOrNull() ?: return false
		val info = autoAlarmService.syncAlarmForUser(user) ?: return false
		return autoAlarmService.openSystemClockWithAlarm(info)
	}

	suspend fun toggleNotifications(enabled: Boolean) {
		userSettingsDataSource.updateSettings { notificationsEnable = enabled }

		if (enabled) {
			timetableActionService.triggerActions(userRepository.observeActiveUser().firstOrNull() ?: return)
		} else {
			clearNotifications()
		}
	}

	suspend fun toggleHomeworkNotifications(enabled: Boolean): Int {
		val user = userRepository.observeActiveUser().firstOrNull() ?: return 0
		userSettingsDataSource.updateSettings {
			homeworkNotificationsEnable = enabled
		}
		return if (enabled) {
			homeworkNotificationService.syncHomeworkRemindersForUser(user)
		} else {
			homeworkNotificationService.cancelRemindersForUser(user.id)
			0
		}
	}

	suspend fun syncHomeworkRemindersNow(): Int {
		val user = userRepository.observeActiveUser().firstOrNull() ?: return 0
		return homeworkNotificationService.syncHomeworkRemindersForUser(user)
	}

	fun clearNotifications() {
		(context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager)?.cancelAll()
	}

	fun resetColors() = viewModelScope.launch {
		userSettingsDataSource.updateSettings {
			clearSchoolBackgroundCustomized()
			clearSchoolBackground()
			clearBackgroundRegular()
			clearBackgroundRegularPast()
			clearBackgroundExam()
			clearBackgroundExamPast()
			clearBackgroundIrregular()
			clearBackgroundIrregularPast()
			clearBackgroundCancelled()
			clearBackgroundCancelledPast()
			clearLessonOutlineExamEnable()
			clearLessonOutlineIrregularEnable()
			clearLessonOutlineCancelledEnable()
			clearLessonCancelledGlowEnable()
			clearLessonCancelledCrossOutEnable()
			clearLessonOutlineWidthPx()
			clearLessonOutlineExamColor()
			clearLessonOutlineIrregularColor()
			clearLessonOutlineCancelledColor()
		}
	}

	suspend fun loadContributors() {
		// Contributors loading preserved for API compatibility
	}
}
