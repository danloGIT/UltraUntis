package com.sapuseven.untis.feature.timetable

import com.sapuseven.untis.core.domain.cache.FromCache
import com.sapuseven.untis.core.domain.timetable.GetTimetableUseCase
import com.sapuseven.untis.core.model.timetable.Element
import com.sapuseven.untis.core.model.timetable.ElementType
import com.sapuseven.untis.core.model.timetable.Period
import com.sapuseven.untis.core.model.timetable.PeriodState
import com.sapuseven.untis.core.model.timetable.School
import com.sapuseven.untis.core.model.timetable.SchoolApi
import com.sapuseven.untis.core.model.timetable.TimeGrid
import com.sapuseven.untis.core.model.timetable.Timetable
import com.sapuseven.untis.core.model.user.User
import com.sapuseven.untis.feature.timetable.mapper.TimetableMapper
import com.sapuseven.untis.feature.timetable.weekview.EventStyle
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class TimetablePageManagerTest {
	private val testElement = Element(
		id = 101L,
		type = ElementType.CLASS,
		shortName = "10A",
		longName = "Class 10A",
		timetableAllowed = true,
	)

	private val testUser = User(
		id = 1L,
		name = "Student",
		displayName = "Student",
		school = School(
			name = "demo",
			displayName = "Demo School",
			api = SchoolApi(
				base = "https://example.invalid",
				jsonRpc = "https://example.invalid/jsonrpc",
				rest = "",
				restAuth = "",
			)
		),
		credentials = null,
		element = testElement,
		rights = emptyList(),
		timeGrid = TimeGrid(emptyList()),
	)

	private fun samplePeriod(id: Long = 10L) = Period(
		id = id,
		lessonId = 20L,
		startDateTime = LocalDateTime(2026, 11, 23, 8, 0),
		endDateTime = LocalDateTime(2026, 11, 23, 8, 45),
		foreColor = "#000000",
		backColor = "#FFFFFF",
		innerForeColor = "#000000",
		innerBackColor = "#FFFFFF",
		elements = listOf(
			Element(1L, ElementType.SUBJECT, "MAT", "Mathematics", timetableAllowed = true),
			Element(2L, ElementType.ROOM, "204", "Room 204", timetableAllowed = true),
			Element(3L, ElementType.TEACHER, "MUE", "Mueller", timetableAllowed = true),
		),
		states = listOf(PeriodState.REGULAR),
	)

	@Test
	fun loadPage_transitionsFromLoadingToPopulated() = runTest {
		val timestamp = Instant.parse("2026-11-23T07:55:00Z")
		val timetable = Timetable(
			startDate = LocalDate(2026, 11, 23),
			endDate = LocalDate(2026, 11, 27),
			timestamp = timestamp,
			periods = listOf(samplePeriod()),
		)

		val getTimetable = mockk<GetTimetableUseCase>()
		every {
			getTimetable(testUser, testElement, 0, FromCache.CACHED_THEN_LOAD)
		} returns flow {
			delay(10)
			emit(timetable)
		}

		val manager = TimetablePageManager(
			getTimetable = getTimetable,
			timetableMapper = TimetableMapper(),
			user = testUser,
		)

		assertFalse(manager.pagerState.value.isLoading)

		manager.loadPage(page = 0, element = testElement, skipCache = false)

		val finalState = manager.pagerState.value
		assertFalse(finalState.isLoading)
		assertNull(finalState.error)
		assertEquals(timestamp, finalState.lastRefresh[0])
		val events = finalState.events[0]
		assertNotNull(events)
		assertEquals(1, events.size)
		assertEquals("MAT", events.first().title.toString())
		assertEquals(EventStyle.Regular, events.first().eventStyle)
	}

	@Test
	fun preloadPages_populatesAdjacentPagesAndClearsLoading() = runTest {
		val timestamp = Instant.parse("2026-11-23T08:00:00Z")
		val getTimetable = mockk<GetTimetableUseCase>()
		(-1..1).forEach { page ->
			every {
				getTimetable(testUser, testElement, page, FromCache.CACHED_THEN_LOAD)
			} returns flowOf(
				Timetable(
					startDate = LocalDate(2026, 11, 23),
					endDate = LocalDate(2026, 11, 27),
					timestamp = timestamp,
					periods = listOf(samplePeriod(id = page + 100L)),
				)
			)
		}

		val manager = TimetablePageManager(
			getTimetable = getTimetable,
			timetableMapper = TimetableMapper(),
			user = testUser,
		)

		manager.preloadPages(page = 0, element = testElement)

		val state = manager.pagerState.value
		assertFalse(state.isLoading)
		assertNull(state.error)
		assertEquals(setOf(-1, 0, 1), state.events.keys)
		assertEquals(1, state.events[0]?.size)
	}

	@Test
	fun loadPage_failureSetsErrorAndStopsLoading() = runTest {
		val getTimetable = mockk<GetTimetableUseCase>()
		every {
			getTimetable(testUser, testElement, 0, FromCache.NEVER)
		} returns flow {
			throw IllegalStateException("Network unreachable")
		}

		val manager = TimetablePageManager(
			getTimetable = getTimetable,
			timetableMapper = TimetableMapper(),
			user = testUser,
		)

		manager.loadPage(page = 0, element = testElement, skipCache = true)

		val state = manager.pagerState.value
		assertFalse(state.isLoading)
		assertNotNull(state.error)
		assertTrue(state.error!!.contains("Network unreachable"))
	}

	@Test
	fun preloadPages_errorOnAdjacentPageDoesNotLeakIntoCurrentPage() = runTest {
		val timestamp = Instant.parse("2026-11-23T08:00:00Z")
		val getTimetable = mockk<GetTimetableUseCase>()
		(-1..0).forEach { page ->
			every {
				getTimetable(testUser, testElement, page, FromCache.CACHED_THEN_LOAD)
			} returns flowOf(
				Timetable(
					startDate = LocalDate(2026, 11, 23),
					endDate = LocalDate(2026, 11, 27),
					timestamp = timestamp,
					periods = listOf(samplePeriod(id = page + 100L)),
				)
			)
		}
		every {
			getTimetable(testUser, testElement, 1, FromCache.CACHED_THEN_LOAD)
		} returns flow {
			throw IllegalStateException("No right for timetable")
		}

		val manager = TimetablePageManager(
			getTimetable = getTimetable,
			timetableMapper = TimetableMapper(),
			user = testUser,
		)

		manager.preloadPages(page = 0, element = testElement)

		val state = manager.pagerState.value
		assertNull(state.errors[0])
		assertNotNull(state.errors[1])
		assertEquals(1, state.events[0]?.size)
	}

	@Test
	fun loadPage_studentNoRightFallsBackToUserClassId() = runTest {
		val timestamp = Instant.parse("2026-11-23T08:00:00Z")
		val studentElement = Element(55L, ElementType.STUDENT, "Max", "Max Mustermann", timetableAllowed = true)
		val classElement = Element(101L, ElementType.CLASS, "Max Mustermann", "Max Mustermann", timetableAllowed = true)
		val userWithClass = testUser.copy(
			displayName = "Max Mustermann",
			element = studentElement,
			classIds = listOf(101L),
		)

		val getTimetable = mockk<GetTimetableUseCase>()
		every {
			getTimetable(userWithClass, studentElement, 0, FromCache.NEVER)
		} returns flow {
			throw IllegalStateException("No right for timetable")
		}
		every {
			getTimetable(userWithClass, classElement, 0, FromCache.NEVER)
		} returns flowOf(
			Timetable(
				startDate = LocalDate(2026, 11, 23),
				endDate = LocalDate(2026, 11, 27),
				timestamp = timestamp,
				periods = listOf(samplePeriod(id = 42L)),
			)
		)

		val manager = TimetablePageManager(
			getTimetable = getTimetable,
			timetableMapper = TimetableMapper(),
			user = userWithClass,
		)

		manager.loadPage(page = 0, element = studentElement, skipCache = true)

		val state = manager.pagerState.value
		assertNull(state.errors[0])
		assertEquals(1, state.events[0]?.size)
		assertEquals("MAT", state.events[0]?.first()?.title.toString())
	}

	@Test
	fun examIrregularCancelledPreserveSubjectColorAndHomeworkIndexSetsFlag() = runTest {
		val timestamp = Instant.parse("2026-11-23T08:00:00Z")
		val examPeriod = samplePeriod(id = 1L).copy(states = listOf(PeriodState.EXAM))
		val irregularPeriod = samplePeriod(id = 2L).copy(states = listOf(PeriodState.IRREGULAR))
		val cancelledPeriod = samplePeriod(id = 3L).copy(states = listOf(PeriodState.CANCELLED))
		val timetable = Timetable(
			startDate = LocalDate(2026, 11, 23),
			endDate = LocalDate(2026, 11, 27),
			timestamp = timestamp,
			periods = listOf(examPeriod, irregularPeriod, cancelledPeriod),
		)

		val getTimetable = mockk<GetTimetableUseCase>()
		every {
			getTimetable(testUser, testElement, 0, FromCache.NEVER)
		} returns flowOf(timetable)

		val manager = TimetablePageManager(
			getTimetable = getTimetable,
			timetableMapper = TimetableMapper(),
			user = testUser,
		)

		manager.loadPage(page = 0, element = testElement, skipCache = true)
		var events = manager.pagerState.value.events[0]!!
		assertEquals(3, events.size)
		assertTrue(events.all { it.eventStyle === EventStyle.Regular })
		assertTrue(events[0].isExam)
		assertTrue(events[1].isSubstitution)
		assertTrue(events[2].isCancelled)
		assertFalse(events[0].hasHomework)

		manager.updateHomeworkIndex(setOf(1L to LocalDate(2026, 11, 23)))
		events = manager.pagerState.value.events[0]!!
		assertTrue(events.all { it.hasHomework })
	}

	@Test
	fun blackOrTransparentSchoolColorsDoNotProduceBlackLessons() = runTest {
		val timestamp = Instant.parse("2026-11-23T08:00:00Z")
		val blackPeriod = samplePeriod(id = 10L).copy(
			backColor = "#000000",
			innerBackColor = "#00000000",
		)
		val colouredSubjectPeriod = samplePeriod(id = 11L).copy(
			elements = listOf(
				Element(
					id = 2L,
					type = ElementType.SUBJECT,
					shortName = "BIO",
					longName = "Biology",
					backColor = "#2E7D32",
					timetableAllowed = true,
				)
			),
			states = listOf(PeriodState.CANCELLED),
			backColor = "#000000",
			innerBackColor = "#000000",
		)
		val timetable = Timetable(
			startDate = LocalDate(2026, 11, 23),
			endDate = LocalDate(2026, 11, 27),
			timestamp = timestamp,
			periods = listOf(blackPeriod, colouredSubjectPeriod),
		)

		val getTimetable = mockk<GetTimetableUseCase>()
		every {
			getTimetable(testUser, testElement, 0, FromCache.NEVER)
		} returns flowOf(timetable)

		val manager = TimetablePageManager(
			getTimetable = getTimetable,
			timetableMapper = TimetableMapper(),
			user = testUser,
		)
		manager.loadPage(page = 0, element = testElement, skipCache = true)

		val events = manager.pagerState.value.events[0]!!
		assertEquals(2, events.size)
		assertTrue(events[0].eventStyle === EventStyle.Regular)
		assertTrue(events[1].eventStyle is EventStyle.Custom)
	}

	@Test
	fun loadPage_emitsCachedFirstAndIncrementsRefreshVersionOnNetworkUpdate() = runTest {
		val cachedTimetable = Timetable(
			startDate = LocalDate(2026, 11, 23),
			endDate = LocalDate(2026, 11, 27),
			timestamp = Instant.parse("2026-11-23T08:00:00Z"),
			periods = listOf(samplePeriod(id = 100L)),
			fromCache = true,
		)
		val freshTimetable = Timetable(
			startDate = LocalDate(2026, 11, 23),
			endDate = LocalDate(2026, 11, 27),
			timestamp = Instant.parse("2026-11-23T09:00:00Z"),
			periods = listOf(samplePeriod(id = 100L), samplePeriod(id = 101L)),
			fromCache = false,
		)

		var cachedEventCount: Int? = null
		var cachedRefreshVersion: Int? = -1
		lateinit var manager: TimetablePageManager
		val getTimetable = mockk<GetTimetableUseCase>()
		every {
			getTimetable(testUser, testElement, 0, FromCache.CACHED_THEN_LOAD)
		} returns flow {
			emit(cachedTimetable)
			cachedEventCount = manager.pagerState.value.events[0]?.size
			cachedRefreshVersion = manager.pagerState.value.dataRefreshVersions[0]
			emit(freshTimetable)
		}

		manager = TimetablePageManager(
			getTimetable = getTimetable,
			timetableMapper = TimetableMapper(),
			user = testUser,
		)
		manager.loadPage(page = 0, element = testElement, skipCache = false)

		assertEquals(1, cachedEventCount)
		assertNull(cachedRefreshVersion)

		val state = manager.pagerState.value
		assertEquals(2, state.events[0]?.size)
		assertEquals(1, state.dataRefreshVersions[0])
		val eventVersions = state.eventRefreshVersions[0].orEmpty()
		assertEquals(1, eventVersions.size)
		assertTrue(eventVersions.keys.single().startsWith("id:101:"))
	}

	@Test
	fun loadPage_identicalNetworkReloadDoesNotTriggerRefreshOrEventBlur() = runTest {
		val cachedTimetable = Timetable(
			startDate = LocalDate(2026, 11, 23),
			endDate = LocalDate(2026, 11, 27),
			timestamp = Instant.parse("2026-11-23T08:00:00Z"),
			periods = listOf(samplePeriod(id = 100L)),
			fromCache = true,
		)
		val freshTimetable = Timetable(
			startDate = LocalDate(2026, 11, 23),
			endDate = LocalDate(2026, 11, 27),
			timestamp = Instant.parse("2026-11-23T09:00:00Z"),
			periods = listOf(samplePeriod(id = 100L)),
			fromCache = false,
		)

		val getTimetable = mockk<GetTimetableUseCase>()
		every {
			getTimetable(testUser, testElement, 0, FromCache.CACHED_THEN_LOAD)
		} returns flowOf(cachedTimetable, freshTimetable)

		val manager = TimetablePageManager(
			getTimetable = getTimetable,
			timetableMapper = TimetableMapper(),
			user = testUser,
		)
		manager.loadPage(page = 0, element = testElement, skipCache = false)

		val state = manager.pagerState.value
		assertNull(state.dataRefreshVersions[0])
		assertTrue(state.eventRefreshVersions[0].isNullOrEmpty())
	}

	@Test
	fun loadPage_singleChangedLessonOnlyBumpsThatLessonsVersion() = runTest {
		val unchanged = samplePeriod(id = 100L)
		val originalSecond = samplePeriod(id = 101L)
		val updatedSecond = originalSecond.copy(states = listOf(PeriodState.CANCELLED))

		val cachedTimetable = Timetable(
			startDate = LocalDate(2026, 11, 23),
			endDate = LocalDate(2026, 11, 27),
			timestamp = Instant.parse("2026-11-23T08:00:00Z"),
			periods = listOf(unchanged, originalSecond),
			fromCache = true,
		)
		val freshTimetable = Timetable(
			startDate = LocalDate(2026, 11, 23),
			endDate = LocalDate(2026, 11, 27),
			timestamp = Instant.parse("2026-11-23T09:00:00Z"),
			periods = listOf(unchanged, updatedSecond),
			fromCache = false,
		)

		val getTimetable = mockk<GetTimetableUseCase>()
		every {
			getTimetable(testUser, testElement, 0, FromCache.CACHED_THEN_LOAD)
		} returns flowOf(cachedTimetable, freshTimetable)

		val manager = TimetablePageManager(
			getTimetable = getTimetable,
			timetableMapper = TimetableMapper(),
			user = testUser,
		)
		manager.loadPage(page = 0, element = testElement, skipCache = false)

		val state = manager.pagerState.value
		assertEquals(1, state.dataRefreshVersions[0])
		val eventVersions = state.eventRefreshVersions[0].orEmpty()
		assertEquals(1, eventVersions.size)
		assertTrue(eventVersions.keys.single().startsWith("id:101:"))
		assertFalse(eventVersions.keys.any { it.startsWith("id:100:") })
	}

	@Test
	fun preloadPages_allCachedDoesNotToggleLoading() = runTest {
		val timestamp = Instant.parse("2026-11-23T08:00:00Z")
		val getTimetable = mockk<GetTimetableUseCase>()
		(-1..1).forEach { page ->
			every {
				getTimetable(testUser, testElement, page, FromCache.CACHED_THEN_LOAD)
			} returns flowOf(
				Timetable(
					startDate = LocalDate(2026, 11, 23),
					endDate = LocalDate(2026, 11, 27),
					timestamp = timestamp,
					periods = listOf(samplePeriod(id = page + 100L)),
				)
			)
		}

		val manager = TimetablePageManager(
			getTimetable = getTimetable,
			timetableMapper = TimetableMapper(),
			user = testUser,
		)
		manager.preloadPages(page = 0, element = testElement)

		val observedLoading = mutableListOf<Boolean>()
		observedLoading += manager.pagerState.value.isLoading
		manager.preloadPages(page = 0, element = testElement)
		observedLoading += manager.pagerState.value.isLoading
		assertTrue(observedLoading.none { it })
	}

	@Test
	fun updateUserSettings_nonMapperChangeDoesNotRemapEvents() = runTest {
		val timestamp = Instant.parse("2026-11-23T08:00:00Z")
		val getTimetable = mockk<GetTimetableUseCase>()
		every {
			getTimetable(testUser, testElement, 0, FromCache.NEVER)
		} returns flowOf(
			Timetable(
				startDate = LocalDate(2026, 11, 23),
				endDate = LocalDate(2026, 11, 27),
				timestamp = timestamp,
				periods = listOf(samplePeriod(id = 10L)),
			)
		)

		val manager = TimetablePageManager(
			getTimetable = getTimetable,
			timetableMapper = TimetableMapper(),
			user = testUser,
		)
		manager.loadPage(page = 0, element = testElement, skipCache = true)
		val initialSettings = com.sapuseven.untis.core.datastore.model.UserSettings.newBuilder()
			.setTimetableZoomLevel(1.0f)
			.build()
		manager.updateUserSettings(initialSettings)
		val eventsAfterInitial = manager.pagerState.value.events[0]

		val zoomChangedSettings = initialSettings.toBuilder()
			.setTimetableZoomLevel(1.5f)
			.setTimetableItemCornerRadius(16)
			.build()
		manager.updateUserSettings(zoomChangedSettings)
		val eventsAfterZoom = manager.pagerState.value.events[0]

		assertTrue(eventsAfterInitial === eventsAfterZoom)
	}
}
