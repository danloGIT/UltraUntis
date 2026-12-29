package com.sapuseven.untis.core.ui.common

import androidx.compose.runtime.compositionLocalOf

enum class MainNavTab(val id: String) {
	TIMETABLE("timetable"),
	INFO_CENTER("infocenter"),
	FREE_ROOMS("freerooms"),
	SETTINGS("settings");

	companion object {
		val defaultOrder: List<MainNavTab> = listOf(TIMETABLE, INFO_CENTER, FREE_ROOMS, SETTINGS)
		fun fromId(id: String): MainNavTab? = entries.firstOrNull { it.id == id }
	}
}

data class MainNavBarConfig(
	val showFreeRoomsInMainBar: Boolean = false,
	val order: List<MainNavTab> = MainNavTab.defaultOrder,
) {
	fun activeTabs(): List<MainNavTab> =
		order.filter { tab -> tab != MainNavTab.FREE_ROOMS || showFreeRoomsInMainBar }
}

fun parseMainNavBarOrder(raw: String?): List<MainNavTab> {
	val parsed = raw.orEmpty()
		.split(',')
		.mapNotNull { MainNavTab.fromId(it.trim()) }
		.distinct()
	val missing = MainNavTab.defaultOrder.filter { it !in parsed }
	return parsed + missing
}

fun serializeMainNavBarOrder(order: List<MainNavTab>): String =
	parseMainNavBarOrder(order.joinToString(",") { it.id }).joinToString(",") { it.id }

fun moveMainNavTab(
	fullOrder: List<MainNavTab>,
	activeTab: MainNavTab,
	delta: Int,
	showFreeRoomsInMainBar: Boolean,
): List<MainNavTab> {
	val normalized = parseMainNavBarOrder(fullOrder.joinToString(",") { it.id })
	val active = normalized.filter { it != MainNavTab.FREE_ROOMS || showFreeRoomsInMainBar }.toMutableList()
	val fromIdx = active.indexOf(activeTab)
	val toIdx = (fromIdx + delta).coerceIn(0, active.lastIndex)
	if (fromIdx == -1 || fromIdx == toIdx) return normalized
	val moved = active.removeAt(fromIdx)
	active.add(toIdx, moved)
	if (!showFreeRoomsInMainBar) {
		val hiddenPos = normalized.indexOf(MainNavTab.FREE_ROOMS).coerceIn(0, active.size)
		active.add(hiddenPos, MainNavTab.FREE_ROOMS)
	}
	return active
}

val LocalMainNavBarConfig = compositionLocalOf { MainNavBarConfig() }
