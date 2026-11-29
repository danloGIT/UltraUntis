package com.sapuseven.untis.feature.notifications.homework

import com.sapuseven.untis.core.datastore.UserSettingsDataSource
import com.sapuseven.untis.core.domain.infocenter.GetHomeworkUseCase
import com.sapuseven.untis.core.domain.repository.UserRepository
import com.sapuseven.untis.core.domain.service.HomeworkNotificationService
import com.sapuseven.untis.core.model.user.User
import kotlinx.coroutines.flow.first
import kotlinx.datetime.Clock
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toInstant
import kotlinx.datetime.toJavaLocalDate
import kotlinx.datetime.todayIn
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HomeworkNotificationServiceImpl @Inject constructor(
	private val userRepository: UserRepository,
	private val userSettingsDataSource: UserSettingsDataSource,
	private val getHomework: GetHomeworkUseCase,
	private val homeworkNotificationRepository: HomeworkNotificationRepository,
	private val clock: Clock = Clock.System,
	private val zone: TimeZone = TimeZone.currentSystemDefault(),
) : HomeworkNotificationService {

	override suspend fun syncAllUsers() {
		userRepository.observeAllUsers().first().forEach { user ->
			syncHomeworkRemindersForUser(user)
		}
	}

	override suspend fun syncHomeworkRemindersForUser(user: User): Int {
		val settings = userSettingsDataSource.getSettings(user.id).first()
		homeworkNotificationRepository.cancelReminders(user.id)

		if (!settings.homeworkNotificationsEnable) {
			return 0
		}

		val today = clock.todayIn(zone)
		val now = clock.now()
		val reminderHour = (if (settings.hasHomeworkNotificationsHour()) settings.homeworkNotificationsHour else 17)
			.coerceIn(7, 21)
		val daysBefore = (if (settings.hasHomeworkNotificationsDaysBefore()) settings.homeworkNotificationsDaysBefore else 1)
			.coerceIn(0, 7)

		val hwResult = runCatching { getHomework(user).first() }.getOrNull()
		val pendingHomework = hwResult?.getOrNull()
			?.filter { !it.completed && it.endDate >= today }
			.orEmpty()

		if (pendingHomework.isEmpty()) {
			return 0
		}

		val dateFormatter = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)
		var scheduledGroups = 0

		pendingHomework
			.groupBy { it.endDate }
			.toSortedMap()
			.forEach { (dueDate, items) ->
				val dueLabel = dueDate.toJavaLocalDate().format(dateFormatter)
				val lines = items.mapTo(ArrayList(items.size)) { hw ->
					val subject = hw.subject?.shortName?.takeIf { it.isNotBlank() } ?: hw.subject?.longName
					val snippet = hw.text.replace('\n', ' ').trim()
					if (!subject.isNullOrBlank()) "$subject: $snippet" else snippet
				}
				val reminderDate = dueDate.minus(daysBefore, DateTimeUnit.DAY)
				val triggerTime = LocalDateTime(reminderDate.year, reminderDate.monthNumber, reminderDate.dayOfMonth, reminderHour, 0)
					.toInstant(zone)

				if (triggerTime > now) {
					homeworkNotificationRepository.scheduleReminder(
						userId = user.id,
						triggerTime = triggerTime,
						dueDate = dueDate,
						dueDateLabel = dueLabel,
						itemCount = items.size,
						lines = lines,
					)
					scheduledGroups++
				} else if (reminderDate <= today) {
					val fingerprint = "${today}_${items.map { it.id }.sorted().joinToString(",")}"
					homeworkNotificationRepository.showReminderOnce(
						userId = user.id,
						dueDate = dueDate,
						dueDateLabel = dueLabel,
						itemCount = items.size,
						lines = lines,
						fingerprint = fingerprint,
					)
					scheduledGroups++
				}
			}

		return scheduledGroups
	}

	override suspend fun cancelRemindersForUser(userId: Long) {
		homeworkNotificationRepository.cancelReminders(userId)
	}
}
