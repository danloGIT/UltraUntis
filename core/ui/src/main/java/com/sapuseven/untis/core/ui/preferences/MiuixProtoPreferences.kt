package com.sapuseven.untis.core.ui.preferences

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.protobuf.MessageLite
import com.sapuseven.compose.protostore.data.SettingsDataSource
import com.sapuseven.untis.core.ui.R
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.LocalAnimationSpeedScale
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraDialog
import com.sapuseven.untis.core.ui.common.UltraHaptic
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.UltraProgressiveBlurContainer
import com.sapuseven.untis.core.ui.common.UltraSurfaceCard
import com.sapuseven.untis.core.ui.common.UltraSwitchPreference
import com.sapuseven.untis.core.ui.common.rememberUltraHaptics
import com.sapuseven.untis.core.ui.common.ultraPressScale
import com.sapuseven.untis.core.ui.common.ultraSmoothSpring
import com.sapuseven.untis.core.ui.common.ultraSpring
import com.sapuseven.untis.core.ui.common.ultraTween
import com.sapuseven.untis.core.ui.theme.PresetThemeColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.ColorPicker
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Ok
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.CheckboxPreference
import top.yukonga.miuix.kmp.preference.SliderPreference as MiuixSliderPreference
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

private val LocalInsidePreferenceGroup = compositionLocalOf { false }

@Composable
fun PreferenceGroup(
	title: String? = null,
	modifier: Modifier = Modifier,
	content: @Composable ColumnScope.() -> Unit,
) {
	val isDark = LocalIsDarkTheme.current
	Column(
		modifier = modifier
			.fillMaxWidth()
			.padding(bottom = 12.dp)
	) {
		if (!title.isNullOrBlank()) {
			SmallTitle(
				text = title,
				textColor = UltraPalette.textSecondary(isDark),
				insideMargin = PaddingValues(start = 24.dp, end = 24.dp, top = 4.dp, bottom = 8.dp),
			)
		}
		UltraSurfaceCard(
			cornerRadius = 16.dp,
			insideMargin = PaddingValues(0.dp),
			modifier = Modifier
				.fillMaxWidth()
				.padding(horizontal = 12.dp)
		) {
			val speedScale = LocalAnimationSpeedScale.current
			CompositionLocalProvider(LocalInsidePreferenceGroup provides true) {
				Column(
					modifier = Modifier
						.fillMaxWidth()
						.animateContentSize(
							animationSpec = ultraSpring(dampingRatio = 0.84f, baseStiffness = 420f, speedScale = speedScale)
						)
				) {
					content()
				}
			}
		}
	}
}

@Composable
private fun StandaloneCardWrapper(
	highlight: Boolean = false,
	modifier: Modifier = Modifier,
	content: @Composable (Modifier) -> Unit,
) {
	val rowHighlightShape = remember { SquircleShape(14.dp) }
	val roundedHighlightModifier = Modifier
		.padding(horizontal = 4.dp, vertical = 2.dp)
		.clip(rowHighlightShape)
	val highlightModifier = if (highlight) {
		roundedHighlightModifier.background(MiuixTheme.colorScheme.primaryContainer.copy(alpha = 0.35f))
	} else {
		roundedHighlightModifier
	}
	if (LocalInsidePreferenceGroup.current) {
		content(modifier.then(highlightModifier))
	} else {
		UltraSurfaceCard(
			cornerRadius = 16.dp,
			insideMargin = PaddingValues(0.dp),
			modifier = modifier
				.fillMaxWidth()
				.padding(horizontal = 12.dp, vertical = 6.dp)
		) {
			content(highlightModifier)
		}
	}
}

private fun startActionSlot(
	leadingContent: (@Composable () -> Unit)?,
	enabled: Boolean,
): (@Composable () -> Unit)? = leadingContent?.let { icon ->
	{
		val tint = if (enabled) {
			MiuixTheme.colorScheme.onSurfaceVariantActions
		} else {
			MiuixTheme.colorScheme.disabledOnSurface
		}
		CompositionLocalProvider(LocalContentColor provides tint) {
			Box(
				contentAlignment = Alignment.Center,
				modifier = Modifier
					.size(24.dp)
					.alpha(if (enabled) 1f else 0.38f)
			) {
				icon()
			}
		}
	}
}

@Composable
fun Preference(
	title: String,
	modifier: Modifier = Modifier,
	summary: String? = null,
	leadingContent: (@Composable () -> Unit)? = null,
	endActions: (@Composable RowScope.() -> Unit)? = null,
	enabled: Boolean = true,
	highlight: Boolean = false,
	onClick: (() -> Unit)? = null,
) {
	StandaloneCardWrapper(highlight = highlight, modifier = modifier) { rowModifier ->
		val performHaptic = rememberUltraHaptics()
		val hapticClick = onClick?.let { click ->
			{
				performHaptic(UltraHaptic.Tap)
				click()
			}
		}
		if (hapticClick != null && endActions == null) {
			ArrowPreference(
				title = title,
				modifier = rowModifier,
				summary = summary,
				startAction = startActionSlot(leadingContent, enabled),
				onClick = hapticClick,
				enabled = enabled,
			)
		} else {
			BasicComponent(
				modifier = rowModifier,
				title = title,
				summary = summary,
				startAction = startActionSlot(leadingContent, enabled),
				endActions = endActions,
				onClick = hapticClick,
				enabled = enabled,
			)
		}
	}
}

@Composable
fun <Model : MessageLite, ModelBuilder : MessageLite.Builder, T> Preference(
	title: String,
	modifier: Modifier = Modifier,
	summary: String? = null,
	supportingSummary: (@Composable (T) -> String?)? = null,
	leadingContent: (@Composable () -> Unit)? = null,
	endActions: (@Composable RowScope.() -> Unit)? = null,
	settingsDataSource: SettingsDataSource<Model, ModelBuilder>,
	value: (Model) -> T,
	enabledCondition: (Model) -> Boolean = { true },
	highlight: Boolean = false,
	onClick: (() -> Unit)? = null,
) {
	val settings by settingsDataSource.getSettings().collectAsState(initial = null)
	val currentValue = settings?.let(value)
	val enabled = settings?.let(enabledCondition) ?: false
	val resolvedSummary = if (supportingSummary != null && currentValue != null) {
		supportingSummary(currentValue) ?: summary
	} else {
		summary
	}

	Preference(
		title = title,
		modifier = modifier,
		summary = resolvedSummary,
		leadingContent = leadingContent,
		endActions = endActions,
		enabled = enabled,
		highlight = highlight,
		onClick = onClick,
	)
}

@Composable
fun <Model : MessageLite, ModelBuilder : MessageLite.Builder> SwitchPreference(
	title: String,
	modifier: Modifier = Modifier,
	summary: String? = null,
	leadingContent: (@Composable () -> Unit)? = null,
	settingsDataSource: SettingsDataSource<Model, ModelBuilder>,
	value: (Model) -> Boolean,
	onValueChange: ModelBuilder.(Boolean) -> Unit,
	scope: CoroutineScope = rememberCoroutineScope(),
	enabledCondition: (Model) -> Boolean = { true },
) {
	val settings by settingsDataSource.getSettings().collectAsState(initial = null)
	val checked = settings?.let(value) ?: false
	val enabled = settings?.let(enabledCondition) ?: false
	val performHaptic = rememberUltraHaptics()

	StandaloneCardWrapper(modifier = modifier) { rowModifier ->
		UltraSwitchPreference(
			checked = checked,
			onCheckedChange = { newValue ->
				performHaptic(if (newValue) UltraHaptic.ToggleOn else UltraHaptic.ToggleOff)
				scope.launch {
					settingsDataSource.updateSettings {
						onValueChange(newValue)
					}
				}
			},
			title = title,
			modifier = rowModifier,
			summary = summary,
			startAction = startActionSlot(leadingContent, enabled),
			enabled = enabled,
		)
	}
}

@Composable
fun <Model : MessageLite, ModelBuilder : MessageLite.Builder> ListPreference(
	title: String,
	modifier: Modifier = Modifier,
	summary: String? = null,
	leadingContent: (@Composable () -> Unit)? = null,
	entries: Array<String>,
	entryLabels: Array<String>,
	settingsDataSource: SettingsDataSource<Model, ModelBuilder>,
	value: (Model) -> String,
	onValueChange: ModelBuilder.(String) -> Unit,
	scope: CoroutineScope = rememberCoroutineScope(),
	enabledCondition: (Model) -> Boolean = { true },
) {
	val settings by settingsDataSource.getSettings().collectAsState(initial = null)
	val currentKey = settings?.let(value) ?: entries.firstOrNull().orEmpty()
	val currentIndex = entries.indexOf(currentKey).coerceAtLeast(0)
	val currentLabel = entryLabels.getOrElse(currentIndex) { currentKey }
	val enabled = settings?.let(enabledCondition) ?: false
	val isDark = LocalIsDarkTheme.current
	val performHaptic = rememberUltraHaptics()
	var showDialog by remember { mutableStateOf(false) }

	val resolvedSummary = summary ?: currentLabel

	StandaloneCardWrapper(modifier = modifier) { rowModifier ->
		ArrowPreference(
			title = title,
			modifier = rowModifier,
			summary = resolvedSummary,
			startAction = startActionSlot(leadingContent, enabled),
			onClick = {
				performHaptic(UltraHaptic.Tap)
				showDialog = true
			},
			enabled = enabled,
		)
	}

	if (showDialog) {
		val scrollState = rememberScrollState()
		UltraDialog(
			show = true,
			title = title,
			showEdgeBlur = false,
			onDismissRequest = { showDialog = false },
		) {
			Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
				UltraProgressiveBlurContainer(
					showTopBlur = scrollState.canScrollBackward,
					showBottomBlur = scrollState.canScrollForward,
					topBlurHeight = 14.dp,
					bottomBlurHeight = 14.dp,
					modifier = Modifier.fillMaxWidth(),
				) {
					Column(
						verticalArrangement = Arrangement.spacedBy(4.dp),
						modifier = Modifier
							.fillMaxWidth()
							.heightIn(max = 360.dp)
							.verticalScroll(scrollState)
					) {
						val speedScale = LocalAnimationSpeedScale.current
						entries.forEachIndexed { index, entryValue ->
							val label = entryLabels.getOrElse(index) { entryValue }
							val isSelected = index == currentIndex
							val rowShape = SquircleShape(12.dp)
							val rowInteraction = remember { MutableInteractionSource() }
							val rowBg by animateColorAsState(
								targetValue = if (isSelected) MiuixTheme.colorScheme.primary.copy(alpha = 0.12f) else UltraPalette.raised(isDark).copy(alpha = 0.45f),
								animationSpec = ultraTween(180, speedScale),
								label = "listPrefBg$index",
							)
							val borderColor by animateColorAsState(
								targetValue = if (isSelected) MiuixTheme.colorScheme.primary.copy(alpha = 0.35f) else UltraPalette.hairline(isDark),
								animationSpec = ultraTween(180, speedScale),
								label = "listPrefBorder$index",
							)
							Row(
								verticalAlignment = Alignment.CenterVertically,
								horizontalArrangement = Arrangement.spacedBy(12.dp),
								modifier = Modifier
									.fillMaxWidth()
									.heightIn(min = 48.dp)
									.ultraPressScale(rowInteraction, pressedScale = 0.98f)
									.clip(rowShape)
									.background(rowBg)
									.border(1.dp, borderColor, rowShape)
									.clickable(
										interactionSource = rowInteraction,
										indication = LocalIndication.current,
									) {
										performHaptic(UltraHaptic.Confirm)
										showDialog = false
										scope.launch {
											settingsDataSource.updateSettings {
												onValueChange(entryValue)
											}
										}
									}
									.padding(horizontal = 14.dp, vertical = 12.dp)
							) {
								Text(
									text = label,
									fontSize = 15.sp,
									fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
									color = if (isSelected) MiuixTheme.colorScheme.primary else UltraPalette.textPrimary(isDark),
									modifier = Modifier.weight(1f),
								)
								if (isSelected) {
									Icon(
										imageVector = MiuixIcons.Ok,
										contentDescription = null,
										tint = MiuixTheme.colorScheme.primary,
										modifier = Modifier.size(18.dp),
									)
								}
							}
						}
					}
				}

				TextButton(
					text = stringResource(id = R.string.all_cancel),
					onClick = { showDialog = false },
					modifier = Modifier.fillMaxWidth(),
				)
			}
		}
	}
}

@Composable
fun <Model : MessageLite, ModelBuilder : MessageLite.Builder> MultiSelectListPreference(
	title: String,
	modifier: Modifier = Modifier,
	summary: String? = null,
	leadingContent: (@Composable () -> Unit)? = null,
	entries: Array<String>,
	entryLabels: Array<String>,
	settingsDataSource: SettingsDataSource<Model, ModelBuilder>,
	value: (Model) -> Set<String>,
	onValueChange: ModelBuilder.(Set<String>) -> Unit,
	scope: CoroutineScope = rememberCoroutineScope(),
	enabledCondition: (Model) -> Boolean = { true },
) {
	val settings by settingsDataSource.getSettings().collectAsState(initial = null)
	val currentSet = settings?.let(value) ?: emptySet()
	val enabled = settings?.let(enabledCondition) ?: false
	val performHaptic = rememberUltraHaptics()
	var showDialog by remember { mutableStateOf(false) }

	val selectedLabels = remember(currentSet, entries, entryLabels) {
		entries.mapIndexedNotNull { idx, key ->
			if (currentSet.contains(key)) entryLabels.getOrElse(idx) { key } else null
		}
	}
	val resolvedSummary = summary ?: selectedLabels.takeIf { it.isNotEmpty() }?.joinToString(", ")

	StandaloneCardWrapper(modifier = modifier) { rowModifier ->
		ArrowPreference(
			title = title,
			modifier = rowModifier,
			summary = resolvedSummary,
			startAction = startActionSlot(leadingContent, enabled),
			onClick = {
				performHaptic(UltraHaptic.Tap)
				showDialog = true
			},
			enabled = enabled,
		)
	}

	if (showDialog) {
		var draftSelection by remember(currentSet) { mutableStateOf(currentSet) }
		val scrollState = rememberScrollState()
		UltraDialog(
			show = true,
			title = title,
			showEdgeBlur = false,
			onDismissRequest = { showDialog = false }
		) {
			Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
				UltraProgressiveBlurContainer(
					showTopBlur = scrollState.canScrollBackward,
					showBottomBlur = scrollState.canScrollForward,
					topBlurHeight = 14.dp,
					bottomBlurHeight = 14.dp,
					modifier = Modifier.fillMaxWidth(),
				) {
					Column(
						verticalArrangement = Arrangement.spacedBy(4.dp),
						modifier = Modifier
							.fillMaxWidth()
							.heightIn(max = 360.dp)
							.verticalScroll(scrollState)
					) {
						entries.forEachIndexed { index, entryValue ->
							val label = entryLabels.getOrElse(index) { entryValue }
							val checked = draftSelection.contains(entryValue)
							CheckboxPreference(
								title = label,
								checked = checked,
								onCheckedChange = { isChecked ->
									performHaptic(if (isChecked) UltraHaptic.ToggleOn else UltraHaptic.ToggleOff)
									draftSelection = if (isChecked) {
										draftSelection + entryValue
									} else {
										draftSelection - entryValue
									}
								}
							)
						}
					}
				}

				Row(
					horizontalArrangement = Arrangement.spacedBy(8.dp),
					modifier = Modifier.fillMaxWidth()
				) {
					TextButton(
						text = stringResource(id = R.string.all_cancel),
						onClick = { showDialog = false },
						modifier = Modifier.weight(1f)
					)
					TextButton(
						text = stringResource(id = R.string.all_ok),
						colors = ButtonDefaults.textButtonColorsPrimary(),
						onClick = {
							performHaptic(UltraHaptic.Confirm)
							showDialog = false
							scope.launch {
								settingsDataSource.updateSettings {
									onValueChange(draftSelection)
								}
							}
						},
						modifier = Modifier.weight(1f)
					)
				}
			}
		}
	}
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun <Model : MessageLite, ModelBuilder : MessageLite.Builder> ColorPreference(
	title: String,
	modifier: Modifier = Modifier,
	summary: String? = null,
	leadingContent: (@Composable () -> Unit)? = null,
	settingsDataSource: SettingsDataSource<Model, ModelBuilder>,
	value: (Model) -> Int,
	onValueChange: ModelBuilder.(Int?) -> Unit,
	@Suppress("UNUSED_PARAMETER") showAlphaSlider: Boolean = false,
	defaultColor: Color = MiuixTheme.colorScheme.primary,
	defaultColorLabel: String = "Default",
	scope: CoroutineScope = rememberCoroutineScope(),
	enabledCondition: (Model) -> Boolean = { true },
) {
	val settings by settingsDataSource.getSettings().collectAsState(initial = null)
	val currentArgb = settings?.let(value) ?: defaultColor.toArgb()
	val enabled = settings?.let(enabledCondition) ?: false
	val performHaptic = rememberUltraHaptics()
	var showDialog by remember { mutableStateOf(false) }

	StandaloneCardWrapper(modifier = modifier) { rowModifier ->
		BasicComponent(
			modifier = rowModifier,
			title = title,
			summary = summary,
			startAction = startActionSlot(leadingContent, enabled),
			endActions = {
				Box(
					modifier = Modifier
						.size(28.dp)
						.clip(CircleShape)
						.background(Color(currentArgb))
						.border(1.5.dp, MiuixTheme.colorScheme.outline, CircleShape)
				)
			},
			enabled = enabled,
			onClick = {
				performHaptic(UltraHaptic.Tap)
				showDialog = true
			}
		)
	}

	if (showDialog) {
		var draftColor by remember(currentArgb) { mutableStateOf(Color(currentArgb)) }
		UltraDialog(
			show = true,
			title = title,
			onDismissRequest = { showDialog = false }
		) {
			Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
				FlowRow(
					horizontalArrangement = Arrangement.spacedBy(10.dp),
					verticalArrangement = Arrangement.spacedBy(10.dp),
					modifier = Modifier.fillMaxWidth()
				) {
					val speedScale = LocalAnimationSpeedScale.current
					PresetThemeColors.forEach { preset ->
						val isMatch = preset.toArgb() == draftColor.toArgb()
						val swatchInteraction = remember { MutableInteractionSource() }
						val borderColor by animateColorAsState(
							targetValue = if (isMatch) MiuixTheme.colorScheme.onSurface else MiuixTheme.colorScheme.outline,
							animationSpec = ultraTween(180, speedScale),
							label = "swatchBorder",
						)
						Box(
							contentAlignment = Alignment.Center,
							modifier = Modifier
								.size(34.dp)
								.ultraPressScale(swatchInteraction, pressedScale = 0.88f)
								.clip(CircleShape)
								.background(preset)
								.border(
									width = if (isMatch) 2.5.dp else 1.dp,
									color = borderColor,
									shape = CircleShape
								)
								.clickable(
									interactionSource = swatchInteraction,
									indication = LocalIndication.current,
								) {
									performHaptic(UltraHaptic.Tick)
									draftColor = preset
								}
						) {}
					}
				}

				ColorPicker(
					color = draftColor,
					onColorChanged = { draftColor = it },
					showPreview = true,
					modifier = Modifier.fillMaxWidth()
				)

				TextButton(
					text = defaultColorLabel,
					onClick = {
						performHaptic(UltraHaptic.Confirm)
						showDialog = false
						scope.launch {
							settingsDataSource.updateSettings {
								onValueChange(null)
							}
						}
					},
					modifier = Modifier.fillMaxWidth()
				)

				Row(
					horizontalArrangement = Arrangement.spacedBy(8.dp),
					modifier = Modifier.fillMaxWidth()
				) {
					TextButton(
						text = stringResource(id = R.string.all_cancel),
						onClick = { showDialog = false },
						modifier = Modifier.weight(1f)
					)
					TextButton(
						text = stringResource(id = R.string.all_ok),
						colors = ButtonDefaults.textButtonColorsPrimary(),
						onClick = {
							performHaptic(UltraHaptic.Confirm)
							showDialog = false
							scope.launch {
								settingsDataSource.updateSettings {
									onValueChange(draftColor.toArgb())
								}
							}
						},
						modifier = Modifier.weight(1f)
					)
				}
			}
		}
	}
}

@Composable
fun <Model : MessageLite, ModelBuilder : MessageLite.Builder> NumericInputPreference(
	title: String,
	modifier: Modifier = Modifier,
	summary: String? = null,
	leadingContent: (@Composable () -> Unit)? = null,
	unit: String = "",
	settingsDataSource: SettingsDataSource<Model, ModelBuilder>,
	value: (Model) -> Int,
	onValueChange: ModelBuilder.(Int) -> Unit,
	scope: CoroutineScope = rememberCoroutineScope(),
	enabledCondition: (Model) -> Boolean = { true },
) {
	val settings by settingsDataSource.getSettings().collectAsState(initial = null)
	val currentValue = settings?.let(value) ?: 0
	val enabled = settings?.let(enabledCondition) ?: false
	val performHaptic = rememberUltraHaptics()
	var showDialog by remember { mutableStateOf(false) }

	val valueSummary = summary ?: if (unit.isNotBlank()) "$currentValue $unit" else currentValue.toString()

	StandaloneCardWrapper(modifier = modifier) { rowModifier ->
		ArrowPreference(
			title = title,
			modifier = rowModifier,
			summary = valueSummary,
			startAction = startActionSlot(leadingContent, enabled),
			onClick = {
				performHaptic(UltraHaptic.Tap)
				showDialog = true
			},
			enabled = enabled,
		)
	}

	if (showDialog) {
		var draftText by remember(currentValue) { mutableStateOf(currentValue.toString()) }
		UltraDialog(
			show = true,
			title = title,
			onDismissRequest = { showDialog = false }
		) {
			Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
				TextField(
					value = draftText,
					onValueChange = { input ->
						if (input.isEmpty() || input.all { it.isDigit() }) {
							draftText = input
						}
					},
					label = unit.ifBlank { "Value" },
					singleLine = true,
					keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
					modifier = Modifier.fillMaxWidth()
				)

				Row(
					horizontalArrangement = Arrangement.spacedBy(8.dp),
					modifier = Modifier.fillMaxWidth()
				) {
					TextButton(
						text = stringResource(id = R.string.all_cancel),
						onClick = { showDialog = false },
						modifier = Modifier.weight(1f)
					)
					TextButton(
						text = stringResource(id = R.string.all_ok),
						colors = ButtonDefaults.textButtonColorsPrimary(),
						onClick = {
							val parsed = draftText.toIntOrNull()
							if (parsed != null) {
								performHaptic(UltraHaptic.Confirm)
								showDialog = false
								scope.launch {
									settingsDataSource.updateSettings {
										onValueChange(parsed)
									}
								}
							} else {
								performHaptic(UltraHaptic.Reject)
							}
						},
						modifier = Modifier.weight(1f)
					)
				}
			}
		}
	}
}

@Composable
fun <Model : MessageLite, ModelBuilder : MessageLite.Builder> RangeInputPreference(
	title: String,
	modifier: Modifier = Modifier,
	leadingContent: (@Composable () -> Unit)? = null,
	settingsDataSource: SettingsDataSource<Model, ModelBuilder>,
	value: (Model) -> String,
	onValueChange: ModelBuilder.(String) -> Unit,
	scope: CoroutineScope = rememberCoroutineScope(),
	enabledCondition: (Model) -> Boolean = { true },
) {
	val settings by settingsDataSource.getSettings().collectAsState(initial = null)
	val currentValue = settings?.let(value).orEmpty()
	val enabled = settings?.let(enabledCondition) ?: false
	val performHaptic = rememberUltraHaptics()
	var showDialog by remember { mutableStateOf(false) }

	StandaloneCardWrapper(modifier = modifier) { rowModifier ->
		ArrowPreference(
			title = title,
			modifier = rowModifier,
			summary = currentValue.ifBlank { "All" },
			startAction = startActionSlot(leadingContent, enabled),
			onClick = {
				performHaptic(UltraHaptic.Tap)
				showDialog = true
			},
			enabled = enabled,
		)
	}

	if (showDialog) {
		val parts = currentValue.split("-")
		var startText by remember(currentValue) { mutableStateOf(parts.getOrNull(0)?.trim().orEmpty()) }
		var endText by remember(currentValue) { mutableStateOf(parts.getOrNull(1)?.trim().orEmpty()) }

		UltraDialog(
			show = true,
			title = title,
			onDismissRequest = { showDialog = false }
		) {
			Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
				Row(
					horizontalArrangement = Arrangement.spacedBy(10.dp),
					modifier = Modifier.fillMaxWidth()
				) {
					TextField(
						value = startText,
						onValueChange = { if (it.isEmpty() || it.all(Char::isDigit)) startText = it },
						label = "From",
						useLabelAsPlaceholder = true,
						singleLine = true,
						keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
						modifier = Modifier.weight(1f)
					)
					TextField(
						value = endText,
						onValueChange = { if (it.isEmpty() || it.all(Char::isDigit)) endText = it },
						label = "To",
						useLabelAsPlaceholder = true,
						singleLine = true,
						keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
						modifier = Modifier.weight(1f)
					)
				}

				Row(
					horizontalArrangement = Arrangement.spacedBy(8.dp),
					modifier = Modifier.fillMaxWidth()
				) {
					TextButton(
						text = "Reset",
						onClick = {
							performHaptic(UltraHaptic.Confirm)
							showDialog = false
							scope.launch {
								settingsDataSource.updateSettings {
									onValueChange("")
								}
							}
						},
						modifier = Modifier.weight(1f)
					)
					TextButton(
						text = stringResource(id = R.string.all_cancel),
						onClick = { showDialog = false },
						modifier = Modifier.weight(1f)
					)
					TextButton(
						text = stringResource(id = R.string.all_ok),
						colors = ButtonDefaults.textButtonColorsPrimary(),
						onClick = {
							val result = if (startText.isNotBlank() && endText.isNotBlank()) {
								"${startText.trim()}-${endText.trim()}"
							} else ""
							performHaptic(UltraHaptic.Confirm)
							showDialog = false
							scope.launch {
								settingsDataSource.updateSettings {
									onValueChange(result)
								}
							}
						},
						modifier = Modifier.weight(1f)
					)
				}
			}
		}
	}
}

@Composable
fun <Model : MessageLite, ModelBuilder : MessageLite.Builder> SliderPreference(
	valueRange: ClosedFloatingPointRange<Float> = 0f..1f,
	steps: Int = 0,
	title: String,
	modifier: Modifier = Modifier,
	summary: String? = null,
	leadingContent: (@Composable () -> Unit)? = null,
	showSeekBarValue: Boolean = false,
	unit: String = "",
	defaultValue: Float = valueRange.start,
	settingsDataSource: SettingsDataSource<Model, ModelBuilder>,
	value: (Model) -> Float,
	onValueChange: ModelBuilder.(Float) -> Unit,
	scope: CoroutineScope = rememberCoroutineScope(),
	enabledCondition: (Model) -> Boolean = { true },
) {
	val settings by settingsDataSource.getSettings().collectAsState(initial = null)
	val savedValue = settings?.let(value) ?: defaultValue
	val enabled = settings?.let(enabledCondition) ?: false
	val performHaptic = rememberUltraHaptics()
	var sliderValue by remember(savedValue) { mutableFloatStateOf(savedValue) }
	var lastTickStep by remember(savedValue) { mutableIntStateOf(savedValue.roundToInt()) }

	StandaloneCardWrapper(modifier = modifier) { rowModifier ->
		MiuixSliderPreference(
			value = sliderValue,
			onValueChange = { next ->
				sliderValue = next
				val nextStep = next.roundToInt()
				if (nextStep != lastTickStep) {
					lastTickStep = nextStep
					performHaptic(UltraHaptic.Tick)
				}
			},
			modifier = rowModifier,
			title = title,
			summary = summary,
			startAction = startActionSlot(leadingContent, enabled),
			valueText = if (showSeekBarValue) "${sliderValue.roundToInt()}$unit" else null,
			enabled = enabled,
			valueRange = valueRange,
			steps = steps,
			onValueChangeFinished = {
				val target = sliderValue.roundToInt().toFloat()
				performHaptic(UltraHaptic.Confirm)
				scope.launch {
					settingsDataSource.updateSettings {
						onValueChange(target)
					}
				}
			},
		)
	}
}

@Composable
fun ConfirmDialogPreference(
	title: String,
	modifier: Modifier = Modifier,
	summary: String? = null,
	leadingContent: (@Composable () -> Unit)? = null,
	dialogTitle: String,
	dialogText: String,
	onConfirm: () -> Unit,
) {
	val performHaptic = rememberUltraHaptics()
	var showDialog by remember { mutableStateOf(false) }

	StandaloneCardWrapper(modifier = modifier) { rowModifier ->
		ArrowPreference(
			title = title,
			modifier = rowModifier,
			summary = summary,
			startAction = startActionSlot(leadingContent, true),
			onClick = {
				performHaptic(UltraHaptic.Tap)
				showDialog = true
			},
		)
	}

	UltraDialog(
		show = showDialog,
		title = dialogTitle,
		summary = dialogText,
		onDismissRequest = { showDialog = false }
	) {
		Row(
			horizontalArrangement = Arrangement.spacedBy(8.dp),
			modifier = Modifier.fillMaxWidth()
		) {
			TextButton(
				text = stringResource(id = R.string.all_cancel),
				onClick = { showDialog = false },
				modifier = Modifier.weight(1f)
			)
			TextButton(
				text = stringResource(id = R.string.all_ok),
				colors = ButtonDefaults.textButtonColorsPrimary(),
				onClick = {
					performHaptic(UltraHaptic.Confirm)
					showDialog = false
					onConfirm()
				},
				modifier = Modifier.weight(1f)
			)
		}
	}
}

@Composable
fun PreferenceDivider() {
	HorizontalDivider(
		color = MiuixTheme.colorScheme.dividerLine,
		modifier = Modifier.padding(horizontal = 16.dp)
	)
}
