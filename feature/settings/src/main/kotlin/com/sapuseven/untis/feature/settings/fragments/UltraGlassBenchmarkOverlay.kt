package com.sapuseven.untis.feature.settings.fragments

import android.content.Context
import android.os.Build
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sapuseven.untis.core.ui.branding.AppBrand
import com.sapuseven.untis.core.ui.branding.BrandWideWordmark
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.AmbientGlassCanvas
import com.sapuseven.untis.core.ui.common.HorizontalPagerIndicator
import com.sapuseven.untis.core.ui.common.LocalAnimationSpeedScale
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraDockItem
import com.sapuseven.untis.core.ui.common.UltraFullScreenOverlay
import com.sapuseven.untis.core.ui.common.UltraGlassFloatingDock
import com.sapuseven.untis.core.ui.common.UltraGlassIconButton
import com.sapuseven.untis.core.ui.common.UltraHaptic
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.UltraProgressiveBlurContainer
import com.sapuseven.untis.core.ui.common.UltraSwitch
import com.sapuseven.untis.core.ui.common.rememberUltraHaptics
import com.sapuseven.untis.core.ui.common.ultraButtonEdgeGlow
import com.sapuseven.untis.core.ui.common.ultraPressScale
import com.sapuseven.untis.core.ui.common.ultraSmoothSpring
import com.sapuseven.untis.core.ui.common.ultraTween
import com.sapuseven.untis.core.ui.dev.DeveloperStressCoordinator
import com.sapuseven.untis.core.ui.dev.PerformanceAutoTuner
import com.sapuseven.untis.core.ui.dev.PerformanceTier
import com.sapuseven.untis.core.ui.dev.PerformanceTuningRecommendation
import com.sapuseven.untis.core.ui.dev.StressTestTarget
import com.sapuseven.untis.core.ui.glass.LiquidGlassConfig
import com.sapuseven.untis.core.ui.glass.LocalLiquidGlassConfig
import com.sapuseven.untis.core.ui.glass.layerBackdrop
import com.sapuseven.untis.core.ui.glass.rememberLayerBackdrop
import com.sapuseven.untis.core.ui.glass.ultraLiquidGlass
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.Close
import top.yukonga.miuix.kmp.icon.glass.Date
import top.yukonga.miuix.kmp.icon.glass.Edit
import top.yukonga.miuix.kmp.icon.glass.Search
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh

private const val BENCHMARK_DURATION_SEC = 11.5f

private data class LiquidTargetSample(
	val normX: Float,
	val normY: Float,
	val envelopeScale: Float,
	val envelopeAlpha: Float,
	val refractionDp: Float,
	val wobble: Float,
	val phaseLabel: String,
)

private fun quintic(u: Float): Float {
	val c = u.coerceIn(0f, 1f)
	return c * c * c * (c * (c * 6f - 15f) + 10f)
}

private fun sampleBenchmarkTarget(elapsedSec: Float, completed: Boolean): LiquidTargetSample {
	if (completed) {
		val t = elapsedSec - BENCHMARK_DURATION_SEC
		val nx = 0.5f + 0.10f * sin(t * 0.9f)
		val ny = 0.42f + 0.04f * cos(t * 1.4f)
		return LiquidTargetSample(
			normX = nx,
			normY = ny,
			envelopeScale = 1f,
			envelopeAlpha = 1f,
			refractionDp = 46f,
			wobble = 0.20f,
			phaseLabel = "Tuned • Slide Liquid Droplet",
		)
	}

	val p = (elapsedSec / BENCHMARK_DURATION_SEC).coerceIn(0f, 1f)
	return when {
		p < 0.11f -> {
			// Smooth ease-in coalescence right onto ultrauntis header
			val u = quintic(p / 0.11f)
			LiquidTargetSample(
				normX = 0.14f + 0.24f * u,
				normY = 0.28f - 0.02f * sin(u * PI.toFloat()),
				envelopeScale = 0.36f + 0.64f * u,
				envelopeAlpha = (u * 1.25f).coerceIn(0f, 1f),
				refractionDp = 6f + 40f * u,
				wobble = 0.35f + 0.62f * sin((u * PI).toFloat()),
				phaseLabel = "Liquid Coalescence • Ease-In",
			)
		}
		p < 0.36f -> {
			// Fluid sweep across ultrauntis header logo
			val u = (p - 0.11f) / 0.25f
			val angle = (u * 2f * PI).toFloat()
			LiquidTargetSample(
				normX = 0.5f - 0.34f * cos(angle + 0.4f),
				normY = 0.28f + 0.018f * sin(angle * 2f),
				envelopeScale = 1f,
				envelopeAlpha = 1f,
				refractionDp = 46f,
				wobble = 0.72f + 0.20f * abs(sin(angle)),
				phaseLabel = "ultrauntis Liquid Sweep",
			)
		}
		p < 0.58f -> {
			// S-curve meniscus glide onto Ultra Glass title
			val u = quintic((p - 0.36f) / 0.22f)
			val nx = 0.5f + 0.33f * sin((u * 1.5f * PI).toFloat())
			val ny = 0.28f + (0.48f - 0.28f) * u
			LiquidTargetSample(
				normX = nx,
				normY = ny,
				envelopeScale = 1f,
				envelopeAlpha = 1f,
				refractionDp = 48f,
				wobble = 0.85f + 0.22f * sin((u * PI).toFloat()),
				phaseLabel = "Unfrosted Liquid Refraction",
			)
		}
		p < 0.88f -> {
			// Full figure-8 liquid orbit while Dynamic Blur + UI suite stress simultaneously
			val u = (p - 0.58f) / 0.30f
			val angle = (u * 3f * PI).toFloat()
			LiquidTargetSample(
				normX = 0.5f + 0.36f * sin(angle),
				normY = 0.38f + 0.12f * sin(angle * 2f),
				envelopeScale = 1f,
				envelopeAlpha = 1f,
				refractionDp = 46f,
				wobble = 0.90f,
				phaseLabel = "120Hz Full-Suite Liquid Pass",
			)
		}
		else -> {
			// Smooth ease-out settle back toward rest
			val u = quintic((p - 0.88f) / 0.12f)
			val nx = (0.5f + 0.18f * (1f - u))
			val ny = 0.38f + 0.04f * u
			LiquidTargetSample(
				normX = nx,
				normY = ny,
				envelopeScale = 1f,
				envelopeAlpha = 1f,
				refractionDp = 46f - 4f * u,
				wobble = 0.82f * (1f - u * 0.78f),
				phaseLabel = "Liquid Settling • Ease-Out",
			)
		}
	}
}

@Composable
internal fun UltraGlassBenchmarkOverlay(
	show: Boolean,
	currentTierLabel: String? = null,
	onApplyRecommendation: (PerformanceTuningRecommendation) -> Unit = {},
	onDismiss: () -> Unit,
) {
	val visibleState = remember { androidx.compose.animation.core.MutableTransitionState(false) }
	LaunchedEffect(show) {
		visibleState.targetState = show
	}
	val isVisible = show || visibleState.currentState || !visibleState.isIdle

	UltraFullScreenOverlay(
		show = isVisible,
		onDismissRequest = onDismiss,
	) {
		val context = LocalContext.current
		val isDark = LocalIsDarkTheme.current
		val speedScale = LocalAnimationSpeedScale.current
		val performHaptic = rememberUltraHaptics()
		val density = LocalDensity.current

		var runSeed by remember { mutableIntStateOf(0) }
		var progress by remember { mutableFloatStateOf(0f) }
		var completed by remember { mutableStateOf(false) }
		var tuningRecommendation by remember { mutableStateOf<PerformanceTuningRecommendation?>(null) }
		var phaseLabel by remember { mutableStateOf("Preparing Liquid Stage…") }

		// Live physics state for the real liquid glass droplet
		var simPosX by remember { mutableFloatStateOf(0.14f) }
		var simPosY by remember { mutableFloatStateOf(0.28f) }
		var simVelX by remember { mutableFloatStateOf(0f) }
		var simVelY by remember { mutableFloatStateOf(0f) }
		var envScale by remember { mutableFloatStateOf(0.36f) }
		var envAlpha by remember { mutableFloatStateOf(0f) }
		var liquidRefractionDp by remember { mutableFloatStateOf(14f) }
		var liquidPhase by remember { mutableFloatStateOf(0f) }
		var liquidWobble by remember { mutableFloatStateOf(0f) }

		// Full-suite stress drivers (Dynamic Blur + Interactive Widgets + Selective Diff-Blur)
		var dynamicBlurDp by remember { mutableFloatStateOf(0f) }
		var suiteSwitchChecked by remember { mutableStateOf(false) }
		var suiteDockIndex by remember { mutableIntStateOf(0) }
		var suiteButtonPressed by remember { mutableStateOf(false) }
		var diffCardBlurDp by remember { mutableFloatStateOf(0f) }
		var diffCardHighlighted by remember { mutableStateOf(false) }
		val suitePagerState = rememberPagerState(initialPage = 0, pageCount = { 4 })

		// Manual drag override once benchmark completes
		var userDraggingDroplet by remember { mutableStateOf(false) }
		var userDragNormX by remember { mutableFloatStateOf(0.5f) }
		var userDragNormY by remember { mutableFloatStateOf(0.42f) }

		fun handleDismiss() {
			DeveloperStressCoordinator.stopStressTest()
			onDismiss()
		}

		BackHandler(enabled = show) {
			handleDismiss()
		}

		// Automated widget cadence alongside the liquid glass physics loop
		LaunchedEffect(show, runSeed) {
			if (!show) return@LaunchedEffect
			var step = 0
			while (true) {
				delay(650L)
				step++
				suiteSwitchChecked = step % 2 == 1
				suiteButtonPressed = step % 2 == 1
				if (step % 2 == 0) {
					suiteDockIndex = (suiteDockIndex + 1) % 3
					suitePagerState.animateScrollToPage(
						page = step / 2 % 4,
						animationSpec = ultraSmoothSpring(speedScale = speedScale),
					)
				}
				if (step % 3 == 0) {
					diffCardHighlighted = !diffCardHighlighted
				}
			}
		}

		// Continuous physics + telemetry + blur driver
		LaunchedEffect(show, runSeed) {
			if (!show) return@LaunchedEffect
			progress = 0f
			completed = false
			tuningRecommendation = null
			simPosX = 0.14f
			simPosY = 0.28f
			simVelX = 0f
			simVelY = 0f
			envScale = 0.36f
			envAlpha = 0f
			liquidWobble = 0.35f
			userDraggingDroplet = false
			DeveloperStressCoordinator.startUltraGlassBenchmark()

			var startNanos = 0L
			var prevNanos = 0L
			var markedFinished = false
			val localFrameSamples = ArrayList<Float>(800)

			while (true) {
				withFrameNanos { frameNanos ->
					if (startNanos == 0L) {
						startNanos = frameNanos
						prevNanos = frameNanos
					}
					val dt = ((frameNanos - prevNanos) / 1_000_000_000f).coerceIn(0.001f, 0.033f)
					val frameMs = (frameNanos - prevNanos) / 1_000_000f
					prevNanos = frameNanos
					if (frameMs > 0.1f && frameMs < 250f && !markedFinished) {
						localFrameSamples.add(frameMs)
					}

					val elapsedSec = (frameNanos - startNanos) / 1_000_000_000f
					val p = (elapsedSec / BENCHMARK_DURATION_SEC).coerceIn(0f, 1f)
					progress = p

					if (p >= 1f && !markedFinished) {
						markedFinished = true
						completed = true
						DeveloperStressCoordinator.finishStressTest()

						val coordSummary = DeveloperStressCoordinator.state.value.lastSummary
						val avgFps = coordSummary?.avgFps ?: run {
							val avg = localFrameSamples.ifEmpty { listOf(16.6f) }.average().toFloat().coerceAtLeast(0.1f)
							1000f / avg
						}
						val p95Ms = coordSummary?.p95FrameMs ?: run {
							val sorted = localFrameSamples.ifEmpty { listOf(16.6f) }.sorted()
							sorted[((sorted.size - 1) * 0.95f).roundToInt().coerceIn(0, sorted.lastIndex)]
						}
						val jankCount = coordSummary?.jankFrames ?: localFrameSamples.count { it > 18f }
						val totalFrames = coordSummary?.totalFrames ?: localFrameSamples.size
						val displayRefresh = runCatching {
							@Suppress("DEPRECATION")
							(context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager)?.defaultDisplay?.refreshRate ?: 60f
						}.getOrDefault(60f)

						val recommendation = PerformanceAutoTuner.evaluate(
							avgFps = avgFps,
							p95FrameMs = p95Ms,
							jankFrames = jankCount,
							totalFrames = totalFrames,
							targetRefreshRateHz = displayRefresh,
						)
						tuningRecommendation = recommendation
						onApplyRecommendation(recommendation)
						performHaptic(UltraHaptic.Confirm)
					} else if (!markedFinished) {
						DeveloperStressCoordinator.updateProgress(p)
					}

					val sample = sampleBenchmarkTarget(elapsedSec, markedFinished)
					phaseLabel = if (userDraggingDroplet) "Interactive Liquid Mode" else sample.phaseLabel

					val targetX = if (markedFinished && userDraggingDroplet) userDragNormX else sample.normX
					val targetY = if (markedFinished && userDraggingDroplet) userDragNormY else sample.normY

					// 2D spring-damper integration so the liquid body trails, overshoots, and settles organically
					val stiffness = if (userDraggingDroplet) 140f else 82f
					val damping = if (userDraggingDroplet) 15f else 10.6f
					val ax = (targetX - simPosX) * stiffness - simVelX * damping
					val ay = (targetY - simPosY) * stiffness - simVelY * damping
					simVelX += ax * dt
					simVelY += ay * dt
					simPosX = (simPosX + simVelX * dt).coerceIn(0.05f, 0.95f)
					simPosY = (simPosY + simVelY * dt).coerceIn(0.14f, 0.72f)

					envScale = sample.envelopeScale
					envAlpha = sample.envelopeAlpha
					liquidRefractionDp = sample.refractionDp
					liquidPhase = elapsedSec * 2.35f
					val speedMag = hypot(simVelX.toDouble(), simVelY.toDouble()).toFloat()
					liquidWobble = (sample.wobble + speedMag * 0.35f).coerceIn(0f, 1.35f)

					// Continuous 0..18dp Gaussian Dynamic Blur wave on the dedicated text block
					val wave = 0.5f - 0.5f * cos((elapsedSec * 2.15f).toDouble()).toFloat()
					dynamicBlurDp = 18f * wave

					// Selective single-lesson diff-blur cycle (only 1 card pulses every 2.2s)
					val cyclePhase = (elapsedSec % 2.2f) / 2.2f
					diffCardBlurDp = if (cyclePhase < 0.32f) {
						val u = cyclePhase / 0.32f
						9f * (1f - quintic(u))
					} else {
						0f
					}
				}
			}
		}

		DisposableEffect(show) {
			onDispose {
				if (!show) {
					DeveloperStressCoordinator.stopStressTest()
				}
			}
		}

		AnimatedVisibility(
			visibleState = visibleState,
			enter = fadeIn(ultraTween(240, speedScale)) + scaleIn(
				initialScale = 0.96f,
				animationSpec = ultraSmoothSpring(speedScale = speedScale),
			),
			exit = fadeOut(ultraTween(180, speedScale)) + scaleOut(
				targetScale = 0.97f,
				animationSpec = ultraTween(160, speedScale),
			),
		) {
			// Strictly UNFROSTED / NON-DIFFUSED Liquid Glass (blurDp = 0f) + max Dynamic Blur (18f)
			val unfrostedGlassConfig = remember {
				LiquidGlassConfig(
					enabled = true,
					blurDp = 0f,
					dynamicBlurEnabled = true,
					dynamicBlurDp = 18f,
				)
			}

			CompositionLocalProvider(LocalLiquidGlassConfig provides unfrostedGlassConfig) {
				val stageBackdrop = rememberLayerBackdrop()
				var stageCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
				var logoAnchorY by remember { mutableFloatStateOf(Float.NaN) }
				var glassTextAnchorY by remember { mutableFloatStateOf(Float.NaN) }

				BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
					val widthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(1f)
					val heightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)

					// Backdrop Scene recorded at 1:1 resolution behind the floating unfrosted liquid lens
					Box(
						modifier = Modifier
							.fillMaxSize()
							.onGloballyPositioned { stageCoords = it }
							.layerBackdrop(stageBackdrop)
					) {
						AmbientGlassCanvas(modifier = Modifier.fillMaxSize())

						val hairlineColor = UltraPalette.hairline(isDark)
						val primaryColor = MiuixTheme.colorScheme.primary
						Canvas(modifier = Modifier.fillMaxSize()) {
							val step = 36.dp.toPx()
							var y = step
							while (y < size.height) {
								drawLine(
									color = hairlineColor.copy(alpha = if (isDark) 0.35f else 0.45f),
									start = Offset(0f, y),
									end = Offset(size.width, y),
									strokeWidth = 1f,
								)
								y += step
							}
						}

						Column(
							horizontalAlignment = Alignment.CenterHorizontally,
							verticalArrangement = Arrangement.Center,
							modifier = Modifier
								.fillMaxSize()
								.padding(horizontal = 20.dp)
						) {
							// Row 1: ultrauntis wide header logo + prism spectrum bar
							Column(
								horizontalAlignment = Alignment.CenterHorizontally,
								verticalArrangement = Arrangement.spacedBy(10.dp),
								modifier = Modifier.onGloballyPositioned { coords ->
									val root = stageCoords
									if (root != null && root.isAttached && coords.isAttached) {
										val pos = root.localPositionOf(coords, Offset(0f, coords.size.height / 2f))
										logoAnchorY = pos.y
									}
								}
							) {
								BrandWideWordmark(
									brand = AppBrand.ULTRA_UNTIS,
									isDarkTheme = isDark,
									height = 50.dp,
								)
								Box(
									modifier = Modifier
										.width(216.dp)
										.height(5.dp)
										.clip(CircleShape)
										.background(
											Brush.horizontalGradient(
												listOf(
													primaryColor,
													Color(0xFFFF6D00),
													Color(0xFF00C7BE),
													Color(0xFF5856D6),
												)
											)
										)
								)
							}

							Spacer(Modifier.height(40.dp))

							// Row 2: Ultra Glass optical typography
							Column(
								horizontalAlignment = Alignment.CenterHorizontally,
								verticalArrangement = Arrangement.spacedBy(8.dp),
								modifier = Modifier.onGloballyPositioned { coords ->
									val root = stageCoords
									if (root != null && root.isAttached && coords.isAttached) {
										val pos = root.localPositionOf(coords, Offset(0f, coords.size.height / 2f))
										glassTextAnchorY = pos.y
									}
								}
							) {
								Row(
									verticalAlignment = Alignment.CenterVertically,
									horizontalArrangement = Arrangement.spacedBy(10.dp),
								) {
									Box(
										modifier = Modifier
											.size(10.dp)
											.clip(CircleShape)
											.background(Color(0xFFFF4F79))
									)
									Text(
										text = "Ultra Glass",
										style = TextStyle(
											fontSize = 38.sp,
											fontWeight = FontWeight.Bold,
											letterSpacing = (-1.0).sp,
										),
										color = UltraPalette.textPrimary(isDark),
									)
									Box(
										modifier = Modifier
											.size(10.dp)
											.clip(CircleShape)
											.background(Color(0xFF2F7CF6))
									)
								}
								Box(
									modifier = Modifier
										.width(240.dp)
										.height(3.dp)
										.clip(CircleShape)
										.background(
											Brush.horizontalGradient(
												listOf(
													Color(0xFF2F7CF6),
													primaryColor,
													Color(0xFFFF4F79),
												)
											)
										)
								)
							}

							Spacer(Modifier.height(30.dp))

							// Row 3: Dynamic Blur oscillating cleanly between crisp 0dp and 18dp Gaussian Blur
							Column(
								horizontalAlignment = Alignment.CenterHorizontally,
								verticalArrangement = Arrangement.spacedBy(4.dp),
							) {
								val blurPx = with(density) { dynamicBlurDp.dp.toPx() }
								Text(
									text = "Dynamic Blur",
									style = TextStyle(
										fontSize = 32.sp,
										fontWeight = FontWeight.Bold,
										letterSpacing = (-0.7).sp,
									),
									color = UltraPalette.textPrimary(isDark),
									modifier = Modifier.graphicsLayer {
										if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurPx > 0.5f) {
											renderEffect = BlurEffect(blurPx, blurPx, TileMode.Decal)
										} else if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
											alpha = 1f - 0.55f * (dynamicBlurDp / 18f)
										}
									}
								)
								Text(
									text = String.format(Locale.US, "Dynamic Blur • %.1f dp", dynamicBlurDp),
									style = TextStyle(
										fontFamily = FontFamily.Monospace,
										fontSize = 11.5.sp,
										fontFeatureSettings = "tnum",
									),
									color = UltraPalette.textSecondary(isDark),
								)
							}

							Spacer(Modifier.height(22.dp))

							// Row 4: Full-suite stress showcase (4-edge Progressive Blur + Switch + Pager Dots + 2D Edge Glow + Dock + Selective Diff-Blur)
							UltraProgressiveBlurContainer(
								topBlurHeight = 12.dp,
								bottomBlurHeight = 14.dp,
								startBlurWidth = 14.dp,
								endBlurWidth = 14.dp,
								showTopBlur = true,
								showBottomBlur = true,
								showStartBlur = true,
								showEndBlur = true,
								modifier = Modifier
									.fillMaxWidth()
									.clip(SquircleShape(18.dp))
									.background(UltraPalette.card(isDark).copy(alpha = 0.72f))
									.border(0.75.dp, UltraPalette.hairline(isDark), SquircleShape(18.dp))
									.padding(12.dp),
							) {
								Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
									// Line A: Switch + Animated Pager Indicator + Glowing 2D Button
									Row(
										verticalAlignment = Alignment.CenterVertically,
										horizontalArrangement = Arrangement.SpaceBetween,
										modifier = Modifier.fillMaxWidth()
									) {
										UltraSwitch(
											checked = suiteSwitchChecked,
											onCheckedChange = { suiteSwitchChecked = it },
										)
										Column(horizontalAlignment = Alignment.CenterHorizontally) {
											HorizontalPager(
												state = suitePagerState,
												userScrollEnabled = false,
												modifier = Modifier
													.width(56.dp)
													.height(14.dp),
											) { pageIdx ->
												Box(
													contentAlignment = Alignment.Center,
													modifier = Modifier.fillMaxSize()
												) {
													Text(
														text = "P${pageIdx + 1}",
														fontSize = 10.sp,
														color = UltraPalette.textMuted(isDark),
													)
												}
											}
											HorizontalPagerIndicator(
												pagerState = suitePagerState,
												activeColor = primaryColor,
												inactiveColor = UltraPalette.textMuted(isDark).copy(alpha = 0.35f),
												indicatorWidth = 7.dp,
												spacing = 6.dp,
											)
										}
										val simBtnShape = remember { SquircleShape(10.dp) }
										val simBtnScale = if (suiteButtonPressed) 0.94f else 1f
										Box(
											contentAlignment = Alignment.Center,
											modifier = Modifier
												.graphicsLayer {
													scaleX = simBtnScale
													scaleY = simBtnScale
												}
												.clip(simBtnShape)
												.background(primaryColor.copy(alpha = 0.16f))
												.ultraButtonEdgeGlow(
													shape = simBtnShape,
													glowColor = primaryColor,
													isDark = isDark,
													intensity = 1.0f,
												)
												.padding(horizontal = 10.dp, vertical = 6.dp)
										) {
											Text(
												text = "2D Glow",
												fontSize = 11.5.sp,
												fontWeight = FontWeight.SemiBold,
												color = primaryColor,
											)
										}
									}

									// Line B: Selective Lesson Diff-Blur (Left stays sharp; right blurs & highlights)
									Row(
										horizontalArrangement = Arrangement.spacedBy(8.dp),
										modifier = Modifier.fillMaxWidth()
									) {
										Box(
											modifier = Modifier
												.weight(1f)
												.clip(SquircleShape(10.dp))
												.background(if (isDark) Color(0xFF2B2418) else Color(0xFFFBF3E4))
												.padding(horizontal = 10.dp, vertical = 7.dp)
										) {
											Text(
												text = "Math • Sharp",
												fontSize = 11.5.sp,
												fontWeight = FontWeight.SemiBold,
												color = if (isDark) Color(0xFFF6EDE0) else Color(0xFF2D2006),
											)
										}

										val diffPx = with(density) { diffCardBlurDp.dp.toPx() }
										val diffOutlineColor by animateColorAsState(
											targetValue = if (diffCardHighlighted) Color(0xFFFF3B30) else Color(0xFFFFD60A),
											animationSpec = ultraTween(240, speedScale),
											label = "benchDiffColor",
										)
										Box(
											modifier = Modifier
												.weight(1f)
												.drawBehind {
													if (diffCardHighlighted) {
														drawRoundRect(
															color = diffOutlineColor.copy(alpha = 0.28f),
															cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
															style = Stroke(width = 10f),
														)
													}
												}
												.graphicsLayer {
													renderEffect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && diffPx > 0.3f) {
														BlurEffect(diffPx, diffPx)
													} else {
														null
													}
													alpha = if (diffCardBlurDp > 0.1f) 1f - 0.35f * (diffCardBlurDp / 9f) else 1f
												}
												.clip(SquircleShape(10.dp))
												.background(if (isDark) Color(0xFF231E33) else Color(0xFFF1EDFA))
												.border(1.5.dp, diffOutlineColor, SquircleShape(10.dp))
												.padding(horizontal = 10.dp, vertical = 7.dp)
										) {
											Text(
												text = if (diffCardHighlighted) "Physics • Diff" else "Physics • Sync",
												fontSize = 11.5.sp,
												fontWeight = FontWeight.SemiBold,
												style = TextStyle(
													textDecoration = if (diffCardHighlighted) TextDecoration.LineThrough else TextDecoration.None
												),
												color = if (isDark) Color(0xFFECE8FA) else Color(0xFF241447),
											)
										}
									}

									// Line C: Live Elastic Liquid Glass Floating Dock
									UltraGlassFloatingDock(
										items = remember {
											listOf(
												UltraDockItem("Timetable") { tint ->
													Icon(imageVector = MiuixIcons.Glass.Date, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
												},
												UltraDockItem("Search") { tint ->
													Icon(imageVector = MiuixIcons.Glass.Search, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
												},
												UltraDockItem("Compose") { tint ->
													Icon(imageVector = MiuixIcons.Glass.Edit, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
												},
											)
										},
										selectedIndex = suiteDockIndex,
										onSelect = { suiteDockIndex = it },
										backdrop = stageBackdrop,
										modifier = Modifier.fillMaxWidth(),
									)
								}
							}

							Spacer(Modifier.height(92.dp))
						}
					}

					// Floating completely UNFROSTED real-liquid 3D Ultra Glass droplet
					val lensW = 220.dp
					val lensH = 84.dp
					val lensWPx = with(density) { lensW.toPx() }
					val lensHPx = with(density) { lensH.toPx() }
					val safeLogoY = if (logoAnchorY.isFinite()) logoAnchorY else heightPx * 0.28f
					val safeGlassY = if (glassTextAnchorY.isFinite()) glassTextAnchorY else heightPx * 0.48f

					val blendT = ((simPosY - 0.28f) / 0.20f).coerceIn(0f, 1f)
					val targetCenterY = safeLogoY + (safeGlassY - safeLogoY) * blendT
					val travelRangeX = (widthPx - lensWPx - with(density) { 28.dp.toPx() }).coerceAtLeast(1f)
					val targetCenterX = lensWPx / 2f + with(density) { 14.dp.toPx() } + travelRangeX * simPosX.coerceIn(0f, 1f)

					// Volume-preserving liquid squash/stretch + velocity-morphed asymmetric droplet corners
					val extPullX = tanh((simVelX * 1.35f).toDouble()).toFloat()
					val extPullY = tanh((simVelY * 1.35f).toDouble()).toFloat()
					val speedMag = hypot(simVelX.toDouble(), simVelY.toDouble()).toFloat()
					val extPress = (speedMag * 0.42f + liquidWobble * 0.14f).coerceIn(0f, 0.85f)

					val stretchX = (1f + abs(extPullX) * 0.14f - abs(extPullY) * 0.08f).coerceIn(0.86f, 1.16f)
					val stretchY = (1f / stretchX).coerceIn(0.86f, 1.16f)
					val breathe = 0.03f * sin(liquidPhase * 1.8f) * liquidWobble
					val finalScaleX = (stretchX + breathe) * envScale
					val finalScaleY = (stretchY - breathe * 0.85f) * envScale

					// Trailing corners elongate slightly; leading corners swell into rounded meniscus
					val baseCorner = 42f
					val trailPinch = 11f
					val leftDeform = extPullX * trailPinch
					val topDeform = extPullY * trailPinch
					val dropletShape = RoundedCornerShape(
						topStart = (baseCorner - leftDeform - topDeform + 2.5f * sin(liquidPhase) * liquidWobble).coerceIn(22f, 44f).dp,
						topEnd = (baseCorner + leftDeform - topDeform - 2.5f * cos(liquidPhase * 1.1f) * liquidWobble).coerceIn(22f, 44f).dp,
						bottomEnd = (baseCorner + leftDeform + topDeform + 2.5f * sin(liquidPhase * 1.3f) * liquidWobble).coerceIn(22f, 44f).dp,
						bottomStart = (baseCorner - leftDeform + topDeform - 2.5f * cos(liquidPhase * 0.9f) * liquidWobble).coerceIn(22f, 44f).dp,
					)

					Box(
						modifier = Modifier
							.offset {
								IntOffset(
									(targetCenterX - lensWPx / 2f).roundToInt(),
									(targetCenterY - lensHPx / 2f).roundToInt(),
								)
							}
							.size(lensW, lensH)
							.graphicsLayer {
								alpha = envAlpha
								scaleX = finalScaleX
								scaleY = finalScaleY
							}
							.pointerInput(completed, widthPx, heightPx) {
								if (!completed) return@pointerInput
								detectDragGestures(
									onDragStart = { userDraggingDroplet = true },
									onDragEnd = { userDraggingDroplet = false },
									onDragCancel = { userDraggingDroplet = false },
									onDrag = { change, dragAmount ->
										change.consume()
										userDragNormX = (simPosX + dragAmount.x / travelRangeX).coerceIn(0.05f, 0.95f)
										userDragNormY = (simPosY + dragAmount.y / (heightPx * 0.35f)).coerceIn(0.14f, 0.72f)
									}
								)
							}
							.ultraLiquidGlass(
								backdrop = stageBackdrop,
								shape = dropletShape,
								blurRadius = 0.dp,
								refractionHeight = 26.dp,
								refractionAmount = liquidRefractionDp.dp,
								chromaticAberration = true,
								isOverlay = false,
								tintColor = Color.Transparent,
								enableShadow = true,
								reactive = true,
								reactiveStrength = 1.25f,
								externalPullX = extPullX,
								externalPullY = extPullY,
								externalPress = extPress,
								liquidPhase = liquidPhase,
								liquidWobble = liquidWobble,
							)
					)

					// Top-start close button & phase label (keeps top-end free for FpsOverlayHud)
					Row(
						verticalAlignment = Alignment.CenterVertically,
						horizontalArrangement = Arrangement.spacedBy(10.dp),
						modifier = Modifier
							.align(Alignment.TopStart)
							.statusBarsPadding()
							.padding(start = 14.dp, top = 12.dp)
					) {
						UltraGlassIconButton(
							onClick = {
								performHaptic(UltraHaptic.Tap)
								handleDismiss()
							}
						) {
							Icon(
								imageVector = MiuixIcons.Glass.Close,
								contentDescription = "Close Benchmark",
								tint = UltraPalette.textPrimary(isDark),
							)
						}
						Column {
							Text(
								text = "Ultra Glass Benchmark",
								fontSize = 15.sp,
								fontWeight = FontWeight.SemiBold,
								color = UltraPalette.textPrimary(isDark),
							)
							Text(
								text = phaseLabel,
								fontSize = 11.5.sp,
								color = UltraPalette.textSecondary(isDark),
							)
						}
					}

					// Bottom compact progress + Auto-Tune results + Replay / Done controls
					val primaryColor = MiuixTheme.colorScheme.primary
					val barShape = SquircleShape(18.dp)
					val rec = tuningRecommendation
					Column(
						verticalArrangement = Arrangement.spacedBy(8.dp),
						modifier = Modifier
							.align(Alignment.BottomCenter)
							.navigationBarsPadding()
							.padding(horizontal = 16.dp, vertical = 12.dp)
							.fillMaxWidth()
							.clip(barShape)
							.background(UltraPalette.card(isDark).copy(alpha = 0.92f))
							.border(0.75.dp, UltraPalette.hairline(isDark), barShape)
							.padding(horizontal = 16.dp, vertical = 12.dp)
					) {
						if (completed && rec != null) {
							val tierColor = when (rec.tier) {
								PerformanceTier.ULTRA -> Color(0xFF30D158)
								PerformanceTier.BALANCED -> primaryColor
								PerformanceTier.PERFORMANCE -> Color(0xFFFFD60A)
								PerformanceTier.LITE -> Color(0xFFFF453A)
							}
							Row(
								verticalAlignment = Alignment.CenterVertically,
								horizontalArrangement = Arrangement.SpaceBetween,
								modifier = Modifier.fillMaxWidth()
							) {
								Text(
									text = "Auto-Tuned Tier: ${rec.tier.label}",
									fontSize = 13.5.sp,
									fontWeight = FontWeight.Bold,
									color = tierColor,
								)
								Text(
									text = String.format(
										Locale.US,
										"%.0f FPS • p95 %.1fms",
										rec.measuredAvgFps,
										rec.measuredP95FrameMs,
									),
									style = TextStyle(
										fontFamily = FontFamily.Monospace,
										fontSize = 11.5.sp,
										fontFeatureSettings = "tnum",
									),
									color = UltraPalette.textSecondary(isDark),
								)
							}
							Text(
								text = rec.summary,
								fontSize = 11.5.sp,
								color = UltraPalette.textSecondary(isDark),
								maxLines = 2,
								overflow = TextOverflow.Ellipsis,
							)
							Row(
								horizontalArrangement = Arrangement.spacedBy(8.dp),
								modifier = Modifier.fillMaxWidth()
							) {
								val replayInteraction = remember { MutableInteractionSource() }
								val replayShape = remember { SquircleShape(10.dp) }
								Box(
									contentAlignment = Alignment.Center,
									modifier = Modifier
										.weight(1f)
										.ultraPressScale(replayInteraction, pressedScale = 0.95f)
										.clip(replayShape)
										.background(UltraPalette.raised(isDark))
										.ultraButtonEdgeGlow(shape = replayShape, glowColor = UltraPalette.textSecondary(isDark), isDark = isDark, intensity = 0.6f)
										.clickable(interactionSource = replayInteraction, indication = LocalIndication.current) {
											performHaptic(UltraHaptic.Tap)
											runSeed++
										}
										.padding(vertical = 8.dp)
								) {
									Text(
										text = "Replay",
										fontSize = 12.5.sp,
										fontWeight = FontWeight.SemiBold,
										color = UltraPalette.textPrimary(isDark),
									)
								}
								val doneInteraction = remember { MutableInteractionSource() }
								val doneShape = remember { SquircleShape(10.dp) }
								Box(
									contentAlignment = Alignment.Center,
									modifier = Modifier
										.weight(1f)
										.ultraPressScale(doneInteraction, pressedScale = 0.95f)
										.clip(doneShape)
										.background(primaryColor)
										.ultraButtonEdgeGlow(shape = doneShape, glowColor = primaryColor, isDark = isDark, intensity = 1.0f)
										.clickable(interactionSource = doneInteraction, indication = LocalIndication.current) {
											performHaptic(UltraHaptic.Confirm)
											handleDismiss()
										}
										.padding(vertical = 8.dp)
								) {
									Text(
										text = "Done",
										fontSize = 12.5.sp,
										fontWeight = FontWeight.SemiBold,
										color = MiuixTheme.colorScheme.onPrimary,
									)
								}
							}
						} else {
							Row(
								verticalAlignment = Alignment.CenterVertically,
								horizontalArrangement = Arrangement.SpaceBetween,
								modifier = Modifier.fillMaxWidth()
							) {
								Text(
									text = phaseLabel + (currentTierLabel?.let { " • Current: $it" } ?: ""),
									fontSize = 12.5.sp,
									fontWeight = FontWeight.Medium,
									color = UltraPalette.textPrimary(isDark),
									modifier = Modifier.weight(1f),
									maxLines = 1,
									overflow = TextOverflow.Ellipsis,
								)
								Spacer(Modifier.width(8.dp))
								Text(
									text = "${(progress * 100f).roundToInt()}%",
									fontSize = 12.sp,
									fontWeight = FontWeight.SemiBold,
									color = primaryColor,
								)
							}
							LinearProgressIndicator(
								progress = progress,
								modifier = Modifier.fillMaxWidth(),
							)
						}
					}
				}
			}
		}
	}
}
