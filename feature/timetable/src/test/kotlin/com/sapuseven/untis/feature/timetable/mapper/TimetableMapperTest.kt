package com.sapuseven.untis.feature.timetable.mapper

import androidx.compose.ui.graphics.Color
import com.sapuseven.untis.core.datastore.model.UserSettings
import com.sapuseven.untis.core.model.timetable.Element
import com.sapuseven.untis.core.model.timetable.ElementType
import com.sapuseven.untis.core.model.timetable.Period
import com.sapuseven.untis.core.model.timetable.PeriodState
import com.sapuseven.untis.feature.timetable.weekview.EventStyle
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

	@Test
	fun mapPeriods_appliesCustomStatusColorsAndFallsBackToRegular() {
		val examArgb = 0xFFFFAA00.toInt()
		val irregularArgb = 0xFF7B1FA2.toInt()
		val cancelledArgb = 0xFFD32F2F.toInt()
		val regularArgb = 0xFF2E7D32.toInt()

		val customSettings = UserSettings.newBuilder()
			.setSchoolBackgroundCustomized(true) // disable school colors for exam/irregular/cancelled/regular
			.setBackgroundRegular(regularArgb)
			.setBackgroundExam(examArgb)
			.setBackgroundIrregular(irregularArgb)
			.setBackgroundCancelled(cancelledArgb)
			.build()

		val mapped = mapper.mapPeriodsToWeekViewEvents(
			periods = listOf(
				samplePeriod(1L, listOf(PeriodState.REGULAR)),
				samplePeriod(2L, listOf(PeriodState.EXAM)),
				samplePeriod(3L, listOf(PeriodState.IRREGULAR)),
				samplePeriod(4L, listOf(PeriodState.CANCELLED)),
			),
			contextType = ElementType.CLASS,
			userSettings = customSettings,
		).associateBy { it.id }

		assertEquals(Color(regularArgb), (mapped.getValue(1L).eventStyle as EventStyle.Custom).color)
		assertEquals(Color(examArgb), (mapped.getValue(2L).eventStyle as EventStyle.Custom).color)
		assertEquals(Color(irregularArgb), (mapped.getValue(3L).eventStyle as EventStyle.Custom).color)
		assertEquals(Color(cancelledArgb), (mapped.getValue(4L).eventStyle as EventStyle.Custom).color)

		val fallbackSettings = UserSettings.newBuilder()
			.setSchoolBackgroundCustomized(true)
			.setBackgroundRegular(regularArgb)
			.build()

		val fallbackMapped = mapper.mapPeriodsToWeekViewEvents(
			periods = listOf(
				samplePeriod(2L, listOf(PeriodState.EXAM)),
				samplePeriod(3L, listOf(PeriodState.IRREGULAR)),
				samplePeriod(4L, listOf(PeriodState.CANCELLED)),
			),
			contextType = ElementType.CLASS,
			userSettings = fallbackSettings,
		).associateBy { it.id }

		assertEquals(Color(regularArgb), (fallbackMapped.getValue(2L).eventStyle as EventStyle.Custom).color)
		assertEquals(Color(regularArgb), (fallbackMapped.getValue(3L).eventStyle as EventStyle.Custom).color)
		assertEquals(Color(regularArgb), (fallbackMapped.getValue(4L).eventStyle as EventStyle.Custom).color)
	}
}
