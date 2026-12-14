package com.sapuseven.untis.core.ui.common

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.glass.LocalLiquidGlassConfig
import io.github.suqi8.coui.kmp.basic.BasicComponent
import io.github.suqi8.coui.kmp.basic.Switch
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.preference.SwitchPreference
import io.github.suqi8.coui.kmp.theme.COUITheme
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Animated pill switch with a bounded stretching white dot.
 * The dot stretches smoothly during press, drag, and toggle transit while remaining
 * strictly clamped inside the track's inner padding so it never overshoots.
 */
@Composable
fun UltraSwitch(
	checked: Boolean,
	onCheckedChange: ((Boolean) -> Unit)?,
	modifier: Modifier = Modifier,
	enabled: Boolean = true,
	hapticOnToggle: Boolean = true,
) {
	val useRealRefraction = LocalLiquidGlassConfig.current.realRefractionEnabled
	if (!useRealRefraction) {
		Switch(
			checked = checked,
			onCheckedChange = onCheckedChange,
			modifier = modifier,
			enabled = enabled,
		)
		return
	}

	val isDark = LocalIsDarkTheme.current
	val density = LocalDensity.current
	val scope = rememberCoroutineScope()
	val performHaptic = rememberUltraHaptics()
	val speedScale = LocalAnimationSpeedScale.current

	val currentChecked by rememberUpdatedState(checked)
	val currentOnCheckedChange by rememberUpdatedState(onCheckedChange)

	var firstComposition by remember { mutableStateOf(true) }
	var isPressed by remember { mutableStateOf(false) }
	var isDragging by remember { mutableStateOf(false) }
	var dragProgress by remember { mutableFloatStateOf(if (checked) 1f else 0f) }

	val progressAnim = remember { Animatable(if (checked) 1f else 0f) }
	val transitStretch = remember { Animatable(0f) }

	LaunchedEffect(checked) {
		val target = if (checked) 1f else 0f
		if (firstComposition) {
			firstComposition = false
			progressAnim.snapTo(target)
		} else {
			launch {
				transitStretch.animateTo(
					0.86f,
					tween(durationMillis = ultraDuration(85, speedScale), easing = FastOutSlowInEasing),
				)
				transitStretch.animateTo(0f, ultraSpring(dampingRatio = 0.80f, baseStiffness = 380f, speedScale = speedScale))
			}
			progressAnim.animateTo(
				targetValue = target,
				animationSpec = ultraSpring(dampingRatio = 0.86f, baseStiffness = 420f, speedScale = speedScale),
			)
		}
	}

	val pressStretch by animateFloatAsState(
		targetValue = if (enabled && (isPressed || isDragging)) 1f else 0f,
		animationSpec = ultraSpring(dampingRatio = 0.78f, baseStiffness = 500f, speedScale = speedScale),
		label = "ultraSwitchPressStretch",
	)

	val effectiveChecked = if (isDragging) dragProgress >= 0.5f else checked
	val activePrimary = COUITheme.colorScheme.primary
	val targetTrackColor = when {
		effectiveChecked && enabled -> activePrimary
		effectiveChecked -> activePrimary.copy(alpha = 0.38f)
		enabled && isDark -> Color(0xFF3A3A44)
		enabled -> Color(0xFFD4D6DE)
		isDark -> Color(0xFF282830)
		else -> Color(0xFFE4E6EC)
	}
	val trackColor by animateColorAsState(
		targetValue = targetTrackColor,
		animationSpec = tween(durationMillis = ultraDuration(200, speedScale), easing = FastOutSlowInEasing),
		label = "ultraSwitchTrackColor",
	)

	val trackWidthDp = 50.dp
	val trackHeightDp = 30.dp
	val padPx = with(density) { 3.dp.toPx() }
	val baseDotPx = with(density) { 24.dp.toPx() }
	val maxStretchPx = with(density) { 5.5.dp.toPx() }
	val maxSquashPx = with(density) { 0.6.dp.toPx() }
	val trackWidthPx = with(density) { trackWidthDp.toPx() }
	val dragSpanPx = (trackWidthPx - padPx * 2f - baseDotPx).coerceAtLeast(1f)

	val gestureModifier = if (enabled && onCheckedChange != null) {
		Modifier.pointerInput(enabled) {
			awaitEachGesture {
				val down = awaitFirstDown(requireUnconsumed = false)
				down.consume()
				val downX = down.position.x
				val startProgress = if (currentChecked) 1f else 0f
				var dragged = false
				var latestDragProgress = startProgress
				isPressed = true
				try {
					while (true) {
						val event = awaitPointerEvent()
						val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
						if (change == null || !change.pressed) {
							change?.consume()
							break
						}
						val dx = change.position.x - downX
						if (!dragged && abs(dx) > viewConfiguration.touchSlop * 0.55f) {
							dragged = true
							isDragging = true
						}
						if (dragged) {
							latestDragProgress = (startProgress + dx / dragSpanPx).coerceIn(0f, 1f)
							dragProgress = latestDragProgress
						}
						change.consume()
					}
					val nextChecked = if (dragged) latestDragProgress >= 0.5f else !currentChecked
					if (dragged) {
						scope.launch {
							progressAnim.snapTo(latestDragProgress)
							if (nextChecked == currentChecked) {
								progressAnim.animateTo(
									targetValue = if (currentChecked) 1f else 0f,
									animationSpec = spring(dampingRatio = 0.86f, stiffness = 420f),
								)
							}
						}
					}
					if (nextChecked != currentChecked) {
						if (hapticOnToggle) {
							performHaptic(if (nextChecked) UltraHaptic.ToggleOn else UltraHaptic.ToggleOff)
						}
						currentOnCheckedChange?.invoke(nextChecked)
					}
				} finally {
					isPressed = false
					isDragging = false
				}
			}
		}
	} else {
		Modifier
	}

	val semanticsModifier = Modifier.semantics(mergeDescendants = true) {
		role = Role.Switch
		toggleableState = ToggleableState(checked)
	}

	Canvas(
		modifier = modifier
			.then(semanticsModifier)
			.size(width = trackWidthDp, height = trackHeightDp)
			.then(gestureModifier)
	) {
		drawUltraSwitchTrackAndDot(
			trackColor = trackColor,
			progress = (if (isDragging) dragProgress else progressAnim.value).coerceIn(0f, 1f),
			stretch = maxOf(pressStretch, transitStretch.value).coerceIn(0f, 1f),
			padPx = padPx,
			baseDotPx = baseDotPx,
			maxStretchPx = maxStretchPx,
			maxSquashPx = maxSquashPx,
			enabled = enabled,
			isDark = isDark,
		)
	}
}

private fun DrawScope.drawUltraSwitchTrackAndDot(
	trackColor: Color,
	progress: Float,
	stretch: Float,
	padPx: Float,
	baseDotPx: Float,
	maxStretchPx: Float,
	maxSquashPx: Float,
	enabled: Boolean,
	isDark: Boolean,
) {
	val trackCorner = size.height / 2f
	drawRoundRect(
		brush = Brush.verticalGradient(
			listOf(
				trackColor.copy(alpha = (trackColor.alpha * 0.96f).coerceIn(0f, 1f)),
				trackColor,
			)
		),
		size = size,
		cornerRadius = CornerRadius(trackCorner, trackCorner),
	)

	val usableWidth = (size.width - padPx * 2f).coerceAtLeast(baseDotPx)
	val thumbWidth = (baseDotPx + stretch * maxStretchPx).coerceAtMost(usableWidth)
	val thumbHeight = (baseDotPx - stretch * maxSquashPx).coerceAtLeast(size.height * 0.5f)
	val maxLeft = (usableWidth - thumbWidth).coerceAtLeast(0f)
	val thumbLeft = padPx + progress * maxLeft
	val thumbTop = (size.height - thumbHeight) / 2f
	val thumbCorner = thumbHeight / 2f

	if (enabled) {
		val shadowOffset = 0.9.dp.toPx()
		val shadowExpand = 0.6.dp.toPx()
		drawRoundRect(
			color = Color.Black.copy(alpha = if (isDark) 0.34f else 0.16f),
			topLeft = Offset(thumbLeft - shadowExpand * 0.5f, thumbTop + shadowOffset),
			size = Size(thumbWidth + shadowExpand, thumbHeight + shadowExpand * 0.5f),
			cornerRadius = CornerRadius(thumbCorner, thumbCorner),
		)
	}

	drawRoundRect(
		color = Color.White.copy(alpha = if (enabled) 1f else 0.72f),
		topLeft = Offset(thumbLeft, thumbTop),
		size = Size(thumbWidth, thumbHeight),
		cornerRadius = CornerRadius(thumbCorner, thumbCorner),
	)
}

@Composable
fun UltraSwitchPreference(
	title: String,
	checked: Boolean,
	onCheckedChange: ((Boolean) -> Unit)?,
	modifier: Modifier = Modifier,
	summary: String? = null,
	startAction: (@Composable () -> Unit)? = null,
	enabled: Boolean = true,
) {
	if (!LocalLiquidGlassConfig.current.realRefractionEnabled && onCheckedChange != null) {
		SwitchPreference(
			checked = checked,
			onCheckedChange = onCheckedChange,
			title = title,
			modifier = modifier,
			summary = summary,
			startAction = startAction,
			enabled = enabled,
		)
		return
	}

	BasicComponent(
		modifier = modifier,
		title = title,
		summary = summary,
		startAction = startAction,
		endActions = {
			UltraSwitch(
				checked = checked,
				onCheckedChange = onCheckedChange,
				enabled = enabled,
				hapticOnToggle = false,
			)
		},
		enabled = enabled,
		onClick = if (enabled && onCheckedChange != null) {
			{ onCheckedChange(!checked) }
		} else {
			null
		},
	)
}

@Composable
fun LabeledSwitch(
	checked: Boolean,
	onCheckedChange: ((Boolean) -> Unit)?,
	modifier: Modifier = Modifier,
	enabled: Boolean = true,
	interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
	label: (@Composable () -> Unit),
) {
	Row(
		horizontalArrangement = Arrangement.SpaceBetween,
		verticalAlignment = Alignment.CenterVertically,
		modifier = modifier
	) {
		Box(modifier = Modifier.disabled(!enabled)) {
			label()
		}

		UltraSwitch(
			checked = checked,
			onCheckedChange = { onCheckedChange?.invoke(it) },
			enabled = enabled,
		)
	}
}

@Preview
@Composable
fun LabeledSwitch_Preview() {
	var checked by remember { mutableStateOf(false) }

	LabeledSwitch(
		label = { Text("Test") },
		checked = checked,
		onCheckedChange = { checked = it },
		modifier = Modifier.width(200.dp)
	)
}
