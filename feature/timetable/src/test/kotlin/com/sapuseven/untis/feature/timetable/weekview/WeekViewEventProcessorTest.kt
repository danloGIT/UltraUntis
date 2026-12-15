package com.sapuseven.untis.feature.timetable.weekview

import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class WeekViewEventProcessorTest {

	private fun ev(id: Long, startHour: Int, startMin: Int, endHour: Int, endMin: Int, cancelled: Boolean = false): WeekViewEvent<Long> =
		WeekViewEvent(
			id = id,
			title = "Sub$id",
			eventStyle = EventStyle.Regular,
			start = LocalDateTime(2026, 12, 16, startHour, startMin),
			end = LocalDateTime(2026, 12, 16, endHour, endMin),
			data = id,
			isCancelled = cancelled,
		)

	@Test
	fun arrangeEvents_expandsCancelledLessonsIntoUnoccupiedRightColumns() {
		val fullDay = ev(1L, 7, 45, 16, 0)
		val morningCancelled = ev(2L, 7, 45, 9, 15, cancelled = true)
		val morningOther = ev(3L, 7, 45, 9, 15)
		val middayCancelled = ev(4L, 9, 35, 11, 5, cancelled = true)
		val afternoonCancelled = ev(5L, 11, 25, 12, 55, cancelled = true)

		val all = listOf(fullDay, morningCancelled, morningOther, middayCancelled, afternoonCancelled)
		arrangeEvents(all, maxSimultaneous = 100)

		assertEquals(3, fullDay.numSimultaneous)
		assertEquals(0, fullDay.offsetSteps)
		assertEquals(1, fullDay.columnSpan)

		assertEquals(1, morningCancelled.columnSpan)
		assertEquals(1, morningOther.columnSpan)

		// Midday & afternoon cancelled lessons only overlap fullDay (col 0), so they expand across cols 1..2 (2/3 width)
		assertEquals(3, middayCancelled.numSimultaneous)
		assertEquals(1, middayCancelled.offsetSteps)
		assertEquals(2, middayCancelled.columnSpan)

		assertEquals(3, afternoonCancelled.numSimultaneous)
		assertEquals(1, afternoonCancelled.offsetSteps)
		assertEquals(2, afternoonCancelled.columnSpan)

		// simultaneousEvents includes only time-overlapping events (including self)
		assertTrue(middayCancelled.simultaneousEvents.containsAll(listOf(fullDay, middayCancelled)))
		assertFalse(middayCancelled.simultaneousEvents.contains(morningOther))
		assertFalse(middayCancelled.simultaneousEvents.contains(afternoonCancelled))
	}

	@Test
	fun arrangeEvents_resetsStaleStateAcrossRuns() {
		val a = ev(10L, 8, 0, 9, 0)
		val b = ev(11L, 8, 0, 9, 0)
		arrangeEvents(listOf(a, b), maxSimultaneous = 100)
		assertEquals(2, a.numSimultaneous)

		// Running alone later resets numSimultaneous back to 1 and clears old neighbors
		arrangeEvents(listOf(a), maxSimultaneous = 100)
		assertEquals(1, a.numSimultaneous)
		assertEquals(0, a.offsetSteps)
		assertEquals(1, a.columnSpan)
		assertEquals(listOf(10L), a.simultaneousEvents.map { it.id })
	}
}
