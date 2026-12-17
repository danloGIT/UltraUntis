package com.sapuseven.untis.ui

import android.content.Context
import android.os.Build
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.HorizontalPagerIndicator
import com.sapuseven.untis.core.ui.common.LocalAnimationSpeedScale
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.UltraProgressiveBlurContainer
import com.sapuseven.untis.core.ui.common.UltraSwitch
import com.sapuseven.untis.core.ui.common.ultraSmoothSpring
import com.sapuseven.untis.core.ui.dev.PerformanceAutoTuner
import com.sapuseven.untis.core.ui.dev.PerformanceTuningRecommendation
import com.sapuseven.untis.core.ui.glass.LiquidGlassConfig
import com.sapuseven.untis.core.ui.glass.LocalLiquidGlassConfig
import com.sapuseven.untis.core.ui.glass.layerBackdrop
import com.sapuseven.untis.core.ui.glass.rememberLayerBackdrop
import com.sapuseven.untis.core.ui.glass.ultraLiquidGlass
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private const val HIDDEN_SETTLE_DELAY_MS = 1200L
private const val HIDDEN_BENCHMARK_DURATION_SEC = 1.8f
private const val HIDDEN_BENCHMARK_STALL_CAP_MS = 4500L

/**
 * Runs a silent, non-interactive (~1.8s) GPU shader, blur & animation micro-benchmark right after
 * completing the Welcome flow or updating to this version, then auto-tunes visual settings
 * cleanly via [onCompleted].
 */
@Composable
fun HiddenPerformanceBenchmarkHost(
	shouldRun: Boolean,
	onCompleted: (PerformanceTuningRecommendation) -> Unit,
) {
	if (!shouldRun) return

	val context = LocalContext.current
	val isDark = LocalIsDarkTheme.current
	val speedScale = LocalAnimationSpeedScale.current
	val density = LocalDensity.current

	var armed by remember { mutableStateOf(false) }
	var finished by remember { mutableStateOf(false) }

	if (finished) return

	var phase by remember { mutableFloatStateOf(0f) }
	var pullX by remember { mutableFloatStateOf(0f) }
	var pullY by remember { mutableFloatStateOf(0f) }
	var dynamicBlurDp by remember { mutableFloatStateOf(0f) }
	var switchChecked by remember { mutableStateOf(false) }
	val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })

	LaunchedEffect(shouldRun) {
		if (!shouldRun || finished) return@LaunchedEffect
		delay(HIDDEN_SETTLE_DELAY_MS)
		armed = true

		// Toggle switch and pager smoothly during the measurement window
		for (i in 1..3) {
			delay(420L)
			switchChecked = i % 2 == 1
			if (pagerState.layoutInfo.pageSize > 0) {
				try {
					pagerState.animateScrollToPage(
						page = i % 3,
						animationSpec = ultraSmoothSpring(speedScale = speedScale),
					)
				} catch (e: kotlin.coroutines.cancellation.CancellationException) {
					throw e
				} catch (_: Throwable) {
				}
			}
		}
	}

	LaunchedEffect(armed) {
		if (!armed || finished) return@LaunchedEffect
		var startNanos = 0L
		var prevNanos = 0L
		val samples = ArrayList<Float>(360)
		val wallStartMs = System.currentTimeMillis()

		while (!finished) {
			val elapsedSec = withFrameNanos { frameNanos ->
				if (startNanos == 0L) {
					startNanos = frameNanos
					prevNanos = frameNanos
				}
				val frameMs = (frameNanos - prevNanos) / 1_000_000f
				prevNanos = frameNanos
				val elapsed = (frameNanos - startNanos) / 1_000_000_000f
				if (elapsed >= 0.20f && frameMs > 0.1f && frameMs < 250f) {
					samples.add(frameMs)
				}
				phase = elapsed * 2.5f
				pullX = 0.72f * sin(elapsed * 3.1f)
				pullY = 0.45f * cos(elapsed * 2.4f)
				dynamicBlurDp = 16f * (0.5f - 0.5f * cos(elapsed * 3.5f))
				elapsed
			}

			val timedOut = System.currentTimeMillis() - wallStartMs >= HIDDEN_BENCHMARK_STALL_CAP_MS
			if ((elapsedSec >= HIDDEN_BENCHMARK_DURATION_SEC && samples.size >= 16) || timedOut) {
				finished = true
				val effective = if (samples.isNotEmpty()) samples else listOf(16.6f)
				val sorted = effective.sorted()
				val avgMs = effective.average().toFloat().coerceAtLeast(0.1f)
				val avgFps = (1000f / avgMs).coerceIn(0f, 240f)
				val p95Ms = sorted[((sorted.size - 1) * 0.95f).roundToInt().coerceIn(0, sorted.lastIndex)]
				val refreshHz = runCatching {
					val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
						context.display.refreshRate
					} else {
						@Suppress("DEPRECATION")
						(context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager)?.defaultDisplay?.refreshRate
					}
					raw ?: 60f
				}.getOrDefault(60f).coerceIn(60f, 240f)
				val jankThresholdMs = maxOf(1000f / refreshHz * 1.35f, 10.5f)
				val jankFrames = effective.count { it > jankThresholdMs }

				val recommendation = PerformanceAutoTuner.evaluate(
					avgFps = avgFps,
					p95FrameMs = p95Ms,
					jankFrames = jankFrames,
					totalFrames = effective.size,
					targetRefreshRateHz = refreshHz,
				)
				onCompleted(recommendation)
				break
			}
		}
	}

	if (!armed) return

	val backdrop = rememberLayerBackdrop()
	val probeGlassConfig = remember {
		LiquidGlassConfig(
			enabled = true,
			blurDp = 5f,
			dynamicBlurEnabled = true,
			dynamicBlurDp = 20f,
			renderScale = 1.0f,
		)
	}

	// Non-zero alpha (0.01f) ensures HWUI executes real AGSL shaders + RenderEffect passes
	// while remaining invisible and zero-touch-intercepting.
	CompositionLocalProvider(LocalLiquidGlassConfig provides probeGlassConfig) {
		Box(
			modifier = Modifier
				.size(220.dp)
				.graphicsLayer { alpha = 0.01f }
		) {
			Box(
				modifier = Modifier
					.fillMaxSize()
					.layerBackdrop(backdrop)
					.background(
						Brush.linearGradient(
							listOf(
								MiuixTheme.colorScheme.primary.copy(alpha = 0.25f),
								Color(0xFFFF6D00).copy(alpha = 0.22f),
								Color(0xFF2F7CF6).copy(alpha = 0.25f),
							)
						)
					)
			) {
				UltraProgressiveBlurContainer(
					topBlurHeight = 14.dp,
					bottomBlurHeight = 14.dp,
					startBlurWidth = 14.dp,
					endBlurWidth = 14.dp,
					showTopBlur = true,
					showBottomBlur = true,
					showStartBlur = true,
					showEndBlur = true,
					modifier = Modifier
						.fillMaxSize()
						.padding(10.dp),
				) {
					Column(
						verticalArrangement = Arrangement.spacedBy(8.dp),
						modifier = Modifier.fillMaxSize(),
					) {
						val blurPx = with(density) { dynamicBlurDp.dp.toPx() }
						Text(
							text = "Ultra Glass",
							fontSize = 20.sp,
							fontWeight = FontWeight.Bold,
							color = UltraPalette.textPrimary(isDark),
							modifier = Modifier.graphicsLayer {
								if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurPx > 0.5f) {
									renderEffect = BlurEffect(blurPx, blurPx, TileMode.Decal)
								}
							}
						)
						Row(
							horizontalArrangement = Arrangement.spacedBy(8.dp),
							verticalAlignment = Alignment.CenterVertically,
							modifier = Modifier.fillMaxWidth()
						) {
							UltraSwitch(
								checked = switchChecked,
								onCheckedChange = null,
							)
							HorizontalPager(
								state = pagerState,
								userScrollEnabled = false,
								modifier = Modifier
									.width(42.dp)
									.height(14.dp)
							) { page ->
								Text(text = "$page", fontSize = 10.sp)
							}
							HorizontalPagerIndicator(
								pagerState = pagerState,
								activeColor = MiuixTheme.colorScheme.primary,
								inactiveColor = UltraPalette.textMuted(isDark),
								indicatorWidth = 6.dp,
							)
						}
					}
				}
			}

			val offsetXPx = with(density) { (48f + 36f * sin(phase)).dp.toPx() }.roundToInt()
			val offsetYPx = with(density) { (42f + 24f * cos(phase * 0.8f)).dp.toPx() }.roundToInt()
			Box(
				modifier = Modifier
					.offset { IntOffset(offsetXPx, offsetYPx) }
					.size(116.dp, 54.dp)
					.ultraLiquidGlass(
						backdrop = backdrop,
						shape = remember { RoundedCornerShape(27.dp) },
						blurRadius = 5.dp,
						refractionHeight = 20.dp,
						refractionAmount = 32.dp,
						chromaticAberration = true,
						tintColor = Color.Transparent,
						reactive = false,
						externalPullX = pullX,
						externalPullY = pullY,
						liquidPhase = phase,
						liquidWobble = 0.7f,
					)
			)
		}
	}
}
