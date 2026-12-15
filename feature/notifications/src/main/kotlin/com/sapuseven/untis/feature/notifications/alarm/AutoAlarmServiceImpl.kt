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
import com.sapuseven.untis.core.domain.util.runSuspendCatching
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
import java.time.DayOfWeek
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Calendar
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
		private const val DEFAULT_CHECK_INTERVAL_HOURS = 2
	}

	override suspend fun syncAlarmForUser(
		user: User,
		forceSystemClockSync: Boolean,
	): List<ScheduledAlarmInfo> {
		val settings = userSettingsDataSource.getSettings(user.id).first()
		val isActiveUser = userRepository.observeActiveUser().firstOrNull()?.id == user.id

		if (!settings.autoAlarmEnable) {
			autoAlarmRepository.clearSyncedState(user.id)
			eventNotificationRepository.cancelNextAlarmNotification(user.id)
			if (isActiveUser && settings.hasAutoAlarmScheduledEpochMillis()) {
				userSettingsDataSource.updateSettings {
					clearAutoAlarmScheduledEpochMillis()
					clearAutoAlarmScheduledSummary()
				}
			}
			syncPeriodicWorkAcrossUsers()
			return emptyList()
		}

		val intervalHours = (
			if (settings.hasAutoAlarmCheckIntervalHours()) settings.autoAlarmCheckIntervalHours
			else DEFAULT_CHECK_INTERVAL_HOURS
			).coerceIn(1, 12)
		autoAlarmRepository.schedulePeriodicSync(intervalHours)

		val targetKey = resolveTargetElement(user, settings) ?: run {
			autoAlarmRepository.clearSyncedState(user.id)
			eventNotificationRepository.cancelNextAlarmNotification(user.id)
			return emptyList()
		}

		val now = clock.now()
		val today = clock.todayIn(zone)
		val endDate = today.plus(6, DateTimeUnit.DAY)
		val params = TimetableRepository.TimetableParams(
			elementId = targetKey.id,
			elementType = targetKey.type,
			startDate = today,
			endDate = endDate,
		)

		val timetable = runSuspendCatching {
			timetableRepository.getTimetable(user, params, FromCache.NEVER).firstOrNull()
		}.getOrNull() ?: runSuspendCatching {
			timetableRepository.getTimetable(user, params, FromCache.ONLY).firstOrNull()
		}.getOrNull() ?: run {
			Log.d(LOG_TAG, "No timetable available to schedule alarms for user#${user.id}")
			return emptyList()
		}

		val leadMinutes = settings.autoAlarmMinutesBefore.coerceIn(5, 240)
		val skipCancelled = settings.autoAlarmSkipCancelled
		val hiddenPeriodIds = settings.hiddenPeriodIdsList.toSet()
		val locallyCancelledIds = settings.locallyCancelledPeriodIdsList.toSet()
		val timeFormatter = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
		val seenDays = HashSet<Int>()

		val weeklyAlarms = timetable.periods
			.asSequence()
			.filterNot { it.id in hiddenPeriodIds }
			.filter { !skipCancelled || (!it.isCancelled() && it.id !in locallyCancelledIds) }
			.groupBy { it.startDateTime.date }
			.toSortedMap()
			.values
			.mapNotNull { dayPeriods ->
				val firstPeriod = dayPeriods.minByOrNull { it.startDateTime } ?: return@mapNotNull null
				val alarmInstant = firstPeriod.startDateTime
					.toInstant(zone)
					.minus(leadMinutes, DateTimeUnit.MINUTE)
				val alarmLocal = alarmInstant.toLocalDateTime(zone)
				val calendarDay = alarmLocal.date.toJavaLocalDate().dayOfWeek.toCalendarDayOfWeek()
				if (!seenDays.add(calendarDay)) return@mapNotNull null

				val lessonStartText = firstPeriod.startDateTime.toJavaLocalDateTime().format(timeFormatter)
				val dayShort = alarmLocal.date.toJavaLocalDate()
					.dayOfWeek
					.getDisplayName(TextStyle.SHORT, Locale.getDefault())
				val subjectText = firstPeriod.subjects.toShortString().ifBlank { "First lesson" }
				val roomText = firstPeriod.rooms.toShortString()

				ScheduledAlarmInfo(
					triggerEpochMillis = alarmInstant.toEpochMilliseconds(),
					calendarDayOfWeek = calendarDay,
					hour = alarmLocal.hour,
					minute = alarmLocal.minute,
					dayLabel = dayShort,
					lessonSummary = if (roomText.isBlank()) "$subjectText ($lessonStartText)" else "$subjectText · $roomText ($lessonStartText)",
					formattedTime = "$dayShort %02d:%02d".format(alarmLocal.hour, alarmLocal.minute),
				)
			}
			.toList()

		if (weeklyAlarms.isEmpty()) {
			autoAlarmRepository.clearSyncedState(user.id)
			eventNotificationRepository.cancelNextAlarmNotification(user.id)
			if (isActiveUser) {
				userSettingsDataSource.updateSettings {
					clearAutoAlarmScheduledEpochMillis()
					clearAutoAlarmScheduledSummary()
				}
			}
			return emptyList()
		}

		autoAlarmRepository.syncSystemClockAlarms(user.id, weeklyAlarms, force = forceSystemClockSync)

		val nowMillis = now.toEpochMilliseconds()
		val nextUpcoming = weeklyAlarms.firstOrNull { it.triggerEpochMillis > nowMillis } ?: weeklyAlarms.first()
		val weeklySummaryText = weeklyAlarms.joinToString(" · ") { it.formattedTime }

		if (isActiveUser) {
			userSettingsDataSource.updateSettings {
				autoAlarmScheduledEpochMillis = nextUpcoming.triggerEpochMillis
				autoAlarmScheduledSummary = weeklySummaryText
			}
		}

		if (settings.autoAlarmNextNotificationEnable) {
			eventNotificationRepository.showOrUpdateNextAlarmNotification(user.id, nextUpcoming)
		} else {
			eventNotificationRepository.cancelNextAlarmNotification(user.id)
		}

		return weeklyAlarms
	}

	override suspend fun cancelAlarmForUser(userId: Long) {
		autoAlarmRepository.clearSyncedState(userId)
		eventNotificationRepository.cancelNextAlarmNotification(userId)
		val isActiveUser = userRepository.observeActiveUser().firstOrNull()?.id == userId
		if (isActiveUser) {
			userSettingsDataSource.updateSettings {
				clearAutoAlarmScheduledEpochMillis()
				clearAutoAlarmScheduledSummary()
			}
		}
		syncPeriodicWorkAcrossUsers()
	}

	override suspend fun updateCheckIntervalHours(intervalHours: Int) {
		val clamped = intervalHours.coerceIn(1, 12)
		userSettingsDataSource.updateSettings {
			autoAlarmCheckIntervalHours = clamped
		}
		val user = userRepository.observeActiveUser().firstOrNull()
		val isEnabledForActive = user != null && userSettingsDataSource.getSettings(user.id).first().autoAlarmEnable
		if (isEnabledForActive) {
			autoAlarmRepository.schedulePeriodicSync(clamped)
		} else {
			syncPeriodicWorkAcrossUsers()
		}
	}

	override suspend fun ensurePeriodicSyncScheduled() {
		syncPeriodicWorkAcrossUsers()
	}

	private suspend fun syncPeriodicWorkAcrossUsers() {
		val users = runSuspendCatching { userRepository.observeAllUsers().first() }.getOrDefault(emptyList())
		val activeUserId = runSuspendCatching { userRepository.observeActiveUser().firstOrNull()?.id }.getOrNull()
		var resolvedInterval: Int? = null
		for (user in users) {
			val userSettings = runSuspendCatching { userSettingsDataSource.getSettings(user.id).first() }.getOrNull()
				?: continue
			if (userSettings.autoAlarmEnable) {
				val interval = (
					if (userSettings.hasAutoAlarmCheckIntervalHours()) userSettings.autoAlarmCheckIntervalHours
					else DEFAULT_CHECK_INTERVAL_HOURS
					).coerceIn(1, 12)
				if (user.id == activeUserId || resolvedInterval == null) {
					resolvedInterval = interval
				}
			}
		}
		if (resolvedInterval != null) {
			autoAlarmRepository.schedulePeriodicSync(resolvedInterval)
		} else {
			autoAlarmRepository.cancelPeriodicSync()
		}
	}

	private fun DayOfWeek.toCalendarDayOfWeek(): Int = when (this) {
		DayOfWeek.MONDAY -> Calendar.MONDAY
		DayOfWeek.TUESDAY -> Calendar.TUESDAY
		DayOfWeek.WEDNESDAY -> Calendar.WEDNESDAY
		DayOfWeek.THURSDAY -> Calendar.THURSDAY
		DayOfWeek.FRIDAY -> Calendar.FRIDAY
		DayOfWeek.SATURDAY -> Calendar.SATURDAY
		DayOfWeek.SUNDAY -> Calendar.SUNDAY
	}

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
