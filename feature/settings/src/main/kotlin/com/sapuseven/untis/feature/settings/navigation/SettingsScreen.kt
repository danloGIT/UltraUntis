package com.sapuseven.untis.feature.settings.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sapuseven.untis.core.ui.branding.BrandHeroBanner
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.EdgeSpecular
import com.sapuseven.untis.core.ui.common.LocalAnimationSpeedScale
import com.sapuseven.untis.core.ui.common.LocalBackdrop
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraGlassScaffold
import com.sapuseven.untis.core.ui.common.UltraHaptic
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.UltraSurfaceCard
import com.sapuseven.untis.core.ui.common.rememberUltraHaptics
import com.sapuseven.untis.core.ui.common.ultraEntrance
import com.sapuseven.untis.core.ui.common.ultraPressScale
import com.sapuseven.untis.core.ui.common.ultraSpring
import com.sapuseven.untis.core.ui.functional.None
import com.sapuseven.untis.core.ui.glass.ultraFrostedBar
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
import top.yukonga.miuix.kmp.icon.glass.ChevronForward
import top.yukonga.miuix.kmp.icon.glass.Close
import top.yukonga.miuix.kmp.icon.glass.Search
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun SettingsScreen(
	@Suppress("UNUSED_PARAMETER") onBackPressed: () -> Unit,
	transitionState: SettingsTransitionState,
	onNavigate: (route: Any, originSlotKey: String, originBounds: Rect?, cornerRadius: Dp) -> Unit,
	viewModel: SettingsViewModel = hiltViewModel(),
) {
	val isDark = LocalIsDarkTheme.current
	val context = LocalContext.current
	val density = LocalDensity.current
	val speedScale = LocalAnimationSpeedScale.current
	val touchSlopPx = LocalViewConfiguration.current.touchSlop
	val performHaptic = rememberUltraHaptics()
	val listState = rememberLazyListState()
	val keyboardController = LocalSoftwareKeyboardController.current
	val developerUnlocked by viewModel.developerModeUnlocked.collectAsStateWithLifecycle()
	var searchQuery by rememberSaveable { mutableStateOf("") }
	var searchBarRevealed by rememberSaveable { mutableStateOf(false) }
	var pullOffsetPx by remember { mutableFloatStateOf(0f) }

	val revealThresholdPx = with(density) { 52.dp.toPx() }
	val collapseThresholdPx = with(density) { 40.dp.toPx() }
	val isSearchVisible = searchBarRevealed || searchQuery.isNotEmpty()
	val revealTarget = if (isSearchVisible) 1f else (pullOffsetPx / revealThresholdPx).coerceIn(0f, 1f)
	val revealFraction by animateFloatAsState(
		targetValue = revealTarget,
		animationSpec = ultraSpring(dampingRatio = 0.86f, baseStiffness = 460f, speedScale = speedScale),
		label = "settingsSearchReveal",
	)

	LaunchedEffect(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset) {
		if (searchBarRevealed && searchQuery.isEmpty() &&
			(listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 24)
		) {
			searchBarRevealed = false
			keyboardController?.hide()
		}
	}

	BackHandler(enabled = searchBarRevealed || searchQuery.isNotBlank()) {
		searchQuery = ""
		searchBarRevealed = false
		keyboardController?.hide()
	}

	fun slotContentAlpha(slotKey: String): Float {
		if (!transitionState.isTransitioning || transitionState.activeOriginSlotKey != slotKey) return 1f
		return (1f - (transitionState.expandProgress / 0.40f)).coerceIn(0f, 1f)
	}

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
			Box(
				modifier = Modifier
					.fillMaxWidth()
					.ultraFrostedBar(
						backdrop = LocalBackdrop.current,
						shape = RectangleShape,
						blurRadius = 14.dp,
						darkAlpha = 0.50f,
						lightAlpha = 0.62f,
						edge = EdgeSpecular.Bottom,
					)
					.statusBarsPadding()
			) {
				if (revealFraction > 0.01f) {
					Box(
						contentAlignment = Alignment.Center,
						modifier = Modifier
							.fillMaxWidth()
							.height((66f * revealFraction).dp)
							.clipToBounds()
							.graphicsLayer {
								alpha = revealFraction
								scaleY = 0.85f + 0.15f * revealFraction
							}
							.padding(horizontal = 12.dp, vertical = 10.dp)
					) {
						val fieldShape = remember { RoundedCornerShape(50) }
						val searchFocusRequester = remember { FocusRequester() }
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
								.focusRequester(searchFocusRequester),
							decorationBox = { innerTextField ->
								Row(
									verticalAlignment = Alignment.CenterVertically,
									modifier = Modifier
										.fillMaxWidth()
										.heightIn(min = 46.dp)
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
										.padding(horizontal = 16.dp, vertical = 10.dp),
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
													indication = LocalIndication.current,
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
					}
				}
			}
		},
		contentWindowInsets = WindowInsets.None
	) { innerPadding ->
		val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
		LazyColumn(
			state = listState,
			verticalArrangement = Arrangement.spacedBy(12.dp),
			modifier = Modifier
				.fillMaxSize()
				.pointerInput(Unit) {
					awaitEachGesture {
						val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
						val startY = down.position.y
						val atTop = listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
						var latchedThisGesture = false
						while (true) {
							val event = awaitPointerEvent(pass = PointerEventPass.Initial)
							val pressedChange = event.changes.firstOrNull { it.pressed } ?: break
							val dy = pressedChange.position.y - startY
							if (!searchBarRevealed && atTop && dy > touchSlopPx) {
								val clamped = (dy - touchSlopPx).coerceIn(0f, revealThresholdPx * 1.35f)
								pullOffsetPx = clamped
								if (clamped >= revealThresholdPx && !latchedThisGesture) {
									latchedThisGesture = true
									searchBarRevealed = true
									pullOffsetPx = 0f
									performHaptic(UltraHaptic.Tick)
								}
							} else if (searchBarRevealed && searchQuery.isEmpty() && dy < -collapseThresholdPx) {
								searchBarRevealed = false
								keyboardController?.hide()
							}
						}
						pullOffsetPx = 0f
					}
				},
			contentPadding = PaddingValues(
				start = 12.dp,
				end = 12.dp,
				top = innerPadding.calculateTopPadding() + 8.dp,
				bottom = innerPadding.calculateBottomPadding() + bottomInset + 96.dp,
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
								val slotKey = "search:${entry.title}:${entry.categoryTitle}"
								SettingsSearchResultRow(
									entry = entry,
									showDivider = idx < searchResults.lastIndex,
									contentAlpha = slotContentAlpha(slotKey),
									onClick = { bounds ->
										performHaptic(UltraHaptic.Tap)
										onNavigate(entry.route, slotKey, bounds, 14.dp)
									},
								)
							}
						}
					}
				}
			} else {
				item {
					var heroBounds by remember { mutableStateOf<Rect?>(null) }
					BrandHeroBanner(
						subtitle = stringResource(id = R.string.feature_settings_brand_hero_subtitle),
						onClick = { onNavigate(SettingsRoute.Styling, "hero", heroBounds, 16.dp) },
						modifier = Modifier
							.fillMaxWidth()
							.onGloballyPositioned { heroBounds = it.boundsInRoot() }
							.graphicsLayer { alpha = slotContentAlpha("hero") }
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
							contentAlpha = slotContentAlpha("category:General"),
							onNavigate = { onNavigate(it, "category:General", null, 14.dp) },
							onNavigateWithOrigin = { route, bounds -> onNavigate(route, "category:General", bounds, 14.dp) },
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
							contentAlpha = slotContentAlpha("category:Styling"),
							onNavigate = { onNavigate(it, "category:Styling", null, 14.dp) },
							onNavigateWithOrigin = { route, bounds -> onNavigate(route, "category:Styling", bounds, 14.dp) },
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
							contentAlpha = slotContentAlpha("category:Timetable"),
							onNavigate = { onNavigate(it, "category:Timetable", null, 14.dp) },
							onNavigateWithOrigin = { route, bounds -> onNavigate(route, "category:Timetable", bounds, 14.dp) },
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
							contentAlpha = slotContentAlpha("category:Notifications"),
							onNavigate = { onNavigate(it, "category:Notifications", null, 14.dp) },
							onNavigateWithOrigin = { route, bounds -> onNavigate(route, "category:Notifications", bounds, 14.dp) },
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
							contentAlpha = slotContentAlpha("category:About"),
							onNavigate = { onNavigate(it, "category:About", null, 14.dp) },
							onNavigateWithOrigin = { route, bounds -> onNavigate(route, "category:About", bounds, 14.dp) },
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
	contentAlpha: Float = 1f,
	onClick: (Rect?) -> Unit,
) {
	val isDark = LocalIsDarkTheme.current
	val badgeShape = remember { SquircleShape(8.dp) }
	val rowHighlightShape = remember { SquircleShape(14.dp) }
	val rowInteraction = remember { MutableInteractionSource() }
	var rowBounds by remember { mutableStateOf<Rect?>(null) }

	Column(modifier = Modifier.fillMaxWidth()) {
		Row(
			verticalAlignment = Alignment.CenterVertically,
			modifier = Modifier
				.fillMaxWidth()
				.padding(horizontal = 4.dp, vertical = 2.dp)
				.onGloballyPositioned { rowBounds = it.boundsInRoot() }
				.ultraPressScale(rowInteraction, pressedScale = 0.98f, bouncy = false)
				.clip(rowHighlightShape)
				.clickable(
					interactionSource = rowInteraction,
					indication = LocalIndication.current,
					onClick = { onClick(rowBounds) },
				)
				.graphicsLayer { alpha = contentAlpha }
				.padding(horizontal = 12.dp, vertical = 10.dp),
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
