package com.sapuseven.untis.feature.settings.fragments

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sapuseven.untis.core.datastore.effectiveSchoolBackgrounds
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.preferences.AnimatedPreferenceVisibility
import com.sapuseven.untis.core.ui.preferences.ColorPreference
import com.sapuseven.untis.core.ui.preferences.ConfirmDialogPreference
import com.sapuseven.untis.core.ui.preferences.MultiSelectListPreference
import com.sapuseven.untis.core.ui.preferences.PreferenceGroup
import com.sapuseven.untis.core.ui.preferences.SliderPreference
import com.sapuseven.untis.core.ui.preferences.SwitchPreference
import com.sapuseven.untis.feature.settings.R
import com.sapuseven.untis.feature.settings.SettingsViewModel
import com.sapuseven.untis.feature.settings.util.withDefault
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

@Composable
fun SettingsCategoryTimetableColors(viewModel: SettingsViewModel) {
	val isDark = LocalIsDarkTheme.current
	val userSettings by viewModel.userSettingsDataSource.getSettings().collectAsStateWithLifecycle(initialValue = null)

	val schoolBackgrounds = userSettings.effectiveSchoolBackgrounds()
	val defaultBackgroundRegular = MiuixTheme.colorScheme.primary
	val defaultBackgroundExam = if (isDark) Color(0xFF311B21) else Color(0xFFFBECEF)
	val defaultBackgroundIrregular = if (isDark) Color(0xFF231E33) else Color(0xFFF1EDFA)
	val defaultBackgroundCancelled = if (isDark) Color(0xFF222227) else Color(0xFFF0F0F2)
	val defaultExamOutlineColor = if (isDark) Color(0xFFFFD60A) else Color(0xFFEAB308)
	val defaultIrregularOutlineColor = if (isDark) Color(0xFFA855F7) else Color(0xFF9333EA)
	val defaultCancelledOutlineColor = Color(0xFFFF3B30)

	val examOutlineEnabled = userSettings?.let { if (it.hasLessonOutlineExamEnable()) it.lessonOutlineExamEnable else true } ?: true
	val irregularOutlineEnabled = userSettings?.let { if (it.hasLessonOutlineIrregularEnable()) it.lessonOutlineIrregularEnable else true } ?: true
	val cancelledOutlineEnabled = userSettings?.let { if (it.hasLessonOutlineCancelledEnable()) it.lessonOutlineCancelledEnable else true } ?: true
	val cancelledGlowEnabled = userSettings?.let { if (it.hasLessonCancelledGlowEnable()) it.lessonCancelledGlowEnable else true } ?: true
	val cancelledCrossOutEnabled = userSettings?.let { if (it.hasLessonCancelledCrossOutEnable()) it.lessonCancelledCrossOutEnable else true } ?: true

	PreferenceGroup(stringResource(R.string.feature_settings_group_lesson_tile_colors)) {
		val schoolEntries = stringArrayResource(id = R.array.feature_settings_preference_schoolcolors_values)
		val schoolLabels = stringArrayResource(id = R.array.feature_settings_preference_schoolcolors)
		val labelRegular = stringResource(R.string.feature_settings_lesson_regular)
		val labelExam = stringResource(R.string.feature_settings_lesson_exam)
		val labelIrregular = stringResource(R.string.feature_settings_lesson_irregular)
		val labelCancelled = stringResource(R.string.feature_settings_lesson_cancelled)
		val labelNone = stringResource(R.string.feature_settings_none)
		val activeSummary = schoolEntries.mapIndexedNotNull { idx, key ->
			if (schoolBackgrounds.contains(key)) {
				when (key) {
					"regular" -> labelRegular
					"exam" -> labelExam
					"irregular" -> labelIrregular
					"cancelled" -> labelCancelled
					else -> schoolLabels.getOrElse(idx) { key }
				}
			} else null
		}.joinToString(", ").ifBlank { labelNone }

		MultiSelectListPreference(
			title = stringResource(R.string.feature_settings_pref_use_school_colors),
			summary = activeSummary,
			entries = schoolEntries,
			entryLabels = schoolLabels,
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.effectiveSchoolBackgrounds() },
			onValueChange = {
				schoolBackgroundCustomized = true
				clearSchoolBackground()
				addAllSchoolBackground(it)
			},
		)

		AnimatedPreferenceVisibility(visible = !schoolBackgrounds.contains("regular")) {
			ColorPreference(
				title = stringResource(R.string.feature_settings_lesson_regular),
				settingsDataSource = viewModel.userSettingsDataSource,
				value = { it.backgroundRegular.withDefault(it.hasBackgroundRegular(), defaultBackgroundRegular.toArgb()) },
				onValueChange = { backgroundRegular = it ?: run { clearBackgroundRegular(); return@ColorPreference } },
				showAlphaSlider = true,
				defaultColor = defaultBackgroundRegular,
				defaultColorLabel = stringResource(id = R.string.feature_settings_preferences_theme_color),
			)
		}

		AnimatedPreferenceVisibility(visible = !schoolBackgrounds.contains("exam")) {
			ColorPreference(
				title = stringResource(R.string.feature_settings_lesson_exam),
				settingsDataSource = viewModel.userSettingsDataSource,
				value = { it.backgroundExam.withDefault(it.hasBackgroundExam(), defaultBackgroundExam.toArgb()) },
				onValueChange = { backgroundExam = it ?: run { clearBackgroundExam(); return@ColorPreference } },
				showAlphaSlider = true,
				defaultColor = defaultBackgroundExam,
				defaultColorLabel = stringResource(id = R.string.feature_settings_preferences_default_color),
			)
		}

		AnimatedPreferenceVisibility(visible = !schoolBackgrounds.contains("irregular")) {
			ColorPreference(
				title = stringResource(R.string.feature_settings_lesson_irregular_sub),
				settingsDataSource = viewModel.userSettingsDataSource,
				value = { it.backgroundIrregular.withDefault(it.hasBackgroundIrregular(), defaultBackgroundIrregular.toArgb()) },
				onValueChange = { backgroundIrregular = it ?: run { clearBackgroundIrregular(); return@ColorPreference } },
				showAlphaSlider = true,
				defaultColor = defaultBackgroundIrregular,
				defaultColorLabel = stringResource(id = R.string.feature_settings_preferences_default_color),
			)
		}

		AnimatedPreferenceVisibility(visible = !schoolBackgrounds.contains("cancelled")) {
			ColorPreference(
				title = stringResource(R.string.feature_settings_lesson_cancelled),
				settingsDataSource = viewModel.userSettingsDataSource,
				value = { it.backgroundCancelled.withDefault(it.hasBackgroundCancelled(), defaultBackgroundCancelled.toArgb()) },
				onValueChange = { backgroundCancelled = it ?: run { clearBackgroundCancelled(); return@ColorPreference } },
				showAlphaSlider = true,
				defaultColor = defaultBackgroundCancelled,
				defaultColorLabel = stringResource(id = R.string.feature_settings_preferences_default_color),
			)
		}
	}

	PreferenceGroup(stringResource(R.string.feature_settings_group_outlines_cancelled)) {
		SliderPreference(
			valueRange = 2f..10f,
			steps = 7,
			title = stringResource(R.string.feature_settings_preference_lesson_outline_width),
			showSeekBarValue = true,
			unit = " px",
			defaultValue = 5f,
			settingsDataSource = viewModel.userSettingsDataSource,
			value = {
				val w = if (it.hasLessonOutlineWidthPx() && it.lessonOutlineWidthPx > 0) it.lessonOutlineWidthPx else 5
				w.coerceIn(2, 10).toFloat()
			},
			onValueChange = { lessonOutlineWidthPx = it.roundToInt().coerceIn(2, 10) },
		)

		SwitchPreference(
			title = stringResource(R.string.feature_settings_preference_lesson_outline_exam_enable),
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { if (it.hasLessonOutlineExamEnable()) it.lessonOutlineExamEnable else true },
			onValueChange = { lessonOutlineExamEnable = it },
		)

		AnimatedPreferenceVisibility(visible = examOutlineEnabled) {
			ColorPreference(
				title = stringResource(R.string.feature_settings_preference_lesson_outline_exam_color),
				settingsDataSource = viewModel.userSettingsDataSource,
				value = { it.lessonOutlineExamColor.withDefault(it.hasLessonOutlineExamColor(), defaultExamOutlineColor.toArgb()) },
				onValueChange = { lessonOutlineExamColor = it ?: run { clearLessonOutlineExamColor(); return@ColorPreference } },
				defaultColor = defaultExamOutlineColor,
				defaultColorLabel = stringResource(id = R.string.feature_settings_preferences_default_color),
			)
		}

		SwitchPreference(
			title = stringResource(R.string.feature_settings_preference_lesson_outline_irregular_enable),
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { if (it.hasLessonOutlineIrregularEnable()) it.lessonOutlineIrregularEnable else true },
			onValueChange = { lessonOutlineIrregularEnable = it },
		)

		AnimatedPreferenceVisibility(visible = irregularOutlineEnabled) {
			ColorPreference(
				title = stringResource(R.string.feature_settings_preference_lesson_outline_irregular_color),
				settingsDataSource = viewModel.userSettingsDataSource,
				value = { it.lessonOutlineIrregularColor.withDefault(it.hasLessonOutlineIrregularColor(), defaultIrregularOutlineColor.toArgb()) },
				onValueChange = { lessonOutlineIrregularColor = it ?: run { clearLessonOutlineIrregularColor(); return@ColorPreference } },
				defaultColor = defaultIrregularOutlineColor,
				defaultColorLabel = stringResource(id = R.string.feature_settings_preferences_default_color),
			)
		}

		SwitchPreference(
			title = stringResource(R.string.feature_settings_preference_lesson_outline_cancelled_enable),
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { if (it.hasLessonOutlineCancelledEnable()) it.lessonOutlineCancelledEnable else true },
			onValueChange = { lessonOutlineCancelledEnable = it },
		)

		SwitchPreference(
			title = stringResource(R.string.feature_settings_pref_cancelled_glow_aura),
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { if (it.hasLessonCancelledGlowEnable()) it.lessonCancelledGlowEnable else true },
			onValueChange = { lessonCancelledGlowEnable = it },
		)

		AnimatedPreferenceVisibility(visible = cancelledGlowEnabled) {
			SliderPreference(
				valueRange = 0f..200f,
				steps = 19,
				stepSize = 10f,
				title = stringResource(R.string.feature_settings_preference_lesson_cancelled_glow_intensity),
				showSeekBarValue = true,
				unit = "%",
				defaultValue = 100f,
				settingsDataSource = viewModel.userSettingsDataSource,
				value = { ((if (it.hasLessonCancelledGlowIntensity()) it.lessonCancelledGlowIntensity else 1.0f).coerceIn(0f, 2f) * 100f) },
				onValueChange = { lessonCancelledGlowIntensity = (it / 100f).coerceIn(0f, 2f) },
			)
		}

		SwitchPreference(
			title = stringResource(R.string.feature_settings_preference_lesson_cancelled_crossout_enable),
			summary = stringResource(R.string.feature_settings_pref_cancelled_crossout_desc),
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { if (it.hasLessonCancelledCrossOutEnable()) it.lessonCancelledCrossOutEnable else true },
			onValueChange = { lessonCancelledCrossOutEnable = it },
		)

		AnimatedPreferenceVisibility(visible = cancelledOutlineEnabled || cancelledGlowEnabled || cancelledCrossOutEnabled) {
			ColorPreference(
				title = stringResource(R.string.feature_settings_pref_cancelled_accent_color),
				summary = stringResource(R.string.feature_settings_pref_cancelled_accent_color_desc),
				settingsDataSource = viewModel.userSettingsDataSource,
				value = { it.lessonOutlineCancelledColor.withDefault(it.hasLessonOutlineCancelledColor(), defaultCancelledOutlineColor.toArgb()) },
				onValueChange = { lessonOutlineCancelledColor = it ?: run { clearLessonOutlineCancelledColor(); return@ColorPreference } },
				defaultColor = defaultCancelledOutlineColor,
				defaultColorLabel = stringResource(id = R.string.feature_settings_preferences_default_color),
			)
		}
	}

	PreferenceGroup(stringResource(R.string.feature_settings_group_grid_indicator)) {
		ColorPreference(
			title = stringResource(R.string.feature_settings_pref_past_day_tint),
			showAlphaSlider = true,
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.backgroundPast.withDefault(it.hasBackgroundPast(), it.defaultInstanceForType.backgroundPast) },
			onValueChange = { backgroundPast = it ?: run { clearBackgroundPast(); return@ColorPreference } },
			defaultColorLabel = stringResource(R.string.feature_settings_preferences_default_color),
		)

		ColorPreference(
			title = stringResource(R.string.feature_settings_pref_future_day_tint),
			showAlphaSlider = true,
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.backgroundFuture.withDefault(it.hasBackgroundFuture(), it.defaultInstanceForType.backgroundFuture) },
			onValueChange = { backgroundFuture = it ?: run { clearBackgroundFuture(); return@ColorPreference } },
			defaultColorLabel = stringResource(R.string.feature_settings_preferences_default_color),
		)

		ColorPreference(
			title = stringResource(R.string.feature_settings_pref_current_time_line),
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.marker.withDefault(it.hasMarker(), it.defaultInstanceForType.marker) },
			onValueChange = { marker = it ?: run { clearMarker(); return@ColorPreference } },
			defaultColorLabel = stringResource(R.string.feature_settings_preferences_default_color),
		)
	}

	PreferenceGroup(stringResource(R.string.feature_settings_group_reset)) {
		ConfirmDialogPreference(
			title = stringResource(R.string.feature_settings_pref_reset_colors_title),
			summary = stringResource(R.string.feature_settings_pref_reset_colors_desc),
			leadingContent = {
				Icon(
					painter = painterResource(R.drawable.settings_reset),
					contentDescription = null,
					tint = Color(0xFFFF453A),
				)
			},
			dialogTitle = stringResource(R.string.feature_settings_preference_dialog_colors_reset_title),
			dialogText = stringResource(R.string.feature_settings_preference_dialog_colors_reset_text),
			onConfirm = { viewModel.resetColors() },
		)
	}
}
