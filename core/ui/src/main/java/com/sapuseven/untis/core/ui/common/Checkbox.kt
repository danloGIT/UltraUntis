package com.sapuseven.untis.core.ui.common

import androidx.compose.foundation.LocalIndication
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.basic.Checkbox
import top.yukonga.miuix.kmp.basic.CheckboxColors
import top.yukonga.miuix.kmp.basic.CheckboxDefaults
import top.yukonga.miuix.kmp.basic.Text

@Composable
fun LabeledCheckbox(
	checked: Boolean,
	onCheckedChange: ((Boolean) -> Unit)?,
	modifier: Modifier = Modifier,
	enabled: Boolean = true,
	interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
	colors: CheckboxColors = CheckboxDefaults.checkboxColors(),
	label: (@Composable () -> Unit),
) {
	val performHaptic = rememberUltraHaptics()
	val rowShape = remember { SquircleShape(10.dp) }
	Row(
		horizontalArrangement = Arrangement.Start,
		verticalAlignment = Alignment.CenterVertically,
		modifier = if (!enabled) modifier else modifier.then(
			Modifier
				.ultraPressScale(interactionSource, pressedScale = 0.97f)
				.clip(rowShape)
				.clickable(
					interactionSource = interactionSource,
					indication = LocalIndication.current,
					role = Role.Checkbox
				) {
					performHaptic(if (!checked) UltraHaptic.ToggleOn else UltraHaptic.ToggleOff)
					onCheckedChange?.invoke(!checked)
				}
		)
	) {
		Checkbox(
			state = ToggleableState(checked),
			onClick = onCheckedChange?.let { callback -> { callback(!checked) } },
			enabled = enabled,
			colors = colors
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
