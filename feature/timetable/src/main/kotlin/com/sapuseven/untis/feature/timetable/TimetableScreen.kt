package com.sapuseven.untis.feature.timetable

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.sapuseven.untis.core.domain.navigation.FeatureRoute
import com.sapuseven.untis.core.domain.navigation.FeatureRouteItem
import com.sapuseven.untis.core.model.timetable.Element
import com.sapuseven.untis.core.model.timetable.ElementType
import com.sapuseven.untis.core.model.timetable.Period
import com.sapuseven.untis.core.ui.animation.fullscreenDialogAnimationEnter
import com.sapuseven.untis.core.ui.animation.fullscreenDialogAnimationExit
import com.sapuseven.untis.core.ui.branding.LocalAppBrand
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.branding.displayName
import com.sapuseven.untis.core.ui.common.AmbientGlassCanvas
import com.sapuseven.untis.core.ui.common.LocalBackdrop
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraBottomSheet
import com.sapuseven.untis.core.ui.common.UltraDialog
import com.sapuseven.untis.core.ui.common.UltraDockItem
import com.sapuseven.untis.core.ui.common.UltraGlassFloatingDock
import com.sapuseven.untis.core.ui.common.UltraHaptic
import com.sapuseven.untis.core.ui.common.UltraOverlayHost
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.UltraSurfaceCard
import com.sapuseven.untis.core.ui.common.rememberDeviceCornerRadii
import com.sapuseven.untis.core.ui.common.rememberUltraHaptics
import com.sapuseven.untis.core.ui.common.ultraPressBounce
import com.sapuseven.untis.core.ui.common.ultraPressScale
import com.sapuseven.untis.core.ui.dev.DemoDataMasker
import com.sapuseven.untis.core.ui.dev.LocalDemoMode
import com.sapuseven.untis.core.ui.dialogs.ElementPickerDialogFullscreen
import com.sapuseven.untis.core.ui.functional.None
import com.sapuseven.untis.core.ui.functional.bottomInsets
import com.sapuseven.untis.core.ui.functional.insetsPaddingValues
import com.sapuseven.untis.core.ui.glass.LocalLiquidGlassConfig
import com.sapuseven.untis.core.ui.glass.layerBackdrop
import com.sapuseven.untis.core.ui.glass.rememberLayerBackdrop
import com.sapuseven.untis.core.ui.glass.ultraLiquidGlass
import com.sapuseven.untis.feature.timetable.details.PeriodDetailsBottomSheet
import com.sapuseven.untis.feature.timetable.drawer.TimetableDrawerViewModel
import com.sapuseven.untis.feature.timetable.weekview.WeekView
import com.sapuseven.untis.feature.timetable.weekview.WeekViewStyle
import kotlinx.coroutines.launch
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toJavaLocalDate
import kotlinx.datetime.toLocalDateTime
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Ok
import top.yukonga.miuix.kmp.icon.glass.Add
import top.yukonga.miuix.kmp.icon.glass.ChevronForward
import top.yukonga.miuix.kmp.icon.glass.Close
import top.yukonga.miuix.kmp.icon.glass.Date
import top.yukonga.miuix.kmp.icon.glass.Delete
import top.yukonga.miuix.kmp.icon.glass.Edit
import top.yukonga.miuix.kmp.icon.glass.Search
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.time.format.DateTimeFormatter
import java.time.temporal.WeekFields

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun TimetableScreen(
	viewModel: TimetableViewModel = hiltViewModel(),
	drawerViewModel: TimetableDrawerViewModel = hiltViewModel(),
	featureRoutes: @Composable FeatureRoute.() -> List<FeatureRouteItem>,
	sharedTransitionScope: SharedTransitionScope,
	animatedVisibilityScope: AnimatedVisibilityScope,
	onNavigate: (Any) -> Unit,
	onUserListClick: () -> Unit,
	onElementClick: (id: Long?, type: ElementType?) -> Unit,
	@Suppress("UNUSED_PARAMETER")
	onPeriodDetails: (id: Long, type: ElementType, timetablePage: Int, periodIds: List<Long>, initialPeriod: Int) -> Unit,
) {
	val uiState by viewModel.uiState.collectAsStateWithLifecycle()
	val rawElements by viewModel.elements.collectAsStateWithLifecycle()
	val customHomeworks by viewModel.customHomeworks.collectAsStateWithLifecycle()
	val bookmarks by drawerViewModel.bookmarks.collectAsStateWithLifecycle()
	val appBrand = LocalAppBrand.current
	val isDark = LocalIsDarkTheme.current
	val isDemoMode = LocalDemoMode.current
	val elements = remember(rawElements, isDemoMode) {
		if (isDemoMode) DemoDataMasker.maskElementsMap(rawElements) else rawElements
	}
	val displayUserName = remember(uiState.user?.displayName, uiState.user?.id, isDemoMode) {
		if (isDemoMode) {
			DemoDataMasker.maskUserName(uiState.user?.displayName, uiState.user?.id ?: 0L)
		} else {
			uiState.user?.displayName.orEmpty()
		}
	}
	val brandDisplayName = appBrand.displayName()
	val topBarTitle = remember(uiState.title, uiState.currentElement, displayUserName, brandDisplayName, isDemoMode) {
		val currentEl = uiState.currentElement
		when {
			isDemoMode && currentEl != null -> DemoDataMasker.maskElement(currentEl).let { it.longName.ifBlank { it.shortName } }
			isDemoMode -> displayUserName.ifBlank { brandDisplayName }
			else -> uiState.title.ifBlank { brandDisplayName }
		}
	}
	val displayedEvents = remember(uiState.pagerState.events, isDemoMode, uiState.currentElement?.type) {
		if (!isDemoMode) {
			uiState.pagerState.events
		} else {
			val ctxType = uiState.currentElement?.type
			uiState.pagerState.events.mapValues { (_, list) ->
				list.map { event ->
					val maskedPeriod = event.data?.let { DemoDataMasker.maskPeriod(it) }
					if (maskedPeriod == null) {
						event
					} else {
						val topType = if (ctxType == ElementType.TEACHER) ElementType.CLASS else ElementType.TEACHER
						val bottomType = if (ctxType == ElementType.ROOM) ElementType.CLASS else ElementType.ROOM
						val newTop = maskedPeriod.elements.filter { it.type == topType }.joinToString(", ") { it.shortName }
						val newBottom = maskedPeriod.elements.filter { it.type == bottomType }.joinToString(", ") { it.shortName }
						event.copy(top = newTop, bottom = newBottom, data = maskedPeriod)
					}
				}
			}
		}
	}
	val scope = rememberCoroutineScope()

	var jumpToTodaySignal by remember { mutableIntStateOf(0) }
	var showElementPickerType by remember { mutableStateOf<ElementType?>(null) }
	var showBookmarksPicker by remember { mutableStateOf<ElementType?>(null) }
	var showSwitcherSheet by remember { mutableStateOf(false) }
	var showProfileSheet by remember { mutableStateOf(false) }
	var selectedPeriodSheet by remember { mutableStateOf<Pair<List<Period>, Int>?>(null) }

	val glassConfig = LocalLiquidGlassConfig.current
	val timetableBackdrop = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
		rememberLayerBackdrop()
	} else {
		null
	}

	val routes = FeatureRoute.featureRoutes()

	val weekRangeSubtitle = remember(uiState.currentPage, viewModel.weekLogicService) {
		val (start, endExclusive) = viewModel.weekLogicService.dateRangeForPageIndex(uiState.currentPage)
		val end = endExclusive.minus(1, DateTimeUnit.DAY).toJavaLocalDate()
		val startJava = start.toJavaLocalDate()
		val sameMonth = startJava.month == end.month && startJava.year == end.year
		val monthDayFmt = DateTimeFormatter.ofPattern("MMM d")
		val yearFmt = DateTimeFormatter.ofPattern("yyyy")
		if (sameMonth) {
			"${startJava.format(monthDayFmt)} – ${end.dayOfMonth}, ${end.format(yearFmt)}"
		} else {
			"${startJava.format(monthDayFmt)} – ${end.format(monthDayFmt)}, ${end.format(yearFmt)}"
		}
	}

	val lastSyncLabel = stringResource(
		id = R.string.feature_timetable_last_refreshed,
		formatTimeDiff(uiState.pagerState.lastRefresh[uiState.currentPage]?.let {
			uiState.currentTime.epochSeconds - it.epochSeconds
		})
	)

	CompositionLocalProvider(LocalBackdrop provides timetableBackdrop) {
		UltraOverlayHost {
			Scaffold(
				popupHost = {},
				containerColor = UltraPalette.canvas(isDark),
				contentWindowInsets = WindowInsets.None
			) { innerPadding ->
			val insets = insetsPaddingValues()
			val dockClearance = remember(insets) { insets.calculateBottomPadding() + 92.dp }

			Box(
				modifier = Modifier
					.fillMaxSize()
					.padding(innerPadding)
			) {
				if (uiState.needsPersonalTimetable) {
					Box(
						modifier = Modifier
							.fillMaxSize()
							.then(if (timetableBackdrop != null) Modifier.layerBackdrop(timetableBackdrop) else Modifier)
					) {
						AmbientGlassCanvas(modifier = Modifier.fillMaxSize())
					}

					Box(
						contentAlignment = Alignment.Center,
						modifier = Modifier
							.fillMaxSize()
							.padding(24.dp)
					) {
						UltraSurfaceCard(
							cornerRadius = 20.dp,
							insideMargin = PaddingValues(20.dp),
							modifier = Modifier.fillMaxWidth()
						) {
							Column(
								horizontalAlignment = Alignment.CenterHorizontally,
								verticalArrangement = Arrangement.spacedBy(16.dp),
								modifier = Modifier.fillMaxWidth()
							) {
								Text(
									text = stringResource(id = R.string.feature_timetable_main_anonymous_login_info_text),
									fontSize = 15.sp,
									textAlign = TextAlign.Center,
									color = UltraPalette.textSecondary(isDark)
								)
								Box(
									contentAlignment = Alignment.Center,
									modifier = Modifier
										.fillMaxWidth()
										.height(46.dp)
										.clip(SquircleShape(12.dp))
										.background(UltraPalette.textPrimary(isDark))
										.clickable { showElementPickerType = uiState.currentElement?.type ?: ElementType.CLASS }
								) {
									Text(
										text = stringResource(id = R.string.feature_timetable_elementpicker_timetable_select),
										fontSize = 14.sp,
										fontWeight = FontWeight.SemiBold,
										color = UltraPalette.canvas(isDark)
									)
								}
							}
						}
					}
				} else {
					val onPageChangeCallback = remember<suspend (Int) -> Unit>(viewModel) {
						{ pageOffset -> viewModel.onPageChanged(pageOffset) }
					}
					val onReloadCallback = remember<suspend (Int) -> Unit>(viewModel) {
						{ pageOffset -> viewModel.onPageReload(pageOffset) }
					}
					val onItemClickCallback = remember<(List<Period>, Int) -> Unit> {
						{ periods, initialPeriod ->
							if (periods.isNotEmpty()) {
								selectedPeriodSheet = periods to initialPeriod
							}
						}
					}
					val onZoomCallback = remember<suspend (Float) -> Unit>(viewModel) {
						{ zoomLevel -> viewModel.onZoom(zoomLevel) }
					}
					val currentTimeLocal = remember(uiState.currentTime) {
						uiState.currentTime.toLocalDateTime(TimeZone.currentSystemDefault())
					}
					WeekViewStyle(uiState.eventStyle) {
						WeekView(
							events = displayedEvents,
							holidays = uiState.holidays,
							pageRefreshVersions = uiState.pagerState.dataRefreshVersions,
							loading = if (uiState.pagerState.isLoading) true else null,
							weekLogicService = viewModel.weekLogicService,
							backdrop = timetableBackdrop,
							onPageChange = onPageChangeCallback,
							onReload = onReloadCallback,
							onItemClick = onItemClickCallback,
							onZoom = onZoomCallback,
							currentTime = currentTimeLocal,
							startTime = uiState.hourList.firstOrNull()?.startTime ?: LocalTime(8, 0),
							endTime = uiState.hourList.lastOrNull()?.endTime ?: LocalTime(16, 0),
							endTimeOffset = dockClearance,
							initialScale = uiState.zoomLevel,
							enableZoomGesture = uiState.zoomEnabled,
							hourHeight = 74.dp,
							hourList = uiState.hourList,
							hideTimeStamps = uiState.hideTimeStamps,
							dividerWidth = 1f,
							colorScheme = uiState.colorScheme,
							jumpToTodaySignal = jumpToTodaySignal,
							sharedTransitionScope = sharedTransitionScope,
							animatedVisibilityScope = animatedVisibilityScope,
							modifier = Modifier.fillMaxSize(),
							topChromeHeader = { visibleStartDate, gutterWidth, onOpenDatePicker, weekdayStrip ->
								val isoWeek = remember(visibleStartDate) {
									visibleStartDate.get(WeekFields.ISO.weekOfWeekBasedYear())
								}
								val avatarInitial = remember(displayUserName) {
									displayUserName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "U"
								}

								Column(
									modifier = Modifier
										.fillMaxWidth()
										.statusBarsPadding()
								) {
									Row(
										verticalAlignment = Alignment.CenterVertically,
										modifier = Modifier
											.fillMaxWidth()
											.padding(horizontal = 12.dp, vertical = 6.dp)
									) {
										val performTopHaptic = rememberUltraHaptics()
										val switcherInteraction = remember { MutableInteractionSource() }
										val switcherShape = remember { SquircleShape(14.dp) }
										Box(modifier = Modifier.weight(1f)) {
											Row(
												verticalAlignment = Alignment.CenterVertically,
												horizontalArrangement = Arrangement.spacedBy(8.dp),
												modifier = Modifier
													.ultraPressScale(switcherInteraction, pressedScale = 0.97f)
													.clip(switcherShape)
													.background(UltraPalette.raised(isDark).copy(alpha = 0.52f))
													.clickable(
														interactionSource = switcherInteraction,
														indication = LocalIndication.current,
														onClick = {
															performTopHaptic(UltraHaptic.Tap)
															showSwitcherSheet = true
														},
													)
													.padding(horizontal = 12.dp, vertical = 6.dp)
											) {
												Column(modifier = Modifier.weight(1f, fill = false)) {
													Text(
														text = topBarTitle,
														fontSize = 15.sp,
														fontWeight = FontWeight.SemiBold,
														color = UltraPalette.textPrimary(isDark),
														maxLines = 1,
														overflow = TextOverflow.Ellipsis
													)
													Text(
														text = weekRangeSubtitle,
														style = TextStyle(fontFeatureSettings = "tnum", fontSize = 11.sp),
														color = UltraPalette.textSecondary(isDark),
														maxLines = 1,
														overflow = TextOverflow.Ellipsis
													)
												}
												Icon(
													imageVector = MiuixIcons.Glass.ChevronForward,
													contentDescription = null,
													tint = UltraPalette.textSecondary(isDark),
													modifier = Modifier
														.size(14.dp)
														.graphicsLayer { rotationZ = 90f }
												)
											}
										}

										Spacer(Modifier.width(8.dp))

										Row(
											verticalAlignment = Alignment.CenterVertically,
											horizontalArrangement = Arrangement.spacedBy(8.dp)
										) {
											Box(
												contentAlignment = Alignment.Center,
												modifier = Modifier
													.size(36.dp)
													.ultraPressBounce(
														pressedScale = 0.90f,
														shape = SquircleShape(10.dp),
													) {
														showElementPickerType = uiState.currentElement?.type ?: ElementType.CLASS
													}
											) {
												Icon(
													imageVector = MiuixIcons.Glass.Search,
													contentDescription = stringResource(id = R.string.feature_timetable_elementpicker_timetable_select),
													tint = UltraPalette.textPrimary(isDark),
													modifier = Modifier.size(20.dp)
												)
											}

											val avatarInteraction = remember { MutableInteractionSource() }
											val context = LocalContext.current
											val avatarUrl = if (isDemoMode) null else uiState.userProfileImageUrl?.takeIf { it.isNotBlank() }
											val avatarPainter = avatarUrl?.let { url ->
												rememberAsyncImagePainter(
													model = ImageRequest.Builder(context)
														.data(url)
														.crossfade(true)
														.build(),
													contentScale = ContentScale.Crop,
												)
											}
											val showPhoto = avatarPainter?.state is AsyncImagePainter.State.Success
											Box(
												contentAlignment = Alignment.Center,
												modifier = Modifier
													.size(34.dp)
													.ultraPressScale(avatarInteraction, pressedScale = 0.90f)
													.clip(CircleShape)
													.background(UltraPalette.raised(isDark).copy(alpha = 0.68f))
													.clickable(
														interactionSource = avatarInteraction,
														indication = LocalIndication.current,
														onClick = {
															performTopHaptic(UltraHaptic.Tap)
															showProfileSheet = true
														},
													)
											) {
												if (!showPhoto) {
													Text(
														text = avatarInitial,
														fontSize = 13.sp,
														fontWeight = FontWeight.SemiBold,
														color = UltraPalette.textPrimary(isDark)
													)
												}
												if (avatarPainter != null) {
													Image(
														painter = avatarPainter,
														contentDescription = uiState.user?.displayName,
														contentScale = ContentScale.Crop,
														modifier = Modifier.fillMaxSize()
													)
												}
											}
										}
									}

									val dayStripHairline = UltraPalette.hairline(isDark)
									Row(
										verticalAlignment = Alignment.CenterVertically,
										modifier = Modifier
											.fillMaxWidth()
											.height(IntrinsicSize.Min)
											.background(if (isDark) Color(0x420B0E14) else Color(0x36FFFFFF))
											.drawWithContent {
												drawContent()
												drawLine(
													color = dayStripHairline,
													start = Offset(0f, 0f),
													end = Offset(size.width, 0f),
													strokeWidth = 0.75.dp.toPx(),
												)
											}
									) {
										val performHaptic = rememberUltraHaptics()
										Box(
											contentAlignment = Alignment.Center,
											modifier = Modifier
												.width(gutterWidth)
												.fillMaxHeight()
												.background(UltraPalette.rail(isDark).copy(alpha = 0.78f))
												.drawWithContent {
													drawContent()
													drawLine(
														color = dayStripHairline,
														start = Offset(size.width - 0.5.dp.toPx(), 0f),
														end = Offset(size.width - 0.5.dp.toPx(), size.height),
														strokeWidth = 0.75.dp.toPx(),
													)
												}
												.clip(SquircleShape(8.dp))
												.clickable {
													performHaptic(UltraHaptic.Tap)
													onOpenDatePicker()
												}
												.padding(vertical = 8.dp)
										) {
											Text(
												text = "W$isoWeek",
												style = TextStyle(
													fontFeatureSettings = "tnum",
													fontSize = 11.sp,
													fontWeight = FontWeight.Medium,
												),
												color = UltraPalette.textMuted(isDark),
											)
										}
										Box(
											modifier = Modifier
												.weight(1f)
												.clipToBounds()
										) {
											weekdayStrip()
										}
									}
								}
							}
						) { startPadding ->
							val currentPageEvents = uiState.pagerState.events[uiState.currentPage]
							val pageError = uiState.error
							if (pageError != null && currentPageEvents.isNullOrEmpty() && !uiState.pagerState.isLoading) {
								Box(
									modifier = Modifier
										.align(Alignment.Center)
										.padding(start = startPadding + 12.dp, end = 12.dp)
										.ultraLiquidGlass(
											backdrop = timetableBackdrop,
											shape = RoundedCornerShape(22.dp),
											blurRadius = 20.dp,
											refractionHeight = 12.dp,
											refractionAmount = 16.dp,
											chromaticAberration = false,
											isOverlay = true,
											fallbackColor = UltraPalette.card(isDark).copy(alpha = 0.94f),
										)
										.padding(20.dp)
								) {
									Column(
										horizontalAlignment = Alignment.CenterHorizontally,
										verticalArrangement = Arrangement.spacedBy(10.dp),
										modifier = Modifier.fillMaxWidth()
									) {
										Text(
											text = stringResource(id = R.string.feature_timetable_loading_failed),
											fontSize = 16.sp,
											fontWeight = FontWeight.SemiBold,
											color = MiuixTheme.colorScheme.error
										)
										Text(
											text = pageError,
											fontSize = 13.sp,
											textAlign = TextAlign.Center,
											color = UltraPalette.textSecondary(isDark)
										)
										TextButton(
											text = stringResource(id = R.string.feature_timetable_reload),
											colors = ButtonDefaults.textButtonColorsPrimary(),
											onClick = { viewModel.retryCurrentPage() },
											modifier = Modifier.fillMaxWidth()
										)
										TextButton(
											text = stringResource(id = R.string.feature_timetable_elementpicker_timetable_select),
											onClick = {
												showElementPickerType = uiState.currentElement?.type ?: ElementType.CLASS
											},
											modifier = Modifier.fillMaxWidth()
										)
										if (!uiState.currentElementIsPersonal) {
											TextButton(
												text = stringResource(id = R.string.feature_timetable_personal_timetable),
												onClick = { onElementClick(null, null) },
												modifier = Modifier.fillMaxWidth()
											)
										}
									}
								}
							}

							AnimatedVisibility(
								visible = uiState.currentPage != 0,
								enter = scaleIn(
									initialScale = 0.85f,
									animationSpec = spring(dampingRatio = 0.68f, stiffness = 420f),
								) + slideInVertically { it / 2 } + fadeIn(),
								exit = scaleOut(targetScale = 0.85f) + slideOutVertically { it / 2 } + fadeOut(),
								modifier = Modifier
									.align(Alignment.BottomCenter)
									.bottomInsets()
									.padding(bottom = 90.dp),
							) {
								val todayInteraction = remember { MutableInteractionSource() }
								val performTodayHaptic = rememberUltraHaptics()
								val todayShape = remember { RoundedCornerShape(50) }
								Row(
									verticalAlignment = Alignment.CenterVertically,
									horizontalArrangement = Arrangement.spacedBy(6.dp),
									modifier = Modifier
										.ultraPressScale(todayInteraction, pressedScale = 0.94f)
										.ultraLiquidGlass(
											backdrop = timetableBackdrop,
											shape = todayShape,
											blurRadius = 5.dp,
											refractionHeight = 16.dp,
											refractionAmount = 26.dp,
											chromaticAberration = true,
											fallbackColor = UltraPalette.raised(isDark).copy(alpha = 0.94f),
										)
										.clip(todayShape)
										.clickable(
											interactionSource = todayInteraction,
											indication = LocalIndication.current,
											onClick = {
												performTodayHaptic(UltraHaptic.Tap)
												jumpToTodaySignal++
											},
										)
										.padding(horizontal = 16.dp, vertical = 8.dp)
								) {
									Icon(
										imageVector = MiuixIcons.Glass.Date,
										contentDescription = stringResource(id = R.string.feature_timetable_dialog_datepicker_button_today),
										tint = MiuixTheme.colorScheme.primary,
										modifier = Modifier.size(14.dp)
									)
									Text(
										text = stringResource(id = R.string.feature_timetable_dialog_datepicker_button_today),
										fontSize = 12.sp,
										fontWeight = FontWeight.SemiBold,
										color = MiuixTheme.colorScheme.primary
									)
								}
							}

							// Floating Full-Resolution Ultra Glass Bottom Navigation Dock
							val scheduleLabel = stringResource(id = R.string.feature_timetable_dock_schedule)
							val dockItems = buildList {
								add(
									UltraDockItem(
										label = scheduleLabel,
										icon = { tint ->
											Icon(
												imageVector = MiuixIcons.Glass.Date,
												contentDescription = scheduleLabel,
												tint = tint,
												modifier = Modifier.size(20.dp)
											)
										}
									)
								)
								routes.forEach { routeItem ->
									val labelText = stringResource(routeItem.label)
									add(
										UltraDockItem(
											label = labelText,
											icon = { tint ->
												Icon(
													painter = painterResource(routeItem.icon),
													contentDescription = labelText,
													tint = tint,
													modifier = Modifier.size(20.dp)
												)
											}
										)
									)
								}
							}

							UltraGlassFloatingDock(
								items = dockItems,
								selectedIndex = 0,
								onSelect = { index ->
									if (index == 0) {
										if (uiState.currentPage != 0) {
											jumpToTodaySignal++
										} else {
											showSwitcherSheet = true
										}
									} else {
										routes.getOrNull(index - 1)?.let { onNavigate(it.route) }
									}
								},
								backdrop = timetableBackdrop,
								modifier = Modifier
									.align(Alignment.BottomCenter)
									.fillMaxWidth()
									.bottomInsets()
									.padding(horizontal = 16.dp, vertical = 12.dp)
							)
						}
					}
				}
			}

			val activeSheet = selectedPeriodSheet
			PeriodDetailsBottomSheet(
				show = activeSheet != null,
				periods = activeSheet?.first.orEmpty(),
				initialIndex = activeSheet?.second ?: 0,
				subjects = elements[ElementType.SUBJECT].orEmpty(),
				customHomeworks = customHomeworks,
				onDismiss = { selectedPeriodSheet = null },
				onElementClick = { element ->
					selectedPeriodSheet = null
					onElementClick(element.id, element.type)
				},
				onAddCustomHomework = { subject, startDate, endDate, text ->
					viewModel.addCustomHomework(subject, startDate, endDate, text)
				},
				onToggleCustomHomework = { hwId, completed ->
					viewModel.toggleCustomHomework(hwId, completed)
				},
				onDeleteCustomHomework = { hwId ->
					viewModel.deleteCustomHomework(hwId)
				},
			)

			// Timetable Switcher & Bookmarks Sheet
			UltraBottomSheet(
				show = showSwitcherSheet,
				onDismissRequest = { showSwitcherSheet = false },
				title = stringResource(id = R.string.feature_timetable_navigation_timetables),
				endAction = {
					IconButton(onClick = { showSwitcherSheet = false }) {
						Icon(
							imageVector = MiuixIcons.Glass.Close,
							contentDescription = stringResource(id = R.string.feature_timetable_close),
							tint = UltraPalette.textPrimary(isDark)
						)
					}
				}
			) {
				Column(
					verticalArrangement = Arrangement.spacedBy(12.dp),
					modifier = Modifier
						.fillMaxWidth()
						.verticalScroll(rememberScrollState())
						.navigationBarsPadding()
						.padding(bottom = 8.dp)
				) {
					SmallTitle(
						text = stringResource(id = R.string.feature_timetable_favourites),
						insideMargin = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
					)

					UltraSurfaceCard(
						cornerRadius = 16.dp,
						insideMargin = PaddingValues(vertical = 4.dp),
						modifier = Modifier.fillMaxWidth()
					) {
						SwitcherSheetRow(
							iconRes = com.sapuseven.untis.core.ui.R.drawable.core_ui_personal,
							label = stringResource(id = R.string.feature_timetable_personal_timetable),
							selected = uiState.currentElementIsPersonal,
							isDark = isDark,
							onClick = {
								showSwitcherSheet = false
								onElementClick(null, null)
							}
						)

						bookmarks.forEach { bookmark ->
							HorizontalDivider(
								color = UltraPalette.hairline(isDark),
								modifier = Modifier.padding(horizontal = 16.dp)
							)
							SwitcherSheetRow(
								iconRes = when (bookmark.type) {
									ElementType.CLASS -> com.sapuseven.untis.core.ui.R.drawable.core_ui_classes
									ElementType.TEACHER -> com.sapuseven.untis.core.ui.R.drawable.core_ui_teachers
									ElementType.SUBJECT -> com.sapuseven.untis.core.ui.R.drawable.core_ui_subject
									ElementType.ROOM -> com.sapuseven.untis.core.ui.R.drawable.core_ui_rooms
									else -> com.sapuseven.untis.core.ui.R.drawable.core_ui_personal
								},
								label = if (isDemoMode) {
									DemoDataMasker.maskElement(bookmark).let { it.longName.ifBlank { it.shortName } }
								} else {
									drawerViewModel.getBookmarkDisplayName(bookmark)
								},
								selected = !uiState.currentElementIsPersonal && uiState.currentElement?.equals(bookmark) == true,
								isDark = isDark,
								trailingContent = {
									IconButton(onClick = { drawerViewModel.showBookmarkDeleteDialog(bookmark) }) {
										Icon(
											imageVector = MiuixIcons.Glass.Delete,
											contentDescription = stringResource(id = R.string.feature_timetable_delete),
											tint = UltraPalette.textMuted(isDark),
											modifier = Modifier.size(18.dp)
										)
									}
								},
								onClick = {
									scope.launch {
										showSwitcherSheet = false
										onElementClick(bookmark.id, bookmark.type)
									}
								}
							)
						}

						HorizontalDivider(
							color = UltraPalette.hairline(isDark),
							modifier = Modifier.padding(horizontal = 16.dp)
						)
						Row(
							verticalAlignment = Alignment.CenterVertically,
							modifier = Modifier
								.fillMaxWidth()
								.clickable {
									showSwitcherSheet = false
									showBookmarksPicker = ElementType.CLASS
								}
								.padding(horizontal = 16.dp, vertical = 12.dp)
						) {
							Box(
								contentAlignment = Alignment.Center,
								modifier = Modifier
									.size(32.dp)
									.clip(SquircleShape(8.dp))
									.background(UltraPalette.raised(isDark))
							) {
								Icon(
									imageVector = MiuixIcons.Glass.Add,
									contentDescription = null,
									tint = MiuixTheme.colorScheme.primary,
									modifier = Modifier.size(18.dp)
								)
							}
							Spacer(Modifier.width(12.dp))
							Text(
								text = stringResource(id = R.string.feature_timetable_add_bookmark),
								fontSize = 14.sp,
								fontWeight = FontWeight.Medium,
								color = MiuixTheme.colorScheme.primary
							)
						}
					}

					SmallTitle(
						text = stringResource(id = R.string.feature_timetable_navigation_timetables),
						insideMargin = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
					)

					Row(
						horizontalArrangement = Arrangement.spacedBy(8.dp),
						modifier = Modifier.fillMaxWidth()
					) {
						DirectoryQuickCard(
							iconRes = com.sapuseven.untis.core.ui.R.drawable.core_ui_classes,
							label = stringResource(id = R.string.feature_timetable_classes),
							isDark = isDark,
							onClick = {
								showSwitcherSheet = false
								showElementPickerType = ElementType.CLASS
							},
							modifier = Modifier.weight(1f)
						)
						DirectoryQuickCard(
							iconRes = com.sapuseven.untis.core.ui.R.drawable.core_ui_teachers,
							label = stringResource(id = R.string.feature_timetable_teachers),
							isDark = isDark,
							onClick = {
								showSwitcherSheet = false
								showElementPickerType = ElementType.TEACHER
							},
							modifier = Modifier.weight(1f)
						)
						DirectoryQuickCard(
							iconRes = com.sapuseven.untis.core.ui.R.drawable.core_ui_rooms,
							label = stringResource(id = R.string.feature_timetable_rooms),
							isDark = isDark,
							onClick = {
								showSwitcherSheet = false
								showElementPickerType = ElementType.ROOM
							},
							modifier = Modifier.weight(1f)
						)
					}

					Text(
						text = lastSyncLabel,
						style = TextStyle(fontFeatureSettings = "tnum", fontSize = 12.sp),
						color = UltraPalette.textMuted(isDark),
						textAlign = TextAlign.Center,
						modifier = Modifier
							.fillMaxWidth()
							.padding(top = 4.dp)
					)
				}
			}

			// Profile Switcher Sheet
			UltraBottomSheet(
				show = showProfileSheet,
				onDismissRequest = { showProfileSheet = false },
				title = stringResource(id = com.sapuseven.untis.core.ui.R.string.core_ui_profiles_show),
				endAction = {
					IconButton(onClick = { showProfileSheet = false }) {
						Icon(
							imageVector = MiuixIcons.Glass.Close,
							contentDescription = stringResource(id = R.string.feature_timetable_close),
							tint = UltraPalette.textPrimary(isDark)
						)
					}
				}
			) {
				Column(
					verticalArrangement = Arrangement.spacedBy(12.dp),
					modifier = Modifier
						.fillMaxWidth()
						.verticalScroll(rememberScrollState())
						.navigationBarsPadding()
						.padding(bottom = 8.dp)
				) {
					UltraSurfaceCard(
						cornerRadius = 16.dp,
						insideMargin = PaddingValues(vertical = 4.dp),
						modifier = Modifier.fillMaxWidth()
					) {
						uiState.userList.forEachIndexed { idx, user ->
							if (idx > 0) {
								HorizontalDivider(
									color = UltraPalette.hairline(isDark),
									modifier = Modifier.padding(horizontal = 16.dp)
								)
							}
							val performHaptic = rememberUltraHaptics()
							val isSelected = uiState.user?.id == user.id
							val rowDisplayName = if (isDemoMode) DemoDataMasker.maskUserName(user.displayName, user.id) else user.displayName
							val initial = rowDisplayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "U"
							Row(
								verticalAlignment = Alignment.CenterVertically,
								modifier = Modifier
									.fillMaxWidth()
									.clickable {
										performHaptic(UltraHaptic.Tap)
										showProfileSheet = false
										viewModel.switchUser(user)
									}
									.padding(horizontal = 16.dp, vertical = 12.dp)
							) {
								Box(
									contentAlignment = Alignment.Center,
									modifier = Modifier
										.size(32.dp)
										.clip(CircleShape)
										.background(
											if (isSelected) MiuixTheme.colorScheme.primary
											else UltraPalette.raised(isDark)
										)
								) {
									Text(
										text = initial,
										fontSize = 13.sp,
										fontWeight = FontWeight.SemiBold,
										color = if (isSelected) MiuixTheme.colorScheme.onPrimary else UltraPalette.textPrimary(isDark)
									)
								}
								Spacer(Modifier.width(12.dp))
								Text(
									text = rowDisplayName,
									fontSize = 15.sp,
									fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
									color = UltraPalette.textPrimary(isDark),
									modifier = Modifier.weight(1f)
								)
								if (isSelected) {
									Icon(
										imageVector = MiuixIcons.Ok,
										contentDescription = null,
										tint = MiuixTheme.colorScheme.primary,
										modifier = Modifier.size(18.dp)
									)
								}
							}
						}
					}

					UltraSurfaceCard(
						cornerRadius = 16.dp,
						insideMargin = PaddingValues(16.dp),
						onClick = {
							showProfileSheet = false
							viewModel.editUsers()
							onUserListClick()
						},
						modifier = Modifier.fillMaxWidth()
					) {
						Row(
							verticalAlignment = Alignment.CenterVertically,
							horizontalArrangement = Arrangement.spacedBy(12.dp),
							modifier = Modifier.fillMaxWidth()
						) {
							Box(
								contentAlignment = Alignment.Center,
								modifier = Modifier
									.size(32.dp)
									.clip(SquircleShape(8.dp))
									.background(UltraPalette.raised(isDark))
							) {
								Icon(
									imageVector = MiuixIcons.Glass.Edit,
									contentDescription = null,
									tint = UltraPalette.textSecondary(isDark),
									modifier = Modifier.size(18.dp)
								)
							}
							Text(
								text = stringResource(id = com.sapuseven.untis.core.ui.R.string.core_ui_userlist),
								fontSize = 15.sp,
								fontWeight = FontWeight.Medium,
								color = UltraPalette.textPrimary(isDark)
							)
						}
					}
				}
			}
		}
		}
	}

	androidx.compose.animation.AnimatedVisibility(
		visible = showElementPickerType != null,
		enter = fullscreenDialogAnimationEnter(),
		exit = fullscreenDialogAnimationExit()
	) {
		ElementPickerDialogFullscreen(
			title = {
				Text(
					text = stringResource(R.string.feature_timetable_elementpicker_timetable_select),
					style = MiuixTheme.textStyles.title3,
					fontWeight = FontWeight.SemiBold
				)
			},
			elements = elements,
			hideTypeSelectionPersonal = uiState.user?.element == null,
			initialType = showElementPickerType ?: ElementType.CLASS,
			onDismiss = { showElementPickerType = null },
			onSelect = { picked ->
				if (picked != null && uiState.needsPersonalTimetable) {
					viewModel.savePersonalTimetable(picked)
				}
				onElementClick(picked?.id, picked?.type)
			}
		)
	}

	androidx.compose.animation.AnimatedVisibility(
		visible = showBookmarksPicker != null,
		enter = fullscreenDialogAnimationEnter(),
		exit = fullscreenDialogAnimationExit()
	) {
		ElementPickerDialogFullscreen(
			title = {
				Text(
					text = stringResource(R.string.feature_timetable_add_bookmark),
					style = MiuixTheme.textStyles.title3,
					fontWeight = FontWeight.SemiBold
				)
			},
			elements = elements,
			hideTypeSelectionPersonal = true,
			initialType = showBookmarksPicker,
			onDismiss = { showBookmarksPicker = null },
			onSelect = { item ->
				item?.let { drawerViewModel.onBookmarkAdd(it) }
			}
		)
	}

	val bookmarkToDelete = drawerViewModel.bookmarkDeleteDialog
	UltraDialog(
		show = bookmarkToDelete != null,
		summary = stringResource(id = R.string.feature_timetable_delete_bookmark_dialog_message),
		onDismissRequest = { drawerViewModel.dismissBookmarkDeleteDialog() }
	) {
		Row(
			horizontalArrangement = Arrangement.spacedBy(8.dp),
			modifier = Modifier.fillMaxWidth()
		) {
			TextButton(
				text = stringResource(id = R.string.feature_timetable_cancel),
				onClick = { drawerViewModel.dismissBookmarkDeleteDialog() },
				modifier = Modifier.weight(1f)
			)
			TextButton(
				text = stringResource(id = R.string.feature_timetable_delete),
				colors = ButtonDefaults.textButtonColorsPrimary(),
				onClick = {
					bookmarkToDelete?.let { drawerViewModel.onBookmarkRemove(it) }
				},
				modifier = Modifier.weight(1f)
			)
		}
	}
}

@Composable
private fun SwitcherSheetRow(
	iconRes: Int,
	label: String,
	selected: Boolean,
	isDark: Boolean,
	trailingContent: (@Composable () -> Unit)? = null,
	onClick: () -> Unit,
) {
	val performHaptic = rememberUltraHaptics()
	Row(
		verticalAlignment = Alignment.CenterVertically,
		modifier = Modifier
			.fillMaxWidth()
			.clickable {
				performHaptic(UltraHaptic.Tap)
				onClick()
			}
			.padding(start = 16.dp, end = if (trailingContent != null) 6.dp else 16.dp, top = 12.dp, bottom = 12.dp)
	) {
		val labelColor by animateColorAsState(
			targetValue = if (selected) MiuixTheme.colorScheme.primary else UltraPalette.textPrimary(isDark),
			animationSpec = tween(220, easing = FastOutSlowInEasing),
			label = "switcherItemColor",
		)
		val iconTint by animateColorAsState(
			targetValue = if (selected) MiuixTheme.colorScheme.primary else UltraPalette.textSecondary(isDark),
			animationSpec = tween(220, easing = FastOutSlowInEasing),
			label = "switcherIconTint",
		)
		Box(
			contentAlignment = Alignment.Center,
			modifier = Modifier
				.size(32.dp)
				.clip(SquircleShape(8.dp))
				.background(
					if (selected) MiuixTheme.colorScheme.primary.copy(alpha = 0.16f)
					else UltraPalette.raised(isDark)
				)
		) {
			Icon(
				painter = painterResource(id = iconRes),
				contentDescription = null,
				tint = iconTint,
				modifier = Modifier.size(18.dp)
			)
		}
		Spacer(Modifier.width(12.dp))
		Text(
			text = label,
			fontSize = 15.sp,
			fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
			color = labelColor,
			modifier = Modifier.weight(1f)
		)
		trailingContent?.invoke()
		if (selected && trailingContent == null) {
			Icon(
				imageVector = MiuixIcons.Ok,
				contentDescription = null,
				tint = MiuixTheme.colorScheme.primary,
				modifier = Modifier.size(18.dp)
			)
		}
	}
}

@Composable
private fun DirectoryQuickCard(
	iconRes: Int,
	label: String,
	isDark: Boolean,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
) {
	UltraSurfaceCard(
		cornerRadius = 14.dp,
		insideMargin = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
		onClick = onClick,
		modifier = modifier
	) {
		Column(
			horizontalAlignment = Alignment.CenterHorizontally,
			verticalArrangement = Arrangement.spacedBy(6.dp),
			modifier = Modifier.fillMaxWidth()
		) {
			Icon(
				painter = painterResource(id = iconRes),
				contentDescription = label,
				tint = UltraPalette.textSecondary(isDark),
				modifier = Modifier.size(20.dp)
			)
			Text(
				text = label,
				fontSize = 12.sp,
				fontWeight = FontWeight.Medium,
				color = UltraPalette.textPrimary(isDark),
				maxLines = 1,
				overflow = TextOverflow.Ellipsis
			)
		}
	}
}

@Composable
private fun formatTimeDiff(s: Long?): String {
	val MINUTE = 60
	val HOUR = 60 * MINUTE
	val DAY = 24 * HOUR

	if (s == null) return stringResource(R.string.feature_timetable_last_refreshed_never)

	return when {
		s < MINUTE -> stringResource(R.string.feature_timetable_time_diff_just_now)
		s < HOUR -> pluralStringResource(
			R.plurals.feature_timetable_time_diff_minutes, (s / MINUTE).toInt(), s / MINUTE
		)

		s < DAY -> pluralStringResource(
			R.plurals.feature_timetable_time_diff_hours, (s / HOUR).toInt(), s / HOUR
		)

		else -> pluralStringResource(
			R.plurals.feature_timetable_time_diff_days, (s / DAY).toInt(), s / DAY
		)
	}
}
