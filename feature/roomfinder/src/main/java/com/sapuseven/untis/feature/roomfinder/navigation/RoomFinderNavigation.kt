package com.sapuseven.untis.feature.roomfinder.navigation

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.compose.composable
import com.sapuseven.untis.core.domain.navigation.FeatureRoute
import com.sapuseven.untis.core.domain.navigation.FeatureRouteDsl
import com.sapuseven.untis.core.domain.navigation.FeatureRouteItem
import com.sapuseven.untis.feature.roomfinder.R
import com.sapuseven.untis.feature.roomfinder.RoomFinderScreen
import kotlinx.serialization.Serializable

@Serializable
data object RoomFinderRoute

fun NavGraphBuilder.roomFinderScreen(
	navController: NavHostController,
	onRoomClick: (id: Long) -> Unit,
	getUseExternalDock: () -> Boolean = { false },
) {
	composable<RoomFinderRoute>(
		enterTransition = {
			if (getUseExternalDock()) fadeIn() else slideInVertically() { it / 2 } + fadeIn()
		},
		exitTransition = {
			if (getUseExternalDock()) fadeOut() else slideOutVertically() { it / 2 } + fadeOut()
		},
		popEnterTransition = {
			if (getUseExternalDock()) fadeIn() else slideInVertically() { it / 2 } + fadeIn()
		},
		popExitTransition = {
			if (getUseExternalDock()) fadeOut() else slideOutVertically() { it / 2 } + fadeOut()
		},
	) {
		RoomFinderScreen(
			onBackClick = navController::popBackStack,
			onRoomClick = onRoomClick,
			useExternalDock = getUseExternalDock(),
		)
	}
}

@FeatureRouteDsl
fun FeatureRoute.roomFinderRoute(): FeatureRouteItem = FeatureRouteItem(
	R.drawable.feature_roomfinder_nav_icon,
	R.string.feature_roomfinder_title,
	RoomFinderRoute
)
