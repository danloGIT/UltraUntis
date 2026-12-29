package com.sapuseven.untis.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.sapuseven.untis.core.ui.common.InAppTutorialState
import com.sapuseven.untis.navigation.AppNavHost

@Composable
fun MainApp(
	modifier: Modifier = Modifier,
	navController: NavHostController = rememberNavController(),
	startDestination: Any,
	tutorialState: InAppTutorialState? = null,
	onTutorialFinished: () -> Unit = {},
) {
	AppNavHost(
		modifier = modifier,
		navController = navController,
		startDestination = startDestination,
		tutorialState = tutorialState,
		onTutorialFinished = onTutorialFinished,
	)
}
