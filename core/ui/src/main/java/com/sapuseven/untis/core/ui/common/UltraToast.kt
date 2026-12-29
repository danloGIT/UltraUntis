package com.sapuseven.untis.core.ui.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.glass.Backdrop
import com.sapuseven.untis.core.ui.glass.ultraLiquidGlass
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

enum class UltraToastTone {
	Info,
	Success,
	Warning,
	Error,
}

@Immutable
data class UltraToastMessage(
	val id: Long,
	val text: String,
	val tone: UltraToastTone = UltraToastTone.Info,
	val durationMs: Long = 2_600L,
)

@Stable
class UltraToastController {
	private var nextId by mutableLongStateOf(1L)
	var current by mutableStateOf<UltraToastMessage?>(null)
		private set

	fun show(
		message: String,
		tone: UltraToastTone = UltraToastTone.Info,
		longDuration: Boolean = false,
	) {
		val text = message.trim()
		if (text.isEmpty()) return
		val id = nextId++
		current = UltraToastMessage(
			id = id,
			text = text,
			tone = tone,
			durationMs = if (longDuration) 3_800L else 2_400L,
		)
	}

	fun dismiss() {
		current = null
	}
}

val LocalUltraToast = compositionLocalOf<UltraToastController?> { null }

@Composable
fun UltraToastHost(
	controller: UltraToastController,
	backdrop: Backdrop? = LocalBackdrop.current,
	modifier: Modifier = Modifier,
) {
	val message = controller.current
	var renderedMessage by remember { mutableStateOf<UltraToastMessage?>(null) }
	if (message != null) {
		renderedMessage = message
	}
	val isVisible = message != null

	val isDark = LocalIsDarkTheme.current
	val speedScale = LocalAnimationSpeedScale.current
	val performHaptic = rememberUltraHaptics()
	val density = LocalDensity.current
	val scope = rememberCoroutineScope()
	val dragOffsetY = remember { Animatable(0f) }
	val dismissThresholdPx = with(density) { 28.dp.toPx() }

	LaunchedEffect(message?.id) {
		val active = message ?: return@LaunchedEffect
		dragOffsetY.snapTo(0f)
		performHaptic(
			when (active.tone) {
				UltraToastTone.Success -> UltraHaptic.Confirm
				UltraToastTone.Error -> UltraHaptic.Reject
				UltraToastTone.Warning -> UltraHaptic.Tick
				UltraToastTone.Info -> UltraHaptic.Tick
			}
		)
		delay(active.durationMs)
		if (controller.current?.id == active.id) {
			controller.dismiss()
		}
	}

	Box(
		contentAlignment = Alignment.TopCenter,
		modifier = modifier
			.fillMaxWidth()
			.statusBarsPadding()
			.padding(top = 10.dp, start = 20.dp, end = 20.dp),
	) {
		AnimatedVisibility(
			visible = isVisible,
			enter = slideInVertically(
				initialOffsetY = { -it - 32 },
				animationSpec = ultraSpring(dampingRatio = 0.78f, baseStiffness = 460f, speedScale = speedScale),
			) + scaleIn(
				initialScale = 0.92f,
				animationSpec = ultraSpring(dampingRatio = 0.80f, baseStiffness = 460f, speedScale = speedScale),
			) + fadeIn(ultraTween(160, speedScale)),
			exit = slideOutVertically(
				targetOffsetY = { -it - 32 },
				animationSpec = ultraTween(180, speedScale),
			) + scaleOut(
				targetScale = 0.92f,
				animationSpec = ultraTween(160, speedScale),
			) + fadeOut(ultraTween(140, speedScale)),
		) {
			val shown = renderedMessage ?: return@AnimatedVisibility
			val dotColor = when (shown.tone) {
				UltraToastTone.Info -> MiuixTheme.colorScheme.primary
				UltraToastTone.Success -> Color(0xFF30D158)
				UltraToastTone.Warning -> Color(0xFFFF9F0A)
				UltraToastTone.Error -> Color(0xFFFF453A)
			}
			val pillShape = CircleShape

			Row(
				verticalAlignment = Alignment.CenterVertically,
				horizontalArrangement = Arrangement.spacedBy(10.dp),
				modifier = Modifier
					.widthIn(max = 420.dp)
					.graphicsLayer {
						translationY = dragOffsetY.value
					}
					.pointerInput(shown.id, dismissThresholdPx) {
						var lastDelta = 0f
						detectVerticalDragGestures(
							onDragStart = { lastDelta = 0f },
							onVerticalDrag = { _, delta ->
								lastDelta = delta
								scope.launch {
									val next = (dragOffsetY.value + delta).coerceAtMost(14f)
									dragOffsetY.snapTo(next)
								}
							},
							onDragEnd = {
								scope.launch {
									if (dragOffsetY.value <= -dismissThresholdPx || lastDelta < -10f) {
										controller.dismiss()
									} else {
										dragOffsetY.animateTo(0f, ultraSmoothSpring(speedScale))
									}
								}
							},
							onDragCancel = {
								scope.launch {
									dragOffsetY.animateTo(0f, ultraSmoothSpring(speedScale))
								}
							},
						)
					}
					.ultraLiquidGlass(
						backdrop = backdrop,
						shape = pillShape,
						blurRadius = 10.dp,
						refractionHeight = 14.dp,
						refractionAmount = 22.dp,
						chromaticAberration = true,
						isOverlay = true,
						reactive = false,
						allowTilt = false,
						fallbackColor = UltraPalette.card(isDark).copy(alpha = 0.94f),
					)
					.clip(pillShape)
					.clickable(
						interactionSource = remember { MutableInteractionSource() },
						indication = null,
					) { controller.dismiss() }
					.padding(horizontal = 16.dp, vertical = 10.dp),
			) {
				Box(
					modifier = Modifier
						.size(8.dp)
						.clip(CircleShape)
						.background(dotColor),
				)
				Text(
					text = shown.text,
					fontSize = 13.sp,
					fontWeight = FontWeight.Medium,
					color = UltraPalette.textPrimary(isDark),
					maxLines = 2,
					overflow = TextOverflow.Ellipsis,
				)
			}
		}
	}
}
