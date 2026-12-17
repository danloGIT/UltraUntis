package com.sapuseven.untis.core.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.google.accompanist.flowlayout.FlowRow
import com.google.accompanist.flowlayout.MainAxisAlignment
import com.sapuseven.untis.core.ui.R
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.UltraDialog
import com.sapuseven.untis.core.ui.common.ultraGlowGradientSurface
import com.sapuseven.untis.core.ui.datepicker.DatePicker
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@Composable
fun DatePickerDialog(
	initialSelection: LocalDate = LocalDate.now(),
	onDismiss: () -> Unit,
	onDateSelected: (date: LocalDate) -> Unit
) {
	val selectedDay = remember { mutableStateOf(initialSelection) }

	UltraDialog(
		show = true,
		onDismissRequest = onDismiss
	) {
		Column(modifier = Modifier.fillMaxWidth()) {
			Column(
				modifier = Modifier
					.fillMaxWidth()
					.clip(RoundedCornerShape(14.dp))
					.background(MiuixTheme.colorScheme.surfaceContainer)
					.padding(horizontal = 16.dp, vertical = 14.dp)
			) {
				Text(
					text = stringResource(R.string.all_datepicker_select).uppercase(),
					style = MiuixTheme.textStyles.footnote1,
					color = MiuixTheme.colorScheme.onSurfaceVariantSummary
				)

				Text(
					text = selectedDay.value.format(DateTimeFormatter.ofPattern("EE, MMM d")),
					style = MiuixTheme.textStyles.title2,
					fontWeight = FontWeight.Bold,
					color = MiuixTheme.colorScheme.onSurface,
					modifier = Modifier.padding(top = 6.dp),
					maxLines = 1
				)
			}

			DatePicker(selectedDayState = selectedDay)

			val isDark = LocalIsDarkTheme.current
			FlowRow(
				mainAxisAlignment = MainAxisAlignment.End,
				mainAxisSpacing = 8.dp,
				modifier = Modifier
					.fillMaxWidth()
					.padding(top = 8.dp)
			) {
				TextButton(
					text = stringResource(id = R.string.all_dialog_datepicker_button_today),
					onClick = { onDateSelected(LocalDate.now()) },
					modifier = Modifier.ultraGlowGradientSurface(isPrimary = false, isDark = isDark),
				)

				Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
					TextButton(
						text = stringResource(id = R.string.all_cancel),
						onClick = onDismiss,
						modifier = Modifier.ultraGlowGradientSurface(isPrimary = false, isDark = isDark),
					)

					TextButton(
						text = stringResource(id = R.string.all_ok),
						colors = ButtonDefaults.textButtonColorsPrimary(),
						onClick = { onDateSelected(selectedDay.value) },
						modifier = Modifier.ultraGlowGradientSurface(isPrimary = true, isDark = isDark),
					)
				}
			}
		}
	}
}
