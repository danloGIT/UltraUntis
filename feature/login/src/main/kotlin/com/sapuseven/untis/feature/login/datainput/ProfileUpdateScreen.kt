package com.sapuseven.untis.feature.login.datainput

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sapuseven.untis.core.ui.branding.LocalAppBrand
import com.sapuseven.untis.core.ui.branding.displayName
import com.sapuseven.untis.core.ui.common.UltraInfiniteProgressIndicator
import com.sapuseven.untis.core.ui.common.UltraTheme
import com.sapuseven.untis.core.ui.common.UltraSurface
import com.sapuseven.untis.core.ui.common.UltraText

@Composable
internal fun ProfileUpdateScreen() {
	val brandName = LocalAppBrand.current.displayName()

	UltraSurface(
		color = UltraTheme.colorScheme.surface,
		modifier = Modifier.fillMaxSize()
	) {
		Column(
			verticalArrangement = Arrangement.Center,
			horizontalAlignment = Alignment.CenterHorizontally,
			modifier = Modifier.fillMaxSize()
		) {
			UltraText(
				text = "A new school year has begun.",
				style = UltraTheme.textStyles.title2,
				fontWeight = FontWeight.Bold,
				color = UltraTheme.colorScheme.onBackground,
				textAlign = TextAlign.Center,
				modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
			)
			UltraText(
				text = "Please wait, $brandName is loading the new timetable data.\nThis may take a moment.",
				style = UltraTheme.textStyles.body2,
				color = UltraTheme.colorScheme.onSurfaceVariantSummary,
				textAlign = TextAlign.Center,
				modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)
			)
			UltraInfiniteProgressIndicator(
				color = UltraTheme.colorScheme.primary,
				modifier = Modifier.padding(top = 16.dp)
			)
		}
	}
}
