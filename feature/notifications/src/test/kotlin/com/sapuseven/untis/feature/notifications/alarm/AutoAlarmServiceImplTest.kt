package com.sapuseven.untis.feature.notifications.alarm

import com.sapuseven.untis.core.datastore.UserSettingsDataSource
import com.sapuseven.untis.core.datastore.model.UserSettings
import com.sapuseven.untis.core.domain.cache.FromCache
import com.sapuseven.untis.core.domain.repository.TimetableRepository
import com.sapuseven.untis.core.domain.repository.UserRepository
import com.sapuseven.untis.core.domain.service.ScheduledAlarmInfo
import com.sapuseven.untis.core.model.timetable.Element
import com.sapuseven.untis.core.model.timetable.ElementType
import com.sapuseven.untis.core.model.timetable.Period
import com.sapuseven.untis.core.model.timetable.PeriodState
import com.sapuseven.untis.core.model.timetable.School
import com.sapuseven.untis.core.model.timetable.SchoolApi
import com.sapuseven.untis.core.model.timetable.TimeGrid
import com.sapuseven.untis.core.model.timetable.Timetable
import com.sapuseven.untis.core.model.user.User
import com.sapuseven.untis.feature.notifications.events.EventNotificationRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import java.util.Calendar
import kotlin.test.Test
import kotlin.test.assertEquals

internal class AutoAlarmServiceImplTest {

	private val zone = TimeZone.UTC
	private val fixedClock = object : Clock {
		override fun now(): Instant = Instant.parse("2026-12-14T05:00:00Z") // Monday
	}

	private val testSubject = Element(
		id = 200L,
		type = ElementType.SUBJECT,
		shortName = "MAT",
		longName = "Mathematics",
		backColor = "#2196F3",
		timetableAllowed = true,
	)

	private val testClass = Element(
		id = 10L,
		type = ElementType.CLASS,
		shortName = "10A",
		longName = "Class 10A",
		backColor = "#664080",
		timetableAllowed = true,
	)

	private val testUser = User(
		id = 1L,
		name = "student",
		displayName = "Student",
		school = School(
			name = "testschool",
			displayName = "Test School",
			api = SchoolApi(
				base = "https://example.invalid",
				jsonRpc = "https://example.invalid/jsonrpc",
				rest = "",
				restAuth = "",
			),
		),
		credentials = null,
		element = testClass,
		rights = emptyList(),
		timeGrid = TimeGrid(emptyList()),
	)

	private fun periodOn(
		id: Long,
		year: Int,
		month: Int,
		day: Int,
		hour: Int,
		minute: Int,
		states: List<PeriodState> = listOf(PeriodState.REGULAR),
	): Period {
		val start = LocalDateTime(year, month, day, hour, minute)
		val end = LocalDateTime(year, month, day, hour, (minute + 45).coerceAtMost(59))
		return Period(
			id = id,
			lessonId = id,
			startDateTime = start,
			endDateTime = end,
			foreColor = "#FFFFFF",
			backColor = "#664080",
			innerForeColor = "#FFFFFF",
			innerBackColor = "#664080",
			elements = listOf(testSubject),
			states = states,
		)
	}

	@Test
	fun syncAlarmForUser_schedulesEveryDayOfWeekAndDefaultsToTwoHourInterval() = runTest {
		val settings = UserSettings.newBuilder()
			.setAutoAlarmEnable(true)
			.setAutoAlarmMinutesBefore(60)
			.setAutoAlarmSkipCancelled(true)
			.build()

		val userSettingsDataSource = mockk<UserSettingsDataSource>()
		every { userSettingsDataSource.getSettings(testUser.id) } returns flowOf(settings)
		coEvery { userSettingsDataSource.updateSettings(any()) } returns Unit

		val userRepository = mockk<UserRepository>()
		every { userRepository.observeActiveUser() } returns flowOf(testUser)

		val timetable = Timetable(
			startDate = LocalDate(2026, 12, 14),
			endDate = LocalDate(2026, 12, 20),
			timestamp = fixedClock.now(),
			periods = listOf(
				// Monday: first period cancelled -> should use 08:50 period (alarm 07:50)
				periodOn(1L, 2026, 12, 14, 8, 0, states = listOf(PeriodState.CANCELLED)),
				periodOn(2L, 2026, 12, 14, 8, 50),
				// Tuesday: 08:00 -> alarm 07:00
				periodOn(3L, 2026, 12, 15, 8, 0),
				// Wednesday: 09:00 -> alarm 08:00
				periodOn(4L, 2026, 12, 16, 9, 0),
				// Thursday: 08:00 -> alarm 07:00
				periodOn(5L, 2026, 12, 17, 8, 0),
				// Friday: 08:15 -> alarm 07:15
				periodOn(6L, 2026, 12, 18, 8, 15),
				// Saturday: 09:30 -> alarm 08:30
				periodOn(7L, 2026, 12, 19, 9, 30),
				// Sunday: 10:00 -> alarm 09:00
				periodOn(8L, 2026, 12, 20, 10, 0),
			),
		)

		val timetableRepository = mockk<TimetableRepository>()
		every {
			timetableRepository.getTimetable(testUser, any(), FromCache.NEVER)
		} returns flowOf(timetable)

		val syncedAlarmsSlot = slot<List<ScheduledAlarmInfo>>()
		val autoAlarmRepository = mockk<AutoAlarmRepository>(relaxed = true)
		coEvery {
			autoAlarmRepository.syncSystemClockAlarms(testUser.id, capture(syncedAlarmsSlot), false)
		} returns 7

		val eventNotificationRepository = mockk<EventNotificationRepository>(relaxed = true)

		val service = AutoAlarmServiceImpl(
			userSettingsDataSource = userSettingsDataSource,
			userRepository = userRepository,
			timetableRepository = timetableRepository,
			autoAlarmRepository = autoAlarmRepository,
			eventNotificationRepository = eventNotificationRepository,
			clock = fixedClock,
			zone = zone,
		)

		val alarms = service.syncAlarmForUser(testUser)

		assertEquals(7, alarms.size)
		assertEquals(
			listOf(
				Calendar.MONDAY,
				Calendar.TUESDAY,
				Calendar.WEDNESDAY,
				Calendar.THURSDAY,
				Calendar.FRIDAY,
				Calendar.SATURDAY,
				Calendar.SUNDAY,
			),
			alarms.map { it.calendarDayOfWeek },
		)
		assertEquals(
			listOf(7 to 50, 7 to 0, 8 to 0, 7 to 0, 7 to 15, 8 to 30, 9 to 0),
			alarms.map { it.hour to it.minute },
		)
		assertEquals(7, syncedAlarmsSlot.captured.size)
		verify { autoAlarmRepository.schedulePeriodicSync(2) }
		coVerify(exactly = 1) { autoAlarmRepository.syncSystemClockAlarms(testUser.id, any(), false) }
	}

	@Test
	fun updateCheckIntervalHours_persistsClampedIntervalAndUpdatesWorker() = runTest {
		val settings = UserSettings.newBuilder()
			.setAutoAlarmEnable(true)
			.setAutoAlarmCheckIntervalHours(5)
			.build()

		val userSettingsDataSource = mockk<UserSettingsDataSource>()
		every { userSettingsDataSource.getSettings(testUser.id) } returns flowOf(settings)
		coEvery { userSettingsDataSource.updateSettings(any()) } returns Unit

		val userRepository = mockk<UserRepository>()
		every { userRepository.observeActiveUser() } returns flowOf(testUser)

		val timetableRepository = mockk<TimetableRepository>(relaxed = true)
		val autoAlarmRepository = mockk<AutoAlarmRepository>(relaxed = true)
		val eventNotificationRepository = mockk<EventNotificationRepository>(relaxed = true)

		val service = AutoAlarmServiceImpl(
			userSettingsDataSource = userSettingsDataSource,
			userRepository = userRepository,
			timetableRepository = timetableRepository,
			autoAlarmRepository = autoAlarmRepository,
			eventNotificationRepository = eventNotificationRepository,
			clock = fixedClock,
			zone = zone,
		)

		service.updateCheckIntervalHours(6)

		verify { autoAlarmRepository.schedulePeriodicSync(6) }
		coVerify { userSettingsDataSource.updateSettings(any()) }
	}

	@Test
	fun syncAlarmForUser_skipsLocallyHiddenAndLocallyCancelledPeriods() = runTest {
		val settings = UserSettings.newBuilder()
			.setAutoAlarmEnable(true)
			.setAutoAlarmMinutesBefore(60)
			.setAutoAlarmSkipCancelled(true)
			.addHiddenPeriodIds(101L)
			.addLocallyCancelledPeriodIds(102L)
			.build()

		val userSettingsDataSource = mockk<UserSettingsDataSource>()
		every { userSettingsDataSource.getSettings(testUser.id) } returns flowOf(settings)
		coEvery { userSettingsDataSource.updateSettings(any()) } returns Unit

		val userRepository = mockk<UserRepository>()
		every { userRepository.observeActiveUser() } returns flowOf(testUser)

		val timetable = Timetable(
			startDate = LocalDate(2026, 12, 14),
			endDate = LocalDate(2026, 12, 20),
			timestamp = fixedClock.now(),
			periods = listOf(
				periodOn(101L, 2026, 12, 14, 7, 30), // Hidden locally
				periodOn(102L, 2026, 12, 14, 8, 15), // Cancelled locally
				periodOn(103L, 2026, 12, 14, 9, 45), // Effective first active lesson -> alarm 08:45
			),
		)

		val timetableRepository = mockk<TimetableRepository>()
		every {
			timetableRepository.getTimetable(testUser, any(), FromCache.NEVER)
		} returns flowOf(timetable)

		val autoAlarmRepository = mockk<AutoAlarmRepository>(relaxed = true)
		coEvery { autoAlarmRepository.syncSystemClockAlarms(testUser.id, any(), false) } returns 1
		val eventNotificationRepository = mockk<EventNotificationRepository>(relaxed = true)

		val service = AutoAlarmServiceImpl(
			userSettingsDataSource = userSettingsDataSource,
			userRepository = userRepository,
			timetableRepository = timetableRepository,
			autoAlarmRepository = autoAlarmRepository,
			eventNotificationRepository = eventNotificationRepository,
			clock = fixedClock,
			zone = zone,
		)

		val alarms = service.syncAlarmForUser(testUser)

		assertEquals(1, alarms.size)
		assertEquals(8 to 45, alarms.first().hour to alarms.first().minute)
	}
}
