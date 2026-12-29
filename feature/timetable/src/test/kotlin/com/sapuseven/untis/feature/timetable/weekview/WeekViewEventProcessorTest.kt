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
		val arranged = arrangeEvents(all, maxSimultaneous = 100).associateBy { it.id }

		assertEquals(3, arranged.getValue(1L).numSimultaneous)
		assertEquals(0, arranged.getValue(1L).offsetSteps)
		assertEquals(1, arranged.getValue(1L).columnSpan)
		assertTrue(arranged.getValue(1L).isArranged)

		assertEquals(1, arranged.getValue(2L).columnSpan)
		assertEquals(1, arranged.getValue(3L).columnSpan)

		// Midday & afternoon cancelled lessons only overlap fullDay (col 0), so they expand across cols 1..2 (2/3 width)
		assertEquals(3, arranged.getValue(4L).numSimultaneous)
		assertEquals(1, arranged.getValue(4L).offsetSteps)
		assertEquals(2, arranged.getValue(4L).columnSpan)

		assertEquals(3, arranged.getValue(5L).numSimultaneous)
		assertEquals(1, arranged.getValue(5L).offsetSteps)
		assertEquals(2, arranged.getValue(5L).columnSpan)

		// simultaneousData includes only time-overlapping events (including self)
		assertEquals(listOf(1L, 4L), arranged.getValue(4L).simultaneousData)
		assertEquals(1, arranged.getValue(4L).simultaneousSelfIndex)
		assertFalse(arranged.getValue(4L).simultaneousData.contains(3L))
		assertFalse(arranged.getValue(4L).simultaneousData.contains(5L))
	}

	@Test
	fun arrangeEvents_doesNotMutateInputAndComputesFreshStatePerRun() {
		val a = ev(10L, 8, 0, 9, 0)
		val b = ev(11L, 8, 0, 9, 0)
		val firstRun = arrangeEvents(listOf(a, b), maxSimultaneous = 100)
		assertEquals(2, firstRun.first { it.id == 10L }.numSimultaneous)
		assertEquals(1, a.numSimultaneous)
		assertFalse(a.isArranged)

		val secondRun = arrangeEvents(listOf(a), maxSimultaneous = 100)
		val sole = secondRun.single()
		assertEquals(1, sole.numSimultaneous)
		assertEquals(0, sole.offsetSteps)
		assertEquals(1, sole.columnSpan)
		assertEquals(listOf(10L), sole.simultaneousData)
		assertEquals(0, sole.simultaneousSelfIndex)
	}
}
