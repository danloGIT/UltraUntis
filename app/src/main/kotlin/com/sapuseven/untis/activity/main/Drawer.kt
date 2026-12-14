package com.sapuseven.untis.activity.main

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sapuseven.untis.R
import com.sapuseven.untis.core.database.entity.ElementEntity
import com.sapuseven.untis.core.model.timetable.ElementType
import com.sapuseven.untis.core.ui.common.UltraHorizontalDivider
import com.sapuseven.untis.core.ui.common.UltraIcon
import com.sapuseven.untis.core.ui.common.UltraTheme
import com.sapuseven.untis.core.ui.common.UltraText
import com.sapuseven.untis.core.ui.common.ultraSquircleBackground

@Composable
fun DrawerItems(
	disableTypeSelection: Boolean = false,
	displayedElement: ElementEntity? = null,
	onTimetableClick: (item: NavItemTimetable) -> Unit,
	onNavigationClick: (item: NavItemNavigation) -> Unit,
) {
	val navItemsElementTypes = listOf(
		NavItemTimetable(
			icon = painterResource(id = com.sapuseven.untis.core.ui.R.drawable.core_ui_classes),
			label = stringResource(id = R.string.all_classes),
			elementType = ElementType.CLASS
		),
		NavItemTimetable(
			icon = painterResource(id = com.sapuseven.untis.core.ui.R.drawable.core_ui_teachers),
			label = stringResource(id = R.string.all_teachers),
			elementType = ElementType.TEACHER
		),
		NavItemTimetable(
			icon = painterResource(id = com.sapuseven.untis.core.ui.R.drawable.core_ui_rooms),
			label = stringResource(id = R.string.all_rooms),
			elementType = ElementType.ROOM
		),
	)

	navItemsElementTypes.forEach { item ->
		val selected = !disableTypeSelection && item.elementType == displayedElement?.type
		Row(
			verticalAlignment = Alignment.CenterVertically,
			horizontalArrangement = Arrangement.Start,
			modifier = Modifier
				.fillMaxWidth()
				.padding(horizontal = 12.dp, vertical = 2.dp)
				.clip(RoundedCornerShape(14.dp))
				.ultraSquircleBackground(
					color = if (selected) UltraTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
					else Color.Transparent,
					cornerRadius = 14.dp
				)
				.clickable { onTimetableClick(item) }
				.padding(horizontal = 16.dp, vertical = 12.dp)
		) {
			UltraIcon(
				painter = item.icon,
				contentDescription = null,
				tint = if (selected) UltraTheme.colorScheme.primary else UltraTheme.colorScheme.onSurfaceVariantSummary,
				modifier = Modifier.size(22.dp)
			)
			Spacer(Modifier.width(14.dp))
			UltraText(
				text = item.label,
				style = UltraTheme.textStyles.body1,
				fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
				color = if (selected) UltraTheme.colorScheme.onPrimaryContainer else UltraTheme.colorScheme.onSurface
			)
		}
	}

	DrawerDivider()
}

@Composable
fun DrawerDivider() {
	UltraHorizontalDivider(
		color = UltraTheme.colorScheme.dividerLine,
		modifier = Modifier.padding(vertical = 8.dp)
	)
}

@Composable
fun DrawerText(text: String) {
	UltraText(
		text = text,
		style = UltraTheme.textStyles.footnote1,
		color = UltraTheme.colorScheme.onSurfaceVariantSummary,
		modifier = Modifier.padding(start = 28.dp, top = 16.dp, bottom = 8.dp)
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
