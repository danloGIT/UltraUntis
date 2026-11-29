package com.sapuseven.untis.core.data.mapper

import android.webkit.URLUtil
import androidx.core.net.toUri
import com.sapuseven.untis.core.api.mobile.model.untis.UserData
import com.sapuseven.untis.core.api.mobile.model.untis.enumeration.ElementType
import com.sapuseven.untis.core.api.mobile.model.untis.enumeration.Right
import com.sapuseven.untis.core.database.entity.UserEntity
import com.sapuseven.untis.core.model.timetable.Element
import com.sapuseven.untis.core.model.timetable.School
import com.sapuseven.untis.core.model.timetable.SchoolApi
import com.sapuseven.untis.core.model.timetable.ElementType as DomainElementType
import com.sapuseven.untis.core.model.user.User
import com.sapuseven.untis.core.model.user.UserCredentials
import kotlin.time.Clock
import kotlin.time.ExperimentalTime

internal fun resolvePersonalElement(userData: UserData): Element? {
	val primaryType = userData.elemType?.toDomainOrNull()
	if (userData.elemId > 0L && primaryType != null) {
		return Element.personal(
			id = userData.elemId,
			type = primaryType,
			name = userData.displayName,
		)
	}
	userData.children.firstOrNull { it != null && it.id > 0L }?.let { child ->
		val childName = listOf(child.firstName, child.lastName)
			.filter { it.isNotBlank() }
			.joinToString(" ")
			.ifBlank { userData.displayName }
		return Element.personal(
			id = child.id,
			type = DomainElementType.STUDENT,
			name = childName,
		)
	}
	userData.klassenIds.firstOrNull { it > 0L }?.let { classId ->
		return Element.personal(
			id = classId,
			type = DomainElementType.CLASS,
			name = userData.displayName,
		)
	}
	return null
}

// Map Entity -> Domain
internal fun UserEntity.toDomain() = User(
	id = id,
	name = userData.displayName,
	displayName = profileName.takeIf(String::isNotBlank) ?: userData.displayName,
	credentials = UserCredentials(user.orEmpty(), key.orEmpty()).takeIf { !anonymous },
	school = schoolInfo?.toDomain(apiHost.takeIf(URLUtil::isValidUrl)) ?: defaultSchoolInfo(),
	element = resolvePersonalElement(userData),
	rights = userData.rights.map(Right::toDomain),
	timeGrid = timeGrid,
	classIds = userData.klassenIds.filter { it > 0L },
)

private fun UserEntity.defaultSchoolInfo(): School = School(
	name = schoolInfo?.loginName ?: apiHost.toUri().getQueryParameter("school") ?: "",
	displayName = userData.schoolName,
	address = null,
	api = SchoolApi(
		base = apiHost,
		jsonRpc = apiHost,
		rest = "",
		restAuth = "",
	)
)

// Map Domain -> Entity
@OptIn(ExperimentalTime::class)
internal fun User.toEntity(): UserEntity = UserEntity(
	id = id,
	profileName = displayName,
	apiHost = school.api.base.takeIf { it == school.api.jsonRpc }.orEmpty(), // If a custom API URL was provided, it was set for both base and jsonRpc. Otherwise they would be different.
	schoolInfo = school.toEntity(),
	user = credentials?.user,
	key = credentials?.key,
	anonymous = isAnonymous,
	timeGrid = timeGrid,
	masterDataTimestamp = Clock.System.now().epochSeconds,
	userData = UserData(
		elemId = element?.id ?: -1,
		elemType = element?.type?.let { ElementType.valueOf(it.toString()) },
		displayName = name,
		schoolName = school.name,
		departmentId = -1L,
		children = emptyList(),
		klassenIds = classIds,
		rights = emptyList(),
	),
)
