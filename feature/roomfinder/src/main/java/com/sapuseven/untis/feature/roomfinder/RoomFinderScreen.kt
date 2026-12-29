package com.sapuseven.untis.feature.roomfinder

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sapuseven.untis.core.model.roomfinder.RoomFinderItemData
import com.sapuseven.untis.core.model.timetable.Element
import com.sapuseven.untis.core.model.timetable.ElementType
import com.sapuseven.untis.core.ui.animation.fullscreenDialogAnimationEnter
import com.sapuseven.untis.core.ui.animation.fullscreenDialogAnimationExit
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.EdgeSpecular
import com.sapuseven.untis.core.ui.common.LocalAnimationSpeedScale
import com.sapuseven.untis.core.ui.common.LocalBackdrop
import com.sapuseven.untis.core.ui.common.SmallCircularProgressIndicator
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraGlassIconButton
import com.sapuseven.untis.core.ui.common.UltraGlassScaffold
import com.sapuseven.untis.core.ui.common.UltraGlassTopAppBar
import com.sapuseven.untis.core.ui.common.UltraHaptic
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.UltraSurfaceCard
import com.sapuseven.untis.core.ui.common.liquidGlassBar
import com.sapuseven.untis.core.ui.common.rememberUltraHaptics
import com.sapuseven.untis.core.ui.common.ultraGlowGradientSurface
import com.sapuseven.untis.core.ui.common.ultraPressScale
import com.sapuseven.untis.core.ui.common.ultraSmoothSpring
import com.sapuseven.untis.core.ui.common.ultraTween
import com.sapuseven.untis.core.ui.dev.DemoDataMasker
import com.sapuseven.untis.core.ui.dev.LocalDemoMode
import com.sapuseven.untis.core.ui.dialogs.ElementPickerDialogFullscreen
import com.sapuseven.untis.core.ui.functional.None
import com.sapuseven.untis.core.ui.glass.ultraLiquidGlass
import kotlinx.datetime.toJavaLocalTime
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.Add
import top.yukonga.miuix.kmp.icon.glass.Back
import top.yukonga.miuix.kmp.icon.glass.ChevronBackward
import top.yukonga.miuix.kmp.icon.glass.ChevronForward
import top.yukonga.miuix.kmp.icon.glass.Delete
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun RoomFinderScreen(
	viewModel: RoomFinderViewModel = hiltViewModel(),
	onBackClick: () -> Unit,
	onRoomClick: (id: Long) -> Unit,
	useExternalDock: Boolean = false,
) {
	val uiState by viewModel.uiState.collectAsStateWithLifecycle()
	var showElementPicker by rememberSaveable { mutableStateOf(false) }
	val isDemoMode = LocalDemoMode.current

	UltraGlassScaffold(
		topBar = {
			UltraGlassTopAppBar(
				title = stringResource(id = R.string.feature_roomfinder_title),
				expandable = false,
				navigationIcon = {
					if (!useExternalDock) {
						UltraGlassIconButton(onClick = onBackClick) {
							Icon(
								imageVector = MiuixIcons.Glass.Back,
								contentDescription = stringResource(id = com.sapuseven.untis.core.ui.R.string.all_back),
								tint = MiuixTheme.colorScheme.onSurface
							)
						}
					}
				},
				actions = {
					if (useExternalDock) {
						UltraGlassIconButton(onClick = { showElementPicker = true }) {
							Icon(
								imageVector = MiuixIcons.Glass.Add,
								contentDescription = stringResource(id = com.sapuseven.untis.core.ui.R.string.all_add),
								tint = MiuixTheme.colorScheme.onSurface
							)
						}
					}
				}
			)
		},
		floatingActionButton = {
			if (!useExternalDock) {
				val performHaptic = rememberUltraHaptics()
				val fabInteraction = remember { MutableInteractionSource() }
				Box(
					contentAlignment = Alignment.Center,
					modifier = Modifier
						.size(56.dp)
						.ultraPressScale(fabInteraction, pressedScale = 0.90f)
						.ultraLiquidGlass(
							backdrop = LocalBackdrop.current,
							shape = CircleShape,
							blurRadius = 6.dp,
							refractionHeight = 18.dp,
							refractionAmount = 26.dp,
							allowTilt = false,
							tintColor = MiuixTheme.colorScheme.primary.copy(alpha = 0.72f),
							fallbackColor = MiuixTheme.colorScheme.primary,
						)
						.clip(CircleShape)
						.clickable(
							interactionSource = fabInteraction,
							indication = LocalIndication.current,
							onClick = {
								performHaptic(UltraHaptic.Tap)
								showElementPicker = true
							},
						)
				) {
					Icon(
						imageVector = MiuixIcons.Glass.Add,
						contentDescription = stringResource(id = com.sapuseven.untis.core.ui.R.string.all_add),
						tint = MiuixTheme.colorScheme.onPrimary,
						modifier = Modifier.size(24.dp),
					)
				}
			}
		},
		bottomBar = {
			(uiState as? RoomFinderUiState.Success)?.let { success ->
				Box(
					modifier = if (useExternalDock) {
						Modifier
							.fillMaxWidth()
							.navigationBarsPadding()
							.padding(bottom = 84.dp)
					} else {
						Modifier.fillMaxWidth()
					}
				) {
					RoomFinderHourSelector(
						visible = success.roomList.isNotEmpty(),
						hourState = success.hourState,
						applyNavigationBarInsets = !useExternalDock,
					) {
						viewModel.selectHour(it)
					}
				}
			}
		},
		contentWindowInsets = WindowInsets.None
	) { innerPadding ->
		Box(
			contentAlignment = Alignment.Center,
			modifier = Modifier.fillMaxSize()
		) {
			when (val state = uiState) {
				is RoomFinderUiState.Loading -> {}
				is RoomFinderUiState.Success -> {
					LazyColumn(
						verticalArrangement = Arrangement.spacedBy(8.dp),
						contentPadding = PaddingValues(
							start = 12.dp,
							end = 12.dp,
							top = innerPadding.calculateTopPadding() + 8.dp,
							bottom = innerPadding.calculateBottomPadding() + if (useExternalDock) 16.dp else 88.dp
						),
						modifier = Modifier.fillMaxSize()
					) {
						items(state.roomList, key = { it.room.elementId }) { item ->
							val rawElement = state.elements[ElementType.ROOM]?.find { element -> element.id == item.room.elementId }
							val displayElement = rawElement?.let { if (isDemoMode) DemoDataMasker.maskElement(it) else it }
							RoomListItem(
								element = displayElement,
								itemData = item,
								hourState = state.hourState,
								onDelete = { viewModel.deleteRoom(item.room) },
								onClick = { onRoomClick(item.room.elementId) },
								modifier = Modifier.animateItem()
							)
						}
					}

					AnimatedVisibility(
						visible = state.roomList.isEmpty(),
						enter = fadeIn(),
						exit = fadeOut()
					) {
						RoomFinderListEmpty(modifier = Modifier.padding(innerPadding))
					}
				}
			}
		}
	}

	AnimatedVisibility(
		visible = showElementPicker,
		enter = fullscreenDialogAnimationEnter(),
		exit = fullscreenDialogAnimationExit()
	) {
		(uiState as? RoomFinderUiState.Success)?.let { success ->
			ElementPickerDialogFullscreen(
				title = {
					Text(
						text = stringResource(id = com.sapuseven.untis.core.ui.R.string.all_add),
						style = MiuixTheme.textStyles.title3,
						fontWeight = FontWeight.SemiBold
					)
				},
				multiSelect = true,
				hideTypeSelection = true,
				initialType = ElementType.ROOM,
				onDismiss = {
					@Suppress("AssignedValueIsNeverRead")
					showElementPicker = false
				},
				onMultiSelect = { viewModel.addRooms(it) },
				elements = remember(success.elements, isDemoMode) {
					if (isDemoMode) DemoDataMasker.maskElementsMap(success.elements) else success.elements
				}
			)
		}
	}
}

@Composable
fun RoomFinderEmbeddedContent(
	contentPadding: PaddingValues,
	showElementPicker: Boolean,
	onShowElementPickerChange: (Boolean) -> Unit,
	onRoomClick: (id: Long) -> Unit,
	viewModel: RoomFinderViewModel = hiltViewModel(),
) {
	val uiState by viewModel.uiState.collectAsStateWithLifecycle()
	val isDemoMode = LocalDemoMode.current

	Box(
		contentAlignment = Alignment.Center,
		modifier = Modifier.fillMaxSize()
	) {
		when (val state = uiState) {
			is RoomFinderUiState.Loading -> {}
			is RoomFinderUiState.Success -> {
				LazyColumn(
					verticalArrangement = Arrangement.spacedBy(8.dp),
					contentPadding = PaddingValues(
						start = 12.dp,
						end = 12.dp,
						top = contentPadding.calculateTopPadding() + 8.dp,
						bottom = contentPadding.calculateBottomPadding() + if (state.roomList.isNotEmpty()) 88.dp else 16.dp
					),
					modifier = Modifier.fillMaxSize()
				) {
					items(state.roomList, key = { it.room.elementId }) { item ->
						val rawElement = state.elements[ElementType.ROOM]?.find { element -> element.id == item.room.elementId }
						val displayElement = rawElement?.let { if (isDemoMode) DemoDataMasker.maskElement(it) else it }
						RoomListItem(
							element = displayElement,
							itemData = item,
							hourState = state.hourState,
							onDelete = { viewModel.deleteRoom(item.room) },
							onClick = { onRoomClick(item.room.elementId) },
							modifier = Modifier.animateItem()
						)
					}
				}

				AnimatedVisibility(
					visible = state.roomList.isEmpty(),
					enter = fadeIn(),
					exit = fadeOut()
				) {
					RoomFinderListEmpty(
						modifier = Modifier
							.padding(contentPadding)
							.clip(SquircleShape(16.dp))
							.clickable { onShowElementPickerChange(true) }
					)
				}

				Box(
					modifier = Modifier
						.align(Alignment.BottomCenter)
						.fillMaxWidth()
						.padding(bottom = contentPadding.calculateBottomPadding())
				) {
					RoomFinderHourSelector(
						visible = state.roomList.isNotEmpty(),
						hourState = state.hourState,
						applyNavigationBarInsets = false,
					) {
						viewModel.selectHour(it)
					}
				}
			}
		}
	}

	AnimatedVisibility(
		visible = showElementPicker,
		enter = fullscreenDialogAnimationEnter(),
		exit = fullscreenDialogAnimationExit()
	) {
		(uiState as? RoomFinderUiState.Success)?.let { success ->
			ElementPickerDialogFullscreen(
				title = {
					Text(
						text = stringResource(id = com.sapuseven.untis.core.ui.R.string.all_add),
						style = MiuixTheme.textStyles.title3,
						fontWeight = FontWeight.SemiBold
					)
				},
				multiSelect = true,
				hideTypeSelection = true,
				initialType = ElementType.ROOM,
				onDismiss = { onShowElementPickerChange(false) },
				onMultiSelect = { viewModel.addRooms(it) },
				elements = remember(success.elements, isDemoMode) {
					if (isDemoMode) DemoDataMasker.maskElementsMap(success.elements) else success.elements
				}
			)
		}
	}
}

@Composable
fun RoomFinderListEmpty(modifier: Modifier = Modifier) {
	val bodyFontSize = MiuixTheme.textStyles.body1.fontSize
	val annotatedString = buildAnnotatedString {
		val text = stringResource(R.string.feature_roomfinder_no_rooms)
		append(text.substringBefore("+"))
		appendInlineContent(id = "add")
		append(text.substringAfter("+"))
	}

	val inlineContentMap = mapOf(
		"add" to InlineTextContent(
			Placeholder(bodyFontSize, bodyFontSize, PlaceholderVerticalAlign.TextCenter)
		) {
			Icon(
				imageVector = MiuixIcons.Glass.Add,
				modifier = Modifier.fillMaxSize(),
				tint = MiuixTheme.colorScheme.onSurfaceVariantSummary,
				contentDescription = "+"
			)
		}
	)

	Text(
		text = annotatedString,
		style = MiuixTheme.textStyles.body1,
		color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
		textAlign = TextAlign.Center,
		inlineContent = inlineContentMap,
		modifier = modifier.padding(24.dp)
	)
}

@Composable
fun RoomFinderHourSelector(
	visible: Boolean,
	hourState: HourState,
	applyNavigationBarInsets: Boolean = true,
	onSelectionChange: (Int?) -> Unit
) = with(hourState) {
	val speedScale = LocalAnimationSpeedScale.current
	AnimatedVisibility(
		visible = visible,
		enter = fadeIn(ultraTween(200, speedScale)) + expandVertically(ultraSmoothSpring(speedScale)),
		exit = fadeOut(ultraTween(160, speedScale)) + shrinkVertically(ultraTween(180, speedScale))
	) {
		val isDark = LocalIsDarkTheme.current
		Box(
			modifier = Modifier
				.fillMaxWidth()
				.then(
					if (applyNavigationBarInsets) {
						Modifier
							.liquidGlassBar(
								backdrop = LocalBackdrop.current,
								shape = RectangleShape,
								blurRadius = 30.dp,
								darkAlpha = 0.74f,
								lightAlpha = 0.80f,
								edge = EdgeSpecular.Top,
							)
							.windowInsetsPadding(WindowInsets.navigationBars)
					} else {
						Modifier
					}
				)
		) {
			hours[selectedIndex].let { hour ->
				UltraSurfaceCard(
					cornerRadius = 16.dp,
					onClick = { onSelectionChange(null) },
					backgroundColor = UltraPalette.card(isDark).copy(alpha = 0.76f),
					insideMargin = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
					modifier = Modifier
						.fillMaxWidth()
						.padding(horizontal = 12.dp, vertical = 8.dp)
				) {
					Row(
						verticalAlignment = Alignment.CenterVertically,
						modifier = Modifier.fillMaxWidth()
					) {
						IconButton(
							enabled = selectedIndex > 0,
							onClick = { onSelectionChange(selectedIndex - 1) }
						) {
							Icon(
								imageVector = MiuixIcons.Glass.ChevronBackward,
								contentDescription = stringResource(id = R.string.feature_roomfinder_image_previous_hour),
								tint = MiuixTheme.colorScheme.onSurface
							)
						}

						Column(
							horizontalAlignment = Alignment.CenterHorizontally,
							modifier = Modifier.weight(1f)
						) {
							Text(
								text = stringResource(
									id = R.string.feature_roomfinder_current_hour,
									hour.day.dayOfWeek.getDisplayName(TextStyle.FULL_STANDALONE, Locale.getDefault()),
									hour.unit.label
								),
								style = MiuixTheme.textStyles.body1,
								fontWeight = FontWeight.SemiBold,
								textAlign = TextAlign.Center,
								color = MiuixTheme.colorScheme.onSurface
							)
							Text(
								text = stringResource(
									id = R.string.feature_roomfinder_current_hour_time,
									hour.unit.startTime.toJavaLocalTime()
										.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)),
									hour.unit.endTime.toJavaLocalTime()
										.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
								),
								style = MiuixTheme.textStyles.footnote1,
								textAlign = TextAlign.Center,
								color = MiuixTheme.colorScheme.onSurfaceVariantSummary
							)
						}

						IconButton(
							enabled = selectedIndex < hours.lastIndex,
							onClick = { onSelectionChange(selectedIndex + 1) }
						) {
							Icon(
								imageVector = MiuixIcons.Glass.ChevronForward,
								contentDescription = stringResource(id = R.string.feature_roomfinder_image_next_hour),
								tint = MiuixTheme.colorScheme.onSurface
							)
						}
					}
				}
			}
		}
	}
}

@Composable
fun RoomListItem(
	element: Element?,
	itemData: RoomFinderItemData,
	hourState: HourState,
	modifier: Modifier = Modifier,
	onClick: (() -> Unit)? = null,
	onDelete: (() -> Unit)? = null,
) {
	val state = itemData.freeHoursAt(hourState.selectedIndex)
	val currentDay = hourState.selected.day
	val hoursLeftInDay = hourState.hours.drop(hourState.selectedIndex).count { it.day == currentDay }
	val hoursLeftInWeek = hourState.hours.drop(hourState.selectedIndex).count()

	val isLoading = itemData.states.isEmpty()
	val isFree = !isLoading && state > 0
	val isOccupied = !isLoading && state == 0
	val isDark = LocalIsDarkTheme.current

	UltraSurfaceCard(
		onClick = onClick,
		cornerRadius = 16.dp,
		insideMargin = PaddingValues(0.dp),
		modifier = modifier.fillMaxWidth()
	) {
		Row(
			verticalAlignment = Alignment.CenterVertically,
			modifier = Modifier
				.fillMaxWidth()
				.padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp)
		) {
			Box(
				contentAlignment = Alignment.Center,
				modifier = Modifier
					.size(36.dp)
					.clip(SquircleShape(10.dp))
					.background(
						when {
							isOccupied -> MiuixTheme.colorScheme.error.copy(alpha = 0.14f)
							isFree -> MiuixTheme.colorScheme.primary.copy(alpha = 0.14f)
							else -> UltraPalette.raised(isDark)
						}
					)
			) {
				if (isLoading) {
					SmallCircularProgressIndicator()
				} else {
					Icon(
						painter = painterResource(
							id = when {
								isOccupied -> R.drawable.feature_roomfinder_cross
								isFree -> R.drawable.feature_roomfinder_check
								else -> R.drawable.feature_roomfinder_error
							}
						),
						tint = when {
							isOccupied -> MiuixTheme.colorScheme.error
							isFree -> MiuixTheme.colorScheme.primary
							else -> LocalContentColor.current
						},
						contentDescription = stringResource(id = R.string.feature_roomfinder_image_availability_indicator),
						modifier = Modifier.size(18.dp)
					)
				}
			}

			Spacer(Modifier.width(12.dp))

			Column(modifier = Modifier.weight(1f)) {
				Text(
					text = element?.longName ?: itemData.room.elementId.toString(),
					fontWeight = FontWeight.Medium,
					color = UltraPalette.textPrimary(isDark)
				)
				Text(
					text = when {
						isLoading -> stringResource(R.string.feature_roomfinder_loading_data)
						isOccupied -> stringResource(R.string.feature_roomfinder_item_desc_occupied)
						state >= hoursLeftInWeek -> stringResource(R.string.feature_roomfinder_item_desc_free_week)
						state >= hoursLeftInDay -> stringResource(R.string.feature_roomfinder_item_desc_free_day)
						isFree -> pluralStringResource(R.plurals.feature_roomfinder_item_desc, state, state)
						else -> stringResource(R.string.feature_roomfinder_error)
					},
					style = MiuixTheme.textStyles.body2,
					color = UltraPalette.textSecondary(isDark)
				)
			}

			onDelete?.let {
				IconButton(onClick = it) {
					Icon(
						imageVector = MiuixIcons.Glass.Delete,
						contentDescription = stringResource(id = R.string.feature_roomfinder_delete_item),
						tint = MiuixTheme.colorScheme.onSurfaceVariantSummary
					)
				}
			}
		}
	}
}
