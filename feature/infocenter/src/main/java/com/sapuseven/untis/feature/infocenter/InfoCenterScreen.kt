package com.sapuseven.untis.feature.infocenter

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.sapuseven.untis.core.ui.animation.fullscreenDialogAnimationEnter
import com.sapuseven.untis.core.ui.animation.fullscreenDialogAnimationExit
import com.sapuseven.untis.core.ui.common.LocalAnimationSpeedScale
import com.sapuseven.untis.core.ui.common.LocalBackdrop
import com.sapuseven.untis.core.ui.common.UltraDockItem
import com.sapuseven.untis.core.ui.common.UltraGlassFloatingDock
import com.sapuseven.untis.core.ui.common.UltraGlassIconButton
import com.sapuseven.untis.core.ui.common.UltraGlassScaffold
import com.sapuseven.untis.core.ui.common.UltraGlassTopAppBar
import com.sapuseven.untis.core.ui.common.ultraDuration
import com.sapuseven.untis.core.ui.common.ultraSpring
import com.sapuseven.untis.core.ui.functional.None
import com.sapuseven.untis.core.ui.functional.bottomInsets
import com.sapuseven.untis.feature.infocenter.navigation.InfoCenterRoute
import com.sapuseven.untis.feature.infocenter.navigation.infoCenterPages
import com.sapuseven.untis.feature.infocenter.navigation.navigateToInfoCenterAbsences
import com.sapuseven.untis.feature.infocenter.navigation.navigateToInfoCenterEvents
import com.sapuseven.untis.feature.infocenter.navigation.navigateToInfoCenterMessages
import com.sapuseven.untis.feature.infocenter.navigation.navigateToInfoCenterOfficeHours
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.Back
import top.yukonga.miuix.kmp.icon.glass.Filter
import top.yukonga.miuix.kmp.icon.glass.Refresh
import top.yukonga.miuix.kmp.theme.MiuixTheme

internal val LocalInfoCenterContentPadding = compositionLocalOf { PaddingValues(0.dp) }
internal val LocalInfoCenterScrollBehavior = compositionLocalOf<ScrollBehavior?> { null }

private data class InfoCenterTab(
	val route: Any,
	@DrawableRes val icon: Int,
	@DrawableRes val iconActive: Int,
	@StringRes val label: Int,
	val navigate: () -> Unit,
)

@Composable
fun InfoCenterScreen(
	viewModel: InfoCenterViewModel = hiltViewModel(),
	bottomNavController: NavHostController = rememberNavController(),
	onBackClick: () -> Unit,
) {
	var absenceFilterDialog by rememberSaveable { mutableStateOf(false) }

	val currentRoute by bottomNavController.currentBackStackEntryAsState()
	val showAbsences by viewModel.shouldShowAbsences.collectAsState()
	val showOfficeHours by viewModel.shouldShowOfficeHours.collectAsState()

	fun <T : Any> isCurrentRoute(route: T) =
		currentRoute?.destination?.route == route::class.qualifiedName

	val tabs = buildList {
		add(
			InfoCenterTab(
				route = InfoCenterRoute.Messages,
				icon = R.drawable.feature_infocenter_messages,
				iconActive = R.drawable.feature_infocenter_messages_active,
				label = R.string.feature_infocenter_page_messagesofday,
				navigate = bottomNavController::navigateToInfoCenterMessages
			)
		)
		add(
			InfoCenterTab(
				route = InfoCenterRoute.Events,
				icon = R.drawable.feature_infocenter_events,
				iconActive = R.drawable.feature_infocenter_events_active,
				label = R.string.feature_infocenter_page_events,
				navigate = bottomNavController::navigateToInfoCenterEvents
			)
		)
		if (showAbsences) {
			add(
				InfoCenterTab(
					route = InfoCenterRoute.Absences,
					icon = R.drawable.feature_infocenter_absences,
					iconActive = R.drawable.feature_infocenter_absences_active,
					label = R.string.feature_infocenter_page_absences,
					navigate = bottomNavController::navigateToInfoCenterAbsences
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
					navigate = bottomNavController::navigateToInfoCenterOfficeHours
				)
			)
		}
	}

	val selectedIndex = tabs.indexOfFirst { isCurrentRoute(it.route) }.coerceAtLeast(0)
	val speedScale = LocalAnimationSpeedScale.current
	val density = LocalDensity.current
	val layoutDirection = LocalLayoutDirection.current
	var topBarHeightPx by remember { mutableIntStateOf(0) }
	var bottomBarHeightPx by remember { mutableIntStateOf(0) }
	val statusBarTop = WindowInsets.statusBars.union(WindowInsets.displayCutout)
		.asPaddingValues().calculateTopPadding()
	val navBarBottom = WindowInsets.navigationBars.union(WindowInsets.ime)
		.asPaddingValues().calculateBottomPadding()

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
						UltraGlassIconButton(onClick = viewModel::refreshAll) {
							Icon(
								imageVector = MiuixIcons.Glass.Refresh,
								contentDescription = null,
								tint = MiuixTheme.colorScheme.onSurface
							)
						}
						AnimatedVisibility(
							visible = isCurrentRoute(InfoCenterRoute.Absences),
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
			Box(
				modifier = Modifier
					.fillMaxWidth()
					.onSizeChanged { bottomBarHeightPx = it.height }
			) {
				UltraGlassFloatingDock(
					items = dockItems,
					selectedIndex = selectedIndex,
					onSelect = { idx -> tabs.getOrNull(idx)?.navigate?.invoke() },
					backdrop = LocalBackdrop.current,
					modifier = Modifier
						.fillMaxWidth()
						.bottomInsets()
						.padding(horizontal = 16.dp, vertical = 12.dp),
				)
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
		) {
			NavHost(
				navController = bottomNavController,
				startDestination = InfoCenterRoute.Messages,
				enterTransition = {
					val forward = infoCenterRouteOrder(targetState.destination.route) >= infoCenterRouteOrder(initialState.destination.route)
					val sign = if (forward) 1 else -1
					fadeIn(tween(ultraDuration(230, speedScale), easing = FastOutSlowInEasing)) +
						slideInHorizontally(tween(ultraDuration(260, speedScale), easing = FastOutSlowInEasing)) { sign * it / 6 } +
						scaleIn(tween(ultraDuration(260, speedScale), easing = FastOutSlowInEasing), initialScale = 0.97f)
				},
				exitTransition = {
					val forward = infoCenterRouteOrder(targetState.destination.route) >= infoCenterRouteOrder(initialState.destination.route)
					val sign = if (forward) -1 else 1
					fadeOut(tween(ultraDuration(170, speedScale), easing = FastOutSlowInEasing)) +
						slideOutHorizontally(tween(ultraDuration(200, speedScale), easing = FastOutSlowInEasing)) { sign * it / 10 }
				},
				popEnterTransition = {
					val forward = infoCenterRouteOrder(targetState.destination.route) >= infoCenterRouteOrder(initialState.destination.route)
					val sign = if (forward) 1 else -1
					fadeIn(tween(ultraDuration(230, speedScale), easing = FastOutSlowInEasing)) +
						slideInHorizontally(tween(ultraDuration(260, speedScale), easing = FastOutSlowInEasing)) { sign * it / 6 } +
						scaleIn(tween(ultraDuration(260, speedScale), easing = FastOutSlowInEasing), initialScale = 0.97f)
				},
				popExitTransition = {
					val forward = infoCenterRouteOrder(targetState.destination.route) >= infoCenterRouteOrder(initialState.destination.route)
					val sign = if (forward) -1 else 1
					fadeOut(tween(ultraDuration(170, speedScale), easing = FastOutSlowInEasing)) +
						slideOutHorizontally(tween(ultraDuration(200, speedScale), easing = FastOutSlowInEasing)) { sign * it / 10 }
				},
			) {
				infoCenterPages(sharedViewModel = viewModel)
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

private fun infoCenterRouteOrder(route: String?): Int = when (route) {
	InfoCenterRoute.Messages::class.qualifiedName -> 0
	InfoCenterRoute.Events::class.qualifiedName -> 1
	InfoCenterRoute.Absences::class.qualifiedName -> 2
	InfoCenterRoute.OfficeHours::class.qualifiedName -> 3
	else -> 0
}
