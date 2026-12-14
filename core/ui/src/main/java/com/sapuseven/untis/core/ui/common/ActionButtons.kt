package com.sapuseven.untis.core.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import io.github.suqi8.coui.kmp.basic.HorizontalDivider
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.IconButton
import io.github.suqi8.coui.kmp.basic.Text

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
					imageVector = UltraIcons.ContactsCircle,
					contentDescription = stringResource(id = R.string.core_ui_profiles_show),
					tint = UltraTheme.colorScheme.onSurface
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
					imageVector = UltraIcons.ContactsCircle,
					contentDescription = stringResource(id = R.string.core_ui_profiles_show),
					tint = UltraTheme.colorScheme.onSurface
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
							fallbackColor = UltraTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
						)
						.padding(6.dp)
				) {
					Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
						users.forEach { user ->
							val isSelected = currentSelection?.id == user.id
							Row(
								verticalAlignment = Alignment.CenterVertically,
								modifier = Modifier
									.fillMaxWidth()
									.clip(RoundedCornerShape(12.dp))
									.background(
										if (isSelected) UltraTheme.colorScheme.primaryContainer.copy(alpha = 0.56f)
										else Color.Transparent
									)
									.clickable {
										expanded = false
										onSelectionChange(user)
									}
									.padding(horizontal = 14.dp, vertical = 12.dp)
							) {
								Text(
									text = user.displayName,
									style = UltraTheme.textStyles.body1,
									fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
									color = if (isSelected) UltraTheme.colorScheme.onPrimaryContainer else UltraTheme.colorScheme.onSurface,
									modifier = Modifier.weight(1f)
								)
								if (isSelected) {
									Spacer(Modifier.width(8.dp))
									Icon(
										imageVector = UltraIcons.Ok,
										contentDescription = null,
										tint = UltraTheme.colorScheme.primary,
										modifier = Modifier.size(18.dp)
									)
								}
							}
						}

						if (showProfileActions) {
							HorizontalDivider(
								color = UltraTheme.colorScheme.dividerLine.copy(alpha = 0.65f),
								modifier = Modifier.padding(vertical = 4.dp)
							)
							Row(
								verticalAlignment = Alignment.CenterVertically,
								modifier = Modifier
									.fillMaxWidth()
									.clip(RoundedCornerShape(12.dp))
									.clickable {
										expanded = false
										onActionEdit()
									}
									.padding(horizontal = 14.dp, vertical = 12.dp)
							) {
								Icon(
									imageVector = UltraIcons.Edit,
									contentDescription = null,
									tint = UltraTheme.colorScheme.onSurface,
									modifier = Modifier.size(18.dp)
								)
								Spacer(Modifier.width(10.dp))
								Text(
									text = stringResource(id = R.string.core_ui_userlist),
									style = UltraTheme.textStyles.body1,
									color = UltraTheme.colorScheme.onSurface
								)
							}
						}
					}
				}
			}
		}
	}
}
