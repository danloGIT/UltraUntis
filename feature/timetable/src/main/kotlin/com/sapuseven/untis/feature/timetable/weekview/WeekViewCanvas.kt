package com.sapuseven.untis.feature.timetable.weekview

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculateCentroidSize
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastAny
import androidx.compose.ui.util.fastForEach
import com.sapuseven.untis.core.model.timetable.TimeGridUnit
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toJavaLocalDateTime
import kotlinx.datetime.toJavaLocalTime
import kotlinx.datetime.toLocalDateTime
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import kotlin.math.abs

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
