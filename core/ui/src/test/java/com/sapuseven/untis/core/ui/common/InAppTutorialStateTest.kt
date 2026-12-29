package com.sapuseven.untis.core.ui.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class InAppTutorialStateTest {

	@Test
	fun realInteractionFlowAdvancesThroughAllStepsAndPausesForModals() {
		val state = InAppTutorialState()
		assertFalse(state.isActive)

		state.start()
		assertTrue(state.isActive)
		assertEquals(InAppTutorialStep.TIMETABLE_HEADER, state.currentStep)
		assertFalse(state.isPausedForModal)

		// Open timetable switcher -> pauses spotlight; close -> advances to dock drag step
		state.onTimetableSwitcherVisibilityChanged(true)
		assertTrue(state.isPausedForModal)
		state.onTimetableSwitcherVisibilityChanged(false)
		assertFalse(state.isPausedForModal)
		assertEquals(InAppTutorialStep.DOCK_DRAG_TO_INFO, state.currentStep)

		// Navigate to Info Center -> advances to swipe step
		state.onNavigatedToInfoCenter()
		assertEquals(InAppTutorialStep.INFOCENTER_SWIPE, state.currentStep)

		// Navigate to Settings -> advances to pull-down search step
		state.onNavigatedToSettings()
		assertEquals(InAppTutorialStep.SETTINGS_PULL_SEARCH, state.currentStep)

		// Pull down search -> advances to hold-to-peek step
		state.onSettingsSearchRevealed()
		assertEquals(InAppTutorialStep.SETTINGS_HOLD_PEEK, state.currentStep)

		// Hold preview modal pauses and resumes overlay
		state.onSettingsPreviewVisibilityChanged(true)
		assertTrue(state.isPausedForModal)
		state.onSettingsPreviewVisibilityChanged(false)
		assertFalse(state.isPausedForModal)

		state.finish()
		assertFalse(state.isActive)
		assertFalse(state.isPausedForModal)
	}

	@Test
	fun nextStepProgressesSequentiallyAndFinishes() {
		val state = InAppTutorialState()
		state.start()
		assertEquals(InAppTutorialStep.TIMETABLE_HEADER, state.currentStep)

		state.nextStep()
		assertEquals(InAppTutorialStep.DOCK_DRAG_TO_INFO, state.currentStep)

		state.nextStep()
		assertEquals(InAppTutorialStep.INFOCENTER_SWIPE, state.currentStep)

		state.nextStep()
		assertEquals(InAppTutorialStep.SETTINGS_PULL_SEARCH, state.currentStep)

		state.nextStep()
		assertEquals(InAppTutorialStep.SETTINGS_HOLD_PEEK, state.currentStep)

		state.nextStep()
		assertFalse(state.isActive)
	}
}
