package com.sapuseven.untis.feature.settings

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.sapuseven.untis.core.ui.common.UltraGlassIconButton
import com.sapuseven.untis.core.ui.common.UltraGlassScaffold
import com.sapuseven.untis.core.ui.common.UltraGlassTopAppBar
import com.sapuseven.untis.core.ui.functional.None
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.Back
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun SettingsCategoryScreen(
	navController: NavHostController,
	title: String?,
	viewModel: SettingsViewModel = hiltViewModel(),
	content: @Composable (SettingsViewModel) -> Unit
) {
	UltraGlassScaffold(
		topBar = {
			UltraGlassTopAppBar(
				title = title ?: stringResource(id = R.string.feature_settings_activity_title_settings),
				expandable = false,
				navigationIcon = {
					UltraGlassIconButton(onClick = { navController.navigateUp() }) {
						Icon(
							imageVector = MiuixIcons.Glass.Back,
							contentDescription = stringResource(id = com.sapuseven.untis.core.ui.R.string.all_back),
							tint = MiuixTheme.colorScheme.onSurface
						)
					}
				}
			)
		},
		contentWindowInsets = WindowInsets.None
	) { innerPadding ->
		val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
		Column(
			modifier = Modifier
				.fillMaxSize()
				.verticalScroll(rememberScrollState())
				.padding(
					top = innerPadding.calculateTopPadding() + 8.dp,
					bottom = innerPadding.calculateBottomPadding() + bottomInset + 24.dp,
				),
		) {
			content(viewModel)
		}
	}
}
