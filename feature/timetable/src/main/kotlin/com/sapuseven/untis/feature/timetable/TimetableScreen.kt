package com.sapuseven.untis.feature.timetable

import android.os.Build
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sapuseven.untis.core.domain.navigation.FeatureRoute
import com.sapuseven.untis.core.domain.navigation.FeatureRouteItem
import com.sapuseven.untis.core.model.timetable.ElementType
import com.sapuseven.untis.core.model.timetable.Period
import com.sapuseven.untis.core.ui.branding.LocalAppBrand
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.branding.displayName
import com.sapuseven.untis.core.ui.common.LocalBackdrop
import com.sapuseven.untis.core.ui.common.LocalInAppTutorial
import com.sapuseven.untis.core.ui.common.UltraHaptic
import com.sapuseven.untis.core.ui.common.UltraOverlayHost
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.rememberUltraHaptics
import com.sapuseven.untis.core.ui.dev.DemoDataMasker
import com.sapuseven.untis.core.ui.dev.DeveloperStressCoordinator
import com.sapuseven.untis.core.ui.dev.LocalDemoMode
import com.sapuseven.untis.core.ui.functional.None
import com.sapuseven.untis.core.ui.functional.insetsPaddingValues
import com.sapuseven.untis.core.ui.glass.rememberLayerBackdrop
import com.sapuseven.untis.feature.timetable.details.PeriodDetailsBottomSheet
import com.sapuseven.untis.feature.timetable.drawer.TimetableDrawerViewModel
import com.sapuseven.untis.feature.timetable.weekview.WeekView
import com.sapuseven.untis.feature.timetable.weekview.WeekViewStyle
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toJavaLocalDate
import kotlinx.datetime.toLocalDateTime
import top.yukonga.miuix.kmp.basic.Scaffold
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun TimetableScreen(
	viewModel: TimetableViewModel = hiltViewModel(),
	drawerViewModel: TimetableDrawerViewModel = hiltViewModel(),
	featureRoutes: @Composable FeatureRoute.() -> List<FeatureRouteItem>,
	sharedTransitionScope: SharedTransitionScope,
	animatedVisibilityScope: AnimatedVisibilityScope,
	onNavigate: (Any) -> Unit,
	onUserListClick: () -> Unit,
	onElementClick: (id: Long?, type: ElementType?) -> Unit,
	@Suppress("UNUSED_PARAMETER")
	onPeriodDetails: (id: Long, type: ElementType, timetablePage: Int, periodIds: List<Long>, initialPeriod: Int) -> Unit,
	useExternalDock: Boolean = false,
	onRegisterReselectAction: ((() -> Unit)?) -> Unit = {},
) {
	val uiState by viewModel.uiState.collectAsStateWithLifecycle()
	val rawElements by viewModel.elements.collectAsStateWithLifecycle()
	val customHomeworks by viewModel.customHomeworks.collectAsStateWithLifecycle()
	val completedHomeworkIds by viewModel.completedHomeworkIds.collectAsStateWithLifecycle()
	val locallyCancelledPeriodIds by viewModel.locallyCancelledPeriodIds.collectAsStateWithLifecycle()
	val bookmarks by drawerViewModel.bookmarks.collectAsStateWithLifecycle()
	val appBrand = LocalAppBrand.current
	val isDark = LocalIsDarkTheme.current
	val isDemoMode = LocalDemoMode.current
	val elements = remember(rawElements, isDemoMode) {
		if (isDemoMode) DemoDataMasker.maskElementsMap(rawElements) else rawElements
	}
	val displayUserName = remember(uiState.user?.displayName, uiState.user?.id, isDemoMode) {
		if (isDemoMode) {
			DemoDataMasker.maskUserName(uiState.user?.displayName, uiState.user?.id ?: 0L)
		} else {
			uiState.user?.displayName.orEmpty()
		}
	}
	val brandDisplayName = appBrand.displayName()
	val topBarTitle = remember(uiState.title, uiState.currentElement, displayUserName, brandDisplayName, isDemoMode) {
		val currentEl = uiState.currentElement
		when {
			isDemoMode && currentEl != null -> DemoDataMasker.maskElement(currentEl).let { it.longName.ifBlank { it.shortName } }
			isDemoMode -> displayUserName.ifBlank { brandDisplayName }
			else -> uiState.title.ifBlank { brandDisplayName }
		}
	}
	val displayedEvents = remember(uiState.pagerState.events, isDemoMode, uiState.currentElement?.type) {
		if (!isDemoMode) {
			uiState.pagerState.events
		} else {
			val ctxType = uiState.currentElement?.type
			uiState.pagerState.events.mapValues { (_, list) ->
				list.map { event ->
					val maskedPeriod = event.data?.let { DemoDataMasker.maskPeriod(it) }
					if (maskedPeriod == null) {
						event
					} else {
						val topType = if (ctxType == ElementType.TEACHER) ElementType.CLASS else ElementType.TEACHER
						val bottomType = if (ctxType == ElementType.ROOM) ElementType.CLASS else ElementType.ROOM
						val newTop = maskedPeriod.elements.filter { it.type == topType }.joinToString(", ") { it.shortName }
						val newBottom = maskedPeriod.elements.filter { it.type == bottomType }.joinToString(", ") { it.shortName }
						event.copy(top = newTop, bottom = newBottom, data = maskedPeriod)
					}
				}
			}
		}
	}
	val scope = rememberCoroutineScope()
	val devState by DeveloperStressCoordinator.state.collectAsStateWithLifecycle()
	val performHaptic = rememberUltraHaptics()

	var jumpToTodaySignal by remember { mutableIntStateOf(0) }
	var manualResetVersions by remember { mutableStateOf<Map<Int, Map<String, Int>>>(emptyMap()) }
	var showElementPickerType by remember { mutableStateOf<ElementType?>(null) }
	var showBookmarksPicker by remember { mutableStateOf<ElementType?>(null) }
	var showSwitcherSheet by remember { mutableStateOf(false) }
	var showProfileSheet by remember { mutableStateOf(false) }
	var selectedPeriodSheet by remember { mutableStateOf<Pair<List<Period>, Int>?>(null) }
	val tutorialState = LocalInAppTutorial.current

	LaunchedEffect(showSwitcherSheet) {
		tutorialState?.onTimetableSwitcherVisibilityChanged(showSwitcherSheet)
	}

	LaunchedEffect(devState.timetableResetTesterActive) {
		if (!devState.timetableResetTesterActive) {
			manualResetVersions = emptyMap()
		}
	}

	DisposableEffect(useExternalDock) {
		if (useExternalDock) {
			onRegisterReselectAction {
				jumpToTodaySignal++
			}
		}
		onDispose {
			if (useExternalDock) onRegisterReselectAction(null)
		}
	}

	val mergedEventRefreshVersions = remember(uiState.pagerState.eventRefreshVersions, manualResetVersions) {
		if (manualResetVersions.isEmpty()) {
			uiState.pagerState.eventRefreshVersions
		} else {
			val merged = uiState.pagerState.eventRefreshVersions.toMutableMap()
			manualResetVersions.forEach { (page, overrides) ->
				val base = merged[page].orEmpty().toMutableMap()
				overrides.forEach { (k, v) -> base[k] = (base[k] ?: 0) + v }
				merged[page] = base
			}
			merged
		}
	}

	val timetableBackdrop = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
		rememberLayerBackdrop()
	} else {
		null
	}

	val routes = FeatureRoute.featureRoutes()

	val weekRangeSubtitle = remember(uiState.currentPage, viewModel.weekLogicService) {
		val (start, endExclusive) = viewModel.weekLogicService.dateRangeForPageIndex(uiState.currentPage)
		val end = endExclusive.minus(1, DateTimeUnit.DAY).toJavaLocalDate()
		val startJava = start.toJavaLocalDate()
		val sameMonth = startJava.month == end.month && startJava.year == end.year
		val monthDayFmt = DateTimeFormatter.ofPattern("MMM d")
		val yearFmt = DateTimeFormatter.ofPattern("yyyy")
		if (sameMonth) {
			"${startJava.format(monthDayFmt)} – ${end.dayOfMonth}, ${end.format(yearFmt)}"
		} else {
			"${startJava.format(monthDayFmt)} – ${end.format(monthDayFmt)}, ${end.format(yearFmt)}"
		}
	}

	val lastSyncLabel = stringResource(
		id = R.string.feature_timetable_last_refreshed,
		formatTimeDiff(uiState.pagerState.lastRefresh[uiState.currentPage]?.let {
			uiState.currentTime.epochSeconds - it.epochSeconds
		})
	)

	CompositionLocalProvider(LocalBackdrop provides timetableBackdrop) {
		UltraOverlayHost {
			Scaffold(
				popupHost = {},
				containerColor = UltraPalette.canvas(isDark),
				contentWindowInsets = WindowInsets.None
			) { innerPadding ->
				val insets = insetsPaddingValues()
				val dockClearance = remember(insets) { insets.calculateBottomPadding() + 92.dp }

				Box(
					modifier = Modifier
						.fillMaxSize()
						.padding(innerPadding)
				) {
					if (uiState.needsPersonalTimetable) {
						TimetableAnonymousPlaceholder(
							backdrop = timetableBackdrop,
							isDark = isDark,
							onSelectTimetable = {
								showElementPickerType = uiState.currentElement?.type ?: ElementType.CLASS
							},
						)
					} else {
						val onPageChangeCallback = remember<suspend (Int) -> Unit>(viewModel) {
							{ pageOffset -> viewModel.onPageChanged(pageOffset) }
						}
						val onReloadCallback = remember<suspend (Int) -> Unit>(viewModel) {
							{ pageOffset -> viewModel.onPageReload(pageOffset) }
						}
						val currentResetTesterActive by rememberUpdatedState(devState.timetableResetTesterActive)
						val currentDisplayedEvents by rememberUpdatedState(displayedEvents)
						val currentPageIndex by rememberUpdatedState(uiState.currentPage)
						val onItemClickCallback = remember<(List<Period>, Int) -> Unit> {
							{ periods, initialPeriod ->
								if (currentResetTesterActive) {
									val clicked = periods.getOrNull(initialPeriod) ?: periods.firstOrNull()
									if (clicked != null) {
										val pageEvents = currentDisplayedEvents[currentPageIndex].orEmpty()
										val matchingEvent = pageEvents.firstOrNull { ev ->
											ev.data === clicked || (ev.id != 0L && ev.id == clicked.id && ev.start.hour == clicked.startDateTime.hour && ev.start.minute == clicked.startDateTime.minute)
										}
										val key = matchingEvent?.let(::weekViewEventStableKey)
										if (key != null) {
											performHaptic(UltraHaptic.Tap)
											val existing = manualResetVersions[currentPageIndex].orEmpty()
											manualResetVersions = manualResetVersions + (
												currentPageIndex to (existing + (key to ((existing[key] ?: 0) + 1)))
											)
										}
									}
								} else if (periods.isNotEmpty()) {
									selectedPeriodSheet = periods to initialPeriod
								}
							}
						}
						val onZoomCallback = remember<suspend (Float) -> Unit>(viewModel) {
							{ zoomLevel -> viewModel.onZoom(zoomLevel) }
						}
						val currentTimeLocal = remember(uiState.currentTime) {
							uiState.currentTime.toLocalDateTime(TimeZone.currentSystemDefault())
						}
						WeekViewStyle(uiState.eventStyle) {
							WeekView(
								events = displayedEvents,
								holidays = uiState.holidays,
								pageRefreshVersions = uiState.pagerState.dataRefreshVersions,
								eventRefreshVersions = mergedEventRefreshVersions,
								loading = if (uiState.pagerState.isLoading) true else null,
								weekLogicService = viewModel.weekLogicService,
								backdrop = timetableBackdrop,
								onPageChange = onPageChangeCallback,
								onReload = onReloadCallback,
								onItemClick = onItemClickCallback,
								onZoom = onZoomCallback,
								currentTime = currentTimeLocal,
								startTime = uiState.hourList.firstOrNull()?.startTime ?: LocalTime(8, 0),
								endTime = uiState.hourList.lastOrNull()?.endTime ?: LocalTime(16, 0),
								endTimeOffset = dockClearance,
								initialScale = uiState.zoomLevel,
								enableZoomGesture = uiState.zoomEnabled,
								hourHeight = 74.dp,
								hourList = uiState.hourList,
								hideTimeStamps = uiState.hideTimeStamps,
								dividerWidth = 1f,
								colorScheme = uiState.colorScheme,
								jumpToTodaySignal = jumpToTodaySignal,
								sharedTransitionScope = sharedTransitionScope,
								animatedVisibilityScope = animatedVisibilityScope,
								modifier = Modifier.fillMaxSize(),
								topChromeHeader = { visibleStartDate, gutterWidth, onOpenDatePicker, weekdayStrip ->
									TimetableTopChromeHeader(
										topBarTitle = topBarTitle,
										weekRangeSubtitle = weekRangeSubtitle,
										displayUserName = displayUserName,
										userDisplayNameForContentDescription = uiState.user?.displayName,
										userProfileImageUrl = uiState.userProfileImageUrl ?: uiState.user?.id?.let { uiState.userProfileImageUrls[it] },
										isDemoMode = isDemoMode,
										isDark = isDark,
										visibleStartDate = visibleStartDate,
										gutterWidth = gutterWidth,
										isSwitcherOpen = showSwitcherSheet,
										onShowSwitcherSheet = { showSwitcherSheet = true },
										onShowElementPicker = {
											showElementPickerType = uiState.currentElement?.type ?: ElementType.CLASS
										},
										onShowProfileSheet = { showProfileSheet = true },
										onOpenDatePicker = onOpenDatePicker,
										weekdayStrip = weekdayStrip,
									)
								}
							) { startPadding ->
								val currentPageEvents = uiState.pagerState.events[uiState.currentPage]
								val pageError = uiState.error
								if (pageError != null && currentPageEvents.isNullOrEmpty() && !uiState.pagerState.isLoading) {
									TimetableErrorCard(
										pageError = pageError,
										startPadding = startPadding,
										backdrop = timetableBackdrop,
										isDark = isDark,
										showPersonalTimetableButton = !uiState.currentElementIsPersonal,
										onRetry = { viewModel.retryCurrentPage() },
										onSelectTimetable = {
											showElementPickerType = uiState.currentElement?.type ?: ElementType.CLASS
										},
										onOpenPersonalTimetable = { onElementClick(null, null) },
									)
								}

								TimetableJumpToTodayPill(
									visible = uiState.currentPage != 0 && !devState.timetableResetTesterActive,
									pageOffset = uiState.currentPage,
									backdrop = timetableBackdrop,
									isDark = isDark,
									onJumpToToday = { jumpToTodaySignal++ },
								)

								TimetableResetTesterBar(
									visible = devState.timetableResetTesterActive,
									backdrop = timetableBackdrop,
									isDark = isDark,
									onBlurAll = {
										performHaptic(UltraHaptic.Confirm)
										val pageKeys = displayedEvents[uiState.currentPage].orEmpty().map(::weekViewEventStableKey)
										if (pageKeys.isNotEmpty()) {
											val existing = manualResetVersions[uiState.currentPage].orEmpty().toMutableMap()
											pageKeys.forEach { k -> existing[k] = (existing[k] ?: 0) + 1 }
											manualResetVersions = manualResetVersions + (uiState.currentPage to existing)
										}
									},
									onDone = {
										performHaptic(UltraHaptic.Tap)
										DeveloperStressCoordinator.setTimetableResetTesterActive(false)
									},
								)

								if (!useExternalDock) {
									TimetableFloatingDock(
										routes = routes,
										currentPage = uiState.currentPage,
										backdrop = timetableBackdrop,
										onJumpToToday = { jumpToTodaySignal++ },
										onOpenSwitcherSheet = { showSwitcherSheet = true },
										onNavigate = onNavigate,
									)
								}
							}
						}
					}
				}

				val activeSheet = selectedPeriodSheet
				PeriodDetailsBottomSheet(
					show = activeSheet != null,
					periods = activeSheet?.first.orEmpty(),
					initialIndex = activeSheet?.second ?: 0,
					subjects = elements[ElementType.SUBJECT].orEmpty(),
					customHomeworks = customHomeworks,
					completedHomeworkIds = completedHomeworkIds,
					locallyCancelledPeriodIds = locallyCancelledPeriodIds,
					onDismiss = { selectedPeriodSheet = null },
					onElementClick = { element ->
						selectedPeriodSheet = null
						onElementClick(element.id, element.type)
					},
					onAddCustomHomework = { subject, startDate, endDate, text ->
						viewModel.addCustomHomework(subject, startDate, endDate, text)
					},
					onToggleCustomHomework = { hwId, completed ->
						viewModel.toggleCustomHomework(hwId, completed)
					},
					onDeleteCustomHomework = { hwId ->
						viewModel.deleteCustomHomework(hwId)
					},
					onTogglePeriodLocallyCancelled = { periodId ->
						viewModel.togglePeriodLocallyCancelled(periodId)
					},
					onHidePeriod = { periodId ->
						viewModel.hidePeriod(periodId)
						selectedPeriodSheet = selectedPeriodSheet?.let { (list, idx) ->
							val remaining = list.filterNot { it.id == periodId }
							if (remaining.isEmpty()) null
							else remaining to idx.coerceIn(0, remaining.lastIndex)
						}
					},
				)

				TimetableSwitcherSheet(
					show = showSwitcherSheet,
					isDark = isDark,
					isDemoMode = isDemoMode,
					currentElement = uiState.currentElement,
					currentElementIsPersonal = uiState.currentElementIsPersonal,
					bookmarks = bookmarks,
					lastSyncLabel = lastSyncLabel,
					getBookmarkDisplayName = { drawerViewModel.getBookmarkDisplayName(it) },
					onDismiss = { showSwitcherSheet = false },
					onSelectPersonal = { onElementClick(null, null) },
					onSelectBookmark = { bookmark ->
						scope.launch {
							onElementClick(bookmark.id, bookmark.type)
						}
					},
					onDeleteBookmark = { drawerViewModel.showBookmarkDeleteDialog(it) },
					onAddBookmark = { showBookmarksPicker = ElementType.CLASS },
					onOpenDirectory = { showElementPickerType = it },
				)

				TimetableProfileSheet(
					show = showProfileSheet,
					isDark = isDark,
					isDemoMode = isDemoMode,
					activeUser = uiState.user,
					userList = uiState.userList,
					userProfileImageUrls = uiState.userProfileImageUrls,
					onDismiss = { showProfileSheet = false },
					onSwitchUser = { viewModel.switchUser(it) },
					onManageUsers = {
						viewModel.editUsers()
						onUserListClick()
					},
				)
			}
		}
	}

	TimetablePickerOverlays(
		showElementPickerType = showElementPickerType,
		showBookmarksPicker = showBookmarksPicker,
		bookmarkToDelete = drawerViewModel.bookmarkDeleteDialog,
		elements = elements,
		hideTypeSelectionPersonal = uiState.user?.element == null,
		onDismissElementPicker = { showElementPickerType = null },
		onSelectElement = { picked ->
			if (picked != null && uiState.needsPersonalTimetable) {
				viewModel.savePersonalTimetable(picked)
			}
			onElementClick(picked?.id, picked?.type)
		},
		onDismissBookmarksPicker = { showBookmarksPicker = null },
		onAddBookmark = { drawerViewModel.onBookmarkAdd(it) },
		onDismissBookmarkDelete = { drawerViewModel.dismissBookmarkDeleteDialog() },
		onConfirmBookmarkDelete = { drawerViewModel.onBookmarkRemove(it) },
	)
}
