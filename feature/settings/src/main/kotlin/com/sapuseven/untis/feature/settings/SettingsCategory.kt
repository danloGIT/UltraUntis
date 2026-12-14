package com.sapuseven.untis.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.UltraHorizontalDivider
import com.sapuseven.untis.core.ui.common.UltraIcon
import com.sapuseven.untis.core.ui.common.LocalUltraContentColor
import com.sapuseven.untis.core.ui.common.UltraText
import com.sapuseven.untis.core.ui.common.UltraIcons

@Composable
fun <T : Any> SettingsCategory(
	key: T,
	title: String,
	summary: String? = null,
	icon: (@Composable () -> Unit)? = null,
	showDivider: Boolean = false,
	onNavigate: (T) -> Unit,
) {
	val isDark = LocalIsDarkTheme.current

	Column(modifier = Modifier.fillMaxWidth()) {
		Row(
			verticalAlignment = Alignment.CenterVertically,
			modifier = Modifier
				.fillMaxWidth()
				.clickable { onNavigate(key) }
				.padding(horizontal = 16.dp, vertical = 12.dp)
		) {
			if (icon != null) {
				Box(
					contentAlignment = Alignment.Center,
					modifier = Modifier
						.size(36.dp)
						.clip(SquircleShape(10.dp))
						.background(UltraPalette.raised(isDark))
						.border(0.75.dp, UltraPalette.hairline(isDark), SquircleShape(10.dp))
				) {
					CompositionLocalProvider(LocalUltraContentColor provides UltraPalette.textSecondary(isDark)) {
						Box(modifier = Modifier.size(18.dp), contentAlignment = Alignment.Center) {
							icon()
						}
					}
				}
				Spacer(Modifier.width(12.dp))
			}

			Column(modifier = Modifier.weight(1f)) {
				UltraText(
					text = title,
					fontSize = 15.sp,
					fontWeight = FontWeight.Medium,
					color = UltraPalette.textPrimary(isDark),
				)
				if (!summary.isNullOrBlank()) {
					UltraText(
						text = summary,
						fontSize = 13.sp,
						color = UltraPalette.textSecondary(isDark),
					)
				}
			}

			Spacer(Modifier.width(8.dp))

			UltraIcon(
				imageVector = UltraIcons.ChevronForward,
				contentDescription = null,
				tint = UltraPalette.textMuted(isDark),
				modifier = Modifier.size(16.dp)
			)
		}

		if (showDivider) {
			UltraHorizontalDivider(
				color = UltraPalette.hairline(isDark),
				modifier = Modifier.padding(horizontal = 16.dp)
			)
		}
	}
}
