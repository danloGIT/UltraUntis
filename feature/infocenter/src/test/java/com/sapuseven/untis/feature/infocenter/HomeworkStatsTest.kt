package com.sapuseven.untis.feature.infocenter

import com.sapuseven.untis.core.model.timetable.Homework
import kotlinx.datetime.LocalDate
import java.util.Locale
import kotlin.test.Test
import kotlin.test.assertEquals

internal class HomeworkStatsTest {

	private fun hw(
		id: Long,
		due: LocalDate,
		completed: Boolean,
		isCustom: Boolean = false,
	): Homework = Homework(
		id = id,
		text = "Task $id",
		subject = null,
		startDate = LocalDate(2026, 12, 14),
		endDate = due,
		attachments = emptyList(),
		completed = completed,
		isCustom = isCustom,
	)

	@Test
	fun computeHomeworkStats_countsMixedCompletedAndOverdueWithSevenDayBuckets() {
		val today = LocalDate(2026, 12, 14)
		val items = listOf(
			hw(1L, LocalDate(2026, 12, 13), completed = false, isCustom = false), // overdue
			hw(2L, LocalDate(2026, 12, 14), completed = true, isCustom = false),  // done official today
			hw(3L, LocalDate(2026, 12, 14), completed = false, isCustom = true),  // pending custom today
			hw(4L, LocalDate(2026, 12, 16), completed = true, isCustom = true),   // done custom +2d
			hw(5L, LocalDate(2026, 12, 20), completed = false, isCustom = false), // pending +6d
		)

		val stats = computeHomeworkStats(items, today = today, locale = Locale.ENGLISH)

		assertEquals(5, stats.totalCount)
		assertEquals(2, stats.completedCount)
		assertEquals(3, stats.pendingCount)
		assertEquals(1, stats.overdueCount)
		assertEquals(1, stats.dueSoonCount) // id=3 on 2026-12-14 (overdue excluded, +2d id=4 completed)
		assertEquals(0.4f, stats.completionRatio)
		assertEquals(7, stats.dailyBuckets.size)

		val day0 = stats.dailyBuckets[0]
		assertEquals(1, day0.completedCount)
		assertEquals(1, day0.pendingCount)
		assertEquals(2, day0.totalCount)

		val day2 = stats.dailyBuckets[2]
		assertEquals(1, day2.completedCount)
		assertEquals(0, day2.pendingCount)

		val day6 = stats.dailyBuckets[6]
		assertEquals(0, day6.completedCount)
		assertEquals(1, day6.pendingCount)
	}
}
