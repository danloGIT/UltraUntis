package com.sapuseven.untis.core.data.repository

import com.sapuseven.untis.core.api.mobile.client.jsonrpc.TimetableJsonrpcApi
import com.sapuseven.untis.core.api.mobile.model.response.PeriodDataResult
import com.sapuseven.untis.core.api.mobile.model.response.TimetableResult
import com.sapuseven.untis.core.api.mobile.model.untis.MasterData
import com.sapuseven.untis.core.data.cache.DiskCache
import com.sapuseven.untis.core.data.mapper.toData
import com.sapuseven.untis.core.data.mapper.toDomain
import com.sapuseven.untis.core.database.dao.UserDao
import com.sapuseven.untis.core.domain.cache.FromCache
import com.sapuseven.untis.core.domain.repository.ElementRepository
import com.sapuseven.untis.core.domain.repository.TimetableRepository
import com.sapuseven.untis.core.domain.util.runSuspendCatching
import com.sapuseven.untis.core.model.absences.Absence
import com.sapuseven.untis.core.model.timetable.Element
import com.sapuseven.untis.core.model.timetable.ElementKey
import com.sapuseven.untis.core.model.timetable.Period
import com.sapuseven.untis.core.model.timetable.PeriodDetails
import com.sapuseven.untis.core.model.timetable.Timetable
import com.sapuseven.untis.core.model.user.User
import crocodile8.universal_cache.CachedSource
import crocodile8.universal_cache.time.TimeProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.last
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalTime
import kotlinx.serialization.serializer
import java.io.File
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton

@Singleton
class UntisTimetableRepository @Inject constructor(
	@Named("cacheDir") private val cacheDir: File,
	private val api: TimetableJsonrpcApi,
	private val timeProvider: TimeProvider,
	private val userDao: UserDao,
	private val elementRepository: ElementRepository,
) : TimetableRepository {
	private val timetableDiskCache by lazy {
		DiskCache<TimetableRepository.TimetableParams, TimetableResult>(
			cacheDir = File(cacheDir, "timetable"),
			valueSerializer = serializer(),
		)
	}

	private val periodDataDiskCache by lazy {
		DiskCache<Set<Period>, PeriodDataResult>(
			cacheDir = File(cacheDir, "periodData"),
			valueSerializer = serializer(),
		)
	}

	private val masterDataLock = Mutex()
	private val elementsByUser = ConcurrentHashMap<Long, Map<ElementKey, Element>>()
	private val masterDataTimestampByUser = ConcurrentHashMap<Long, Long>()

	private suspend fun getMasterDataTimestamp(userId: Long): Long {
		masterDataTimestampByUser[userId]?.let { return it }
		val ts = runSuspendCatching { userDao.getById(userId)?.masterDataTimestamp ?: 0L }.getOrDefault(0L)
		masterDataTimestampByUser[userId] = ts
		return ts
	}

	private suspend fun getCachedElementsMap(userId: Long): Map<ElementKey, Element> {
		elementsByUser[userId]?.let { return it }
		val loaded = elementRepository.getAllElements().associateBy { ElementKey(it.id, it.type) }
		if (loaded.isNotEmpty()) {
			elementsByUser[userId] = loaded
		}
		return loaded
	}

	private fun MasterData.hasUpdatesComparedTo(previousTimestamp: Long): Boolean {
		val hasEntities = klassen.isNotEmpty() ||
			rooms.isNotEmpty() ||
			subjects.isNotEmpty() ||
			teachers.isNotEmpty() ||
			!holidays.isNullOrEmpty() ||
			!schoolyears.isNullOrEmpty()
		return hasEntities && (timeStamp == 0L || timeStamp > previousTimestamp)
	}

	override fun getTimetable(
		user: User,
		params: TimetableRepository.TimetableParams,
		fromCache: FromCache,
		maxAge: Long?,
	): Flow<Timetable> {
		return CachedSource<TimetableRepository.TimetableParams, TimetableResult>(
			source = { reqParams ->
				val knownTs = getMasterDataTimestamp(user.id)
				api.getTimetable(
					id = reqParams.elementId,
					type = reqParams.elementType.toData(),
					startDate = reqParams.startDate,
					endDate = reqParams.endDate,
					masterDataTimestamp = knownTs,
					apiUrl = user.school.api.jsonRpc,
					user = user.credentials?.user,
					key = user.credentials?.key
				)
			},
			cache = timetableDiskCache,
			timeProvider = timeProvider
		).getRaw(
			params = params,
			fromCache = fromCache.toData(),
			maxAge = maxAge,
			additionalKey = user.id
		).map { result ->
			if (!result.fromCache) {
				val md = result.value.masterData
				val prevTs = getMasterDataTimestamp(user.id)
				if (md.hasUpdatesComparedTo(prevTs)) {
					masterDataLock.withLock {
						val latestTs = getMasterDataTimestamp(user.id)
						if (md.hasUpdatesComparedTo(latestTs)) {
							userDao.upsertMasterData(user.id, md)
							if (md.timeStamp > 0L) {
								masterDataTimestampByUser[user.id] = md.timeStamp
							}
							elementsByUser[user.id] =
								elementRepository.getAllElements().associateBy { ElementKey(it.id, it.type) }
						}
					}
				}
			}
			val allElements = getCachedElementsMap(user.id)
			result.value.timetable.toDomain(allElements).copy(
				timestamp = result.originTimeStamp?.let(Instant::fromEpochMilliseconds) ?: Clock.System.now(),
				fromCache = result.fromCache,
			)
		}.flowOn(Dispatchers.IO)
	}

	override suspend fun getPeriodData(user: User, periods: Set<Period>): Result<Map<Long, PeriodDetails>> {
		return runCatching {
			CachedSource<Set<Period>, PeriodDataResult>(
				source = { params ->
					api.getPeriodData(
						periodIds = params.map { it.id }.toSet(),
						apiUrl = user.school.api.jsonRpc,
						user = user.credentials?.user,
						key = user.credentials?.key
					)
				},
				cache = periodDataDiskCache,
				timeProvider = timeProvider
			)
				.get(periods, FromCache.IF_FAILED.toData(), additionalKey = user.id)
				.map { result ->
					val allElements = getCachedElementsMap(user.id)
					val students = user.element?.let { mapOf(it.id to it) } ?: emptyMap()
					result.dataByTTId.mapValues { it.value.toDomain(allElements, students) }
				}
				.flowOn(Dispatchers.IO)
				.last()
		}
	}

	override suspend fun postLessonTopic(user: User, periodId: Long, lessonTopic: String): Result<Boolean> {
		return runCatching {
			api.postLessonTopic(
				periodId = periodId,
				lessonTopic = lessonTopic,
				apiUrl = user.school.api.jsonRpc,
				user = user.credentials?.user,
				key = user.credentials?.key
			)
		}
	}

	override suspend fun postAbsence(
		user: User,
		periodId: Long,
		studentId: Long,
		startTime: LocalTime,
		endTime: LocalTime
	): Result<List<Absence>> {
		val allElements = getCachedElementsMap(user.id)
		val students = user.element?.let { mapOf(it.id to it) } ?: emptyMap()
		return runCatching {
			api.postAbsence(
				periodId = periodId,
				studentId = studentId,
				startTime = startTime,
				endTime = endTime,
				apiUrl = user.school.api.jsonRpc,
				user = user.credentials?.user,
				key = user.credentials?.key
			).map { it.toDomain(allElements, students) }
		}
	}

	override suspend fun deleteAbsence(user: User, absenceId: Long): Result<Boolean> {
		return runCatching {
			api.deleteAbsence(
				absenceId = absenceId,
				apiUrl = user.school.api.jsonRpc,
				user = user.credentials?.user,
				key = user.credentials?.key
			)
		}
	}

	override suspend fun postAbsencesChecked(user: User, periodIds: Set<Long>): Result<Unit> {
		return runCatching {
			api.postAbsencesChecked(
				periodIds = periodIds,
				apiUrl = user.school.api.jsonRpc,
				user = user.credentials?.user,
				key = user.credentials?.key
			)
		}
	}
}
