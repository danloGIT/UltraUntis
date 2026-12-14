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
import com.sapuseven.untis.core.ui.common.UltraButtonDefaults
import com.sapuseven.untis.core.ui.common.UltraDialog
import com.sapuseven.untis.core.ui.common.UltraTextButton
import com.sapuseven.untis.core.ui.common.UltraTheme
import com.sapuseven.untis.core.ui.datepicker.DatePicker
import io.github.suqi8.coui.kmp.basic.Text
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
					.background(UltraTheme.colorScheme.surfaceContainer)
					.padding(horizontal = 16.dp, vertical = 14.dp)
			) {
				Text(
					text = stringResource(R.string.all_datepicker_select).uppercase(),
					style = UltraTheme.textStyles.footnote1,
					color = UltraTheme.colorScheme.onSurfaceVariantSummary
				)

				Text(
					text = selectedDay.value.format(DateTimeFormatter.ofPattern("EE, MMM d")),
					style = UltraTheme.textStyles.title2,
					fontWeight = FontWeight.Bold,
					color = UltraTheme.colorScheme.onSurface,
					modifier = Modifier.padding(top = 6.dp),
					maxLines = 1
				)
			}

			DatePicker(selectedDayState = selectedDay)

			FlowRow(
				mainAxisAlignment = MainAxisAlignment.End,
				mainAxisSpacing = 8.dp,
				modifier = Modifier
					.fillMaxWidth()
					.padding(top = 8.dp)
			) {
				UltraTextButton(
					text = stringResource(id = R.string.all_dialog_datepicker_button_today),
					onClick = { onDateSelected(LocalDate.now()) }
				)

				Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
					UltraTextButton(
						text = stringResource(id = R.string.all_cancel),
						onClick = onDismiss
					)

					UltraTextButton(
						text = stringResource(id = R.string.all_ok),
						colors = UltraButtonDefaults.textButtonColorsPrimary(),
						onClick = { onDateSelected(selectedDay.value) }
					)
				}
			}
		}
	}
}
