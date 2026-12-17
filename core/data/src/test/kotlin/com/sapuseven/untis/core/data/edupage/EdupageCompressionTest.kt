package com.sapuseven.untis.core.data.edupage

import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.util.Base64
import java.util.zip.Inflater
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class EdupageCompressionTest {

	@Test
	fun encodeRequestBody_emitsCompressedEqapMatchingSha1EqacsAndEqaz1() {
		val encoded = EdupageCompression.encodeRequestBody(
			mapOf(
				"selectedUser" to "Ucitel42",
				"text" to "Hello EduPage",
				"typ" to "sprava",
			)
		)

		val pairs = encoded.split("&").associate { entry ->
			val idx = entry.indexOf('=')
			entry.substring(0, idx) to java.net.URLDecoder.decode(entry.substring(idx + 1), StandardCharsets.UTF_8.name())
		}

		assertEquals("1", pairs["eqaz"])
		val eqap = requireNotNull(pairs["eqap"])
		assertTrue(eqap.startsWith("dz:"), "Expected eqap to start with dz:, was $eqap")

		val expectedHash = MessageDigest.getInstance("SHA-1")
			.digest(eqap.toByteArray(StandardCharsets.UTF_8))
			.joinToString("") { "%02x".format(it) }
		assertEquals(expectedHash, pairs["eqacs"])

		// Verify payload inflates with raw DEFLATE back into form parameters
		val compressedBytes = Base64.getDecoder().decode(eqap.removePrefix("dz:"))
		val inflater = Inflater(true)
		inflater.setInput(compressedBytes)
		val out = ByteArray(1024)
		val len = inflater.inflate(out)
		inflater.end()
		val inflatedStr = String(out, 0, len, StandardCharsets.UTF_8)
		assertTrue("selectedUser=Ucitel42" in inflatedStr)
		assertTrue("typ=sprava" in inflatedStr)
	}

	@Test
	fun decodeResponse_handlesEqzEqwdAndPlainResponses() {
		val jsonSample = """{"token":"abc123"}"""
		val b64 = Base64.getEncoder().encodeToString(jsonSample.toByteArray(StandardCharsets.UTF_8))

		assertEquals(jsonSample, EdupageCompression.decodeResponse("eqz:$b64"))
		assertEquals(jsonSample, EdupageCompression.decodeResponse("eqwd:$b64"))
		assertEquals(jsonSample, EdupageCompression.decodeResponse("  $jsonSample  "))
	}
}
