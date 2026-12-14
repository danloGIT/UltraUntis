package com.sapuseven.untis.core.ui.common

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.basic.Checkbox
import io.github.suqi8.coui.kmp.basic.CheckboxDefaults
import io.github.suqi8.coui.kmp.basic.Text

@Composable
fun LabeledCheckbox(
	checked: Boolean,
	onCheckedChange: ((Boolean) -> Unit)?,
	modifier: Modifier = Modifier,
	enabled: Boolean = true,
	interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
	colors: UltraCheckboxColors = UltraCheckboxDefaults.checkboxColors(),
	label: (@Composable () -> Unit),
) {
	val couiColors = CheckboxDefaults.checkboxColors(
		checkedForegroundColor = colors.checkedForegroundColor,
		disabledCheckedForegroundColor = colors.disabledCheckedForegroundColor,
		checkedBackgroundColor = colors.checkedBackgroundColor,
		uncheckedBackgroundColor = colors.uncheckedBackgroundColor,
		disabledCheckedBackgroundColor = colors.disabledCheckedBackgroundColor,
		disabledUncheckedBackgroundColor = colors.disabledUncheckedBackgroundColor,
	)
	Row(
		horizontalArrangement = Arrangement.Start,
		verticalAlignment = Alignment.CenterVertically,
		modifier = if (!enabled) modifier else modifier.then(
			Modifier.clickable(
				interactionSource = interactionSource,
				indication = null,
				role = Role.Checkbox
			) { onCheckedChange?.invoke(!checked) }
		)
	) {
		Checkbox(
			state = ToggleableState(checked),
			onClick = onCheckedChange?.let { callback -> { callback(!checked) } },
			enabled = enabled,
			colors = couiColors
		)

		Box(modifier = Modifier.disabled(!enabled)) {
			label()
		}
	}
}

@Preview
@Composable
fun LabeledCheckbox_Preview() {
	var checked by remember { mutableStateOf(false) }

	LabeledCheckbox(
		label = { Text("Test") },
		checked = checked,
		onCheckedChange = { checked = it },
		modifier = Modifier.width(200.dp)
	)
}
