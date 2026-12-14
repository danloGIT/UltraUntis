package com.sapuseven.untis.feature.timetable.drawer

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sapuseven.untis.core.model.timetable.Element
import com.sapuseven.untis.core.model.timetable.ElementType
import com.sapuseven.untis.core.ui.animation.fullscreenDialogAnimationEnter
import com.sapuseven.untis.core.ui.animation.fullscreenDialogAnimationExit
import com.sapuseven.untis.core.ui.branding.BrandWordmark
import com.sapuseven.untis.core.ui.common.LocalBackdrop
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraDialog
import com.sapuseven.untis.core.ui.common.ultraGlassPanel
import com.sapuseven.untis.core.ui.dev.DemoDataMasker
import com.sapuseven.untis.core.ui.dev.LocalDemoMode
import com.sapuseven.untis.core.ui.dialogs.ElementPickerDialogFullscreen
import com.sapuseven.untis.feature.timetable.R
import kotlinx.coroutines.launch
import com.sapuseven.untis.core.ui.common.UltraButtonDefaults
import com.sapuseven.untis.core.ui.common.UltraHorizontalDivider
import com.sapuseven.untis.core.ui.common.UltraIcon
import com.sapuseven.untis.core.ui.common.UltraIconButton
import com.sapuseven.untis.core.ui.common.UltraText
import com.sapuseven.untis.core.ui.common.UltraTextButton
import com.sapuseven.untis.core.ui.common.UltraTheme
import com.sapuseven.untis.core.ui.common.ultraSquircleBackground

@Stable
class UltraDrawerState(initialOpen: Boolean = false) {
	var isOpen by mutableStateOf(initialOpen)
		private set

	fun open() {
		isOpen = true
	}

	fun close() {
		isOpen = false
	}
}

@Composable
fun rememberUltraDrawerState(initialOpen: Boolean = false): UltraDrawerState =
	remember { UltraDrawerState(initialOpen) }

@Composable
fun TimetableDrawer(
	viewModel: TimetableDrawerViewModel = hiltViewModel(),
	navRoutes: List<NavItemNavigation> = emptyList(),
	drawerState: UltraDrawerState = rememberUltraDrawerState(),
	personalTimetableSelected: Boolean = false,
	displayedElement: Element? = null,
	onNavigate: (Any) -> Unit,
	onElementPicked: (Element?) -> Unit,
	content: @Composable () -> Unit
) {
	val scope = rememberCoroutineScope()
	val drawerScrollState = rememberScrollState()

	var showElementPicker by remember { mutableStateOf<ElementType?>(null) }
	var bookmarksElementPicker by remember { mutableStateOf<ElementType?>(null) }
	val rawElements by viewModel.elements.collectAsStateWithLifecycle()
	val isDemoMode = LocalDemoMode.current
	val elements = remember(rawElements, isDemoMode) {
		if (isDemoMode) DemoDataMasker.maskElementsMap(rawElements) else rawElements
	}

	BackHandler(enabled = drawerState.isOpen) {
		drawerState.close()
	}

	Box(
		modifier = Modifier
			.fillMaxSize()
			.pointerInput(viewModel.enableDrawerGestures, drawerState.isOpen) {
				if (viewModel.enableDrawerGestures && !drawerState.isOpen) {
					var totalDrag = 0f
					var edgeStarted = false
					detectHorizontalDragGestures(
						onDragStart = { offset ->
							edgeStarted = offset.x < 64.dp.toPx()
							totalDrag = 0f
						},
						onHorizontalDrag = { _, dragAmount ->
							if (edgeStarted) {
								totalDrag += dragAmount
								if (totalDrag > 48.dp.toPx()) {
									drawerState.open()
									edgeStarted = false
								}
							}
						}
					)
				}
			}
	) {
		content()

		AnimatedVisibility(
			visible = drawerState.isOpen,
			enter = fadeIn(),
			exit = fadeOut()
		) {
			Box(
				modifier = Modifier
					.fillMaxSize()
					.background(UltraTheme.colorScheme.windowDimming)
					.clickable(
						interactionSource = remember { MutableInteractionSource() },
						indication = null
					) { drawerState.close() }
			)
		}

		AnimatedVisibility(
			visible = drawerState.isOpen,
			enter = slideInHorizontally(initialOffsetX = { -it }) + fadeIn(),
			exit = slideOutHorizontally(targetOffsetX = { -it }) + fadeOut()
		) {
			Box(
				modifier = Modifier
					.width(316.dp)
					.fillMaxHeight()
					.ultraGlassPanel(
						backdrop = LocalBackdrop.current,
						shape = RoundedCornerShape(topStart = 0.dp, topEnd = 24.dp, bottomEnd = 24.dp, bottomStart = 0.dp),
						isOverlay = true,
						fallbackColor = UltraTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f),
					)
					.pointerInput(Unit) {
						var dragX = 0f
						detectHorizontalDragGestures(
							onDragStart = { dragX = 0f },
							onHorizontalDrag = { _, dragAmount ->
								dragX += dragAmount
								if (dragX < -60.dp.toPx()) {
									drawerState.close()
								}
							}
						)
					}
			) {
				Column(
					modifier = Modifier
						.fillMaxSize()
						.windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))
						.verticalScroll(drawerScrollState)
						.padding(bottom = 16.dp)
				) {
					Box(
						modifier = Modifier
							.fillMaxWidth()
							.padding(horizontal = 20.dp, vertical = 16.dp)
					) {
						BrandWordmark(
							iconSize = 30.dp,
							wordmarkHeight = 28.dp,
							textSize = 21.sp,
						)
					}

					DrawerDivider()

					DrawerText(stringResource(id = R.string.feature_timetable_favourites))

					DrawerNavRow(
						icon = painterResource(id = com.sapuseven.untis.core.ui.R.drawable.core_ui_personal),
						label = stringResource(id = R.string.feature_timetable_personal_timetable),
						selected = personalTimetableSelected,
						onClick = {
							drawerState.close()
							onElementPicked(null)
						}
					)

					val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
					val isBookmarkSelected = bookmarks.any { bookmark ->
						displayedElement?.equals(bookmark) == true
					}
					bookmarks.forEach { bookmark ->
						DrawerNavRow(
							icon = painterResource(
								id = when (bookmark.type) {
									ElementType.CLASS -> com.sapuseven.untis.core.ui.R.drawable.core_ui_classes
									ElementType.TEACHER -> com.sapuseven.untis.core.ui.R.drawable.core_ui_teachers
									ElementType.SUBJECT -> com.sapuseven.untis.core.ui.R.drawable.core_ui_subject
									ElementType.ROOM -> com.sapuseven.untis.core.ui.R.drawable.core_ui_rooms
									else -> com.sapuseven.untis.core.ui.R.drawable.core_ui_personal
								}
							),
							label = if (isDemoMode) {
								DemoDataMasker.maskElement(bookmark).let { it.longName.ifBlank { it.shortName } }
							} else {
								viewModel.getBookmarkDisplayName(bookmark)
							},
							selected = !personalTimetableSelected && displayedElement?.equals(bookmark) == true,
							trailingContent = {
								UltraIconButton(onClick = { viewModel.showBookmarkDeleteDialog(bookmark) }) {
									UltraIcon(
										painter = painterResource(id = R.drawable.feature_timetable_bookmark_remove),
										contentDescription = "Remove Bookmark",
										tint = UltraTheme.colorScheme.onSurfaceVariantSummary
									)
								}
							},
							onClick = {
								scope.launch {
									drawerState.close()
									onElementPicked(bookmark)
								}
							}
						)
					}

					DrawerNavRow(
						icon = painterResource(id = R.drawable.feature_timetable_add),
						label = stringResource(id = R.string.feature_timetable_add_bookmark),
						selected = false,
						onClick = {
							bookmarksElementPicker = ElementType.CLASS
						}
					)

					DrawerDivider()

					DrawerText(stringResource(id = R.string.feature_timetable_navigation_timetables))

					DrawerItems(
						navigationItems = navRoutes,
						disableTypeSelection = displayedElement == null || isBookmarkSelected,
						displayedElement = displayedElement,
						onElementTypeClick = {
							drawerState.close()
							showElementPicker = it
						},
						onNavigationClick = { item ->
							drawerState.close()
							onNavigate(item.route)
						}
					)
				}
			}
		}
	}

	AnimatedVisibility(
		visible = showElementPicker != null,
		enter = fullscreenDialogAnimationEnter(),
		exit = fullscreenDialogAnimationExit()
	) {
		ElementPickerDialogFullscreen(
			title = {
				UltraText(
					text = stringResource(R.string.feature_timetable_elementpicker_timetable_select),
					style = UltraTheme.textStyles.title3,
					fontWeight = FontWeight.SemiBold
				)
			},
			elements = elements,
			onDismiss = { showElementPicker = null },
			onSelect = onElementPicked,
			initialType = showElementPicker
		)
	}

	AnimatedVisibility(
		visible = bookmarksElementPicker != null,
		enter = fullscreenDialogAnimationEnter(),
		exit = fullscreenDialogAnimationExit()
	) {
		ElementPickerDialogFullscreen(
			title = {
				UltraText(
					text = stringResource(R.string.feature_timetable_add_bookmark),
					style = UltraTheme.textStyles.title3,
					fontWeight = FontWeight.SemiBold
				)
			},
			elements = elements,
			hideTypeSelectionPersonal = true,
			onDismiss = { bookmarksElementPicker = null },
			onSelect = { item ->
				item?.let {
					viewModel.onBookmarkAdd(it)
				}
			},
			initialType = bookmarksElementPicker
		)
	}

	val bookmarkToDelete = viewModel.bookmarkDeleteDialog
	UltraDialog(
		show = bookmarkToDelete != null,
		summary = stringResource(id = R.string.feature_timetable_delete_bookmark_dialog_message),
		onDismissRequest = { viewModel.dismissBookmarkDeleteDialog() }
	) {
		Row(
			horizontalArrangement = Arrangement.spacedBy(8.dp),
			modifier = Modifier.fillMaxWidth()
		) {
			UltraTextButton(
				text = stringResource(id = R.string.feature_timetable_cancel),
				onClick = { viewModel.dismissBookmarkDeleteDialog() },
				modifier = Modifier.weight(1f)
			)
			UltraTextButton(
				text = stringResource(id = R.string.feature_timetable_delete),
				colors = UltraButtonDefaults.textButtonColorsPrimary(),
				onClick = {
					bookmarkToDelete?.let { viewModel.onBookmarkRemove(it) }
				},
				modifier = Modifier.weight(1f)
			)
		}
	}
}

@Composable
private fun DrawerNavRow(
	icon: Painter,
	label: String,
	selected: Boolean,
	trailingContent: (@Composable () -> Unit)? = null,
	onClick: () -> Unit,
) {
	Row(
		verticalAlignment = Alignment.CenterVertically,
		modifier = Modifier
			.fillMaxWidth()
			.padding(horizontal = 12.dp, vertical = 2.dp)
			.clip(SquircleShape(12.dp))
			.ultraSquircleBackground(
				color = if (selected) UltraTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
				else Color.Transparent,
				cornerRadius = 12.dp
			)
			.clickable(onClick = onClick)
			.padding(start = 12.dp, end = if (trailingContent != null) 4.dp else 12.dp, top = 12.dp, bottom = 12.dp)
	) {
		UltraIcon(
			painter = icon,
			contentDescription = null,
			tint = if (selected) UltraTheme.colorScheme.primary else UltraTheme.colorScheme.onSurfaceVariantSummary,
			modifier = Modifier.size(22.dp)
		)
		Spacer(Modifier.width(14.dp))
		UltraText(
			text = label,
			style = UltraTheme.textStyles.body1,
			fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
			color = if (selected) UltraTheme.colorScheme.onPrimaryContainer else UltraTheme.colorScheme.onSurface,
			modifier = Modifier.weight(1f)
		)
		trailingContent?.invoke()
	}
}

@Composable
fun DrawerItems(
	navigationItems: List<NavItemNavigation> = emptyList(),
	disableTypeSelection: Boolean = false,
	displayedElement: Element? = null,
	onElementTypeClick: (ElementType) -> Unit,
	onNavigationClick: (item: NavItemNavigation) -> Unit,
) {
	val navItemsElementTypes = listOf(
		NavItemTimetable(
			icon = painterResource(id = com.sapuseven.untis.core.ui.R.drawable.core_ui_classes),
			label = stringResource(id = R.string.feature_timetable_classes),
			elementType = ElementType.CLASS
		),
		NavItemTimetable(
			icon = painterResource(id = com.sapuseven.untis.core.ui.R.drawable.core_ui_teachers),
			label = stringResource(id = R.string.feature_timetable_teachers),
			elementType = ElementType.TEACHER
		),
		NavItemTimetable(
			icon = painterResource(id = com.sapuseven.untis.core.ui.R.drawable.core_ui_rooms),
			label = stringResource(id = R.string.feature_timetable_rooms),
			elementType = ElementType.ROOM
		),
	)

	navItemsElementTypes.forEach { item ->
		DrawerNavRow(
			icon = item.icon,
			label = item.label,
			selected = !disableTypeSelection && item.elementType == displayedElement?.type,
			onClick = { onElementTypeClick(item.elementType) }
		)
	}

	DrawerDivider()

	navigationItems.forEach { item ->
		DrawerNavRow(
			icon = item.icon,
			label = item.label,
			selected = false,
			onClick = { onNavigationClick(item) }
		)
	}
}

@Composable
fun DrawerDivider() {
	UltraHorizontalDivider(
		color = UltraTheme.colorScheme.dividerLine,
		modifier = Modifier.padding(vertical = 8.dp, horizontal = 16.dp)
	)
}

@Composable
fun DrawerText(text: String) {
	UltraText(
		text = text,
		style = UltraTheme.textStyles.footnote1,
		color = UltraTheme.colorScheme.onSurfaceVariantSummary,
		modifier = Modifier.padding(start = 24.dp, top = 12.dp, bottom = 4.dp)
	)
}

open class NavItem(
	open val icon: Painter,
	open val label: String
)

data class NavItemTimetable(
	override val icon: Painter,
	override val label: String,
	val elementType: ElementType
) : NavItem(icon, label)

data class NavItemNavigation(
	override val icon: Painter,
	override val label: String,
	val route: Any
) : NavItem(icon, label)
