package com.sapuseven.untis.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.sapuseven.untis.navigation.AppNavHost

@Composable
fun MainApp(
	modifier: Modifier = Modifier,
	navController: NavHostController = rememberNavController(),
	startDestination: Any,
) {
	AppNavHost(
		modifier = modifier,
		navController = navController,
		startDestination = startDestination
	)
}
