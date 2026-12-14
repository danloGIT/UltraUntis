@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.sapuseven.untis.feature.timetable.weekview

import android.os.Build
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sapuseven.untis.core.domain.timetable.WeekLogicService
import com.sapuseven.untis.core.model.timetable.TimeGridUnit
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.AmbientGlassCanvas
import com.sapuseven.untis.core.ui.common.LocalAnimationSpeedScale
import com.sapuseven.untis.core.ui.common.UltraHaptic
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.conditional
import com.sapuseven.untis.core.ui.common.rememberUltraHaptics
import com.sapuseven.untis.core.ui.common.ultraDuration
import com.sapuseven.untis.core.ui.dev.DeveloperStressCoordinator
import com.sapuseven.untis.core.ui.dev.StressTestTarget
import com.sapuseven.untis.core.ui.dialogs.DatePickerDialog
import com.sapuseven.untis.core.ui.functional.useDebounce
import com.sapuseven.untis.core.ui.glass.Backdrop
import com.sapuseven.untis.core.ui.glass.LayerBackdrop
import com.sapuseven.untis.core.ui.glass.layerBackdrop
import com.sapuseven.untis.core.ui.glass.ultraConstantGlassBar
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.toJavaLocalDate
import kotlinx.datetime.toJavaLocalDateTime
import kotlinx.datetime.toJavaLocalTime
import kotlinx.datetime.toKotlinLocalDate
import kotlinx.datetime.toLocalDateTime
import java.time.Duration
import java.time.LocalDate
import kotlin.math.roundToInt
import com.sapuseven.untis.core.ui.common.UltraTheme

internal val GlassGutterWidth = 52.dp

/**
 * Layered Liquid Glass WeekView:
 * - Layer 0 (recorded into [backdrop]): [AmbientGlassCanvas] + horizontally paged, vertically scrollable grid & lessons.
 * - Layer 1 (floating outside [backdrop]): Unified translucent Liquid Glass top chrome + weekday strip + single glass left hour rail.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun <T> WeekView(
	events: Map<Int, List<WeekViewEvent<T>>>,
	holidays: List<WeekViewHoliday>,
	pageRefreshVersions: Map<Int, Int> = emptyMap(),
	loading: Boolean? = false,
	weekLogicService: WeekLogicService,
	onPageChange: suspend (pageIndex: Int) -> Unit,
	onReload: suspend (pageIndex: Int) -> Unit,
	onItemClick: (periods: List<T>, startIndex: Int) -> Unit,
	modifier: Modifier = Modifier,
	backdrop: Backdrop? = null,
	onZoom: suspend (zoomLevel: Float) -> Unit = {},
	currentTime: kotlinx.datetime.LocalDateTime = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()),
	sharedTransitionScope: SharedTransitionScope,
	@Suppress("UNUSED_PARAMETER") animatedVisibilityScope: AnimatedVisibilityScope,
	eventContent: @Composable SharedTransitionScope.(event: WeekViewEvent<T>) -> Unit = { event ->
		WeekViewEvent(
			event = event,
			currentTime = currentTime,
			onClick = {
				onItemClick(
					event.simultaneousEvents.toList().mapNotNull { it.data }, event.simultaneousEvents.indexOf(event)
				)
			},
		)
	},
	enableZoomGesture: Boolean = true,
	initialScale: Float = 1f,
	hourHeight: Dp = 74.dp,
	hourList: List<TimeGridUnit> = emptyList(),
	hideTimeStamps: Boolean = false,
	colorScheme: WeekViewColorScheme = WeekViewColorScheme.default(),
	dividerWidth: Float = 1f,
	startTime: kotlinx.datetime.LocalTime = hourList.firstOrNull()?.startTime ?: kotlinx.datetime.LocalTime(8, 0),
	endTime: kotlinx.datetime.LocalTime = hourList.lastOrNull()?.endTime ?: kotlinx.datetime.LocalTime(16, 0),
	endTimeOffset: Dp = 0.dp,
	jumpToTodaySignal: Int = 0,
	topChromeHeader: @Composable (
		visibleStartDate: LocalDate,
		gutterWidth: Dp,
		onOpenDatePicker: () -> Unit,
		weekdayStrip: @Composable () -> Unit,
	) -> Unit = { _, _, _, weekdayStrip ->
		weekdayStrip()
	},
	overlayContent: @Composable BoxScope.(startPadding: Dp) -> Unit = {}
) {
	val scope = rememberCoroutineScope()
	val verticalScrollState = rememberScrollState()
	val density = LocalDensity.current
	val isDark = LocalIsDarkTheme.current
	val performHaptic = rememberUltraHaptics()
	val gutterWidth = GlassGutterWidth
	var topChromeHeightPx by remember { mutableIntStateOf(0) }
	val topChromeHeightDp = with(density) { topChromeHeightPx.toDp() }

	var scale by remember { mutableFloatStateOf(initialScale) }

	val startPage = Int.MAX_VALUE / 2
	val pagerState = rememberPagerState(initialPage = startPage) { Int.MAX_VALUE }
	val numDays = weekLogicService.weekLength.coerceAtLeast(1)

	val currentOnPageChange by rememberUpdatedState(onPageChange)

	var datePickerDialog by remember { mutableStateOf(false) }
	var datePickerDialogLastSelection by remember { mutableStateOf<LocalDate>(LocalDate.now()) }

	val devState by DeveloperStressCoordinator.state.collectAsStateWithLifecycle()

	LaunchedEffect(jumpToTodaySignal) {
		if (jumpToTodaySignal > 0 && pagerState.currentPage != startPage) {
			pagerState.animateScrollToPage(startPage)
		}
	}

	LaunchedEffect(devState.activeTest) {
		if (devState.activeTest != StressTestTarget.TIMETABLE) return@LaunchedEffect
		val sequence = listOf(1 to 1.0f, -1 to 0.0f, 2 to 0.85f, -2 to 0.15f, 1 to 1.0f, 0 to 0.0f)
		val totalSteps = sequence.size * 3
		try {
			var step = 0
			repeat(3) {
				for ((pageDelta, verticalFrac) in sequence) {
					if (DeveloperStressCoordinator.state.value.activeTest != StressTestTarget.TIMETABLE) {
						return@LaunchedEffect
					}
					val targetY = (verticalScrollState.maxValue * verticalFrac).roundToInt()
						.coerceIn(0, verticalScrollState.maxValue.coerceAtLeast(0))
					coroutineScope {
						launch {
							pagerState.animateScrollToPage(
								page = startPage + pageDelta,
								animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
							)
						}
						launch {
							verticalScrollState.animateScrollTo(
								value = targetY,
								animationSpec = tween(durationMillis = 380, easing = FastOutSlowInEasing),
							)
						}
					}
					step++
					DeveloperStressCoordinator.updateProgress(step.toFloat() / totalSteps.toFloat())
					delay(40L)
				}
			}
			DeveloperStressCoordinator.finishStressTest()
		} finally {
			if (pagerState.currentPage != startPage) {
				runCatching { pagerState.animateScrollToPage(startPage) }
			}
			if (verticalScrollState.value != 0) {
				runCatching { verticalScrollState.animateScrollTo(0) }
			}
		}
	}

	scale.useDebounce {
		scope.launch { onZoom(it) }
	}

	LaunchedEffect(pagerState) {
		var isFirstEmission = true
		snapshotFlow { pagerState.currentPage - startPage }.collect { page ->
			if (isFirstEmission) {
				isFirstEmission = false
			} else {
				performHaptic(UltraHaptic.Tick)
			}
			currentOnPageChange(page)
		}
	}

	val resolvedIndicatorColor = if (colorScheme.indicatorColor == Color.Unspecified) {
		UltraTheme.colorScheme.primary
	} else {
		colorScheme.indicatorColor
	}

	val effectiveStartTime = if (startTime >= endTime) kotlinx.datetime.LocalTime(8, 0) else startTime
	val effectiveEndTime = if (startTime >= endTime) kotlinx.datetime.LocalTime(16, 0) else endTime

	val earliestEventTime by remember(events, effectiveStartTime) {
		derivedStateOf {
			events.values
				.asSequence()
				.flatten()
				.filter { it.end.toJavaLocalDateTime().toLocalTime().isBefore(effectiveStartTime.toJavaLocalTime()) }
				.minByOrNull { it.start.toJavaLocalDateTime().toLocalTime() }?.start?.toJavaLocalDateTime()
				?.toLocalTime()
		}
	}

	val latestEventTime by remember(events, effectiveEndTime) {
		derivedStateOf {
			events.values
				.asSequence()
				.flatten()
				.filter { it.start.toJavaLocalDateTime().toLocalTime().isAfter(effectiveEndTime.toJavaLocalTime()) }
				.maxByOrNull { it.end.toJavaLocalDateTime().toLocalTime() }?.end?.toJavaLocalDateTime()?.toLocalTime()
		}
	}

	val startTimeOffsetMinutes by animateIntAsState(
		Duration.between(earliestEventTime ?: effectiveStartTime.toJavaLocalTime(), effectiveStartTime.toJavaLocalTime()).toMinutes()
			.coerceAtLeast(0).toInt(),
		label = "startTimeOffsetMinutes"
	)

	val endTimeOffsetMinutes by animateIntAsState(
		Duration.between(effectiveEndTime.toJavaLocalTime(), latestEventTime ?: effectiveEndTime.toJavaLocalTime()).toMinutes()
			.coerceAtLeast(0).toInt(),
		label = "endTimeOffsetMinutes"
	)

	val startTimeWithOffset = remember(effectiveStartTime, startTimeOffsetMinutes) {
		effectiveStartTime.toJavaLocalTime().minusMinutes(startTimeOffsetMinutes.toLong())
	}

	val endTimeWithOffset = remember(effectiveEndTime, endTimeOffsetMinutes) {
		effectiveEndTime.toJavaLocalTime().plusMinutes(endTimeOffsetMinutes.toLong())
	}

	val visiblePageOffset by remember(pagerState) {
		derivedStateOf { pagerState.currentPage - startPage }
	}
	val activeVisibleStartDate by remember(visiblePageOffset, weekLogicService) {
		derivedStateOf { weekLogicService.currentWeekStartDate().plusWeeks(visiblePageOffset.toLong()) }
	}

	val hairlineColor = UltraPalette.hairline(isDark)

	val layerBackdropTarget = backdrop as? LayerBackdrop
	val isAtTop by remember { derivedStateOf { verticalScrollState.value == 0 } }

	Box(modifier = modifier.fillMaxSize()) {
		// LAYER 0: Ambient mesh background + scrollable timetable canvas recorded into shared backdrop
		Box(
			modifier = Modifier
				.fillMaxSize()
				.then(if (layerBackdropTarget != null) Modifier.layerBackdrop(layerBackdropTarget) else Modifier)
		) {
			AmbientGlassCanvas(modifier = Modifier.fillMaxSize())

			with(sharedTransitionScope) {
				Box(
					modifier = Modifier
						.fillMaxSize()
						.padding(start = gutterWidth)
						.clipToBounds()
				) {
					HorizontalPager(
						state = pagerState,
						beyondViewportPageCount = 1,
						key = { it },
						modifier = Modifier.fillMaxSize()
					) { index ->
						val pageOffset = index - startPage
						val visibleStartDate =
							weekLogicService.currentWeekStartDate().plusWeeks(pageOffset.toLong())

						if (hourList.isNotEmpty()) {
							var isRefreshing by remember { mutableStateOf(false) }
							val pullRefreshState = rememberWeekViewPullToRefreshState()
							val onRefresh: () -> Unit = {
								performHaptic(UltraHaptic.Confirm)
								isRefreshing = true
								scope.launch {
									onReload(pageOffset)
									pullRefreshState.snapTo(0f)
									isRefreshing = false
								}
							}

							val holidayEvents = remember(holidays, visibleStartDate, effectiveStartTime, effectiveEndTime, numDays) {
								holidays.filter { holiday ->
									visibleStartDate.isBefore(holiday.end.toJavaLocalDate()) &&
										visibleStartDate.plusDays(numDays.toLong()).isAfter(holiday.start.toJavaLocalDate())
								}.flatMap { holiday ->
									(holiday.start..holiday.end).map { date ->
										WeekViewEvent<T>(
											id = 0,
											title = holiday.title,
											eventStyle = holiday.colorScheme,
											start = date.atTime(effectiveStartTime),
											end = date.atTime(effectiveEndTime)
										)
									}
								}
							}

							val refreshVersion = pageRefreshVersions[pageOffset] ?: 0
							val speedScale = LocalAnimationSpeedScale.current
							val refreshBlur = remember { Animatable(0f) }
							val refreshAlpha = remember { Animatable(1f) }
							var lastSeenVersion by remember(pageOffset) { mutableIntStateOf(refreshVersion) }

							LaunchedEffect(refreshVersion, speedScale) {
								if (refreshVersion > lastSeenVersion) {
									lastSeenVersion = refreshVersion
									val fadeMs = ultraDuration(460, speedScale)
									refreshBlur.snapTo(7.5f)
									refreshAlpha.snapTo(0.62f)
									scope.launch {
										refreshBlur.animateTo(
											targetValue = 0f,
											animationSpec = tween(durationMillis = fadeMs, easing = FastOutSlowInEasing),
										)
									}
									scope.launch {
										refreshAlpha.animateTo(
											targetValue = 1f,
											animationSpec = tween(durationMillis = fadeMs, easing = FastOutSlowInEasing),
										)
									}
								}
							}

							Box(
								modifier = Modifier
									.fillMaxSize()
									.weekViewPullToRefresh(
										state = pullRefreshState,
										enabled = isAtTop,
										isRefreshing = isRefreshing,
										onRefresh = onRefresh
									)
							) {
								val pageEvents = events[pageOffset]
								val combinedEvents = remember(pageEvents, holidayEvents) {
									when {
										pageEvents.isNullOrEmpty() -> holidayEvents
										holidayEvents.isEmpty() -> pageEvents
										else -> pageEvents + holidayEvents
									}
								}
								WeekViewContent(
									events = combinedEvents,
									eventContent = { sharedTransitionScope.eventContent(it) },
									currentTime = currentTime,
									startDate = visibleStartDate,
									numDays = numDays,
									startPadding = 0.dp,
									topPadding = topChromeHeightDp,
									startTime = startTimeWithOffset,
									endTime = endTimeWithOffset,
									endTimeOffset = endTimeOffset,
									hourHeight = hourHeight * scale,
									hourList = hourList,
									dividerColor = hairlineColor,
									dividerWidth = dividerWidth,
									indicatorColor = resolvedIndicatorColor,
									pastBackgroundColor = colorScheme.pastBackgroundColor,
									futureBackgroundColor = colorScheme.futureBackgroundColor,
									sharedTransitionScope = sharedTransitionScope,
									modifier = Modifier
										.fillMaxSize()
										.graphicsLayer {
											alpha = refreshAlpha.value
											val blurVal = refreshBlur.value
											renderEffect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurVal > 0.1f) {
												val px = blurVal.dp.toPx()
												BlurEffect(px, px)
											} else {
												null
											}
										}
										.conditional(enableZoomGesture) {
											pointerInput(Unit) {
												detectZoomGesture { centroid, zoom ->
													val oldScale = scale
													scale = (scale * zoom).coerceIn(0.75f..2f)

													val actualZoom = scale / oldScale
													val scrollY = verticalScrollState.value * actualZoom
													val scrollOffset = (zoom - 1) * (scrollY - centroid.y)

													scope.launch {
														verticalScrollState.scrollTo(scrollY.roundToInt() - scrollOffset.roundToInt())
													}
												}
											}
										}
										.verticalScroll(verticalScrollState)
								)

								WeekViewPullRefreshIndicator(
									refreshing = loading ?: isRefreshing,
									state = pullRefreshState,
									modifier = Modifier
										.fillMaxWidth()
										.padding(top = topChromeHeightDp)
										.align(Alignment.TopCenter)
								)
							}
						}
					}
				}
			}
		}

		// LAYER 1A: Architectural Neutral Hours / Period Rail
		Box(
			modifier = Modifier
				.align(Alignment.TopStart)
				.padding(top = topChromeHeightDp)
				.width(gutterWidth)
				.fillMaxHeight()
				.background(UltraPalette.rail(isDark))
				.clipToBounds()
				.drawWithContent {
					drawContent()
					drawLine(
						color = hairlineColor,
						start = Offset(size.width - 0.5.dp.toPx(), 0f),
						end = Offset(size.width - 0.5.dp.toPx(), size.height),
						strokeWidth = 0.75.dp.toPx(),
					)
				}
		) {
			Box(
				modifier = Modifier
					.fillMaxSize()
					.clipToBounds()
			) {
				WeekViewSidebar(
					startTime = startTimeWithOffset,
					endTime = endTimeWithOffset,
					hourHeight = hourHeight * scale,
					endTimeOffset = endTimeOffset,
					hourList = hourList,
					hideTimeStamps = hideTimeStamps,
					modifier = Modifier.verticalScroll(verticalScrollState)
				)
			}
		}

		// LAYER 1B: Constant Frosted Glass Top Chrome + Weekday Strip
		Box(
			modifier = Modifier
				.align(Alignment.TopCenter)
				.fillMaxWidth()
				.ultraConstantGlassBar(
					backdrop = backdrop,
					shape = RectangleShape,
					blurRadius = 18.dp,
					darkScrimAlpha = 0.68f,
					lightScrimAlpha = 0.82f,
				)
				.drawWithContent {
					drawContent()
					drawLine(
						color = hairlineColor,
						start = Offset(0f, size.height - 0.5.dp.toPx()),
						end = Offset(size.width, size.height - 0.5.dp.toPx()),
						strokeWidth = 0.75.dp.toPx(),
					)
				}
		) {
			Box(
				modifier = Modifier
					.fillMaxWidth()
					.onGloballyPositioned {
						if (it.size.height > 0) topChromeHeightPx = it.size.height
					}
			) {
				val currentDay = currentTime.toJavaLocalDateTime().toLocalDate()
				val basePage by remember(pagerState) { derivedStateOf { pagerState.currentPage } }
				topChromeHeader(
					activeVisibleStartDate,
					gutterWidth,
					{ datePickerDialog = true },
				) {
					Box(
						modifier = Modifier
							.fillMaxWidth()
							.clipToBounds()
					) {
						(-1..1).forEach { delta ->
							val targetPage = basePage + delta
							key(targetPage) {
								val pageOffset = targetPage - startPage
								val headerStartDate = remember(pageOffset, weekLogicService) {
									weekLogicService.currentWeekStartDate().plusWeeks(pageOffset.toLong())
								}
								Box(
									modifier = Modifier
										.fillMaxWidth()
										.graphicsLayer {
											translationX = (delta - pagerState.currentPageOffsetFraction) * size.width
										}
								) {
									WeekViewHeader(
										startDate = headerStartDate,
										currentDate = currentDay,
										numDays = numDays,
									)
								}
							}
						}
					}
				}
			}
		}

		// LAYER 1C: Floating Glass Overlays (last-refreshed pill, error card, etc.)
		overlayContent(gutterWidth)
	}

	if (datePickerDialog)
		DatePickerDialog(
			initialSelection = datePickerDialogLastSelection,
			onDismiss = { datePickerDialog = false }
		) {
			datePickerDialog = false
			datePickerDialogLastSelection = it

			scope.launch {
				val targetPage = (startPage + pageIndexForDate(date = it.toKotlinLocalDate())).toInt()
				pagerState.animateScrollToPage(targetPage)
			}
		}
}

data class WeekViewColorScheme(
	val pastBackgroundColor: Color,
	val futureBackgroundColor: Color,
	val indicatorColor: Color
) {
	companion object {
		fun default(): WeekViewColorScheme {
			return WeekViewColorScheme(
				pastBackgroundColor = Color(0x12808080),
				futureBackgroundColor = Color.Transparent,
				indicatorColor = Color.Unspecified
			)
		}
	}
}
