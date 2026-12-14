package com.sapuseven.untis.navigation

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.sapuseven.untis.core.model.timetable.ElementType
import com.sapuseven.untis.core.ui.common.LocalAnimationSpeedScale
import com.sapuseven.untis.core.ui.common.ultraDuration
import com.sapuseven.untis.feature.infocenter.navigation.InfoCenterRoute
import com.sapuseven.untis.feature.infocenter.navigation.infoCenterRoute
import com.sapuseven.untis.feature.infocenter.navigation.infoCenterScreen
import com.sapuseven.untis.feature.login.navigation.WelcomeRoute
import com.sapuseven.untis.feature.login.navigation.loginScreen
import com.sapuseven.untis.feature.login.navigation.navigateToLoginDataInput
import com.sapuseven.untis.feature.roomfinder.navigation.roomFinderRoute
import com.sapuseven.untis.feature.roomfinder.navigation.roomFinderScreen
import com.sapuseven.untis.feature.settings.navigation.settingsRoute
import com.sapuseven.untis.feature.settings.navigation.settingsScreen
import com.sapuseven.untis.feature.timetable.navigation.TimetableBaseRoute
import com.sapuseven.untis.feature.timetable.navigation.navigateToPeriodDetails
import com.sapuseven.untis.feature.timetable.navigation.navigateToTimetable
import com.sapuseven.untis.feature.timetable.navigation.navigateToUserDelete
import com.sapuseven.untis.feature.timetable.navigation.periodDetailsScreen
import com.sapuseven.untis.feature.timetable.navigation.timetableScreen
import com.sapuseven.untis.feature.timetable.navigation.userListScreen

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun AppNavHost(
	modifier: Modifier = Modifier,
	navController: NavHostController = rememberNavController(),
	startDestination: Any
) {
	val fluidEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
	val speedScale = LocalAnimationSpeedScale.current
	SharedTransitionLayout {
		NavHost(
			modifier = modifier,
			navController = navController,
			startDestination = startDestination,
			enterTransition = {
				fadeIn(tween(ultraDuration(260, speedScale), easing = fluidEasing)) +
					slideInHorizontally(tween(ultraDuration(320, speedScale), easing = fluidEasing)) { it }
			},
			exitTransition = {
				fadeOut(tween(ultraDuration(200, speedScale), easing = fluidEasing)) +
					scaleOut(tween(ultraDuration(320, speedScale), easing = fluidEasing), targetScale = 0.95f) +
					slideOutHorizontally(tween(ultraDuration(320, speedScale), easing = fluidEasing)) { -it / 4 }
			},
			popEnterTransition = {
				fadeIn(tween(ultraDuration(240, speedScale), easing = fluidEasing)) +
					scaleIn(tween(ultraDuration(320, speedScale), easing = fluidEasing), initialScale = 0.95f) +
					slideInHorizontally(tween(ultraDuration(320, speedScale), easing = fluidEasing)) { -it / 4 }
			},
			popExitTransition = {
				fadeOut(tween(ultraDuration(220, speedScale), easing = fluidEasing)) +
					slideOutHorizontally(tween(ultraDuration(300, speedScale), easing = fluidEasing)) { it }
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
				featureRoutes = {
					listOf(
						infoCenterRoute(),
						roomFinderRoute(),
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
			)

			roomFinderScreen(
				navController = navController,
				onRoomClick = { navController.navigateToTimetable(it, ElementType.ROOM) }
			)

			settingsScreen(
				navController = navController,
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
