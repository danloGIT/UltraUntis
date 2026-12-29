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
import com.sapuseven.untis.core.domain.service.InfoCenterNotificationService
import com.sapuseven.untis.core.domain.updater.AppUpdateState
import com.sapuseven.untis.core.domain.updater.AppUpdater
import com.sapuseven.untis.core.domain.worker.TimetableActionService
import com.sapuseven.untis.core.model.timetable.Element
import com.sapuseven.untis.core.model.timetable.ElementType
import com.sapuseven.untis.core.model.timetable.School
import com.sapuseven.untis.core.model.timetable.SchoolApi
import com.sapuseven.untis.core.model.timetable.TimeGrid
import com.sapuseven.untis.core.model.timetable.TimeGridDay
import com.sapuseven.untis.core.model.timetable.TimeGridUnit
import com.sapuseven.untis.core.model.user.User
import com.sapuseven.untis.core.ui.dev.CURRENT_PERFORMANCE_BENCHMARK_VERSION
import com.sapuseven.untis.core.ui.dev.PerformanceAutoTuner
import com.sapuseven.untis.core.ui.dev.PerformanceTuningRecommendation
import com.sapuseven.untis.feature.settings.model.GitHubApi
import com.sapuseven.untis.feature.settings.model.GitHubUser
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalTime
import kotlinx.serialization.json.Json
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject

internal const val FAKE_TEST_SCHOOL_NAME = "__ultra_fake_test_school__"

private val FAKE_USER_NAMES = listOf(
	"Lukas Weber",
	"Hannah Becker",
	"Jonas Hoffmann",
	"Mia Schäfer",
	"Leon Koch",
	"Emma Bauer",
	"Noah Klein",
	"Sofia Wolf",
	"Paul Schröder",
	"Lina Neumann",
)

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
	internal val infoCenterNotificationService: InfoCenterNotificationService,
	internal val appUpdater: AppUpdater,
	private val timetableActionService: TimetableActionService,
	private val userRepository: UserRepository,
) : ViewModel() {
	init {
		autoMuteService.setUser(userRepository.getActiveUser())
	}

	val updateState: StateFlow<AppUpdateState> = appUpdater.state

	val globalSettingsState = globalSettingsDataSource.getSettings()
		.stateIn(
			scope = viewModelScope,
			started = SharingStarted.WhileSubscribed(5_000),
			initialValue = null,
		)

	val userSettingsState = userSettingsDataSource.getSettings()
		.stateIn(
			scope = viewModelScope,
			started = SharingStarted.WhileSubscribed(5_000),
			initialValue = null,
		)

	val developerModeUnlocked: StateFlow<Boolean> = globalSettingsDataSource.getSettings()
		.map { if (it.hasDeveloperModeUnlocked()) it.developerModeUnlocked else false }
		.stateIn(
			scope = viewModelScope,
			started = SharingStarted.WhileSubscribed(5_000),
			initialValue = false,
		)

	val demoModeEnabled: StateFlow<Boolean> = globalSettingsDataSource.getSettings()
		.map { if (it.hasDemoModeEnable()) it.demoModeEnable else false }
		.stateIn(
			scope = viewModelScope,
			started = SharingStarted.WhileSubscribed(5_000),
			initialValue = false,
		)

	val performanceBenchmarkTier: StateFlow<String?> = globalSettingsDataSource.getSettings()
		.map {
			val tierLabel = if (it.hasPerformanceBenchmarkTier()) PerformanceAutoTuner.tierFromId(it.performanceBenchmarkTier)?.label else null
			if (tierLabel == null) {
				null
			} else {
				val scale = (if (it.hasLiquidGlassRenderScale()) it.liquidGlassRenderScale else 1.0f).coerceIn(0.35f, 1.0f)
				val scaleText = if (scale >= 0.99f) "Native 100%" else "${(scale * 100f).toInt()}%"
				"$tierLabel • $scaleText"
			}
		}
		.stateIn(
			scope = viewModelScope,
			started = SharingStarted.WhileSubscribed(5_000),
			initialValue = null,
		)

	val fakeUserCount: StateFlow<Int> = userRepository.observeAllUsers()
		.map { users -> users.count { it.school.name == FAKE_TEST_SCHOOL_NAME } }
		.stateIn(
			scope = viewModelScope,
			started = SharingStarted.WhileSubscribed(5_000),
			initialValue = 0,
		)

	val totalUserCount: StateFlow<Int> = userRepository.observeAllUsers()
		.map { it.size }
		.stateIn(
			scope = viewModelScope,
			started = SharingStarted.WhileSubscribed(5_000),
			initialValue = 0,
		)

	val includePreReleases: StateFlow<Boolean> = globalSettingsDataSource.getSettings()
		.map { if (it.hasUpdateIncludePreReleases()) it.updateIncludePreReleases else false }
		.stateIn(
			scope = viewModelScope,
			started = SharingStarted.WhileSubscribed(5_000),
			initialValue = false,
		)

	fun checkForUpdatesManual() = viewModelScope.launch {
		appUpdater.checkForUpdates(manual = true)
	}

	fun setIncludePreReleases(enabled: Boolean) = viewModelScope.launch {
		globalSettingsDataSource.updateSettings {
			updateIncludePreReleases = enabled
		}
	}

	fun setDeveloperModeUnlocked(unlocked: Boolean) = viewModelScope.launch {
		globalSettingsDataSource.updateSettings {
			developerModeUnlocked = unlocked
		}
	}

	fun setDemoModeEnabled(enabled: Boolean) = viewModelScope.launch {
		globalSettingsDataSource.updateSettings {
			demoModeEnable = enabled
		}
	}

	fun resetOnboardingCompleted() = viewModelScope.launch {
		globalSettingsDataSource.updateSettings {
			onboardingCompleted = false
			navigationTutorialCompleted = false
			performanceBenchmarkVersion = 0
		}
	}

	fun resetNavigationTutorialCompleted() = viewModelScope.launch {
		globalSettingsDataSource.updateSettings {
			navigationTutorialCompleted = false
		}
	}

	fun applyPerformanceRecommendation(recommendation: PerformanceTuningRecommendation) = viewModelScope.launch {
		globalSettingsDataSource.updateSettings {
			this.liquidGlassEnable = recommendation.liquidGlassEnable
			this.liquidGlassBlur = recommendation.liquidGlassBlurDp.coerceIn(0f, 28f)
			this.dynamicBlurEnable = recommendation.dynamicBlurEnable
			this.dynamicBlurIntensity = recommendation.dynamicBlurIntensityDp.coerceIn(0f, 28f)
			this.fastAnimations = recommendation.fastAnimations
			this.animationSpeedScale = if (recommendation.fastAnimations) 0.75f else 1.0f
			this.performanceBenchmarkVersion = CURRENT_PERFORMANCE_BENCHMARK_VERSION
			this.performanceBenchmarkTier = recommendation.tier.id
			this.liquidGlassRenderScale = recommendation.liquidGlassRenderScale.coerceIn(0.35f, 1.0f)
		}
		userSettingsDataSource.updateSettings {
			this.lessonCancelledGlowEnable = recommendation.lessonCancelledGlowEnable
			this.enableSharedTransitions = recommendation.enableSharedTransitions
		}
	}

	fun addFakeUsers(count: Int, onDone: (Int) -> Unit = {}) = viewModelScope.launch {
		val safeCount = count.coerceIn(1, 100)
		withContext(Dispatchers.IO) {
			val existingUsers = userRepository.observeAllUsers().first()
			val existingFakeCount = existingUsers.count { it.school.name == FAKE_TEST_SCHOOL_NAME }
			val templateGrid = existingUsers.firstOrNull()?.timeGrid ?: defaultFakeTimeGrid()
			val school = School(
				name = FAKE_TEST_SCHOOL_NAME,
				displayName = "UltraUntis Test Lab",
				address = "Demo Campus",
				api = SchoolApi(
					base = "https://example.invalid",
					jsonRpc = "https://example.invalid",
					rest = "https://example.invalid",
					restAuth = "https://example.invalid",
				),
			)
			for (i in 1..safeCount) {
				val index = existingFakeCount + i
				val sampleName = FAKE_USER_NAMES[(index - 1) % FAKE_USER_NAMES.size]
				val fakeUser = User(
					id = 0L,
					name = "fake_user_$index",
					displayName = "$sampleName #$index",
					school = school,
					credentials = null,
					element = null,
					rights = emptyList(),
					timeGrid = templateGrid,
					classIds = emptyList(),
				)
				userRepository.updateUser(fakeUser)
			}
		}
		onDone(safeCount)
	}

	fun clearFakeUsers(onDone: (Int) -> Unit = {}) = viewModelScope.launch {
		val removed = withContext(Dispatchers.IO) {
			val fakeUsers = userRepository.observeAllUsers().first().filter { it.school.name == FAKE_TEST_SCHOOL_NAME }
			fakeUsers.forEach { userRepository.deleteUser(it.id) }
			fakeUsers.size
		}
		onDone(removed)
	}

	private fun defaultFakeTimeGrid(): TimeGrid {
		val units = listOf(
			TimeGridUnit("1", LocalTime(7, 45), LocalTime(8, 30)),
			TimeGridUnit("2", LocalTime(8, 30), LocalTime(9, 15)),
			TimeGridUnit("3", LocalTime(9, 35), LocalTime(10, 20)),
			TimeGridUnit("4", LocalTime(10, 20), LocalTime(11, 5)),
			TimeGridUnit("5", LocalTime(11, 25), LocalTime(12, 10)),
			TimeGridUnit("6", LocalTime(12, 10), LocalTime(12, 55)),
		)
		val days = listOf(
			DayOfWeek.MONDAY,
			DayOfWeek.TUESDAY,
			DayOfWeek.WEDNESDAY,
			DayOfWeek.THURSDAY,
			DayOfWeek.FRIDAY,
		).map { TimeGridDay(dayOfWeek = it, units = units) }
		return TimeGrid(days = days)
	}

	fun applyRenderingPreset(
		ultraGlassEnabled: Boolean,
		ultraGlassBlurDp: Float,
		dynamicBlurEnabled: Boolean,
		dynamicBlurIntensityDp: Float,
		outlinesEnabled: Boolean,
		cancelledGlowEnabled: Boolean,
		sharedTransitionsEnabled: Boolean,
		outlineWidthPx: Int = 5,
		renderScale: Float? = null,
	) = viewModelScope.launch {
		globalSettingsDataSource.updateSettings {
			this.liquidGlassEnable = ultraGlassEnabled
			this.liquidGlassBlur = ultraGlassBlurDp.coerceIn(0f, 28f)
			this.dynamicBlurEnable = dynamicBlurEnabled
			this.dynamicBlurIntensity = dynamicBlurIntensityDp.coerceIn(0f, 28f)
			if (renderScale != null) {
				this.liquidGlassRenderScale = renderScale.coerceIn(0.35f, 1.0f)
			}
		}
		userSettingsDataSource.updateSettings {
			this.lessonOutlineExamEnable = outlinesEnabled
			this.lessonOutlineIrregularEnable = outlinesEnabled
			this.lessonOutlineCancelledEnable = outlinesEnabled
			this.lessonCancelledGlowEnable = cancelledGlowEnabled
			this.lessonOutlineWidthPx = outlineWidthPx.coerceIn(2, 10)
			this.enableSharedTransitions = sharedTransitionsEnabled
		}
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

	val infoCenterNotificationsEnabled: StateFlow<Boolean> = userSettingsDataSource.getSettings()
		.map { it.infoCenterNotificationsEnable }
		.stateIn(
			scope = viewModelScope,
			started = SharingStarted.WhileSubscribed(5_000),
			initialValue = false
		)

	val hiddenOrLocallyCancelledCount: StateFlow<Int> = userSettingsDataSource.getSettings()
		.map { (it.hiddenPeriodIdsList + it.locallyCancelledPeriodIdsList).toSet().size }
		.stateIn(
			scope = viewModelScope,
			started = SharingStarted.WhileSubscribed(5_000),
			initialValue = 0
		)

	val maxGridHours: StateFlow<Int> = userRepository.observeActiveUser()
		.map { user ->
			user?.timeGrid?.days?.maxOfOrNull { it.units.size }?.coerceIn(6, 20) ?: 12
		}
		.stateIn(
			scope = viewModelScope,
			started = SharingStarted.WhileSubscribed(5_000),
			initialValue = 12,
		)

	suspend fun syncAllEnabledAlertsAndAlarms(): Int {
		val user = userRepository.observeActiveUser().firstOrNull() ?: return 0
		val settings = userSettingsDataSource.getSettings().firstOrNull() ?: return 0
		var total = 0
		if (settings.autoAlarmEnable) {
			if (runCatching { autoAlarmService.syncAlarmForUser(user, forceSystemClockSync = true).isNotEmpty() }.getOrDefault(false)) {
				total += 1
			}
		}
		if (settings.examNotificationsEnable || settings.cancelledNotificationsEnable || settings.irregularNotificationsEnable) {
			total += runCatching { eventNotificationService.syncEventNotificationsForUser(user) }.getOrDefault(0)
		}
		if (settings.homeworkNotificationsEnable) {
			total += runCatching { homeworkNotificationService.syncHomeworkRemindersForUser(user) }.getOrDefault(0)
		}
		if (settings.infoCenterNotificationsEnable) {
			total += runCatching { infoCenterNotificationService.syncInfoCenterForUser(user) }.getOrDefault(0)
		}
		return total
	}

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

	suspend fun refreshAutoAlarm(forceSystemClockSync: Boolean = false): Boolean {
		val user = userRepository.observeActiveUser().firstOrNull() ?: return false
		return autoAlarmService.syncAlarmForUser(user, forceSystemClockSync = forceSystemClockSync).isNotEmpty()
	}

	suspend fun updateAutoAlarmCheckInterval(intervalHours: Int) {
		autoAlarmService.updateCheckIntervalHours(intervalHours)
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

	suspend fun toggleInfoCenterNotifications(enabled: Boolean): Int {
		val user = userRepository.observeActiveUser().firstOrNull() ?: return 0
		userSettingsDataSource.updateSettings {
			infoCenterNotificationsEnable = enabled
		}
		return if (enabled) {
			infoCenterNotificationService.syncInfoCenterForUser(user)
		} else {
			infoCenterNotificationService.cancelForUser(user.id)
			0
		}
	}

	suspend fun syncInfoCenterNotificationsNow(): Int {
		val user = userRepository.observeActiveUser().firstOrNull() ?: return 0
		return infoCenterNotificationService.syncInfoCenterForUser(user)
	}

	suspend fun clearHiddenAndLocallyCancelledPeriods() {
		val user = userRepository.observeActiveUser().firstOrNull() ?: return
		userSettingsDataSource.updateSettings(user.id) {
			clearHiddenPeriodIds()
			clearLocallyCancelledPeriodIds()
		}
		if (userSettingsState.value?.autoAlarmEnable == true) {
			runCatching { autoAlarmService.syncAlarmForUser(user) }
		}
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
			clearLessonCancelledGlowIntensity()
			clearLessonCancelledCrossOutEnable()
			clearLessonOutlineWidthPx()
			clearLessonOutlineExamColor()
			clearLessonOutlineIrregularColor()
			clearLessonOutlineCancelledColor()
		}
	}

	private val _contributorsState = MutableStateFlow<ContributorsUiState>(ContributorsUiState.Loading)
	val contributorsState: StateFlow<ContributorsUiState> = _contributorsState.asStateFlow()

	suspend fun loadContributors(force: Boolean = false) {
		val current = _contributorsState.value
		if (!force && current is ContributorsUiState.Success && !current.isFallback && current.contributors.isNotEmpty()) {
			return
		}
		_contributorsState.value = ContributorsUiState.Loading
		val fetched = withContext(Dispatchers.IO) {
			runCatching {
				val conn = (URL("${GitHubApi.URL_GITHUB_REPOSITORY_API}/contributors?per_page=50").openConnection() as HttpURLConnection).apply {
					requestMethod = "GET"
					connectTimeout = 8_000
					readTimeout = 8_000
					setRequestProperty("Accept", "application/vnd.github+json")
					setRequestProperty("User-Agent", "UltraUntis-Android")
				}
				try {
					if (conn.responseCode in 200..299) {
						val body = conn.inputStream.bufferedReader().use { it.readText() }
						contributorsJson.decodeFromString<List<GitHubUser>>(body)
							.filter { it.login.isNotBlank() }
							.sortedByDescending { it.contributions }
					} else {
						emptyList()
					}
				} finally {
					conn.disconnect()
				}
			}.getOrDefault(emptyList())
		}
		if (fetched.isNotEmpty()) {
			_contributorsState.value = ContributorsUiState.Success(fetched, isFallback = false)
		} else {
			_contributorsState.value = ContributorsUiState.Success(fallbackContributors(), isFallback = true)
		}
	}

	private fun fallbackContributors(): List<GitHubUser> = listOf(
		stubGitHubUser(login = "danloGIT", id = 1, contributions = 100),
		stubGitHubUser(login = "SapuSeven", id = 2, contributions = 80),
	)

	private fun stubGitHubUser(login: String, id: Int, contributions: Int) = GitHubUser(
		login = login,
		id = id,
		nodeId = "",
		avatarUrl = "https://avatars.githubusercontent.com/$login",
		gravatarId = "",
		url = "https://api.github.com/users/$login",
		htmlUrl = "https://github.com/$login",
		followersUrl = "",
		followingUrl = "",
		gistsUrl = "",
		starredUrl = "",
		subscriptionsUrl = "",
		organizationsUrl = "",
		reposUrl = "",
		eventsUrl = "",
		receivedEventsUrl = "",
		type = "User",
		siteAdmin = false,
		contributions = contributions,
	)

	companion object {
		private val contributorsJson = Json { ignoreUnknownKeys = true }
	}
}

sealed interface ContributorsUiState {
	data object Loading : ContributorsUiState
	data class Success(
		val contributors: List<GitHubUser>,
		val isFallback: Boolean = false,
	) : ContributorsUiState
}
