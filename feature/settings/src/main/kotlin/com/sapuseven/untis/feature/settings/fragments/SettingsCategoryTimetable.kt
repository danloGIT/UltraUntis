package com.sapuseven.untis.feature.settings.fragments

import android.widget.Toast
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sapuseven.untis.core.ui.preferences.NumericInputPreference
import com.sapuseven.untis.core.ui.preferences.Preference
import com.sapuseven.untis.core.ui.preferences.PreferenceGroup
import com.sapuseven.untis.core.ui.preferences.RangeInputPreference
import com.sapuseven.untis.core.ui.preferences.SwitchPreference
import com.sapuseven.untis.feature.settings.R
import com.sapuseven.untis.feature.settings.SettingsViewModel
import kotlinx.coroutines.launch
import com.sapuseven.untis.feature.settings.preference.ElementPickerPreference
import top.yukonga.miuix.kmp.basic.Icon
import kotlin.math.roundToInt

@Composable
fun SettingsCategoryTimetable(
	viewModel: SettingsViewModel,
	@StringRes highlightTitle: Int? = null,
) {
	val elements by viewModel.elements.collectAsStateWithLifecycle()
	val hiddenOrCancelledCount by viewModel.hiddenOrLocallyCancelledCount.collectAsState()
	val context = LocalContext.current
	val scope = rememberCoroutineScope()

	PreferenceGroup {
		ElementPickerPreference(
			title = stringResource(R.string.feature_settings_preference_timetable_personal_timetable),
			leadingContent = {
				Icon(
					painter = painterResource(id = R.drawable.settings_account_personal),
					contentDescription = null,
					tint = Color(0xFF2F7CF6)
				)
			},
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.timetablePersonalTimetable },
			onValueChange = { timetablePersonalTimetable = it },
			elements = elements,
			highlight = highlightTitle == R.string.feature_settings_preference_timetable_personal_timetable,
		)

		SwitchPreference(
			title = stringResource(R.string.feature_settings_preference_timetable_hide_timestamps),
			summary = stringResource(R.string.feature_settings_preference_timetable_hide_timestamps_desc),
			leadingContent = {
				Icon(
					painter = painterResource(id = R.drawable.settings_hide_timestamps),
					contentDescription = null,
					tint = Color(0xFFFF8A1F)
				)
			},
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.timetableHideTimeStamps },
			onValueChange = { timetableHideTimeStamps = it }
		)

		SwitchPreference(
			title = stringResource(R.string.feature_settings_preference_timetable_hide_cancelled),
			leadingContent = {
				Icon(
					painter = painterResource(id = R.drawable.settings_hide_cancelled),
					contentDescription = null,
					tint = Color(0xFFFF453A)
				)
			},
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.timetableHideCancelled },
			onValueChange = { timetableHideCancelled = it }
		)

		SwitchPreference(
			title = stringResource(R.string.feature_settings_preference_timetable_substitutions_irregular),
			summary = stringResource(R.string.feature_settings_preference_timetable_substitutions_irregular_desc),
			leadingContent = {
				Icon(
					painter = painterResource(id = R.drawable.settings_detect_irregular),
					contentDescription = null,
					tint = Color(0xFFAF52DE)
				)
			},
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.timetableSubstitutionsIrregular },
			onValueChange = { timetableSubstitutionsIrregular = it }
		)

		SwitchPreference(
			title = stringResource(R.string.feature_settings_preference_timetable_zoom_gesture),
			leadingContent = {
				Icon(
					painter = painterResource(id = R.drawable.settings_zoom_gesture),
					contentDescription = null,
					tint = Color(0xFF00B894)
				)
			},
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.timetableZoomEnabled },
			onValueChange = { timetableZoomEnabled = it }
		)

		NumericInputPreference(
			title = stringResource(R.string.feature_settings_preference_timetable_zoom_level),
			leadingContent = {
				Icon(
					painter = painterResource(R.drawable.settings_zoom_level),
					contentDescription = null,
					tint = Color(0xFF0A84FF)
				)
			},
			unit = "%",
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { (it.timetableZoomLevel * 100).roundToInt().coerceIn(75, 200) },
			onValueChange = { timetableZoomLevel = it.coerceIn(75, 200) / 100f }
		)

		Preference(
			title = stringResource(R.string.feature_settings_preference_restore_hidden_lessons),
			summary = if (hiddenOrCancelledCount > 0) {
				stringResource(R.string.feature_settings_preference_restore_hidden_lessons_count, hiddenOrCancelledCount)
			} else {
				stringResource(R.string.feature_settings_preference_restore_hidden_lessons_none)
			},
			enabled = hiddenOrCancelledCount > 0,
			onClick = {
				scope.launch {
					viewModel.clearHiddenAndLocallyCancelledPeriods()
					Toast.makeText(
						context,
						context.getString(R.string.feature_settings_preference_restore_hidden_lessons_done),
						Toast.LENGTH_SHORT,
					).show()
				}
			}
		)
	}

	PreferenceGroup(stringResource(id = R.string.feature_settings_preference_category_display_options)) {
		RangeInputPreference(
			title = stringResource(R.string.feature_settings_preference_timetable_range),
			leadingContent = {
				Icon(
					painter = painterResource(id = R.drawable.settings_timetable_range),
					contentDescription = null,
					tint = Color(0xFF30D158)
				)
			},
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.timetableRange },
			onValueChange = { timetableRange = it }
		)

		SwitchPreference(
			title = stringResource(R.string.feature_settings_preference_timetable_range_index_reset),
			summary = stringResource(R.string.feature_settings_preference_timetable_range_index_reset_desc),
			leadingContent = {
				Icon(
					painter = painterResource(id = R.drawable.settings_timetable_range_reset),
					contentDescription = null,
					tint = Color(0xFFFF6B35)
				)
			},
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.timetableRangeIndexReset },
			onValueChange = { timetableRangeIndexReset = it }
		)
	}

	PreferenceGroup(stringResource(id = R.string.feature_settings_preference_category_timetable_item_appearance)) {
		NumericInputPreference(
			title = stringResource(R.string.feature_settings_preference_timetable_item_padding),
			leadingContent = {
				Icon(
					painter = painterResource(R.drawable.settings_timetable_padding),
					contentDescription = null,
					tint = Color(0xFF5E5CE6)
				)
			},
			unit = "dp",
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.timetableItemPadding },
			onValueChange = { timetableItemPadding = it }
		)

		NumericInputPreference(
			title = stringResource(R.string.feature_settings_preference_timetable_item_corner_radius),
			leadingContent = {
				Icon(
					painter = painterResource(R.drawable.settings_timetable_rounded_corner),
					contentDescription = null,
					tint = Color(0xFFFF4F79)
				)
			},
			unit = "dp",
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.timetableItemCornerRadius },
			onValueChange = { timetableItemCornerRadius = it }
		)
	}

	PreferenceGroup(stringResource(id = R.string.feature_settings_preference_category_timetable_lesson_text)) {
		SwitchPreference(
			title = stringResource(R.string.feature_settings_preference_timetable_centered_lesson_info),
			leadingContent = {
				Icon(
					painter = painterResource(R.drawable.settings_timetable_align_center),
					contentDescription = null,
					tint = Color(0xFF00C7BE)
				)
			},
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.timetableCenteredLessonInfo },
			onValueChange = { timetableCenteredLessonInfo = it }
		)

		SwitchPreference(
			title = stringResource(R.string.feature_settings_preference_timetable_bold_lesson_name),
			leadingContent = {
				Icon(
					painter = painterResource(R.drawable.settings_timetable_format_bold),
					contentDescription = null,
					tint = Color(0xFFFF9F0A)
				)
			},
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.timetableBoldLessonName },
			onValueChange = { timetableBoldLessonName = it }
		)

		NumericInputPreference(
			title = stringResource(R.string.feature_settings_preference_timetable_lesson_name_font_size),
			leadingContent = {
				Icon(
					painter = painterResource(R.drawable.settings_timetable_font_size),
					contentDescription = null,
					tint = Color(0xFF32ADE6)
				)
			},
			unit = "sp",
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.timetableLessonNameFontSize },
			onValueChange = { timetableLessonNameFontSize = it }
		)

		NumericInputPreference(
			title = stringResource(R.string.feature_settings_preference_timetable_lesson_info_font_size),
			leadingContent = {
				Icon(
					painter = painterResource(R.drawable.settings_timetable_font_size),
					contentDescription = null,
					tint = Color(0xFFBF5AF2)
				)
			},
			unit = "sp",
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.timetableLessonInfoFontSize },
			onValueChange = { timetableLessonInfoFontSize = it }
		)
	}
}
