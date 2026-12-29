package com.sapuseven.untis.feature.timetable

import android.util.Log
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sapuseven.untis.core.datastore.UserSettingsDataSource
import com.sapuseven.untis.core.domain.infocenter.GetHomeworkUseCase
import com.sapuseven.untis.core.domain.repository.CustomHomeworkRepository
import com.sapuseven.untis.core.domain.repository.ElementRepository
import com.sapuseven.untis.core.domain.repository.HolidayRepository
import com.sapuseven.untis.core.domain.repository.UserProfileRepository
import com.sapuseven.untis.core.domain.repository.UserRepository
import com.sapuseven.untis.core.domain.service.AutoAlarmService
import com.sapuseven.untis.core.domain.service.HomeworkNotificationService
import com.sapuseven.untis.core.domain.timetable.GetTimeGridUnitListUseCase
import com.sapuseven.untis.core.domain.timetable.GetTimetableUseCase
import com.sapuseven.untis.core.domain.timetable.WeekLogicService
import com.sapuseven.untis.core.model.timetable.Element
import com.sapuseven.untis.core.model.timetable.ElementKey
import com.sapuseven.untis.core.model.timetable.ElementType
import com.sapuseven.untis.core.model.timetable.Homework
import com.sapuseven.untis.core.model.timetable.TimeGridUnit
import com.sapuseven.untis.core.model.user.User
import com.sapuseven.untis.feature.timetable.mapper.TimetableMapper
import com.sapuseven.untis.feature.timetable.weekview.EventStyle
import com.sapuseven.untis.feature.timetable.weekview.WeekViewColorScheme
import com.sapuseven.untis.feature.timetable.weekview.WeekViewEventStyle
import com.sapuseven.untis.feature.timetable.weekview.WeekViewHoliday
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlin.time.Duration.Companion.seconds

@HiltViewModel(assistedFactory = TimetableViewModel.Factory::class)
class TimetableViewModel @AssistedInject constructor(
	private val userSettingsDataSource: UserSettingsDataSource,
	private val userRepository: UserRepository,
	private val userProfileRepository: UserProfileRepository,
	private val holidayRepository: HolidayRepository,
	private val timetableMapper: TimetableMapper,
	private val getTimetable: GetTimetableUseCase,
	private val getHomework: GetHomeworkUseCase,
	private val customHomeworkRepository: CustomHomeworkRepository,
	private val homeworkNotificationService: HomeworkNotificationService,
	private val autoAlarmService: AutoAlarmService,
	internal val weekLogicService: WeekLogicService,
	clock: Clock,
	elementRepository: ElementRepository,
	getHourList: GetTimeGridUnitListUseCase,
	@Assisted val elementId: Long?,
	@Assisted val elementType: ElementType?,
) : ViewModel() {
	@AssistedFactory
	interface Factory {
		fun create(elementId: Long?, elementType: ElementType?): TimetableViewModel
	}

	private val activeUser = userRepository.observeActiveUser()
		.filterNotNull()
		.stateIn(
			viewModelScope,
			SharingStarted.WhileSubscribed(5_000),
			null
		)

	private val userSettings = userSettingsDataSource.getSettings()
		.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

	private val hourList = getHourList()
		.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

	val elements: StateFlow<Map<ElementType, List<Element>>> = elementRepository.timetableElements
		.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

	private val holidays: StateFlow<List<WeekViewHoliday>> = activeUser
		.filterNotNull()
		.distinctUntilChangedBy { it.id }
		.flatMapLatest { user ->
			holidayRepository.observeHolidays(user.id).map { list ->
				list.map { holiday ->
					WeekViewHoliday(
						title = holiday.longName.ifBlank { holiday.name },
						colorScheme = EventStyle.Holiday,
						start = holiday.startDate,
						end = holiday.endDate,
					)
				}
			}
		}
		.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

	val customHomeworks: StateFlow<List<Homework>> = activeUser
		.filterNotNull()
		.flatMapLatest { user -> customHomeworkRepository.observeCustomHomework(user.id) }
		.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

	val completedHomeworkIds: StateFlow<Set<Long>> = activeUser
		.filterNotNull()
		.flatMapLatest { user -> customHomeworkRepository.observeCompletedHomeworkIds(user.id) }
		.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

	val locallyCancelledPeriodIds: StateFlow<Set<Long>> = userSettings
		.map { it?.locallyCancelledPeriodIdsList?.toSet().orEmpty() }
		.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

	private val pageManager = activeUser
		.filterNotNull()
		.distinctUntilChangedBy { Triple(it.id, it.school.api.jsonRpc, it.credentials) }
		.map { user ->
			runCatching { Log.d(TAG, "Creating TimetablePageManager for userId=${user.id} (${user.displayName})") }
			TimetablePageManager(
				getTimetable,
				timetableMapper,
				user
			)
		}
		.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

	private val pagerState = pageManager
		.filterNotNull()
		.flatMapLatest { it.pagerState }
		.onStart { emit(TimetablePageManager.PagerState()) }

	private val _uiState = MutableStateFlow(
		TimetableUiState(
			currentTime = clock.now(),
		)
	)
	val uiState: StateFlow<TimetableUiState> = combine(
		_uiState,
		pagerState,
		activeUser,
		userRepository.observeAllUsers(),
		userSettings,
		hourList
	) { baseState, pagerState, user, users, userSettings, hours ->
		val resolvedColorScheme = if (userSettings != null) {
			WeekViewColorScheme(
				pastBackgroundColor = if (userSettings.hasBackgroundPast()) {
					Color(userSettings.backgroundPast)
				} else {
					WeekViewColorScheme.default().pastBackgroundColor
				},
				futureBackgroundColor = if (userSettings.hasBackgroundFuture()) {
					Color(userSettings.backgroundFuture)
				} else {
					WeekViewColorScheme.default().futureBackgroundColor
				},
				indicatorColor = if (userSettings.hasMarker()) {
					Color(userSettings.marker)
				} else {
					Color.Unspecified
				},
			)
		} else {
			WeekViewColorScheme.default()
		}

		baseState.copy(
			user = user,
			userList = users,
			hourList = hours,
			pagerState = pagerState,
			error = pagerState.errors[baseState.currentPage],
			title = baseState.currentElement?.longName?.ifBlank { baseState.currentElement.shortName }
				?: user?.displayName.orEmpty(),
			needsPersonalTimetable = user != null && baseState.currentElement == null,
			hideTimeStamps = userSettings?.timetableHideTimeStamps ?: false,
			zoomEnabled = userSettings?.let { if (it.hasTimetableZoomEnabled()) it.timetableZoomEnabled else true } ?: true,
			zoomLevel = userSettings?.let { if (it.hasTimetableZoomLevel() && it.timetableZoomLevel > 0f) it.timetableZoomLevel else 1f } ?: 1f,
			colorScheme = resolvedColorScheme,
			eventStyle = userSettings?.let {
				WeekViewEventStyle(
					padding = if (it.hasTimetableItemPadding()) it.timetableItemPadding else 2,
					cornerRadius = if (it.hasTimetableItemCornerRadius()) it.timetableItemCornerRadius else 10,
					lessonNameStyle = TextStyle(
						fontSize = (if (it.hasTimetableLessonNameFontSize() && it.timetableLessonNameFontSize > 0) it.timetableLessonNameFontSize else 13).sp,
						fontWeight = if (it.hasTimetableBoldLessonName() && !it.timetableBoldLessonName) FontWeight.Normal else FontWeight.Bold
					),
					lessonInfoStyle = TextStyle(
						fontSize = (if (it.hasTimetableLessonInfoFontSize() && it.timetableLessonInfoFontSize > 0) it.timetableLessonInfoFontSize else 11).sp
					),
					lessonInfoCentered = it.timetableCenteredLessonInfo,
					examOutlineEnabled = if (it.hasLessonOutlineExamEnable()) it.lessonOutlineExamEnable else true,
					irregularOutlineEnabled = if (it.hasLessonOutlineIrregularEnable()) it.lessonOutlineIrregularEnable else true,
					cancelledOutlineEnabled = if (it.hasLessonOutlineCancelledEnable()) it.lessonOutlineCancelledEnable else true,
					cancelledGlowEnabled = if (it.hasLessonCancelledGlowEnable()) it.lessonCancelledGlowEnable else true,
					cancelledGlowIntensity = if (it.hasLessonCancelledGlowIntensity()) it.lessonCancelledGlowIntensity.coerceIn(0f, 2f) else 1.0f,
					cancelledCrossOutEnabled = if (it.hasLessonCancelledCrossOutEnable()) it.lessonCancelledCrossOutEnable else true,
					outlineWidthPx = if (it.hasLessonOutlineWidthPx() && it.lessonOutlineWidthPx > 0) it.lessonOutlineWidthPx.coerceIn(2, 10) else 5,
					examOutlineColor = if (it.hasLessonOutlineExamColor() && it.lessonOutlineExamColor != 0) Color(it.lessonOutlineExamColor) else null,
					irregularOutlineColor = if (it.hasLessonOutlineIrregularColor() && it.lessonOutlineIrregularColor != 0) Color(it.lessonOutlineIrregularColor) else null,
					cancelledOutlineColor = if (it.hasLessonOutlineCancelledColor() && it.lessonOutlineCancelledColor != 0) Color(it.lessonOutlineCancelledColor) else null,
				)
			} ?: WeekViewEventStyle.default()
		)
	}.stateIn(
		viewModelScope,
		SharingStarted.WhileSubscribed(5_000),
		_uiState.value
	)

	init {
		combine(
			activeUser.filterNotNull(),
			userSettings.filterNotNull(),
		) { user, settings -> user to settings }
			.distinctUntilChangedBy { (user, settings) ->
				Triple(user.id, user.element, settings.timetablePersonalTimetable)
			}
			.onEach { (user, settings) ->
				val personalElement = if (settings.hasTimetablePersonalTimetable() && settings.timetablePersonalTimetable.elementId > 0L) {
					val pt = settings.timetablePersonalTimetable
					val ptType = ElementType.entries.getOrNull(pt.elementType)
					ptType?.let { type ->
						val key = ElementKey(pt.elementId.toLong(), type)
						elementRepository.getElement(key) ?: Element.basic(key)
					}
				} else {
					null
				}

				val elementFromArgs = if (elementId != null && elementType != null) {
					val key = ElementKey(elementId, elementType)
					elementRepository.getElement(key) ?: Element.basic(key)
				} else {
					null
				}

				val resolvedElement = elementFromArgs ?: personalElement ?: user.element
				runCatching {
					Log.d(
						TAG,
						"Resolved element for userId=${user.id}: elementId=${resolvedElement?.id} type=${resolvedElement?.type} isPersonal=${elementFromArgs == null}"
					)
				}

				_uiState.update {
					it.copy(
						currentElement = resolvedElement,
						currentElementIsPersonal = elementFromArgs == null
					)
				}
			}
			.launchIn(viewModelScope)

		combine(
			pageManager.filterNotNull(),
			userSettings.filterNotNull(),
		) { manager, settings -> manager to settings }
			.onEach { (manager, settings) ->
				manager.updateUserSettings(settings)
			}
			.launchIn(viewModelScope)

		combine(
			pageManager.filterNotNull(),
			activeUser.filterNotNull(),
		) { manager, user -> manager to user }
			.flatMapLatest { (manager, user) ->
				getHomework(user)
					.catch { emit(Result.success(emptyList())) }
					.map { result ->
						val hwList = result.getOrDefault(emptyList())
						val index = buildSet<Pair<Long, LocalDate>> {
							hwList.filter { !it.completed }.forEach { hw ->
								val subjId = hw.subject?.id ?: return@forEach
								add(subjId to hw.endDate)
								add(subjId to hw.startDate)
							}
						}
						manager to index
					}
			}
			.onEach { (manager, index) ->
				manager.updateHomeworkIndex(index)
			}
			.launchIn(viewModelScope)

		activeUser
			.filterNotNull()
			.distinctUntilChangedBy { it.id }
			.onEach { user ->
				_uiState.update { it.copy(userProfileImageUrl = it.userProfileImageUrls[user.id]) }
				val avatarUrl = runCatching { userProfileRepository.getProfileImageUrl(user) }.getOrNull()
				_uiState.update { state ->
					state.copy(
						userProfileImageUrl = avatarUrl ?: state.userProfileImageUrls[user.id],
						userProfileImageUrls = if (avatarUrl != null) {
							state.userProfileImageUrls + (user.id to avatarUrl)
						} else {
							state.userProfileImageUrls
						},
					)
				}
			}
			.launchIn(viewModelScope)

		userRepository.observeAllUsers()
			.distinctUntilChangedBy { users -> users.map { it.id } }
			.onEach { users ->
				if (users.isEmpty()) return@onEach
				val resolved = coroutineScope {
					users.map { u ->
						async {
							u.id to runCatching { userProfileRepository.getProfileImageUrl(u) }.getOrNull()
						}
					}.awaitAll()
				}.mapNotNull { (id, url) -> if (!url.isNullOrBlank()) id to url else null }.toMap()
				if (resolved.isNotEmpty()) {
					_uiState.update { state ->
						val activeId = state.user?.id
						state.copy(
							userProfileImageUrls = state.userProfileImageUrls + resolved,
							userProfileImageUrl = state.userProfileImageUrl ?: activeId?.let { resolved[it] },
						)
					}
				}
			}
			.launchIn(viewModelScope)

		holidays
			.onEach { list -> _uiState.update { it.copy(holidays = list) } }
			.launchIn(viewModelScope)

		setupTimeUpdates(clock)
		setupInitialLoading()
	}

	private fun setupTimeUpdates(clock: Clock) {
		viewModelScope.launch {
			while (true) {
				_uiState.update { it.copy(currentTime = clock.now()) }
				delay(60.seconds)
			}
		}
	}

	private var cacheWarmJob: Job? = null

	private fun scheduleCacheWarming(manager: TimetablePageManager, centerPage: Int, element: Element) {
		cacheWarmJob?.cancel()
		cacheWarmJob = viewModelScope.launch {
			delay(500L)
			manager.warmExtendedCache(centerPage, element)
		}
	}

	private fun setupInitialLoading() {
		combine(
			pageManager.filterNotNull(),
			_uiState.map { it.currentElement }.distinctUntilChangedBy { it?.let { e -> Triple(e.id, e.type, e.shortName) } }
		) { manager, element -> manager to element }
			.onEach { (manager, element) ->
				element?.let {
					runCatching {
						Log.d(TAG, "Initial preload triggered for page=${_uiState.value.currentPage} elementId=${it.id}")
					}
					val page = _uiState.value.currentPage
					manager.preloadPages(page, it, forceReloadAll = true)
					scheduleCacheWarming(manager, page, it)
				}
			}
			.launchIn(viewModelScope)
	}

	fun switchUser(user: User) = viewModelScope.launch {
		userRepository.switchUser(user.id)
	}

	fun editUsers() {
		// Handled by caller navigation callback
	}

	fun savePersonalTimetable(element: Element) = viewModelScope.launch {
		userSettingsDataSource.updateSettings {
			timetablePersonalTimetable = timetablePersonalTimetable.toBuilder()
				.setElementId(element.id)
				.setElementType(element.type.ordinal)
				.build()
		}
	}

	fun onPageChanged(page: Int) = viewModelScope.launch {
		_uiState.update { it.copy(currentPage = page) }
		pageManager.value?.let { manager ->
			_uiState.value.currentElement?.let { element ->
				runCatching { Log.d(TAG, "onPageChanged page=$page elementId=${element.id}") }
				manager.preloadPages(page, element)
				scheduleCacheWarming(manager, page, element)
			}
		}
	}

	fun onPageReload(page: Int) = viewModelScope.launch {
		pageManager.value?.let { manager ->
			_uiState.value.currentElement?.let { element ->
				runCatching { Log.d(TAG, "onPageReload page=$page elementId=${element.id}") }
				manager.loadPage(page, element, true)
			}
		}
	}

	fun retryCurrentPage() {
		onPageReload(_uiState.value.currentPage)
	}

	fun onZoom(zoomLevel: Float) = viewModelScope.launch {
		userSettingsDataSource.updateSettings {
			timetableZoomLevel = zoomLevel
		}
	}

	fun addCustomHomework(
		subject: Element?,
		startDate: LocalDate,
		endDate: LocalDate,
		text: String,
	) = viewModelScope.launch {
		val user = activeUser.value ?: return@launch
		customHomeworkRepository.addCustomHomework(user.id, subject, startDate, endDate, text)
		runCatching { homeworkNotificationService.syncHomeworkRemindersForUser(user) }
	}

	fun toggleCustomHomework(homeworkId: Long, completed: Boolean) = viewModelScope.launch {
		val user = activeUser.value ?: return@launch
		customHomeworkRepository.setCompleted(user.id, homeworkId, completed)
		runCatching { homeworkNotificationService.syncHomeworkRemindersForUser(user) }
	}

	fun deleteCustomHomework(homeworkId: Long) = viewModelScope.launch {
		val user = activeUser.value ?: return@launch
		customHomeworkRepository.deleteCustomHomework(user.id, homeworkId)
		runCatching { homeworkNotificationService.syncHomeworkRemindersForUser(user) }
	}

	fun togglePeriodLocallyCancelled(periodId: Long) = viewModelScope.launch {
		val user = activeUser.value ?: return@launch
		userSettingsDataSource.updateSettings(user.id) {
			val updated = locallyCancelledPeriodIdsList.toMutableSet()
			if (!updated.add(periodId)) {
				updated.remove(periodId)
			}
			clearLocallyCancelledPeriodIds()
			addAllLocallyCancelledPeriodIds(updated)
		}
		if (userSettings.value?.autoAlarmEnable == true) {
			runCatching { autoAlarmService.syncAlarmForUser(user) }
		}
	}

	fun hidePeriod(periodId: Long) = viewModelScope.launch {
		val user = activeUser.value ?: return@launch
		userSettingsDataSource.updateSettings(user.id) {
			val updated = hiddenPeriodIdsList.toMutableSet()
			updated.add(periodId)
			clearHiddenPeriodIds()
			addAllHiddenPeriodIds(updated)
		}
		if (userSettings.value?.autoAlarmEnable == true) {
			runCatching { autoAlarmService.syncAlarmForUser(user) }
		}
	}

	fun clearHiddenAndLocallyCancelledPeriods() = viewModelScope.launch {
		val user = activeUser.value ?: return@launch
		userSettingsDataSource.updateSettings(user.id) {
			clearHiddenPeriodIds()
			clearLocallyCancelledPeriodIds()
		}
		if (userSettings.value?.autoAlarmEnable == true) {
			runCatching { autoAlarmService.syncAlarmForUser(user) }
		}
	}

	companion object {
		private const val TAG = "TimetableViewModel"
	}
}

inline fun <T1, T2, T3, T4, T5, T6, R> combine(
	flow: Flow<T1>,
	flow2: Flow<T2>,
	flow3: Flow<T3>,
	flow4: Flow<T4>,
	flow5: Flow<T5>,
	flow6: Flow<T6>,
	crossinline transform: suspend (T1, T2, T3, T4, T5, T6) -> R
): Flow<R> {
	return kotlinx.coroutines.flow.combine(flow, flow2, flow3, flow4, flow5, flow6) { args: Array<*> ->
		@Suppress("UNCHECKED_CAST")
		transform(
			args[0] as T1,
			args[1] as T2,
			args[2] as T3,
			args[3] as T4,
			args[4] as T5,
			args[5] as T6,
		)
	}
}

data class TimetableUiState(
	val user: User? = null,
	val userProfileImageUrl: String? = null,
	val userProfileImageUrls: Map<Long, String> = emptyMap(),
	val userList: List<User> = emptyList(),
	val debug: Boolean = false,
	val title: String = "",
	val error: String? = null,
	val needsPersonalTimetable: Boolean = false,

	// Navigation (Drawer)
	val bookmarks: List<Element> = emptyList(),

	// Pager
	val currentPage: Int = 0,
	val currentTime: Instant,
	val pagerState: TimetablePageManager.PagerState = TimetablePageManager.PagerState(),

	// Timetable
	val currentElement: Element? = null,
	val currentElementIsPersonal: Boolean = false,

	// WeekView
	val eventStyle: WeekViewEventStyle = WeekViewEventStyle.default(),
	val colorScheme: WeekViewColorScheme = WeekViewColorScheme.default(),
	val hourList: List<TimeGridUnit> = emptyList(),
	val holidays: List<WeekViewHoliday> = emptyList(),
	val hideTimeStamps: Boolean = false,
	val zoomEnabled: Boolean = true,
	val zoomLevel: Float = 1f,
)
