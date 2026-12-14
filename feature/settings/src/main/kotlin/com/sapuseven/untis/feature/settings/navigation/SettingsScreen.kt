package com.sapuseven.untis.feature.settings.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sapuseven.untis.core.ui.branding.BrandHeroBanner
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraGlassIconButton
import com.sapuseven.untis.core.ui.common.UltraHaptic
import com.sapuseven.untis.core.ui.common.UltraHorizontalDivider
import com.sapuseven.untis.core.ui.common.UltraIcon
import com.sapuseven.untis.core.ui.common.UltraIcons
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.UltraSettingsSearchScaffold
import com.sapuseven.untis.core.ui.common.UltraSurfaceCard
import com.sapuseven.untis.core.ui.common.UltraText
import com.sapuseven.untis.core.ui.common.UltraTheme
import com.sapuseven.untis.core.ui.common.rememberUltraHaptics
import com.sapuseven.untis.core.ui.common.ultraEntrance
import com.sapuseven.untis.feature.settings.R
import com.sapuseven.untis.feature.settings.ResolvedSettingsSearchEntry
import com.sapuseven.untis.feature.settings.SettingsCategory
import com.sapuseven.untis.feature.settings.SettingsSearchCatalog
import com.sapuseven.untis.feature.settings.SettingsViewModel
import com.sapuseven.untis.feature.settings.filterSettingsSearch

@Composable
fun SettingsScreen(
	onBackPressed: () -> Unit,
	onNavigate: (route: Any) -> Unit,
	viewModel: SettingsViewModel = hiltViewModel(),
) {
	val isDark = LocalIsDarkTheme.current
	val context = LocalContext.current
	val focusManager = LocalFocusManager.current
	val performHaptic = rememberUltraHaptics()
	val pageListState = rememberLazyListState()
	val resultsListState = rememberLazyListState()
	val developerUnlocked by viewModel.developerModeUnlocked.collectAsStateWithLifecycle()
	var searching by rememberSaveable { mutableStateOf(false) }
	var searchQuery by rememberSaveable { mutableStateOf("") }

	val resolvedEntries = remember(context) {
		SettingsSearchCatalog.allEntries.map { entry ->
			ResolvedSettingsSearchEntry(
				title = context.getString(entry.titleRes),
				summary = entry.summaryRes?.let { context.getString(it) }.orEmpty(),
				categoryTitle = context.getString(entry.categoryTitleRes),
				keywords = entry.keywords,
				route = entry.route,
				requiresDeveloperMode = entry.requiresDeveloperMode,
			)
		}
	}
	val searchResults = remember(searchQuery, developerUnlocked, resolvedEntries) {
		filterSettingsSearch(
			entries = resolvedEntries,
			query = searchQuery,
			developerUnlocked = developerUnlocked,
		)
	}

	LaunchedEffect(resultsListState.isScrollInProgress) {
		if (resultsListState.isScrollInProgress) {
			focusManager.clearFocus()
		}
	}

	UltraSettingsSearchScaffold(
		title = stringResource(id = R.string.feature_settings_activity_title_settings),
		query = searchQuery,
		onQueryChange = { searchQuery = it },
		searching = searching,
		onSearchingChange = { next ->
			searching = next
			if (!next) searchQuery = ""
		},
		searchPlaceholder = stringResource(id = R.string.feature_settings_search_placeholder),
		cancelText = stringResource(id = com.sapuseven.untis.core.ui.R.string.all_cancel),
		onBackPressed = onBackPressed,
		navigationIcon = {
			UltraGlassIconButton(onClick = onBackPressed) {
				UltraIcon(
					imageVector = UltraIcons.Back,
					contentDescription = stringResource(id = com.sapuseven.untis.core.ui.R.string.all_back),
					tint = UltraPalette.textPrimary(isDark)
				)
			}
		},
	) { innerPadding, _, searchState, listContentModifier, searchResultsModifier ->
		val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
		val basePadding = PaddingValues(
			start = 12.dp,
			end = 12.dp,
			top = innerPadding.calculateTopPadding() + 8.dp,
			bottom = innerPadding.calculateBottomPadding() + bottomInset + 20.dp,
		)
		Box(modifier = Modifier.fillMaxSize()) {
			if (searchState.isContentVisible) {
				LazyColumn(
					state = pageListState,
					verticalArrangement = Arrangement.spacedBy(12.dp),
					modifier = listContentModifier.fillMaxSize(),
					contentPadding = basePadding,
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
									UltraIcon(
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
									UltraIcon(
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
									UltraIcon(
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
									UltraIcon(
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
									UltraIcon(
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

			if (searchState.isResultsVisible) {
				LazyColumn(
					state = resultsListState,
					verticalArrangement = Arrangement.spacedBy(12.dp),
					modifier = searchResultsModifier.fillMaxSize(),
					contentPadding = basePadding,
				) {
					if (searchResults.isEmpty()) {
						item {
							UltraSurfaceCard(
								cornerRadius = 16.dp,
								insideMargin = PaddingValues(horizontal = 20.dp, vertical = 28.dp),
								modifier = Modifier.fillMaxWidth(),
							) {
								UltraText(
									text = stringResource(id = R.string.feature_settings_search_empty),
									fontSize = 14.sp,
									color = UltraPalette.textSecondary(isDark),
									modifier = Modifier.align(Alignment.CenterHorizontally),
								)
							}
						}
					} else {
						item {
							UltraSurfaceCard(
								cornerRadius = 16.dp,
								insideMargin = PaddingValues(0.dp),
								modifier = Modifier.fillMaxWidth(),
							) {
								searchResults.forEachIndexed { idx, entry ->
									SettingsSearchResultRow(
										entry = entry,
										showDivider = idx < searchResults.lastIndex,
										onClick = {
											performHaptic(UltraHaptic.Tap)
											focusManager.clearFocus()
											onNavigate(entry.route)
										},
									)
								}
							}
						}
					}
				}
			}
		}
	}
}

@Composable
private fun SettingsSearchResultRow(
	entry: ResolvedSettingsSearchEntry,
	showDivider: Boolean,
	onClick: () -> Unit,
) {
	val isDark = LocalIsDarkTheme.current
	val badgeShape = remember { SquircleShape(8.dp) }

	Column(modifier = Modifier.fillMaxWidth()) {
		Row(
			verticalAlignment = Alignment.CenterVertically,
			modifier = Modifier
				.fillMaxWidth()
				.clickable(onClick = onClick)
				.padding(horizontal = 16.dp, vertical = 12.dp),
		) {
			Column(modifier = Modifier.weight(1f)) {
				UltraText(
					text = entry.title,
					fontSize = 15.sp,
					fontWeight = FontWeight.Medium,
					color = UltraPalette.textPrimary(isDark),
					maxLines = 1,
					overflow = TextOverflow.Ellipsis,
				)
				if (entry.summary.isNotBlank()) {
					Spacer(Modifier.height(2.dp))
					UltraText(
						text = entry.summary,
						fontSize = 12.5.sp,
						color = UltraPalette.textSecondary(isDark),
						maxLines = 2,
						overflow = TextOverflow.Ellipsis,
					)
				}
				Spacer(Modifier.height(6.dp))
				UltraText(
					text = entry.categoryTitle,
					fontSize = 11.sp,
					fontWeight = FontWeight.SemiBold,
					color = UltraTheme.colorScheme.primary,
					modifier = Modifier
						.clip(badgeShape)
						.background(UltraTheme.colorScheme.primary.copy(alpha = 0.12f))
						.padding(horizontal = 7.dp, vertical = 2.dp),
				)
			}

			Spacer(Modifier.width(10.dp))

			UltraIcon(
				imageVector = UltraIcons.ChevronForward,
				contentDescription = null,
				tint = UltraPalette.textMuted(isDark),
				modifier = Modifier.size(16.dp),
			)
		}

		if (showDivider) {
			UltraHorizontalDivider(
				color = UltraPalette.hairline(isDark),
				modifier = Modifier.padding(horizontal = 16.dp),
			)
		}
	}
}
