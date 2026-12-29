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
internal fun <T> arrangeEvents(events: List<WeekViewEvent<T>>, maxSimultaneous: Int): List<WeekViewEvent<T>> {
	if (events.isEmpty()) return emptyList()

	val count = events.size
	val numSimultaneous = IntArray(count) { 1 }
	val offsetSteps = IntArray(count) { 0 }
	val columnSpan = IntArray(count) { 1 }
	val simultaneousData = arrayOfNulls<List<T>>(count)
	val simultaneousSelfIndex = IntArray(count) { 0 }

	val eventQueue: PriorityQueue<TimelineEvent> = PriorityQueue(EventComparator())
	val regionQueue: Queue<TimelineEvent> = LinkedList()
	val regionEventIds = LinkedHashSet<Int>()

	events.forEachIndexed { i, event ->
		eventQueue.add(TimelineEvent(event.start, EventType.EVENT_START, i))
		eventQueue.add(TimelineEvent(event.end, EventType.EVENT_STOP, i))
	}

	while (!eventQueue.isEmpty()) {
		var overlap = 0
		var numOverlapping = 0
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
			if (overlap > numOverlapping) numOverlapping = overlap
		}

		// limit the overlap as specified by the function parameter
		if (numOverlapping > maxSimultaneous) numOverlapping = maxSimultaneous
		val cols = numOverlapping.coerceAtLeast(1)

		val usedColumns = IntArray(cols) { -1 }
		while (!regionQueue.isEmpty()) {
			event = regionQueue.remove()
			if (event.eventType === EventType.EVENT_START) {
				// find an available column for this rectangle, and assign the X values
				var placed = false
				for (column in 0 until cols) {
					if (usedColumns[column] < 0) {
						usedColumns[column] = event.eventId
						offsetSteps[event.eventId] = column
						numSimultaneous[event.eventId] = cols
						placed = true
						break
					}
				}
				if (!placed) {
					offsetSteps[event.eventId] = (cols - 1).coerceAtLeast(0)
					numSimultaneous[event.eventId] = cols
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

		// Populate cycle-free simultaneousData (including self) & expand into unoccupied right columns
		val regionIds = regionEventIds.toList()
		for (id in regionIds) {
			val target = events[id]
			val overlappingIds = regionIds
				.filter { otherId ->
					val other = events[otherId]
					other.start < target.end && other.end > target.start
				}
				.sortedWith(compareBy<Int> { offsetSteps[it] }.thenBy { events[it].id })

			val dataEntries = ArrayList<T>(overlappingIds.size)
			var selfIdx = 0
			for (otherId in overlappingIds) {
				val d = events[otherId].data ?: continue
				if (otherId == id) {
					selfIdx = dataEntries.size
				}
				dataEntries.add(d)
			}
			simultaneousData[id] = dataEntries
			simultaneousSelfIndex[id] = selfIdx

			var span = 1
			for (nextCol in (offsetSteps[id] + 1) until cols) {
				val blockedInCol = regionIds.any { otherId ->
					val other = events[otherId]
					offsetSteps[otherId] == nextCol && other.start < target.end && other.end > target.start
				}
				if (!blockedInCol) {
					span++
				} else {
					break
				}
			}
			columnSpan[id] = span
		}
	}

	eventQueue.clear()
	regionQueue.clear()

	return events.mapIndexed { i, event ->
		event.copy(
			numSimultaneous = numSimultaneous[i],
			offsetSteps = offsetSteps[i],
			columnSpan = columnSpan[i],
			simultaneousData = simultaneousData[i].orEmpty(),
			simultaneousSelfIndex = simultaneousSelfIndex[i],
			isArranged = true,
		)
	}.sortedBy(WeekViewEvent<*>::start)
}
