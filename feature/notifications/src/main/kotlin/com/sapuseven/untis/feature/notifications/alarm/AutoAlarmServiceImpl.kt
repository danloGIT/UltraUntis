package com.sapuseven.untis.feature.notifications.alarm

import android.util.Log
import com.sapuseven.untis.core.datastore.UserSettingsDataSource
import com.sapuseven.untis.core.domain.cache.FromCache
import com.sapuseven.untis.core.domain.repository.TimetableRepository
import com.sapuseven.untis.core.domain.repository.UserRepository
import com.sapuseven.untis.core.domain.service.AutoAlarmService
import com.sapuseven.untis.core.domain.service.ScheduledAlarmInfo
import com.sapuseven.untis.core.domain.timetable.isCancelled
import com.sapuseven.untis.core.domain.timetable.rooms
import com.sapuseven.untis.core.domain.timetable.subjects
import com.sapuseven.untis.core.domain.timetable.toShortString
import com.sapuseven.untis.core.model.timetable.ElementKey
import com.sapuseven.untis.core.model.timetable.ElementType
import com.sapuseven.untis.core.model.user.User
import com.sapuseven.untis.feature.notifications.events.EventNotificationRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toJavaLocalDate
import kotlinx.datetime.toJavaLocalDateTime
import kotlinx.datetime.toLocalDateTime
import kotlinx.datetime.todayIn
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AutoAlarmServiceImpl @Inject constructor(
	private val userSettingsDataSource: UserSettingsDataSource,
	private val userRepository: UserRepository,
	private val timetableRepository: TimetableRepository,
	private val autoAlarmRepository: AutoAlarmRepository,
	private val eventNotificationRepository: EventNotificationRepository,
	private val clock: Clock = Clock.System,
	private val zone: TimeZone = TimeZone.currentSystemDefault(),
) : AutoAlarmService {
	companion object {
		private const val LOG_TAG = "AutoAlarmService"
	}

	override suspend fun syncAlarmForUser(user: User): ScheduledAlarmInfo? {
		val settings = userSettingsDataSource.getSettings(user.id).first()
		val isActiveUser = userRepository.observeActiveUser().firstOrNull()?.id == user.id

		if (!settings.autoAlarmEnable) {
			autoAlarmRepository.cancelAlarm(user.id)
			eventNotificationRepository.cancelNextAlarmNotification(user.id)
			if (isActiveUser && settings.hasAutoAlarmScheduledEpochMillis()) {
				userSettingsDataSource.updateSettings {
					clearAutoAlarmScheduledEpochMillis()
					clearAutoAlarmScheduledSummary()
				}
			}
			return null
		}

		val targetKey = resolveTargetElement(user, settings) ?: run {
			autoAlarmRepository.cancelAlarm(user.id)
			eventNotificationRepository.cancelNextAlarmNotification(user.id)
			return null
		}

		val now = clock.now()
		val today = clock.todayIn(zone)
		val endDate = today.plus(7, DateTimeUnit.DAY)
		val params = TimetableRepository.TimetableParams(
			elementId = targetKey.id,
			elementType = targetKey.type,
			startDate = today,
			endDate = endDate,
		)

		val timetable = runCatching {
			timetableRepository.getTimetable(user, params, FromCache.CACHED_THEN_LOAD).firstOrNull()
		}.getOrNull() ?: runCatching {
			timetableRepository.getTimetable(user, params, FromCache.ONLY).firstOrNull()
		}.getOrNull() ?: run {
			Log.d(LOG_TAG, "No timetable available to schedule alarm for user#${user.id}")
			return null
		}

		val leadMinutes = settings.autoAlarmMinutesBefore.coerceIn(5, 240)
		val skipCancelled = settings.autoAlarmSkipCancelled

		val nextFirstPeriod = timetable.periods
			.filter { !skipCancelled || !it.isCancelled() }
			.groupBy { it.startDateTime.date }
			.toSortedMap()
			.values
			.mapNotNull { dayPeriods -> dayPeriods.minByOrNull { it.startDateTime } }
			.firstOrNull { period ->
				val candidateTrigger = period.startDateTime.toInstant(zone).minus(leadMinutes, DateTimeUnit.MINUTE)
				candidateTrigger > now
			}

		if (nextFirstPeriod == null) {
			autoAlarmRepository.cancelAlarm(user.id)
			eventNotificationRepository.cancelNextAlarmNotification(user.id)
			if (isActiveUser) {
				userSettingsDataSource.updateSettings {
					clearAutoAlarmScheduledEpochMillis()
					clearAutoAlarmScheduledSummary()
				}
			}
			return null
		}

		val alarmInstant = nextFirstPeriod.startDateTime
			.toInstant(zone)
			.minus(leadMinutes, DateTimeUnit.MINUTE)
		val alarmLocal = alarmInstant.toLocalDateTime(zone)

		val timeFormatter = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
		val alarmTimeText = alarmLocal.toJavaLocalDateTime().format(timeFormatter)
		val lessonStartText = nextFirstPeriod.startDateTime.toJavaLocalDateTime().format(timeFormatter)
		val dayShort = alarmLocal.date.toJavaLocalDate()
			.dayOfWeek
			.getDisplayName(TextStyle.SHORT, Locale.getDefault())

		val subjectText = nextFirstPeriod.subjects.toShortString().ifBlank { "First lesson" }
		val roomText = nextFirstPeriod.rooms.toShortString()
		val summaryText = "$dayShort, $alarmTimeText · $subjectText ($lessonStartText)"

		autoAlarmRepository.scheduleAlarm(
			userId = user.id,
			triggerEpochMillis = alarmInstant.toEpochMilliseconds(),
			subject = subjectText,
			room = roomText,
			lessonStartText = lessonStartText,
		)

		if (isActiveUser) {
			userSettingsDataSource.updateSettings {
				autoAlarmScheduledEpochMillis = alarmInstant.toEpochMilliseconds()
				autoAlarmScheduledSummary = summaryText
			}
		}

		val info = ScheduledAlarmInfo(
			triggerEpochMillis = alarmInstant.toEpochMilliseconds(),
			hour = alarmLocal.hour,
			minute = alarmLocal.minute,
			dayLabel = dayShort,
			lessonSummary = if (roomText.isBlank()) "$subjectText ($lessonStartText)" else "$subjectText · $roomText ($lessonStartText)",
			formattedTime = summaryText,
		)
		if (settings.autoAlarmNextNotificationEnable) {
			eventNotificationRepository.showOrUpdateNextAlarmNotification(user.id, info)
		} else {
			eventNotificationRepository.cancelNextAlarmNotification(user.id)
		}
		return info
	}

	override suspend fun cancelAlarmForUser(userId: Long) {
		autoAlarmRepository.cancelAlarm(userId)
		eventNotificationRepository.cancelNextAlarmNotification(userId)
		val isActiveUser = userRepository.observeActiveUser().firstOrNull()?.id == userId
		if (isActiveUser) {
			userSettingsDataSource.updateSettings {
				clearAutoAlarmScheduledEpochMillis()
				clearAutoAlarmScheduledSummary()
			}
		}
	}

	override fun openSystemClockWithAlarm(info: ScheduledAlarmInfo): Boolean =
		autoAlarmRepository.openSystemClockWithAlarm(info)

	private fun resolveTargetElement(
		user: User,
		settings: com.sapuseven.untis.core.datastore.model.UserSettings,
	): ElementKey? {
		if (settings.hasTimetablePersonalTimetable()) {
			val pt = settings.timetablePersonalTimetable
			val ptType = ElementType.entries.getOrNull(pt.elementType)
			if (ptType != null && pt.elementId > 0L) {
				return ElementKey(pt.elementId, ptType)
			}
		}
		return user.element?.let { ElementKey(it.id, it.type) }
	}
}
