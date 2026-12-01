package com.sapuseven.untis.core.domain.updater

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

internal class SemVerParserTest {
	@Test
	fun parse_handlesStandardPrefixedDebugAndPreReleaseTags() {
		assertEquals(SemVer(1, 0, 3), SemVerParser.parse("1.0.3"))
		assertEquals(SemVer(1, 0, 3), SemVerParser.parse("v1.0.3"))
		assertEquals(SemVer(1, 2, 0), SemVerParser.parse("V1.2"))
		assertEquals(SemVer(1, 0, 3), SemVerParser.parse("1.0.3-DEBUG"))
		assertEquals(SemVer(1, 0, 3), SemVerParser.parse("v1.0.3+build42"))
		assertEquals(SemVer(1, 1, 0, preRelease = "beta.2"), SemVerParser.parse("v1.1.0-beta.2-DEBUG"))
		assertNull(SemVerParser.parse(""))
		assertNull(SemVerParser.parse("   "))
		assertNull(SemVerParser.parse("not-a-version"))
		assertNull(SemVerParser.parse("1.2.3.4"))
	}

	@Test
	fun compareAndIsNewer_respectSemVerPrecedence() {
		assertTrue(SemVerParser.isNewer("v1.0.3", "1.0.2-DEBUG"))
		assertTrue(SemVerParser.isNewer("1.1.0", "1.0.9"))
		assertTrue(SemVerParser.isNewer("1.1.0", "1.1.0-rc.1"))
		assertTrue(SemVerParser.isNewer("1.1.0-beta.10", "1.1.0-beta.2"))
		assertTrue(SemVerParser.isNewer("1.1.0-alpha.beta", "1.1.0-alpha.1"))

		assertFalse(SemVerParser.isNewer("1.0.3", "1.0.3"))
		assertFalse(SemVerParser.isNewer("1.0.2", "1.0.3"))
		assertFalse(SemVerParser.isNewer("1.1.0-rc.1", "1.1.0"))
		assertFalse(SemVerParser.isNewer("invalid", "1.0.2"))
	}

	@Test
	fun isPreReleaseTag_detectsPreReleaseSuffixesAndNames() {
		assertTrue(SemVerParser.isPreReleaseTag("v1.1.0-beta.1"))
		assertTrue(SemVerParser.isPreReleaseTag("v1.1.0", releaseName = "UltraUntis v1.1.0-rc1"))
		assertTrue(SemVerParser.isPreReleaseTag("v1.1.0", releaseName = "Prerelease build"))
		assertFalse(SemVerParser.isPreReleaseTag("v1.0.3", releaseName = "UltraUntis v1.0.3"))
		assertFalse(SemVerParser.isPreReleaseTag("1.0.3-DEBUG", releaseName = "Stable"))
	}
}
