package com.sapuseven.untis.feature.settings.fragments

import androidx.annotation.StringRes
import com.sapuseven.untis.core.ui.common.LocalUltraToast
import com.sapuseven.untis.core.ui.common.UltraToastTone
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.sapuseven.untis.core.ui.preferences.AnimatedPreferenceVisibility
import com.sapuseven.untis.core.ui.preferences.Preference
import com.sapuseven.untis.core.ui.preferences.PreferenceGroup
import com.sapuseven.untis.core.ui.preferences.RangeSliderPreference
import com.sapuseven.untis.core.ui.preferences.SliderPreference
import com.sapuseven.untis.core.ui.preferences.SwitchPreference
import com.sapuseven.untis.core.ui.preferences.formatHourRange
import com.sapuseven.untis.core.ui.preferences.parseHourRange
import com.sapuseven.untis.feature.settings.R
import com.sapuseven.untis.feature.settings.SettingsOptionPreviewDialog
import com.sapuseven.untis.feature.settings.SettingsViewModel
import com.sapuseven.untis.feature.settings.navigation.SettingsRoute
import com.sapuseven.untis.feature.settings.preference.ElementPickerPreference
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon
import kotlin.math.roundToInt

@Composable
fun SettingsCategoryTimetable(
	navController: NavController,
	viewModel: SettingsViewModel,
	@StringRes highlightTitle: Int? = null,
) {
	val elements by viewModel.elements.collectAsStateWithLifecycle()
	val hiddenOrCancelledCount by viewModel.hiddenOrLocallyCancelledCount.collectAsState()
	val maxGridHours by viewModel.maxGridHours.collectAsStateWithLifecycle()
	val userSettings by viewModel.userSettingsDataSource.getSettings().collectAsStateWithLifecycle(initialValue = null)
	val context = LocalContext.current
	val ultraToast = LocalUltraToast.current
	val scope = rememberCoroutineScope()

	val currentRange = parseHourRange(userSettings?.timetableRange.orEmpty(), maxGridHours)
	var previewRoute by remember { mutableStateOf<Any?>(null) }
	var previewOriginBounds by remember { mutableStateOf<Rect?>(null) }
	var tileLayoutBounds by remember { mutableStateOf<Rect?>(null) }
	var colorsBounds by remember { mutableStateOf<Rect?>(null) }

	val tileLayoutTitle = stringResource(R.string.feature_settings_pref_tile_layout_title)
	val tileLayoutDesc = stringResource(R.string.feature_settings_pref_tile_layout_desc)
	val lessonColorsTitle = stringResource(R.string.feature_settings_pref_lesson_colors_title)
	val lessonColorsDesc = stringResource(R.string.feature_settings_pref_lesson_colors_desc)
	val visibleHoursFmt = stringResource(R.string.feature_settings_pref_visible_hours_desc)

	PreferenceGroup(stringResource(R.string.feature_settings_group_personal_schedule)) {
		ElementPickerPreference(
			title = stringResource(R.string.feature_settings_pref_custom_personal_timetable),
			leadingContent = {
				Icon(
					painter = painterResource(id = R.drawable.settings_account_personal),
					contentDescription = null,
					tint = Color(0xFF2F7CF6),
				)
			},
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.timetablePersonalTimetable },
			onValueChange = { timetablePersonalTimetable = it },
			elements = elements,
			highlight = highlightTitle == R.string.feature_settings_preference_timetable_personal_timetable,
		)

		AnimatedPreferenceVisibility(visible = hiddenOrCancelledCount > 0) {
			Preference(
				title = stringResource(R.string.feature_settings_preference_restore_hidden_lessons),
				summary = stringResource(R.string.feature_settings_preference_restore_hidden_lessons_count, hiddenOrCancelledCount),
				onClick = {
					scope.launch {
						viewModel.clearHiddenAndLocallyCancelledPeriods()
						ultraToast?.show(
							context.getString(R.string.feature_settings_preference_restore_hidden_lessons_done),
							tone = UltraToastTone.Success,
						)
					}
				},
			)
		}
	}

	PreferenceGroup(stringResource(R.string.feature_settings_group_display_zoom)) {
		RangeSliderPreference(
			title = stringResource(R.string.feature_settings_pref_visible_hours),
			summaryFormatter = { start, end -> String.format(visibleHoursFmt, start, end) },
			minValue = 1,
			maxValue = maxGridHours.coerceAtLeast(2),
			unit = " h",
			leadingContent = {
				Icon(
					painter = painterResource(id = R.drawable.settings_timetable_range),
					contentDescription = null,
					tint = Color(0xFF30D158),
				)
			},
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { parseHourRange(it.timetableRange, maxGridHours.coerceAtLeast(2)) },
			onValueChange = { start, end ->
				timetableRange = formatHourRange(start, end, maxGridHours.coerceAtLeast(2))
			},
		)

		AnimatedPreferenceVisibility(visible = currentRange.first > 1) {
			SwitchPreference(
				title = stringResource(R.string.feature_settings_pref_restart_hour_numbering),
				leadingContent = {
					Icon(
						painter = painterResource(id = R.drawable.settings_timetable_range_reset),
						contentDescription = null,
						tint = Color(0xFFFF6B35),
					)
				},
				settingsDataSource = viewModel.userSettingsDataSource,
				value = { it.timetableRangeIndexReset },
				onValueChange = { timetableRangeIndexReset = it },
			)
		}

		SwitchPreference(
			title = stringResource(R.string.feature_settings_pref_hide_timestamps),
			summary = stringResource(R.string.feature_settings_pref_hide_timestamps_desc),
			leadingContent = {
				Icon(
					painter = painterResource(id = R.drawable.settings_hide_timestamps),
					contentDescription = null,
					tint = Color(0xFFFF8A1F),
				)
			},
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.timetableHideTimeStamps },
			onValueChange = { timetableHideTimeStamps = it },
		)

		SwitchPreference(
			title = stringResource(R.string.feature_settings_preference_timetable_hide_cancelled),
			leadingContent = {
				Icon(
					painter = painterResource(id = R.drawable.settings_hide_cancelled),
					contentDescription = null,
					tint = Color(0xFFFF453A),
				)
			},
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.timetableHideCancelled },
			onValueChange = { timetableHideCancelled = it },
		)

		SwitchPreference(
			title = stringResource(R.string.feature_settings_pref_detect_substitutions),
			summary = stringResource(R.string.feature_settings_pref_detect_substitutions_desc),
			leadingContent = {
				Icon(
					painter = painterResource(id = R.drawable.settings_detect_irregular),
					contentDescription = null,
					tint = Color(0xFFAF52DE),
				)
			},
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.timetableSubstitutionsIrregular },
			onValueChange = { timetableSubstitutionsIrregular = it },
		)

		SwitchPreference(
			title = stringResource(R.string.feature_settings_pref_pinch_to_zoom),
			leadingContent = {
				Icon(
					painter = painterResource(id = R.drawable.settings_zoom_gesture),
					contentDescription = null,
					tint = Color(0xFF00B894),
				)
			},
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.timetableZoomEnabled },
			onValueChange = { timetableZoomEnabled = it },
		)

		SliderPreference(
			valueRange = 75f..200f,
			steps = 24,
			stepSize = 5f,
			title = stringResource(R.string.feature_settings_pref_default_vertical_zoom),
			leadingContent = {
				Icon(
					painter = painterResource(id = R.drawable.settings_zoom_level),
					contentDescription = null,
					tint = Color(0xFF0A84FF),
				)
			},
			showSeekBarValue = true,
			unit = "%",
			defaultValue = 100f,
			settingsDataSource = viewModel.userSettingsDataSource,
			value = {
				val pct = if (it.hasTimetableZoomLevel() && it.timetableZoomLevel > 0f) {
					(it.timetableZoomLevel * 100f)
				} else {
					100f
				}
				pct.coerceIn(75f, 200f)
			},
			onValueChange = { pct ->
				timetableZoomLevel = (pct.roundToInt().coerceIn(75, 200)) / 100f
			},
		)
	}

	PreferenceGroup(stringResource(R.string.feature_settings_group_customize_lessons)) {
		Preference(
			title = tileLayoutTitle,
			summary = tileLayoutDesc,
			modifier = Modifier.onGloballyPositioned { tileLayoutBounds = it.boundsInRoot() },
			leadingContent = {
				Icon(
					painter = painterResource(id = R.drawable.settings_timetable_rounded_corner),
					contentDescription = null,
					tint = Color(0xFF5E5CE6),
				)
			},
			onHoldPreview = {
				previewOriginBounds = tileLayoutBounds
				previewRoute = SettingsRoute.Timetable.TileLayout
			},
			onClick = { navController.navigate(SettingsRoute.Timetable.TileLayout) },
		)

		Preference(
			title = lessonColorsTitle,
			summary = lessonColorsDesc,
			modifier = Modifier.onGloballyPositioned { colorsBounds = it.boundsInRoot() },
			leadingContent = {
				Icon(
					painter = painterResource(id = R.drawable.settings_timetable_format_paint),
					contentDescription = null,
					tint = Color(0xFFFF4F79),
				)
			},
			onHoldPreview = {
				previewOriginBounds = colorsBounds
				previewRoute = SettingsRoute.Timetable.ColorsAndOutlines
			},
			onClick = { navController.navigate(SettingsRoute.Timetable.ColorsAndOutlines) },
		)
	}

	SettingsOptionPreviewDialog(
		show = previewRoute != null,
		title = when (previewRoute) {
			SettingsRoute.Timetable.TileLayout -> tileLayoutTitle
			SettingsRoute.Timetable.ColorsAndOutlines -> lessonColorsTitle
			else -> ""
		},
		summary = when (previewRoute) {
			SettingsRoute.Timetable.TileLayout -> tileLayoutDesc
			SettingsRoute.Timetable.ColorsAndOutlines -> lessonColorsDesc
			else -> null
		},
		iconColor = when (previewRoute) {
			SettingsRoute.Timetable.TileLayout -> Color(0xFF5E5CE6)
			SettingsRoute.Timetable.ColorsAndOutlines -> Color(0xFFFF4F79)
			else -> null
		},
		icon = when (previewRoute) {
			SettingsRoute.Timetable.TileLayout -> {
				{
					Icon(
						painter = painterResource(id = R.drawable.settings_timetable_rounded_corner),
						contentDescription = null,
					)
				}
			}
			SettingsRoute.Timetable.ColorsAndOutlines -> {
				{
					Icon(
						painter = painterResource(id = R.drawable.settings_timetable_format_paint),
						contentDescription = null,
					)
				}
			}
			else -> null
		},
		originBounds = previewOriginBounds,
		originCornerRadius = 18.dp,
		onDismiss = { previewRoute = null },
		onOpen = {
			previewRoute?.let { navController.navigate(it) }
		},
	) {
		when (previewRoute) {
			SettingsRoute.Timetable.TileLayout -> SettingsCategoryTimetableTileLayout(viewModel)
			SettingsRoute.Timetable.ColorsAndOutlines -> SettingsCategoryTimetableColors(viewModel)
			else -> {}
		}
	}
}
