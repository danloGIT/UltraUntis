package com.sapuseven.untis.core.ui.common

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.sapuseven.untis.core.model.user.User
import com.sapuseven.untis.core.ui.R
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.ContactsCircle
import top.yukonga.miuix.kmp.icon.extended.Ok
import top.yukonga.miuix.kmp.icon.glass.Edit
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun UserSelectorAction(
	users: List<User>,
	currentSelection: User? = null,
	showProfileActions: Boolean = false,
	hideIfSingleProfile: Boolean = false,
	useGlassButton: Boolean = true,
	onSelectionChange: (User) -> Unit,
	onActionEdit: () -> Unit = {}
) {
	var expanded by remember { mutableStateOf(false) }
	val backdrop = LocalBackdrop.current

	if (!showProfileActions && hideIfSingleProfile && users.size <= 1) return

	Box {
		if (useGlassButton) {
			UltraGlassIconButton(
				onClick = { expanded = true },
				modifier = Modifier.testTag("action_users")
			) {
				Icon(
					imageVector = MiuixIcons.ContactsCircle,
					contentDescription = stringResource(id = R.string.core_ui_profiles_show),
					tint = MiuixTheme.colorScheme.onSurface
				)
			}
		} else {
			IconButton(
				onClick = { expanded = true },
				modifier = Modifier
					.size(38.dp)
					.testTag("action_users")
			) {
				Icon(
					imageVector = MiuixIcons.ContactsCircle,
					contentDescription = stringResource(id = R.string.core_ui_profiles_show),
					tint = MiuixTheme.colorScheme.onSurface
				)
			}
		}

		if (expanded) {
			Popup(
				alignment = Alignment.TopEnd,
				offset = IntOffset(0, 96),
				onDismissRequest = { expanded = false },
				properties = PopupProperties(focusable = true)
			) {
				Box(
					modifier = Modifier
						.padding(end = 12.dp)
						.widthIn(min = 216.dp, max = 284.dp)
						.ultraGlassPanel(
							backdrop = backdrop,
							shape = RoundedCornerShape(18.dp),
							isOverlay = true,
							fallbackColor = MiuixTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
						)
						.padding(6.dp)
				) {
					Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
						users.forEach { user ->
							val isSelected = currentSelection?.id == user.id
							val rowInteraction = remember { MutableInteractionSource() }
							val rowShape = remember { RoundedCornerShape(12.dp) }
							val performHaptic = rememberUltraHaptics()
							Row(
								verticalAlignment = Alignment.CenterVertically,
								modifier = Modifier
									.fillMaxWidth()
									.ultraPressScale(rowInteraction, pressedScale = 0.97f)
									.clip(rowShape)
									.background(
										if (isSelected) MiuixTheme.colorScheme.primaryContainer.copy(alpha = 0.56f)
										else Color.Transparent
									)
									.clickable(
										interactionSource = rowInteraction,
										indication = LocalIndication.current,
									) {
										performHaptic(UltraHaptic.Tap)
										expanded = false
										onSelectionChange(user)
									}
									.padding(horizontal = 14.dp, vertical = 12.dp)
							) {
								Text(
									text = user.displayName,
									style = MiuixTheme.textStyles.body1,
									fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
									color = if (isSelected) MiuixTheme.colorScheme.onPrimaryContainer else MiuixTheme.colorScheme.onSurface,
									modifier = Modifier.weight(1f)
								)
								if (isSelected) {
									Spacer(Modifier.width(8.dp))
									Icon(
										imageVector = MiuixIcons.Ok,
										contentDescription = null,
										tint = MiuixTheme.colorScheme.primary,
										modifier = Modifier.size(18.dp)
									)
								}
							}
						}

						if (showProfileActions) {
							HorizontalDivider(
								color = MiuixTheme.colorScheme.dividerLine.copy(alpha = 0.65f),
								modifier = Modifier.padding(vertical = 4.dp)
							)
							val editInteraction = remember { MutableInteractionSource() }
							val editShape = remember { RoundedCornerShape(12.dp) }
							val performHaptic = rememberUltraHaptics()
							Row(
								verticalAlignment = Alignment.CenterVertically,
								modifier = Modifier
									.fillMaxWidth()
									.ultraPressScale(editInteraction, pressedScale = 0.97f)
									.clip(editShape)
									.clickable(
										interactionSource = editInteraction,
										indication = LocalIndication.current,
									) {
										performHaptic(UltraHaptic.Tap)
										expanded = false
										onActionEdit()
									}
									.padding(horizontal = 14.dp, vertical = 12.dp)
							) {
								Icon(
									imageVector = MiuixIcons.Glass.Edit,
									contentDescription = null,
									tint = MiuixTheme.colorScheme.onSurface,
									modifier = Modifier.size(18.dp)
								)
								Spacer(Modifier.width(10.dp))
								Text(
									text = stringResource(id = R.string.core_ui_userlist),
									style = MiuixTheme.textStyles.body1,
									color = MiuixTheme.colorScheme.onSurface
								)
							}
						}
					}
				}
			}
		}
	}
}
