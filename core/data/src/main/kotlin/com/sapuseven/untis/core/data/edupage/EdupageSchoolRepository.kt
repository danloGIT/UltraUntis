package com.sapuseven.untis.core.data.edupage

import com.sapuseven.untis.core.domain.repository.SchoolRepository
import com.sapuseven.untis.core.model.timetable.School
import javax.inject.Inject

class EdupageSchoolRepository @Inject constructor(
	private val client: EdupageClient,
) : SchoolRepository {
	override suspend fun searchSchool(schoolName: String): Result<School> = runCatching {
		client.resolveSchool(schoolName)
	}

	override suspend fun searchSchools(schoolName: String): Result<List<School>> = runCatching {
		val trimmed = schoolName.trim()
		if (trimmed.isEmpty()) return@runCatching emptyList()
		val specific = client.resolveSchool(trimmed)
		val autoDetect = client.resolveSchool("login1")
		listOf(specific, autoDetect).distinctBy { it.name }
	}
}
