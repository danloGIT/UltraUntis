package com.sapuseven.untis.core.ui.dialogs

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateSetOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sapuseven.untis.core.model.timetable.Element
import com.sapuseven.untis.core.model.timetable.ElementType
import com.sapuseven.untis.core.ui.R
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.AbbreviatedText
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraDialog
import com.sapuseven.untis.core.ui.common.UltraGlassIconButton
import com.sapuseven.untis.core.ui.common.UltraGlassScaffold
import com.sapuseven.untis.core.ui.common.UltraGlassTopAppBar
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.disabled
import com.sapuseven.untis.core.ui.common.ultraGlowGradientSurface
import com.sapuseven.untis.core.ui.functional.None
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Ok
import top.yukonga.miuix.kmp.icon.glass.Close
import top.yukonga.miuix.kmp.icon.glass.Info
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun ElementPickerDialogFullscreen(
	title: @Composable () -> Unit,
	elements: Map<ElementType, List<Element>>,
	initialType: ElementType? = null,
	multiSelect: Boolean = false,
	hideTypeSelection: Boolean = false,
	hideTypeSelectionPersonal: Boolean = false,
	onDismiss: (success: Boolean) -> Unit = {},
	onSelect: (selectedItem: Element?) -> Unit = {},
	onMultiSelect: (selectedItems: List<Element>) -> Unit = {},
	additionalActions: (@Composable () -> Unit) = {}
) {
	val selection = remember { mutableStateSetOf<Element>() }
	var selectedType by remember { mutableStateOf(initialType) }
	var search by remember { mutableStateOf("") }
	val isDark = LocalIsDarkTheme.current

	BackHandler {
		onDismiss(false)
	}

	UltraGlassScaffold(
		topBar = {
			UltraGlassTopAppBar(
				title = "",
				expandable = false,
				progressiveBlur = false,
				isContentScrolled = false,
				navigationIcon = {
					UltraGlassIconButton(onClick = { onDismiss(false) }) {
						Icon(
							imageVector = MiuixIcons.Glass.Close,
							contentDescription = stringResource(id = R.string.all_close),
							tint = UltraPalette.textPrimary(isDark)
						)
					}
				},
				actions = {
					additionalActions()

					if (multiSelect) {
						UltraGlassIconButton(onClick = {
							onMultiSelect(selection.toList())
							onDismiss(true)
						}) {
							Icon(
								imageVector = MiuixIcons.Ok,
								contentDescription = stringResource(id = R.string.all_ok),
								tint = MiuixTheme.colorScheme.primary
							)
						}
					}
				},
				bottomContent = {
					Column(
						verticalArrangement = Arrangement.spacedBy(10.dp),
						modifier = Modifier
							.fillMaxWidth()
							.padding(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 12.dp)
					) {
						Box(modifier = Modifier.padding(horizontal = 4.dp)) {
							title()
						}

						val searchShape = remember { SquircleShape(14.dp) }
						TextField(
							value = search,
							onValueChange = { search = it },
							label = stringResource(id = android.R.string.search_go),
							useLabelAsPlaceholder = true,
							singleLine = true,
							cornerRadius = 14.dp,
							modifier = Modifier
								.fillMaxWidth()
								.ultraGlowGradientSurface(
									shape = searchShape,
									isPrimary = false,
									isDark = isDark,
									intensity = 0.88f,
								)
						)

						if (!hideTypeSelection) {
							ElementPickerSegmentedTabs(
								selectedType = selectedType,
								hideTypeSelectionPersonal = hideTypeSelectionPersonal,
								isDark = isDark,
								onTypeChange = { selectedType = it },
								onDismiss = onDismiss,
								onSelect = onSelect
							)
						}
					}
				}
			)
		},
		contentWindowInsets = WindowInsets.None
	) { innerPadding ->
		val navBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
		ElementPickerElements(
			selectedType = selectedType,
			multiSelect = multiSelect,
			onDismiss = onDismiss,
			onSelect = onSelect,
			elements = elements,
			selection = selection,
			filter = search,
			modifier = Modifier.fillMaxSize(),
			contentPadding = PaddingValues(
				start = 12.dp,
				end = 12.dp,
				top = innerPadding.calculateTopPadding() + 12.dp,
				bottom = maxOf(innerPadding.calculateBottomPadding(), navBottomInset) + 16.dp,
			)
		)
	}
}

@Composable
fun ElementPickerDialog(
	title: (@Composable () -> Unit)?,
	elements: Map<ElementType, List<Element>>,
	initialType: ElementType? = null,
	hideTypeSelection: Boolean = false,
	hideTypeSelectionPersonal: Boolean = false,
	onDismiss: (success: Boolean) -> Unit = {},
	onSelect: (selectedItem: Element?) -> Unit = {}
) {
	val selection = remember { mutableStateSetOf<Element>() }
	var selectedType by remember { mutableStateOf(initialType) }
	val isDark = LocalIsDarkTheme.current

	UltraDialog(
		show = true,
		onDismissRequest = { onDismiss(false) }
	) {
		Column(
			verticalArrangement = Arrangement.spacedBy(12.dp),
			modifier = Modifier.fillMaxWidth()
		) {
			title?.let {
				Box(modifier = Modifier.fillMaxWidth()) {
					title()
				}
			}

			if (!hideTypeSelection) {
				ElementPickerSegmentedTabs(
					selectedType = selectedType,
					hideTypeSelectionPersonal = hideTypeSelectionPersonal,
					isDark = isDark,
					onTypeChange = { selectedType = it },
					onDismiss = onDismiss,
					onSelect = onSelect
				)
			}

			ElementPickerElements(
				selectedType = selectedType,
				onDismiss = onDismiss,
				onSelect = onSelect,
				elements = elements,
				selection = selection,
				modifier = Modifier
					.fillMaxWidth()
					.weight(1f, fill = false)
			)
		}
	}
}

@Composable
fun ElementPickerElements(
	selectedType: ElementType?,
	multiSelect: Boolean = false,
	modifier: Modifier,
	onDismiss: (success: Boolean) -> Unit = {},
	onSelect: (selectedItem: Element?) -> Unit = {},
	elements: Map<ElementType, List<Element>>,
	selection: MutableSet<Element>,
	filter: String = "",
	contentPadding: PaddingValues = PaddingValues(0.dp)
) {
	val isDark = LocalIsDarkTheme.current
	val visibleItems = remember(selectedType, filter, elements) {
		elements[selectedType]
			?.filter { it.shortName.contains(filter, true) }
			?.sortedWith(compareBy({ !it.timetableAllowed }, { it.shortName }))
			.orEmpty()
	}

	Box(
		contentAlignment = Alignment.Center,
		modifier = modifier
	) {
		selectedType?.let {
			LazyVerticalGrid(
				columns = GridCells.Adaptive(if (multiSelect) 120.dp else 104.dp),
				horizontalArrangement = Arrangement.spacedBy(8.dp),
				verticalArrangement = Arrangement.spacedBy(8.dp),
				modifier = Modifier.fillMaxHeight(),
				contentPadding = contentPadding
			) {
				items(
					items = visibleItems,
					key = { it.id }
				) { item ->
					val interactionSource = remember { MutableInteractionSource() }
					val isChecked = selection.contains(item)
					val itemShape = SquircleShape(12.dp)

					Row(
						verticalAlignment = Alignment.CenterVertically,
						horizontalArrangement = Arrangement.spacedBy(6.dp),
						modifier = Modifier
							.fillMaxWidth()
							.height(44.dp)
							.clip(itemShape)
							.background(
								if (isChecked) MiuixTheme.colorScheme.primary.copy(alpha = if (isDark) 0.18f else 0.12f)
								else UltraPalette.card(isDark)
							)
							.ultraGlowGradientSurface(
								shape = itemShape,
								isPrimary = isChecked,
								isDark = isDark,
								enabled = item.timetableAllowed,
								intensity = if (isChecked) 0.85f else 0.62f,
							)
							.border(
								width = 0.75.dp,
								color = if (isChecked) MiuixTheme.colorScheme.primary else UltraPalette.hairline(isDark),
								shape = itemShape
							)
							.clickable(
								interactionSource = interactionSource,
								indication = if (!multiSelect) LocalIndication.current else null,
								role = Role.Checkbox,
								enabled = item.timetableAllowed
							) {
								if (multiSelect) {
									if (isChecked) selection -= item
									else selection += item
								} else {
									onSelect(item)
									onDismiss(true)
								}
							}
							.padding(horizontal = if (multiSelect) 8.dp else 12.dp)
							.disabled(!item.timetableAllowed)
					) {
						if (multiSelect) {
							Checkbox(
								state = ToggleableState(isChecked),
								onClick = {
									if (isChecked) selection -= item
									else selection += item
								},
								enabled = item.timetableAllowed
							)
						}

						Text(
							text = item.shortName,
							fontSize = 14.sp,
							fontWeight = if (isChecked) FontWeight.SemiBold else FontWeight.Medium,
							color = if (isChecked) MiuixTheme.colorScheme.primary else UltraPalette.textPrimary(isDark),
							textAlign = if (multiSelect) TextAlign.Start else TextAlign.Center,
							maxLines = 1,
							overflow = TextOverflow.Ellipsis,
							modifier = Modifier.weight(1f)
						)
					}
				}
			}
		}

		if (selectedType == null) {
			Column(
				horizontalAlignment = Alignment.CenterHorizontally,
				modifier = Modifier.padding(24.dp)
			) {
				Icon(
					imageVector = MiuixIcons.Glass.Info,
					contentDescription = null,
					tint = UltraPalette.textMuted(isDark),
					modifier = Modifier
						.size(48.dp)
						.padding(bottom = 12.dp)
				)
				Text(
					text = stringResource(R.string.elementpicker_timetable_select),
					fontSize = 14.sp,
					color = UltraPalette.textSecondary(isDark)
				)
			}
		}
	}
}

@Composable
private fun ElementPickerSegmentedTabs(
	selectedType: ElementType?,
	hideTypeSelectionPersonal: Boolean,
	isDark: Boolean,
	onTypeChange: (ElementType?) -> Unit,
	onDismiss: (success: Boolean) -> Unit,
	onSelect: (selectedItem: Element?) -> Unit,
) {
	Row(
		horizontalArrangement = Arrangement.spacedBy(4.dp),
		verticalAlignment = Alignment.CenterVertically,
		modifier = Modifier
			.fillMaxWidth()
			.clip(SquircleShape(12.dp))
			.background(UltraPalette.raised(isDark))
			.border(0.75.dp, UltraPalette.hairline(isDark), SquircleShape(12.dp))
			.padding(4.dp)
	) {
		if (!hideTypeSelectionPersonal) {
			SegmentedTabChip(
				selected = false,
				isDark = isDark,
				onClick = {
					onSelect(null)
					onDismiss(true)
				},
				modifier = Modifier.weight(1f)
			) { color ->
				AbbreviatedText(
					text = stringResource(id = R.string.all_personal),
					abbreviatedText = stringResource(id = R.string.all_personal_abbr),
					style = MiuixTheme.textStyles.footnote1,
					color = color
				)
			}
		}

		SegmentedTabChip(
			selected = selectedType == ElementType.CLASS,
			isDark = isDark,
			onClick = { onTypeChange(ElementType.CLASS) },
			modifier = Modifier.weight(1f)
		) { color ->
			Text(
				text = stringResource(id = R.string.all_classes),
				fontSize = 12.sp,
				fontWeight = if (selectedType == ElementType.CLASS) FontWeight.SemiBold else FontWeight.Medium,
				maxLines = 1,
				overflow = TextOverflow.Ellipsis,
				color = color
			)
		}

		SegmentedTabChip(
			selected = selectedType == ElementType.TEACHER,
			isDark = isDark,
			onClick = { onTypeChange(ElementType.TEACHER) },
			modifier = Modifier.weight(1f)
		) { color ->
			Text(
				text = stringResource(id = R.string.all_teachers),
				fontSize = 12.sp,
				fontWeight = if (selectedType == ElementType.TEACHER) FontWeight.SemiBold else FontWeight.Medium,
				maxLines = 1,
				overflow = TextOverflow.Ellipsis,
				color = color
			)
		}

		SegmentedTabChip(
			selected = selectedType == ElementType.ROOM,
			isDark = isDark,
			onClick = { onTypeChange(ElementType.ROOM) },
			modifier = Modifier.weight(1f)
		) { color ->
			Text(
				text = stringResource(id = R.string.all_rooms),
				fontSize = 12.sp,
				fontWeight = if (selectedType == ElementType.ROOM) FontWeight.SemiBold else FontWeight.Medium,
				maxLines = 1,
				overflow = TextOverflow.Ellipsis,
				color = color
			)
		}
	}
}

@Composable
private fun SegmentedTabChip(
	selected: Boolean,
	isDark: Boolean,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	content: @Composable (Color) -> Unit,
) {
	val shape = remember { SquircleShape(8.dp) }
	Box(
		contentAlignment = Alignment.Center,
		modifier = modifier
			.height(32.dp)
			.clip(shape)
			.background(if (selected) UltraPalette.card(isDark) else Color.Transparent)
			.then(
				if (selected) {
					Modifier
						.ultraGlowGradientSurface(
							shape = shape,
							isPrimary = false,
							isDark = isDark,
							intensity = 0.72f,
						)
						.border(0.75.dp, UltraPalette.hairline(isDark), shape)
				} else {
					Modifier
				}
			)
			.clickable(onClick = onClick)
			.padding(horizontal = 6.dp)
	) {
		content(if (selected) UltraPalette.textPrimary(isDark) else UltraPalette.textSecondary(isDark))
	}
}
