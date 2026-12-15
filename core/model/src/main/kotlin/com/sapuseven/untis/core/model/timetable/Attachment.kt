package com.sapuseven.untis.core.model.timetable

import kotlinx.serialization.Serializable

@Serializable
data class Attachment(
	val id: Long,
	val name: String,
	val url: String,
	val storageId: String? = null,
	val attachmentType: String? = null,
	val messageId: Long? = null,
	val requiresAuth: Boolean = false,
)
