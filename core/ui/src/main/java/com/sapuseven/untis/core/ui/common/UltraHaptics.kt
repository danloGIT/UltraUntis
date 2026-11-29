package com.sapuseven.untis.core.ui.common

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

enum class UltraHaptic {
	Tap,
	Tick,
	ToggleOn,
	ToggleOff,
	Confirm,
	Reject,
	GestureStart,
}

fun View.performUltraHaptic(type: UltraHaptic) {
	val constant = when (type) {
		UltraHaptic.Tap -> HapticFeedbackConstants.KEYBOARD_TAP
		UltraHaptic.Tick -> HapticFeedbackConstants.CLOCK_TICK
		UltraHaptic.ToggleOn -> {
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
				HapticFeedbackConstants.TOGGLE_ON
			} else {
				HapticFeedbackConstants.CONTEXT_CLICK
			}
		}

		UltraHaptic.ToggleOff -> {
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
				HapticFeedbackConstants.TOGGLE_OFF
			} else {
				HapticFeedbackConstants.CLOCK_TICK
			}
		}

		UltraHaptic.Confirm -> {
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
				HapticFeedbackConstants.CONFIRM
			} else {
				HapticFeedbackConstants.CONTEXT_CLICK
			}
		}

		UltraHaptic.Reject -> {
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
				HapticFeedbackConstants.REJECT
			} else {
				HapticFeedbackConstants.LONG_PRESS
			}
		}

		UltraHaptic.GestureStart -> {
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
				HapticFeedbackConstants.GESTURE_START
			} else {
				HapticFeedbackConstants.CLOCK_TICK
			}
		}
	}
	performHapticFeedback(constant)
}

@Composable
fun rememberUltraHaptics(): (UltraHaptic) -> Unit {
	val view = LocalView.current
	return remember(view) {
		{ type -> view.performUltraHaptic(type) }
	}
}
