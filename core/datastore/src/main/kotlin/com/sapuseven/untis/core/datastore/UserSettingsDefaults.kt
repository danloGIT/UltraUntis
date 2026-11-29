package com.sapuseven.untis.core.datastore

import com.sapuseven.untis.core.datastore.model.UserSettings

private val DefaultSchoolBackgrounds = setOf("regular")

/**
 * Returns the active set of lesson categories that should use school-provided subject colors.
 * Fresh profiles (where the user hasn't customized this preference yet) default to `regular` ON.
 */
fun UserSettings?.effectiveSchoolBackgrounds(): Set<String> {
	if (this == null) return DefaultSchoolBackgrounds
	if (schoolBackgroundCustomized || schoolBackgroundList.isNotEmpty()) {
		return schoolBackgroundList.toSet()
	}
	return DefaultSchoolBackgrounds
}
