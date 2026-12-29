package com.sapuseven.untis.core.ui.common

import org.junit.Assert.assertEquals
import org.junit.Test

class NavBarConfigTest {

	@Test
	fun parseEmptyAndMalformedOrderFallsBackToDefault() {
		assertEquals(MainNavTab.defaultOrder, parseMainNavBarOrder(null))
		assertEquals(MainNavTab.defaultOrder, parseMainNavBarOrder(""))
		assertEquals(MainNavTab.defaultOrder, parseMainNavBarOrder("unknown, , garbage"))
	}

	@Test
	fun parsePartialAndDuplicateOrderPreservesOrderAndAppendsMissing() {
		val parsed = parseMainNavBarOrder("settings, timetable, settings, unknown")
		assertEquals(
			listOf(
				MainNavTab.SETTINGS,
				MainNavTab.TIMETABLE,
				MainNavTab.INFO_CENTER,
				MainNavTab.FREE_ROOMS,
			),
			parsed,
		)
	}

	@Test
	fun activeTabsFiltersFreeRoomsBasedOnToggle() {
		val hidden = MainNavBarConfig(showFreeRoomsInMainBar = false)
		assertEquals(
			listOf(MainNavTab.TIMETABLE, MainNavTab.INFO_CENTER, MainNavTab.SETTINGS),
			hidden.activeTabs(),
		)

		val shown = MainNavBarConfig(showFreeRoomsInMainBar = true)
		assertEquals(
			listOf(MainNavTab.TIMETABLE, MainNavTab.INFO_CENTER, MainNavTab.FREE_ROOMS, MainNavTab.SETTINGS),
			shown.activeTabs(),
		)
	}

	@Test
	fun moveMainNavTabClampsBoundsAndPreservesHiddenFreeRoomsSlot() {
		val base = listOf(
			MainNavTab.TIMETABLE,
			MainNavTab.INFO_CENTER,
			MainNavTab.FREE_ROOMS,
			MainNavTab.SETTINGS,
		)

		// Move SETTINGS up past INFO_CENTER while FREE_ROOMS is hidden (slot 2)
		val movedHidden = moveMainNavTab(
			fullOrder = base,
			activeTab = MainNavTab.SETTINGS,
			delta = -1,
			showFreeRoomsInMainBar = false,
		)
		assertEquals(
			listOf(
				MainNavTab.TIMETABLE,
				MainNavTab.SETTINGS,
				MainNavTab.FREE_ROOMS,
				MainNavTab.INFO_CENTER,
			),
			movedHidden,
		)

		// Move TIMETABLE above start clamps safely
		val clampedStart = moveMainNavTab(
			fullOrder = base,
			activeTab = MainNavTab.TIMETABLE,
			delta = -1,
			showFreeRoomsInMainBar = true,
		)
		assertEquals(base, clampedStart)

		// Move FREE_ROOMS to first position when visible
		val movedVisible = moveMainNavTab(
			fullOrder = base,
			activeTab = MainNavTab.FREE_ROOMS,
			delta = -2,
			showFreeRoomsInMainBar = true,
		)
		assertEquals(
			listOf(
				MainNavTab.FREE_ROOMS,
				MainNavTab.TIMETABLE,
				MainNavTab.INFO_CENTER,
				MainNavTab.SETTINGS,
			),
			movedVisible,
		)
	}
}
