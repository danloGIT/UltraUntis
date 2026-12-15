package com.sapuseven.untis.feature.settings.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sapuseven.untis.core.ui.branding.BrandHeroBanner
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.LocalAnimationSpeedScale
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraGlassIconButton
import com.sapuseven.untis.core.ui.common.UltraGlassScaffold
import com.sapuseven.untis.core.ui.common.UltraGlassTopAppBar
import com.sapuseven.untis.core.ui.common.UltraHaptic
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.UltraSurfaceCard
import com.sapuseven.untis.core.ui.common.rememberUltraHaptics
import com.sapuseven.untis.core.ui.common.ultraEntrance
import com.sapuseven.untis.core.ui.common.ultraPressScale
import com.sapuseven.untis.core.ui.common.ultraTween
import com.sapuseven.untis.core.ui.functional.None
import com.sapuseven.untis.feature.settings.R
import com.sapuseven.untis.feature.settings.ResolvedSettingsSearchEntry
import com.sapuseven.untis.feature.settings.SettingsCategory
import com.sapuseven.untis.feature.settings.SettingsSearchCatalog
import com.sapuseven.untis.feature.settings.SettingsViewModel
import com.sapuseven.untis.feature.settings.filterSettingsSearch
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.Back
import top.yukonga.miuix.kmp.icon.glass.ChevronForward
import top.yukonga.miuix.kmp.icon.glass.Close
import top.yukonga.miuix.kmp.icon.glass.Search
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun SettingsScreen(
	onBackPressed: () -> Unit,
	onNavigate: (route: Any) -> Unit,
	viewModel: SettingsViewModel = hiltViewModel(),
) {
	val isDark = LocalIsDarkTheme.current
	val context = LocalContext.current
	val performHaptic = rememberUltraHaptics()
	val listState = rememberLazyListState()
	val developerUnlocked by viewModel.developerModeUnlocked.collectAsStateWithLifecycle()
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
	val isSearching = searchQuery.isNotBlank()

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
				},
				bottomContent = {
					val fieldShape = remember { SquircleShape(14.dp) }
					val searchFocusRequester = remember { FocusRequester() }
					val keyboardController = LocalSoftwareKeyboardController.current
					BasicTextField(
						value = searchQuery,
						onValueChange = { searchQuery = it },
						singleLine = true,
						cursorBrush = SolidColor(MiuixTheme.colorScheme.primary),
						textStyle = TextStyle(
							color = UltraPalette.textPrimary(isDark),
							fontSize = 14.sp,
							fontWeight = FontWeight.Medium,
						),
						modifier = Modifier
							.fillMaxWidth()
							.padding(start = 12.dp, end = 12.dp, bottom = 10.dp)
							.focusRequester(searchFocusRequester),
						decorationBox = { innerTextField ->
							Row(
								verticalAlignment = Alignment.CenterVertically,
								modifier = Modifier
									.fillMaxWidth()
									.heightIn(min = 44.dp)
									.clip(fieldShape)
									.background(UltraPalette.raised(isDark).copy(alpha = if (isDark) 0.90f else 0.92f))
									.border(0.75.dp, UltraPalette.hairline(isDark), fieldShape)
									.clickable(
										interactionSource = remember { MutableInteractionSource() },
										indication = null,
									) {
										searchFocusRequester.requestFocus()
										keyboardController?.show()
									}
									.padding(horizontal = 12.dp, vertical = 10.dp),
							) {
								Icon(
									imageVector = MiuixIcons.Glass.Search,
									contentDescription = null,
									tint = UltraPalette.textMuted(isDark),
									modifier = Modifier.size(18.dp),
								)
								Spacer(Modifier.width(10.dp))
								Box(modifier = Modifier.weight(1f)) {
									if (searchQuery.isEmpty()) {
										Text(
											text = stringResource(id = R.string.feature_settings_search_placeholder),
											fontSize = 14.sp,
											color = UltraPalette.textMuted(isDark),
											maxLines = 1,
											overflow = TextOverflow.Ellipsis,
										)
									}
									innerTextField()
								}
								if (searchQuery.isNotEmpty()) {
									Spacer(Modifier.width(8.dp))
									val clearInteraction = remember { MutableInteractionSource() }
									Box(
										contentAlignment = Alignment.Center,
										modifier = Modifier
											.size(22.dp)
											.ultraPressScale(clearInteraction, pressedScale = 0.86f)
											.clip(CircleShape)
											.background(UltraPalette.hairline(isDark))
											.clickable(
												interactionSource = clearInteraction,
												indication = androidx.compose.foundation.LocalIndication.current,
											) {
												performHaptic(UltraHaptic.Tick)
												searchQuery = ""
											},
									) {
										Icon(
											imageVector = MiuixIcons.Glass.Close,
											contentDescription = stringResource(id = R.string.feature_settings_search_clear),
											tint = UltraPalette.textPrimary(isDark),
											modifier = Modifier.size(14.dp),
										)
									}
								}
							}
						},
					)
				},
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
			if (isSearching) {
				if (searchResults.isEmpty()) {
					item {
						UltraSurfaceCard(
							cornerRadius = 16.dp,
							insideMargin = PaddingValues(horizontal = 20.dp, vertical = 28.dp),
							modifier = Modifier.fillMaxWidth(),
						) {
							Text(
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
										onNavigate(entry.route)
									},
								)
							}
						}
					}
				}
			} else {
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
							iconBackgroundColor = Color(0xFF2F7CF6),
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
							iconBackgroundColor = Color(0xFFFF4F79),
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
							iconBackgroundColor = Color(0xFF1DB974),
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
							iconBackgroundColor = Color(0xFFFF8A1F),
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
							iconBackgroundColor = Color(0xFF5856D6),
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
}

@Composable
private fun SettingsSearchResultRow(
	entry: ResolvedSettingsSearchEntry,
	showDivider: Boolean,
	onClick: () -> Unit,
) {
	val isDark = LocalIsDarkTheme.current
	val badgeShape = remember { SquircleShape(8.dp) }
	val rowInteraction = remember { MutableInteractionSource() }

	Column(modifier = Modifier.fillMaxWidth()) {
		Row(
			verticalAlignment = Alignment.CenterVertically,
			modifier = Modifier
				.fillMaxWidth()
				.ultraPressScale(rowInteraction, pressedScale = 0.98f)
				.clickable(
					interactionSource = rowInteraction,
					indication = androidx.compose.foundation.LocalIndication.current,
					onClick = onClick,
				)
				.padding(horizontal = 16.dp, vertical = 12.dp),
		) {
			Column(modifier = Modifier.weight(1f)) {
				Text(
					text = entry.title,
					fontSize = 15.sp,
					fontWeight = FontWeight.Medium,
					color = UltraPalette.textPrimary(isDark),
					maxLines = 1,
					overflow = TextOverflow.Ellipsis,
				)
				if (entry.summary.isNotBlank()) {
					Spacer(Modifier.height(2.dp))
					Text(
						text = entry.summary,
						fontSize = 12.5.sp,
						color = UltraPalette.textSecondary(isDark),
						maxLines = 2,
						overflow = TextOverflow.Ellipsis,
					)
				}
				Spacer(Modifier.height(6.dp))
				Text(
					text = entry.categoryTitle,
					fontSize = 11.sp,
					fontWeight = FontWeight.SemiBold,
					color = MiuixTheme.colorScheme.primary,
					modifier = Modifier
						.clip(badgeShape)
						.background(MiuixTheme.colorScheme.primary.copy(alpha = 0.12f))
						.padding(horizontal = 7.dp, vertical = 2.dp),
				)
			}

			Spacer(Modifier.width(10.dp))

			Icon(
				imageVector = MiuixIcons.Glass.ChevronForward,
				contentDescription = null,
				tint = UltraPalette.textMuted(isDark),
				modifier = Modifier.size(16.dp),
			)
		}

		if (showDivider) {
			HorizontalDivider(
				color = UltraPalette.hairline(isDark),
				modifier = Modifier.padding(horizontal = 16.dp),
			)
		}
	}
}
