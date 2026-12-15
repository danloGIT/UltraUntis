package com.sapuseven.untis.feature.settings

import com.sapuseven.untis.feature.settings.navigation.SettingsRoute
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

internal class SettingsSearchTest {

	private val sampleEntries = listOf(
		ResolvedSettingsSearchEntry(
			title = "Dynamic Blur Intensity",
			summary = "Adjust edge blur radius in headers and sheets",
			categoryTitle = "Theme",
			keywords = listOf("progressive", "blur", "dp"),
			route = SettingsRoute.Styling,
			requiresDeveloperMode = false,
		),
		ResolvedSettingsSearchEntry(
			title = "Enable auto-alarm",
			summary = "Sync weekly morning wake-up alarms",
			categoryTitle = "Notifications",
			keywords = listOf("clock", "wake up"),
			route = SettingsRoute.Notifications,
			requiresDeveloperMode = false,
		),
		ResolvedSettingsSearchEntry(
			title = "Blur-free Animations",
			summary = "Adjust motion and transitions",
			categoryTitle = "General",
			keywords = listOf("motion", "blur"),
			route = SettingsRoute.General,
			requiresDeveloperMode = false,
		),
		ResolvedSettingsSearchEntry(
			title = "Restart Welcome Screen",
			summary = "Resets onboarding state and opens the post-login Welcome walkthrough immediately",
			categoryTitle = "Developer / Stability Suite",
			keywords = listOf("welcome", "onboarding", "restart", "stability"),
			route = SettingsRoute.DeveloperSuite,
			requiresDeveloperMode = true,
		),
	)

	@Test
	fun filterSettingsSearch_matchesMultiTokenAndKeywords() {
		val results = filterSettingsSearch(
			entries = sampleEntries,
			query = "clock ALARM",
			developerUnlocked = false,
		)
		assertEquals(listOf("Enable auto-alarm"), results.map { it.title })
	}

	@Test
	fun filterSettingsSearch_ranksTitleMatchAheadOfKeywordMatch() {
		val results = filterSettingsSearch(
			entries = sampleEntries,
			query = "dynamic blur",
			developerUnlocked = false,
		)
		assertEquals("Dynamic Blur Intensity", results.first().title)
	}

	@Test
	fun filterSettingsSearch_hidesDeveloperEntriesUntilUnlocked() {
		val locked = filterSettingsSearch(
			entries = sampleEntries,
			query = "welcome",
			developerUnlocked = false,
		)
		assertTrue(locked.isEmpty())

		val unlocked = filterSettingsSearch(
			entries = sampleEntries,
			query = "welcome",
			developerUnlocked = true,
		)
		assertEquals(listOf("Restart Welcome Screen"), unlocked.map { it.title })
	}
}
