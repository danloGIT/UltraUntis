package com.sapuseven.untis.feature.settings.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sapuseven.untis.core.ui.branding.BrandHeroBanner
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.UltraGlassIconButton
import com.sapuseven.untis.core.ui.common.UltraGlassScaffold
import com.sapuseven.untis.core.ui.common.UltraGlassTopAppBar
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.UltraSurfaceCard
import com.sapuseven.untis.core.ui.common.ultraEntrance
import com.sapuseven.untis.core.ui.functional.None
import com.sapuseven.untis.feature.settings.R
import com.sapuseven.untis.feature.settings.SettingsCategory
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.Back

@Composable
fun SettingsScreen(
	onBackPressed: () -> Unit,
	onNavigate: (route: Any) -> Unit,
) {
	val isDark = LocalIsDarkTheme.current
	val listState = rememberLazyListState()

	UltraGlassScaffold(
		topBar = {
			UltraGlassTopAppBar(
				title = stringResource(id = R.string.feature_settings_activity_title_settings),
				expandable = false,
				navigationIcon = {
					UltraGlassIconButton(onClick = onBackPressed) {
						Icon(
							imageVector = MiuixIcons.Glass.Back,
							contentDescription = stringResource(id = com.sapuseven.untis.core.ui.R.string.all_back),
							tint = UltraPalette.textPrimary(isDark)
						)
					}
				}
			)
		},
		contentWindowInsets = WindowInsets.None
	) { innerPadding ->
		val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
		LazyColumn(
			state = listState,
			verticalArrangement = Arrangement.spacedBy(12.dp),
			modifier = Modifier.fillMaxSize(),
			contentPadding = PaddingValues(
				start = 12.dp,
				end = 12.dp,
				top = innerPadding.calculateTopPadding() + 8.dp,
				bottom = innerPadding.calculateBottomPadding() + bottomInset + 20.dp,
			)
		) {
			item {
				BrandHeroBanner(
					subtitle = stringResource(id = R.string.feature_settings_brand_hero_subtitle),
					onClick = { onNavigate(SettingsRoute.Styling) },
					modifier = Modifier
						.fillMaxWidth()
						.ultraEntrance(index = 0),
				)
			}

			item {
				UltraSurfaceCard(
					cornerRadius = 16.dp,
					insideMargin = PaddingValues(0.dp),
					modifier = Modifier
						.fillMaxWidth()
						.ultraEntrance(index = 1),
				) {
					SettingsCategory(
						key = SettingsRoute.General,
						title = stringResource(id = R.string.feature_settings_preferences_general),
						summary = stringResource(id = R.string.feature_settings_preferences_general_summary),
						icon = {
							Icon(
								painter = painterResource(id = R.drawable.feature_settings_general),
								contentDescription = null
							)
						},
						showDivider = true,
						onNavigate = onNavigate,
					)

					SettingsCategory(
						key = SettingsRoute.Styling,
						title = stringResource(id = R.string.feature_settings_preferences_styling),
						summary = stringResource(id = R.string.feature_settings_preferences_styling_summary),
						icon = {
							Icon(
								painter = painterResource(id = R.drawable.settings_styling),
								contentDescription = null
							)
						},
						showDivider = true,
						onNavigate = onNavigate,
					)

					SettingsCategory(
						key = SettingsRoute.Timetable(),
						title = stringResource(id = R.string.feature_settings_preferences_timetable),
						summary = stringResource(id = R.string.feature_settings_preferences_timetable_summary),
						icon = {
							Icon(
								painter = painterResource(id = R.drawable.settings_timetable),
								contentDescription = null
							)
						},
						showDivider = true,
						onNavigate = onNavigate,
					)

					SettingsCategory(
						key = SettingsRoute.Notifications,
						title = stringResource(id = R.string.feature_settings_preferences_notifications),
						summary = stringResource(id = R.string.feature_settings_preferences_notifications_summary),
						icon = {
							Icon(
								painter = painterResource(id = R.drawable.settings_notifications),
								contentDescription = null
							)
						},
						showDivider = false,
						onNavigate = onNavigate,
					)
				}
			}

			item {
				UltraSurfaceCard(
					cornerRadius = 16.dp,
					insideMargin = PaddingValues(0.dp),
					modifier = Modifier
						.fillMaxWidth()
						.ultraEntrance(index = 2),
				) {
					SettingsCategory(
						key = SettingsRoute.About,
						title = stringResource(id = R.string.feature_settings_preferences_info),
						summary = stringResource(id = R.string.feature_settings_preferences_info_summary),
						icon = {
							Icon(
								painter = painterResource(id = R.drawable.feature_settings_info),
								contentDescription = null
							)
						},
						showDivider = false,
						onNavigate = onNavigate,
					)
				}
			}
		}
	}
}
