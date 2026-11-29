package com.sapuseven.untis.feature.notifications.events

import com.sapuseven.untis.core.datastore.UserSettingsDataSource
import com.sapuseven.untis.core.domain.cache.FromCache
import com.sapuseven.untis.core.domain.infocenter.GetExamsUseCase
import com.sapuseven.untis.core.domain.repository.TimetableRepository
import com.sapuseven.untis.core.domain.repository.UserRepository
import com.sapuseven.untis.core.domain.service.EventNotificationService
import com.sapuseven.untis.core.domain.timetable.isCancelled
import com.sapuseven.untis.core.domain.timetable.isIrregular
import com.sapuseven.untis.core.domain.timetable.rooms
import com.sapuseven.untis.core.domain.timetable.subjects
import com.sapuseven.untis.core.domain.timetable.toShortString
import com.sapuseven.untis.core.model.timetable.ElementKey
import com.sapuseven.untis.core.model.timetable.ElementType
import com.sapuseven.untis.core.model.user.User
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.plus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toJavaLocalDate
import kotlinx.datetime.toJavaLocalDateTime
import kotlinx.datetime.todayIn
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EventNotificationServiceImpl @Inject constructor(
	private val userRepository: UserRepository,
	private val userSettingsDataSource: UserSettingsDataSource,
	private val getExams: GetExamsUseCase,
	private val timetableRepository: TimetableRepository,
	private val eventNotificationRepository: EventNotificationRepository,
	private val clock: Clock = Clock.System,
	private val zone: TimeZone = TimeZone.currentSystemDefault(),
) : EventNotificationService {

	override suspend fun syncAllUsers() {
		userRepository.observeAllUsers().first().forEach { user ->
			syncEventNotificationsForUser(user)
		}
	}

	override suspend fun syncEventNotificationsForUser(user: User): Int {
		val settings = userSettingsDataSource.getSettings(user.id).first()
		eventNotificationRepository.cancelExamReminders(user.id)

		val wantsExams = settings.examNotificationsEnable
		val wantsCancelled = settings.cancelledNotificationsEnable
		val wantsIrregular = settings.irregularNotificationsEnable

		if (!wantsCancelled && !wantsIrregular) {
			eventNotificationRepository.cancelAlertNotifications(user.id)
		}

		if (!wantsExams && !wantsCancelled && !wantsIrregular) {
			return 0
		}

		val today = clock.todayIn(zone)
		val now = clock.now()
		val dateFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
		val timeFormatter = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)
		var activeCount = 0

		if (wantsExams) {
			val reminderHour = (if (settings.hasExamNotificationsHour()) settings.examNotificationsHour else 17).coerceIn(7, 21)
			val daysBefore = (if (settings.hasExamNotificationsDaysBefore()) settings.examNotificationsDaysBefore else 1).coerceIn(0, 7)

			val exams = runCatching { getExams(user).first().getOrNull() }.getOrNull().orEmpty()
				.filter { it.startDateTime.date >= today }

			exams.groupBy { it.startDateTime.date }
				.toSortedMap()
				.forEach { (examDate, dayExams) ->
					val dateLabel = examDate.toJavaLocalDate().format(dateFormatter)
					val lines = dayExams.sortedBy { it.startDateTime }.mapTo(ArrayList(dayExams.size)) { exam ->
						val time = exam.startDateTime.toJavaLocalDateTime().format(timeFormatter)
						val examName = exam.name.orEmpty()
						val subj = exam.subject?.shortName?.takeIf { it.isNotBlank() } ?: examName
						if (subj != examName && examName.isNotBlank()) "$time · $subj ($examName)" else "$time · $subj"
					}
					val reminderDate = examDate.minus(daysBefore, DateTimeUnit.DAY)
					val triggerTime = LocalDateTime(
						reminderDate.year,
						reminderDate.monthNumber,
						reminderDate.dayOfMonth,
						reminderHour,
						0,
					).toInstant(zone)

					if (triggerTime > now) {
						eventNotificationRepository.scheduleExamReminder(
							userId = user.id,
							triggerTime = triggerTime,
							examDate = examDate,
							dateLabel = dateLabel,
							itemCount = dayExams.size,
							lines = lines,
						)
						activeCount++
					} else if (reminderDate <= today) {
						val fingerprint = "${today}_${dayExams.map { it.id }.sorted().joinToString(",")}"
						eventNotificationRepository.showExamReminderOnce(
							userId = user.id,
							examDate = examDate,
							dateLabel = dateLabel,
							itemCount = dayExams.size,
							lines = lines,
							fingerprint = fingerprint,
						)
						activeCount++
					}
				}
		}

		if (wantsCancelled || wantsIrregular) {
			val targetKey = resolveTargetElement(user, settings)
			if (targetKey != null) {
				val tomorrow = today.plus(1, DateTimeUnit.DAY)
				val params = TimetableRepository.TimetableParams(
					elementId = targetKey.id,
					elementType = targetKey.type,
					startDate = today,
					endDate = tomorrow,
				)
				val timetable = runCatching {
					timetableRepository.getTimetable(user, params, FromCache.CACHED_THEN_LOAD).firstOrNull()
				}.getOrNull() ?: runCatching {
					timetableRepository.getTimetable(user, params, FromCache.ONLY).firstOrNull()
				}.getOrNull()

				if (timetable != null) {
					val futureOrToday = timetable.periods
						.filter { it.endDateTime.toInstant(zone) > now }
						.sortedBy { it.startDateTime }

					if (wantsCancelled) {
						futureOrToday
							.filter { it.isCancelled() }
							.groupBy { it.startDateTime.date }
							.forEach { (date, periods) ->
								val dateLabel = date.toJavaLocalDate().format(dateFormatter)
								val lines = periods.map { p ->
									val time = p.startDateTime.toJavaLocalDateTime().format(timeFormatter)
									val subj = p.subjects.toShortString().ifBlank { "?" }
									"$time · $subj"
								}
								val fingerprint = periods.map { it.id }.sorted().joinToString(",")
								eventNotificationRepository.showCancelledAlertOnce(
									userId = user.id,
									date = date,
									dateLabel = dateLabel,
									lines = lines,
									fingerprint = fingerprint,
								)
								activeCount += lines.size
							}
					}

					if (wantsIrregular) {
						futureOrToday
							.filter { !it.isCancelled() && it.isIrregular() }
							.groupBy { it.startDateTime.date }
							.forEach { (date, periods) ->
								val dateLabel = date.toJavaLocalDate().format(dateFormatter)
								val lines = periods.map { p ->
									val time = p.startDateTime.toJavaLocalDateTime().format(timeFormatter)
									val subj = p.subjects.toShortString().ifBlank { "?" }
									val room = p.rooms.toShortString()
									if (room.isNotBlank()) "$time · $subj ($room)" else "$time · $subj"
								}
								val fingerprint = periods.map { it.id }.sorted().joinToString(",")
								eventNotificationRepository.showIrregularAlertOnce(
									userId = user.id,
									date = date,
									dateLabel = dateLabel,
									lines = lines,
									fingerprint = fingerprint,
								)
								activeCount += lines.size
							}
					}
				}
			}
		}

		return activeCount
	}

	override suspend fun cancelEventNotificationsForUser(userId: Long) {
		eventNotificationRepository.cancelAllForUser(userId)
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
