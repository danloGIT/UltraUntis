package com.sapuseven.untis.feature.settings.fragments

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import com.sapuseven.untis.feature.settings.SettingsViewModel

@Composable
fun SettingsCategoryAboutContributors(navController: NavController) {
	val viewModel: SettingsViewModel = hiltViewModel()

	LaunchedEffect(Unit) {
		viewModel.loadContributors()
	}
}
