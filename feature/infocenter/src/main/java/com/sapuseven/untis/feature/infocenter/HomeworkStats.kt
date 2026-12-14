package com.sapuseven.untis.feature.infocenter

import com.sapuseven.untis.core.model.timetable.Homework
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.plus
import kotlinx.datetime.toJavaLocalDate
import java.time.format.TextStyle
import java.util.Locale

data class HomeworkDayBucket(
	val date: LocalDate,
	val dayShortLabel: String,
	val pendingCount: Int,
	val completedCount: Int,
) {
	val totalCount: Int get() = pendingCount + completedCount
}

data class HomeworkStats(
	val totalCount: Int = 0,
	val completedCount: Int = 0,
	val pendingCount: Int = 0,
	val overdueCount: Int = 0,
	val dueSoonCount: Int = 0,
	val completionRatio: Float = 0f,
	val dailyBuckets: List<HomeworkDayBucket> = emptyList(),
)

fun computeHomeworkStats(
	items: List<Homework>,
	today: LocalDate,
	locale: Locale = Locale.getDefault(),
): HomeworkStats {
	val total = items.size
	val completed = items.count { it.completed }
	val pending = total - completed
	val overdue = items.count { !it.completed && it.endDate < today }
	val soonEnd = today.plus(2, DateTimeUnit.DAY)
	val dueSoon = items.count { !it.completed && it.endDate >= today && it.endDate <= soonEnd }
	val ratio = if (total == 0) 0f else (completed.toFloat() / total.toFloat()).coerceIn(0f, 1f)

	val buckets = (0 until 7).map { offset ->
		val date = today.plus(offset, DateTimeUnit.DAY)
		val dayItems = items.filter { it.endDate == date }
		val doneOnDay = dayItems.count { it.completed }
		val pendingOnDay = dayItems.size - doneOnDay
		val dayLabel = date.toJavaLocalDate()
			.dayOfWeek
			.getDisplayName(TextStyle.SHORT, locale)
			.replace(".", "")
			.take(3)
		HomeworkDayBucket(
			date = date,
			dayShortLabel = dayLabel,
			pendingCount = pendingOnDay,
			completedCount = doneOnDay,
		)
	}

	return HomeworkStats(
		totalCount = total,
		completedCount = completed,
		pendingCount = pending,
		overdueCount = overdue,
		dueSoonCount = dueSoon,
		completionRatio = ratio,
		dailyBuckets = buckets,
	)
}
