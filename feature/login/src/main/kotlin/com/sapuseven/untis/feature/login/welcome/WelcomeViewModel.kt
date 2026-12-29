package com.sapuseven.untis.feature.login.welcome

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sapuseven.untis.core.datastore.GlobalSettingsDataSource
import com.sapuseven.untis.core.datastore.UserSettingsDataSource
import com.sapuseven.untis.core.domain.repository.UserRepository
import com.sapuseven.untis.core.domain.service.AutoAlarmService
import com.sapuseven.untis.core.domain.service.EventNotificationService
import com.sapuseven.untis.core.domain.service.HomeworkNotificationService
import com.sapuseven.untis.core.domain.service.InfoCenterNotificationService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class WelcomeUiState(
	val userName: String = "",
	val schoolName: String = "",
	val ultraGlassEnabled: Boolean = true,
	val ultraGlassBlur: Float = 5f,
	val lessonOutlinesEnabled: Boolean = true,
	val cancelledGlowEnabled: Boolean = true,
	val softOuterRingStyle: Boolean = false,
	val autoAlarmEnabled: Boolean = false,
	val autoAlarmNextNotificationEnabled: Boolean = false,
	val examNotificationsEnabled: Boolean = false,
	val cancelledNotificationsEnabled: Boolean = false,
	val irregularNotificationsEnabled: Boolean = false,
	val homeworkNotificationsEnabled: Boolean = false,
	val infoCenterNotificationsEnabled: Boolean = false,
	val disguiseAsUntis: Boolean = false,
)

@HiltViewModel
class WelcomeViewModel @Inject constructor(
	private val globalSettingsDataSource: GlobalSettingsDataSource,
	private val userSettingsDataSource: UserSettingsDataSource,
	private val userRepository: UserRepository,
	private val autoAlarmService: AutoAlarmService,
	private val homeworkNotificationService: HomeworkNotificationService,
	private val eventNotificationService: EventNotificationService,
	private val infoCenterNotificationService: InfoCenterNotificationService,
) : ViewModel() {

	val uiState: StateFlow<WelcomeUiState> = combine(
		userRepository.observeActiveUser(),
		globalSettingsDataSource.getSettings(),
		userSettingsDataSource.getSettings(),
	) { user, global, userSettings ->
		WelcomeUiState(
			userName = user?.displayName.orEmpty(),
			schoolName = user?.school?.name.orEmpty(),
			ultraGlassEnabled = global.liquidGlassEnable,
			ultraGlassBlur = (if (global.hasLiquidGlassBlur()) global.liquidGlassBlur else 5f).coerceIn(0f, 28f),
			lessonOutlinesEnabled = if (userSettings.hasLessonOutlineExamEnable()) userSettings.lessonOutlineExamEnable else true,
			cancelledGlowEnabled = if (userSettings.hasLessonCancelledGlowEnable()) userSettings.lessonCancelledGlowEnable else true,
			softOuterRingStyle = if (global.hasSoftOuterRingStyle()) global.softOuterRingStyle else false,
			autoAlarmEnabled = userSettings.autoAlarmEnable,
			autoAlarmNextNotificationEnabled = userSettings.autoAlarmNextNotificationEnable,
			examNotificationsEnabled = userSettings.examNotificationsEnable,
			cancelledNotificationsEnabled = userSettings.cancelledNotificationsEnable,
			irregularNotificationsEnabled = userSettings.irregularNotificationsEnable,
			homeworkNotificationsEnabled = userSettings.homeworkNotificationsEnable,
			infoCenterNotificationsEnabled = userSettings.infoCenterNotificationsEnable,
			disguiseAsUntis = global.disguiseAsUntis,
		)
	}.stateIn(
		scope = viewModelScope,
		started = SharingStarted.WhileSubscribed(5_000),
		initialValue = WelcomeUiState(),
	)

	fun setUltraGlassEnabled(enabled: Boolean) = viewModelScope.launch {
		globalSettingsDataSource.updateSettings { liquidGlassEnable = enabled }
	}

	fun setUltraGlassBlur(blur: Float) = viewModelScope.launch {
		globalSettingsDataSource.updateSettings { liquidGlassBlur = blur.coerceIn(0f, 28f) }
	}

	fun setLessonOutlinesEnabled(enabled: Boolean) = viewModelScope.launch {
		userSettingsDataSource.updateSettings {
			lessonOutlineExamEnable = enabled
			lessonOutlineIrregularEnable = enabled
			lessonOutlineCancelledEnable = enabled
		}
	}

	fun setCancelledGlowEnabled(enabled: Boolean) = viewModelScope.launch {
		userSettingsDataSource.updateSettings { lessonCancelledGlowEnable = enabled }
	}

	fun setSoftOuterRingStyle(enabled: Boolean) = viewModelScope.launch {
		globalSettingsDataSource.updateSettings { softOuterRingStyle = enabled }
	}

	fun setAutoAlarmEnabled(enabled: Boolean) = viewModelScope.launch {
		userSettingsDataSource.updateSettings { autoAlarmEnable = enabled }
	}

	fun setAutoAlarmNextNotificationEnabled(enabled: Boolean) = viewModelScope.launch {
		userSettingsDataSource.updateSettings { autoAlarmNextNotificationEnable = enabled }
	}

	fun setExamNotificationsEnabled(enabled: Boolean) = viewModelScope.launch {
		userSettingsDataSource.updateSettings { examNotificationsEnable = enabled }
	}

	fun setCancelledNotificationsEnabled(enabled: Boolean) = viewModelScope.launch {
		userSettingsDataSource.updateSettings { cancelledNotificationsEnable = enabled }
	}

	fun setIrregularNotificationsEnabled(enabled: Boolean) = viewModelScope.launch {
		userSettingsDataSource.updateSettings { irregularNotificationsEnable = enabled }
	}

	fun setHomeworkNotificationsEnabled(enabled: Boolean) = viewModelScope.launch {
		userSettingsDataSource.updateSettings { homeworkNotificationsEnable = enabled }
	}

	fun setInfoCenterNotificationsEnabled(enabled: Boolean) = viewModelScope.launch {
		userSettingsDataSource.updateSettings { infoCenterNotificationsEnable = enabled }
	}

	fun setDisguiseAsUntis(enabled: Boolean) = viewModelScope.launch {
		globalSettingsDataSource.updateSettings { disguiseAsUntis = enabled }
	}

	fun completeNavigationTutorial(onDone: () -> Unit) {
		viewModelScope.launch {
			globalSettingsDataSource.updateSettings {
				this.navigationTutorialCompleted = true
			}
			onDone()
		}
	}

	fun finishOnboarding(onDone: () -> Unit) {
		viewModelScope.launch {
			globalSettingsDataSource.updateSettings {
				if (!this.onboardingCompleted) {
					this.performanceBenchmarkVersion = 0
					this.clearPerformanceBenchmarkTier()
				}
				this.onboardingCompleted = true
			}
			val user = userRepository.observeActiveUser().firstOrNull()
			val current = uiState.value
			if (user != null) {
				if (current.autoAlarmEnabled) {
					runCatching { autoAlarmService.syncAlarmForUser(user) }
				}
				if (current.homeworkNotificationsEnabled) {
					runCatching { homeworkNotificationService.syncHomeworkRemindersForUser(user) }
				}
				if (current.examNotificationsEnabled || current.cancelledNotificationsEnabled || current.irregularNotificationsEnabled) {
					runCatching { eventNotificationService.syncEventNotificationsForUser(user) }
				}
				if (current.infoCenterNotificationsEnabled) {
					runCatching { infoCenterNotificationService.syncInfoCenterForUser(user) }
				}
			}
			onDone()
		}
	}
}
