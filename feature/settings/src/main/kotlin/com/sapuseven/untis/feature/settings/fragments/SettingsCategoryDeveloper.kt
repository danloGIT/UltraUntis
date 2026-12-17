package com.sapuseven.untis.feature.settings.fragments

import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraHaptic
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.UltraSwitchPreference
import com.sapuseven.untis.core.ui.common.rememberUltraHaptics
import com.sapuseven.untis.core.ui.common.ultraButtonEdgeGlow
import com.sapuseven.untis.core.ui.common.ultraPressScale
import com.sapuseven.untis.core.ui.dev.DeveloperStressCoordinator
import com.sapuseven.untis.core.ui.preferences.Preference
import com.sapuseven.untis.core.ui.preferences.PreferenceGroup
import com.sapuseven.untis.core.ui.preferences.SliderPreference
import com.sapuseven.untis.core.ui.preferences.SwitchPreference
import com.sapuseven.untis.feature.settings.R
import com.sapuseven.untis.feature.settings.SettingsViewModel
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsCategoryDeveloper(
	viewModel: SettingsViewModel,
	onLaunchTimetableStressTest: () -> Unit,
	onLaunchInfoCenterStressTest: () -> Unit,
	onRestartWelcome: () -> Unit = {},
) {
	val context = LocalContext.current
	val isDark = LocalIsDarkTheme.current
	val performHaptic = rememberUltraHaptics()
	val devState by DeveloperStressCoordinator.state.collectAsStateWithLifecycle()
	val demoMode by viewModel.demoModeEnabled.collectAsStateWithLifecycle()
	val benchmarkTier by viewModel.performanceBenchmarkTier.collectAsStateWithLifecycle()
	val fakeUserCount by viewModel.fakeUserCount.collectAsStateWithLifecycle()
	val totalUserCount by viewModel.totalUserCount.collectAsStateWithLifecycle()
	var showUltraGlassBenchmark by remember { mutableStateOf(false) }
	var fakeUserCountInput by remember { mutableStateOf("5") }

	PreferenceGroup("Scroll-Jank Stress Tests") {
		UltraSwitchPreference(
			title = "Live FPS & Frame-Time HUD",
			summary = "Floating telemetry pill across screens (FPS, avg ms, p95 ms, jank count)",
			checked = devState.showFpsOverlay,
			onCheckedChange = { enabled ->
				performHaptic(if (enabled) UltraHaptic.ToggleOn else UltraHaptic.ToggleOff)
				DeveloperStressCoordinator.setFpsOverlayEnabled(enabled)
			},
		)

		Preference(
			title = "Run Timetable Fling Stress Test",
			summary = "Opens Timetable and drives rapid horizontal week + vertical grid fling loops with live FPS monitoring",
			onClick = {
				performHaptic(UltraHaptic.Confirm)
				DeveloperStressCoordinator.startTimetableStressTest()
				onLaunchTimetableStressTest()
			},
		)

		Preference(
			title = "Run Info Center Scroll Stress Test",
			summary = "Opens Info Center and drives rapid vertical card fling loops with live FPS monitoring",
			onClick = {
				performHaptic(UltraHaptic.Confirm)
				DeveloperStressCoordinator.startInfoCenterStressTest()
				onLaunchInfoCenterStressTest()
			},
		)

		Preference(
			title = "Run Ultra Glass Benchmark",
			summary = "Unfrosted liquid Ultra Glass, Dynamic Blur, interactive animations & auto-tuning" +
				(benchmarkTier?.let { " • Auto-Tuned: $it" } ?: ""),
			onClick = {
				performHaptic(UltraHaptic.Confirm)
				showUltraGlassBenchmark = true
			},
		)

		Preference(
			title = "Timetable Reset Tester",
			summary = "Opens Timetable in test mode — tap any lesson to preview its ease-in/out rounded blur refresh",
			onClick = {
				performHaptic(UltraHaptic.Confirm)
				DeveloperStressCoordinator.setTimetableResetTesterActive(true)
				onLaunchTimetableStressTest()
			},
		)

		devState.lastSummary?.let { summary ->
			Column(
				verticalArrangement = Arrangement.spacedBy(4.dp),
				modifier = Modifier
					.fillMaxWidth()
					.padding(horizontal = 16.dp, vertical = 12.dp)
					.clip(SquircleShape(12.dp))
					.background(UltraPalette.raised(isDark))
					.border(1.dp, UltraPalette.hairline(isDark), SquircleShape(12.dp))
					.padding(12.dp),
			) {
				Text(
					text = "Last Run • ${summary.target.label}",
					fontSize = 13.sp,
					fontWeight = FontWeight.SemiBold,
					color = MiuixTheme.colorScheme.primary,
				)
				Text(
					text = String.format(
						Locale.US,
						"Avg %.1f FPS  •  Min %.1f FPS  •  p95 %.1f ms\nFrames: %d  •  Jank (>18ms): %d",
						summary.avgFps,
						summary.minFps,
						summary.p95FrameMs,
						summary.totalFrames,
						summary.jankFrames,
					),
					style = TextStyle(
						fontFamily = FontFamily.Monospace,
						fontSize = 12.sp,
						lineHeight = 18.sp,
						fontFeatureSettings = "tnum",
					),
					color = UltraPalette.textPrimary(isDark),
				)
			}
		}
	}

	Spacer(Modifier.height(4.dp))

	PreferenceGroup("Demo / Screenshot Mode") {
		UltraSwitchPreference(
			title = "Demo / Screenshot Mode",
			summary = "Masks student name, class, teachers, and rooms across UI with German placeholder data (Max Mustermann, 10a, Hr. Müller, Raum 204)",
			checked = demoMode,
			onCheckedChange = { enabled ->
				performHaptic(if (enabled) UltraHaptic.ToggleOn else UltraHaptic.ToggleOff)
				viewModel.setDemoModeEnabled(enabled)
			},
		)
	}

	Spacer(Modifier.height(4.dp))

	PreferenceGroup(stringResource(id = R.string.feature_settings_developer_onboarding_group)) {
		Preference(
			title = stringResource(id = R.string.feature_settings_developer_restart_welcome),
			summary = stringResource(id = R.string.feature_settings_developer_restart_welcome_desc),
			onClick = {
				performHaptic(UltraHaptic.Confirm)
				viewModel.resetOnboardingCompleted()
				onRestartWelcome()
			},
		)
	}

	Spacer(Modifier.height(4.dp))

	PreferenceGroup("Test Users Generator") {
		Column(
			verticalArrangement = Arrangement.spacedBy(10.dp),
			modifier = Modifier
				.fillMaxWidth()
				.padding(horizontal = 16.dp, vertical = 12.dp),
		) {
			Text(
				text = "$fakeUserCount fake • $totalUserCount total profiles (for testing User List & Profile Switcher)",
				fontSize = 12.5.sp,
				color = UltraPalette.textSecondary(isDark),
			)
			Row(
				verticalAlignment = Alignment.CenterVertically,
				horizontalArrangement = Arrangement.spacedBy(8.dp),
				modifier = Modifier.fillMaxWidth(),
			) {
				TextField(
					value = fakeUserCountInput,
					onValueChange = { raw ->
						fakeUserCountInput = raw.filter { it.isDigit() }.take(3)
					},
					label = "Count (1–100)",
					useLabelAsPlaceholder = true,
					singleLine = true,
					keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
					modifier = Modifier.weight(1f),
				)
				StressPresetChip(
					label = "Add Fake Users",
					onClick = {
						val count = fakeUserCountInput.toIntOrNull()?.coerceIn(1, 100) ?: 5
						fakeUserCountInput = count.toString()
						performHaptic(UltraHaptic.Confirm)
						viewModel.addFakeUsers(count) { added ->
							Toast.makeText(context, "Added $added fake test user(s)", Toast.LENGTH_SHORT).show()
						}
					},
				)
			}
			FlowRow(
				horizontalArrangement = Arrangement.spacedBy(8.dp),
				verticalArrangement = Arrangement.spacedBy(8.dp),
				modifier = Modifier.fillMaxWidth(),
			) {
				listOf(1, 5, 10, 25).forEach { preset ->
					StressPresetChip(
						label = "+$preset",
						onClick = {
							fakeUserCountInput = preset.toString()
							performHaptic(UltraHaptic.Tap)
							viewModel.addFakeUsers(preset) { added ->
								Toast.makeText(context, "Added $added fake test user(s)", Toast.LENGTH_SHORT).show()
							}
						},
					)
				}
				if (fakeUserCount > 0) {
					StressPresetChip(
						label = "Remove Fake ($fakeUserCount)",
						onClick = {
							performHaptic(UltraHaptic.Tap)
							viewModel.clearFakeUsers { removed ->
								Toast.makeText(context, "Removed $removed fake test user(s)", Toast.LENGTH_SHORT).show()
							}
						},
					)
				}
			}
		}
	}

	Spacer(Modifier.height(4.dp))

	PreferenceGroup("Live Rendering Stress Toggles") {
		FlowRow(
			horizontalArrangement = Arrangement.spacedBy(8.dp),
			verticalArrangement = Arrangement.spacedBy(8.dp),
			modifier = Modifier
				.fillMaxWidth()
				.padding(horizontal = 16.dp, vertical = 12.dp),
		) {
			StressPresetChip(
				label = "Max Render Load",
				onClick = {
					performHaptic(UltraHaptic.Confirm)
					viewModel.applyRenderingPreset(
						ultraGlassEnabled = true,
						ultraGlassBlurDp = 28f,
						dynamicBlurEnabled = true,
						dynamicBlurIntensityDp = 28f,
						outlinesEnabled = true,
						cancelledGlowEnabled = true,
						sharedTransitionsEnabled = true,
						outlineWidthPx = 8,
						renderScale = 1.0f,
					)
					Toast.makeText(context, "Applied Max GPU Render Load", Toast.LENGTH_SHORT).show()
				},
			)
			StressPresetChip(
				label = "0 dp Glass + Dyn Blur",
				onClick = {
					performHaptic(UltraHaptic.Tap)
					viewModel.applyRenderingPreset(
						ultraGlassEnabled = true,
						ultraGlassBlurDp = 0f,
						dynamicBlurEnabled = true,
						dynamicBlurIntensityDp = 16f,
						outlinesEnabled = true,
						cancelledGlowEnabled = true,
						sharedTransitionsEnabled = true,
					)
					Toast.makeText(context, "Ultra Glass 0 dp + Dynamic Blur 16 dp", Toast.LENGTH_SHORT).show()
				},
			)
			StressPresetChip(
				label = "Minimal GPU",
				onClick = {
					performHaptic(UltraHaptic.Tap)
					viewModel.applyRenderingPreset(
						ultraGlassEnabled = false,
						ultraGlassBlurDp = 0f,
						dynamicBlurEnabled = false,
						dynamicBlurIntensityDp = 0f,
						outlinesEnabled = false,
						cancelledGlowEnabled = false,
						sharedTransitionsEnabled = false,
					)
					Toast.makeText(context, "Applied Minimal GPU Baseline", Toast.LENGTH_SHORT).show()
				},
			)
		}

		SwitchPreference(
			title = stringResource(id = R.string.feature_settings_preference_liquid_glass_enable),
			summary = stringResource(id = R.string.feature_settings_preference_liquid_glass_enable_desc),
			settingsDataSource = viewModel.globalSettingsDataSource,
			value = { it.liquidGlassEnable },
			onValueChange = { liquidGlassEnable = it },
		)

		SliderPreference(
			valueRange = 0f..28f,
			steps = 27,
			title = stringResource(id = R.string.feature_settings_preference_liquid_glass_blur),
			summary = "Ultra Glass frosted blur intensity (independent of Dynamic Blur)",
			showSeekBarValue = true,
			unit = " dp",
			defaultValue = 14f,
			enabledCondition = { it.liquidGlassEnable },
			settingsDataSource = viewModel.globalSettingsDataSource,
			value = { (if (it.hasLiquidGlassBlur()) it.liquidGlassBlur else 14f).coerceIn(0f, 28f) },
			onValueChange = { liquidGlassBlur = it.coerceIn(0f, 28f) },
		)

		SliderPreference(
			valueRange = 35f..100f,
			steps = 12,
			title = "Ultra Glass Render Quality",
			summary = "Backdrop resolution scale (auto-tuned by benchmark; 100% = native full resolution)",
			showSeekBarValue = true,
			unit = "%",
			defaultValue = 100f,
			enabledCondition = { it.liquidGlassEnable || (if (it.hasDynamicBlurEnable()) it.dynamicBlurEnable else true) },
			settingsDataSource = viewModel.globalSettingsDataSource,
			value = { ((if (it.hasLiquidGlassRenderScale()) it.liquidGlassRenderScale else 1.0f).coerceIn(0.35f, 1.0f) * 100f) },
			onValueChange = { liquidGlassRenderScale = (it / 100f).coerceIn(0.35f, 1.0f) },
		)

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

		SwitchPreference(
			title = stringResource(id = R.string.feature_settings_preference_lesson_outline_exam_enable),
			summary = stringResource(id = R.string.feature_settings_preference_lesson_outline_exam_enable_desc),
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { if (it.hasLessonOutlineExamEnable()) it.lessonOutlineExamEnable else true },
			onValueChange = { lessonOutlineExamEnable = it },
		)

		SwitchPreference(
			title = stringResource(id = R.string.feature_settings_preference_lesson_outline_irregular_enable),
			summary = stringResource(id = R.string.feature_settings_preference_lesson_outline_irregular_enable_desc),
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { if (it.hasLessonOutlineIrregularEnable()) it.lessonOutlineIrregularEnable else true },
			onValueChange = { lessonOutlineIrregularEnable = it },
		)

		SwitchPreference(
			title = stringResource(id = R.string.feature_settings_preference_lesson_outline_cancelled_enable),
			summary = stringResource(id = R.string.feature_settings_preference_lesson_outline_cancelled_enable_desc),
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { if (it.hasLessonOutlineCancelledEnable()) it.lessonOutlineCancelledEnable else true },
			onValueChange = { lessonOutlineCancelledEnable = it },
		)

		SwitchPreference(
			title = stringResource(id = R.string.feature_settings_preference_lesson_cancelled_glow_enable),
			summary = stringResource(id = R.string.feature_settings_preference_lesson_cancelled_glow_enable_desc),
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { if (it.hasLessonCancelledGlowEnable()) it.lessonCancelledGlowEnable else true },
			onValueChange = { lessonCancelledGlowEnable = it },
		)

		SliderPreference(
			valueRange = 2f..10f,
			steps = 7,
			title = stringResource(id = R.string.feature_settings_preference_lesson_outline_width),
			summary = stringResource(id = R.string.feature_settings_preference_lesson_outline_width_desc),
			showSeekBarValue = true,
			unit = " px",
			defaultValue = 5f,
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { (if (it.hasLessonOutlineWidthPx()) it.lessonOutlineWidthPx.toFloat() else 5f).coerceIn(2f, 10f) },
			onValueChange = { lessonOutlineWidthPx = it.toInt().coerceIn(2, 10) },
		)

		SwitchPreference(
			title = stringResource(id = R.string.feature_settings_preference_shared_transitions_enable),
			summary = stringResource(id = R.string.feature_settings_preference_shared_transitions_enable_desc),
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { if (it.hasEnableSharedTransitions()) it.enableSharedTransitions else true },
			onValueChange = { enableSharedTransitions = it },
		)

		SwitchPreference(
			title = stringResource(id = R.string.feature_settings_preference_fast_animations_enable),
			summary = stringResource(id = R.string.feature_settings_preference_fast_animations_enable_desc),
			settingsDataSource = viewModel.globalSettingsDataSource,
			value = { it.fastAnimations },
			onValueChange = { fastAnimations = it },
		)

		if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
			Preference(
				title = "Hardware Blur Note",
				summary = "Real-time RenderEffect blur requires Android 12 (API 31+); fallback scrims are active on this API level.",
			)
		}
	}

	UltraGlassBenchmarkOverlay(
		show = showUltraGlassBenchmark,
		currentTierLabel = benchmarkTier,
		onApplyRecommendation = { rec ->
			viewModel.applyPerformanceRecommendation(rec)
			Toast.makeText(context, rec.summary, Toast.LENGTH_LONG).show()
		},
		onDismiss = { showUltraGlassBenchmark = false },
	)
}

@Composable
private fun StressPresetChip(
	label: String,
	onClick: () -> Unit,
) {
	val isDark = LocalIsDarkTheme.current
	val shape = remember { SquircleShape(10.dp) }
	val interactionSource = remember { MutableInteractionSource() }
	Text(
		text = label,
		fontSize = 12.sp,
		fontWeight = FontWeight.SemiBold,
		color = MiuixTheme.colorScheme.primary,
		modifier = Modifier
			.ultraPressScale(interactionSource, pressedScale = 0.94f)
			.clip(shape)
			.background(MiuixTheme.colorScheme.primary.copy(alpha = 0.14f))
			.ultraButtonEdgeGlow(
				shape = shape,
				glowColor = MiuixTheme.colorScheme.primary,
				isDark = isDark,
				intensity = 0.72f,
			)
			.clickable(
				interactionSource = interactionSource,
				indication = LocalIndication.current,
				onClick = onClick,
			)
			.padding(horizontal = 11.dp, vertical = 7.dp),
	)
}
