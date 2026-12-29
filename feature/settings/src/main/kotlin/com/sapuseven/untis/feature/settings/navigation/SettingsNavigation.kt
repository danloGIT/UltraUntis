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
import androidx.compose.runtime.mutableLongStateOf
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
import com.sapuseven.untis.core.ui.common.LocalUltraCardBorderEnabled
import com.sapuseven.untis.core.ui.common.LocalUltraGlowSurfaceEnabled
import com.sapuseven.untis.core.ui.common.isReducedMotionScale
import com.sapuseven.untis.core.ui.common.oHealthRelativeScale
import com.sapuseven.untis.core.ui.common.ultraDuration
import kotlin.math.roundToInt
import com.sapuseven.untis.feature.settings.R
import com.sapuseven.untis.feature.settings.SettingsCategoryScreen
import com.sapuseven.untis.feature.settings.fragments.SettingsCategoryAbout
import com.sapuseven.untis.feature.settings.fragments.SettingsCategoryAboutContributors
import com.sapuseven.untis.feature.settings.fragments.SettingsCategoryAboutLibraries
import com.sapuseven.untis.feature.settings.fragments.SettingsCategoryBreakNotifications
import com.sapuseven.untis.feature.settings.fragments.SettingsCategoryDeveloper
import com.sapuseven.untis.feature.settings.fragments.SettingsCategoryGeneral
import com.sapuseven.untis.feature.settings.fragments.SettingsCategoryHomeworkReminders
import com.sapuseven.untis.feature.settings.fragments.SettingsCategoryLessonAlerts
import com.sapuseven.untis.feature.settings.fragments.SettingsCategoryNotifications
import com.sapuseven.untis.feature.settings.fragments.SettingsCategoryStyling
import com.sapuseven.untis.feature.settings.fragments.SettingsCategoryTimetable
import com.sapuseven.untis.feature.settings.fragments.SettingsCategoryTimetableColors
import com.sapuseven.untis.feature.settings.fragments.SettingsCategoryTimetableTileLayout
import com.sapuseven.untis.feature.settings.fragments.SettingsCategoryWakeUpAlarms
import kotlinx.serialization.Serializable

@Stable
class SettingsTransitionState {
	var activeRouteKey by mutableStateOf<String?>(null)
	var activeOriginSlotKey by mutableStateOf<String?>(null)
	var originBounds by mutableStateOf<Rect?>(null)
	var originCornerRadius by mutableStateOf(14.dp)
	var originPreview by mutableStateOf<(@Composable (arrowProgress: Float) -> Unit)?>(null)
	var expandProgress by mutableFloatStateOf(0f)
	var isTransitioning by mutableStateOf(false)
	var isOverlayMounted by mutableStateOf(false)
	var transitionToken by mutableLongStateOf(0L)

	fun startTransition(
		routeKey: String,
		originSlotKey: String,
		bounds: Rect?,
		cornerRadius: Dp = 14.dp,
		originPreview: (@Composable (arrowProgress: Float) -> Unit)? = null,
	) {
		transitionToken += 1L
		activeRouteKey = routeKey
		activeOriginSlotKey = originSlotKey
		originBounds = bounds
		originCornerRadius = cornerRadius
		this.originPreview = originPreview
		expandProgress = 0f
		isOverlayMounted = false
		isTransitioning = true
	}

	fun finishClose(expectedToken: Long? = null) {
		if (expectedToken != null && transitionToken != expectedToken) return
		isTransitioning = false
		isOverlayMounted = false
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
	is SettingsRoute.Timetable.TileLayout -> "Timetable.TileLayout"
	is SettingsRoute.Timetable.ColorsAndOutlines -> "Timetable.ColorsAndOutlines"
	is SettingsRoute.Notifications -> "Notifications"
	is SettingsRoute.Notifications.WakeUpAlarms -> "Notifications.WakeUpAlarms"
	is SettingsRoute.Notifications.BreakNotifications -> "Notifications.BreakNotifications"
	is SettingsRoute.Notifications.LessonAlerts -> "Notifications.LessonAlerts"
	is SettingsRoute.Notifications.Homework -> "Notifications.Homework"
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
		hasRoute<SettingsRoute.Timetable.TileLayout>() ||
		hasRoute<SettingsRoute.Timetable.ColorsAndOutlines>() ||
		hasRoute<SettingsRoute.Notifications>() ||
		hasRoute<SettingsRoute.Notifications.WakeUpAlarms>() ||
		hasRoute<SettingsRoute.Notifications.BreakNotifications>() ||
		hasRoute<SettingsRoute.Notifications.LessonAlerts>() ||
		hasRoute<SettingsRoute.Notifications.Homework>() ||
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
	data class Timetable(@StringRes val highlightTitle: Int = -1) {
		@Serializable
		data object TileLayout

		@Serializable
		data object ColorsAndOutlines
	}

	@Serializable
	data object Notifications {
		@Serializable
		data object WakeUpAlarms

		@Serializable
		data object BreakNotifications

		@Serializable
		data object LessonAlerts

		@Serializable
		data object Homework
	}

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
	onRegisterReselectAction: ((() -> Unit)?) -> Unit = {},
	onLaunchTimetableStressTest: () -> Unit = {},
	onLaunchInfoCenterStressTest: () -> Unit = {},
	onRestartWelcome: () -> Unit = {},
	onReplayTutorial: () -> Unit = {},
) {
	val subEnterTransition: () -> EnterTransition = {
		val speed = getSpeedScale()
		val dur = if (isReducedMotionScale(speed)) 0 else (480f * oHealthRelativeScale(speed)).roundToInt().coerceAtLeast(220)
		fadeIn(tween(dur), initialAlpha = 0.999f)
	}
	val subPopExitTransition: () -> ExitTransition = {
		val speed = getSpeedScale()
		val dur = if (isReducedMotionScale(speed)) 0 else (520f * oHealthRelativeScale(speed)).roundToInt().coerceAtLeast(240)
		fadeOut(tween(dur), targetAlpha = 0.999f)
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
			CompositionLocalProvider(
				LocalUltraGlowSurfaceEnabled provides false,
				LocalUltraCardBorderEnabled provides false,
			) {
				SettingsScreen(
					navController = navController,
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
					onRegisterReselectAction = onRegisterReselectAction,
				)
			}
		}

		composable<SettingsRoute.General>(
			enterTransition = { subEnterTransition() },
			exitTransition = { ExitTransition.KeepUntilTransitionsFinished },
			popEnterTransition = { EnterTransition.None },
			popExitTransition = { subPopExitTransition() },
		) { entry ->
			CompositionLocalProvider(
				LocalUltraGlowSurfaceEnabled provides false,
				LocalUltraCardBorderEnabled provides false,
			) {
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
			CompositionLocalProvider(
				LocalUltraGlowSurfaceEnabled provides false,
				LocalUltraCardBorderEnabled provides false,
			) {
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

			CompositionLocalProvider(
				LocalUltraGlowSurfaceEnabled provides false,
				LocalUltraCardBorderEnabled provides false,
			) {
				SettingsCategoryScreen(
					navController = navController,
					title = stringResource(id = R.string.feature_settings_preferences_timetable),
					routeKey = "Timetable",
					entryId = entry.id,
					transition = this.transition,
					transitionState = transitionState,
				) { viewModel ->
					SettingsCategoryTimetable(
						navController = navController,
						viewModel = viewModel,
						highlightTitle = args.highlightTitle,
					)
				}
			}
		}

		composable<SettingsRoute.Timetable.TileLayout>(
			enterTransition = { subEnterTransition() },
			exitTransition = { ExitTransition.KeepUntilTransitionsFinished },
			popEnterTransition = { EnterTransition.None },
			popExitTransition = { subPopExitTransition() },
		) { entry ->
			CompositionLocalProvider(
				LocalUltraGlowSurfaceEnabled provides false,
				LocalUltraCardBorderEnabled provides false,
			) {
				SettingsCategoryScreen(
					navController = navController,
					title = stringResource(id = R.string.feature_settings_pref_tile_layout_title),
					routeKey = "Timetable.TileLayout",
					entryId = entry.id,
					transition = this.transition,
					transitionState = transitionState,
				) { viewModel ->
					SettingsCategoryTimetableTileLayout(viewModel)
				}
			}
		}

		composable<SettingsRoute.Timetable.ColorsAndOutlines>(
			enterTransition = { subEnterTransition() },
			exitTransition = { ExitTransition.KeepUntilTransitionsFinished },
			popEnterTransition = { EnterTransition.None },
			popExitTransition = { subPopExitTransition() },
		) { entry ->
			CompositionLocalProvider(
				LocalUltraGlowSurfaceEnabled provides false,
				LocalUltraCardBorderEnabled provides false,
			) {
				SettingsCategoryScreen(
					navController = navController,
					title = stringResource(id = R.string.feature_settings_pref_lesson_colors_title),
					routeKey = "Timetable.ColorsAndOutlines",
					entryId = entry.id,
					transition = this.transition,
					transitionState = transitionState,
				) { viewModel ->
					SettingsCategoryTimetableColors(viewModel)
				}
			}
		}

		composable<SettingsRoute.Notifications>(
			enterTransition = { subEnterTransition() },
			exitTransition = { ExitTransition.KeepUntilTransitionsFinished },
			popEnterTransition = { EnterTransition.None },
			popExitTransition = { subPopExitTransition() },
		) { entry ->
			CompositionLocalProvider(
				LocalUltraGlowSurfaceEnabled provides false,
				LocalUltraCardBorderEnabled provides false,
			) {
				SettingsCategoryScreen(
					navController = navController,
					title = stringResource(id = R.string.feature_settings_preferences_notifications),
					routeKey = "Notifications",
					entryId = entry.id,
					transition = this.transition,
					transitionState = transitionState,
				) { viewModel ->
					SettingsCategoryNotifications(
						navController = navController,
						viewModel = viewModel,
					)
				}
			}
		}

		composable<SettingsRoute.Notifications.WakeUpAlarms>(
			enterTransition = { subEnterTransition() },
			exitTransition = { ExitTransition.KeepUntilTransitionsFinished },
			popEnterTransition = { EnterTransition.None },
			popExitTransition = { subPopExitTransition() },
		) { entry ->
			CompositionLocalProvider(
				LocalUltraGlowSurfaceEnabled provides false,
				LocalUltraCardBorderEnabled provides false,
			) {
				SettingsCategoryScreen(
					navController = navController,
					title = stringResource(id = R.string.feature_settings_pref_wakeup_alarms),
					routeKey = "Notifications.WakeUpAlarms",
					entryId = entry.id,
					transition = this.transition,
					transitionState = transitionState,
				) { viewModel ->
					SettingsCategoryWakeUpAlarms(viewModel)
				}
			}
		}

		composable<SettingsRoute.Notifications.BreakNotifications>(
			enterTransition = { subEnterTransition() },
			exitTransition = { ExitTransition.KeepUntilTransitionsFinished },
			popEnterTransition = { EnterTransition.None },
			popExitTransition = { subPopExitTransition() },
		) { entry ->
			CompositionLocalProvider(
				LocalUltraGlowSurfaceEnabled provides false,
				LocalUltraCardBorderEnabled provides false,
			) {
				SettingsCategoryScreen(
					navController = navController,
					title = stringResource(id = R.string.feature_settings_pref_break_notifications),
					routeKey = "Notifications.BreakNotifications",
					entryId = entry.id,
					transition = this.transition,
					transitionState = transitionState,
				) { viewModel ->
					SettingsCategoryBreakNotifications(viewModel)
				}
			}
		}

		composable<SettingsRoute.Notifications.LessonAlerts>(
			enterTransition = { subEnterTransition() },
			exitTransition = { ExitTransition.KeepUntilTransitionsFinished },
			popEnterTransition = { EnterTransition.None },
			popExitTransition = { subPopExitTransition() },
		) { entry ->
			CompositionLocalProvider(
				LocalUltraGlowSurfaceEnabled provides false,
				LocalUltraCardBorderEnabled provides false,
			) {
				SettingsCategoryScreen(
					navController = navController,
					title = stringResource(id = R.string.feature_settings_pref_lesson_alerts),
					routeKey = "Notifications.LessonAlerts",
					entryId = entry.id,
					transition = this.transition,
					transitionState = transitionState,
				) { viewModel ->
					SettingsCategoryLessonAlerts(viewModel)
				}
			}
		}

		composable<SettingsRoute.Notifications.Homework>(
			enterTransition = { subEnterTransition() },
			exitTransition = { ExitTransition.KeepUntilTransitionsFinished },
			popEnterTransition = { EnterTransition.None },
			popExitTransition = { subPopExitTransition() },
		) { entry ->
			CompositionLocalProvider(
				LocalUltraGlowSurfaceEnabled provides false,
				LocalUltraCardBorderEnabled provides false,
			) {
				SettingsCategoryScreen(
					navController = navController,
					title = stringResource(id = R.string.feature_settings_pref_homework_reminders),
					routeKey = "Notifications.Homework",
					entryId = entry.id,
					transition = this.transition,
					transitionState = transitionState,
				) { viewModel ->
					SettingsCategoryHomeworkReminders(viewModel)
				}
			}
		}

		composable<SettingsRoute.About>(
			enterTransition = { subEnterTransition() },
			exitTransition = { ExitTransition.KeepUntilTransitionsFinished },
			popEnterTransition = { EnterTransition.None },
			popExitTransition = { subPopExitTransition() },
		) { entry ->
			CompositionLocalProvider(
				LocalUltraGlowSurfaceEnabled provides false,
				LocalUltraCardBorderEnabled provides false,
			) {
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
			CompositionLocalProvider(
				LocalUltraGlowSurfaceEnabled provides false,
				LocalUltraCardBorderEnabled provides false,
			) {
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
			CompositionLocalProvider(
				LocalUltraGlowSurfaceEnabled provides false,
				LocalUltraCardBorderEnabled provides false,
			) {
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
			CompositionLocalProvider(
				LocalUltraGlowSurfaceEnabled provides false,
				LocalUltraCardBorderEnabled provides false,
			) {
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
						onReplayTutorial = onReplayTutorial,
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
