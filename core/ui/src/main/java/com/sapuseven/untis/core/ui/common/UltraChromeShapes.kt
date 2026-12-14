package com.sapuseven.untis.core.ui.common

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.squircle.SquircleDefaults
import io.github.suqi8.coui.kmp.squircle.addSquircleRect

@Composable
fun Modifier.ultraPressScale(
	interactionSource: MutableInteractionSource,
	pressedScale: Float = 0.96f,
): Modifier {
	val pressed by interactionSource.collectIsPressedAsState()
	val speedScale = LocalAnimationSpeedScale.current
	val scale by animateFloatAsState(
		targetValue = if (pressed) pressedScale else 1f,
		animationSpec = ultraSpring(dampingRatio = 0.55f, baseStiffness = 520f, speedScale = speedScale),
		label = "ultraPressBounce",
	)
	return this.graphicsLayer {
		scaleX = scale
		scaleY = scale
	}
}

fun Modifier.ultraEntrance(
	index: Int = 0,
	distance: Dp = 12.dp,
): Modifier = composed {
	val progress = remember { Animatable(0f) }
	val distPx = with(LocalDensity.current) { distance.toPx() }
	val speedScale = LocalAnimationSpeedScale.current
	LaunchedEffect(Unit) {
		if (index > 0) {
			kotlinx.coroutines.delay((index * ultraDuration(30, speedScale).toLong()).coerceAtMost(280L))
		}
		progress.animateTo(
			targetValue = 1f,
			animationSpec = ultraSpring(dampingRatio = 0.82f, baseStiffness = 360f, speedScale = speedScale),
		)
	}
	graphicsLayer {
		val p = progress.value
		alpha = p.coerceIn(0f, 1f)
		translationY = (1f - p) * distPx
		val s = 0.985f + 0.015f * p
		scaleX = s
		scaleY = s
	}
}

fun Modifier.ultraPressBounce(
	pressedScale: Float = 0.96f,
	haptic: UltraHaptic? = UltraHaptic.Tap,
	shape: Shape? = null,
	onClick: (() -> Unit)? = null,
): Modifier = composed {
	val performHaptic = rememberUltraHaptics()
	val interactionSource = remember { MutableInteractionSource() }
	this
		.ultraPressScale(interactionSource, pressedScale)
		.then(if (shape != null) Modifier.clip(shape) else Modifier)
		.then(
			if (onClick != null) {
				Modifier.clickable(
					interactionSource = interactionSource,
					indication = LocalIndication.current,
					onClick = {
						if (haptic != null) performHaptic(haptic)
						onClick()
					},
				)
			} else {
				Modifier
			}
		)
}

fun Modifier.ultraShimmer(
	visible: Boolean,
	cornerRadius: Dp = 10.dp,
): Modifier = if (!visible) {
	this
} else {
	composed {
		val transition = rememberInfiniteTransition(label = "ultraShimmer")
		val alpha by transition.animateFloat(
			initialValue = 0.25f,
			targetValue = 0.55f,
			animationSpec = infiniteRepeatable(
				animation = tween(durationMillis = 900),
				repeatMode = RepeatMode.Reverse,
			),
			label = "ultraShimmerAlpha",
		)
		this
			.clip(RoundedCornerShape(cornerRadius))
			.background(UltraTheme.colorScheme.surfaceContainerHighest.copy(alpha = alpha))
	}
}

class SquircleShape(
	private val cornerRadius: Dp,
	private val extension: Float = SquircleDefaults.Weight,
) : Shape {
	override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
		if (!size.width.isFinite() || !size.height.isFinite() || size.width <= 0f || size.height <= 0f) {
			return Outline.Rectangle(Rect.Zero)
		}
		val clampedRadius = with(density) { cornerRadius.toPx() }.coerceIn(0f, minOf(size.width, size.height) / 2f)
		val path = Path().apply {
			addSquircleRect(
				size.width,
				size.height,
				clampedRadius,
				extension,
			)
		}
		return Outline.Generic(path)
	}
}

fun Modifier.ultraSquircleBackground(
	color: Color,
	cornerRadius: Dp = 12.dp,
	weight: Float = SquircleDefaults.Weight,
): Modifier = this.background(color, SquircleShape(cornerRadius, weight))
