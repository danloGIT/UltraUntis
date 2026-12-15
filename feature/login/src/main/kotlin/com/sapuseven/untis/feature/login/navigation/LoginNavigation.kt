package com.sapuseven.untis.feature.login.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import androidx.navigation.navDeepLink
import com.sapuseven.untis.feature.login.LoginScreen
import com.sapuseven.untis.feature.login.datainput.LoginDataInputScreen
import com.sapuseven.untis.feature.login.welcome.WelcomeScreen
import kotlinx.serialization.Serializable

@Serializable
data object LoginRoute

@Serializable
data object WelcomeRoute

@Serializable
data class LoginDataInputRoute(
	val userId: Long? = null,
	val schoolName: String? = null,
	val demoSchool: Boolean = false,
	val autoLogin: Boolean = false,
	val autoLoginData: String? = null,
	val showProfileUpdate: Boolean = false,
)

fun NavController.navigateToLoginDataInput(userId: Long?) {
	navigate(route = LoginDataInputRoute(userId ?: 0L))
}

fun NavGraphBuilder.loginScreen(
	navController: NavHostController,
	onComplete: () -> Unit,
) {
	val navDur = com.sapuseven.untis.core.ui.common.ultraDuration(320, com.sapuseven.untis.core.ui.common.DEFAULT_ANIMATION_SPEED_SCALE)
	val navEasing = com.sapuseven.untis.core.ui.common.UltraFluidEasing
	composable<LoginRoute>(
		enterTransition = {
			fadeIn(animationSpec = tween(navDur, easing = navEasing))
		},
		exitTransition = {
			slideOutOfContainer(
				AnimatedContentTransitionScope.SlideDirection.Left,
				animationSpec = tween(navDur, easing = navEasing)
			)
		},
		popEnterTransition = {
			slideIntoContainer(
				AnimatedContentTransitionScope.SlideDirection.Right,
				animationSpec = tween(navDur, easing = navEasing)
			)
		},
		popExitTransition = {
			slideOutOfContainer(
				AnimatedContentTransitionScope.SlideDirection.Right,
				animationSpec = tween(navDur, easing = navEasing)
			)
		},
	) {
		LoginScreen(
			onDemoClick = { navController.navigate(LoginDataInputRoute(autoLogin = true, demoSchool = true, schoolName = "demo")) },
			onManualDataInputClick = { navController.navigate(LoginDataInputRoute(userId = -1)) },
			onSchoolSelected = { navController.navigate(LoginDataInputRoute(schoolName = it.name)) },
			onSetSchoolUri = { navController.navigate(LoginDataInputRoute(autoLogin = true, autoLoginData = it)) },
		)
	}

	composable<LoginDataInputRoute>(
		enterTransition = {
			slideIntoContainer(
				AnimatedContentTransitionScope.SlideDirection.Left,
				animationSpec = tween(navDur, easing = navEasing)
			)
		},
		exitTransition = {
			slideOutOfContainer(
				AnimatedContentTransitionScope.SlideDirection.Down,
				animationSpec = tween(navDur, easing = navEasing)
			) + fadeOut(animationSpec = tween(navDur, easing = navEasing))
		},
		popEnterTransition = {
			slideIntoContainer(
				AnimatedContentTransitionScope.SlideDirection.Right,
				animationSpec = tween(navDur, easing = navEasing)
			)
		},
		popExitTransition = {
			slideOutOfContainer(
				AnimatedContentTransitionScope.SlideDirection.Right,
				animationSpec = tween(navDur, easing = navEasing)
			)
		},
		deepLinks = listOf(
			navDeepLink {
				uriPattern =
					"untis://setschool" // TODO how do I get the arbitrary query parameters into autoLoginData?
			}
		)
	) {
		LoginDataInputScreen(
			onBackClick = navController::popBackStack,
			onComplete = onComplete,
			onWelcome = { navController.navigate(WelcomeRoute) },
		)
	}

	composable<WelcomeRoute>(
		enterTransition = { fadeIn(animationSpec = tween(400)) },
		exitTransition = { fadeOut(animationSpec = tween(300)) },
	) {
		WelcomeScreen(
			onComplete = onComplete,
		)
	}
}
