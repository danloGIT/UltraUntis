package com.sapuseven.untis.feature.timetable.mapper

import com.sapuseven.untis.core.datastore.model.UserSettings
import com.sapuseven.untis.core.model.timetable.Element
import com.sapuseven.untis.core.model.timetable.ElementType
import com.sapuseven.untis.core.model.timetable.Period
import com.sapuseven.untis.core.model.timetable.PeriodState
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

internal class TimetableMapperTest {

	private val mapper = TimetableMapper()

	private val subject = Element(
		id = 100L,
		type = ElementType.SUBJECT,
		shortName = "PHY",
		longName = "Physics",
		backColor = "#1565C0",
		timetableAllowed = true,
	)

	private fun samplePeriod(
		id: Long,
		states: List<PeriodState> = listOf(PeriodState.REGULAR),
	): Period = Period(
		id = id,
		lessonId = id,
		startDateTime = LocalDateTime(2026, 12, 14, 8, 0),
		endDateTime = LocalDateTime(2026, 12, 14, 8, 45),
		foreColor = "#FFFFFF",
		backColor = "#1565C0",
		innerForeColor = "#FFFFFF",
		innerBackColor = "#1565C0",
		elements = listOf(subject),
		states = states,
	)

	@Test
	fun mapPeriods_excludesLocallyHiddenPeriods() {
		val settings = UserSettings.newBuilder()
			.addHiddenPeriodIds(10L)
			.build()

		val mapped = mapper.mapPeriodsToWeekViewEvents(
			periods = listOf(samplePeriod(10L), samplePeriod(11L)),
			contextType = ElementType.CLASS,
			userSettings = settings,
		)

		assertEquals(listOf(11L), mapped.map { it.id })
	}

	@Test
	fun mapPeriods_marksLocallyCancelledPeriodWithCrossOutAndHidesWhenConfigured() {
		val settingsVisible = UserSettings.newBuilder()
			.addLocallyCancelledPeriodIds(20L)
			.setTimetableHideCancelled(false)
			.setLessonCancelledCrossOutEnable(true)
			.build()

		val visible = mapper.mapPeriodsToWeekViewEvents(
			periods = listOf(samplePeriod(20L), samplePeriod(21L)),
			contextType = ElementType.CLASS,
			userSettings = settingsVisible,
		)

		assertEquals(2, visible.size)
		val cancelledEvent = visible.first { it.id == 20L }
		val regularEvent = visible.first { it.id == 21L }
		assertTrue(cancelledEvent.isCancelled)
		assertFalse(regularEvent.isCancelled)

		val settingsHidden = settingsVisible.toBuilder()
			.setTimetableHideCancelled(true)
			.build()

		val filtered = mapper.mapPeriodsToWeekViewEvents(
			periods = listOf(samplePeriod(20L), samplePeriod(21L)),
			contextType = ElementType.CLASS,
			userSettings = settingsHidden,
		)
		assertEquals(listOf(21L), filtered.map { it.id })
	}
}
