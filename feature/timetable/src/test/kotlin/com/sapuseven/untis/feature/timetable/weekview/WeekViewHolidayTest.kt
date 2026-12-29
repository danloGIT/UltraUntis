package com.sapuseven.untis.feature.timetable.weekview

import kotlinx.datetime.LocalDate as KLocalDate
import kotlinx.datetime.LocalTime as KLocalTime
import java.time.LocalDate
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class WeekViewHolidayTest {

	private val monday = LocalDate.of(2026, 12, 14)
	private val startTime = KLocalTime(7, 45)
	private val endTime = KLocalTime(16, 0)

	@Test
	fun buildHolidayEventsForWeek_includesSingleDayMondayHoliday() {
		val holiday = WeekViewHoliday(
			title = "Founder's Day",
			colorScheme = EventStyle.Holiday,
			start = KLocalDate(2026, 12, 14),
			end = KLocalDate(2026, 12, 14),
		)

		val events = buildHolidayEventsForWeek<Unit>(listOf(holiday), monday, numDays = 5, startTime, endTime)

		assertEquals(1, events.size)
		val single = events.single()
		assertEquals(KLocalDate(2026, 12, 14), single.start.date)
		assertEquals(1, single.daySpan)
		assertTrue(single.isArranged)
		assertTrue(single.id < 0L)
	}

	@Test
	fun buildHolidayEventsForWeek_includesSingleDayLastWeekdayHoliday() {
		val holiday = WeekViewHoliday(
			title = "Winter Break Start",
			colorScheme = EventStyle.Holiday,
			start = KLocalDate(2026, 12, 18),
			end = KLocalDate(2026, 12, 18),
		)

		val events = buildHolidayEventsForWeek<Unit>(listOf(holiday), monday, numDays = 5, startTime, endTime)

		assertEquals(1, events.size)
		val single = events.single()
		assertEquals(KLocalDate(2026, 12, 18), single.start.date)
		assertEquals(1, single.daySpan)
		assertTrue(single.isArranged)
	}

	@Test
	fun buildHolidayEventsForWeek_clampsMultiWeekHolidayToSingleUnifiedBlock() {
		val holiday = WeekViewHoliday(
			title = "Christmas Holidays",
			colorScheme = EventStyle.Holiday,
			start = KLocalDate(2026, 12, 10),
			end = KLocalDate(2026, 12, 28),
		)

		val events = buildHolidayEventsForWeek<Unit>(listOf(holiday), monday, numDays = 5, startTime, endTime)

		assertEquals(1, events.size)
		val unified = events.single()
		assertEquals(KLocalDate(2026, 12, 14), unified.start.date)
		assertEquals(KLocalDate(2026, 12, 14), unified.end.date)
		assertEquals(startTime, unified.start.time)
		assertEquals(endTime, unified.end.time)
		assertEquals(5, unified.daySpan)
		assertTrue(unified.isArranged)
		assertTrue(unified.id < 0L)
	}

	@Test
	fun buildHolidayEventsForWeek_clampsPartialWeekHolidaySpan() {
		val holiday = WeekViewHoliday(
			title = "Autumn Break",
			colorScheme = EventStyle.Holiday,
			start = KLocalDate(2026, 12, 16),
			end = KLocalDate(2026, 12, 22),
		)

		val events = buildHolidayEventsForWeek<Unit>(listOf(holiday), monday, numDays = 5, startTime, endTime)

		assertEquals(1, events.size)
		val unified = events.single()
		assertEquals(KLocalDate(2026, 12, 16), unified.start.date)
		assertEquals(3, unified.daySpan)
		assertTrue(unified.isArranged)
	}

	@Test
	fun buildHolidayEventsForWeek_excludesOutOfRangeHolidays() {
		val past = WeekViewHoliday(
			title = "Past Holiday",
			colorScheme = EventStyle.Holiday,
			start = KLocalDate(2026, 12, 12),
			end = KLocalDate(2026, 12, 13),
		)
		val future = WeekViewHoliday(
			title = "Future Holiday",
			colorScheme = EventStyle.Holiday,
			start = KLocalDate(2026, 12, 19),
			end = KLocalDate(2026, 12, 25),
		)

		val events = buildHolidayEventsForWeek<Unit>(listOf(past, future), monday, numDays = 5, startTime, endTime)

		assertTrue(events.isEmpty())
	}
}
