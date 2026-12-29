@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.sapuseven.untis.feature.timetable.weekview

import android.os.Build
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.ParentDataModifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sapuseven.untis.core.model.timetable.TimeGridUnit
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.LocalAnimationSpeedScale
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.ultraDuration
import com.sapuseven.untis.core.ui.common.ultraSmoothSpring
import com.sapuseven.untis.feature.timetable.weekViewEventStableKey
import kotlinx.coroutines.launch
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.roundToInt

@Immutable
private class EventDataModifier(
	val event: WeekViewEvent<*>,
) : ParentDataModifier {
	override fun Density.modifyParentData(parentData: Any?) = event

	override fun equals(other: Any?): Boolean {
		if (this === other) return true
		return other is EventDataModifier && event == other.event
	}

	override fun hashCode(): Int = event.hashCode()
}

private fun Modifier.eventData(event: WeekViewEvent<*>) = this.then(EventDataModifier(event))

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
	eventRefreshVersions: Map<String, Int> = emptyMap(),
	eventContent: @Composable (event: WeekViewEvent<T>) -> Unit = {
		WeekViewEvent(
			event = it
		)
	}
) {
	val initialVersionsBaseline = remember { eventRefreshVersions }
	val maxSimultaneous = 100
	val arrangedEvents = remember(events) {
		val (holidays, lessons) = events.partition { it.data == null }
		val arrangedLessons = if (lessons.any { !it.isArranged }) {
			arrangeEvents(lessons, maxSimultaneous)
		} else {
			lessons
		}
		if (holidays.isEmpty()) arrangedLessons else holidays + arrangedLessons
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
			val seenKeys = HashMap<String, Int>(arrangedEvents.size)
			arrangedEvents.forEach { event ->
				val stableKey = weekViewEventStableKey(event)
				val occurrence = seenKeys[stableKey] ?: 0
				seenKeys[stableKey] = occurrence + 1
				val refreshVersion = eventRefreshVersions[stableKey] ?: 0
				val baselineVersion = initialVersionsBaseline[stableKey] ?: 0
				key(stableKey, occurrence) {
					Box(
						modifier = Modifier
							.eventData(event)
							.selectiveRefreshBlur(
								refreshVersion = refreshVersion,
								baselineVersion = baselineVersion,
							)
					) {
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
			val cols = event.numSimultaneous.coerceAtLeast(1)
			val colWidth = dayWidth / cols
			val span = event.columnSpan.coerceIn(1, cols)
			val itemWidth = if (event.daySpan > 1) {
				(dayWidth * event.daySpan).roundToInt().coerceAtLeast(1)
			} else {
				(colWidth * span).roundToInt().coerceAtLeast(1)
			}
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
				val colWidth = dayWidth / event.numSimultaneous.coerceAtLeast(1)
				val eventOffset = event.offsetSteps * colWidth
				val eventX = startXPx + eventOffsetDays * dayWidth + eventOffset
				val zIndex = when {
					event.isCancelled || event.eventStyle === EventStyle.Cancelled -> 2f
					event.data == null -> 0f
					else -> 1f
				}
				placeable.place(eventX.toInt(), eventY, zIndex = zIndex)
			}
		}
	}
}

@Composable
private fun Modifier.selectiveRefreshBlur(
	refreshVersion: Int,
	baselineVersion: Int,
): Modifier {
	var lastSeenVersion by remember { mutableIntStateOf(baselineVersion) }
	val speedScale = LocalAnimationSpeedScale.current
	val eventStyle = LocalWeekViewEventStyle.current
	val cardCornerRadius = remember(eventStyle.cornerRadius) {
		(if (eventStyle.cornerRadius <= 6) 10 else eventStyle.cornerRadius.coerceIn(6, 14)).dp
	}
	val cardShape = remember(cardCornerRadius) { SquircleShape(cardCornerRadius) }
	val blurAnim = remember { Animatable(0f) }
	val alphaAnim = remember { Animatable(1f) }
	val scaleAnim = remember { Animatable(1f) }
	var isAnimating by remember { mutableStateOf(false) }

	LaunchedEffect(refreshVersion, speedScale) {
		if (refreshVersion > lastSeenVersion) {
			lastSeenVersion = refreshVersion
			isAnimating = true
			try {
				val easeInOut = CubicBezierEasing(0.42f, 0f, 0.20f, 1f)
				val inDuration = ultraDuration(180, speedScale)
				val outDuration = ultraDuration(340, speedScale)

				// Phase 1: smooth ease-in into frosted blur
				val blurIn = launch {
					blurAnim.animateTo(
						targetValue = 11f,
						animationSpec = tween(durationMillis = inDuration, easing = easeInOut),
					)
				}
				val alphaIn = launch {
					alphaAnim.animateTo(
						targetValue = 0.56f,
						animationSpec = tween(durationMillis = inDuration, easing = easeInOut),
					)
				}
				val scaleIn = launch {
					scaleAnim.animateTo(
						targetValue = 0.962f,
						animationSpec = tween(durationMillis = inDuration, easing = easeInOut),
					)
				}
				blurIn.join()
				alphaIn.join()
				scaleIn.join()

				// Phase 2: smooth ease-out back to razor-sharp card
				val blurOut = launch {
					blurAnim.animateTo(
						targetValue = 0f,
						animationSpec = tween(durationMillis = outDuration, easing = easeInOut),
					)
				}
				val alphaOut = launch {
					alphaAnim.animateTo(
						targetValue = 1f,
						animationSpec = tween(durationMillis = outDuration, easing = easeInOut),
					)
				}
				val scaleOut = launch {
					scaleAnim.animateTo(
						targetValue = 1f,
						animationSpec = ultraSmoothSpring(speedScale = speedScale),
					)
				}
				blurOut.join()
				alphaOut.join()
				scaleOut.join()
			} finally {
				blurAnim.snapTo(0f)
				alphaAnim.snapTo(1f)
				scaleAnim.snapTo(1f)
				isAnimating = false
			}
		}
	}

	if (!isAnimating && refreshVersion <= lastSeenVersion) {
		return this
	}

	return this.graphicsLayer {
		val blurVal = blurAnim.value
		alpha = alphaAnim.value
		scaleX = scaleAnim.value
		scaleY = scaleAnim.value
		shape = cardShape
		clip = blurVal > 0.1f
		renderEffect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurVal > 0.1f) {
			val px = blurVal.dp.toPx()
			BlurEffect(px, px, TileMode.Clamp)
		} else {
			null
		}
	}
}
