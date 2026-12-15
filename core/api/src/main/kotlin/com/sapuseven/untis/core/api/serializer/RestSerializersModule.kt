package com.sapuseven.untis.core.api.serializer

import com.sapuseven.untis.core.api.rest.model.MessageAttachmentType
import kotlinx.datetime.LocalDateTime
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.KSerializer
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder
import kotlinx.serialization.json.JsonDecoder
import kotlinx.serialization.json.JsonEncoder
import kotlinx.serialization.json.JsonUnquotedLiteral
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.modules.SerializersModule
import java.io.File
import java.math.BigDecimal
import java.net.URI

object BigDecimalSerializer : KSerializer<BigDecimal> {
	override val descriptor: SerialDescriptor =
		PrimitiveSerialDescriptor("java.math.BigDecimal", PrimitiveKind.STRING)

	@OptIn(ExperimentalSerializationApi::class)
	override fun serialize(encoder: Encoder, value: BigDecimal) {
		val plain = value.toPlainString()
		if (encoder is JsonEncoder) {
			encoder.encodeJsonElement(JsonUnquotedLiteral(plain))
		} else {
			encoder.encodeString(plain)
		}
	}

	override fun deserialize(decoder: Decoder): BigDecimal {
		val raw = if (decoder is JsonDecoder) {
			decoder.decodeJsonElement().jsonPrimitive.content
		} else {
			decoder.decodeString()
		}
		return raw.trim().toBigDecimalOrNull() ?: BigDecimal.ZERO
	}
}

object FilePathSerializer : KSerializer<File> {
	override val descriptor: SerialDescriptor =
		PrimitiveSerialDescriptor("java.io.File", PrimitiveKind.STRING)

	override fun serialize(encoder: Encoder, value: File) {
		encoder.encodeString(value.path)
	}

	override fun deserialize(decoder: Decoder): File = File(decoder.decodeString())
}

object UriSerializer : KSerializer<URI> {
	override val descriptor: SerialDescriptor =
		PrimitiveSerialDescriptor("java.net.URI", PrimitiveKind.STRING)

	override fun serialize(encoder: Encoder, value: URI) {
		encoder.encodeString(value.toString())
	}

	override fun deserialize(decoder: Decoder): URI = URI.create(decoder.decodeString())
}

object MessageAttachmentTypeSerializer : KSerializer<MessageAttachmentType> {
	override val descriptor: SerialDescriptor =
		PrimitiveSerialDescriptor(
			"com.sapuseven.untis.core.api.rest.model.MessageAttachmentType",
			PrimitiveKind.STRING,
		)

	override fun serialize(encoder: Encoder, value: MessageAttachmentType) {
		encoder.encodeString(value.value)
	}

	override fun deserialize(decoder: Decoder): MessageAttachmentType =
		MessageAttachmentType.decode(decoder.decodeString())
			?: MessageAttachmentType.STORAGE_ATTACHMENT
}

val RestSerializersModule = SerializersModule {
	contextual(BigDecimal::class, BigDecimalSerializer)
	contextual(File::class, FilePathSerializer)
	contextual(URI::class, UriSerializer)
	contextual(MessageAttachmentType::class, MessageAttachmentTypeSerializer)
	contextual(LocalDateTime::class, LocalDateTimeSerializer)
}
