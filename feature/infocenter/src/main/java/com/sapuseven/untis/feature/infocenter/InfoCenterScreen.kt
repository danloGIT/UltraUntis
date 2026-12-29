package com.sapuseven.untis.feature.infocenter

import androidx.activity.compose.PredictiveBackHandler
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.sapuseven.untis.core.ui.animation.fullscreenDialogAnimationEnter
import com.sapuseven.untis.core.ui.animation.fullscreenDialogAnimationExit
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.LocalAnimationSpeedScale
import com.sapuseven.untis.core.ui.common.LocalBackdrop
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraDockItem
import com.sapuseven.untis.core.ui.common.UltraGlassFloatingDock
import com.sapuseven.untis.core.ui.common.UltraGlassIconButton
import com.sapuseven.untis.core.ui.common.UltraGlassScaffold
import com.sapuseven.untis.core.ui.common.UltraGlassTopAppBar
import com.sapuseven.untis.core.ui.common.UltraHaptic
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.computeOHealthPredictiveSway
import com.sapuseven.untis.core.ui.common.oHealthCardOpenProgressSpring
import com.sapuseven.untis.core.ui.common.rememberUltraHaptics
import com.sapuseven.untis.core.ui.common.ultraDuration
import com.sapuseven.untis.core.ui.common.ultraSpring
import kotlinx.coroutines.coroutineScope
import com.sapuseven.untis.core.ui.functional.None
import com.sapuseven.untis.core.ui.functional.bottomInsets
import com.sapuseven.untis.feature.infocenter.navigation.InfoCenterRoute
import com.sapuseven.untis.feature.infocenter.pages.InfoCenterAbsences
import com.sapuseven.untis.feature.infocenter.pages.InfoCenterEvents
import com.sapuseven.untis.feature.infocenter.pages.InfoCenterOfficeHours
import com.sapuseven.untis.feature.infocenter.pages.messages.InfoCenterMessages
import com.sapuseven.untis.feature.infocenter.pages.messages.MessagesUiState
import com.sapuseven.untis.feature.roomfinder.RoomFinderEmbeddedContent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.Add
import top.yukonga.miuix.kmp.icon.glass.Back
import top.yukonga.miuix.kmp.icon.glass.Filter
import top.yukonga.miuix.kmp.icon.glass.Refresh
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal val LocalInfoCenterContentPadding = compositionLocalOf { PaddingValues(0.dp) }
internal val LocalInfoCenterScrollBehavior = compositionLocalOf<ScrollBehavior?> { null }
internal val LocalInfoCenterScrollToTopSignal = compositionLocalOf { 0 }

private data class InfoCenterTab(
	val route: Any,
	@DrawableRes val icon: Int,
	@DrawableRes val iconActive: Int,
	@StringRes val label: Int,
)

@Composable
fun InfoCenterScreen(
	viewModel: InfoCenterViewModel = hiltViewModel(),
	@Suppress("UNUSED_PARAMETER") bottomNavController: NavHostController = rememberNavController(),
	onBackClick: () -> Unit,
	onRoomClick: (id: Long) -> Unit = {},
	useExternalDock: Boolean = false,
	showFreeRoomsTab: Boolean = true,
	onDockTabsChanged: (items: List<UltraDockItem>, selectedIndex: Int, onSelect: (Int) -> Unit) -> Unit = { _, _, _ -> },
) {
	var absenceFilterDialog by rememberSaveable { mutableStateOf(false) }
	var showFreeRoomsPicker by rememberSaveable { mutableStateOf(false) }
	val scope = rememberCoroutineScope()
	val performHaptic = rememberUltraHaptics()

	val showAbsences by viewModel.shouldShowAbsences.collectAsState()
	val showOfficeHours by viewModel.shouldShowOfficeHours.collectAsState()
	val messagesState by viewModel.messagesState.collectAsStateWithLifecycle()
	val isViewingMessageDetails = messagesState is MessagesUiState.Details

	val tabs = remember(showAbsences, showOfficeHours, showFreeRoomsTab) {
		buildList {
			add(
				InfoCenterTab(
					route = InfoCenterRoute.Messages,
					icon = R.drawable.feature_infocenter_messages,
					iconActive = R.drawable.feature_infocenter_messages_active,
					label = R.string.feature_infocenter_page_messagesofday,
				)
			)
			add(
				InfoCenterTab(
					route = InfoCenterRoute.Events,
					icon = R.drawable.feature_infocenter_events,
					iconActive = R.drawable.feature_infocenter_events_active,
					label = R.string.feature_infocenter_page_events,
				)
			)
			if (showFreeRoomsTab) {
				add(
					InfoCenterTab(
						route = InfoCenterRoute.FreeRooms,
						icon = com.sapuseven.untis.feature.roomfinder.R.drawable.feature_roomfinder_nav_icon,
						iconActive = com.sapuseven.untis.feature.roomfinder.R.drawable.feature_roomfinder_nav_icon,
						label = com.sapuseven.untis.feature.roomfinder.R.string.feature_roomfinder_title,
					)
				)
			}
			if (showAbsences) {
				add(
					InfoCenterTab(
						route = InfoCenterRoute.Absences,
						icon = R.drawable.feature_infocenter_absences,
						iconActive = R.drawable.feature_infocenter_absences_active,
						label = R.string.feature_infocenter_page_absences,
					)
				)
			}
			if (showOfficeHours) {
				add(
					InfoCenterTab(
						route = InfoCenterRoute.OfficeHours,
						icon = R.drawable.feature_infocenter_officehours,
						iconActive = R.drawable.feature_infocenter_officehours_active,
						label = R.string.feature_infocenter_page_officehours,
					)
				)
			}
		}
	}

	val pagerState = rememberPagerState(initialPage = 0) { tabs.size }
	val selectedIndex = pagerState.currentPage.coerceIn(0, (tabs.size - 1).coerceAtLeast(0))
	val activeRoute = tabs.getOrNull(selectedIndex)?.route

	var initialSettled by remember { mutableStateOf(true) }
	LaunchedEffect(pagerState.settledPage) {
		if (initialSettled) {
			initialSettled = false
		} else {
			performHaptic(UltraHaptic.Tick)
		}
	}

	var scrollToTopSignal by remember { mutableIntStateOf(0) }
	val speedScale = LocalAnimationSpeedScale.current
	val density = LocalDensity.current
	val predictiveBackProgress = remember { Animatable(0f) }
	val swayX = remember { Animatable(0f) }
	val swayY = remember { Animatable(0f) }
	val swayRot = remember { Animatable(0f) }
	val swayScale = remember { Animatable(1f) }
	var containerWidthPx by remember { mutableFloatStateOf(1080f) }
	val maxSwayYPx = with(density) { 38.dp.toPx() }

	PredictiveBackHandler(enabled = !isViewingMessageDetails) { progressFlow ->
		var initialTouchY: Float? = null
		try {
			progressFlow.collect { backEvent ->
				val startY = initialTouchY ?: backEvent.touchY.also { initialTouchY = it }
				val sway = computeOHealthPredictiveSway(
					backProgress = backEvent.progress,
					swipeEdge = backEvent.swipeEdge,
					touchDeltaY = backEvent.touchY - startY,
					containerWidthPx = containerWidthPx,
					maxSwayYPx = maxSwayYPx,
				)
				predictiveBackProgress.snapTo(backEvent.progress.coerceIn(0f, 1f))
				swayX.snapTo(sway.offsetX)
				swayY.snapTo(sway.offsetY)
				swayRot.snapTo(sway.rotationZ)
				swayScale.snapTo(sway.scale)
			}
			onBackClick()
		} catch (_: CancellationException) {
			val springSpec = oHealthCardOpenProgressSpring(speedScale)
			coroutineScope {
				launch { swayX.animateTo(0f, springSpec) }
				launch { swayY.animateTo(0f, springSpec) }
				launch { swayRot.animateTo(0f, springSpec) }
				launch { swayScale.animateTo(1f, springSpec) }
				predictiveBackProgress.animateTo(0f, springSpec)
			}
		}
	}

	val handleDockTabSelect: (Int) -> Unit = { idx ->
		if (idx in tabs.indices) {
			if (idx == selectedIndex) {
				if (activeRoute == InfoCenterRoute.Messages && isViewingMessageDetails) {
					viewModel.onMessageDismiss()
				} else {
					scrollToTopSignal++
				}
			} else {
				scope.launch { pagerState.animateScrollToPage(idx) }
			}
		}
	}

	val dockItems = tabs.mapIndexed { idx, tab ->
		val iconRes = if (idx == selectedIndex) tab.iconActive else tab.icon
		val labelText = stringResource(tab.label)
		UltraDockItem(
			label = labelText,
			icon = { tint ->
				Icon(
					painter = painterResource(id = iconRes),
					contentDescription = labelText,
					tint = tint,
					modifier = Modifier.size(20.dp),
				)
			},
		)
	}
	if (useExternalDock) {
		SideEffect {
			onDockTabsChanged(dockItems, selectedIndex, handleDockTabSelect)
		}
	}
	val layoutDirection = LocalLayoutDirection.current
	var topBarHeightPx by remember { mutableIntStateOf(0) }
	var bottomBarHeightPx by remember { mutableIntStateOf(0) }
	val statusBarTop = WindowInsets.statusBars.union(WindowInsets.displayCutout)
		.asPaddingValues().calculateTopPadding()
	val navBarBottom = WindowInsets.navigationBars.union(WindowInsets.ime)
		.asPaddingValues().calculateBottomPadding()

	val isDark = LocalIsDarkTheme.current
	Box(
		modifier = Modifier
			.fillMaxSize()
			.background(UltraPalette.canvas(isDark))
			.onSizeChanged { containerWidthPx = it.width.toFloat().coerceAtLeast(1f) }
	) {
	Box(
		modifier = Modifier
			.fillMaxSize()
			.graphicsLayer {
				val p = predictiveBackProgress.value
				if (p > 0.001f) {
					val eased = 1f - (1f - p) * (1f - p)
					val s = swayScale.value
					scaleX = s
					scaleY = s
					translationX = swayX.value
					translationY = swayY.value
					rotationZ = swayRot.value
					transformOrigin = TransformOrigin(0.5f, 0.55f)
					clip = true
					shape = SquircleShape((36f * eased).dp)
				}
			}
	) {
	UltraGlassScaffold(
		topBar = {
			Box(
				modifier = Modifier
					.fillMaxWidth()
					.onSizeChanged { topBarHeightPx = it.height }
			) {
				UltraGlassTopAppBar(
					title = stringResource(id = R.string.feature_infocenter_title),
					expandable = false,
					navigationIcon = {
						UltraGlassIconButton(onClick = onBackClick) {
							Icon(
								imageVector = MiuixIcons.Glass.Back,
								contentDescription = stringResource(id = com.sapuseven.untis.core.ui.R.string.all_back),
								tint = MiuixTheme.colorScheme.onSurface
							)
						}
					},
					actions = {
						AnimatedVisibility(
							visible = activeRoute == InfoCenterRoute.FreeRooms,
							enter = fadeIn(tween(ultraDuration(200, speedScale))) +
								scaleIn(ultraSpring(dampingRatio = 0.70f, baseStiffness = 450f, speedScale = speedScale), initialScale = 0.8f),
							exit = fadeOut(tween(ultraDuration(140, speedScale))) +
								scaleOut(tween(ultraDuration(140, speedScale)), targetScale = 0.8f),
						) {
							UltraGlassIconButton(onClick = { showFreeRoomsPicker = true }) {
								Icon(
									imageVector = MiuixIcons.Glass.Add,
									contentDescription = stringResource(id = com.sapuseven.untis.core.ui.R.string.all_add),
									tint = MiuixTheme.colorScheme.onSurface
								)
							}
						}
						UltraGlassIconButton(onClick = viewModel::refreshAll) {
							Icon(
								imageVector = MiuixIcons.Glass.Refresh,
								contentDescription = null,
								tint = MiuixTheme.colorScheme.onSurface
							)
						}
						AnimatedVisibility(
							visible = activeRoute == InfoCenterRoute.Absences,
							enter = fadeIn(tween(ultraDuration(200, speedScale))) +
								scaleIn(ultraSpring(dampingRatio = 0.70f, baseStiffness = 450f, speedScale = speedScale), initialScale = 0.8f),
							exit = fadeOut(tween(ultraDuration(140, speedScale))) +
								scaleOut(tween(ultraDuration(140, speedScale)), targetScale = 0.8f),
						) {
							UltraGlassIconButton(onClick = { absenceFilterDialog = true }) {
								Icon(
									imageVector = MiuixIcons.Glass.Filter,
									contentDescription = null,
									tint = MiuixTheme.colorScheme.onSurface
								)
							}
						}
					}
				)
			}
		},
		bottomBar = {
			if (!useExternalDock) {
				Box(
					modifier = Modifier
						.fillMaxWidth()
						.onSizeChanged { bottomBarHeightPx = it.height }
				) {
					UltraGlassFloatingDock(
						items = dockItems,
						selectedIndex = selectedIndex,
						onSelect = handleDockTabSelect,
						backdrop = LocalBackdrop.current,
						dockGroupKey = "infocenter",
						modifier = Modifier
							.fillMaxWidth()
							.bottomInsets()
							.padding(horizontal = 16.dp, vertical = 12.dp),
					)
				}
			}
		},
		contentWindowInsets = WindowInsets.None
	) { innerPadding ->
		val measuredTopBarDp = with(density) { topBarHeightPx.toDp() }
		val measuredBottomBarDp = with(density) { bottomBarHeightPx.toDp() }
		val resolvedPadding = PaddingValues(
			start = innerPadding.calculateStartPadding(layoutDirection),
			top = maxOf(innerPadding.calculateTopPadding(), measuredTopBarDp, statusBarTop + 56.dp),
			end = innerPadding.calculateEndPadding(layoutDirection),
			bottom = maxOf(innerPadding.calculateBottomPadding(), measuredBottomBarDp, navBarBottom + 86.dp),
		)
		CompositionLocalProvider(
			LocalInfoCenterContentPadding provides resolvedPadding,
			LocalInfoCenterScrollBehavior provides null,
			LocalInfoCenterScrollToTopSignal provides scrollToTopSignal,
		) {
			HorizontalPager(
				state = pagerState,
				beyondViewportPageCount = 1,
				userScrollEnabled = !isViewingMessageDetails,
				key = { page -> tabs[page].route::class.qualifiedName ?: page.toString() },
				modifier = Modifier.fillMaxSize(),
			) { page ->
				when (tabs.getOrNull(page)?.route) {
					InfoCenterRoute.Messages -> InfoCenterMessages(viewModel)
					InfoCenterRoute.Events -> {
						val state by viewModel.eventsState.collectAsStateWithLifecycle()
						val subjects by viewModel.subjects.collectAsStateWithLifecycle()
						val homeworkStats by viewModel.homeworkStats.collectAsStateWithLifecycle()
						InfoCenterEvents(
							uiState = state,
							subjects = subjects,
							homeworkStats = homeworkStats,
							onAddCustomHomework = viewModel::addCustomHomework,
							onToggleCustomHomework = viewModel::toggleCustomHomework,
							onDeleteCustomHomework = viewModel::deleteCustomHomework,
							onRetry = viewModel::refreshAll,
						)
					}
					InfoCenterRoute.FreeRooms -> {
						RoomFinderEmbeddedContent(
							contentPadding = resolvedPadding,
							showElementPicker = showFreeRoomsPicker,
							onShowElementPickerChange = { showFreeRoomsPicker = it },
							onRoomClick = onRoomClick,
						)
					}
					InfoCenterRoute.Absences -> {
						val state by viewModel.absencesState.collectAsStateWithLifecycle()
						InfoCenterAbsences(state, onRetry = viewModel::refreshAll)
					}
					InfoCenterRoute.OfficeHours -> {
						val state by viewModel.officeHoursState.collectAsStateWithLifecycle()
						InfoCenterOfficeHours(state, onRetry = viewModel::refreshAll)
					}
					else -> Unit
				}
			}
		}
	}
	}
	}

	AnimatedVisibility(
		visible = absenceFilterDialog,
		enter = fullscreenDialogAnimationEnter(),
		exit = fullscreenDialogAnimationExit()
	) {
		// Reserved for AbsenceFilterDialog
	}
}
