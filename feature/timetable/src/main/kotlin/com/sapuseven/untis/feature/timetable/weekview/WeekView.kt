@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.sapuseven.untis.feature.timetable.weekview

import android.os.Build
import android.text.format.DateFormat
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.ParentDataModifier
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastAny
import androidx.compose.ui.util.fastForEach
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sapuseven.untis.core.domain.timetable.WeekLogicService
import com.sapuseven.untis.core.model.timetable.TimeGridUnit
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.AmbientGlassCanvas
import com.sapuseven.untis.core.ui.common.LocalAnimationSpeedScale
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraHaptic
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.conditional
import com.sapuseven.untis.core.ui.common.ifNotNull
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
import androidx.compose.animation.core.animateIntAsState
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
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.roundToInt

private class EventDataModifier(
	val event: WeekViewEvent<*>,
) : ParentDataModifier {
	override fun Density.modifyParentData(parentData: Any?) = event
}

private fun Modifier.eventData(event: WeekViewEvent<*>) = this.then(EventDataModifier(event))

private val dayNameFormat = DateTimeFormatter.ofPattern("EEE")
private val dayNumberFormat = DateTimeFormatter.ofPattern("d")
private val timeFormat12h = DateTimeFormatter.ofPattern("h:mm")
private val timeFormat24h = DateTimeFormatter.ofPattern("H:mm")
private val GlassGutterWidth = 52.dp

@Composable
fun WeekViewHeaderDay(
	day: LocalDate,
	modifier: Modifier = Modifier,
	isToday: Boolean = false,
	onClick: ((day: LocalDate) -> Unit)? = null
) {
	val isDark = LocalIsDarkTheme.current
	val todayPillBg = MiuixTheme.colorScheme.primary
	val todayOnPrimary = MiuixTheme.colorScheme.onPrimary
	val todayInk = remember(isToday, isDark, todayPillBg, todayOnPrimary) {
		if (!isToday) {
			Color.Unspecified
		} else {
			UltraPalette.ensureReadableTextColor(
				preferred = todayOnPrimary,
				background = todayPillBg,
				surface = if (isDark) Color(0xFF121214) else Color(0xFFF6F6F3),
			)
		}
	}
	val dayNameColor = if (isToday) MiuixTheme.colorScheme.primary else UltraPalette.textSecondary(isDark)
	val dayNumberColor = if (isToday) todayInk else UltraPalette.textPrimary(isDark)
	val clickModifier = if (onClick != null) {
		val performHaptic = rememberUltraHaptics()
		Modifier.clickable {
			performHaptic(UltraHaptic.Tick)
			onClick(day)
		}
	} else {
		Modifier
	}

	Column(
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(2.dp),
		modifier = modifier
			.fillMaxWidth()
			.padding(horizontal = 2.dp, vertical = 4.dp)
			.clip(SquircleShape(10.dp))
			.then(clickModifier)
			.padding(vertical = 2.dp)
	) {
		Text(
			text = dayNameFormat.format(day),
			textAlign = TextAlign.Center,
			fontSize = 11.sp,
			fontWeight = FontWeight.Medium,
			maxLines = 1,
			color = dayNameColor,
		)
		Box(
			contentAlignment = Alignment.Center,
			modifier = Modifier
				.widthIn(min = 28.dp)
				.height(24.dp)
				.clip(SquircleShape(8.dp))
				.then(
					if (isToday) {
						Modifier.background(todayPillBg)
					} else {
						Modifier
					}
				)
				.padding(horizontal = 6.dp)
		) {
			Text(
				text = dayNumberFormat.format(day),
				textAlign = TextAlign.Center,
				style = TextStyle(fontFeatureSettings = "tnum", fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
				maxLines = 1,
				color = dayNumberColor,
			)
		}
	}
}

@Preview(showBackground = true)
@Composable
fun WeekViewHeaderDayPreview() {
	WeekViewHeaderDay(
		day = LocalDate.now(),
		isToday = true,
		modifier = Modifier.sizeIn(maxWidth = 72.dp)
	)
}

@Composable
fun WeekViewHeader(
	startDate: LocalDate,
	currentDate: LocalDate,
	numDays: Int,
	modifier: Modifier = Modifier,
	dayHeader: @Composable (day: LocalDate) -> Unit = { WeekViewHeaderDay(day = it, isToday = currentDate == it) },
) {
	Row(
		modifier = modifier.fillMaxWidth()
	) {
		repeat(numDays) { i ->
			Box(modifier = Modifier.weight(1f)) {
				dayHeader(startDate.plusDays(i.toLong()))
			}
		}
	}
}

@Preview(showBackground = true)
@Composable
fun WeekViewHeaderPreview() {
	WeekViewHeader(
		startDate = LocalDate.now(),
		currentDate = LocalDate.now().plusDays(1),
		numDays = 5,
		modifier = Modifier.sizeIn(maxWidth = 360.dp)
	)
}

@Composable
fun WeekViewSidebarLabel(
	hour: TimeGridUnit,
	hideTimeStamps: Boolean = false,
	modifier: Modifier = Modifier,
	slotHeight: Dp = 56.dp,
) {
	val timeFormat = if (DateFormat.is24HourFormat(LocalContext.current)) timeFormat24h else timeFormat12h
	val isDark = LocalIsDarkTheme.current
	val mutedInk = UltraPalette.textMuted(isDark)
	val tabularStyle = TextStyle(fontFeatureSettings = "tnum", fontSize = 9.5.sp)

	Box(
		modifier = modifier
			.fillMaxSize()
			.padding(horizontal = 4.dp, vertical = 2.dp)
	) {
		val showStart = !hideTimeStamps && slotHeight >= 36.dp
		val showEnd = !hideTimeStamps && slotHeight >= 48.dp

		if (showStart) {
			Text(
				text = timeFormat.format(hour.startTime.toJavaLocalTime()),
				style = tabularStyle,
				maxLines = 1,
				color = mutedInk,
				modifier = Modifier.align(Alignment.TopCenter)
			)
		}
		Text(
			text = hour.label,
			style = TextStyle(fontFeatureSettings = "tnum", fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
			maxLines = 1,
			color = UltraPalette.textPrimary(isDark),
			modifier = Modifier.align(Alignment.Center)
		)
		if (showEnd) {
			Text(
				text = timeFormat.format(hour.endTime.toJavaLocalTime()),
				style = tabularStyle,
				maxLines = 1,
				color = mutedInk,
				modifier = Modifier.align(Alignment.BottomCenter)
			)
		}
	}
}

@Preview(showBackground = true)
@Composable
fun BasicSidebarLabelPreview() {
	WeekViewStyle {
		WeekViewSidebarLabel(
			hour = TimeGridUnit(
				"1",
				kotlinx.datetime.LocalTime(9, 45),
				kotlinx.datetime.LocalTime(10, 30)
			),
			modifier = Modifier.sizeIn(maxHeight = 64.dp, maxWidth = 54.dp)
		)
	}
}

@Composable
fun WeekViewSidebar(
	startTime: LocalTime,
	endTime: LocalTime,
	hourHeight: Dp,
	endTimeOffset: Dp = 0.dp,
	modifier: Modifier = Modifier,
	hourList: List<TimeGridUnit>,
	hideTimeStamps: Boolean = false,
	label: @Composable (hour: TimeGridUnit) -> Unit = { hour ->
		val durationMins = (hour.endTime.hour * 60 + hour.endTime.minute) -
			(hour.startTime.hour * 60 + hour.startTime.minute)
		WeekViewSidebarLabel(
			hour = hour,
			hideTimeStamps = hideTimeStamps,
			slotHeight = hourHeight * (durationMins.coerceAtLeast(1) / 60f),
		)
	},
) {
	val totalMinutes = Duration.between(startTime, endTime).toMinutes().coerceAtLeast(60L)
	val hourSeparatorColor = MiuixTheme.colorScheme.dividerLine.copy(alpha = 0.34f)
	val boundaryTimes = remember(hourList) {
		hourList.flatMap { listOf(it.startTime, it.endTime) }.toSet()
	}

	Box(
		modifier = modifier
			.height(hourHeight * (totalMinutes / 60f) + endTimeOffset)
			.fillMaxWidth()
			.drawBehind {
				boundaryTimes.forEach { boundary ->
					val yPos = (Duration.between(startTime, boundary.toJavaLocalTime()).toMinutes() / 60f) *
						hourHeight.toPx()
					if (yPos > 1f && yPos < size.height - 1f) {
						drawLine(
							color = hourSeparatorColor,
							start = Offset(6.dp.toPx(), yPos),
							end = Offset(size.width, yPos),
							strokeWidth = 0.75f,
						)
					}
				}
			}
	) {
		hourList.forEach { hour ->
			val topOffset = hourHeight *
				(Duration.between(startTime, hour.startTime.toJavaLocalTime()).toMinutes() / 60f)

			val height = hourHeight *
				(Duration.between(hour.startTime.toJavaLocalTime(), hour.endTime.toJavaLocalTime()).toMinutes() / 60f)

			Box(
				modifier = Modifier
					.offset(y = topOffset)
					.height(height)
					.fillMaxWidth()
			) {
				label(hour)
			}
		}
	}
}

fun DrawScope.weekViewContentGrid(
	numDays: Int = 5,
	startX: Float = 0f,
	topOffsetPx: Float = 0f,
	startTime: LocalTime,
	hourHeight: Dp,
	hourList: List<TimeGridUnit>,
	dividerColor: Color,
	dividerWidth: Float,
	boundaryMinutes: IntArray? = null,
) {
	val gridWidth = (size.width - startX).coerceAtLeast(1f)
	val pxPerMinute = hourHeight.toPx() / 60f

	if (boundaryMinutes != null) {
		for (i in boundaryMinutes.indices) {
			val yPos = topOffsetPx + boundaryMinutes[i] * pxPerMinute
			if (yPos <= topOffsetPx || yPos >= size.height) continue
			drawLine(
				dividerColor,
				start = Offset(startX, yPos),
				end = Offset(size.width, yPos),
				strokeWidth = dividerWidth
			)
		}
	} else {
		val hours = hourList.map { listOf(it.startTime, it.endTime) }.flatten().toSet()
		hours.forEach {
			val yPos = topOffsetPx + ChronoUnit.MINUTES.between(startTime, it.toJavaLocalTime()) * pxPerMinute
			if (yPos <= topOffsetPx || yPos >= size.height) return@forEach
			drawLine(
				dividerColor,
				start = Offset(startX, yPos),
				end = Offset(size.width, yPos),
				strokeWidth = dividerWidth
			)
		}
	}
	repeat(numDays - 1) {
		val xPos = startX + (it + 1) * (gridWidth / numDays)
		drawLine(
			dividerColor,
			start = Offset(xPos, topOffsetPx),
			end = Offset(xPos, size.height),
			strokeWidth = dividerWidth
		)
	}
}

fun DrawScope.weekViewBackground(
	numDays: Int = 5,
	startX: Float = 0f,
	topOffsetPx: Float = 0f,
	startDate: LocalDate,
	startTime: LocalTime,
	hourHeight: Dp,
	pastBackgroundColor: Color,
	futureBackgroundColor: Color,
	todayHighlightColor: Color = Color.Unspecified,
	currentTime: kotlinx.datetime.LocalDateTime = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()),
) {
	val gridWidth = (size.width - startX).coerceAtLeast(1f)
	val dayWidth = gridWidth / numDays
	val localDate = currentTime.toJavaLocalDateTime().toLocalDate()
	val localTime = currentTime.toJavaLocalDateTime().toLocalTime()
	val bodyHeight = (size.height - topOffsetPx).coerceAtLeast(1f)

	repeat(numDays) {
		val columnDate = startDate.plusDays(it.toLong())
		val isTodayColumn = columnDate.isEqual(localDate)
		val columnStart = Offset(startX + it * dayWidth, topOffsetPx)
		val columnSize = Size(dayWidth, bodyHeight)

		if (isTodayColumn && todayHighlightColor != Color.Unspecified) {
			drawRect(todayHighlightColor, columnStart, columnSize)
		}

		val yPx = (ChronoUnit.MINUTES.between(startTime, localTime) / 60f * hourHeight.toPx())
			.coerceIn(0f, bodyHeight)
		val fraction = yPx / bodyHeight

		drawVerticalSplitRect(
			topColor = pastBackgroundColor,
			bottomColor = futureBackgroundColor,
			topLeft = columnStart,
			size = columnSize,
			division = when {
				columnDate.isAfter(localDate) -> 0f
				isTodayColumn -> fraction
				else -> 1f
			}
		)
	}
}

fun DrawScope.drawVerticalSplitRect(
	topColor: Color,
	bottomColor: Color,
	topLeft: Offset = Offset.Zero,
	size: Size,
	division: Float
) {
	when (division) {
		0f -> drawRect(bottomColor, topLeft, size)
		1f -> drawRect(topColor, topLeft, size)
		else -> {
			val topHeight = size.height * division
			drawRect(
				topColor,
				topLeft,
				size.copy(height = topHeight)
			)
			drawRect(
				bottomColor,
				topLeft.plus(Offset(0f, topHeight)),
				size.copy(height = size.height - topHeight)
			)
		}
	}
}

fun DrawScope.weekViewIndicator(
	numDays: Int = 5,
	startX: Float = 0f,
	topOffsetPx: Float = 0f,
	startDate: LocalDate,
	startTime: LocalTime,
	hourHeight: Dp,
	indicatorColor: Color,
	indicatorWidth: Float = 2.dp.toPx(),
	currentTime: kotlinx.datetime.LocalDateTime = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()),
) {
	val gridWidth = (size.width - startX).coerceAtLeast(1f)
	val dayWidth = gridWidth / numDays
	val yPos = topOffsetPx + ChronoUnit.MINUTES.between(
		startTime,
		currentTime.toJavaLocalDateTime().toLocalTime()
	) / 60f * hourHeight.toPx()
	val startDayIndex = ChronoUnit.DAYS.between(startDate, currentTime.toJavaLocalDateTime().toLocalDate())

	if (startDayIndex in 0..<numDays && yPos in topOffsetPx..size.height) {
		val leftX = startX + startDayIndex * dayWidth
		val rightX = startX + (startDayIndex + 1) * dayWidth
		drawLine(
			color = indicatorColor,
			start = Offset(leftX, yPos),
			end = Offset(rightX, yPos),
			strokeWidth = indicatorWidth
		)
		drawCircle(
			color = indicatorColor,
			radius = 4.dp.toPx(),
			center = Offset(leftX + 4.dp.toPx(), yPos)
		)
	}
}

suspend fun PointerInputScope.detectZoomGesture(
	onGesture: (centroid: Offset, zoom: Float) -> Unit
) {
	awaitEachGesture {
		var zoom = 1f
		var pastTouchSlop = false
		val touchSlop = viewConfiguration.touchSlop

		awaitFirstDown(requireUnconsumed = false)
		do {
			val event = awaitPointerEvent()
			val canceled = event.changes.fastAny { it.isConsumed }
			if (!canceled) {
				val zoomChange = event.calculateZoom()

				if (!pastTouchSlop) {
					zoom *= zoomChange

					val centroidSize = event.calculateCentroidSize(useCurrent = false)
					val zoomMotion = abs(1 - zoom) * centroidSize

					if (zoomMotion > touchSlop) {
						pastTouchSlop = true
					}
				}

				if (pastTouchSlop) {
					val centroid = event.calculateCentroid(useCurrent = false)
					if (zoomChange != 1f) {
						onGesture(centroid, zoomChange)
					}
					event.changes.fastForEach {
						if (it.positionChanged()) {
							it.consume()
						}
					}
				}
			}
		} while (!canceled && event.changes.fastAny { it.pressed })
	}
}

@Composable
fun <T> WeekViewContent(
	events: List<WeekViewEvent<T>>,
	modifier: Modifier = Modifier,
	numDays: Int = 5,
	startPadding: Dp = GlassGutterWidth,
	topPadding: Dp = 0.dp,
	startDate: LocalDate,
	startTime: LocalTime,
	endTime: LocalTime,
	endTimeOffset: Dp,
	hourHeight: Dp,
	hourList: List<TimeGridUnit>,
	indicatorColor: Color,
	pastBackgroundColor: Color,
	futureBackgroundColor: Color,
	dividerColor: Color = MiuixTheme.colorScheme.dividerLine.copy(alpha = 0.42f),
	dividerWidth: Float = 1f,
	currentTime: kotlinx.datetime.LocalDateTime = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()),
	sharedTransitionScope: SharedTransitionScope,
	eventContent: @Composable (event: WeekViewEvent<T>) -> Unit = {
		WeekViewEvent(
			event = it
		)
	}
) {
	val maxSimultaneous = 100
	val arrangedEvents = remember(events) {
		arrangeEvents(events, maxSimultaneous)
		events.sortedBy(WeekViewEvent<*>::start)
	}

	val density = LocalDensity.current
	val isDark = LocalIsDarkTheme.current
	val startXPx = with(density) { startPadding.toPx() }
	val topOffsetPx = with(density) { topPadding.toPx() }
	val todayColumnWash = MiuixTheme.colorScheme.primary.copy(alpha = if (isDark) 0.045f else 0.035f)
	val startMinutesOfDay = remember(startTime) { startTime.hour * 60 + startTime.minute }
	val totalMinutes = remember(startMinutesOfDay, endTime) {
		((endTime.hour * 60 + endTime.minute) - startMinutesOfDay).coerceAtLeast(60)
	}
	val startDateEpochDays = remember(startDate) { startDate.toEpochDay() }
	val boundaryMinutes = remember(hourList, startMinutesOfDay) {
		buildSet {
			hourList.forEach { unit ->
				add(unit.startTime.hour * 60 + unit.startTime.minute - startMinutesOfDay)
				add(unit.endTime.hour * 60 + unit.endTime.minute - startMinutesOfDay)
			}
		}.toIntArray()
	}

	Layout(
		content = {
			arrangedEvents.forEach { event ->
				key(event.id, event.start, event.end, event.title) {
					Box(modifier = Modifier.eventData(event)) {
						eventContent(event)
					}
				}
			}
		},
		modifier = modifier
			.drawWithContent {
				weekViewBackground(
					numDays = numDays,
					startX = startXPx,
					topOffsetPx = topOffsetPx,
					startDate = startDate,
					startTime = startTime,
					hourHeight = hourHeight,
					pastBackgroundColor = pastBackgroundColor,
					futureBackgroundColor = futureBackgroundColor,
					todayHighlightColor = todayColumnWash,
					currentTime = currentTime
				)

				weekViewContentGrid(
					numDays = numDays,
					startX = startXPx,
					topOffsetPx = topOffsetPx,
					startTime = startTime,
					hourHeight = hourHeight,
					hourList = hourList,
					dividerColor = dividerColor,
					dividerWidth = dividerWidth,
					boundaryMinutes = boundaryMinutes,
				)

				drawContent()

				weekViewIndicator(
					numDays = numDays,
					startX = startXPx,
					topOffsetPx = topOffsetPx,
					startDate = startDate,
					startTime = startTime,
					hourHeight = hourHeight,
					indicatorColor = indicatorColor,
					currentTime = currentTime
				)
			}
	) { measureables, constraints ->
		val pxPerMinute = hourHeight.toPx() / 60f
		val height = constraints.minHeight.coerceAtLeast(
			(topOffsetPx + totalMinutes * pxPerMinute + endTimeOffset.toPx()).roundToInt()
		)
		val width = constraints.maxWidth
		val gridWidth = (width.toFloat() - startXPx).coerceAtLeast(1f)
		val dayWidth = gridWidth / numDays
		val placeablesWithEvents = measureables.map { measurable ->
			val event = measurable.parentData as WeekViewEvent<*>
			val startTotalMins = event.start.date.toEpochDays() * 1440 + event.start.hour * 60 + event.start.minute
			val endTotalMins = event.end.date.toEpochDays() * 1440 + event.end.hour * 60 + event.end.minute
			val eventDurationMinutes = endTotalMins - startTotalMins
			val eventHeight = (eventDurationMinutes * pxPerMinute).roundToInt().coerceAtLeast(1)
			val itemWidth = (dayWidth / event.numSimultaneous).toInt().coerceAtLeast(1)
			val placeable = measurable.measure(
				constraints.copy(
					minWidth = itemWidth,
					maxWidth = itemWidth,
					minHeight = eventHeight,
					maxHeight = eventHeight
				)
			)
			Pair(placeable, event)
		}

		layout(width, height) {
			placeablesWithEvents.forEach { (placeable, event) ->
				val eventOffsetMinutes = (event.start.hour * 60 + event.start.minute) - startMinutesOfDay
				val eventY = (topOffsetPx + eventOffsetMinutes * pxPerMinute).roundToInt()
				val eventOffsetDays = event.start.date.toEpochDays().toLong() - startDateEpochDays
				val eventOffset = event.offsetSteps * (dayWidth / event.numSimultaneous)
				val eventX = startXPx + eventOffsetDays * dayWidth + eventOffset
				placeable.place(eventX.toInt(), eventY)
			}
		}
	}
}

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
		MiuixTheme.colorScheme.primary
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
