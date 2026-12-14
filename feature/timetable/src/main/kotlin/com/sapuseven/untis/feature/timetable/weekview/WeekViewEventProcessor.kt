package com.sapuseven.untis.feature.timetable.weekview

import kotlinx.datetime.LocalDateTime
import java.util.LinkedList
import java.util.PriorityQueue
import java.util.Queue


private enum class EventType {
	EVENT_START,
	EVENT_STOP
}

private data class TimelineEvent(
	val eventTime: LocalDateTime,
	val eventType: EventType,
	val eventId: Int,
	val eventData: WeekViewEvent<*>
)

private class EventComparator : Comparator<TimelineEvent> {
	override fun compare(o1: TimelineEvent, o2: TimelineEvent): Int {
		if (o1.eventTime > o2.eventTime) return 1
		if (o1.eventTime < o2.eventTime) return -1
		if (o1.eventType === EventType.EVENT_START && o2.eventType === EventType.EVENT_STOP) return 1
		if (o1.eventType === EventType.EVENT_STOP && o2.eventType === EventType.EVENT_START) return -1
		if (o1.eventId > o2.eventId) return 1
		if (o1.eventId < o2.eventId) return -1
		return 0
	}
}

// Based on https://stackoverflow.com/questions/53215825/return-optimized-x-coordinates-to-normalize-maximize-area-for-an-array-of-rectan#answer-53222638
// (Archive: https://web.archive.org/web/20230222010425/https://stackoverflow.com/questions/53215825/return-optimized-x-coordinates-to-normalize-maximize-area-for-an-array-of-rectan)
internal fun <T> arrangeEvents(events: List<WeekViewEvent<T>>, maxSimultaneous: Int) {
	events.forEach { event ->
		event.numSimultaneous = 1
		event.offsetSteps = 0
		event.columnSpan = 1
		event.simultaneousEvents.clear()
	}

	val eventQueue: PriorityQueue<TimelineEvent> = PriorityQueue(EventComparator())
	val regionQueue: Queue<TimelineEvent> = LinkedList()
	val regionEventIds = LinkedHashSet<Int>()

	events.forEachIndexed { i, event ->
		val startEvent = TimelineEvent(event.start, EventType.EVENT_START, i, event)
		eventQueue.add(startEvent)
		val stopEvent = TimelineEvent(event.end, EventType.EVENT_STOP, i, event)
		eventQueue.add(stopEvent)
	}

	while (!eventQueue.isEmpty()) {
		var overlap = 0
		var numOverlappping = 0
		regionEventIds.clear()
		var event: TimelineEvent
		while (!eventQueue.isEmpty()) { // take from the event queue
			event = eventQueue.remove()
			regionQueue.add(event) // save in the region queue
			regionEventIds.add(event.eventId)

			if (event.eventType === EventType.EVENT_START) {
				overlap++
			} else {
				overlap--
			}
			if (overlap == 0) // reached the end of a region
				break
			if (overlap > numOverlappping) numOverlappping = overlap
		}

		// limit the overlap as specified by the function parameter
		if (numOverlappping > maxSimultaneous) numOverlappping = maxSimultaneous
		val cols = numOverlappping.coerceAtLeast(1)

		val usedColumns = IntArray(cols) { -1 }
		while (!regionQueue.isEmpty()) {
			event = regionQueue.remove()
			if (event.eventType === EventType.EVENT_START) {
				// find an available column for this rectangle, and assign the X values
				var placed = false
				for (column in 0 until cols) {
					if (usedColumns[column] < 0) {
						usedColumns[column] = event.eventId
						events[event.eventId].offsetSteps = column
						events[event.eventId].numSimultaneous = cols
						placed = true
						break
					}
				}
				if (!placed) {
					events[event.eventId].offsetSteps = (cols - 1).coerceAtLeast(0)
					events[event.eventId].numSimultaneous = cols
				}
			} else {
				// free the column that's being used for this rectangle
				for (i in 0 until cols) {
					if (usedColumns[i] == event.eventId) {
						usedColumns[i] = -1
						break
					}
				}
			}
		}

		// Populate accurate simultaneousEvents (including self) & expand into unoccupied right columns
		val regionIds = regionEventIds.toList()
		for (id in regionIds) {
			val target = events[id]
			val overlappingNeighbors = regionIds
				.map { events[it] }
				.filter { other -> other.start < target.end && other.end > target.start }
				.sortedWith(compareBy<WeekViewEvent<T>> { it.offsetSteps }.thenBy { it.id })
			target.simultaneousEvents.addAll(overlappingNeighbors)

			var span = 1
			for (nextCol in (target.offsetSteps + 1) until cols) {
				val blockedInCol = regionIds.any { otherId ->
					val other = events[otherId]
					other.offsetSteps == nextCol && other.start < target.end && other.end > target.start
				}
				if (!blockedInCol) {
					span++
				} else {
					break
				}
			}
			target.columnSpan = span
		}
	}

	eventQueue.clear()
	regionQueue.clear()
}
