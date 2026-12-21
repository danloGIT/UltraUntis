package com.sapuseven.untis.feature.settings.navigation

import androidx.annotation.StringRes
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.compose.navigation
import androidx.navigation.toRoute
import com.sapuseven.untis.core.domain.navigation.FeatureRoute
import com.sapuseven.untis.core.domain.navigation.FeatureRouteDsl
import com.sapuseven.untis.core.domain.navigation.FeatureRouteItem
import com.sapuseven.untis.core.ui.common.LocalUltraGlowSurfaceEnabled
import com.sapuseven.untis.core.ui.common.ultraDuration
import com.sapuseven.untis.feature.settings.R
import com.sapuseven.untis.feature.settings.SettingsCategoryScreen
import com.sapuseven.untis.feature.settings.fragments.SettingsCategoryAbout
import com.sapuseven.untis.feature.settings.fragments.SettingsCategoryAboutContributors
import com.sapuseven.untis.feature.settings.fragments.SettingsCategoryAboutLibraries
import com.sapuseven.untis.feature.settings.fragments.SettingsCategoryDeveloper
import com.sapuseven.untis.feature.settings.fragments.SettingsCategoryGeneral
import com.sapuseven.untis.feature.settings.fragments.SettingsCategoryNotifications
import com.sapuseven.untis.feature.settings.fragments.SettingsCategoryStyling
import com.sapuseven.untis.feature.settings.fragments.SettingsCategoryTimetable
import kotlinx.serialization.Serializable

@Stable
class SettingsTransitionState {
	var activeRouteKey by mutableStateOf<String?>(null)
	var activeOriginSlotKey by mutableStateOf<String?>(null)
	var originBounds by mutableStateOf<Rect?>(null)
	var originCornerRadius by mutableStateOf(14.dp)
	var originPreview by mutableStateOf<(@Composable () -> Unit)?>(null)
	var expandProgress by mutableFloatStateOf(0f)
	var isTransitioning by mutableStateOf(false)

	fun startTransition(
		routeKey: String,
		originSlotKey: String,
		bounds: Rect?,
		cornerRadius: Dp = 14.dp,
		originPreview: (@Composable () -> Unit)? = null,
	) {
		activeRouteKey = routeKey
		activeOriginSlotKey = originSlotKey
		originBounds = bounds
		originCornerRadius = cornerRadius
		this.originPreview = originPreview
		expandProgress = 0f
		isTransitioning = true
	}

	fun finishClose() {
		isTransitioning = false
		expandProgress = 0f
		activeRouteKey = null
		activeOriginSlotKey = null
		originPreview = null
	}
}

fun routeTransitionKey(route: Any): String = when (route) {
	is SettingsRoute.General -> "General"
	is SettingsRoute.Styling -> "Styling"
	is SettingsRoute.Timetable -> "Timetable"
	is SettingsRoute.Notifications -> "Notifications"
	is SettingsRoute.About -> "About"
	is SettingsRoute.About.Contributors -> "About.Contributors"
	is SettingsRoute.About.Libraries -> "About.Libraries"
	is SettingsRoute.DeveloperSuite -> "DeveloperSuite"
	else -> route::class.simpleName ?: "Unknown"
}

private fun NavDestination.isSettingsSubRoute(): Boolean =
	hasRoute<SettingsRoute.General>() ||
		hasRoute<SettingsRoute.Styling>() ||
		hasRoute<SettingsRoute.Timetable>() ||
		hasRoute<SettingsRoute.Notifications>() ||
		hasRoute<SettingsRoute.About>() ||
		hasRoute<SettingsRoute.About.Contributors>() ||
		hasRoute<SettingsRoute.About.Libraries>() ||
		hasRoute<SettingsRoute.DeveloperSuite>()

@Serializable
data object SettingsRoute {
	@Serializable
	data object Categories

	@Serializable
	data object General

	@Serializable
	data object Styling

	@Serializable
	data class Timetable(@StringRes val highlightTitle: Int = -1)

	@Serializable
	data object Notifications

	@Serializable
	data object About {

		@Serializable
		data object Libraries

		@Serializable
		data object Contributors
	}

	@Serializable
	data object DeveloperSuite
}

fun NavController.navigateToSettings() {
	navigate(route = SettingsRoute)
}

fun NavGraphBuilder.settingsScreen(
	navController: NavHostController,
	transitionState: SettingsTransitionState,
	getSpeedScale: () -> Float = { 1f },
	onLaunchTimetableStressTest: () -> Unit = {},
	onLaunchInfoCenterStressTest: () -> Unit = {},
	onRestartWelcome: () -> Unit = {},
) {
	val subEnterTransition: () -> EnterTransition = {
		fadeIn(tween(ultraDuration(420, getSpeedScale()) + 30), initialAlpha = 0.999f)
	}
	val subPopExitTransition: () -> ExitTransition = {
		fadeOut(tween(ultraDuration(380, getSpeedScale()) + 30), targetAlpha = 0.999f)
	}

	navigation<SettingsRoute>(startDestination = SettingsRoute.Categories) {
		composable<SettingsRoute.Categories>(
			exitTransition = {
				if (targetState.destination.isSettingsSubRoute()) {
					ExitTransition.KeepUntilTransitionsFinished
				} else {
					fadeOut(tween(ultraDuration(180, getSpeedScale())))
				}
			},
			popEnterTransition = {
				if (initialState.destination.isSettingsSubRoute()) {
					EnterTransition.None
				} else {
					fadeIn(tween(ultraDuration(220, getSpeedScale())))
				}
			},
		) {
			CompositionLocalProvider(LocalUltraGlowSurfaceEnabled provides false) {
				SettingsScreen(
					onBackPressed = { navController.popBackStack() },
					transitionState = transitionState,
					onNavigate = { route, originSlotKey, origin, cornerRadius, originPreview ->
						transitionState.startTransition(
							routeKey = routeTransitionKey(route),
							originSlotKey = originSlotKey,
							bounds = origin,
							cornerRadius = cornerRadius,
							originPreview = originPreview,
						)
						navController.navigate(route)
					},
				)
			}
		}

		composable<SettingsRoute.General>(
			enterTransition = { subEnterTransition() },
			exitTransition = { ExitTransition.KeepUntilTransitionsFinished },
			popEnterTransition = { EnterTransition.None },
			popExitTransition = { subPopExitTransition() },
		) { entry ->
			CompositionLocalProvider(LocalUltraGlowSurfaceEnabled provides false) {
				SettingsCategoryScreen(
					navController = navController,
					title = stringResource(id = R.string.feature_settings_preferences_general),
					routeKey = "General",
					entryId = entry.id,
					transition = this.transition,
					transitionState = transitionState,
				) { viewModel ->
					SettingsCategoryGeneral(viewModel)
				}
			}
		}

		composable<SettingsRoute.Styling>(
			enterTransition = { subEnterTransition() },
			exitTransition = { ExitTransition.KeepUntilTransitionsFinished },
			popEnterTransition = { EnterTransition.None },
			popExitTransition = { subPopExitTransition() },
		) { entry ->
			CompositionLocalProvider(LocalUltraGlowSurfaceEnabled provides false) {
				SettingsCategoryScreen(
					navController = navController,
					title = stringResource(id = R.string.feature_settings_preferences_styling),
					routeKey = "Styling",
					entryId = entry.id,
					transition = this.transition,
					transitionState = transitionState,
				) { viewModel ->
					SettingsCategoryStyling(viewModel)
				}
			}
		}

		composable<SettingsRoute.Timetable>(
			enterTransition = { subEnterTransition() },
			exitTransition = { ExitTransition.KeepUntilTransitionsFinished },
			popEnterTransition = { EnterTransition.None },
			popExitTransition = { subPopExitTransition() },
		) { entry ->
			val args = entry.toRoute<SettingsRoute.Timetable>()

			CompositionLocalProvider(LocalUltraGlowSurfaceEnabled provides false) {
				SettingsCategoryScreen(
					navController = navController,
					title = stringResource(id = R.string.feature_settings_preferences_timetable),
					routeKey = "Timetable",
					entryId = entry.id,
					transition = this.transition,
					transitionState = transitionState,
				) { viewModel ->
					SettingsCategoryTimetable(viewModel, highlightTitle = args.highlightTitle)
				}
			}
		}

		composable<SettingsRoute.Notifications>(
			enterTransition = { subEnterTransition() },
			exitTransition = { ExitTransition.KeepUntilTransitionsFinished },
			popEnterTransition = { EnterTransition.None },
			popExitTransition = { subPopExitTransition() },
		) { entry ->
			CompositionLocalProvider(LocalUltraGlowSurfaceEnabled provides false) {
				SettingsCategoryScreen(
					navController = navController,
					title = stringResource(id = R.string.feature_settings_preferences_notifications),
					routeKey = "Notifications",
					entryId = entry.id,
					transition = this.transition,
					transitionState = transitionState,
				) { viewModel ->
					SettingsCategoryNotifications(viewModel)
				}
			}
		}

		composable<SettingsRoute.About>(
			enterTransition = { subEnterTransition() },
			exitTransition = { ExitTransition.KeepUntilTransitionsFinished },
			popEnterTransition = { EnterTransition.None },
			popExitTransition = { subPopExitTransition() },
		) { entry ->
			CompositionLocalProvider(LocalUltraGlowSurfaceEnabled provides false) {
				SettingsCategoryScreen(
					navController = navController,
					title = stringResource(id = R.string.feature_settings_preferences_info),
					routeKey = "About",
					entryId = entry.id,
					transition = this.transition,
					transitionState = transitionState,
				) { viewModel ->
					SettingsCategoryAbout(navController, viewModel)
				}
			}
		}

		composable<SettingsRoute.About.Contributors>(
			enterTransition = { subEnterTransition() },
			exitTransition = { ExitTransition.KeepUntilTransitionsFinished },
			popEnterTransition = { EnterTransition.None },
			popExitTransition = { subPopExitTransition() },
		) { entry ->
			CompositionLocalProvider(LocalUltraGlowSurfaceEnabled provides false) {
				SettingsCategoryAboutContributors(
					navController = navController,
					routeKey = "About.Contributors",
					entryId = entry.id,
					transition = this.transition,
					transitionState = transitionState,
				)
			}
		}

		composable<SettingsRoute.About.Libraries>(
			enterTransition = { subEnterTransition() },
			exitTransition = { ExitTransition.KeepUntilTransitionsFinished },
			popEnterTransition = { EnterTransition.None },
			popExitTransition = { subPopExitTransition() },
		) { entry ->
			CompositionLocalProvider(LocalUltraGlowSurfaceEnabled provides false) {
				SettingsCategoryAboutLibraries(
					navController = navController,
					routeKey = "About.Libraries",
					entryId = entry.id,
					transition = this.transition,
					transitionState = transitionState,
				)
			}
		}

		composable<SettingsRoute.DeveloperSuite>(
			enterTransition = { subEnterTransition() },
			exitTransition = { ExitTransition.KeepUntilTransitionsFinished },
			popEnterTransition = { EnterTransition.None },
			popExitTransition = { subPopExitTransition() },
		) { entry ->
			CompositionLocalProvider(LocalUltraGlowSurfaceEnabled provides false) {
				SettingsCategoryScreen(
					navController = navController,
					title = stringResource(id = R.string.feature_settings_developer_suite_title),
					routeKey = "DeveloperSuite",
					entryId = entry.id,
					transition = this.transition,
					transitionState = transitionState,
				) { viewModel ->
					SettingsCategoryDeveloper(
						viewModel = viewModel,
						onLaunchTimetableStressTest = onLaunchTimetableStressTest,
						onLaunchInfoCenterStressTest = onLaunchInfoCenterStressTest,
						onRestartWelcome = onRestartWelcome,
					)
				}
			}
		}
	}
}

@FeatureRouteDsl
fun FeatureRoute.settingsRoute(): FeatureRouteItem = FeatureRouteItem(
	R.drawable.feature_settings_nav_icon,
	R.string.feature_settings_activity_title_settings,
	SettingsRoute
)
