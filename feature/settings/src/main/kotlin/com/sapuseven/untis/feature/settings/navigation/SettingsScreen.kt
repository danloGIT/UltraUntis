package com.sapuseven.untis.feature.settings.navigation

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavHostController
import com.sapuseven.untis.core.ui.branding.BrandHeroBanner
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.EdgeSpecular
import com.sapuseven.untis.core.ui.common.InAppTutorialTarget
import com.sapuseven.untis.core.ui.common.LocalAnimationSpeedScale
import com.sapuseven.untis.core.ui.common.LocalBackdrop
import com.sapuseven.untis.core.ui.common.LocalInAppTutorial
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraGlassScaffold
import com.sapuseven.untis.core.ui.common.UltraHaptic
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.UltraSurfaceCard
import com.sapuseven.untis.core.ui.common.rememberUltraHaptics
import com.sapuseven.untis.core.ui.common.tutorialTarget
import com.sapuseven.untis.core.ui.common.ultraEntrance
import com.sapuseven.untis.core.ui.common.ultraPressScale
import com.sapuseven.untis.core.ui.common.ultraSmoothSpring
import com.sapuseven.untis.core.ui.common.ultraSpring
import com.sapuseven.untis.core.ui.functional.None
import com.sapuseven.untis.core.ui.glass.ultraFrostedBar
import com.sapuseven.untis.feature.settings.R
import com.sapuseven.untis.feature.settings.ResolvedSettingsSearchEntry
import com.sapuseven.untis.feature.settings.SettingsCategory
import com.sapuseven.untis.feature.settings.SettingsCategoryRowContent
import com.sapuseven.untis.feature.settings.SettingsOptionPreviewDialog
import com.sapuseven.untis.feature.settings.SettingsSearchCatalog
import com.sapuseven.untis.feature.settings.SettingsViewModel
import com.sapuseven.untis.feature.settings.filterSettingsSearch
import com.sapuseven.untis.feature.settings.fragments.SettingsCategoryAbout
import com.sapuseven.untis.feature.settings.fragments.SettingsCategoryBreakNotifications
import com.sapuseven.untis.feature.settings.fragments.SettingsCategoryDeveloper
import com.sapuseven.untis.feature.settings.fragments.SettingsCategoryGeneral
import com.sapuseven.untis.feature.settings.fragments.SettingsCategoryHomeworkReminders
import com.sapuseven.untis.feature.settings.fragments.SettingsCategoryLessonAlerts
import com.sapuseven.untis.feature.settings.fragments.SettingsCategoryNotifications
import com.sapuseven.untis.feature.settings.fragments.SettingsCategoryStyling
import com.sapuseven.untis.feature.settings.fragments.SettingsCategoryTimetable
import com.sapuseven.untis.feature.settings.fragments.SettingsCategoryTimetableColors
import com.sapuseven.untis.feature.settings.fragments.SettingsCategoryTimetableTileLayout
import com.sapuseven.untis.feature.settings.fragments.SettingsCategoryWakeUpAlarms
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.ChevronForward
import top.yukonga.miuix.kmp.icon.glass.Close
import top.yukonga.miuix.kmp.icon.glass.Search
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

private data class SettingsPreviewRequest(
	val route: Any,
	val title: String,
	val summary: String?,
	val slotKey: String,
	val bounds: Rect?,
	val cornerRadius: Dp,
	val iconColor: Color?,
	val icon: (@Composable () -> Unit)?,
	val originPreview: (@Composable (arrowProgress: Float) -> Unit)?,
)

@Composable
fun SettingsScreen(
	navController: NavHostController,
	@Suppress("UNUSED_PARAMETER") onBackPressed: () -> Unit,
	transitionState: SettingsTransitionState,
	onNavigate: (
		route: Any,
		originSlotKey: String,
		originBounds: Rect?,
		cornerRadius: Dp,
		originPreview: (@Composable (arrowProgress: Float) -> Unit)?,
	) -> Unit,
	onRegisterReselectAction: ((() -> Unit)?) -> Unit = {},
	viewModel: SettingsViewModel = hiltViewModel(),
) {
	val skipEntrance = remember { transitionState.isTransitioning }
	val isDark = LocalIsDarkTheme.current
	val context = LocalContext.current
	val density = LocalDensity.current
	val speedScale = LocalAnimationSpeedScale.current
	val touchSlopPx = LocalViewConfiguration.current.touchSlop
	val performHaptic = rememberUltraHaptics()
	val listState = rememberLazyListState()
	val scope = rememberCoroutineScope()
	val keyboardController = LocalSoftwareKeyboardController.current
	val developerUnlocked by viewModel.developerModeUnlocked.collectAsStateWithLifecycle()
	var searchQuery by rememberSaveable { mutableStateOf("") }
	var searchBarRevealed by rememberSaveable { mutableStateOf(false) }

	DisposableEffect(listState) {
		onRegisterReselectAction {
			if (searchBarRevealed && searchQuery.isEmpty()) {
				searchBarRevealed = false
				keyboardController?.hide()
			}
			scope.launch {
				listState.animateScrollToItem(0)
			}
		}
		onDispose {
			onRegisterReselectAction(null)
		}
	}
	var pullOffsetPx by remember { mutableFloatStateOf(0f) }
	var activePreview by remember { mutableStateOf<SettingsPreviewRequest?>(null) }
	var renderedPreview by remember { mutableStateOf<SettingsPreviewRequest?>(null) }
	var isPreviewOverlayActive by remember { mutableStateOf(false) }
	val tutorialState = LocalInAppTutorial.current
	LaunchedEffect(activePreview) {
		if (activePreview != null) {
			renderedPreview = activePreview
		}
		tutorialState?.onSettingsPreviewVisibilityChanged(activePreview != null)
	}
	LaunchedEffect(searchBarRevealed) {
		if (searchBarRevealed) {
			tutorialState?.onSettingsSearchRevealed()
		}
	}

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
		if (transitionState.isTransitioning && transitionState.isOverlayMounted && transitionState.activeOriginSlotKey == slotKey) {
			return 0f
		}
		if (isPreviewOverlayActive && renderedPreview?.slotKey == slotKey) {
			return 0f
		}
		return 1f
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
	val bgProgress = if (transitionState.isTransitioning) transitionState.expandProgress.coerceIn(0f, 1f) else 0f
	val isBgMorphing = bgProgress > 0.002f && bgProgress < 0.999f
	val blurCurve = (bgProgress / 0.75f).coerceIn(0f, 1f)
	val easedBlur = blurCurve * blurCurve * (3f - 2f * blurCurve)
	val bgBlurStep = if (isBgMorphing && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
		((12f * easedBlur) * 2f).roundToInt().coerceAtLeast(0)
	} else {
		0
	}
	val bgBlurEffect = remember(bgBlurStep, density) {
		if (bgBlurStep > 0 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
			val px = with(density) { (bgBlurStep * 0.5f).dp.toPx() }
			BlurEffect(px, px, TileMode.Clamp)
		} else {
			null
		}
	}

	val canvasColor = UltraPalette.canvas(isDark)
	Box(
		modifier = Modifier
			.fillMaxSize()
			.background(canvasColor)
	) {
	Box(
		modifier = Modifier
			.fillMaxSize()
			.graphicsLayer {
				val bgScale = if (isBgMorphing) 1f - 0.035f * bgProgress else 1f
				scaleX = bgScale
				scaleY = bgScale
				renderEffect = bgBlurEffect
			}
	) {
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
			verticalArrangement = if (isSearching && searchResults.isNotEmpty()) Arrangement.spacedBy(0.dp) else Arrangement.spacedBy(12.dp),
			modifier = Modifier
				.fillMaxSize()
				.pointerInput(Unit) {
					awaitEachGesture {
						val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
						val startY = down.position.y
						val atTop = listState.firstVisibleItemIndex == 0 && listState.firstVisibleItemScrollOffset == 0
						var crossedRevealThreshold = false
						while (true) {
							val event = awaitPointerEvent(pass = PointerEventPass.Initial)
							val pressedChange = event.changes.firstOrNull { it.pressed } ?: break
							val dy = pressedChange.position.y - startY
							if (!searchBarRevealed && atTop && dy > touchSlopPx) {
								val clamped = (dy - touchSlopPx).coerceIn(0f, revealThresholdPx * 1.35f)
								pullOffsetPx = clamped
								val nowCrossed = clamped >= revealThresholdPx
								if (nowCrossed && !crossedRevealThreshold) {
									crossedRevealThreshold = true
									searchBarRevealed = true
									pullOffsetPx = 0f
									performHaptic(UltraHaptic.Tick)
								} else if (!nowCrossed) {
									crossedRevealThreshold = false
								}
							} else if (searchBarRevealed && searchQuery.isEmpty() && dy < -collapseThresholdPx) {
								searchBarRevealed = false
								crossedRevealThreshold = false
								keyboardController?.hide()
							}
						}
						crossedRevealThreshold = false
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
							cornerRadius = 22.dp,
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
					itemsIndexed(
						items = searchResults,
						key = { _, entry -> "search:${entry.title}:${entry.categoryTitle}" },
					) { idx, entry ->
						val slotKey = "search:${entry.title}:${entry.categoryTitle}"
						val primaryColor = MiuixTheme.colorScheme.primary
						val rowContainerShape = SquircleShape(
							topStart = if (idx == 0) 22.dp else 0.dp,
							topEnd = if (idx == 0) 22.dp else 0.dp,
							bottomEnd = if (idx == searchResults.lastIndex) 22.dp else 0.dp,
							bottomStart = if (idx == searchResults.lastIndex) 22.dp else 0.dp,
						)
						val rowPreview: @Composable (Float) -> Unit = { arrowProgress ->
							SettingsSearchResultRowContent(
								entry = entry,
								chevronOffsetX = (10f * arrowProgress).dp,
							)
						}
						Box(
							modifier = Modifier
								.fillMaxWidth()
								.clip(rowContainerShape)
								.background(UltraPalette.card(isDark)),
						) {
							SettingsSearchResultRow(
								entry = entry,
								showDivider = idx < searchResults.lastIndex,
								contentAlpha = slotContentAlpha(slotKey),
								onClick = { bounds ->
									performHaptic(UltraHaptic.Tap)
									onNavigate(entry.route, slotKey, bounds, 18.dp, rowPreview)
								},
								onHoldPreview = { bounds ->
									activePreview = SettingsPreviewRequest(
										route = entry.route,
										title = entry.title,
										summary = entry.summary.takeIf { it.isNotBlank() },
										slotKey = slotKey,
										bounds = bounds,
										cornerRadius = 18.dp,
										iconColor = primaryColor,
										icon = null,
										originPreview = rowPreview,
									)
								},
							)
						}
					}
				}
			} else {
				item {
					var heroBounds by remember { mutableStateOf<Rect?>(null) }
					val heroSubtitle = stringResource(id = R.string.feature_settings_brand_hero_subtitle)
					val stylingPreviewTitle = stringResource(id = R.string.feature_settings_preferences_styling)
					val stylingPreviewSummary = stringResource(id = R.string.feature_settings_preferences_styling_summary)
					val heroPreview: @Composable (Float) -> Unit = { arrowProgress ->
						BrandHeroBanner(
							subtitle = heroSubtitle,
							onClick = null,
							showChevron = true,
							chevronOffsetX = (10f * arrowProgress).dp,
							modifier = Modifier.fillMaxWidth(),
						)
					}
					BrandHeroBanner(
						subtitle = heroSubtitle,
						onClick = {
							onNavigate(SettingsRoute.Styling, "hero", heroBounds, 26.dp, heroPreview)
						},
						onHoldPreview = {
							activePreview = SettingsPreviewRequest(
								route = SettingsRoute.Styling,
								title = stylingPreviewTitle,
								summary = stylingPreviewSummary,
								slotKey = "hero",
								bounds = heroBounds,
								cornerRadius = 26.dp,
								iconColor = Color(0xFFFF4F79),
								icon = {
									Icon(
										painter = painterResource(id = R.drawable.settings_styling),
										contentDescription = null,
									)
								},
								originPreview = heroPreview,
							)
						},
						modifier = Modifier
							.fillMaxWidth()
							.tutorialTarget(InAppTutorialTarget.SETTINGS_TOP_AREA)
							.onGloballyPositioned { heroBounds = it.boundsInRoot() }
							.graphicsLayer { alpha = slotContentAlpha("hero") }
							.then(if (skipEntrance) Modifier else Modifier.ultraEntrance(index = 0)),
					)
				}

				item {
					UltraSurfaceCard(
						cornerRadius = 22.dp,
						insideMargin = PaddingValues(0.dp),
						modifier = Modifier
							.fillMaxWidth()
							.then(if (skipEntrance) Modifier else Modifier.ultraEntrance(index = 1)),
					) {
						val generalTitle = stringResource(id = R.string.feature_settings_preferences_general)
						val generalSummary = stringResource(id = R.string.feature_settings_preferences_general_summary)
						val generalColor = Color(0xFF2F7CF6)
						val generalIcon: @Composable () -> Unit = {
							Icon(
								painter = painterResource(id = R.drawable.feature_settings_general),
								contentDescription = null
							)
						}
						val generalPreview: @Composable (Float) -> Unit = { arrowProgress ->
							SettingsCategoryRowContent(
								title = generalTitle,
								summary = generalSummary,
								icon = generalIcon,
								iconColor = generalColor,
								chevronOffsetX = (10f * arrowProgress).dp,
							)
						}
						SettingsCategory(
							key = SettingsRoute.General,
							title = generalTitle,
							summary = generalSummary,
							iconBackgroundColor = generalColor,
							icon = generalIcon,
							showDivider = true,
							contentAlpha = slotContentAlpha("category:General"),
							modifier = Modifier.tutorialTarget(InAppTutorialTarget.SETTINGS_FIRST_OPTION),
							onNavigate = {
								onNavigate(it, "category:General", null, 18.dp, generalPreview)
							},
							onNavigateWithOrigin = { route, bounds ->
								onNavigate(route, "category:General", bounds, 18.dp, generalPreview)
							},
							onHoldPreview = { route, bounds ->
								activePreview = SettingsPreviewRequest(
									route = route,
									title = generalTitle,
									summary = generalSummary,
									slotKey = "category:General",
									bounds = bounds,
									cornerRadius = 18.dp,
									iconColor = generalColor,
									icon = generalIcon,
									originPreview = generalPreview,
								)
							},
						)

						val stylingTitle = stringResource(id = R.string.feature_settings_preferences_styling)
						val stylingSummary = stringResource(id = R.string.feature_settings_preferences_styling_summary)
						val stylingColor = Color(0xFFFF4F79)
						val stylingIcon: @Composable () -> Unit = {
							Icon(
								painter = painterResource(id = R.drawable.settings_styling),
								contentDescription = null
							)
						}
						val stylingPreview: @Composable (Float) -> Unit = { arrowProgress ->
							SettingsCategoryRowContent(
								title = stylingTitle,
								summary = stylingSummary,
								icon = stylingIcon,
								iconColor = stylingColor,
								chevronOffsetX = (10f * arrowProgress).dp,
							)
						}
						SettingsCategory(
							key = SettingsRoute.Styling,
							title = stylingTitle,
							summary = stylingSummary,
							iconBackgroundColor = stylingColor,
							icon = stylingIcon,
							showDivider = true,
							contentAlpha = slotContentAlpha("category:Styling"),
							onNavigate = {
								onNavigate(it, "category:Styling", null, 18.dp, stylingPreview)
							},
							onNavigateWithOrigin = { route, bounds ->
								onNavigate(route, "category:Styling", bounds, 18.dp, stylingPreview)
							},
							onHoldPreview = { route, bounds ->
								activePreview = SettingsPreviewRequest(
									route = route,
									title = stylingTitle,
									summary = stylingSummary,
									slotKey = "category:Styling",
									bounds = bounds,
									cornerRadius = 18.dp,
									iconColor = stylingColor,
									icon = stylingIcon,
									originPreview = stylingPreview,
								)
							},
						)

						val timetableTitle = stringResource(id = R.string.feature_settings_preferences_timetable)
						val timetableSummary = stringResource(id = R.string.feature_settings_preferences_timetable_summary)
						val timetableColor = Color(0xFF1DB974)
						val timetableIcon: @Composable () -> Unit = {
							Icon(
								painter = painterResource(id = R.drawable.settings_timetable),
								contentDescription = null
							)
						}
						val timetablePreview: @Composable (Float) -> Unit = { arrowProgress ->
							SettingsCategoryRowContent(
								title = timetableTitle,
								summary = timetableSummary,
								icon = timetableIcon,
								iconColor = timetableColor,
								chevronOffsetX = (10f * arrowProgress).dp,
							)
						}
						SettingsCategory(
							key = SettingsRoute.Timetable(),
							title = timetableTitle,
							summary = timetableSummary,
							iconBackgroundColor = timetableColor,
							icon = timetableIcon,
							showDivider = true,
							contentAlpha = slotContentAlpha("category:Timetable"),
							onNavigate = {
								onNavigate(it, "category:Timetable", null, 18.dp, timetablePreview)
							},
							onNavigateWithOrigin = { route, bounds ->
								onNavigate(route, "category:Timetable", bounds, 18.dp, timetablePreview)
							},
							onHoldPreview = { route, bounds ->
								activePreview = SettingsPreviewRequest(
									route = route,
									title = timetableTitle,
									summary = timetableSummary,
									slotKey = "category:Timetable",
									bounds = bounds,
									cornerRadius = 18.dp,
									iconColor = timetableColor,
									icon = timetableIcon,
									originPreview = timetablePreview,
								)
							},
						)

						val notifTitle = stringResource(id = R.string.feature_settings_preferences_notifications)
						val notifSummary = stringResource(id = R.string.feature_settings_preferences_notifications_summary)
						val notifColor = Color(0xFFFF8A1F)
						val notifIcon: @Composable () -> Unit = {
							Icon(
								painter = painterResource(id = R.drawable.settings_notifications),
								contentDescription = null
							)
						}
						val notifPreview: @Composable (Float) -> Unit = { arrowProgress ->
							SettingsCategoryRowContent(
								title = notifTitle,
								summary = notifSummary,
								icon = notifIcon,
								iconColor = notifColor,
								chevronOffsetX = (10f * arrowProgress).dp,
							)
						}
						SettingsCategory(
							key = SettingsRoute.Notifications,
							title = notifTitle,
							summary = notifSummary,
							iconBackgroundColor = notifColor,
							icon = notifIcon,
							showDivider = false,
							contentAlpha = slotContentAlpha("category:Notifications"),
							onNavigate = {
								onNavigate(it, "category:Notifications", null, 18.dp, notifPreview)
							},
							onNavigateWithOrigin = { route, bounds ->
								onNavigate(route, "category:Notifications", bounds, 18.dp, notifPreview)
							},
							onHoldPreview = { route, bounds ->
								activePreview = SettingsPreviewRequest(
									route = route,
									title = notifTitle,
									summary = notifSummary,
									slotKey = "category:Notifications",
									bounds = bounds,
									cornerRadius = 18.dp,
									iconColor = notifColor,
									icon = notifIcon,
									originPreview = notifPreview,
								)
							},
						)
					}
				}

				item {
					UltraSurfaceCard(
						cornerRadius = 22.dp,
						insideMargin = PaddingValues(0.dp),
						modifier = Modifier
							.fillMaxWidth()
							.then(if (skipEntrance) Modifier else Modifier.ultraEntrance(index = 2)),
					) {
						val aboutTitle = stringResource(id = R.string.feature_settings_preferences_info)
						val aboutSummary = stringResource(id = R.string.feature_settings_preferences_info_summary)
						val aboutColor = Color(0xFF5856D6)
						val aboutIcon: @Composable () -> Unit = {
							Icon(
								painter = painterResource(id = R.drawable.feature_settings_info),
								contentDescription = null
							)
						}
						val aboutPreview: @Composable (Float) -> Unit = { arrowProgress ->
							SettingsCategoryRowContent(
								title = aboutTitle,
								summary = aboutSummary,
								icon = aboutIcon,
								iconColor = aboutColor,
								chevronOffsetX = (10f * arrowProgress).dp,
							)
						}
						SettingsCategory(
							key = SettingsRoute.About,
							title = aboutTitle,
							summary = aboutSummary,
							iconBackgroundColor = aboutColor,
							icon = aboutIcon,
							showDivider = false,
							contentAlpha = slotContentAlpha("category:About"),
							onNavigate = {
								onNavigate(it, "category:About", null, 18.dp, aboutPreview)
							},
							onNavigateWithOrigin = { route, bounds ->
								onNavigate(route, "category:About", bounds, 18.dp, aboutPreview)
							},
							onHoldPreview = { route, bounds ->
								activePreview = SettingsPreviewRequest(
									route = route,
									title = aboutTitle,
									summary = aboutSummary,
									slotKey = "category:About",
									bounds = bounds,
									cornerRadius = 18.dp,
									iconColor = aboutColor,
									icon = aboutIcon,
									originPreview = aboutPreview,
								)
							},
						)
					}
				}
			}
		}
	}

	val preview = renderedPreview
	SettingsOptionPreviewDialog(
		show = activePreview != null,
		title = preview?.title.orEmpty(),
		summary = preview?.summary,
		iconColor = preview?.iconColor,
		icon = preview?.icon,
		originBounds = preview?.bounds,
		originCornerRadius = preview?.cornerRadius ?: 18.dp,
		originPreview = preview?.originPreview?.let { fn -> { fn(0f) } },
		onOverlayActiveChange = { isPreviewOverlayActive = it },
		onDismiss = { activePreview = null },
		onOpen = {
			preview?.let { req ->
				onNavigate(req.route, req.slotKey, req.bounds, req.cornerRadius, req.originPreview)
			}
		},
	) {
		when (preview?.route) {
			is SettingsRoute.General -> SettingsCategoryGeneral(viewModel)
			is SettingsRoute.Styling -> SettingsCategoryStyling(viewModel)
			is SettingsRoute.Timetable -> SettingsCategoryTimetable(
				navController = navController,
				viewModel = viewModel,
				highlightTitle = (preview.route as SettingsRoute.Timetable).highlightTitle,
			)
			is SettingsRoute.Timetable.TileLayout -> SettingsCategoryTimetableTileLayout(viewModel)
			is SettingsRoute.Timetable.ColorsAndOutlines -> SettingsCategoryTimetableColors(viewModel)
			is SettingsRoute.Notifications -> SettingsCategoryNotifications(
				navController = navController,
				viewModel = viewModel,
			)
			is SettingsRoute.Notifications.WakeUpAlarms -> SettingsCategoryWakeUpAlarms(viewModel)
			is SettingsRoute.Notifications.BreakNotifications -> SettingsCategoryBreakNotifications(viewModel)
			is SettingsRoute.Notifications.LessonAlerts -> SettingsCategoryLessonAlerts(viewModel)
			is SettingsRoute.Notifications.Homework -> SettingsCategoryHomeworkReminders(viewModel)
			is SettingsRoute.About -> SettingsCategoryAbout(navController, viewModel)
			is SettingsRoute.DeveloperSuite -> SettingsCategoryDeveloper(
				viewModel = viewModel,
				onLaunchTimetableStressTest = {},
				onLaunchInfoCenterStressTest = {},
				onRestartWelcome = {},
			)
			else -> {}
		}
	}
	}
	}
}

@Composable
private fun SettingsSearchResultRowContent(
	entry: ResolvedSettingsSearchEntry,
	chevronOffsetX: Dp = 0.dp,
	modifier: Modifier = Modifier,
) {
	val isDark = LocalIsDarkTheme.current
	val layoutDirection = LocalLayoutDirection.current
	val badgeShape = remember { SquircleShape(8.dp) }
	Row(
		verticalAlignment = Alignment.CenterVertically,
		modifier = modifier
			.fillMaxWidth()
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
			modifier = Modifier
				.size(16.dp)
				.graphicsLayer {
					translationX = chevronOffsetX.toPx() * if (layoutDirection == LayoutDirection.Rtl) -1f else 1f
				},
		)
	}
}

@Composable
private fun SettingsSearchResultRow(
	entry: ResolvedSettingsSearchEntry,
	showDivider: Boolean,
	contentAlpha: Float = 1f,
	onClick: (Rect?) -> Unit,
	onHoldPreview: ((Rect?) -> Unit)? = null,
) {
	val isDark = LocalIsDarkTheme.current
	val speedScale = LocalAnimationSpeedScale.current
	val performHaptic = rememberUltraHaptics()
	val rowHighlightShape = remember { SquircleShape(18.dp) }
	val rowInteraction = remember { MutableInteractionSource() }
	val isPressed by rowInteraction.collectIsPressedAsState()
	val arrowOffset = remember { Animatable(0f) }
	var holdPreviewTriggered by remember { mutableStateOf(false) }
	var rowBounds by remember { mutableStateOf<Rect?>(null) }

	LaunchedEffect(isPressed, onHoldPreview) {
		if (isPressed) {
			holdPreviewTriggered = false
			if (onHoldPreview != null) {
				val nudgeJob = launch {
					arrowOffset.animateTo(
						targetValue = 4.5f,
						animationSpec = ultraSpring(dampingRatio = 0.72f, baseStiffness = 520f, speedScale = speedScale),
					)
					arrowOffset.animateTo(
						targetValue = 8.5f,
						animationSpec = tween(durationMillis = 1750, easing = LinearOutSlowInEasing),
					)
				}
				delay(1900L)
				nudgeJob.cancel()
				holdPreviewTriggered = true
				performHaptic(UltraHaptic.Confirm)
				onHoldPreview(rowBounds)
			} else {
				arrowOffset.animateTo(
					targetValue = 4.5f,
					animationSpec = ultraSpring(dampingRatio = 0.72f, baseStiffness = 520f, speedScale = speedScale),
				)
			}
		} else {
			if (holdPreviewTriggered) {
				launch {
					delay(120L)
					holdPreviewTriggered = false
				}
			}
			arrowOffset.animateTo(
				targetValue = 0f,
				animationSpec = ultraSmoothSpring(speedScale = speedScale),
			)
		}
	}

	Column(modifier = Modifier.fillMaxWidth()) {
		SettingsSearchResultRowContent(
			entry = entry,
			chevronOffsetX = arrowOffset.value.dp,
			modifier = Modifier
				.padding(horizontal = 4.dp, vertical = 2.dp)
				.onGloballyPositioned { rowBounds = it.boundsInRoot() }
				.ultraPressScale(rowInteraction, pressedScale = 0.98f, bouncy = false)
				.clip(rowHighlightShape)
				.clickable(
					interactionSource = rowInteraction,
					indication = LocalIndication.current,
					onClick = {
						if (holdPreviewTriggered) {
							holdPreviewTriggered = false
							return@clickable
						}
						onClick(rowBounds)
					},
				)
				.graphicsLayer { alpha = contentAlpha }
		)

		if (showDivider) {
			HorizontalDivider(
				color = UltraPalette.hairline(isDark),
				modifier = Modifier.padding(horizontal = 16.dp),
			)
		}
	}
}
