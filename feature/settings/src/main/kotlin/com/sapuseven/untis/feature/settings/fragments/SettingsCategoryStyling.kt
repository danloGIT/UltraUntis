package com.sapuseven.untis.feature.settings.fragments

import android.os.Build
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sapuseven.untis.core.datastore.effectiveSchoolBackgrounds
import com.sapuseven.untis.core.datastore.model.DarkTheme
import com.sapuseven.untis.core.ui.branding.AppBrand
import com.sapuseven.untis.core.ui.branding.AppIdentityManager
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.LocalAnimationSpeedScale
import com.sapuseven.untis.core.ui.common.UltraHaptic
import com.sapuseven.untis.core.ui.common.UltraSwitchPreference
import com.sapuseven.untis.core.ui.common.rememberUltraHaptics
import com.sapuseven.untis.core.ui.common.ultraDuration
import com.sapuseven.untis.core.ui.common.ultraSpring
import com.sapuseven.untis.core.ui.preferences.ColorPreference
import com.sapuseven.untis.core.ui.preferences.ConfirmDialogPreference
import com.sapuseven.untis.core.ui.preferences.ListPreference
import com.sapuseven.untis.core.ui.preferences.MultiSelectListPreference
import com.sapuseven.untis.core.ui.preferences.PreferenceGroup
import com.sapuseven.untis.core.ui.preferences.SliderPreference
import com.sapuseven.untis.core.ui.preferences.SwitchPreference
import com.sapuseven.untis.core.ui.theme.UntisAubergine
import com.sapuseven.untis.feature.settings.R
import com.sapuseven.untis.feature.settings.SettingsViewModel
import com.sapuseven.untis.feature.settings.util.withDefault
import com.sapuseven.untis.core.ui.common.UltraIcon
import com.sapuseven.untis.core.ui.common.UltraTheme

@Composable
fun SettingsCategoryStyling(viewModel: SettingsViewModel) {
	val context = LocalContext.current
	val isDark = LocalIsDarkTheme.current
	val performHaptic = rememberUltraHaptics()
	val speedScale = LocalAnimationSpeedScale.current
	val disguiseAsUntis by viewModel.disguiseAsUntis.collectAsStateWithLifecycle()
	val untisLogoVariant by viewModel.untisLogoVariant.collectAsStateWithLifecycle()
	val currentBrand = AppBrand.fromSettings(disguiseAsUntis, untisLogoVariant)

	val defaultThemeColor = currentBrand.defaultThemeColor
	val defaultBackgroundRegular = UltraTheme.colorScheme.primary
	val defaultExamOutlineColor = if (isDark) Color(0xFFFFD60A) else Color(0xFFEAB308)
	val defaultIrregularOutlineColor = if (isDark) Color(0xFFA855F7) else Color(0xFF9333EA)
	val defaultCancelledOutlineColor = Color(0xFFFF3B30)

	PreferenceGroup(stringResource(id = R.string.feature_settings_category_app_identity)) {
		UltraSwitchPreference(
			title = stringResource(id = R.string.feature_settings_preference_disguise_as_untis),
			summary = stringResource(id = R.string.feature_settings_preference_disguise_as_untis_desc),
			checked = disguiseAsUntis,
			onCheckedChange = { enabled ->
				performHaptic(if (enabled) UltraHaptic.ToggleOn else UltraHaptic.ToggleOff)
				viewModel.setDisguiseAsUntis(enabled)
				val newBrand = AppBrand.fromSettings(enabled, untisLogoVariant)
				AppIdentityManager.applyBrand(context, newBrand)
				viewModel.setBrandThemeColor(newBrand.defaultThemeColor.toArgb())
				val msgRes = if (enabled) {
					R.string.feature_settings_toast_identity_switched_untis
				} else {
					R.string.feature_settings_toast_identity_switched_ultrauntis
				}
				Toast.makeText(context, context.getString(msgRes), Toast.LENGTH_LONG).show()
			}
		)

		AnimatedVisibility(
			visible = disguiseAsUntis,
			enter = fadeIn(tween(ultraDuration(220, speedScale))) +
				expandVertically(ultraSpring(dampingRatio = 0.84f, baseStiffness = 420f, speedScale = speedScale)),
			exit = fadeOut(tween(ultraDuration(150, speedScale))) +
				shrinkVertically(ultraSpring(dampingRatio = 0.88f, baseStiffness = 480f, speedScale = speedScale)),
		) {
			ListPreference(
				title = stringResource(id = R.string.feature_settings_preference_untis_logo_variant),
				entries = arrayOf("0", "1", "2"),
				entryLabels = arrayOf(
					stringResource(id = R.string.feature_settings_preference_untis_logo_first),
					stringResource(id = R.string.feature_settings_preference_untis_logo_second),
					stringResource(id = R.string.feature_settings_preference_untis_logo_third),
				),
				settingsDataSource = viewModel.globalSettingsDataSource,
				value = { (if (it.hasUntisLogoVariant()) it.untisLogoVariant else 2).coerceIn(0, 2).toString() },
				onValueChange = { selected ->
					val variant = selected.toIntOrNull()?.coerceIn(0, 2) ?: 2
					this.untisLogoVariant = variant
					val newBrand = AppBrand.fromSettings(true, variant)
					AppIdentityManager.applyBrand(context, newBrand)
					viewModel.setBrandThemeColor(newBrand.defaultThemeColor.toArgb())
					Toast.makeText(
						context,
						context.getString(R.string.feature_settings_toast_identity_switched_untis),
						Toast.LENGTH_LONG
					).show()
				}
			)
		}
	}

	PreferenceGroup(stringResource(id = R.string.feature_settings_category_liquid_glass)) {
		SwitchPreference(
			title = stringResource(id = R.string.feature_settings_preference_liquid_glass_enable),
			summary = stringResource(id = R.string.feature_settings_preference_liquid_glass_enable_desc),
			settingsDataSource = viewModel.globalSettingsDataSource,
			value = { it.liquidGlassEnable },
			onValueChange = { liquidGlassEnable = it },
		)

		SwitchPreference(
			title = stringResource(id = R.string.feature_settings_preference_experimental_real_refraction),
			summary = stringResource(id = R.string.feature_settings_preference_experimental_real_refraction_desc),
			enabledCondition = { it.liquidGlassEnable },
			settingsDataSource = viewModel.globalSettingsDataSource,
			value = { if (it.hasExperimentalRealRefraction()) it.experimentalRealRefraction else false },
			onValueChange = { experimentalRealRefraction = it },
		)

		SliderPreference(
			valueRange = 0f..28f,
			steps = 27,
			title = stringResource(id = R.string.feature_settings_preference_liquid_glass_blur),
			summary = stringResource(id = R.string.feature_settings_preference_liquid_glass_blur_desc),
			showSeekBarValue = true,
			unit = " dp",
			defaultValue = 14f,
			enabledCondition = { it.liquidGlassEnable },
			settingsDataSource = viewModel.globalSettingsDataSource,
			value = { (if (it.hasLiquidGlassBlur()) it.liquidGlassBlur else 14f).coerceIn(0f, 28f) },
			onValueChange = { liquidGlassBlur = it.coerceIn(0f, 28f) },
		)
	}

	PreferenceGroup(stringResource(id = R.string.feature_settings_category_dynamic_blur)) {
		SwitchPreference(
			title = stringResource(id = R.string.feature_settings_preference_dynamic_blur_enable),
			summary = stringResource(id = R.string.feature_settings_preference_dynamic_blur_enable_desc),
			settingsDataSource = viewModel.globalSettingsDataSource,
			value = { if (it.hasDynamicBlurEnable()) it.dynamicBlurEnable else true },
			onValueChange = { dynamicBlurEnable = it },
		)

		SliderPreference(
			valueRange = 0f..28f,
			steps = 27,
			title = stringResource(id = R.string.feature_settings_preference_dynamic_blur_intensity),
			summary = stringResource(id = R.string.feature_settings_preference_dynamic_blur_intensity_desc),
			showSeekBarValue = true,
			unit = " dp",
			defaultValue = 16f,
			enabledCondition = { if (it.hasDynamicBlurEnable()) it.dynamicBlurEnable else true },
			settingsDataSource = viewModel.globalSettingsDataSource,
			value = { (if (it.hasDynamicBlurIntensity()) it.dynamicBlurIntensity else 16f).coerceIn(0f, 28f) },
			onValueChange = { dynamicBlurIntensity = it.coerceIn(0f, 28f) },
		)
	}

	PreferenceGroup(stringResource(id = R.string.feature_settings_preference_category_styling_themes)) {
		ColorPreference(
			title = stringResource(R.string.feature_settings_preferences_theme_color),
			leadingContent = {
				UltraIcon(
					painter = painterResource(R.drawable.settings_timetable_format_paint),
					contentDescription = null
				)
			},
			enabledCondition = { !it.useSystemThemeColor || Build.VERSION.SDK_INT < Build.VERSION_CODES.S },
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.themeColor.withDefault(it.hasThemeColor(), defaultThemeColor.toArgb()) },
			onValueChange = {
				useSystemThemeColor = false
				if (it == null) clearThemeColor() else themeColor = it
			},
			defaultColor = defaultThemeColor,
			defaultColorLabel = stringResource(id = R.string.feature_settings_preferences_theme_color_untis_default)
		)

		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
			SwitchPreference(
				title = stringResource(id = R.string.feature_settings_preference_theme_color_dynamic),
				summary = stringResource(id = R.string.feature_settings_preference_theme_color_dynamic_desc),
				settingsDataSource = viewModel.userSettingsDataSource,
				value = { it.useSystemThemeColor },
				onValueChange = { enabled ->
					useSystemThemeColor = enabled
					if (enabled) clearThemeColor()
				}
			)
		}

		ListPreference(
			title = stringResource(R.string.feature_settings_preference_dark_theme),
			leadingContent = {
				UltraIcon(
					painter = painterResource(R.drawable.settings_timetable_brightness_medium),
					contentDescription = null
				)
			},
			entries = stringArrayResource(id = R.array.feature_settings_preference_dark_theme_values),
			entryLabels = stringArrayResource(id = R.array.feature_settings_preference_dark_theme),
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.darkTheme.number.toString() },
			onValueChange = { darkTheme = DarkTheme.forNumber(it.toInt()) }
		)

		SwitchPreference(
			title = stringResource(R.string.feature_settings_preference_dark_theme_oled),
			summary = stringResource(R.string.feature_settings_preference_dark_theme_oled_desc),
			leadingContent = {
				UltraIcon(
					painter = painterResource(R.drawable.settings_timetable_format_oled),
					contentDescription = null
				)
			},
			enabledCondition = { it.darkTheme != DarkTheme.LIGHT },
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.darkThemeOled },
			onValueChange = { darkThemeOled = it }
		)
	}

	PreferenceGroup(stringResource(id = R.string.feature_settings_preference_category_styling_colors)) {
		ColorPreference(
			title = stringResource(R.string.feature_settings_preference_background_future),
			showAlphaSlider = true,
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.backgroundFuture.withDefault(it.hasBackgroundFuture(), it.defaultInstanceForType.backgroundFuture) },
			onValueChange = { backgroundFuture = it ?: run { clearBackgroundFuture(); return@ColorPreference } },
			defaultColorLabel = stringResource(R.string.feature_settings_preferences_default_color)
		)

		ColorPreference(
			title = stringResource(R.string.feature_settings_preference_background_past),
			showAlphaSlider = true,
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.backgroundPast.withDefault(it.hasBackgroundPast(), it.defaultInstanceForType.backgroundPast) },
			onValueChange = { backgroundPast = it ?: run { clearBackgroundPast(); return@ColorPreference } },
			defaultColorLabel = stringResource(R.string.feature_settings_preferences_default_color)
		)

		ColorPreference(
			title = stringResource(R.string.feature_settings_preference_marker),
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.marker.withDefault(it.hasMarker(), it.defaultInstanceForType.marker) },
			onValueChange = { marker = it ?: run { clearMarker(); return@ColorPreference } },
			defaultColorLabel = stringResource(R.string.feature_settings_preferences_default_color)
		)
	}

	PreferenceGroup(stringResource(id = R.string.feature_settings_preference_category_styling_backgrounds)) {
		MultiSelectListPreference(
			title = stringResource(R.string.feature_settings_preference_school_background),
			summary = stringResource(R.string.feature_settings_preference_school_background_desc),
			entries = stringArrayResource(id = R.array.feature_settings_preference_schoolcolors_values),
			entryLabels = stringArrayResource(id = R.array.feature_settings_preference_schoolcolors),
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.effectiveSchoolBackgrounds() },
			onValueChange = {
				schoolBackgroundCustomized = true
				clearSchoolBackground()
				addAllSchoolBackground(it)
			}
		)

		ColorPreference(
			title = stringResource(R.string.feature_settings_preference_background_regular),
			enabledCondition = { !it.effectiveSchoolBackgrounds().contains("regular") },
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.backgroundRegular.withDefault(it.hasBackgroundRegular(), defaultBackgroundRegular.toArgb()) },
			onValueChange = { backgroundRegular = it ?: run { clearBackgroundRegular(); return@ColorPreference } },
			showAlphaSlider = true,
			defaultColor = defaultBackgroundRegular,
			defaultColorLabel = stringResource(id = R.string.feature_settings_preferences_theme_color)
		)

		ConfirmDialogPreference(
			title = stringResource(R.string.feature_settings_preference_timetable_colors_reset),
			summary = stringResource(R.string.feature_settings_preference_timetable_colors_reset_desc),
			leadingContent = {
				UltraIcon(
					painter = painterResource(R.drawable.settings_reset),
					contentDescription = null
				)
			},
			dialogTitle = stringResource(R.string.feature_settings_preference_dialog_colors_reset_title),
			dialogText = stringResource(R.string.feature_settings_preference_dialog_colors_reset_text),
			onConfirm = { viewModel.resetColors() }
		)
	}

	PreferenceGroup(stringResource(id = R.string.feature_settings_preference_category_lesson_outlines)) {
		SliderPreference(
			valueRange = 2f..10f,
			steps = 7,
			title = stringResource(R.string.feature_settings_preference_lesson_outline_width),
			summary = stringResource(R.string.feature_settings_preference_lesson_outline_width_desc),
			showSeekBarValue = true,
			unit = " px",
			settingsDataSource = viewModel.userSettingsDataSource,
			value = {
				val w = if (it.hasLessonOutlineWidthPx() && it.lessonOutlineWidthPx > 0) it.lessonOutlineWidthPx else 5
				w.coerceIn(2, 10).toFloat()
			},
			onValueChange = { lessonOutlineWidthPx = it.toInt().coerceIn(2, 10) }
		)

		SwitchPreference(
			title = stringResource(R.string.feature_settings_preference_lesson_outline_exam_enable),
			summary = stringResource(R.string.feature_settings_preference_lesson_outline_exam_enable_desc),
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { if (it.hasLessonOutlineExamEnable()) it.lessonOutlineExamEnable else true },
			onValueChange = { lessonOutlineExamEnable = it }
		)

		ColorPreference(
			title = stringResource(R.string.feature_settings_preference_lesson_outline_exam_color),
			enabledCondition = { if (it.hasLessonOutlineExamEnable()) it.lessonOutlineExamEnable else true },
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.lessonOutlineExamColor.withDefault(it.hasLessonOutlineExamColor(), defaultExamOutlineColor.toArgb()) },
			onValueChange = { lessonOutlineExamColor = it ?: run { clearLessonOutlineExamColor(); return@ColorPreference } },
			defaultColor = defaultExamOutlineColor,
			defaultColorLabel = stringResource(id = R.string.feature_settings_preferences_default_color)
		)

		SwitchPreference(
			title = stringResource(R.string.feature_settings_preference_lesson_outline_irregular_enable),
			summary = stringResource(R.string.feature_settings_preference_lesson_outline_irregular_enable_desc),
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { if (it.hasLessonOutlineIrregularEnable()) it.lessonOutlineIrregularEnable else true },
			onValueChange = { lessonOutlineIrregularEnable = it }
		)

		ColorPreference(
			title = stringResource(R.string.feature_settings_preference_lesson_outline_irregular_color),
			enabledCondition = { if (it.hasLessonOutlineIrregularEnable()) it.lessonOutlineIrregularEnable else true },
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.lessonOutlineIrregularColor.withDefault(it.hasLessonOutlineIrregularColor(), defaultIrregularOutlineColor.toArgb()) },
			onValueChange = { lessonOutlineIrregularColor = it ?: run { clearLessonOutlineIrregularColor(); return@ColorPreference } },
			defaultColor = defaultIrregularOutlineColor,
			defaultColorLabel = stringResource(id = R.string.feature_settings_preferences_default_color)
		)

		SwitchPreference(
			title = stringResource(R.string.feature_settings_preference_lesson_outline_cancelled_enable),
			summary = stringResource(R.string.feature_settings_preference_lesson_outline_cancelled_enable_desc),
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { if (it.hasLessonOutlineCancelledEnable()) it.lessonOutlineCancelledEnable else true },
			onValueChange = { lessonOutlineCancelledEnable = it }
		)

		SwitchPreference(
			title = stringResource(R.string.feature_settings_preference_lesson_cancelled_glow_enable),
			summary = stringResource(R.string.feature_settings_preference_lesson_cancelled_glow_enable_desc),
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { if (it.hasLessonCancelledGlowEnable()) it.lessonCancelledGlowEnable else true },
			onValueChange = { lessonCancelledGlowEnable = it }
		)

		SwitchPreference(
			title = stringResource(R.string.feature_settings_preference_lesson_cancelled_crossout_enable),
			summary = stringResource(R.string.feature_settings_preference_lesson_cancelled_crossout_enable_desc),
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { if (it.hasLessonCancelledCrossOutEnable()) it.lessonCancelledCrossOutEnable else true },
			onValueChange = { lessonCancelledCrossOutEnable = it }
		)

		ColorPreference(
			title = stringResource(R.string.feature_settings_preference_lesson_outline_cancelled_color),
			enabledCondition = {
				val outline = if (it.hasLessonOutlineCancelledEnable()) it.lessonOutlineCancelledEnable else true
				val glow = if (it.hasLessonCancelledGlowEnable()) it.lessonCancelledGlowEnable else true
				outline || glow
			},
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.lessonOutlineCancelledColor.withDefault(it.hasLessonOutlineCancelledColor(), defaultCancelledOutlineColor.toArgb()) },
			onValueChange = { lessonOutlineCancelledColor = it ?: run { clearLessonOutlineCancelledColor(); return@ColorPreference } },
			defaultColor = defaultCancelledOutlineColor,
			defaultColorLabel = stringResource(id = R.string.feature_settings_preferences_default_color)
		)
	}
}
