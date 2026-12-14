@file:OptIn(ExperimentalSharedTransitionApi::class)

package com.sapuseven.untis.feature.timetable.weekview

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.ParentDataModifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.sapuseven.untis.core.model.timetable.TimeGridUnit
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import java.time.LocalDate
import java.time.LocalTime
import kotlin.math.roundToInt
import com.sapuseven.untis.core.ui.common.UltraTheme

private class EventDataModifier(
	val event: WeekViewEvent<*>,
) : ParentDataModifier {
	override fun Density.modifyParentData(parentData: Any?) = event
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
	dividerColor: Color = UltraTheme.colorScheme.dividerLine.copy(alpha = 0.42f),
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
	val todayColumnWash = UltraTheme.colorScheme.primary.copy(alpha = if (isDark) 0.045f else 0.035f)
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
			val cols = event.numSimultaneous.coerceAtLeast(1)
			val colWidth = dayWidth / cols
			val span = event.columnSpan.coerceIn(1, cols)
			val itemWidth = (colWidth * span).roundToInt().coerceAtLeast(1)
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
				placeable.place(eventX.toInt(), eventY)
			}
		}
	}
}
