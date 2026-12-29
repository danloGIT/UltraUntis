package com.sapuseven.untis.feature.settings.fragments

import android.os.Build
import com.sapuseven.untis.core.ui.common.LocalUltraToast
import com.sapuseven.untis.core.ui.common.UltraToastTone
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sapuseven.untis.core.datastore.model.DarkTheme
import com.sapuseven.untis.core.ui.R as CoreUiR
import com.sapuseven.untis.core.ui.branding.AppBrand
import com.sapuseven.untis.core.ui.branding.AppIdentityManager
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.LocalAnimationSpeedScale
import com.sapuseven.untis.core.ui.common.MainNavTab
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraBottomSheet
import com.sapuseven.untis.core.ui.common.UltraGlassIconButton
import com.sapuseven.untis.core.ui.common.UltraHaptic
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.UltraSwitchPreference
import com.sapuseven.untis.core.ui.common.moveMainNavTab
import com.sapuseven.untis.core.ui.common.parseMainNavBarOrder
import com.sapuseven.untis.core.ui.common.rememberUltraHaptics
import com.sapuseven.untis.core.ui.common.serializeMainNavBarOrder
import com.sapuseven.untis.core.ui.common.ultraPressScale
import com.sapuseven.untis.core.ui.common.ultraTween
import com.sapuseven.untis.core.ui.preferences.AnimatedPreferenceVisibility
import com.sapuseven.untis.core.ui.preferences.ColorPreference
import com.sapuseven.untis.core.ui.preferences.Preference
import com.sapuseven.untis.core.ui.preferences.PreferenceGroup
import com.sapuseven.untis.core.ui.preferences.SegmentedControlPreference
import com.sapuseven.untis.core.ui.preferences.SliderPreference
import com.sapuseven.untis.core.ui.preferences.SwitchPreference
import com.sapuseven.untis.feature.settings.R
import com.sapuseven.untis.feature.settings.SettingsViewModel
import com.sapuseven.untis.feature.settings.util.withDefault
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Ok
import top.yukonga.miuix.kmp.icon.glass.ChevronForward
import top.yukonga.miuix.kmp.icon.glass.Date
import top.yukonga.miuix.kmp.icon.glass.Search
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun SettingsCategoryStyling(viewModel: SettingsViewModel) {
	val context = LocalContext.current
	val isDark = LocalIsDarkTheme.current
	val performHaptic = rememberUltraHaptics()
	val speedScale = LocalAnimationSpeedScale.current
	val scope = rememberCoroutineScope()
	val ultraToast = LocalUltraToast.current

	val globalSettings by viewModel.globalSettingsDataSource.getSettings().collectAsStateWithLifecycle(initialValue = null)
	val userSettings by viewModel.userSettingsDataSource.getSettings().collectAsStateWithLifecycle(initialValue = null)

	val disguiseAsUntis = globalSettings?.disguiseAsUntis ?: false
	val untisLogoVariant = if (globalSettings?.hasUntisLogoVariant() == true) globalSettings!!.untisLogoVariant else 2
	val currentBrand = AppBrand.fromSettings(disguiseAsUntis, untisLogoVariant)
	val defaultThemeColor = currentBrand.defaultThemeColor

	val darkTheme = userSettings?.darkTheme ?: DarkTheme.AUTO
	val useSystemThemeColor = userSettings?.useSystemThemeColor ?: false
	val ultraGlassEnabled = globalSettings?.liquidGlassEnable ?: true
	val dynamicBlurEnabled = globalSettings?.let { if (it.hasDynamicBlurEnable()) it.dynamicBlurEnable else true } ?: true
	val navBarShowFreeRooms = globalSettings?.let { if (it.hasNavBarShowFreeRooms()) it.navBarShowFreeRooms else false } ?: false
	val navBarOrder = remember(globalSettings) {
		parseMainNavBarOrder(globalSettings?.let { if (it.hasNavBarOrder()) it.navBarOrder else null })
	}
	val activeNavBarTabs = remember(navBarOrder, navBarShowFreeRooms) {
		navBarOrder.filter { it != MainNavTab.FREE_ROOMS || navBarShowFreeRooms }
	}
	var showNavBarReorderSheet by remember { mutableStateOf(false) }

	PreferenceGroup(stringResource(R.string.feature_settings_group_theme)) {
		SegmentedControlPreference(
			title = stringResource(R.string.feature_settings_preference_dark_theme),
			leadingContent = {
				Icon(
					painter = painterResource(R.drawable.settings_timetable_brightness_medium),
					contentDescription = null,
					tint = Color(0xFFFF9F0A),
				)
			},
			options = listOf(
				DarkTheme.AUTO.number.toString() to stringResource(R.string.feature_settings_theme_system),
				DarkTheme.LIGHT.number.toString() to stringResource(R.string.feature_settings_theme_light),
				DarkTheme.DARK.number.toString() to stringResource(R.string.feature_settings_theme_dark),
			),
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { it.darkTheme.number.toString() },
			onValueChange = { this.darkTheme = DarkTheme.forNumber(it.toInt()) ?: DarkTheme.AUTO },
		)

		AnimatedPreferenceVisibility(visible = darkTheme != DarkTheme.LIGHT) {
			SwitchPreference(
				title = stringResource(R.string.feature_settings_pref_oled_black),
				summary = stringResource(R.string.feature_settings_pref_oled_black_desc),
				leadingContent = {
					Icon(
						painter = painterResource(R.drawable.settings_timetable_format_oled),
						contentDescription = null,
						tint = Color(0xFF7C4DFF),
					)
				},
				settingsDataSource = viewModel.userSettingsDataSource,
				value = { it.darkThemeOled },
				onValueChange = { darkThemeOled = it },
			)
		}

		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
			SwitchPreference(
				title = stringResource(id = R.string.feature_settings_preference_theme_color_dynamic),
				summary = stringResource(R.string.feature_settings_pref_dynamic_color_desc),
				settingsDataSource = viewModel.userSettingsDataSource,
				value = { it.useSystemThemeColor },
				onValueChange = { enabled ->
					this.useSystemThemeColor = enabled
					if (enabled) clearThemeColor()
				},
			)
		}

		AnimatedPreferenceVisibility(visible = !useSystemThemeColor || Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
			ColorPreference(
				title = stringResource(R.string.feature_settings_pref_accent_color),
				leadingContent = {
					Icon(
						painter = painterResource(R.drawable.settings_timetable_format_paint),
						contentDescription = null,
						tint = Color(0xFFFF4F79),
					)
				},
				settingsDataSource = viewModel.userSettingsDataSource,
				value = { it.themeColor.withDefault(it.hasThemeColor(), defaultThemeColor.toArgb()) },
				onValueChange = {
					this.useSystemThemeColor = false
					if (it == null) clearThemeColor() else themeColor = it
				},
				defaultColor = defaultThemeColor,
				defaultColorLabel = stringResource(id = R.string.feature_settings_preferences_theme_color_untis_default),
			)
		}
	}

	PreferenceGroup(stringResource(R.string.feature_settings_group_glass_blur)) {
		SwitchPreference(
			title = stringResource(R.string.feature_settings_pref_ultra_glass_surfaces),
			summary = stringResource(R.string.feature_settings_pref_ultra_glass_surfaces_desc),
			settingsDataSource = viewModel.globalSettingsDataSource,
			value = { it.liquidGlassEnable },
			onValueChange = { liquidGlassEnable = it },
		)

		AnimatedPreferenceVisibility(visible = ultraGlassEnabled) {
			SliderPreference(
				valueRange = 0f..28f,
				steps = 27,
				title = stringResource(id = R.string.feature_settings_preference_liquid_glass_blur),
				summary = stringResource(R.string.feature_settings_pref_ultra_glass_blur_desc),
				showSeekBarValue = true,
				unit = " dp",
				defaultValue = 5f,
				settingsDataSource = viewModel.globalSettingsDataSource,
				value = { (if (it.hasLiquidGlassBlur()) it.liquidGlassBlur else 5f).coerceIn(0f, 28f) },
				onValueChange = { liquidGlassBlur = it.coerceIn(0f, 28f) },
			)
		}

		SwitchPreference(
			title = stringResource(R.string.feature_settings_pref_edge_blur),
			summary = stringResource(R.string.feature_settings_pref_edge_blur_desc),
			settingsDataSource = viewModel.globalSettingsDataSource,
			value = { if (it.hasDynamicBlurEnable()) it.dynamicBlurEnable else true },
			onValueChange = { dynamicBlurEnable = it },
		)

		AnimatedPreferenceVisibility(visible = dynamicBlurEnabled) {
			SliderPreference(
				valueRange = 0f..28f,
				steps = 27,
				title = stringResource(R.string.feature_settings_pref_edge_blur_strength),
				showSeekBarValue = true,
				unit = " dp",
				defaultValue = 20f,
				settingsDataSource = viewModel.globalSettingsDataSource,
				value = { (if (it.hasDynamicBlurIntensity()) it.dynamicBlurIntensity else 20f).coerceIn(0f, 28f) },
				onValueChange = { dynamicBlurIntensity = it.coerceIn(0f, 28f) },
			)
		}

		SwitchPreference(
			title = stringResource(id = R.string.feature_settings_preference_soft_outer_ring),
			summary = stringResource(id = R.string.feature_settings_preference_soft_outer_ring_desc),
			settingsDataSource = viewModel.globalSettingsDataSource,
			value = { if (it.hasSoftOuterRingStyle()) it.softOuterRingStyle else false },
			onValueChange = { softOuterRingStyle = it },
		)
	}

	PreferenceGroup(stringResource(R.string.feature_settings_group_navbar)) {
		SwitchPreference(
			title = stringResource(R.string.feature_settings_pref_pin_free_rooms),
			summary = stringResource(R.string.feature_settings_pref_pin_free_rooms_desc),
			settingsDataSource = viewModel.globalSettingsDataSource,
			value = { if (it.hasNavBarShowFreeRooms()) it.navBarShowFreeRooms else false },
			onValueChange = { this.navBarShowFreeRooms = it },
		)

		val labelTimetable = stringResource(id = R.string.feature_settings_preference_navbar_tab_timetable)
		val labelInfoCenter = stringResource(id = R.string.feature_settings_preference_navbar_tab_infocenter)
		val labelFreeRooms = stringResource(id = R.string.feature_settings_preference_navbar_tab_freerooms)
		val labelSettings = stringResource(id = R.string.feature_settings_preference_navbar_tab_settings)
		fun tabLabel(tab: MainNavTab): String = when (tab) {
			MainNavTab.TIMETABLE -> labelTimetable
			MainNavTab.INFO_CENTER -> labelInfoCenter
			MainNavTab.FREE_ROOMS -> labelFreeRooms
			MainNavTab.SETTINGS -> labelSettings
		}

		Preference(
			title = stringResource(R.string.feature_settings_pref_reorder_tabs),
			summary = activeNavBarTabs.joinToString(" · ") { tabLabel(it) },
			onClick = { showNavBarReorderSheet = true },
		)
	}

	if (showNavBarReorderSheet) {
		val labelTimetable = stringResource(id = R.string.feature_settings_preference_navbar_tab_timetable)
		val labelInfoCenter = stringResource(id = R.string.feature_settings_preference_navbar_tab_infocenter)
		val labelFreeRooms = stringResource(id = R.string.feature_settings_preference_navbar_tab_freerooms)
		val labelSettings = stringResource(id = R.string.feature_settings_preference_navbar_tab_settings)
		fun tabLabel(tab: MainNavTab): String = when (tab) {
			MainNavTab.TIMETABLE -> labelTimetable
			MainNavTab.INFO_CENTER -> labelInfoCenter
			MainNavTab.FREE_ROOMS -> labelFreeRooms
			MainNavTab.SETTINGS -> labelSettings
		}

		UltraBottomSheet(
			show = true,
			title = stringResource(R.string.feature_settings_pref_reorder_tabs),
			showEdgeBlur = false,
			onDismissRequest = { showNavBarReorderSheet = false },
		) {
			Column(
				verticalArrangement = Arrangement.spacedBy(8.dp),
				modifier = Modifier
					.fillMaxWidth()
					.padding(top = 4.dp, bottom = 16.dp),
			) {
				LazyColumn(
					verticalArrangement = Arrangement.spacedBy(8.dp),
					modifier = Modifier
						.fillMaxWidth()
						.heightIn(max = 320.dp),
				) {
					itemsIndexed(activeNavBarTabs, key = { _, tab -> tab.id }) { idx, tab ->
						val rowShape = SquircleShape(14.dp)
						Row(
							verticalAlignment = Alignment.CenterVertically,
							horizontalArrangement = Arrangement.spacedBy(12.dp),
							modifier = Modifier
								.fillMaxWidth()
								.animateItem()
								.clip(rowShape)
								.background(UltraPalette.raised(isDark).copy(alpha = if (isDark) 0.72f else 0.90f))
								.border(1.dp, UltraPalette.hairline(isDark), rowShape)
								.padding(horizontal = 12.dp, vertical = 10.dp),
						) {
							Box(
								contentAlignment = Alignment.Center,
								modifier = Modifier.size(24.dp),
							) {
								when (tab) {
									MainNavTab.TIMETABLE -> Icon(
										imageVector = MiuixIcons.Glass.Date,
										contentDescription = null,
										tint = MiuixTheme.colorScheme.primary,
										modifier = Modifier.size(20.dp),
									)
									MainNavTab.INFO_CENTER -> Icon(
										painter = painterResource(id = R.drawable.feature_settings_info),
										contentDescription = null,
										tint = MiuixTheme.colorScheme.primary,
										modifier = Modifier.size(20.dp),
									)
									MainNavTab.FREE_ROOMS -> Icon(
										imageVector = MiuixIcons.Glass.Search,
										contentDescription = null,
										tint = MiuixTheme.colorScheme.primary,
										modifier = Modifier.size(20.dp),
									)
									MainNavTab.SETTINGS -> Icon(
										painter = painterResource(id = R.drawable.feature_settings_general),
										contentDescription = null,
										tint = MiuixTheme.colorScheme.primary,
										modifier = Modifier.size(20.dp),
									)
								}
							}
							Text(
								text = tabLabel(tab),
								fontSize = 15.sp,
								fontWeight = FontWeight.Medium,
								color = UltraPalette.textPrimary(isDark),
								modifier = Modifier.weight(1f),
							)
							UltraGlassIconButton(
								onClick = {
									if (idx > 0) {
										performHaptic(UltraHaptic.Tick)
										val nextOrder = moveMainNavTab(navBarOrder, tab, -1, navBarShowFreeRooms)
										scope.launch {
											viewModel.globalSettingsDataSource.updateSettings {
												this.navBarOrder = serializeMainNavBarOrder(nextOrder)
											}
										}
									}
								},
							) {
								Icon(
									imageVector = MiuixIcons.Glass.ChevronForward,
									contentDescription = null,
									tint = if (idx > 0) UltraPalette.textPrimary(isDark) else UltraPalette.textMuted(isDark).copy(alpha = 0.4f),
									modifier = Modifier
										.size(16.dp)
										.graphicsLayer { rotationZ = -90f },
								)
							}
							UltraGlassIconButton(
								onClick = {
									if (idx < activeNavBarTabs.lastIndex) {
										performHaptic(UltraHaptic.Tick)
										val nextOrder = moveMainNavTab(navBarOrder, tab, 1, navBarShowFreeRooms)
										scope.launch {
											viewModel.globalSettingsDataSource.updateSettings {
												this.navBarOrder = serializeMainNavBarOrder(nextOrder)
											}
										}
									}
								},
							) {
								Icon(
									imageVector = MiuixIcons.Glass.ChevronForward,
									contentDescription = null,
									tint = if (idx < activeNavBarTabs.lastIndex) UltraPalette.textPrimary(isDark) else UltraPalette.textMuted(isDark).copy(alpha = 0.4f),
									modifier = Modifier
										.size(16.dp)
										.graphicsLayer { rotationZ = 90f },
								)
							}
						}
					}
				}

				Row(
					horizontalArrangement = Arrangement.spacedBy(8.dp),
					modifier = Modifier
						.fillMaxWidth()
						.padding(top = 4.dp),
				) {
					TextButton(
						text = stringResource(id = R.string.feature_settings_preference_navbar_reorder_reset),
						colors = ButtonDefaults.textButtonColors(),
						onClick = {
							performHaptic(UltraHaptic.Tap)
							scope.launch {
								viewModel.globalSettingsDataSource.updateSettings {
									this.navBarOrder = serializeMainNavBarOrder(MainNavTab.defaultOrder)
								}
							}
						},
						modifier = Modifier.weight(1f),
					)
					TextButton(
						text = stringResource(R.string.feature_settings_action_done),
						colors = ButtonDefaults.textButtonColorsPrimary(),
						onClick = { showNavBarReorderSheet = false },
						modifier = Modifier.weight(1f),
					)
				}
			}
		}
	}

	PreferenceGroup(stringResource(id = R.string.feature_settings_category_app_identity)) {
		UltraSwitchPreference(
			title = stringResource(id = R.string.feature_settings_preference_disguise_as_untis),
			summary = stringResource(R.string.feature_settings_pref_disguise_untis_desc),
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
				ultraToast?.show(
					context.getString(msgRes),
					tone = UltraToastTone.Success,
					longDuration = true,
				)
			},
		)

		AnimatedPreferenceVisibility(visible = disguiseAsUntis) {
			val classicLabel = stringResource(R.string.feature_settings_logo_classic)
			val sunburstLabel = stringResource(R.string.feature_settings_logo_sunburst)
			val aubergineLabel = stringResource(R.string.feature_settings_logo_aubergine)
			val variants = remember(classicLabel, sunburstLabel, aubergineLabel) {
				listOf(
					Triple(AppBrand.OFFICIAL_UNTIS_CLASSIC, CoreUiR.drawable.ic_brand_untis_classic_icon, classicLabel),
					Triple(AppBrand.OFFICIAL_UNTIS_SUNBURST, CoreUiR.drawable.ic_brand_untis_sunburst_icon, sunburstLabel),
					Triple(AppBrand.OFFICIAL_UNTIS, CoreUiR.drawable.ic_brand_untis_aubergine_icon, aubergineLabel),
				)
			}
			val activeIndex = untisLogoVariant.coerceIn(0, 2)
			Column(
				verticalArrangement = Arrangement.spacedBy(8.dp),
				modifier = Modifier
					.fillMaxWidth()
					.padding(horizontal = 16.dp, vertical = 10.dp),
			) {
				Text(
					text = stringResource(R.string.feature_settings_pref_untis_logo_style),
					fontSize = 13.5.sp,
					fontWeight = FontWeight.Medium,
					color = UltraPalette.textSecondary(isDark),
				)
				Row(
					horizontalArrangement = Arrangement.spacedBy(8.dp),
					modifier = Modifier.fillMaxWidth(),
				) {
					variants.forEachIndexed { index, (brand, iconRes, label) ->
						val isSelected = index == activeIndex
						val cardShape = SquircleShape(14.dp)
						val cardInteraction = remember { MutableInteractionSource() }
						val cardBg by animateColorAsState(
							targetValue = if (isSelected) {
								brand.defaultThemeColor.copy(alpha = if (isDark) 0.18f else 0.11f)
							} else {
								UltraPalette.raised(isDark).copy(alpha = if (isDark) 0.65f else 0.85f)
							},
							animationSpec = ultraTween(180, speedScale),
							label = "logoCardBg$index",
						)
						val borderColor by animateColorAsState(
							targetValue = if (isSelected) brand.defaultThemeColor else UltraPalette.hairline(isDark),
							animationSpec = ultraTween(180, speedScale),
							label = "logoCardBorder$index",
						)
						Column(
							horizontalAlignment = Alignment.CenterHorizontally,
							verticalArrangement = Arrangement.spacedBy(6.dp),
							modifier = Modifier
								.weight(1f)
								.ultraPressScale(cardInteraction, pressedScale = 0.96f, bouncy = false)
								.clip(cardShape)
								.background(cardBg)
								.border(if (isSelected) 1.5.dp else 0.75.dp, borderColor, cardShape)
								.clickable(
									interactionSource = cardInteraction,
									indication = LocalIndication.current,
								) {
									if (!isSelected) {
										performHaptic(UltraHaptic.Confirm)
										scope.launch {
											viewModel.globalSettingsDataSource.updateSettings {
												this.untisLogoVariant = index
											}
											AppIdentityManager.applyBrand(context, brand)
											viewModel.setBrandThemeColor(brand.defaultThemeColor.toArgb())
											ultraToast?.show(
												context.getString(R.string.feature_settings_toast_identity_switched_untis),
												tone = UltraToastTone.Success,
												longDuration = true,
											)
										}
									}
								}
								.padding(horizontal = 8.dp, vertical = 10.dp),
						) {
							Box {
								Image(
									painter = painterResource(id = iconRes),
									contentDescription = label,
									modifier = Modifier
										.size(40.dp)
										.clip(SquircleShape(10.dp)),
								)
								if (isSelected) {
									Box(
										contentAlignment = Alignment.Center,
										modifier = Modifier
											.align(Alignment.BottomEnd)
											.size(16.dp)
											.clip(CircleShape)
											.background(brand.defaultThemeColor),
									) {
										Icon(
											imageVector = MiuixIcons.Ok,
											contentDescription = null,
											tint = Color.White,
											modifier = Modifier.size(11.dp),
										)
									}
								}
							}
							Text(
								text = label,
								fontSize = 11.5.sp,
								fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
								color = UltraPalette.textPrimary(isDark),
								maxLines = 1,
								overflow = TextOverflow.Ellipsis,
								textAlign = TextAlign.Center,
							)
						}
					}
				}
			}
		}
	}
}
