package com.sapuseven.untis.core.data.edupage

import com.sapuseven.untis.core.data.cache.DiskCache
import com.sapuseven.untis.core.domain.cache.FromCache
import com.sapuseven.untis.core.domain.repository.ElementRepository
import com.sapuseven.untis.core.domain.repository.TimetableRepository
import com.sapuseven.untis.core.model.absences.Absence
import com.sapuseven.untis.core.model.timetable.Element
import com.sapuseven.untis.core.model.timetable.ElementType
import com.sapuseven.untis.core.model.timetable.Period
import com.sapuseven.untis.core.model.timetable.PeriodDetails
import com.sapuseven.untis.core.model.timetable.Timetable
import com.sapuseven.untis.core.model.user.User
import crocodile8.universal_cache.CachedSource
import crocodile8.universal_cache.time.TimeProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalTime
import kotlinx.serialization.Serializable
import kotlinx.serialization.serializer
import java.io.File
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

@Singleton
class EdupageTimetableRepository @Inject constructor(
	@Named("cacheDir") private val cacheDir: File,
	private val edupageClient: EdupageClient,
	private val timeProvider: TimeProvider,
	private val elementRepository: ElementRepository,
) : TimetableRepository {
	@Serializable
	private data class CachedPeriods(
		val periods: List<Period> = emptyList(),
	)

	private val timetableDiskCache by lazy {
		DiskCache<TimetableRepository.TimetableParams, CachedPeriods>(
			cacheDir = File(cacheDir, "edupage_timetable"),
			valueSerializer = serializer(),
		)
	}

	override fun getTimetable(
		user: User,
		params: TimetableRepository.TimetableParams,
		fromCache: FromCache,
		maxAge: Long?,
	): Flow<Timetable> {
		val cacheStrategy = when (fromCache) {
			FromCache.NEVER -> crocodile8.universal_cache.FromCache.NEVER
			FromCache.ONLY -> crocodile8.universal_cache.FromCache.ONLY
			FromCache.IF_HAVE -> crocodile8.universal_cache.FromCache.IF_HAVE
			FromCache.IF_FAILED -> crocodile8.universal_cache.FromCache.IF_FAILED
			FromCache.CACHED_THEN_LOAD -> crocodile8.universal_cache.FromCache.CACHED_THEN_LOAD
		}

		return CachedSource<TimetableRepository.TimetableParams, CachedPeriods>(
			source = { req ->
				val allElements = elementRepository.getAllElements().associateBy { it.id to it.type }
				val periods = edupageClient.fetchTimetable(
					user = user,
					elementType = req.elementType,
					elementId = req.elementId,
					startDate = req.startDate,
					endDate = req.endDate,
					allElementsByKey = allElements,
				)
				CachedPeriods(periods)
			},
			cache = timetableDiskCache,
			timeProvider = timeProvider,
		).getRaw(
			params = params,
			fromCache = cacheStrategy,
			maxAge = maxAge,
			additionalKey = user.id,
		).map { raw ->
			Timetable(
				startDate = params.startDate,
				endDate = params.endDate,
				timestamp = raw.originTimeStamp?.let(Instant::fromEpochMilliseconds) ?: Clock.System.now(),
				periods = raw.value.periods,
				fromCache = raw.fromCache,
			)
		}.flowOn(Dispatchers.IO)
	}

	override suspend fun getPeriodData(user: User, periods: Set<Period>): Result<Map<Long, PeriodDetails>> =
		Result.success(periods.associate { it.id to PeriodDetails(absenceChecked = false) })

	override suspend fun postLessonTopic(user: User, periodId: Long, lessonTopic: String): Result<Boolean> =
		Result.failure(UnsupportedOperationException("Lesson topic editing is not available via EduPage API"))

	override suspend fun postAbsence(
		user: User,
		periodId: Long,
		studentId: Long,
		startTime: LocalTime,
		endTime: LocalTime,
	): Result<List<Absence>> =
		Result.failure(UnsupportedOperationException("Absence creation is not supported via EduPage student API"))

	override suspend fun deleteAbsence(user: User, absenceId: Long): Result<Boolean> =
		Result.failure(UnsupportedOperationException("Absence deletion is not supported via EduPage student API"))

	override suspend fun postAbsencesChecked(user: User, periodIds: Set<Long>): Result<Unit> =
		Result.failure(UnsupportedOperationException("Absence verification is not supported via EduPage student API"))
}
