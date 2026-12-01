package com.sapuseven.untis.core.ui.dev

import com.sapuseven.untis.core.model.timetable.Element
import com.sapuseven.untis.core.model.timetable.ElementType
import com.sapuseven.untis.core.model.timetable.Period
import kotlinx.datetime.LocalDateTime
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotEquals
import kotlin.test.assertNull

internal class DemoDataMaskerTest {
	@Test
	fun maskUserNameAndTeacherName_areDeterministic() {
		val firstUser = DemoDataMasker.maskUserName("Danylo Karpyak", userId = 42L)
		val secondUser = DemoDataMasker.maskUserName("Danylo Karpyak", userId = 42L)
		assertEquals(firstUser, secondUser)
		assertNotEquals("Danylo Karpyak", firstUser)

		val firstTeacher = DemoDataMasker.maskTeacherDisplayName("Real Teacher", userId = 99L)
		val secondTeacher = DemoDataMasker.maskTeacherDisplayName("Real Teacher", userId = 99L)
		assertEquals(firstTeacher, secondTeacher)
		assertNotEquals("Real Teacher", firstTeacher)
	}

	@Test
	fun maskRoomLabel_preservesNullAndBlankAndMasksRealRooms() {
		assertNull(DemoDataMasker.maskRoomLabel(null))
		assertEquals("", DemoDataMasker.maskRoomLabel(""))
		assertEquals("   ", DemoDataMasker.maskRoomLabel("   "))

		val maskedA = DemoDataMasker.maskRoomLabel("C-308")
		val maskedB = DemoDataMasker.maskRoomLabel("  C-308  ")
		assertEquals(maskedA, maskedB)
		assertNotEquals("C-308", maskedA)
	}

	@Test
	fun maskElement_masksPiiTypesAndLeavesSubjectUnchanged() {
		val subject = Element(1L, ElementType.SUBJECT, "MAT", "Mathematics", timetableAllowed = true)
		assertEquals(subject, DemoDataMasker.maskElement(subject))

		val clazz = Element(2L, ElementType.CLASS, "12B-Real", "Class 12B Real", timetableAllowed = true)
		val maskedClass = DemoDataMasker.maskElement(clazz)
		assertNotEquals(clazz.shortName, maskedClass.shortName)
		assertEquals("Klasse ${maskedClass.shortName}", maskedClass.longName)

		val teacher = Element(3L, ElementType.TEACHER, "DOE", "John Doe", timetableAllowed = true)
		val maskedTeacher = DemoDataMasker.maskElement(teacher)
		assertNotEquals(teacher.shortName, maskedTeacher.shortName)
		assertNotEquals(teacher.longName, maskedTeacher.longName)

		val room = Element(4L, ElementType.ROOM, "A999", "Secret Lab", timetableAllowed = true)
		val maskedRoom = DemoDataMasker.maskElement(room)
		assertNotEquals(room.shortName, maskedRoom.shortName)
		assertNotEquals(room.longName, maskedRoom.longName)

		val student = Element(5L, ElementType.STUDENT, "Alice", "Alice Smith", timetableAllowed = false)
		val maskedStudent = DemoDataMasker.maskElement(student)
		assertNotEquals("Alice", maskedStudent.shortName)
		assertEquals(maskedStudent.shortName, maskedStudent.longName)
	}

	@Test
	fun maskPeriod_masksEmbeddedElements() {
		val subject = Element(1L, ElementType.SUBJECT, "PHY", "Physics", timetableAllowed = true)
		val teacher = Element(2L, ElementType.TEACHER, "XYZ", "Real Name", timetableAllowed = true)
		val period = Period(
			id = 10L,
			lessonId = 20L,
			startDateTime = LocalDateTime(2026, 12, 1, 8, 0),
			endDateTime = LocalDateTime(2026, 12, 1, 8, 45),
			foreColor = "#000000",
			backColor = "#FFFFFF",
			innerForeColor = "#000000",
			innerBackColor = "#FFFFFF",
			elements = listOf(subject, teacher),
		)

		val masked = DemoDataMasker.maskPeriod(period)
		assertEquals(subject, masked.elements[0])
		assertEquals(DemoDataMasker.maskElement(teacher), masked.elements[1])
	}
}
