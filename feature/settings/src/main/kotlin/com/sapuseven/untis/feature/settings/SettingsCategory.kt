package com.sapuseven.untis.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraPalette
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.ChevronForward
import top.yukonga.miuix.kmp.theme.LocalContentColor

@Composable
fun SettingsCategoryRowContent(
	title: String,
	summary: String? = null,
	icon: (@Composable () -> Unit)? = null,
	iconColor: Color? = null,
	modifier: Modifier = Modifier,
) {
	val isDark = LocalIsDarkTheme.current
	Row(
		verticalAlignment = Alignment.CenterVertically,
		modifier = modifier
			.fillMaxWidth()
			.padding(horizontal = 12.dp, vertical = 10.dp)
	) {
		if (icon != null) {
			val iconTint = iconColor ?: UltraPalette.textSecondary(isDark)
			CompositionLocalProvider(LocalContentColor provides iconTint) {
				Box(modifier = Modifier.size(24.dp), contentAlignment = Alignment.Center) {
					icon()
				}
			}
			Spacer(Modifier.width(14.dp))
		}

		Column(modifier = Modifier.weight(1f)) {
			Text(
				text = title,
				fontSize = 15.sp,
				fontWeight = FontWeight.Medium,
				color = UltraPalette.textPrimary(isDark),
			)
			if (!summary.isNullOrBlank()) {
				Text(
					text = summary,
					fontSize = 13.sp,
					color = UltraPalette.textSecondary(isDark),
				)
			}
		}

		Spacer(Modifier.width(8.dp))

		Icon(
			imageVector = MiuixIcons.Glass.ChevronForward,
			contentDescription = null,
			tint = UltraPalette.textMuted(isDark),
			modifier = Modifier.size(16.dp)
		)
	}
}

@Composable
fun <T : Any> SettingsCategory(
	key: T,
	title: String,
	summary: String? = null,
	icon: (@Composable () -> Unit)? = null,
	iconBackgroundColor: Color? = null,
	showDivider: Boolean = false,
	contentAlpha: Float = 1f,
	onNavigate: (T) -> Unit,
	onNavigateWithOrigin: ((T, Rect?) -> Unit)? = null,
) {
	val isDark = LocalIsDarkTheme.current
	var itemBounds by remember { mutableStateOf<Rect?>(null) }
	val rowHighlightShape = remember { SquircleShape(14.dp) }

	Column(modifier = Modifier.fillMaxWidth()) {
		SettingsCategoryRowContent(
			title = title,
			summary = summary,
			icon = icon,
			iconColor = iconBackgroundColor,
			modifier = Modifier
				.padding(horizontal = 4.dp, vertical = 2.dp)
				.onGloballyPositioned { itemBounds = it.boundsInRoot() }
				.clip(rowHighlightShape)
				.clickable {
					if (onNavigateWithOrigin != null) {
						onNavigateWithOrigin(key, itemBounds)
					} else {
						onNavigate(key)
					}
				}
				.graphicsLayer { alpha = contentAlpha }
		)

		if (showDivider) {
			HorizontalDivider(
				color = UltraPalette.hairline(isDark),
				modifier = Modifier.padding(horizontal = 16.dp)
			)
		}
	}
}
