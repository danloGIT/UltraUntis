package com.sapuseven.untis.core.ui.common

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.branding.LocalIsOledTheme
import com.sapuseven.untis.core.ui.glass.LocalLiquidGlassConfig
import com.sapuseven.untis.core.ui.glass.SubmenuEdgeBlurShaderHolder
import com.sapuseven.untis.core.ui.glass.createSubmenuEdgeBlurEffect
import com.sapuseven.untis.core.ui.glass.isRenderEffectSupported
import com.sapuseven.untis.core.ui.glass.ultraLiquidGlass
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.LocalContentColor
import kotlin.math.roundToInt

@Stable
internal class UltraOverlayEntry(
	val key: Any,
	initialContent: @Composable () -> Unit,
) {
	var content: @Composable () -> Unit = initialContent
}

@Stable
class UltraOverlayController {
	internal val entries = mutableStateListOf<UltraOverlayEntry>()

	internal fun register(key: Any, content: @Composable () -> Unit) {
		val existing = entries.firstOrNull { it.key == key }
		if (existing != null) {
			existing.content = content
		} else {
			entries.add(UltraOverlayEntry(key, content))
		}
	}

	internal fun unregister(key: Any) {
		entries.removeAll { it.key == key }
	}
}

val LocalUltraOverlayHost = compositionLocalOf<UltraOverlayController?> { null }
val LocalInGlassOverlay = compositionLocalOf { false }

/**
 * Wraps content inside glass overlays/submenus with native API 31+ progressive top/bottom
 * edge blur directly on the child layer so transparent pixels stay transparent (zero black bars)
 * while scrolling items soften seamlessly at the rim.
 */
@Composable
fun UltraProgressiveBlurContainer(
	modifier: Modifier = Modifier,
	topBlurHeight: Dp = 20.dp,
	bottomBlurHeight: Dp = 24.dp,
	showTopBlur: Boolean = true,
	showBottomBlur: Boolean = true,
	startBlurWidth: Dp = 0.dp,
	endBlurWidth: Dp = 0.dp,
	showStartBlur: Boolean = false,
	showEndBlur: Boolean = false,
	content: @Composable () -> Unit,
) {
	val glassConfig = LocalLiquidGlassConfig.current
	val enableEdgeBlur = glassConfig.dynamicBlurEnabled &&
		glassConfig.dynamicBlurDp > 0.5f &&
		isRenderEffectSupported() &&
		Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
	if (!enableEdgeBlur) {
		Box(modifier = modifier) {
			content()
		}
		return
	}

	val density = LocalDensity.current
	val isLtr = LocalLayoutDirection.current == LayoutDirection.Ltr
	var containerWidthPx by remember { mutableFloatStateOf(0f) }
	var containerHeightPx by remember { mutableFloatStateOf(0f) }
	val edgeBlurPx = with(density) { (glassConfig.dynamicBlurDp * 0.75f).coerceIn(4f, 22f).dp.toPx() }
	val topPx = if (showTopBlur) with(density) { topBlurHeight.toPx() } else 0f
	val bottomPx = if (showBottomBlur) with(density) { bottomBlurHeight.toPx() } else 0f
	val startPx = if (showStartBlur) with(density) { startBlurWidth.toPx() } else 0f
	val endPx = if (showEndBlur) with(density) { endBlurWidth.toPx() } else 0f
	val leftPx = if (isLtr) startPx else endPx
	val rightPx = if (isLtr) endPx else startPx
	val shaderHolder = remember { SubmenuEdgeBlurShaderHolder() }
	val edgeEffect = remember(containerWidthPx, containerHeightPx, topPx, bottomPx, leftPx, rightPx, edgeBlurPx, enableEdgeBlur) {
		if (enableEdgeBlur && (topPx > 0.5f || bottomPx > 0.5f || leftPx > 0.5f || rightPx > 0.5f)) {
			createSubmenuEdgeBlurEffect(
				widthPx = containerWidthPx,
				heightPx = containerHeightPx,
				topBlurPx = topPx,
				bottomBlurPx = bottomPx,
				leftBlurPx = leftPx,
				rightBlurPx = rightPx,
				blurRadiusPx = edgeBlurPx,
				shaderHolder = shaderHolder,
			)
		} else {
			null
		}
	}

	Box(
		modifier = modifier
			.onSizeChanged {
				containerWidthPx = it.width.toFloat()
				containerHeightPx = it.height.toFloat()
			}
			.graphicsLayer {
				clip = true
				if (edgeEffect != null) {
					renderEffect = edgeEffect
					compositingStrategy = CompositingStrategy.Offscreen
				}
			}
	) {
		content()
	}
}

/**
 * Hosts modals/sheets in the same window ABOVE the [LayerBackdrop] scene so Liquid Glass sheets
 * and dialogs sample the underlying screen at 1:1 coordinates without Miuix's crashing NavigationBackHandler.
 */
@Composable
fun UltraOverlayHost(
	modifier: Modifier = Modifier,
	content: @Composable () -> Unit,
) {
	val controller = remember { UltraOverlayController() }
	CompositionLocalProvider(LocalUltraOverlayHost provides controller) {
		Box(modifier = modifier.fillMaxSize()) {
			content()
			controller.entries.forEach { entry ->
				key(entry.key) {
					entry.content()
				}
			}
		}
	}
}

/**
 * Registers an arbitrary full-screen overlay inside the active [UltraOverlayHost] so it covers
 * scaffolds/top bars while staying beneath app-level chrome such as [FpsOverlayHud].
 */
@Composable
fun UltraFullScreenOverlay(
	show: Boolean,
	onDismissRequest: (() -> Unit)? = null,
	content: @Composable () -> Unit,
) {
	val overlayHost = LocalUltraOverlayHost.current
	val overlayKey = remember { Any() }
	if (!show) return

	if (overlayHost != null) {
		SideEffect {
			overlayHost.register(overlayKey, content)
		}
		DisposableEffect(overlayHost, overlayKey) {
			onDispose { overlayHost.unregister(overlayKey) }
		}
	} else {
		Dialog(
			onDismissRequest = { onDismissRequest?.invoke() },
			properties = DialogProperties(
				usePlatformDefaultWidth = false,
				decorFitsSystemWindows = false,
			),
		) {
			content()
		}
	}
}

@Composable
fun UltraDialog(
	show: Boolean,
	onDismissRequest: (() -> Unit)? = null,
	modifier: Modifier = Modifier,
	title: String? = null,
	summary: String? = null,
	insideMargin: DpSize = DpSize(20.dp, 20.dp),
	outsideMargin: DpSize = DpSize(20.dp, 24.dp),
	maxWidth: Dp = 400.dp,
	showEdgeBlur: Boolean = false,
	content: @Composable () -> Unit,
) {
	val overlayHost = LocalUltraOverlayHost.current
	val overlayKey = remember { Any() }
	val visibleState = remember { MutableTransitionState(false) }

	LaunchedEffect(show) {
		visibleState.targetState = show
	}

	val isActive = show || visibleState.currentState || !visibleState.isIdle
	if (!isActive) return

	val isDark = LocalIsDarkTheme.current
	val isOled = LocalIsOledTheme.current
	val speedScale = LocalAnimationSpeedScale.current
	val backdrop = if (overlayHost != null) LocalBackdrop.current else null
	val glassEnabled = LocalLiquidGlassConfig.current.enabled
	val deviceCorners = rememberDeviceCornerRadii()
	val cornerRadius = deviceCorners.concentricBottomRadius(14.dp, min = 26.dp, max = 36.dp)
	val dialogShape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
	val scrimColor = Color.Black.copy(alpha = if (isDark && isOled) 0.68f else if (isDark) 0.54f else 0.32f)

	val overlayContent: @Composable () -> Unit = {
		BackHandler(enabled = show && onDismissRequest != null) {
			onDismissRequest?.invoke()
		}
		Box(modifier = Modifier.fillMaxSize()) {
			AnimatedVisibility(
				visibleState = visibleState,
				enter = fadeIn(tween(ultraDuration(200, speedScale))),
				exit = fadeOut(tween(ultraDuration(150, speedScale))),
			) {
				Box(
					modifier = Modifier
						.fillMaxSize()
						.background(scrimColor)
						.clickable(
							interactionSource = remember { MutableInteractionSource() },
							indication = null,
						) { onDismissRequest?.invoke() }
				)
			}

			AnimatedVisibility(
				visibleState = visibleState,
				enter = fadeIn(ultraTween(190, speedScale)) + scaleIn(
					initialScale = 0.94f,
					animationSpec = ultraTween(210, speedScale),
				),
				exit = fadeOut(ultraTween(140, speedScale)) + scaleOut(
					targetScale = 0.94f,
					animationSpec = ultraTween(140, speedScale),
				),
				modifier = Modifier.align(Alignment.Center),
			) {
				Column(
					modifier = modifier
						.padding(horizontal = outsideMargin.width, vertical = outsideMargin.height)
						.widthIn(max = maxWidth)
						.fillMaxWidth()
						.ultraLiquidGlass(
							backdrop = backdrop,
							shape = dialogShape,
							blurRadius = 14.dp,
							refractionHeight = 22.dp,
							refractionAmount = 26.dp,
							chromaticAberration = true,
							isOverlay = true,
							reactive = false,
							reactiveStrength = 0f,
							fallbackColor = UltraPalette.card(isDark).copy(alpha = 0.96f),
						)
						.clickable(
							interactionSource = remember { MutableInteractionSource() },
							indication = null,
						) {}
						.padding(
							horizontal = insideMargin.width,
							vertical = (insideMargin.height - 8.dp).coerceAtLeast(8.dp),
						)
				) {
					CompositionLocalProvider(
						LocalContentColor provides UltraPalette.textPrimary(isDark),
						LocalInGlassOverlay provides glassEnabled,
					) {
						if (!title.isNullOrBlank()) {
							Text(
								text = title,
								fontSize = 18.sp,
								fontWeight = FontWeight.SemiBold,
								color = UltraPalette.textPrimary(isDark),
								textAlign = TextAlign.Center,
								modifier = Modifier
									.fillMaxWidth()
									.padding(bottom = if (summary.isNullOrBlank()) 12.dp else 6.dp)
							)
						}
						if (!summary.isNullOrBlank()) {
							Text(
								text = summary,
								fontSize = 14.sp,
								color = UltraPalette.textSecondary(isDark),
								textAlign = TextAlign.Center,
								modifier = Modifier
									.fillMaxWidth()
									.padding(bottom = 14.dp)
							)
						}
						if (showEdgeBlur) {
							UltraProgressiveBlurContainer(
								modifier = Modifier.fillMaxWidth(),
								topBlurHeight = 16.dp,
								bottomBlurHeight = 16.dp,
							) {
								Box(
									modifier = Modifier
										.fillMaxWidth()
										.padding(vertical = 2.dp)
								) {
									content()
								}
							}
						} else {
							Box(
								modifier = Modifier
									.fillMaxWidth()
									.padding(vertical = 2.dp)
							) {
								content()
							}
						}
					}
				}
			}
		}
	}

	if (overlayHost != null) {
		SideEffect {
			overlayHost.register(overlayKey, overlayContent)
		}
		DisposableEffect(overlayHost, overlayKey) {
			onDispose { overlayHost.unregister(overlayKey) }
		}
	} else {
		Dialog(
			onDismissRequest = { onDismissRequest?.invoke() },
			properties = DialogProperties(
				usePlatformDefaultWidth = false,
				dismissOnBackPress = onDismissRequest != null,
				dismissOnClickOutside = onDismissRequest != null,
			),
		) {
			overlayContent()
		}
	}
}

@Composable
fun UltraBottomSheet(
	show: Boolean,
	onDismissRequest: (() -> Unit)? = null,
	modifier: Modifier = Modifier,
	title: String? = null,
	startAction: @Composable (() -> Unit)? = null,
	endAction: @Composable (() -> Unit)? = null,
	insideMargin: DpSize = DpSize(16.dp, 8.dp),
	allowDismiss: Boolean = true,
	showEdgeBlur: Boolean = true,
	useGlass: Boolean = true,
	reactiveGlass: Boolean = false,
	edgeToEdge: Boolean = false,
	content: @Composable () -> Unit,
) {
	val overlayHost = LocalUltraOverlayHost.current
	val overlayKey = remember { Any() }
	val visibleState = remember { MutableTransitionState(false) }

	LaunchedEffect(show) {
		visibleState.targetState = show
	}

	val isActive = show || visibleState.currentState || !visibleState.isIdle
	if (!isActive) return

	val isDark = LocalIsDarkTheme.current
	val isOled = LocalIsOledTheme.current
	val speedScale = LocalAnimationSpeedScale.current
	val backdrop = if (overlayHost != null && useGlass) LocalBackdrop.current else null
	val glassEnabled = LocalLiquidGlassConfig.current.enabled
	val effectiveGlass = useGlass && glassEnabled
	val solidSheetBg = when {
		isDark && isOled -> Color(0xFF09090C)
		isDark -> Color(0xFF131317)
		else -> UltraPalette.canvas(false)
	}
	val deviceCorners = rememberDeviceCornerRadii()
	val useFloatingBezel = !edgeToEdge && deviceCorners.hasRoundedDisplay
	val bottomCorner = if (useFloatingBezel) deviceCorners.concentricBottomRadius(10.dp, min = 24.dp, max = 40.dp) else 0.dp
	val sheetShape = remember(edgeToEdge, useFloatingBezel, bottomCorner) {
		RoundedCornerShape(
			topStart = if (edgeToEdge) 28.dp else 30.dp,
			topEnd = if (edgeToEdge) 28.dp else 30.dp,
			bottomStart = bottomCorner,
			bottomEnd = bottomCorner,
		)
	}
	val scrimColor = Color.Black.copy(alpha = if (isDark && isOled) 0.68f else if (isDark) 0.54f else 0.32f)
	val maxSheetHeight = (LocalConfiguration.current.screenHeightDp.dp * if (edgeToEdge) 0.90f else 0.86f).coerceAtLeast(240.dp)
	val density = LocalDensity.current
	val dismissThresholdPx = with(density) { 96.dp.toPx() }
	val performHaptic = rememberUltraHaptics()
	val scope = rememberCoroutineScope()
	val dragOffset = remember { Animatable(0f) }
	var crossedDismissThreshold by remember { mutableStateOf(false) }

	LaunchedEffect(show) {
		if (show) {
			dragOffset.snapTo(0f)
			crossedDismissThreshold = false
			performHaptic(UltraHaptic.Tap)
		}
	}

	val overlayContent: @Composable () -> Unit = {
		BackHandler(enabled = show && allowDismiss) {
			onDismissRequest?.invoke()
		}
		Box(modifier = Modifier.fillMaxSize()) {
			AnimatedVisibility(
				visibleState = visibleState,
				enter = fadeIn(tween(ultraDuration(220, speedScale))),
				exit = fadeOut(tween(ultraDuration(180, speedScale))),
			) {
				Box(
					modifier = Modifier
						.fillMaxSize()
						.background(scrimColor)
						.clickable(
							interactionSource = remember { MutableInteractionSource() },
							indication = null,
						) {
							if (allowDismiss) onDismissRequest?.invoke()
						}
				)
			}

			AnimatedVisibility(
				visibleState = visibleState,
				enter = slideInVertically(
					initialOffsetY = { it },
					animationSpec = ultraNoBounceSpring(baseStiffness = 440f, speedScale = speedScale),
				) + fadeIn(ultraTween(180, speedScale)),
				exit = slideOutVertically(
					targetOffsetY = { it },
					animationSpec = tween(ultraDuration(190, speedScale), easing = FastOutSlowInEasing),
				) + fadeOut(ultraTween(150, speedScale)),
				modifier = Modifier
					.align(Alignment.BottomCenter)
					.then(
						if (useFloatingBezel) {
							Modifier
								.navigationBarsPadding()
								.padding(horizontal = 10.dp, vertical = 10.dp)
						} else {
							Modifier
						}
					),
			) {
				Column(
					modifier = modifier
						.offset { IntOffset(0, dragOffset.value.roundToInt().coerceAtLeast(0)) }
						.then(if (edgeToEdge) Modifier else Modifier.widthIn(max = 560.dp))
						.fillMaxWidth()
						.heightIn(max = maxSheetHeight)
						.imePadding()
						.then(
							if (useGlass) {
								Modifier.ultraLiquidGlass(
									backdrop = backdrop,
									shape = sheetShape,
									blurRadius = 14.dp,
									refractionHeight = 24.dp,
									refractionAmount = 28.dp,
									chromaticAberration = true,
									isOverlay = true,
									reactive = reactiveGlass,
									reactiveStrength = 0.55f,
									fallbackColor = UltraPalette.card(isDark).copy(alpha = 0.96f),
								)
							} else {
								Modifier
									.shadow(
										elevation = 18.dp,
										shape = sheetShape,
										ambientColor = Color.Black.copy(alpha = 0.35f),
										spotColor = Color.Black.copy(alpha = 0.45f),
									)
									.clip(sheetShape)
									.background(solidSheetBg)
									.border(1.dp, UltraPalette.hairline(isDark), sheetShape)
							}
						)
						.clickable(
							interactionSource = remember { MutableInteractionSource() },
							indication = null,
						) {}
				) {
					Column(
						horizontalAlignment = Alignment.CenterHorizontally,
						modifier = Modifier
							.fillMaxWidth()
							.then(
								if (allowDismiss) {
									Modifier.pointerInput(Unit) {
										detectVerticalDragGestures(
											onVerticalDrag = { _, delta ->
												scope.launch {
													val next = (dragOffset.value + delta).coerceAtLeast(0f)
													val nowCrossed = next >= dismissThresholdPx
													if (nowCrossed != crossedDismissThreshold) {
														crossedDismissThreshold = nowCrossed
														performHaptic(UltraHaptic.Tick)
													}
													dragOffset.snapTo(next)
												}
											},
											onDragEnd = {
												scope.launch {
													if (dragOffset.value >= dismissThresholdPx) {
														onDismissRequest?.invoke()
													} else {
														dragOffset.animateTo(0f, ultraNoBounceSpring(baseStiffness = 460f, speedScale = speedScale))
													}
												}
											},
											onDragCancel = {
												scope.launch {
													dragOffset.animateTo(0f, ultraNoBounceSpring(baseStiffness = 460f, speedScale = speedScale))
												}
											},
										)
									}
								} else {
									Modifier
								}
							)
							.padding(top = 10.dp)
					) {
						Box(
							modifier = Modifier
								.width(38.dp)
								.height(4.dp)
								.clip(CircleShape)
								.background(UltraPalette.textMuted(isDark).copy(alpha = 0.44f))
						)

						if (title != null || startAction != null || endAction != null) {
							Box(
								modifier = Modifier
									.fillMaxWidth()
									.padding(horizontal = 16.dp, vertical = 8.dp)
							) {
								if (startAction != null) {
									Box(modifier = Modifier.align(Alignment.CenterStart)) {
										startAction()
									}
								}
								if (!title.isNullOrBlank()) {
									Text(
										text = title,
										fontSize = 18.sp,
										fontWeight = FontWeight.SemiBold,
										color = UltraPalette.textPrimary(isDark),
										maxLines = 1,
										overflow = TextOverflow.Ellipsis,
										textAlign = TextAlign.Center,
										modifier = Modifier
											.align(Alignment.Center)
											.padding(horizontal = 44.dp)
									)
								}
								if (endAction != null) {
									Box(modifier = Modifier.align(Alignment.CenterEnd)) {
										endAction()
									}
								}
							}
						} else {
							Spacer(Modifier.height(8.dp))
						}
					}

					val contentWrapperModifier = Modifier
						.fillMaxWidth()
						.weight(1f, fill = false)
						.padding(horizontal = insideMargin.width)
					if (showEdgeBlur) {
						UltraProgressiveBlurContainer(
							modifier = contentWrapperModifier,
							topBlurHeight = 20.dp,
							bottomBlurHeight = 24.dp,
						) {
							Box(
								modifier = Modifier
									.fillMaxWidth()
									.padding(vertical = 2.dp)
							) {
							CompositionLocalProvider(
								LocalContentColor provides UltraPalette.textPrimary(isDark),
								LocalInGlassOverlay provides effectiveGlass,
							) {
								content()
							}
						}
					}
				} else {
					Box(
						modifier = contentWrapperModifier.padding(vertical = 2.dp)
					) {
						CompositionLocalProvider(
							LocalContentColor provides UltraPalette.textPrimary(isDark),
							LocalInGlassOverlay provides effectiveGlass,
						) {
							content()
						}
					}
				}
				}
			}
		}
	}

	if (overlayHost != null) {
		SideEffect {
			overlayHost.register(overlayKey, overlayContent)
		}
		DisposableEffect(overlayHost, overlayKey) {
			onDispose { overlayHost.unregister(overlayKey) }
		}
	} else {
		Dialog(
			onDismissRequest = { if (allowDismiss) onDismissRequest?.invoke() },
			properties = DialogProperties(
				usePlatformDefaultWidth = false,
				dismissOnBackPress = allowDismiss,
				dismissOnClickOutside = allowDismiss,
			),
		) {
			overlayContent()
		}
	}
}
