package com.sapuseven.untis.feature.timetable

import android.util.Log
import com.sapuseven.untis.core.datastore.model.UserSettings
import com.sapuseven.untis.core.domain.cache.FromCache
import com.sapuseven.untis.core.domain.timetable.GetTimetableUseCase
import com.sapuseven.untis.core.model.timetable.Element
import com.sapuseven.untis.core.model.timetable.ElementType
import com.sapuseven.untis.core.model.timetable.Period
import com.sapuseven.untis.core.model.timetable.Timetable
import com.sapuseven.untis.core.model.user.User
import com.sapuseven.untis.feature.timetable.mapper.TimetableMapper
import com.sapuseven.untis.feature.timetable.weekview.WeekViewEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.withContext
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate

class TimetablePageManager(
	private val getTimetable: GetTimetableUseCase,
	private val timetableMapper: TimetableMapper,
	private val user: User,
	private val logDebug: (String) -> Unit = { msg -> runCatching { Log.d(TAG, msg) } },
	private val logError: (String, Throwable) -> Unit = { msg, e -> runCatching { Log.e(TAG, msg, e) } },
) {
	val pagerState = MutableStateFlow(
		PagerState(
			events = emptyMap(),
			rawTimetables = emptyMap(),
			lastRefresh = emptyMap(),
			dataRefreshVersions = emptyMap(),
			isLoading = false,
			errors = emptyMap(),
		)
	)

	@Volatile
	private var currentUserSettings: UserSettings? = null

	@Volatile
	private var currentHomeworkIndex: Set<Pair<Long, LocalDate>> = emptySet()

	@Volatile
	private var fallbackClassElement: Element? = null

	fun updateUserSettings(userSettings: UserSettings?) {
		val previous = currentUserSettings
		currentUserSettings = userSettings
		if (previous != userSettings) {
			remapLoadedEvents()
		}
	}

	fun updateHomeworkIndex(homeworkIndex: Set<Pair<Long, LocalDate>>) {
		if (currentHomeworkIndex != homeworkIndex) {
			currentHomeworkIndex = homeworkIndex
			remapLoadedEvents()
		}
	}

	private fun remapLoadedEvents() {
		pagerState.update { state ->
			if (state.rawTimetables.isEmpty()) state
			else state.copy(
				events = state.rawTimetables.mapValues { (_, entry) ->
					timetableMapper.mapPeriodsToWeekViewEvents(
						periods = entry.second.periods,
						contextType = entry.first,
						userSettings = currentUserSettings,
						homeworkBySubjectAndDate = currentHomeworkIndex,
					)
				}
			)
		}
	}

	private fun isPersonalStudentRequest(element: Element): Boolean =
		element.type == ElementType.STUDENT && user.element?.id == element.id

	private fun isNoRightError(e: Throwable): Boolean =
		e.message?.contains("no right", ignoreCase = true) == true ||
			e.cause?.message?.contains("no right", ignoreCase = true) == true

	private fun resolveClassFallbackElement(): Element? =
		user.classIds.firstOrNull { it > 0L }?.let { classId ->
			Element.personal(classId, ElementType.CLASS, user.displayName)
		}

	private suspend fun collectTimetable(page: Int, element: Element, fromCache: FromCache) {
		getTimetable(user, element, page, fromCache).collect { timetable ->
			val events = timetableMapper.mapPeriodsToWeekViewEvents(
				periods = timetable.periods,
				contextType = element.type,
				userSettings = currentUserSettings,
				homeworkBySubjectAndDate = currentHomeworkIndex,
			)
			logDebug("Loaded timetable page=$page periods=${timetable.periods.size} events=${events.size} timestamp=${timetable.timestamp}")

			pagerState.update {
				val previousEvents = it.events[page]
				val changedKeys = if (!timetable.fromCache && previousEvents != null) {
					computeChangedEventKeys(previousEvents, events)
				} else {
					emptySet()
				}
				val hasRemovals = if (!timetable.fromCache && previousEvents != null) {
					val newKeys = events.asSequence().map(::weekViewEventStableKey).toHashSet()
					previousEvents.any { prev -> weekViewEventStableKey(prev) !in newKeys }
				} else {
					false
				}
				val hasMeaningfulChange = changedKeys.isNotEmpty() || hasRemovals

				val nextRefreshVersion = if (hasMeaningfulChange) {
					(it.dataRefreshVersions[page] ?: 0) + 1
				} else {
					it.dataRefreshVersions[page] ?: 0
				}
				val updatedVersions = if (nextRefreshVersion > 0) {
					it.dataRefreshVersions + (page to nextRefreshVersion)
				} else {
					it.dataRefreshVersions
				}

				val updatedEventVersions = if (changedKeys.isNotEmpty()) {
					val existingPageMap = it.eventRefreshVersions[page].orEmpty()
					val nextPageMap = existingPageMap.toMutableMap()
					changedKeys.forEach { key ->
						nextPageMap[key] = (existingPageMap[key] ?: 0) + 1
					}
					it.eventRefreshVersions + (page to nextPageMap)
				} else {
					it.eventRefreshVersions
				}

				it.copy(
					lastRefresh = it.lastRefresh + (page to timetable.timestamp),
					events = it.events + (page to events),
					rawTimetables = it.rawTimetables + (page to (element.type to timetable)),
					dataRefreshVersions = updatedVersions,
					eventRefreshVersions = updatedEventVersions,
					errors = it.errors - page,
				)
			}
		}
	}

	private suspend fun loadPage(page: Int, element: Element, fromCache: FromCache) {
		val activeElement = if (isPersonalStudentRequest(element)) {
			fallbackClassElement ?: element
		} else {
			element
		}
		logDebug("Fetching timetable page=$page element=${activeElement.shortName.ifBlank { activeElement.id.toString() }} (${activeElement.type}) fromCache=$fromCache userId=${user.id}")
		try {
			collectTimetable(page, activeElement, fromCache)
		} catch (e: Throwable) {
			val fallback = if (isPersonalStudentRequest(element) && fallbackClassElement == null && isNoRightError(e)) {
				resolveClassFallbackElement()
			} else {
				null
			}
			if (fallback != null) {
				try {
					logDebug("Personal student timetable returned no right; falling back to classId=${fallback.id}")
					fallbackClassElement = fallback
					collectTimetable(page, fallback, fromCache)
					return
				} catch (fallbackErr: Throwable) {
					val message = fallbackErr.message?.takeIf { it.isNotBlank() }
						?: fallbackErr::class.simpleName
						?: "Failed to load timetable"
					pagerState.update { it.copy(errors = it.errors + (page to message)) }
					logError("Fallback page load failed for page=$page elementId=${fallback.id}: $message", fallbackErr)
					return
				}
			}

			val message = e.message?.takeIf { it.isNotBlank() }
				?: e::class.simpleName
				?: "Failed to load timetable"
			pagerState.update { it.copy(errors = it.errors + (page to message)) }
			logError("Page load failed for page=$page elementId=${activeElement.id}: $message", e)
		}
	}

	suspend fun loadPage(page: Int, element: Element, skipCache: Boolean = false) {
		pagerState.update { it.copy(isLoading = true, errors = it.errors - page) }
		try {
			loadPage(page, element, if (skipCache) FromCache.NEVER else FromCache.CACHED_THEN_LOAD)
		} finally {
			pagerState.update { it.copy(isLoading = false) }
		}
	}

	suspend fun preloadPages(page: Int, element: Element, forceReloadAll: Boolean = false) {
		pagerState.update { it.copy(isLoading = true, errors = it.errors - page) }
		try {
			val targetPages = buildList {
				if (forceReloadAll || page !in pagerState.value.events.keys) add(page)
				listOf(page - 1, page + 1).forEach { adj ->
					if (forceReloadAll || adj !in pagerState.value.events.keys) add(adj)
				}
			}
			if (targetPages.isNotEmpty()) {
				logDebug("Preloading pages=$targetPages center=$page elementId=${element.id}")
				coroutineScope {
					targetPages.map { targetPage ->
						async {
							loadPage(targetPage, element, FromCache.CACHED_THEN_LOAD)
						}
					}.awaitAll()
				}
			}
		} finally {
			pagerState.update { it.copy(isLoading = false) }
		}
	}

	/**
	 * Silently populates an extended multi-week lesson cache around [centerPage] without
	 * showing loading indicators or surfacing background errors to the UI.
	 */
	suspend fun warmExtendedCache(centerPage: Int, element: Element) = withContext(Dispatchers.IO) {
		val extendedPages = ((centerPage - 3)..(centerPage + 4))
			.filter { it !in pagerState.value.rawTimetables.keys }
		if (extendedPages.isEmpty()) return@withContext
		val activeElement = if (isPersonalStudentRequest(element)) fallbackClassElement ?: element else element
		extendedPages.forEach { targetPage ->
			runCatching {
				collectTimetable(targetPage, activeElement, FromCache.CACHED_THEN_LOAD)
			}
		}
	}

	data class PagerState(
		val events: Map<Int, List<WeekViewEvent<Period>>> = emptyMap(),
		val rawTimetables: Map<Int, Pair<ElementType, Timetable>> = emptyMap(),
		val lastRefresh: Map<Int, Instant> = emptyMap(),
		val dataRefreshVersions: Map<Int, Int> = emptyMap(),
		val eventRefreshVersions: Map<Int, Map<String, Int>> = emptyMap(),
		val isLoading: Boolean = false,
		val errors: Map<Int, String> = emptyMap(),
	) {
		val error: String?
			get() = errors.values.lastOrNull()
	}

	companion object {
		private const val TAG = "TimetablePageManager"
	}
}

internal fun weekViewEventStableKey(event: WeekViewEvent<*>): String =
	if (event.id != 0L) "id:${event.id}:${event.start}:${event.end}"
	else "slot:${event.start}:${event.end}:${event.title}"

internal fun weekViewEventContentFingerprint(event: WeekViewEvent<Period>): Int {
	val p = event.data
	return listOf(
		event.title.toString(),
		event.top.toString(),
		event.bottom.toString(),
		event.start,
		event.end,
		event.eventStyle,
		event.hasHomework,
		event.hasInfo,
		event.isSubstitution,
		event.isExam,
		event.isCancelled,
		p?.states,
		p?.infoTexts,
		p?.homeworks,
		p?.exam,
		p?.elements?.map { Triple(it.id, it.shortName, it.replaced) },
		p?.foreColor,
		p?.backColor,
	).hashCode()
}

internal fun computeChangedEventKeys(
	previousEvents: List<WeekViewEvent<Period>>,
	newEvents: List<WeekViewEvent<Period>>,
): Set<String> {
	val prevMap = previousEvents.associateBy(::weekViewEventStableKey)
	return buildSet {
		newEvents.forEach { newEv ->
			val key = weekViewEventStableKey(newEv)
			val prevEv = prevMap[key]
			if (prevEv == null || weekViewEventContentFingerprint(prevEv) != weekViewEventContentFingerprint(newEv)) {
				add(key)
			}
		}
	}
}
