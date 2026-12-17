package com.sapuseven.untis.core.data.edupage

import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.Base64
import java.util.zip.Deflater

/**
 * Implements EduPage's `edubarUtils.js` wire encoding (`eqap` / `eqacs` / `eqaz`) and response
 * envelope decoding (`eqz:` / `eqwd:` / plain JSON).
 */
object EdupageCompression {
	fun encodeFormData(params: Map<String, String>): String =
		params.entries.joinToString("&") { (key, value) ->
			"${urlEncode(key)}=${urlEncode(value)}"
		}

	fun encodeRequestBody(params: Map<String, String>): String {
		val rawForm = encodeFormData(params)
		val compressed = deflateRaw(rawForm.toByteArray(StandardCharsets.UTF_8))
		val b64 = Base64.getEncoder().encodeToString(compressed)
		val eqap = "dz:$b64"
		val eqacs = sha1Hex(eqap.toByteArray(StandardCharsets.UTF_8))
		return encodeFormData(
			mapOf(
				"eqap" to eqap,
				"eqacs" to eqacs,
				"eqaz" to "1",
			)
		)
	}

	fun decodeResponse(rawResponse: String): String {
		val trimmed = rawResponse.trim()
		return when {
			trimmed.startsWith("eqwd:") -> decodeBase64Utf8(trimmed.substring(5))
			trimmed.startsWith("eqz:") -> decodeBase64Utf8(trimmed.substring(4))
			else -> trimmed
		}
	}

	private fun deflateRaw(input: ByteArray): ByteArray {
		val deflater = Deflater(Deflater.DEFAULT_COMPRESSION, true)
		return try {
			deflater.setInput(input)
			deflater.finish()
			val buffer = ByteArray(maxOf(256, input.size + 64))
			val out = java.io.ByteArrayOutputStream()
			while (!deflater.finished()) {
				val count = deflater.deflate(buffer)
				if (count > 0) out.write(buffer, 0, count)
			}
			out.toByteArray()
		} finally {
			deflater.end()
		}
	}

	private fun decodeBase64Utf8(encoded: String): String {
		val normalized = encoded.replace("\t", "").replace("\n", "").replace("\r", "").replace("\u000c", "")
		return String(Base64.getDecoder().decode(normalized), StandardCharsets.UTF_8)
	}

	private fun sha1Hex(bytes: ByteArray): String {
		val digest = MessageDigest.getInstance("SHA-1").digest(bytes)
		return digest.joinToString("") { "%02x".format(it) }
	}

	private fun urlEncode(value: String): String =
		URLEncoder.encode(value, StandardCharsets.UTF_8.name()).replace("+", "%20")
}
