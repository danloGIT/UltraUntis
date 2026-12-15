package com.sapuseven.untis.feature.timetable

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sapuseven.untis.core.model.timetable.Element
import com.sapuseven.untis.core.model.timetable.ElementType
import com.sapuseven.untis.core.model.user.User
import com.sapuseven.untis.core.ui.animation.fullscreenDialogAnimationEnter
import com.sapuseven.untis.core.ui.animation.fullscreenDialogAnimationExit
import com.sapuseven.untis.core.ui.common.LocalAnimationSpeedScale
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraBottomSheet
import com.sapuseven.untis.core.ui.common.UltraDialog
import com.sapuseven.untis.core.ui.common.UltraHaptic
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.UltraProgressiveBlurContainer
import com.sapuseven.untis.core.ui.common.UltraSurfaceCard
import com.sapuseven.untis.core.ui.common.rememberUltraHaptics
import com.sapuseven.untis.core.ui.common.ultraPressScale
import com.sapuseven.untis.core.ui.common.ultraTween
import com.sapuseven.untis.core.ui.dev.DemoDataMasker
import com.sapuseven.untis.core.ui.dialogs.ElementPickerDialogFullscreen
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Ok
import top.yukonga.miuix.kmp.icon.glass.Add
import top.yukonga.miuix.kmp.icon.glass.Close
import top.yukonga.miuix.kmp.icon.glass.Delete
import top.yukonga.miuix.kmp.icon.glass.Edit
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun TimetableSwitcherSheet(
	show: Boolean,
	isDark: Boolean,
	isDemoMode: Boolean,
	currentElement: Element?,
	currentElementIsPersonal: Boolean,
	bookmarks: List<Element>,
	lastSyncLabel: String,
	getBookmarkDisplayName: (Element) -> String,
	onDismiss: () -> Unit,
	onSelectPersonal: () -> Unit,
	onSelectBookmark: (Element) -> Unit,
	onDeleteBookmark: (Element) -> Unit,
	onAddBookmark: () -> Unit,
	onOpenDirectory: (ElementType) -> Unit,
) {
	UltraBottomSheet(
		show = show,
		onDismissRequest = onDismiss,
		title = stringResource(id = R.string.feature_timetable_navigation_timetables),
		showEdgeBlur = false,
		endAction = {
			IconButton(onClick = onDismiss) {
				Icon(
					imageVector = MiuixIcons.Glass.Close,
					contentDescription = stringResource(id = R.string.feature_timetable_close),
					tint = UltraPalette.textPrimary(isDark)
				)
			}
		}
	) {
		val scrollState = rememberScrollState()
		UltraProgressiveBlurContainer(
			modifier = Modifier.fillMaxWidth(),
			topBlurHeight = 24.dp,
			bottomBlurHeight = 28.dp,
			showTopBlur = scrollState.canScrollBackward,
			showBottomBlur = scrollState.canScrollForward,
		) {
			Column(
				verticalArrangement = Arrangement.spacedBy(12.dp),
				modifier = Modifier
					.fillMaxWidth()
					.verticalScroll(scrollState)
					.navigationBarsPadding()
					.padding(bottom = 8.dp)
			) {
			SmallTitle(
				text = stringResource(id = R.string.feature_timetable_favourites),
				insideMargin = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
			)

			UltraSurfaceCard(
				cornerRadius = 16.dp,
				insideMargin = PaddingValues(vertical = 4.dp),
				modifier = Modifier.fillMaxWidth()
			) {
				SwitcherSheetRow(
					iconRes = com.sapuseven.untis.core.ui.R.drawable.core_ui_personal,
					label = stringResource(id = R.string.feature_timetable_personal_timetable),
					selected = currentElementIsPersonal,
					isDark = isDark,
					onClick = {
						onDismiss()
						onSelectPersonal()
					}
				)

				bookmarks.forEach { bookmark ->
					HorizontalDivider(
						color = UltraPalette.hairline(isDark),
						modifier = Modifier.padding(horizontal = 16.dp)
					)
					SwitcherSheetRow(
						iconRes = when (bookmark.type) {
							ElementType.CLASS -> com.sapuseven.untis.core.ui.R.drawable.core_ui_classes
							ElementType.TEACHER -> com.sapuseven.untis.core.ui.R.drawable.core_ui_teachers
							ElementType.SUBJECT -> com.sapuseven.untis.core.ui.R.drawable.core_ui_subject
							ElementType.ROOM -> com.sapuseven.untis.core.ui.R.drawable.core_ui_rooms
							else -> com.sapuseven.untis.core.ui.R.drawable.core_ui_personal
						},
						label = if (isDemoMode) {
							DemoDataMasker.maskElement(bookmark).let { it.longName.ifBlank { it.shortName } }
						} else {
							getBookmarkDisplayName(bookmark)
						},
						selected = !currentElementIsPersonal && currentElement?.equals(bookmark) == true,
						isDark = isDark,
						trailingContent = {
							IconButton(onClick = { onDeleteBookmark(bookmark) }) {
								Icon(
									imageVector = MiuixIcons.Glass.Delete,
									contentDescription = stringResource(id = R.string.feature_timetable_delete),
									tint = UltraPalette.textMuted(isDark),
									modifier = Modifier.size(18.dp)
								)
							}
						},
						onClick = {
							onDismiss()
							onSelectBookmark(bookmark)
						}
					)
				}

				HorizontalDivider(
					color = UltraPalette.hairline(isDark),
					modifier = Modifier.padding(horizontal = 16.dp)
				)
				val addBookmarkInteraction = remember { MutableInteractionSource() }
				val performBookmarkHaptic = rememberUltraHaptics()
				Row(
					verticalAlignment = Alignment.CenterVertically,
					modifier = Modifier
						.fillMaxWidth()
						.ultraPressScale(addBookmarkInteraction, pressedScale = 0.98f)
						.clickable(
							interactionSource = addBookmarkInteraction,
							indication = LocalIndication.current,
						) {
							performBookmarkHaptic(UltraHaptic.Tap)
							onDismiss()
							onAddBookmark()
						}
						.padding(horizontal = 16.dp, vertical = 12.dp)
				) {
					Box(
						contentAlignment = Alignment.Center,
						modifier = Modifier
							.size(32.dp)
							.clip(SquircleShape(8.dp))
							.background(UltraPalette.raised(isDark))
					) {
						Icon(
							imageVector = MiuixIcons.Glass.Add,
							contentDescription = null,
							tint = MiuixTheme.colorScheme.primary,
							modifier = Modifier.size(18.dp)
						)
					}
					Spacer(Modifier.width(12.dp))
					Text(
						text = stringResource(id = R.string.feature_timetable_add_bookmark),
						fontSize = 14.sp,
						fontWeight = FontWeight.Medium,
						color = MiuixTheme.colorScheme.primary
					)
				}
			}

			SmallTitle(
				text = stringResource(id = R.string.feature_timetable_navigation_timetables),
				insideMargin = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
			)

			Row(
				horizontalArrangement = Arrangement.spacedBy(8.dp),
				modifier = Modifier.fillMaxWidth()
			) {
				DirectoryQuickCard(
					iconRes = com.sapuseven.untis.core.ui.R.drawable.core_ui_classes,
					label = stringResource(id = R.string.feature_timetable_classes),
					isDark = isDark,
					onClick = {
						onDismiss()
						onOpenDirectory(ElementType.CLASS)
					},
					modifier = Modifier.weight(1f)
				)
				DirectoryQuickCard(
					iconRes = com.sapuseven.untis.core.ui.R.drawable.core_ui_teachers,
					label = stringResource(id = R.string.feature_timetable_teachers),
					isDark = isDark,
					onClick = {
						onDismiss()
						onOpenDirectory(ElementType.TEACHER)
					},
					modifier = Modifier.weight(1f)
				)
				DirectoryQuickCard(
					iconRes = com.sapuseven.untis.core.ui.R.drawable.core_ui_rooms,
					label = stringResource(id = R.string.feature_timetable_rooms),
					isDark = isDark,
					onClick = {
						onDismiss()
						onOpenDirectory(ElementType.ROOM)
					},
					modifier = Modifier.weight(1f)
				)
			}

			Text(
				text = lastSyncLabel,
				style = TextStyle(fontFeatureSettings = "tnum", fontSize = 12.sp),
				color = UltraPalette.textMuted(isDark),
				textAlign = TextAlign.Center,
				modifier = Modifier
					.fillMaxWidth()
					.padding(top = 4.dp)
			)
		}
		}
	}
}

@Composable
internal fun TimetableProfileSheet(
	show: Boolean,
	isDark: Boolean,
	isDemoMode: Boolean,
	activeUser: User?,
	userList: List<User>,
	onDismiss: () -> Unit,
	onSwitchUser: (User) -> Unit,
	onManageUsers: () -> Unit,
) {
	UltraBottomSheet(
		show = show,
		onDismissRequest = onDismiss,
		title = stringResource(id = com.sapuseven.untis.core.ui.R.string.core_ui_profiles_show),
		showEdgeBlur = false,
		endAction = {
			IconButton(onClick = onDismiss) {
				Icon(
					imageVector = MiuixIcons.Glass.Close,
					contentDescription = stringResource(id = R.string.feature_timetable_close),
					tint = UltraPalette.textPrimary(isDark)
				)
			}
		}
	) {
		val scrollState = rememberScrollState()
		UltraProgressiveBlurContainer(
			modifier = Modifier.fillMaxWidth(),
			topBlurHeight = 24.dp,
			bottomBlurHeight = 28.dp,
			showTopBlur = scrollState.canScrollBackward,
			showBottomBlur = scrollState.canScrollForward,
		) {
			Column(
				verticalArrangement = Arrangement.spacedBy(12.dp),
				modifier = Modifier
					.fillMaxWidth()
					.verticalScroll(scrollState)
					.navigationBarsPadding()
					.padding(bottom = 8.dp)
			) {
			UltraSurfaceCard(
				cornerRadius = 16.dp,
				insideMargin = PaddingValues(vertical = 4.dp),
				modifier = Modifier.fillMaxWidth()
			) {
				userList.forEachIndexed { idx, user ->
					if (idx > 0) {
						HorizontalDivider(
							color = UltraPalette.hairline(isDark),
							modifier = Modifier.padding(horizontal = 16.dp)
						)
					}
					val performHaptic = rememberUltraHaptics()
					val isSelected = activeUser?.id == user.id
					val rowDisplayName = if (isDemoMode) DemoDataMasker.maskUserName(user.displayName, user.id) else user.displayName
					val initial = rowDisplayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "U"
					Row(
						verticalAlignment = Alignment.CenterVertically,
						modifier = Modifier
							.fillMaxWidth()
							.clickable {
								performHaptic(UltraHaptic.Tap)
								onDismiss()
								onSwitchUser(user)
							}
							.padding(horizontal = 16.dp, vertical = 12.dp)
					) {
						Box(
							contentAlignment = Alignment.Center,
							modifier = Modifier
								.size(32.dp)
								.clip(CircleShape)
								.background(
									if (isSelected) MiuixTheme.colorScheme.primary
									else UltraPalette.raised(isDark)
								)
						) {
							Text(
								text = initial,
								fontSize = 13.sp,
								fontWeight = FontWeight.SemiBold,
								color = if (isSelected) MiuixTheme.colorScheme.onPrimary else UltraPalette.textPrimary(isDark)
							)
						}
						Spacer(Modifier.width(12.dp))
						Text(
							text = rowDisplayName,
							fontSize = 15.sp,
							fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
							color = UltraPalette.textPrimary(isDark),
							modifier = Modifier.weight(1f)
						)
						if (isSelected) {
							Icon(
								imageVector = MiuixIcons.Ok,
								contentDescription = null,
								tint = MiuixTheme.colorScheme.primary,
								modifier = Modifier.size(18.dp)
							)
						}
					}
				}
			}

			UltraSurfaceCard(
				cornerRadius = 16.dp,
				insideMargin = PaddingValues(16.dp),
				onClick = {
					onDismiss()
					onManageUsers()
				},
				modifier = Modifier.fillMaxWidth()
			) {
				Row(
					verticalAlignment = Alignment.CenterVertically,
					horizontalArrangement = Arrangement.spacedBy(12.dp),
					modifier = Modifier.fillMaxWidth()
				) {
					Box(
						contentAlignment = Alignment.Center,
						modifier = Modifier
							.size(32.dp)
							.clip(SquircleShape(8.dp))
							.background(UltraPalette.raised(isDark))
					) {
						Icon(
							imageVector = MiuixIcons.Glass.Edit,
							contentDescription = null,
							tint = UltraPalette.textSecondary(isDark),
							modifier = Modifier.size(18.dp)
						)
					}
					Text(
						text = stringResource(id = com.sapuseven.untis.core.ui.R.string.core_ui_userlist),
						fontSize = 15.sp,
						fontWeight = FontWeight.Medium,
						color = UltraPalette.textPrimary(isDark)
					)
				}
			}
		}
		}
	}
}

@Composable
internal fun TimetablePickerOverlays(
	showElementPickerType: ElementType?,
	showBookmarksPicker: ElementType?,
	bookmarkToDelete: Element?,
	elements: Map<ElementType, List<Element>>,
	hideTypeSelectionPersonal: Boolean,
	onDismissElementPicker: () -> Unit,
	onSelectElement: (Element?) -> Unit,
	onDismissBookmarksPicker: () -> Unit,
	onAddBookmark: (Element) -> Unit,
	onDismissBookmarkDelete: () -> Unit,
	onConfirmBookmarkDelete: (Element) -> Unit,
) {
	AnimatedVisibility(
		visible = showElementPickerType != null,
		enter = fullscreenDialogAnimationEnter(),
		exit = fullscreenDialogAnimationExit()
	) {
		ElementPickerDialogFullscreen(
			title = {
				Text(
					text = stringResource(R.string.feature_timetable_elementpicker_timetable_select),
					style = MiuixTheme.textStyles.title3,
					fontWeight = FontWeight.SemiBold
				)
			},
			elements = elements,
			hideTypeSelectionPersonal = hideTypeSelectionPersonal,
			initialType = showElementPickerType ?: ElementType.CLASS,
			onDismiss = { onDismissElementPicker() },
			onSelect = onSelectElement,
		)
	}

	AnimatedVisibility(
		visible = showBookmarksPicker != null,
		enter = fullscreenDialogAnimationEnter(),
		exit = fullscreenDialogAnimationExit()
	) {
		ElementPickerDialogFullscreen(
			title = {
				Text(
					text = stringResource(R.string.feature_timetable_add_bookmark),
					style = MiuixTheme.textStyles.title3,
					fontWeight = FontWeight.SemiBold
				)
			},
			elements = elements,
			hideTypeSelectionPersonal = true,
			initialType = showBookmarksPicker,
			onDismiss = { onDismissBookmarksPicker() },
			onSelect = { item ->
				item?.let(onAddBookmark)
			}
		)
	}

	UltraDialog(
		show = bookmarkToDelete != null,
		summary = stringResource(id = R.string.feature_timetable_delete_bookmark_dialog_message),
		onDismissRequest = onDismissBookmarkDelete
	) {
		Row(
			horizontalArrangement = Arrangement.spacedBy(8.dp),
			modifier = Modifier.fillMaxWidth()
		) {
			TextButton(
				text = stringResource(id = R.string.feature_timetable_cancel),
				onClick = onDismissBookmarkDelete,
				modifier = Modifier.weight(1f)
			)
			TextButton(
				text = stringResource(id = R.string.feature_timetable_delete),
				colors = ButtonDefaults.textButtonColorsPrimary(),
				onClick = {
					bookmarkToDelete?.let(onConfirmBookmarkDelete)
				},
				modifier = Modifier.weight(1f)
			)
		}
	}
}

@Composable
private fun SwitcherSheetRow(
	iconRes: Int,
	label: String,
	selected: Boolean,
	isDark: Boolean,
	trailingContent: (@Composable () -> Unit)? = null,
	onClick: () -> Unit,
) {
	val performHaptic = rememberUltraHaptics()
	val speedScale = LocalAnimationSpeedScale.current
	val rowInteraction = remember { MutableInteractionSource() }
	Row(
		verticalAlignment = Alignment.CenterVertically,
		modifier = Modifier
			.fillMaxWidth()
			.ultraPressScale(rowInteraction, pressedScale = 0.98f)
			.clickable(
				interactionSource = rowInteraction,
				indication = LocalIndication.current,
			) {
				performHaptic(UltraHaptic.Tap)
				onClick()
			}
			.padding(start = 16.dp, end = if (trailingContent != null) 6.dp else 16.dp, top = 12.dp, bottom = 12.dp)
	) {
		val labelColor by animateColorAsState(
			targetValue = if (selected) MiuixTheme.colorScheme.primary else UltraPalette.textPrimary(isDark),
			animationSpec = ultraTween(220, speedScale),
			label = "switcherItemColor",
		)
		val iconTint by animateColorAsState(
			targetValue = if (selected) MiuixTheme.colorScheme.primary else UltraPalette.textSecondary(isDark),
			animationSpec = ultraTween(220, speedScale),
			label = "switcherIconTint",
		)
		Box(
			contentAlignment = Alignment.Center,
			modifier = Modifier
				.size(32.dp)
				.clip(SquircleShape(8.dp))
				.background(
					if (selected) MiuixTheme.colorScheme.primary.copy(alpha = 0.16f)
					else UltraPalette.raised(isDark)
				)
		) {
			Icon(
				painter = painterResource(id = iconRes),
				contentDescription = null,
				tint = iconTint,
				modifier = Modifier.size(18.dp)
			)
		}
		Spacer(Modifier.width(12.dp))
		Text(
			text = label,
			fontSize = 15.sp,
			fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
			color = labelColor,
			modifier = Modifier.weight(1f)
		)
		trailingContent?.invoke()
		if (selected && trailingContent == null) {
			Icon(
				imageVector = MiuixIcons.Ok,
				contentDescription = null,
				tint = MiuixTheme.colorScheme.primary,
				modifier = Modifier.size(18.dp)
			)
		}
	}
}

@Composable
private fun DirectoryQuickCard(
	iconRes: Int,
	label: String,
	isDark: Boolean,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
) {
	UltraSurfaceCard(
		cornerRadius = 14.dp,
		insideMargin = PaddingValues(horizontal = 8.dp, vertical = 12.dp),
		onClick = onClick,
		modifier = modifier
	) {
		Column(
			horizontalAlignment = Alignment.CenterHorizontally,
			verticalArrangement = Arrangement.spacedBy(6.dp),
			modifier = Modifier.fillMaxWidth()
		) {
			Icon(
				painter = painterResource(id = iconRes),
				contentDescription = label,
				tint = UltraPalette.textSecondary(isDark),
				modifier = Modifier.size(20.dp)
			)
			Text(
				text = label,
				fontSize = 12.sp,
				fontWeight = FontWeight.Medium,
				color = UltraPalette.textPrimary(isDark),
				maxLines = 1,
				overflow = TextOverflow.Ellipsis
			)
		}
	}
}

@Composable
internal fun formatTimeDiff(s: Long?): String {
	val MINUTE = 60
	val HOUR = 60 * MINUTE
	val DAY = 24 * HOUR

	if (s == null) return stringResource(R.string.feature_timetable_last_refreshed_never)

	return when {
		s < MINUTE -> stringResource(R.string.feature_timetable_time_diff_just_now)
		s < HOUR -> pluralStringResource(
			R.plurals.feature_timetable_time_diff_minutes, (s / MINUTE).toInt(), s / MINUTE
		)

		s < DAY -> pluralStringResource(
			R.plurals.feature_timetable_time_diff_hours, (s / HOUR).toInt(), s / HOUR
		)

		else -> pluralStringResource(
			R.plurals.feature_timetable_time_diff_days, (s / DAY).toInt(), s / DAY
		)
	}
}
