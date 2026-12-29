package com.sapuseven.untis.feature.settings

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import kotlinx.coroutines.CancellationException
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.LocalAnimationSpeedScale
import com.sapuseven.untis.core.ui.common.LocalUltraCardBorderEnabled
import com.sapuseven.untis.core.ui.common.LocalUltraGlowSurfaceEnabled
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraFullScreenOverlay
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.computeOHealthPredictiveSway
import com.sapuseven.untis.core.ui.common.computeOHealthRectMorphBounds
import com.sapuseven.untis.core.ui.common.oHealthCardCloseProgressSpring
import com.sapuseven.untis.core.ui.common.oHealthCardOpenProgressSpring
import com.sapuseven.untis.core.ui.common.oHealthPredictiveSwayReleaseSpring
import com.sapuseven.untis.core.ui.common.oHealthPredictiveSwayReleaseVelocityPx
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun SettingsOptionPreviewDialog(
	show: Boolean,
	title: String,
	summary: String? = null,
	iconColor: Color? = null,
	icon: (@Composable () -> Unit)? = null,
	originBounds: Rect? = null,
	originCornerRadius: Dp = 18.dp,
	originPreview: (@Composable () -> Unit)? = null,
	onOverlayActiveChange: (Boolean) -> Unit = {},
	onDismiss: () -> Unit,
	onOpen: () -> Unit,
	previewContent: @Composable () -> Unit,
) {
	val speedScale = LocalAnimationSpeedScale.current
	val morphProgress = remember { Animatable(0f) }
	val swayX = remember { Animatable(0f) }
	val swayY = remember { Animatable(0f) }
	var containerWidthPx by remember { mutableFloatStateOf(1080f) }
	var lastSwipeEdge by remember { mutableIntStateOf(0) }
	var lastBackProgress by remember { mutableFloatStateOf(0f) }
	var isOverlayActive by remember { mutableStateOf(show) }
	var skipCloseAnimation by remember { mutableStateOf(false) }
	var latchedBounds by remember { mutableStateOf(originBounds) }
	var latchedCorner by remember { mutableStateOf(originCornerRadius) }

	LaunchedEffect(show, originBounds, originCornerRadius) {
		if (show) {
			latchedBounds = originBounds
			latchedCorner = originCornerRadius
		}
	}

	LaunchedEffect(show, speedScale) {
		if (show) {
			skipCloseAnimation = false
			isOverlayActive = true
			onOverlayActiveChange(true)
			val openSpring = oHealthCardOpenProgressSpring(speedScale)
			coroutineScope {
				launch { swayX.animateTo(0f, openSpring) }
				launch { swayY.animateTo(0f, openSpring) }
				morphProgress.animateTo(targetValue = 1f, animationSpec = openSpring)
			}
		} else if (isOverlayActive) {
			if (skipCloseAnimation) {
				morphProgress.snapTo(0f)
				swayX.snapTo(0f)
				swayY.snapTo(0f)
				lastBackProgress = 0f
				isOverlayActive = false
				onOverlayActiveChange(false)
			} else {
				val closeSpring = oHealthCardCloseProgressSpring(speedScale)
				val releaseVelX = oHealthPredictiveSwayReleaseVelocityPx(
					swipeEdge = lastSwipeEdge,
					containerWidthPx = containerWidthPx,
					backProgress = lastBackProgress,
					speedScale = speedScale,
				)
				val swayReleaseSpring = if (lastBackProgress > 0.001f) {
					oHealthPredictiveSwayReleaseSpring(speedScale)
				} else {
					closeSpring
				}
				coroutineScope {
					launch { swayX.animateTo(0f, initialVelocity = releaseVelX, animationSpec = swayReleaseSpring) }
					launch { swayY.animateTo(0f, closeSpring) }
					morphProgress.animateTo(targetValue = 0f, animationSpec = closeSpring)
				}
				lastBackProgress = 0f
				isOverlayActive = false
				onOverlayActiveChange(false)
			}
		}
	}

	if (!show && !isOverlayActive) return

	val isDark = LocalIsDarkTheme.current
	val density = LocalDensity.current
	val maxSwayYPx = with(density) { 30.dp.toPx() }
	val previewFrameShape = remember { SquircleShape(20.dp) }
	val badgeShape = remember { SquircleShape(8.dp) }
	val scrimBaseAlpha = if (isDark) 0.56f else 0.34f
	val solidCardColor = UltraPalette.card(isDark)

	UltraFullScreenOverlay(
		show = show || isOverlayActive,
		onDismissRequest = onDismiss,
	) {
		// Suppress card borders & glow across the ENTIRE preview overlay (including originPreview fading back in)
		CompositionLocalProvider(
			LocalUltraGlowSurfaceEnabled provides false,
			LocalUltraCardBorderEnabled provides false,
		) {
		PredictiveBackHandler(enabled = show) { progressFlow ->
			var initialTouchY: Float? = null
			try {
				progressFlow.collect { backEvent ->
					val startY = initialTouchY ?: backEvent.touchY.also { initialTouchY = it }
					lastSwipeEdge = backEvent.swipeEdge
					lastBackProgress = backEvent.progress.coerceIn(0f, 1f)
					val sway = computeOHealthPredictiveSway(
						backProgress = backEvent.progress,
						swipeEdge = backEvent.swipeEdge,
						touchDeltaY = backEvent.touchY - startY,
						containerWidthPx = containerWidthPx,
						maxSwayYPx = maxSwayYPx,
					)
					morphProgress.snapTo(sway.morphProgress)
					swayX.snapTo(sway.offsetX)
					swayY.snapTo(sway.offsetY)
				}
				onDismiss()
			} catch (_: CancellationException) {
				lastBackProgress = 0f
				val openSpring = oHealthCardOpenProgressSpring(speedScale)
				coroutineScope {
					launch { swayX.animateTo(0f, openSpring) }
					launch { swayY.animateTo(0f, openSpring) }
					morphProgress.animateTo(targetValue = 1f, animationSpec = openSpring)
				}
			}
		}

		var rootOffset by remember { mutableStateOf(Offset.Zero) }
		BoxWithConstraints(
			modifier = Modifier
				.fillMaxSize()
				.onGloballyPositioned { rootOffset = it.positionInRoot() }
				.drawBehind {
					val pNow = morphProgress.value.coerceIn(0f, 1f)
					val alpha = scrimBaseAlpha * pNow
					if (alpha > 0.002f) {
						drawRect(Color.Black.copy(alpha = alpha))
					}
				}
				.then(
					if (show) {
						Modifier.clickable(
							interactionSource = remember { MutableInteractionSource() },
							indication = null,
						) { onDismiss() }
					} else {
						Modifier
					}
				)
		) {
			val fullWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
			val fullHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
			if (containerWidthPx != fullWidthPx) containerWidthPx = fullWidthPx
			val targetWidthPx = min(fullWidthPx - with(density) { 40.dp.toPx() }, with(density) { 420.dp.toPx() })
				.coerceAtLeast(with(density) { 260.dp.toPx() })
			val targetHeightPx = min(fullHeightPx * 0.72f, with(density) { 520.dp.toPx() })
				.coerceAtLeast(with(density) { 320.dp.toPx() })
			val targetLeftPx = (fullWidthPx - targetWidthPx) * 0.5f
			val targetTopPx = (fullHeightPx - targetHeightPx) * 0.5f

			val fallbackWidthPx = targetWidthPx * 0.88f
			val fallbackHeightPx = with(density) { 64.dp.toPx() }
			val activeOrigin = latchedBounds
			val startLeftPx = activeOrigin?.let { it.left - rootOffset.x } ?: ((fullWidthPx - fallbackWidthPx) * 0.5f)
			val startTopPx = activeOrigin?.let { it.top - rootOffset.y } ?: ((fullHeightPx - fallbackHeightPx) * 0.5f)
			val startWidthPx = activeOrigin?.width?.takeIf { it > 0f } ?: fallbackWidthPx
			val startHeightPx = activeOrigin?.height?.takeIf { it > 0f } ?: fallbackHeightPx

			val pClamped = morphProgress.value.coerceIn(0f, 1f)
			val morphBounds = computeOHealthRectMorphBounds(
				startLeft = startLeftPx,
				startTop = startTopPx,
				startWidth = startWidthPx,
				startHeight = startHeightPx,
				targetLeft = targetLeftPx,
				targetTop = targetTopPx,
				targetWidth = targetWidthPx,
				targetHeight = targetHeightPx,
				rawProgress = morphProgress.value,
			)
			val midArcDp = (sin(pClamped * PI).toFloat().coerceIn(0f, 1f) * 8f).dp
			val cornerDp = (latchedCorner * (1f - pClamped) + 26.dp * pClamped + midArcDp).coerceAtLeast(0.dp)
			val morphShape = SquircleShape(cornerDp)
			val containerAlpha = if (activeOrigin != null) 1f else (pClamped / 0.14f).coerceIn(0f, 1f)
			val shadowElevationDp = (22f * ((pClamped - 0.16f) / 0.84f).coerceIn(0f, 1f)).dp
			val sourceAlpha = (1f - (pClamped / 0.38f)).coerceIn(0f, 1f)
			val previewScaleX = (morphBounds.width / startWidthPx).coerceIn(0.96f, 1f)
			val previewScaleY = (morphBounds.height / startHeightPx).coerceIn(0.96f, 1f)
			val contentAlpha = ((pClamped - 0.30f) / 0.45f).coerceIn(0f, 1f)
			val contentZoom = 0.92f + 0.08f * pClamped
			val targetWidthDp = with(density) { targetWidthPx.toDp() }
			val targetHeightDp = with(density) { targetHeightPx.toDp() }
			val startWidthDp = with(density) { startWidthPx.toDp() }
			val startHeightDp = with(density) { startHeightPx.toDp() }

			Box(
				modifier = Modifier
					.offset { IntOffset(morphBounds.left.roundToInt(), morphBounds.top.roundToInt()) }
					.size(
						width = with(density) { morphBounds.width.toDp() },
						height = with(density) { morphBounds.height.toDp() },
					)
					.graphicsLayer {
						alpha = containerAlpha
						translationX = swayX.value
						translationY = swayY.value
						clip = pClamped < 0.998f || abs(swayX.value) > 0.5f
					}
					.then(
						if (shadowElevationDp > 0.5.dp) {
							Modifier.shadow(
								elevation = shadowElevationDp,
								shape = morphShape,
								ambientColor = Color.Black.copy(alpha = 0.34f),
								spotColor = Color.Black.copy(alpha = 0.42f),
							)
						} else {
							Modifier
						}
					)
					.clip(morphShape)
					.background(solidCardColor)
					.then(
						if (show) {
							Modifier.clickable(
								interactionSource = remember { MutableInteractionSource() },
								indication = null,
							) {}
						} else {
							Modifier
						}
					)
			) {
				if (originPreview != null && sourceAlpha > 0.005f) {
					Box(
						contentAlignment = Alignment.Center,
						modifier = Modifier
							.fillMaxSize()
							.graphicsLayer {
								alpha = sourceAlpha
								scaleX = previewScaleX
								scaleY = previewScaleY
							}
					) {
						Box(
							contentAlignment = Alignment.CenterStart,
							modifier = Modifier.requiredSize(width = startWidthDp, height = startHeightDp),
						) {
							originPreview()
						}
					}
				}

				Box(
					contentAlignment = Alignment.Center,
					modifier = Modifier
						.fillMaxSize()
						.graphicsLayer {
							alpha = contentAlpha
							scaleX = contentZoom
							scaleY = contentZoom
							transformOrigin = TransformOrigin.Center
						}
				) {
					Column(
						verticalArrangement = Arrangement.spacedBy(12.dp),
						modifier = Modifier
							.requiredSize(width = targetWidthDp, height = targetHeightDp)
							.padding(20.dp),
					) {
						Row(
							verticalAlignment = Alignment.CenterVertically,
							horizontalArrangement = Arrangement.spacedBy(10.dp),
							modifier = Modifier.fillMaxWidth(),
						) {
							if (icon != null) {
								val tint = iconColor ?: MiuixTheme.colorScheme.primary
								CompositionLocalProvider(LocalContentColor provides tint) {
									Box(
										contentAlignment = Alignment.Center,
										modifier = Modifier.size(22.dp),
									) {
										icon()
									}
								}
							}
							Text(
								text = title,
								fontSize = 17.sp,
								fontWeight = FontWeight.SemiBold,
								color = UltraPalette.textPrimary(isDark),
								maxLines = 1,
								overflow = TextOverflow.Ellipsis,
								modifier = Modifier.weight(1f),
							)
							Text(
								text = stringResource(id = R.string.feature_settings_preview_badge),
								fontSize = 11.sp,
								fontWeight = FontWeight.SemiBold,
								color = MiuixTheme.colorScheme.primary,
								modifier = Modifier
									.clip(badgeShape)
									.background(MiuixTheme.colorScheme.primary.copy(alpha = 0.14f))
									.padding(horizontal = 8.dp, vertical = 3.dp),
							)
						}

						if (!summary.isNullOrBlank()) {
							Text(
								text = summary,
								fontSize = 12.5.sp,
								color = UltraPalette.textSecondary(isDark),
								maxLines = 1,
								overflow = TextOverflow.Ellipsis,
							)
						}

						BoxWithConstraints(
							modifier = Modifier
								.fillMaxWidth()
								.weight(1f)
								.clip(previewFrameShape)
								.background(UltraPalette.canvas(isDark))
						) {
							// Render the settings page at full device width, cleanly zoomed out to fit the preview frame
							val viewportW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
							val viewportH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
							val zoomScale = (viewportW / fullWidthPx).coerceIn(0.45f, 1f)
							val deviceW = fullWidthPx.roundToInt().coerceAtLeast(1)
							val virtualH = (viewportH / zoomScale).roundToInt().coerceAtLeast(1)
							Box(
								modifier = Modifier
									.fillMaxSize()
									.layout { measurable, _ ->
										val placeable = measurable.measure(
											Constraints.fixed(width = deviceW, height = virtualH)
										)
										layout(viewportW.roundToInt(), viewportH.roundToInt()) {
											placeable.placeWithLayer(0, 0) {
												scaleX = zoomScale
												scaleY = zoomScale
												transformOrigin = TransformOrigin(0f, 0f)
											}
										}
									}
							) {
								Column(
									modifier = Modifier
										.fillMaxSize()
										.verticalScroll(rememberScrollState(), enabled = show)
										.padding(vertical = 12.dp),
								) {
									previewContent()
								}
							}
						}

						Spacer(Modifier.height(2.dp))

						Row(
							horizontalArrangement = Arrangement.spacedBy(10.dp),
							modifier = Modifier.fillMaxWidth(),
						) {
							TextButton(
								text = stringResource(id = com.sapuseven.untis.core.ui.R.string.core_ui_action_close),
								onClick = onDismiss,
								modifier = Modifier.weight(1f),
							)
							TextButton(
								text = stringResource(id = R.string.feature_settings_preview_open),
								onClick = {
									skipCloseAnimation = true
									onDismiss()
									onOpen()
								},
								colors = ButtonDefaults.textButtonColorsPrimary(),
								modifier = Modifier.weight(1f),
							)
						}
					}
				}
			}
		}
		}
	}
}
