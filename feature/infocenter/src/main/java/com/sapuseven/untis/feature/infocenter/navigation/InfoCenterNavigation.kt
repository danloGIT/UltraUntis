package com.sapuseven.untis.feature.infocenter.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.runtime.getValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavOptionsBuilder
import androidx.navigation.compose.composable
import com.sapuseven.untis.core.domain.navigation.FeatureRoute
import com.sapuseven.untis.core.domain.navigation.FeatureRouteDsl
import com.sapuseven.untis.core.domain.navigation.FeatureRouteItem
import com.sapuseven.untis.core.ui.common.UltraDockItem
import com.sapuseven.untis.feature.infocenter.InfoCenterScreen
import com.sapuseven.untis.feature.infocenter.InfoCenterViewModel
import com.sapuseven.untis.feature.infocenter.LocalInfoCenterContentPadding
import com.sapuseven.untis.feature.infocenter.R
import com.sapuseven.untis.feature.infocenter.pages.InfoCenterAbsences
import com.sapuseven.untis.feature.infocenter.pages.InfoCenterEvents
import com.sapuseven.untis.feature.infocenter.pages.messages.InfoCenterMessages
import com.sapuseven.untis.feature.infocenter.pages.InfoCenterOfficeHours
import com.sapuseven.untis.feature.roomfinder.RoomFinderEmbeddedContent
import kotlinx.serialization.Serializable

@Serializable
data object InfoCenterRoute {
	@Serializable
	data object Messages

	@Serializable
	data object Events

	@Serializable
	data object FreeRooms

	@Serializable
	data object Absences

	@Serializable
	data object OfficeHours
}

fun NavController.navigateToInfoCenterMessages(
	navOptions: NavOptionsBuilder.() -> Unit = {}
) = navigateToInfoCenterPage(InfoCenterRoute.Messages, navOptions)

fun NavController.navigateToInfoCenterEvents(
	navOptions: NavOptionsBuilder.() -> Unit = {}
) = navigateToInfoCenterPage(InfoCenterRoute.Events, navOptions)

fun NavController.navigateToInfoCenterFreeRooms(
	navOptions: NavOptionsBuilder.() -> Unit = {}
) = navigateToInfoCenterPage(InfoCenterRoute.FreeRooms, navOptions)

fun NavController.navigateToInfoCenterAbsences(
	navOptions: NavOptionsBuilder.() -> Unit = {}
) = navigateToInfoCenterPage(InfoCenterRoute.Absences, navOptions)

fun NavController.navigateToInfoCenterOfficeHours(
	navOptions: NavOptionsBuilder.() -> Unit = {}
) = navigateToInfoCenterPage(InfoCenterRoute.OfficeHours, navOptions)

private fun <T : Any> NavController.navigateToInfoCenterPage(
	route: T,
	navOptions: NavOptionsBuilder.() -> Unit = {}
) {
	// Don't navigate if requested route is already shown
	if (currentBackStackEntry?.destination?.route == route::class.qualifiedName) return

	navigate(route) {
		// Make "Back" always go to the start destination
		graph.startDestinationRoute?.let { route ->
			popUpTo(route)
		}
		launchSingleTop = true

		navOptions()
	}
}

fun NavGraphBuilder.infoCenterScreen(
	navController: NavHostController,
	onBackClick: () -> Unit = { navController.popBackStack() },
	onRoomClick: (id: Long) -> Unit = {},
	useExternalDock: Boolean = false,
	showFreeRoomsTab: Boolean = true,
	onDockTabsChanged: (items: List<UltraDockItem>, selectedIndex: Int, onSelect: (Int) -> Unit) -> Unit = { _, _, _ -> },
) {
	composable<InfoCenterRoute> {
		val vm = hiltViewModel<InfoCenterViewModel>()
		InfoCenterScreen(
			viewModel = vm,
			onBackClick = onBackClick,
			onRoomClick = onRoomClick,
			useExternalDock = useExternalDock,
			showFreeRoomsTab = showFreeRoomsTab,
			onDockTabsChanged = onDockTabsChanged,
		)
	}
}

internal fun NavGraphBuilder.infoCenterPages(
	sharedViewModel: InfoCenterViewModel? = null,
	onRoomClick: (id: Long) -> Unit = {},
	showFreeRoomsPicker: Boolean = false,
	onShowFreeRoomsPickerChange: (Boolean) -> Unit = {},
) {
	val pages = listOf(
		InfoCenterRoute.Messages,
		InfoCenterRoute.Events,
		InfoCenterRoute.FreeRooms,
		InfoCenterRoute.Absences,
		InfoCenterRoute.OfficeHours
	).map { it::class.qualifiedName }

	val slideDirection: AnimatedContentTransitionScope<NavBackStackEntry>.() -> AnimatedContentTransitionScope.SlideDirection =
		{
			if (pages.indexOf(initialState.destination.route) < pages.indexOf(targetState.destination.route))
				AnimatedContentTransitionScope.SlideDirection.Left
			else
				AnimatedContentTransitionScope.SlideDirection.Right
		}

	composable<InfoCenterRoute.Messages>(
		enterTransition = { slideIntoContainer(slideDirection()) },
		exitTransition = { slideOutOfContainer(slideDirection()) },
	) {
		val viewModel = sharedViewModel ?: hiltViewModel<InfoCenterViewModel>()
		InfoCenterMessages(viewModel)
	}

	composable<InfoCenterRoute.Events>(
		enterTransition = { slideIntoContainer(slideDirection()) },
		exitTransition = { slideOutOfContainer(slideDirection()) },
	) {
		val viewModel = sharedViewModel ?: hiltViewModel<InfoCenterViewModel>()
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

	composable<InfoCenterRoute.FreeRooms>(
		enterTransition = { slideIntoContainer(slideDirection()) },
		exitTransition = { slideOutOfContainer(slideDirection()) },
	) {
		val contentPadding = LocalInfoCenterContentPadding.current
		RoomFinderEmbeddedContent(
			contentPadding = contentPadding,
			showElementPicker = showFreeRoomsPicker,
			onShowElementPickerChange = onShowFreeRoomsPickerChange,
			onRoomClick = onRoomClick,
		)
	}

	composable<InfoCenterRoute.Absences>(
		enterTransition = { slideIntoContainer(slideDirection()) },
		exitTransition = { slideOutOfContainer(slideDirection()) },
	) {
		val viewModel = sharedViewModel ?: hiltViewModel<InfoCenterViewModel>()
		val state by viewModel.absencesState.collectAsStateWithLifecycle()
		InfoCenterAbsences(state, onRetry = viewModel::refreshAll)
	}

	composable<InfoCenterRoute.OfficeHours>(
		enterTransition = { slideIntoContainer(slideDirection()) },
		exitTransition = { slideOutOfContainer(slideDirection()) },
	) {
		val viewModel = sharedViewModel ?: hiltViewModel<InfoCenterViewModel>()
		val state by viewModel.officeHoursState.collectAsStateWithLifecycle()
		InfoCenterOfficeHours(state, onRetry = viewModel::refreshAll)
	}
}

@FeatureRouteDsl
fun FeatureRoute.infoCenterRoute(): FeatureRouteItem = FeatureRouteItem(
	R.drawable.feature_infocenter_nav_icon,
	R.string.feature_infocenter_title,
	InfoCenterRoute
)
