package com.sapuseven.untis.feature.settings

import androidx.annotation.StringRes
import com.sapuseven.untis.feature.settings.navigation.SettingsRoute
import java.util.Locale

data class SettingsSearchEntry(
	@param:StringRes val titleRes: Int,
	@param:StringRes val summaryRes: Int? = null,
	@param:StringRes val categoryTitleRes: Int,
	val keywords: List<String> = emptyList(),
	val route: Any,
	val requiresDeveloperMode: Boolean = false,
)

data class ResolvedSettingsSearchEntry(
	val title: String,
	val summary: String,
	val categoryTitle: String,
	val keywords: List<String>,
	val route: Any,
	val requiresDeveloperMode: Boolean,
)

object SettingsSearchCatalog {
	val allEntries: List<SettingsSearchEntry> = listOf(
		// General
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_automute_enable,
			summaryRes = R.string.feature_settings_preference_automute_enable_summary,
			categoryTitleRes = R.string.feature_settings_preferences_general,
			keywords = listOf("dnd", "do not disturb", "mute", "silent", "lautlos", "stumm"),
			route = SettingsRoute.General,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_automute_preferences,
			categoryTitleRes = R.string.feature_settings_preferences_general,
			keywords = listOf("automute", "dnd", "configure"),
			route = SettingsRoute.General,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_fast_animations_enable,
			summaryRes = R.string.feature_settings_preference_fast_animations_enable_desc,
			categoryTitleRes = R.string.feature_settings_preferences_general,
			keywords = listOf("speed", "motion", "transitions", "geschwindig", "animation"),
			route = SettingsRoute.General,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_shared_transitions_enable,
			summaryRes = R.string.feature_settings_preference_shared_transitions_enable_desc,
			categoryTitleRes = R.string.feature_settings_preferences_general,
			keywords = listOf("motion", "shared", "animation"),
			route = SettingsRoute.General,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_app_language,
			categoryTitleRes = R.string.feature_settings_preferences_general,
			keywords = listOf("language", "locale", "german", "english", "ukrainian", "sprache"),
			route = SettingsRoute.General,
		),

		// Styling & Ultra Glass
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_disguise_as_untis,
			summaryRes = R.string.feature_settings_preference_disguise_as_untis_desc,
			categoryTitleRes = R.string.feature_settings_preferences_styling,
			keywords = listOf("disguise", "untis", "icon", "brand", "tarnen", "logo"),
			route = SettingsRoute.Styling,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_untis_logo_variant,
			categoryTitleRes = R.string.feature_settings_preferences_styling,
			keywords = listOf("logo", "icon", "classic", "aubergine", "disguise"),
			route = SettingsRoute.Styling,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_liquid_glass_enable,
			summaryRes = R.string.feature_settings_preference_liquid_glass_enable_desc,
			categoryTitleRes = R.string.feature_settings_preferences_styling,
			keywords = listOf("ultra glass", "liquid glass", "blur", "refraction", "frosted", "glas"),
			route = SettingsRoute.Styling,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_liquid_glass_blur,
			summaryRes = R.string.feature_settings_preference_liquid_glass_blur_desc,
			categoryTitleRes = R.string.feature_settings_preferences_styling,
			keywords = listOf("blur", "frost", "intensity", "glass", "dp"),
			route = SettingsRoute.Styling,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_soft_outer_ring,
			summaryRes = R.string.feature_settings_preference_soft_outer_ring_desc,
			categoryTitleRes = R.string.feature_settings_preferences_styling,
			keywords = listOf("soft outer ring", "glow", "ring", "border", "bloom", "neon"),
			route = SettingsRoute.Styling,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_navbar_show_free_rooms,
			summaryRes = R.string.feature_settings_preference_navbar_show_free_rooms_desc,
			categoryTitleRes = R.string.feature_settings_preferences_styling,
			keywords = listOf("navigation bar", "nav bar", "dock", "free rooms", "rooms", "tab"),
			route = SettingsRoute.Styling,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_navbar_reorder,
			summaryRes = R.string.feature_settings_preference_navbar_reorder_desc,
			categoryTitleRes = R.string.feature_settings_preferences_styling,
			keywords = listOf("rearrange", "reorder", "navigation bar", "nav bar", "dock", "order", "tabs"),
			route = SettingsRoute.Styling,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_dynamic_blur_enable,
			summaryRes = R.string.feature_settings_preference_dynamic_blur_enable_desc,
			categoryTitleRes = R.string.feature_settings_preferences_styling,
			keywords = listOf("dynamic blur", "progressive", "header", "topbar", "submenu"),
			route = SettingsRoute.Styling,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_dynamic_blur_intensity,
			summaryRes = R.string.feature_settings_preference_dynamic_blur_intensity_desc,
			categoryTitleRes = R.string.feature_settings_preferences_styling,
			keywords = listOf("dynamic blur", "intensity", "progressive", "dp"),
			route = SettingsRoute.Styling,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preferences_theme_color,
			categoryTitleRes = R.string.feature_settings_preferences_styling,
			keywords = listOf("accent", "color", "palette", "farbe"),
			route = SettingsRoute.Styling,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_theme_color_dynamic,
			summaryRes = R.string.feature_settings_preference_theme_color_dynamic_desc,
			categoryTitleRes = R.string.feature_settings_preferences_styling,
			keywords = listOf("material you", "wallpaper", "monet", "system color"),
			route = SettingsRoute.Styling,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_dark_theme,
			categoryTitleRes = R.string.feature_settings_preferences_styling,
			keywords = listOf("dark", "light", "night", "dunkel", "hell"),
			route = SettingsRoute.Styling,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_dark_theme_oled,
			summaryRes = R.string.feature_settings_preference_dark_theme_oled_desc,
			categoryTitleRes = R.string.feature_settings_preferences_styling,
			keywords = listOf("oled", "amoled", "black", "schwarz"),
			route = SettingsRoute.Styling,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_background_future,
			categoryTitleRes = R.string.feature_settings_preferences_timetable,
			keywords = listOf("day background", "future", "tint"),
			route = SettingsRoute.Timetable.ColorsAndOutlines,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_background_past,
			categoryTitleRes = R.string.feature_settings_preferences_timetable,
			keywords = listOf("day background", "past", "tint"),
			route = SettingsRoute.Timetable.ColorsAndOutlines,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_marker,
			categoryTitleRes = R.string.feature_settings_preferences_timetable,
			keywords = listOf("time indicator", "line", "zeitlinie"),
			route = SettingsRoute.Timetable.ColorsAndOutlines,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_school_background,
			summaryRes = R.string.feature_settings_preference_school_background_desc,
			categoryTitleRes = R.string.feature_settings_preferences_timetable,
			keywords = listOf("subject colors", "school", "fachfarben"),
			route = SettingsRoute.Timetable.ColorsAndOutlines,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_background_regular,
			categoryTitleRes = R.string.feature_settings_preferences_timetable,
			keywords = listOf("regular", "lesson color", "background", "farbe", "normal"),
			route = SettingsRoute.Timetable.ColorsAndOutlines,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_background_exam,
			categoryTitleRes = R.string.feature_settings_preferences_timetable,
			keywords = listOf("exam", "test", "lesson color", "background", "klausur", "prüfung", "farbe"),
			route = SettingsRoute.Timetable.ColorsAndOutlines,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_background_irregular,
			categoryTitleRes = R.string.feature_settings_preferences_timetable,
			keywords = listOf("irregular", "substitution", "lesson color", "background", "vertretung", "farbe"),
			route = SettingsRoute.Timetable.ColorsAndOutlines,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_background_cancelled,
			categoryTitleRes = R.string.feature_settings_preferences_timetable,
			keywords = listOf("cancelled", "lesson color", "background", "entfall", "ausfall", "farbe"),
			route = SettingsRoute.Timetable.ColorsAndOutlines,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_timetable_colors_reset,
			summaryRes = R.string.feature_settings_preference_timetable_colors_reset_desc,
			categoryTitleRes = R.string.feature_settings_preferences_timetable,
			keywords = listOf("reset colors", "zurücksetzen"),
			route = SettingsRoute.Timetable.ColorsAndOutlines,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_lesson_outline_width,
			summaryRes = R.string.feature_settings_preference_lesson_outline_width_desc,
			categoryTitleRes = R.string.feature_settings_preferences_timetable,
			keywords = listOf("outline", "border", "thickness", "px", "umrandung"),
			route = SettingsRoute.Timetable.ColorsAndOutlines,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_lesson_outline_exam_enable,
			summaryRes = R.string.feature_settings_preference_lesson_outline_exam_enable_desc,
			categoryTitleRes = R.string.feature_settings_preferences_timetable,
			keywords = listOf("exam", "test", "outline", "yellow", "klausur"),
			route = SettingsRoute.Timetable.ColorsAndOutlines,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_lesson_outline_irregular_enable,
			summaryRes = R.string.feature_settings_preference_lesson_outline_irregular_enable_desc,
			categoryTitleRes = R.string.feature_settings_preferences_timetable,
			keywords = listOf("irregular", "substitution", "outline", "purple", "vertretung"),
			route = SettingsRoute.Timetable.ColorsAndOutlines,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_lesson_outline_cancelled_enable,
			summaryRes = R.string.feature_settings_preference_lesson_outline_cancelled_enable_desc,
			categoryTitleRes = R.string.feature_settings_preferences_timetable,
			keywords = listOf("cancelled", "outline", "red", "entfall"),
			route = SettingsRoute.Timetable.ColorsAndOutlines,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_lesson_cancelled_glow_enable,
			summaryRes = R.string.feature_settings_preference_lesson_cancelled_glow_enable_desc,
			categoryTitleRes = R.string.feature_settings_preferences_timetable,
			keywords = listOf("glow", "aura", "cancelled", "leuchten"),
			route = SettingsRoute.Timetable.ColorsAndOutlines,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_lesson_cancelled_glow_intensity,
			summaryRes = R.string.feature_settings_preference_lesson_cancelled_glow_intensity_desc,
			categoryTitleRes = R.string.feature_settings_preferences_timetable,
			keywords = listOf("glow", "intensity", "strength", "slider", "cancelled", "leuchten", "stärke"),
			route = SettingsRoute.Timetable.ColorsAndOutlines,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_lesson_cancelled_crossout_enable,
			summaryRes = R.string.feature_settings_preference_lesson_cancelled_crossout_enable_desc,
			categoryTitleRes = R.string.feature_settings_preferences_timetable,
			keywords = listOf("cross out", "strikethrough", "cancelled", "durchstreichen"),
			route = SettingsRoute.Timetable.ColorsAndOutlines,
		),

		// Timetable
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_timetable_personal_timetable,
			categoryTitleRes = R.string.feature_settings_preferences_timetable,
			keywords = listOf("personal", "class", "student", "teacher", "stundenplan"),
			route = SettingsRoute.Timetable(),
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_timetable_hide_timestamps,
			summaryRes = R.string.feature_settings_preference_timetable_hide_timestamps_desc,
			categoryTitleRes = R.string.feature_settings_preferences_timetable,
			keywords = listOf("timestamps", "hours", "zeitstempel"),
			route = SettingsRoute.Timetable(),
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_timetable_hide_cancelled,
			categoryTitleRes = R.string.feature_settings_preferences_timetable,
			keywords = listOf("hide", "cancelled", "ausblenden", "entfall"),
			route = SettingsRoute.Timetable(),
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_timetable_substitutions_irregular,
			summaryRes = R.string.feature_settings_preference_timetable_substitutions_irregular_desc,
			categoryTitleRes = R.string.feature_settings_preferences_timetable,
			keywords = listOf("substitutions", "irregular", "vertretung"),
			route = SettingsRoute.Timetable(),
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_timetable_zoom_gesture,
			categoryTitleRes = R.string.feature_settings_preferences_timetable,
			keywords = listOf("pinch", "zoom"),
			route = SettingsRoute.Timetable(),
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_timetable_zoom_level,
			categoryTitleRes = R.string.feature_settings_preferences_timetable,
			keywords = listOf("zoom", "scale"),
			route = SettingsRoute.Timetable(),
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_restore_hidden_lessons,
			categoryTitleRes = R.string.feature_settings_preferences_timetable,
			keywords = listOf("restore", "hidden", "cancelled", "unhide", "wiederherstellen"),
			route = SettingsRoute.Timetable(),
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_timetable_range,
			categoryTitleRes = R.string.feature_settings_preferences_timetable,
			keywords = listOf("hour range", "hours", "stunden"),
			route = SettingsRoute.Timetable(),
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_timetable_range_index_reset,
			summaryRes = R.string.feature_settings_preference_timetable_range_index_reset_desc,
			categoryTitleRes = R.string.feature_settings_preferences_timetable,
			keywords = listOf("numbering", "index", "nummerierung"),
			route = SettingsRoute.Timetable(),
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_timetable_item_padding,
			categoryTitleRes = R.string.feature_settings_preferences_timetable,
			keywords = listOf("padding", "spacing", "abstand", "tile layout"),
			route = SettingsRoute.Timetable.TileLayout,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_timetable_item_corner_radius,
			categoryTitleRes = R.string.feature_settings_preferences_timetable,
			keywords = listOf("corner", "radius", "rounded", "ecken", "tile layout"),
			route = SettingsRoute.Timetable.TileLayout,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_timetable_centered_lesson_info,
			categoryTitleRes = R.string.feature_settings_preferences_timetable,
			keywords = listOf("center", "align", "zentrieren", "typography"),
			route = SettingsRoute.Timetable.TileLayout,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_timetable_bold_lesson_name,
			categoryTitleRes = R.string.feature_settings_preferences_timetable,
			keywords = listOf("bold", "fett", "typography"),
			route = SettingsRoute.Timetable.TileLayout,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_timetable_lesson_name_font_size,
			categoryTitleRes = R.string.feature_settings_preferences_timetable,
			keywords = listOf("font size", "schriftgröße", "typography"),
			route = SettingsRoute.Timetable.TileLayout,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_timetable_lesson_info_font_size,
			categoryTitleRes = R.string.feature_settings_preferences_timetable,
			keywords = listOf("font size", "schriftgröße", "typography"),
			route = SettingsRoute.Timetable.TileLayout,
		),

		// Notifications & Auto-Alarm
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_autoalarm_enable,
			summaryRes = R.string.feature_settings_preference_autoalarm_enable_desc,
			categoryTitleRes = R.string.feature_settings_preferences_notifications,
			keywords = listOf("auto alarm", "clock", "wake up", "wecker"),
			route = SettingsRoute.Notifications.WakeUpAlarms,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_autoalarm_check_interval,
			summaryRes = R.string.feature_settings_preference_autoalarm_check_interval_desc,
			categoryTitleRes = R.string.feature_settings_preferences_notifications,
			keywords = listOf("interval", "hours", "auto alarm", "intervall"),
			route = SettingsRoute.Notifications.WakeUpAlarms,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_autoalarm_minutes_before,
			summaryRes = R.string.feature_settings_preference_autoalarm_minutes_before_desc,
			categoryTitleRes = R.string.feature_settings_preferences_notifications,
			keywords = listOf("minutes", "lead time", "auto alarm", "wecker"),
			route = SettingsRoute.Notifications.WakeUpAlarms,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_autoalarm_skip_cancelled,
			summaryRes = R.string.feature_settings_preference_autoalarm_skip_cancelled_desc,
			categoryTitleRes = R.string.feature_settings_preferences_notifications,
			keywords = listOf("cancelled", "auto alarm", "entfall"),
			route = SettingsRoute.Notifications.WakeUpAlarms,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_autoalarm_next_notification,
			summaryRes = R.string.feature_settings_preference_autoalarm_next_notification_desc,
			categoryTitleRes = R.string.feature_settings_preferences_notifications,
			keywords = listOf("next alarm", "notification", "wecker"),
			route = SettingsRoute.Notifications.WakeUpAlarms,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_notifications_enable,
			summaryRes = R.string.feature_settings_preference_notifications_enable_desc,
			categoryTitleRes = R.string.feature_settings_preferences_notifications,
			keywords = listOf("break", "pause", "notifications"),
			route = SettingsRoute.Notifications.BreakNotifications,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_exam_notifications_enable,
			summaryRes = R.string.feature_settings_preference_exam_notifications_enable_desc,
			categoryTitleRes = R.string.feature_settings_preferences_notifications,
			keywords = listOf("exam", "test", "prüfung", "reminder"),
			route = SettingsRoute.Notifications.LessonAlerts,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_cancelled_notifications_enable,
			summaryRes = R.string.feature_settings_preference_cancelled_notifications_enable_desc,
			categoryTitleRes = R.string.feature_settings_preferences_notifications,
			keywords = listOf("cancelled", "alerts", "ausfall"),
			route = SettingsRoute.Notifications.LessonAlerts,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_irregular_notifications_enable,
			summaryRes = R.string.feature_settings_preference_irregular_notifications_enable_desc,
			categoryTitleRes = R.string.feature_settings_preferences_notifications,
			keywords = listOf("irregular", "substitution", "vertretung"),
			route = SettingsRoute.Notifications.LessonAlerts,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_homework_notifications_enable,
			summaryRes = R.string.feature_settings_preference_homework_notifications_enable_desc,
			categoryTitleRes = R.string.feature_settings_preferences_notifications,
			keywords = listOf("homework", "tasks", "hausaufgaben", "reminder"),
			route = SettingsRoute.Notifications.Homework,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_infocenter_notifications_enable,
			summaryRes = R.string.feature_settings_preference_infocenter_notifications_enable_desc,
			categoryTitleRes = R.string.feature_settings_preferences_notifications,
			keywords = listOf("info center", "messages", "nachrichten", "alerts"),
			route = SettingsRoute.Notifications,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_notifications_clear,
			categoryTitleRes = R.string.feature_settings_preferences_notifications,
			keywords = listOf("clear", "dismiss", "löschen"),
			route = SettingsRoute.Notifications,
		),

		// About & Updates
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_info_app_version,
			categoryTitleRes = R.string.feature_settings_preferences_info,
			keywords = listOf("version", "flavor", "gms", "foss"),
			route = SettingsRoute.About,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_check_updates,
			summaryRes = R.string.feature_settings_preference_check_updates_desc,
			categoryTitleRes = R.string.feature_settings_preferences_info,
			keywords = listOf("update", "github", "release", "apk"),
			route = SettingsRoute.About,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_include_prereleases,
			summaryRes = R.string.feature_settings_preference_include_prereleases_desc,
			categoryTitleRes = R.string.feature_settings_preferences_info,
			keywords = listOf("beta", "alpha", "prerelease", "pre-release"),
			route = SettingsRoute.About,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_info_github,
			categoryTitleRes = R.string.feature_settings_preferences_info,
			keywords = listOf("source", "code", "repo", "github"),
			route = SettingsRoute.About,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_info_license,
			categoryTitleRes = R.string.feature_settings_preferences_info,
			keywords = listOf("gpl", "license", "open source"),
			route = SettingsRoute.About,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_info_contributors,
			summaryRes = R.string.feature_settings_preference_info_contributors_desc,
			categoryTitleRes = R.string.feature_settings_preferences_info,
			keywords = listOf("contributors", "authors"),
			route = SettingsRoute.About.Contributors,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_preference_info_libraries,
			summaryRes = R.string.feature_settings_preference_info_libraries_desc,
			categoryTitleRes = R.string.feature_settings_preferences_info,
			keywords = listOf("libraries", "oss", "dependencies"),
			route = SettingsRoute.About.Libraries,
		),

		// Developer / Stability Suite (gated behind developer unlock)
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_developer_restart_welcome,
			summaryRes = R.string.feature_settings_developer_restart_welcome_desc,
			categoryTitleRes = R.string.feature_settings_developer_suite_title,
			keywords = listOf("welcome", "onboarding", "restart", "intro", "willkommen", "stability"),
			route = SettingsRoute.DeveloperSuite,
			requiresDeveloperMode = true,
		),
		SettingsSearchEntry(
			titleRes = R.string.feature_settings_developer_suite_title,
			summaryRes = R.string.feature_settings_developer_suite_desc,
			categoryTitleRes = R.string.feature_settings_developer_suite_title,
			keywords = listOf("stability", "fps", "hud", "stress test", "demo mode", "developer"),
			route = SettingsRoute.DeveloperSuite,
			requiresDeveloperMode = true,
		),
	)
}

fun filterSettingsSearch(
	entries: List<ResolvedSettingsSearchEntry>,
	query: String,
	developerUnlocked: Boolean,
): List<ResolvedSettingsSearchEntry> {
	val tokens = query
		.trim()
		.lowercase(Locale.ROOT)
		.split(Regex("\\s+"))
		.filter { it.isNotEmpty() }
	if (tokens.isEmpty()) return emptyList()

	val normalizedQuery = tokens.joinToString(" ")
	return entries
		.asSequence()
		.filter { developerUnlocked || !it.requiresDeveloperMode }
		.mapNotNull { entry ->
			val titleLower = entry.title.lowercase(Locale.ROOT)
			val summaryLower = entry.summary.lowercase(Locale.ROOT)
			val categoryLower = entry.categoryTitle.lowercase(Locale.ROOT)
			val keywordsLower = entry.keywords.joinToString(" ").lowercase(Locale.ROOT)
			val haystack = "$titleLower $summaryLower $categoryLower $keywordsLower"

			if (!tokens.all { token -> haystack.contains(token) }) {
				return@mapNotNull null
			}

			val score = when {
				titleLower == normalizedQuery -> 0
				titleLower.startsWith(normalizedQuery) -> 1
				tokens.all { titleLower.contains(it) } -> 2
				categoryLower.contains(normalizedQuery) -> 3
				tokens.all { summaryLower.contains(it) } -> 4
				else -> 5
			}
			score to entry
		}
		.sortedWith(compareBy<Pair<Int, ResolvedSettingsSearchEntry>> { it.first }.thenBy { it.second.title.lowercase(Locale.ROOT) })
		.map { it.second }
		.toList()
}
