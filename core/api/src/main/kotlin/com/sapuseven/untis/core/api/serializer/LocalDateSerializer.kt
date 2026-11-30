package com.sapuseven.untis.core.api.serializer

import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.format
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

object LocalDateSerializer : KSerializer<LocalDate> {
	private val format = LocalDate.Formats.ISO

	override val descriptor: SerialDescriptor =
		PrimitiveSerialDescriptor("kotlinx.datetime.LocalDate", PrimitiveKind.STRING)

	override fun serialize(encoder: Encoder, value: LocalDate) {
		val string = value.format(format)
		encoder.encodeString(string)
	}

	override fun deserialize(decoder: Decoder): LocalDate {
		val string = decoder.decodeString().trim()
		if (string.isEmpty() || string == "0") {
			return epochZeroFallback()
		}
		return parseIsoOrNull(string)
			?: parseCompactDateOrNull(string)
			?: epochZeroFallback()
	}

	private fun parseIsoOrNull(value: String): LocalDate? = try {
		LocalDate.parse(value, format)
	} catch (_: IllegalArgumentException) {
		null
	}

	private fun parseCompactDateOrNull(value: String): LocalDate? {
		if (value.length != 8 || !value.all { it.isDigit() }) return null
		val year = value.substring(0, 4).toInt()
		if (year < 2000) return null
		val month = value.substring(4, 6).toInt()
		val day = value.substring(6, 8).toInt()
		return try {
			LocalDate(year, month, day)
		} catch (_: IllegalArgumentException) {
			null
		}
	}

	private fun epochZeroFallback(): LocalDate =
		Instant.fromEpochMilliseconds(0).toLocalDateTime(TimeZone.currentSystemDefault()).date
}
