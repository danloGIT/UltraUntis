package com.sapuseven.untis.core.data.repository

import com.sapuseven.untis.core.datastore.UserSettingsDataSource
import com.sapuseven.untis.core.datastore.model.CustomHomeworkEntry
import com.sapuseven.untis.core.domain.repository.CustomHomeworkRepository
import com.sapuseven.untis.core.model.timetable.Element
import com.sapuseven.untis.core.model.timetable.ElementType
import com.sapuseven.untis.core.model.timetable.Homework
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.todayIn
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
internal class CustomHomeworkRepositoryImpl @Inject constructor(
	private val userSettingsDataSource: UserSettingsDataSource,
	private val clock: Clock = Clock.System,
	private val zone: TimeZone = TimeZone.currentSystemDefault(),
) : CustomHomeworkRepository {

	override fun observeCustomHomework(userId: Long): Flow<List<Homework>> =
		userSettingsDataSource.getSettings(userId).map { settings ->
			val fallbackToday = clock.todayIn(zone)
			settings.customHomeworksList.mapNotNull { entry ->
				val cleanText = entry.text.trim()
				if (cleanText.isEmpty()) return@mapNotNull null
				val start = runCatching { LocalDate.parse(entry.startDateIso) }.getOrNull() ?: fallbackToday
				val end = runCatching { LocalDate.parse(entry.endDateIso) }.getOrNull() ?: start
				val subject = if (
					entry.subjectId != 0L ||
					entry.subjectShortName.isNotBlank() ||
					entry.subjectLongName.isNotBlank()
				) {
					Element(
						id = entry.subjectId,
						type = ElementType.SUBJECT,
						shortName = entry.subjectShortName,
						longName = entry.subjectLongName.ifBlank { entry.subjectShortName },
						timetableAllowed = entry.subjectId != 0L,
					)
				} else {
					null
				}
				Homework(
					id = entry.id,
					text = cleanText,
					subject = subject,
					startDate = start,
					endDate = end,
					attachments = emptyList(),
					completed = entry.completed,
					isCustom = true,
				)
			}
		}

	override fun observeCompletedHomeworkIds(userId: Long): Flow<Set<Long>> =
		userSettingsDataSource.getSettings(userId).map { settings ->
			settings.completedHomeworkIdsList.toSet()
		}

	override suspend fun addCustomHomework(
		userId: Long,
		subject: Element?,
		startDate: LocalDate,
		endDate: LocalDate,
		text: String,
	): Homework {
		val cleanText = text.trim()
		require(cleanText.isNotEmpty()) { "Homework text cannot be empty" }

		var createdId = -System.currentTimeMillis().coerceAtLeast(1L)
		userSettingsDataSource.updateSettings(userId) {
			val existingIds = customHomeworksList.mapTo(HashSet()) { it.id }
			while (existingIds.contains(createdId) || createdId == 0L) {
				createdId--
			}
			val entry = CustomHomeworkEntry.newBuilder()
				.setId(createdId)
				.setSubjectId(subject?.id ?: 0L)
				.setSubjectShortName(subject?.shortName.orEmpty())
				.setSubjectLongName((subject?.longName?.takeIf { it.isNotBlank() } ?: subject?.shortName).orEmpty())
				.setStartDateIso(startDate.toString())
				.setEndDateIso(endDate.toString())
				.setText(cleanText)
				.setCompleted(false)
				.build()
			addCustomHomeworks(entry)
		}

		return Homework(
			id = createdId,
			text = cleanText,
			subject = subject,
			startDate = startDate,
			endDate = endDate,
			attachments = emptyList(),
			completed = false,
			isCustom = true,
		)
	}

	override suspend fun setCompleted(userId: Long, homeworkId: Long, completed: Boolean) {
		userSettingsDataSource.updateSettings(userId) {
			val hasCustomMatch = customHomeworksList.any { it.id == homeworkId }
			if (hasCustomMatch) {
				val updated = customHomeworksList.map { entry ->
					if (entry.id == homeworkId) entry.toBuilder().setCompleted(completed).build() else entry
				}
				clearCustomHomeworks()
				addAllCustomHomeworks(updated)
			} else {
				val nextCompleted = completedHomeworkIdsList.toMutableSet()
				if (completed) nextCompleted.add(homeworkId) else nextCompleted.remove(homeworkId)
				clearCompletedHomeworkIds()
				addAllCompletedHomeworkIds(nextCompleted)
			}
		}
	}

	override suspend fun deleteCustomHomework(userId: Long, homeworkId: Long) {
		userSettingsDataSource.updateSettings(userId) {
			val remaining = customHomeworksList.filter { it.id != homeworkId }
			clearCustomHomeworks()
			addAllCustomHomeworks(remaining)
		}
	}
}
