package com.sapuseven.untis.core.api.serializer

import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.atTime
import kotlinx.datetime.format
import kotlinx.datetime.format.char
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

object LocalDateTimeSerializer : KSerializer<LocalDateTime> {
	private val format = LocalDateTime.Format {
		dateTime(LocalDateTime.Formats.ISO)
		char('Z')
	}

	override val descriptor: SerialDescriptor =
		PrimitiveSerialDescriptor("kotlinx.datetime.LocalDateTime", PrimitiveKind.STRING)

	override fun serialize(encoder: Encoder, value: LocalDateTime) {
		val string = value.format(format)
		encoder.encodeString(string)
	}

	override fun deserialize(decoder: Decoder): LocalDateTime {
		val string = decoder.decodeString().trim()
		if (string.isEmpty() || string == "0") {
			return epochZeroFallback()
		}
		return parseIsoZ(string)
			?: parseInstantOrNull(string)
			?: parseLocalIsoOrNull(string)
			?: parseCompactDateOrNull(string)
			?: epochZeroFallback()
	}

	private fun parseIsoZ(value: String): LocalDateTime? = try {
		LocalDateTime.parse(value, format)
	} catch (_: IllegalArgumentException) {
		null
	}

	private fun parseInstantOrNull(value: String): LocalDateTime? = try {
		Instant.parse(value).toLocalDateTime(TimeZone.currentSystemDefault())
	} catch (_: IllegalArgumentException) {
		null
	}

	private fun parseLocalIsoOrNull(value: String): LocalDateTime? = try {
		LocalDateTime.parse(value, LocalDateTime.Formats.ISO)
	} catch (_: IllegalArgumentException) {
		null
	}

	private fun parseCompactDateOrNull(value: String): LocalDateTime? {
		if (value.length != 8 || !value.all { it.isDigit() }) return null
		val year = value.substring(0, 4).toInt()
		if (year < 2000) return null
		val month = value.substring(4, 6).toInt()
		val day = value.substring(6, 8).toInt()
		return try {
			LocalDate(year, month, day).atTime(0, 0)
		} catch (_: IllegalArgumentException) {
			null
		}
	}

	private fun epochZeroFallback(): LocalDateTime =
		Instant.fromEpochMilliseconds(0).toLocalDateTime(TimeZone.currentSystemDefault())
}
