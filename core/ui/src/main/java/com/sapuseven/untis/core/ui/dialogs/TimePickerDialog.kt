package com.sapuseven.untis.core.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sapuseven.untis.core.ui.R
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.UltraDialog
import com.sapuseven.untis.core.ui.common.ultraGlowGradientSurface
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.ExpandLess
import top.yukonga.miuix.kmp.icon.glass.ExpandMore
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.time.LocalTime
import java.util.Locale

@Composable
fun TimePickerDialog(
	initialSelection: LocalTime = LocalTime.now(),
	onDismiss: () -> Unit,
	onTimeSelected: (LocalTime) -> Unit,
) {
	var hour by remember { mutableIntStateOf(initialSelection.hour) }
	var minute by remember { mutableIntStateOf(initialSelection.minute) }

	UltraDialog(
		show = true,
		title = stringResource(R.string.all_timepicker_select),
		onDismissRequest = onDismiss
	) {
		val isDark = LocalIsDarkTheme.current
		Column(
			horizontalAlignment = Alignment.CenterHorizontally,
			verticalArrangement = Arrangement.spacedBy(16.dp),
			modifier = Modifier.fillMaxWidth()
		) {
			Row(
				verticalAlignment = Alignment.CenterVertically,
				horizontalArrangement = Arrangement.Center,
				modifier = Modifier.fillMaxWidth()
			) {
				TimeSpinnerColumn(
					value = hour,
					onIncrement = { hour = (hour + 1) % 24 },
					onDecrement = { hour = (hour + 23) % 24 },
					highlighted = true
				)

				Text(
					text = ":",
					fontSize = 36.sp,
					fontWeight = FontWeight.Bold,
					color = MiuixTheme.colorScheme.onSurface,
					modifier = Modifier.padding(horizontal = 10.dp)
				)

				TimeSpinnerColumn(
					value = minute,
					onIncrement = { minute = (minute + 1) % 60 },
					onDecrement = { minute = (minute + 59) % 60 },
					highlighted = false
				)
			}

			Row(
				horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
				modifier = Modifier.fillMaxWidth()
			) {
				TextButton(
					text = stringResource(id = R.string.all_cancel),
					onClick = onDismiss,
					modifier = Modifier
						.weight(1f)
						.ultraGlowGradientSurface(isPrimary = false, isDark = isDark)
				)

				TextButton(
					text = stringResource(id = R.string.all_ok),
					colors = ButtonDefaults.textButtonColorsPrimary(),
					onClick = { onTimeSelected(LocalTime.of(hour, minute)) },
					modifier = Modifier
						.weight(1f)
						.ultraGlowGradientSurface(isPrimary = true, isDark = isDark)
				)
			}
		}
	}
}

@Composable
private fun TimeSpinnerColumn(
	value: Int,
	onIncrement: () -> Unit,
	onDecrement: () -> Unit,
	highlighted: Boolean,
) {
	Column(
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(6.dp)
	) {
		IconButton(onClick = onIncrement) {
			Icon(
				imageVector = MiuixIcons.Glass.ExpandLess,
				contentDescription = null,
				tint = MiuixTheme.colorScheme.onSurfaceVariantSummary
			)
		}

		Box(
			contentAlignment = Alignment.Center,
			modifier = Modifier
				.width(88.dp)
				.clip(RoundedCornerShape(16.dp))
				.background(
					if (highlighted) MiuixTheme.colorScheme.primaryContainer
					else MiuixTheme.colorScheme.surfaceContainerHigh
				)
				.clickable { onIncrement() }
				.padding(vertical = 14.dp)
		) {
			Text(
				text = String.format(Locale.getDefault(), "%02d", value),
				fontSize = 34.sp,
				fontWeight = FontWeight.Bold,
				textAlign = TextAlign.Center,
				color = if (highlighted) MiuixTheme.colorScheme.onPrimaryContainer else MiuixTheme.colorScheme.onSurface
			)
		}

		IconButton(onClick = onDecrement) {
			Icon(
				imageVector = MiuixIcons.Glass.ExpandMore,
				contentDescription = null,
				tint = MiuixTheme.colorScheme.onSurfaceVariantSummary
			)
		}
	}
}
