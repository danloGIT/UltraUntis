package com.sapuseven.untis.core.domain.repository

import com.sapuseven.untis.core.model.timetable.Element
import com.sapuseven.untis.core.model.timetable.Homework
import kotlinx.coroutines.flow.Flow
import kotlinx.datetime.LocalDate

interface CustomHomeworkRepository {
	fun observeCustomHomework(userId: Long): Flow<List<Homework>>

	fun observeCompletedHomeworkIds(userId: Long): Flow<Set<Long>>

	suspend fun addCustomHomework(
		userId: Long,
		subject: Element?,
		startDate: LocalDate,
		endDate: LocalDate,
		text: String,
	): Homework

	suspend fun setCompleted(userId: Long, homeworkId: Long, completed: Boolean)

	suspend fun deleteCustomHomework(userId: Long, homeworkId: Long)
}
