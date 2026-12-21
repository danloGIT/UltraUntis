package com.sapuseven.untis.navigation

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.sapuseven.untis.core.domain.navigation.FeatureRoute
import com.sapuseven.untis.core.model.timetable.ElementType
import com.sapuseven.untis.core.ui.common.LocalAnimationSpeedScale
import com.sapuseven.untis.core.ui.common.LocalBackdrop
import com.sapuseven.untis.core.ui.common.UltraDockItem
import com.sapuseven.untis.core.ui.common.UltraGlassFloatingDock
import com.sapuseven.untis.core.ui.common.UltraOverlayHost
import com.sapuseven.untis.core.ui.common.ultraDuration
import com.sapuseven.untis.core.ui.common.ultraSmoothSpring
import com.sapuseven.untis.core.ui.functional.bottomInsets
import com.sapuseven.untis.core.ui.glass.layerBackdrop
import com.sapuseven.untis.core.ui.glass.rememberLayerBackdrop
import com.sapuseven.untis.feature.infocenter.navigation.InfoCenterRoute
import com.sapuseven.untis.feature.infocenter.navigation.infoCenterRoute
import com.sapuseven.untis.feature.infocenter.navigation.infoCenterScreen
import com.sapuseven.untis.feature.login.navigation.WelcomeRoute
import com.sapuseven.untis.feature.login.navigation.loginScreen
import com.sapuseven.untis.feature.login.navigation.navigateToLoginDataInput
import com.sapuseven.untis.feature.roomfinder.navigation.roomFinderScreen
import com.sapuseven.untis.feature.settings.navigation.SettingsRoute
import com.sapuseven.untis.feature.settings.navigation.SettingsTransitionState
import com.sapuseven.untis.feature.settings.navigation.settingsRoute
import com.sapuseven.untis.feature.settings.navigation.settingsScreen
import com.sapuseven.untis.feature.timetable.R as TimetableR
import com.sapuseven.untis.feature.timetable.navigation.TimetableBaseRoute
import com.sapuseven.untis.feature.timetable.navigation.TimetableRoute
import com.sapuseven.untis.feature.timetable.navigation.navigateToPeriodDetails
import com.sapuseven.untis.feature.timetable.navigation.navigateToTimetable
import com.sapuseven.untis.feature.timetable.navigation.navigateToUserDelete
import com.sapuseven.untis.feature.timetable.navigation.periodDetailsScreen
import com.sapuseven.untis.feature.timetable.navigation.timetableScreen
import com.sapuseven.untis.feature.timetable.navigation.userListScreen
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.Date

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun AppNavHost(
	modifier: Modifier = Modifier,
	navController: NavHostController = rememberNavController(),
	startDestination: Any
) {
	val fluidEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
	val speedScale = LocalAnimationSpeedScale.current
	val currentSpeedScale by rememberUpdatedState(speedScale)
	val settingsTransitionState = remember { SettingsTransitionState() }
	val appBackdrop = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
		rememberLayerBackdrop()
	} else {
		null
	}

	val backStackEntry by navController.currentBackStackEntryAsState()
	val dest = backStackEntry?.destination
	val isOnTimetable = dest?.hasRoute<TimetableRoute>() == true
	val isOnInfoCenter = dest?.hasRoute<InfoCenterRoute>() == true
	val isOnSettingsHome = dest?.hasRoute<SettingsRoute.Categories>() == true
	val isInSettingsGraph = isOnSettingsHome ||
		dest?.hasRoute<SettingsRoute.General>() == true ||
		dest?.hasRoute<SettingsRoute.Styling>() == true ||
		dest?.hasRoute<SettingsRoute.Timetable>() == true ||
		dest?.hasRoute<SettingsRoute.Notifications>() == true ||
		dest?.hasRoute<SettingsRoute.About>() == true ||
		dest?.hasRoute<SettingsRoute.About.Contributors>() == true ||
		dest?.hasRoute<SettingsRoute.About.Libraries>() == true ||
		dest?.hasRoute<SettingsRoute.DeveloperSuite>() == true

	LaunchedEffect(isInSettingsGraph) {
		if (!isInSettingsGraph) {
			settingsTransitionState.finishClose()
		}
	}

	val hideDockForSettingsCollapse = settingsTransitionState.isTransitioning && settingsTransitionState.expandProgress > 0.30f
	val showDock = isOnTimetable || isOnInfoCenter || (isOnSettingsHome && !hideDockForSettingsCollapse)
	var previousMainTab by rememberSaveable { mutableIntStateOf(0) }
	LaunchedEffect(isOnTimetable, isOnSettingsHome) {
		if (isOnTimetable) previousMainTab = 0
		else if (isOnSettingsHome) previousMainTab = 2
	}

	var timetableReselectAction by remember { mutableStateOf<(() -> Unit)?>(null) }
	var infoCenterDockItems by remember { mutableStateOf<List<UltraDockItem>>(emptyList()) }
	var infoCenterSelectedIndex by remember { mutableIntStateOf(0) }
	var infoCenterOnSelect by remember { mutableStateOf<(Int) -> Unit>({}) }

	val timetableLabel = stringResource(id = TimetableR.string.feature_timetable_dock_schedule)
	val infoCenterItem = FeatureRoute.infoCenterRoute()
	val settingsItem = FeatureRoute.settingsRoute()
	val infoCenterLabel = stringResource(id = infoCenterItem.label)
	val settingsLabel = stringResource(id = settingsItem.label)

	val mainDockItems = remember(timetableLabel, infoCenterLabel, settingsLabel, infoCenterItem.icon, settingsItem.icon) {
		listOf(
			UltraDockItem(
				label = timetableLabel,
				showPressHighlight = false,
				icon = { tint ->
					Icon(
						imageVector = MiuixIcons.Glass.Date,
						contentDescription = timetableLabel,
						tint = tint,
						modifier = Modifier.size(20.dp),
					)
				},
			),
			UltraDockItem(
				label = infoCenterLabel,
				showPressHighlight = false,
				icon = { tint ->
					Icon(
						painter = painterResource(infoCenterItem.icon),
						contentDescription = infoCenterLabel,
						tint = tint,
						modifier = Modifier.size(20.dp),
					)
				},
			),
			UltraDockItem(
				label = settingsLabel,
				showPressHighlight = false,
				icon = { tint ->
					Icon(
						painter = painterResource(settingsItem.icon),
						contentDescription = settingsLabel,
						tint = tint,
						modifier = Modifier.size(20.dp),
					)
				},
			),
		)
	}

	val useInfoCenterDock = isOnInfoCenter && infoCenterDockItems.isNotEmpty()
	val activeDockGroupKey = if (useInfoCenterDock) "infocenter" else "main"
	val activeDockItems = if (useInfoCenterDock) infoCenterDockItems else mainDockItems
	val activeSelectedIndex = when {
		useInfoCenterDock -> infoCenterSelectedIndex
		isOnSettingsHome -> 2
		isOnInfoCenter -> 1
		else -> 0
	}

	val onMainDockSelect: (Int) -> Unit = { index ->
		when (index) {
			0 -> {
				if (isOnTimetable) {
					timetableReselectAction?.invoke()
				} else if (!navController.popBackStack<TimetableRoute>(inclusive = false)) {
					navController.navigateToTimetable { popUpTo(0) }
				}
			}
			1 -> {
				if (!isOnInfoCenter) {
					navController.navigate(InfoCenterRoute) {
						launchSingleTop = true
					}
				}
			}
			2 -> {
				if (!isOnSettingsHome) {
					navController.navigate(SettingsRoute) {
						popUpTo<TimetableRoute> { inclusive = false }
						launchSingleTop = true
					}
				}
			}
		}
	}

	val onBackFromInfoCenter: () -> Unit = {
		val targetTab = previousMainTab
		if (!navController.popBackStack()) {
			if (targetTab == 2) {
				navController.navigate(SettingsRoute) { launchSingleTop = true }
			} else {
				navController.navigateToTimetable { popUpTo(0) }
			}
		} else {
			val nowOnExpected = if (targetTab == 2) {
				navController.currentDestination?.hasRoute<SettingsRoute.Categories>() == true
			} else {
				navController.currentDestination?.hasRoute<TimetableRoute>() == true
			}
			if (!nowOnExpected) {
				if (targetTab == 2) {
					navController.navigate(SettingsRoute) { launchSingleTop = true }
				} else if (!navController.popBackStack<TimetableRoute>(inclusive = false)) {
					navController.navigateToTimetable { popUpTo(0) }
				}
			}
		}
	}

	CompositionLocalProvider(LocalBackdrop provides appBackdrop) {
		UltraOverlayHost(modifier = modifier) {
			Box(modifier = Modifier.fillMaxSize()) {
				Box(
					modifier = Modifier
						.fillMaxSize()
						.then(if (appBackdrop != null) Modifier.layerBackdrop(appBackdrop) else Modifier)
				) {
					SharedTransitionLayout {
						NavHost(
							modifier = Modifier.fillMaxSize(),
							navController = navController,
							startDestination = startDestination,
							enterTransition = {
								val isTopLevelSwitch = (targetState.destination.hasRoute<InfoCenterRoute>() ||
									targetState.destination.hasRoute<SettingsRoute.Categories>() ||
									targetState.destination.hasRoute<TimetableRoute>()) &&
									(initialState.destination.hasRoute<InfoCenterRoute>() ||
										initialState.destination.hasRoute<SettingsRoute.Categories>() ||
										initialState.destination.hasRoute<TimetableRoute>())
								if (isTopLevelSwitch) {
									fadeIn(tween(ultraDuration(220, speedScale), easing = fluidEasing))
								} else {
									fadeIn(tween(ultraDuration(260, speedScale), easing = fluidEasing)) +
										slideInHorizontally(tween(ultraDuration(320, speedScale), easing = fluidEasing)) { it }
								}
							},
							exitTransition = {
								val isTopLevelSwitch = (targetState.destination.hasRoute<InfoCenterRoute>() ||
									targetState.destination.hasRoute<SettingsRoute.Categories>() ||
									targetState.destination.hasRoute<TimetableRoute>()) &&
									(initialState.destination.hasRoute<InfoCenterRoute>() ||
										initialState.destination.hasRoute<SettingsRoute.Categories>() ||
										initialState.destination.hasRoute<TimetableRoute>())
								if (isTopLevelSwitch) {
									fadeOut(tween(ultraDuration(180, speedScale), easing = fluidEasing))
								} else {
									fadeOut(tween(ultraDuration(200, speedScale), easing = fluidEasing)) +
										scaleOut(tween(ultraDuration(320, speedScale), easing = fluidEasing), targetScale = 0.95f) +
										slideOutHorizontally(tween(ultraDuration(320, speedScale), easing = fluidEasing)) { -it / 4 }
								}
							},
							popEnterTransition = {
								val isTopLevelSwitch = (targetState.destination.hasRoute<InfoCenterRoute>() ||
									targetState.destination.hasRoute<SettingsRoute.Categories>() ||
									targetState.destination.hasRoute<TimetableRoute>()) &&
									(initialState.destination.hasRoute<InfoCenterRoute>() ||
										initialState.destination.hasRoute<SettingsRoute.Categories>() ||
										initialState.destination.hasRoute<TimetableRoute>())
								if (isTopLevelSwitch) {
									fadeIn(tween(ultraDuration(220, speedScale), easing = fluidEasing))
								} else {
									fadeIn(tween(ultraDuration(240, speedScale), easing = fluidEasing)) +
										scaleIn(tween(ultraDuration(320, speedScale), easing = fluidEasing), initialScale = 0.95f) +
										slideInHorizontally(tween(ultraDuration(320, speedScale), easing = fluidEasing)) { -it / 4 }
								}
							},
							popExitTransition = {
								val isTopLevelSwitch = (targetState.destination.hasRoute<InfoCenterRoute>() ||
									targetState.destination.hasRoute<SettingsRoute.Categories>() ||
									targetState.destination.hasRoute<TimetableRoute>()) &&
									(initialState.destination.hasRoute<InfoCenterRoute>() ||
										initialState.destination.hasRoute<SettingsRoute.Categories>() ||
										initialState.destination.hasRoute<TimetableRoute>())
								if (isTopLevelSwitch) {
									fadeOut(tween(ultraDuration(180, speedScale), easing = fluidEasing))
								} else {
									fadeOut(tween(ultraDuration(220, speedScale), easing = fluidEasing)) +
										slideOutHorizontally(tween(ultraDuration(300, speedScale), easing = fluidEasing)) { it }
								}
							},
						) {
							loginScreen(
								navController = navController,
								onComplete = {
									navController.navigateToTimetable { popUpTo(0) }
								}
							)

							timetableScreen(
								navController = navController,
								onElementClick = navController::navigateToTimetable,
								onPeriodDetails = navController::navigateToPeriodDetails,
								sharedTransitionScope = this@SharedTransitionLayout,
								useExternalDock = true,
								onRegisterReselectAction = { timetableReselectAction = it },
								featureRoutes = {
									listOf(
										infoCenterRoute(),
										settingsRoute(),
									)
								},
								userListDestination = {
									userListScreen(
										onBackClick = navController::popBackStack,
										onUserEdit = navController::navigateToLoginDataInput,
										onUserDelete = navController::navigateToUserDelete,
									)
								},
								periodDetailsDestination = {
									periodDetailsScreen(
										onBackClick = navController::popBackStack,
										onElementClick = navController::navigateToTimetable,
										sharedTransitionScope = this@SharedTransitionLayout,
									)
								}
							)

							infoCenterScreen(
								navController = navController,
								onBackClick = onBackFromInfoCenter,
								onRoomClick = { navController.navigateToTimetable(it, ElementType.ROOM) },
								useExternalDock = true,
								onDockTabsChanged = { items, selected, onSelect ->
									infoCenterDockItems = items
									infoCenterSelectedIndex = selected
									infoCenterOnSelect = onSelect
								},
							)

							roomFinderScreen(
								navController = navController,
								onRoomClick = { navController.navigateToTimetable(it, ElementType.ROOM) }
							)

							settingsScreen(
								navController = navController,
								transitionState = settingsTransitionState,
								getSpeedScale = { currentSpeedScale },
								onLaunchTimetableStressTest = {
									if (!navController.popBackStack(TimetableBaseRoute, inclusive = false)) {
										navController.navigateToTimetable { launchSingleTop = true }
									}
								},
								onLaunchInfoCenterStressTest = {
									navController.navigate(InfoCenterRoute) { launchSingleTop = true }
								},
								onRestartWelcome = {
									navController.navigate(WelcomeRoute) { launchSingleTop = true }
								},
							)
						}
					}
				}

				AnimatedVisibility(
					visible = showDock,
					enter = slideInVertically(ultraSmoothSpring(speedScale)) { it } + fadeIn(tween(ultraDuration(180, speedScale))),
					exit = slideOutVertically(tween(ultraDuration(200, speedScale), easing = fluidEasing)) { it } + fadeOut(tween(ultraDuration(160, speedScale))),
					modifier = Modifier
						.align(Alignment.BottomCenter)
						.fillMaxWidth()
				) {
					UltraGlassFloatingDock(
						items = activeDockItems,
						selectedIndex = activeSelectedIndex,
						onSelect = { idx ->
							if (useInfoCenterDock) infoCenterOnSelect(idx) else onMainDockSelect(idx)
						},
						backdrop = appBackdrop,
						dockGroupKey = activeDockGroupKey,
						modifier = Modifier
							.fillMaxWidth()
							.bottomInsets()
							.padding(horizontal = 16.dp, vertical = 12.dp),
					)
				}
			}
		}
	}
}
