package com.sapuseven.untis.core.data.edupage

import com.sapuseven.untis.core.model.timetable.PeriodState
import kotlinx.datetime.LocalDate
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class EdupageFakeDataTest {
	private val monday = LocalDate(2026, 12, 14)
	private val friday = LocalDate(2026, 12, 18)

	@Test
	fun `demo subdomain is recognised`() {
		assertTrue(EdupageFakeData.isDemoSubdomain("demo"))
		assertTrue(EdupageFakeData.isDemoSubdomain("DEMO"))
		assertTrue(!EdupageFakeData.isDemoSubdomain("myschool"))
	}

	@Test
	fun `week contains regular cancelled and irregular lessons`() {
		val periods = EdupageFakeData.periods(monday, friday)
		assertTrue(periods.size > 20)
		val states = periods.flatMap { it.states }.toSet()
		assertTrue(PeriodState.REGULAR in states)
		assertTrue(PeriodState.CANCELLED in states)
		assertTrue(PeriodState.IRREGULAR in states)
		assertEquals(periods.size, periods.map { it.id }.toSet().size)
	}

	@Test
	fun `timeline covers every info center type and sending works`() {
		val before = EdupageFakeData.items(monday)
		val types = before.mapNotNull { it["typ"]?.toString()?.trim('"') }.toSet()
		listOf("news", "sprava", "homework", "bexam", "student_absent", "konzultaciemsg").forEach {
			assertTrue(it in types, "missing $it")
		}
		val id = EdupageFakeData.send(listOf(101L), "Hello", monday)
		assertTrue(EdupageFakeData.items(monday).size == before.size + 1)
		assertTrue(id > 9900)
		EdupageFakeData.clearSent()
	}
}
