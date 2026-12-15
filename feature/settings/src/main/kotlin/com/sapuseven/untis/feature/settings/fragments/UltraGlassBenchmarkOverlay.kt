package com.sapuseven.untis.feature.settings.fragments

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sapuseven.untis.core.ui.branding.AppBrand
import com.sapuseven.untis.core.ui.branding.BrandWideWordmark
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.AmbientGlassCanvas
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraFullScreenOverlay
import com.sapuseven.untis.core.ui.common.UltraGlassIconButton
import com.sapuseven.untis.core.ui.common.UltraHaptic
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.rememberUltraHaptics
import com.sapuseven.untis.core.ui.common.ultraSpring
import com.sapuseven.untis.core.ui.dev.DeveloperStressCoordinator
import com.sapuseven.untis.core.ui.glass.LiquidGlassConfig
import com.sapuseven.untis.core.ui.glass.LocalLiquidGlassConfig
import com.sapuseven.untis.core.ui.glass.layerBackdrop
import com.sapuseven.untis.core.ui.glass.rememberLayerBackdrop
import com.sapuseven.untis.core.ui.glass.ultraLiquidGlass
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.Close
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh

private const val BENCHMARK_DURATION_SEC = 11.5f

private data class LensMotionSample(
	val normX: Float,
	val normY: Float,
	val velX: Float,
	val velY: Float,
	val phaseLabel: String,
)

private fun sampleBenchmarkMotion(elapsedSec: Float, completed: Boolean): LensMotionSample {
	if (completed) {
		val t = elapsedSec - BENCHMARK_DURATION_SEC
		val nx = 0.5f + 0.30f * sin(t * 1.15f)
		val ny = 0.42f + 0.14f * sin(t * 2.30f)
		val vx = 0.34f * cos(t * 1.15f)
		val vy = 0.32f * cos(t * 2.30f)
		return LensMotionSample(nx, ny, vx, vy, "Complete • Free Orbit")
	}

	val p = (elapsedSec / BENCHMARK_DURATION_SEC).coerceIn(0f, 1f)
	return when {
		p < 0.34f -> {
			val u = p / 0.34f
			val angle = (u * 2f * PI).toFloat()
			val nx = 0.5f - 0.34f * cos(angle)
			val ny = 0.28f + 0.018f * sin(angle * 2f)
			val vx = 0.34f * 2.2f * sin(angle)
			val vy = 0.04f * cos(angle * 2f)
			LensMotionSample(nx, ny, vx, vy, "ultrauntis Header Sweep")
		}
		p < 0.44f -> {
			val u = (p - 0.34f) / 0.10f
			val smooth = u * u * (3f - 2f * u)
			val dSmooth = 6f * u * (1f - u)
			val nx = 0.16f + 0.68f * smooth
			val ny = 0.28f + (0.48f - 0.28f) * smooth
			val vx = 1.1f * dSmooth
			val vy = 0.9f * dSmooth
			LensMotionSample(nx, ny, vx, vy, "Elastic Transition")
		}
		p < 0.74f -> {
			val u = (p - 0.44f) / 0.30f
			val angle = (u * 2f * PI).toFloat()
			val nx = 0.5f + 0.34f * cos(angle)
			val ny = 0.48f - 0.022f * sin(angle * 2f)
			val vx = -0.34f * 2.4f * sin(angle)
			val vy = -0.05f * cos(angle * 2f)
			LensMotionSample(nx, ny, vx, vy, "Ultra Glass Refraction Pass")
		}
		else -> {
			val u = (p - 0.74f) / 0.26f
			val angle = (u * 3f * PI).toFloat()
			val nx = 0.5f + 0.35f * sin(angle)
			val ny = 0.38f + 0.11f * sin(angle * 2f)
			val vx = 0.35f * 2.6f * cos(angle)
			val vy = 0.22f * 2.2f * cos(angle * 2f)
			LensMotionSample(nx, ny, vx, vy, "120Hz Elastic Figure-8")
		}
	}
}

@Composable
internal fun UltraGlassBenchmarkOverlay(
	show: Boolean,
	onDismiss: () -> Unit,
) {
	val visibleState = remember { MutableTransitionState(false) }
	LaunchedEffect(show) {
		visibleState.targetState = show
	}
	val isVisible = show || visibleState.currentState || !visibleState.isIdle

	UltraFullScreenOverlay(
		show = isVisible,
		onDismissRequest = onDismiss,
	) {
		val isDark = LocalIsDarkTheme.current
		val performHaptic = rememberUltraHaptics()
		val density = LocalDensity.current

		var runSeed by remember { mutableIntStateOf(0) }
		var progress by remember { mutableFloatStateOf(0f) }
		var completed by remember { mutableStateOf(false) }
		var sample by remember { mutableStateOf(LensMotionSample(0.5f, 0.28f, 0f, 0f, "Starting…")) }
		var dynamicBlurDp by remember { mutableFloatStateOf(0f) }

		fun handleDismiss() {
			DeveloperStressCoordinator.stopStressTest()
			onDismiss()
		}

		BackHandler(enabled = show) {
			handleDismiss()
		}

		LaunchedEffect(show, runSeed) {
			if (!show) return@LaunchedEffect
			progress = 0f
			completed = false
			DeveloperStressCoordinator.startUltraGlassBenchmark()

			var startNanos = 0L
			var markedFinished = false
			while (true) {
				withFrameNanos { frameNanos ->
					if (startNanos == 0L) startNanos = frameNanos
					val elapsedSec = (frameNanos - startNanos) / 1_000_000_000f
					val p = (elapsedSec / BENCHMARK_DURATION_SEC).coerceIn(0f, 1f)
					progress = p
					if (p >= 1f && !markedFinished) {
						markedFinished = true
						completed = true
						DeveloperStressCoordinator.finishStressTest()
					} else if (!markedFinished) {
						DeveloperStressCoordinator.updateProgress(p)
					}

					sample = sampleBenchmarkMotion(elapsedSec, markedFinished)

					// Continuous 0..18dp Gaussian Dynamic Blur wave on the dedicated text block
					val wave = (0.5f - 0.5f * cos((elapsedSec * 2.1f).toDouble()).toFloat())
					dynamicBlurDp = 18f * wave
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
			enter = fadeIn(tween(240)) + scaleIn(
				initialScale = 0.96f,
				animationSpec = ultraSpring(dampingRatio = 0.84f, baseStiffness = 340f),
			),
			exit = fadeOut(tween(180)) + scaleOut(targetScale = 0.97f, animationSpec = tween(160)),
		) {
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

					// Backdrop Scene recorded at 1:1 resolution behind the floating unfrosted lens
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
								.padding(horizontal = 24.dp)
						) {
							// Row 1: ultrauntis wide logo header with crisp prism accent bar
							Column(
								horizontalAlignment = Alignment.CenterHorizontally,
								verticalArrangement = Arrangement.spacedBy(12.dp),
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
									height = 54.dp,
								)
								Box(
									modifier = Modifier
										.width(220.dp)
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

							Spacer(Modifier.height(56.dp))

							// Row 2: Ultra Glass optical display target
							Column(
								horizontalAlignment = Alignment.CenterHorizontally,
								verticalArrangement = Arrangement.spacedBy(10.dp),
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
											fontSize = 42.sp,
											fontWeight = FontWeight.Bold,
											letterSpacing = (-1.1).sp,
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
										.width(250.dp)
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

							Spacer(Modifier.height(64.dp))

							// Row 3: Dynamic Blur oscillating smoothly between sharp and blurred
							Column(
								horizontalAlignment = Alignment.CenterHorizontally,
								verticalArrangement = Arrangement.spacedBy(8.dp),
							) {
								val blurPx = with(density) { dynamicBlurDp.dp.toPx() }
								Text(
									text = "Dynamic Blur",
									style = TextStyle(
										fontSize = 36.sp,
										fontWeight = FontWeight.Bold,
										letterSpacing = (-0.8).sp,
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
										fontSize = 12.sp,
										fontFeatureSettings = "tnum",
									),
									color = UltraPalette.textSecondary(isDark),
								)
							}
						}
					}

					// Floating completely unfrosted, non-diffused elastic 3D Ultra Glass pill
					val lensW = 224.dp
					val lensH = 82.dp
					val lensWPx = with(density) { lensW.toPx() }
					val lensHPx = with(density) { lensH.toPx() }
					val safeLogoY = if (logoAnchorY.isFinite()) logoAnchorY else heightPx * 0.28f
					val safeGlassY = if (glassTextAnchorY.isFinite()) glassTextAnchorY else heightPx * 0.48f

					// Map sample.normY cleanly onto measured centers of the ultrauntis logo (0.28) and Ultra Glass (0.48)
					val blendT = ((sample.normY - 0.28f) / 0.20f).coerceIn(0f, 1f)
					val targetCenterY = safeLogoY + (safeGlassY - safeLogoY) * blendT
					val travelRangeX = (widthPx - lensWPx - with(density) { 32.dp.toPx() }).coerceAtLeast(1f)
					val targetCenterX = lensWPx / 2f + with(density) { 16.dp.toPx() } + travelRangeX * sample.normX.coerceIn(0f, 1f)

					val extPullX = tanh(sample.velX.toDouble()).toFloat() * 0.85f
					val extPullY = tanh(sample.velY.toDouble()).toFloat() * 0.85f
					val extPress = (kotlin.math.hypot(sample.velX.toDouble(), sample.velY.toDouble()).toFloat() * 0.45f).coerceIn(0f, 0.7f)

					Box(
						modifier = Modifier
							.offset {
								IntOffset(
									(targetCenterX - lensWPx / 2f).roundToInt(),
									(targetCenterY - lensHPx / 2f).roundToInt(),
								)
							}
							.size(lensW, lensH)
							.ultraLiquidGlass(
								backdrop = stageBackdrop,
								shape = RoundedCornerShape(41.dp),
								blurRadius = 0.dp,
								refractionHeight = 26.dp,
								refractionAmount = 44.dp,
								chromaticAberration = true,
								isOverlay = false,
								tintColor = Color.Transparent,
								enableShadow = true,
								reactive = true,
								reactiveStrength = 1.25f,
								externalPullX = extPullX,
								externalPullY = extPullY,
								externalPress = extPress,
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
								text = sample.phaseLabel,
								fontSize = 11.5.sp,
								color = UltraPalette.textSecondary(isDark),
							)
						}
					}

					// Bottom compact progress + replay controls
					val primaryColor = MiuixTheme.colorScheme.primary
					val barShape = SquircleShape(16.dp)
					Column(
						verticalArrangement = Arrangement.spacedBy(8.dp),
						modifier = Modifier
							.align(Alignment.BottomCenter)
							.navigationBarsPadding()
							.padding(horizontal = 16.dp, vertical = 14.dp)
							.fillMaxWidth()
							.clip(barShape)
							.background(UltraPalette.card(isDark).copy(alpha = 0.90f))
							.border(0.75.dp, UltraPalette.hairline(isDark), barShape)
							.padding(horizontal = 16.dp, vertical = 12.dp)
					) {
						Row(
							verticalAlignment = Alignment.CenterVertically,
							horizontalArrangement = Arrangement.SpaceBetween,
							modifier = Modifier.fillMaxWidth()
						) {
							Text(
								text = if (completed) "Benchmark complete • Slide lens with finger too" else sample.phaseLabel,
								fontSize = 12.5.sp,
								fontWeight = FontWeight.Medium,
								color = UltraPalette.textPrimary(isDark),
							)
							Text(
								text = if (completed) "Replay" else "${(progress * 100f).roundToInt()}%",
								fontSize = 12.sp,
								fontWeight = FontWeight.SemiBold,
								color = primaryColor,
								modifier = if (completed) {
									Modifier
										.clip(SquircleShape(8.dp))
										.background(primaryColor.copy(alpha = 0.14f))
										.clickable {
											performHaptic(UltraHaptic.Tap)
											runSeed++
										}
										.padding(horizontal = 10.dp, vertical = 5.dp)
								} else {
									Modifier
								}
							)
						}
						LinearProgressIndicator(
							progress = progress,
							modifier = Modifier
								.fillMaxWidth()
								.alpha(if (completed) 0.45f else 1f),
						)
					}
				}
			}
		}
	}
}
