package com.sapuseven.untis.core.ui.glass

import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.branding.LocalIsOledTheme
import com.sapuseven.untis.core.ui.common.LocalAnimationSpeedScale
import com.sapuseven.untis.core.ui.common.ultraNoBounceSpring
import com.sapuseven.untis.core.ui.common.ultraSpring
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.tanh

internal fun computeGlassBackdropScale(
	effectiveBlurDp: Float,
	renderScale: Float = 1.0f,
): Float {
	val quality = if (renderScale.isFinite()) renderScale.coerceIn(0.35f, 1.0f) else 1.0f
	if (quality >= 0.99f || effectiveBlurDp <= 0.5f) return 1.0f
	val lowTierScale = when {
		effectiveBlurDp < 3.0f -> 0.72f
		effectiveBlurDp < 8.0f -> 0.50f
		effectiveBlurDp < 15.0f -> 0.35f
		effectiveBlurDp < 22.0f -> 0.25f
		else -> 0.20f
	}
	val t = ((quality - 0.35f) / 0.65f).coerceIn(0f, 1f)
	return (lowTierScale + (1.0f - lowTierScale) * t).coerceIn(0.20f, 1.0f)
}

internal fun computeFrostedBarBackdropScale(
	maxBlurDp: Float,
	renderScale: Float = 1.0f,
): Float {
	val quality = if (renderScale.isFinite()) renderScale.coerceIn(0.35f, 1.0f) else 1.0f
	if (quality >= 0.99f || maxBlurDp < 4.0f) return 1.0f
	val lowTierScale = when {
		maxBlurDp < 10.0f -> 0.50f
		maxBlurDp < 18.0f -> 0.35f
		else -> 0.25f
	}
	val t = ((quality - 0.35f) / 0.65f).coerceIn(0f, 1f)
	return (lowTierScale + (1.0f - lowTierScale) * t).coerceIn(0.25f, 1.0f)
}

internal fun computeConstantGlassBarBackdropScale(
	blurDp: Float,
	renderScale: Float = 1.0f,
): Float = computeFrostedBarBackdropScale(blurDp, renderScale)

/**
 * BitChord-inspired adaptive refresh rate for lower-end devices:
 * high-end tiers (`renderScale >= 0.80f`) update glass backdrops every display frame (`0L`),
 * while lower-end tiers halve the backdrop re-record rate (with a 12% vsync-jitter guard)
 * while foreground UI keeps running at full native refresh rate.
 */
internal fun computeGlassBackdropMinIntervalNs(
	renderScale: Float,
	displayRefreshRateHz: Float,
): Long {
	if (!renderScale.isFinite() || renderScale >= 0.80f) return 0L
	val refresh = if (displayRefreshRateHz.isFinite()) displayRefreshRateHz.coerceIn(60f, 240f) else 60f
	val halfHz = (refresh * 0.5f).coerceIn(24f, 90f)
	return ((1_000_000_000.0 / halfHz) * 0.88).toLong()
}

/**
 * Boosts glass blur smoothly on lower-end downscaled tiers (`renderScale < 0.80f`) so
 * lower-resolution, half-framerate backdrops look creamy and nearly indistinguishable from native.
 */
internal fun computeLowEndGlassBlurDp(
	configuredBlurDp: Float,
	renderScale: Float,
): Float {
	val base = if (configuredBlurDp.isFinite()) configuredBlurDp.coerceIn(0f, 28f) else 0f
	if (!renderScale.isFinite() || renderScale >= 0.80f) return base
	val lowFactor = ((0.80f - renderScale) / 0.45f).coerceIn(0f, 1f)
	val boost = 12f * lowFactor
	return (base + boost).coerceIn(10f, 28f)
}

@Immutable
data class LiquidGlassConfig(
	val enabled: Boolean = true,
	val blurDp: Float = 5f,
	val dynamicBlurEnabled: Boolean = true,
	val dynamicBlurDp: Float = 20f,
	val renderScale: Float = 1.0f,
	val displayRefreshRateHz: Float = 60f,
)

val LocalBackdrop = compositionLocalOf<Backdrop?> { null }
val LocalLiquidGlassConfig = compositionLocalOf { LiquidGlassConfig() }

enum class EdgeSpecular {
	None,
	Top,
	Bottom,
	End,
	All,
}

/**
 * Borderless full-resolution frosted 3D optical Liquid Glass surface:
 * user-controllable blur intensity + 3D Snell-ray bevel refraction + glossy specular glaze
 * + passive elastic touch/pull morphing.
 */
@Composable
fun Modifier.ultraLiquidGlass(
	backdrop: Backdrop? = LocalBackdrop.current,
	shape: Shape = RoundedCornerShape(22.dp),
	blurRadius: Dp = 14.dp,
	refractionHeight: Dp = 20.dp,
	refractionAmount: Dp = 32.dp,
	chromaticAberration: Boolean = true,
	isOverlay: Boolean = false,
	tintColor: Color? = null,
	enableShadow: Boolean = true,
	reactive: Boolean = true,
	reactiveStrength: Float = 1f,
	@Suppress("UNUSED_PARAMETER")
	allowTilt: Boolean = false,
	externalPullX: Float = 0f,
	externalPullY: Float = 0f,
	externalPress: Float = 0f,
	liquidPhase: Float = 0f,
	liquidWobble: Float = 0f,
	exportedBackdrop: LayerBackdrop? = null,
	fallbackColor: Color = Color.Unspecified,
): Modifier {
	val isDark = LocalIsDarkTheme.current
	val isOled = LocalIsOledTheme.current
	val glassConfig = LocalLiquidGlassConfig.current
	val density = LocalDensity.current
	val scope = rememberCoroutineScope()

	val configuredBlurDp = computeLowEndGlassBlurDp(
		configuredBlurDp = glassConfig.blurDp.coerceIn(0f, 28f),
		renderScale = glassConfig.renderScale,
	)
	val backdropMinIntervalNs = computeGlassBackdropMinIntervalNs(
		renderScale = glassConfig.renderScale,
		displayRefreshRateHz = glassConfig.displayRefreshRateHz,
	)
	val radiusScale = (blurRadius.value / 14f).coerceIn(0f, 2.5f)
	val scaledBlurDp = (configuredBlurDp * radiusScale).coerceIn(0f, 28f)
	val effectiveBlurDp = if (isOverlay && scaledBlurDp > 0f) {
		(scaledBlurDp + 4f).coerceIn(4f, 32f)
	} else {
		scaledBlurDp
	}
	val frostFactor = (effectiveBlurDp / 28f).coerceIn(0f, 1f)

	val baseTint = remember(isDark, isOled, isOverlay, tintColor) {
		tintColor ?: when {
			isDark && isOled && isOverlay -> Color(0xFF0E0E14)
			isDark && isOled -> Color(0xFF14141D)
			isDark && isOverlay -> Color(0xFF191922)
			isDark -> Color(0xFF20202C)
			isOverlay -> Color(0xFFFCFCFE)
			else -> Color(0xFFFDFDFF)
		}
	}
	val tintAlpha = remember(isDark, isOverlay, tintColor, frostFactor) {
		when {
			tintColor != null -> tintColor.alpha
			isOverlay && isDark -> 0.42f + 0.16f * frostFactor
			isOverlay -> 0.50f + 0.16f * frostFactor
			isDark -> 0.22f + 0.22f * frostFactor
			else -> 0.30f + 0.24f * frostFactor
		}
	}
	val shadow = remember(isDark, isOled, isOverlay, enableShadow) {
		if (!enableShadow) {
			null
		} else {
			Shadow(
				radius = if (isOverlay) 24.dp else 16.dp,
				offset = DpOffset(0.dp, if (isOverlay) 10.dp else 6.dp),
				color = Color.Black.copy(alpha = if (isDark && isOled) 0.55f else if (isDark) 0.36f else 0.13f),
			)
		}
	}

	if (glassConfig.enabled && backdrop != null && isRenderEffectSupported()) {
		var sizePx by remember { mutableStateOf(IntSize.Zero) }
		var pullX by remember { mutableFloatStateOf(0f) }
		var pullY by remember { mutableFloatStateOf(0f) }
		var pressAmount by remember { mutableFloatStateOf(0f) }
		val extPullXState = remember { mutableFloatStateOf(0f) }.apply { floatValue = externalPullX }
		val extPullYState = remember { mutableFloatStateOf(0f) }.apply { floatValue = externalPullY }
		val extPressState = remember { mutableFloatStateOf(0f) }.apply { floatValue = externalPress }
		val extLiquidPhaseState = remember { mutableFloatStateOf(0f) }.apply { floatValue = liquidPhase }
		val extLiquidWobbleState = remember { mutableFloatStateOf(0f) }.apply { floatValue = liquidWobble }
		var pressJob by remember { mutableStateOf<Job?>(null) }
		var releaseJob by remember { mutableStateOf<Job?>(null) }
		val strength = reactiveStrength.coerceIn(0f, 1.5f)
		val speedScale = LocalAnimationSpeedScale.current
		val ambientEdgeFill = remember(isDark, isOled) {
			when {
				isDark && isOled -> Color(0xFF0A0A10)
				isDark -> Color(0xFF14141A)
				else -> Color(0xFFF5F6FA)
			}
		}

		LaunchedEffect(reactive, glassConfig.enabled) {
			if (!reactive) {
				pressJob?.cancel()
				releaseJob?.cancel()
				pullX = 0f
				pullY = 0f
				pressAmount = 0f
			}
		}

		val pullTrackingModifier = if (reactive) {
			Modifier
				.onSizeChanged { sizePx = it }
				.pointerInput(reactive, glassConfig.enabled) {
					awaitEachGesture {
						val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
						releaseJob?.cancel()
						pressJob?.cancel()
						pullX = 0f
						pullY = 0f
						val downPos = down.position
						val w = sizePx.width.toFloat().coerceAtLeast(with(density) { 48.dp.toPx() })
						val h = sizePx.height.toFloat().coerceAtLeast(with(density) { 48.dp.toPx() })
						val resistanceX = (w * 0.28f).coerceIn(with(density) { 30.dp.toPx() }, with(density) { 92.dp.toPx() })
						val resistanceY = (h * 0.30f).coerceIn(with(density) { 26.dp.toPx() }, with(density) { 78.dp.toPx() })
						val pressSpec = ultraNoBounceSpring<Float>(baseStiffness = 460f, speedScale = speedScale)
						val startPress = pressAmount
						pressJob = scope.launch {
							animate(
								initialValue = startPress,
								targetValue = 1f,
								animationSpec = pressSpec,
							) { value, _ ->
								pressAmount = value
							}
						}
						try {
							while (true) {
								val event = awaitPointerEvent(PointerEventPass.Initial)
								val change = event.changes.firstOrNull { it.id == down.id }
									?: event.changes.firstOrNull()
									?: break
								if (!change.pressed) break
								val delta = change.position - downPos
								pullX = tanh((delta.x / resistanceX).toDouble()).toFloat()
								pullY = tanh((delta.y / resistanceY).toDouble()).toFloat()
							}
						} finally {
							pressJob?.cancel()
							val startPullX = pullX
							val startPullY = pullY
							val releaseStartPress = pressAmount
							val releaseSpec = ultraNoBounceSpring<Float>(baseStiffness = 380f, speedScale = speedScale)
							val pressReleaseSpec = ultraNoBounceSpring<Float>(baseStiffness = 380f, speedScale = speedScale)
							releaseJob = scope.launch {
								coroutineScope {
									launch {
										animate(startPullX, 0f, animationSpec = releaseSpec) { value, _ ->
											pullX = value
										}
									}
									launch {
										animate(startPullY, 0f, animationSpec = releaseSpec) { value, _ ->
											pullY = value
										}
									}
									launch {
										animate(releaseStartPress, 0f, animationSpec = pressReleaseSpec) { value, _ ->
											pressAmount = value
										}
									}
								}
							}
						}
					}
				}
		} else {
			Modifier
		}

		val elasticLayerBlock: (GraphicsLayerScope.() -> Unit)? = if (reactive) {
			{
				val px = (pullX + extPullXState.floatValue).coerceIn(-1.4f, 1.4f)
				val py = (pullY + extPullYState.floatValue).coerceIn(-1.4f, 1.4f)
				val pr = (pressAmount + extPressState.floatValue).coerceIn(0f, 1.2f)
				val absX = abs(px)
				val absY = abs(py)
				val maxExpandPx = with(density) { 11.dp.toPx() }
				val maxScaleDeltaX = if (size.width > 1f) (2f * maxExpandPx / size.width).coerceAtMost(0.105f) else 0.08f
				val maxScaleDeltaY = if (size.height > 1f) (2f * maxExpandPx / size.height).coerceAtMost(0.105f) else 0.08f
				val rawDeltaX = (0.022f * pr + 0.102f * absX - 0.048f * absY) * strength
				val rawDeltaY = (0.018f * pr + 0.102f * absY - 0.048f * absX) * strength
				transformOrigin = TransformOrigin.Center
				scaleX = (1f + rawDeltaX.coerceIn(-0.06f, maxScaleDeltaX)).coerceIn(0.92f, 1.105f)
				scaleY = (1f + rawDeltaY.coerceIn(-0.06f, maxScaleDeltaY)).coerceIn(0.92f, 1.105f)
				translationX = (px * with(density) { 4.5.dp.toPx() } * strength).coerceIn(-16f, 16f)
				translationY = (py * with(density) { 3.5.dp.toPx() } * strength).coerceIn(-12f, 12f)
				rotationX = 0f
				rotationY = 0f
			}
		} else {
			null
		}

		val scale = computeGlassBackdropScale(effectiveBlurDp, glassConfig.renderScale)
		val blurPx = with(density) { effectiveBlurDp.dp.toPx() } * scale
		val bevelPx = with(density) { refractionHeight.toPx() } * scale
		val thicknessPx = with(density) { refractionAmount.toPx() } * scale
		val shapeLambda = remember(shape) { { shape } }
		val onDrawBackdropLambda: DrawScope.(DrawScope.() -> Unit) -> Unit = remember(ambientEdgeFill) {
			{ drawBackdropContent ->
				drawRect(
					color = ambientEdgeFill,
					topLeft = Offset(-96f, -96f),
					size = Size(size.width + 192f, size.height + 192f),
				)
				drawBackdropContent()
			}
		}
		val effectsLambda: BackdropEffectScope.() -> Unit = remember(
			isDark,
			blurPx,
			bevelPx,
			thicknessPx,
			chromaticAberration,
			baseTint,
			tintAlpha,
			reactive,
			strength,
		) {
			{
				if (!isRuntimeShaderSupported()) {
					colorControls(
						brightness = if (isDark) 0.05f else 0.0f,
						contrast = 1.12f,
						saturation = 1.52f,
					)
				}
				if (blurPx > 0.5f) {
					blur(blurPx)
				}
				if (isRuntimeShaderSupported()) {
					val combinedPullX = (pullX + extPullXState.floatValue).coerceIn(-1.4f, 1.4f)
					val combinedPullY = (pullY + extPullYState.floatValue).coerceIn(-1.4f, 1.4f)
					val combinedPress = (pressAmount + extPressState.floatValue).coerceIn(0f, 1.2f)
					val touchMotion = (abs(pullX) + abs(pullY)).coerceIn(0f, 1f)
					val activeWobble = maxOf(
						extLiquidWobbleState.floatValue.coerceIn(0f, 1.5f),
						if (reactive) touchMotion * 0.16f * strength else 0f,
					)
					val activePhase = if (extLiquidWobbleState.floatValue > 0.001f) {
						extLiquidPhaseState.floatValue
					} else {
						(pullX * 2.2f + pullY * 1.7f)
					}
					liquidGlass3D(
						bevelDepth = bevelPx,
						thickness = thicknessPx,
						ior = 1.50f,
						dispersion = if (chromaticAberration && effectiveBlurDp < 22f) 0.048f else 0f,
						isDark = isDark,
						surfaceTint = baseTint,
						surfaceTintAlpha = tintAlpha,
						pullOffsetX = if (reactive) combinedPullX * strength * 0.85f else extPullXState.floatValue.coerceIn(-1.4f, 1.4f) * 0.85f,
						pullOffsetY = if (reactive) combinedPullY * strength * 0.85f else extPullYState.floatValue.coerceIn(-1.4f, 1.4f) * 0.85f,
						pressAmount = if (reactive) combinedPress * strength else extPressState.floatValue.coerceIn(0f, 1.2f),
						liquidPhase = activePhase,
						liquidWobble = activeWobble,
					)
				}
			}
		}
		val surfaceFallbackLambda: (DrawScope.() -> Unit)? = if (isRuntimeShaderSupported()) null else {
			remember(isDark, baseTint, tintAlpha) {
				{
					drawRect(color = baseTint.copy(alpha = tintAlpha), size = size)
					drawRect(
						brush = Brush.verticalGradient(
							colors = listOf(
								if (isDark) Color.White.copy(alpha = 0.16f) else Color.Black.copy(alpha = 0.055f),
								Color.Transparent,
							)
						),
						size = size,
					)
				}
			}
		}
		return this
			.then(pullTrackingModifier)
			.drawBackdrop(
				backdrop = backdrop,
				shape = shapeLambda,
				shapeKey = shape,
				backdropScale = scale,
				backdropMinIntervalNs = backdropMinIntervalNs,
				layerBlock = elasticLayerBlock,
				exportedBackdrop = exportedBackdrop,
				onDrawBackdrop = onDrawBackdropLambda,
				effects = effectsLambda,
				highlight = null,
				shadow = { shadow },
				onDrawSurface = surfaceFallbackLambda,
			)
	}

	val resolvedFallback = if (fallbackColor != Color.Unspecified) {
		fallbackColor
	} else {
		baseTint.copy(alpha = 0.96f)
	}
	return this
		.clip(shape)
		.background(resolvedFallback)
}

/**
 * Borderless edge-to-edge progressive frosted Liquid Glass bar.
 * For top headers ([EdgeSpecular.Bottom]): MOST blurry/frosted at the top, seamlessly clear (0px blur, 0 alpha) at the bottom.
 * For bottom bars ([EdgeSpecular.Top]): seamlessly clear at the top, MOST frosted at the bottom bezel.
 */
@Composable
fun Modifier.ultraFrostedBar(
	backdrop: Backdrop? = LocalBackdrop.current,
	shape: Shape = RectangleShape,
	blurRadius: Dp = 14.dp,
	darkAlpha: Float = 0.72f,
	lightAlpha: Float = 0.78f,
	edge: EdgeSpecular = EdgeSpecular.Bottom,
	@Suppress("UNUSED_PARAMETER") strokeWidth: Dp = 0.dp,
): Modifier {
	val isDark = LocalIsDarkTheme.current
	val isOled = LocalIsOledTheme.current
	val glassConfig = LocalLiquidGlassConfig.current
	val density = LocalDensity.current

	val baseTint = remember(isDark, isOled) {
		when {
			isDark && isOled -> Color(0xFF000000)
			isDark -> Color(0xFF16161C)
			else -> Color(0xFFFCFCFD)
		}
	}

	if (glassConfig.dynamicBlurEnabled && backdrop != null && isRenderEffectSupported()) {
		val rawDynamicDp = glassConfig.dynamicBlurDp.coerceIn(0f, 28f)
		val configuredDynamicDp = if (rawDynamicDp > 0.5f) {
			computeLowEndGlassBlurDp(rawDynamicDp, glassConfig.renderScale)
		} else {
			0f
		}
		val backdropMinIntervalNs = computeGlassBackdropMinIntervalNs(
			renderScale = glassConfig.renderScale,
			displayRefreshRateHz = glassConfig.displayRefreshRateHz,
		)
		val radiusScale = (blurRadius.value / 14f).coerceIn(0f, 2.5f)
		val maxBlurDp = (configuredDynamicDp * radiusScale).coerceIn(0f, 28f)
		val scale = computeFrostedBarBackdropScale(maxBlurDp, glassConfig.renderScale)
		val maxBlurPx = with(density) { maxBlurDp.dp.toPx() } * scale
		val frost = ((configuredDynamicDp * radiusScale) / 28f).coerceIn(0f, 1f)
		val frostedAtTop = edge != EdgeSpecular.Top

		val strongAlpha = (if (isDark) (0.58f + 0.24f * frost).coerceAtLeast(darkAlpha * 0.78f) else (0.68f + 0.20f * frost).coerceAtLeast(lightAlpha * 0.80f)).coerceIn(0f, 1f)

		val shapeLambda = remember(shape) { { shape } }
		val onDrawBackdropLambda: DrawScope.(DrawScope.() -> Unit) -> Unit = remember(baseTint) {
			{ drawBackdropContent ->
				drawRect(
					color = baseTint,
					topLeft = Offset(-96f, -96f),
					size = Size(size.width + 192f, size.height + 192f),
				)
				drawBackdropContent()
			}
		}
		val effectsLambda: BackdropEffectScope.() -> Unit = remember(maxBlurPx, frostedAtTop) {
			{
				if (maxBlurPx > 0.5f) {
					progressiveFrostedBlur(
						maxRadius = maxBlurPx,
						frostedAtTop = frostedAtTop,
					)
				}
			}
		}
		val surfaceTintStops = remember(frostedAtTop, baseTint, strongAlpha) {
			Array(13) { i ->
				val pos = i.toFloat() / 12f
				val raw = if (frostedAtTop) 1f - pos else pos
				val q = quinticStep((raw - 0.05f) / 0.95f)
				val a = if (q > 0f) strongAlpha * q.pow(1.45f) else 0f
				pos to baseTint.copy(alpha = a.coerceIn(0f, 1f))
			}
		}
		val onDrawSurfaceLambda: DrawScope.() -> Unit = remember(surfaceTintStops) {
			{
				drawRect(
					brush = Brush.verticalGradient(colorStops = surfaceTintStops),
					size = size,
				)
			}
		}

		return this.drawPlainBackdrop(
			backdrop = backdrop,
			shape = shapeLambda,
			shapeKey = shape,
			backdropScale = scale,
			backdropMinIntervalNs = backdropMinIntervalNs,
			onDrawBackdrop = onDrawBackdropLambda,
			effects = effectsLambda,
			onDrawSurface = onDrawSurfaceLambda,
		)
	}

	return this
		.clip(shape)
		.background(baseTint.copy(alpha = 0.96f))
}

/**
 * Constant-strength frosted background blur bar paired with a subtle surface scrim so sticky
 * headers (such as the timetable day-header row) stay crisp and readable at all times—even
 * during vertical scrolling or when Ultra Glass frosted blur is set to 0 dp.
 */
@Composable
fun Modifier.ultraConstantGlassBar(
	backdrop: Backdrop? = LocalBackdrop.current,
	shape: Shape = RectangleShape,
	blurRadius: Dp = 18.dp,
	darkScrimAlpha: Float = 0.62f,
	lightScrimAlpha: Float = 0.78f,
	scrimColor: Color? = null,
): Modifier {
	val isDark = LocalIsDarkTheme.current
	val isOled = LocalIsOledTheme.current
	val glassConfig = LocalLiquidGlassConfig.current
	val density = LocalDensity.current

	val baseScrim = remember(isDark, isOled, scrimColor) {
		scrimColor ?: when {
			isDark && isOled -> Color(0xFF000000)
			isDark -> Color(0xFF101015)
			else -> Color(0xFFFCFCFD)
		}
	}
	val scrimAlpha = if (isDark) darkScrimAlpha else lightScrimAlpha

	if (backdrop != null && isRenderEffectSupported()) {
		val scale = computeConstantGlassBarBackdropScale(blurRadius.value, glassConfig.renderScale)
		val backdropMinIntervalNs = computeGlassBackdropMinIntervalNs(
			renderScale = glassConfig.renderScale,
			displayRefreshRateHz = glassConfig.displayRefreshRateHz,
		)
		val blurPx = with(density) { blurRadius.toPx().coerceAtLeast(1f) } * scale
		val shapeLambda = remember(shape) { { shape } }
		val onDrawBackdropLambda: DrawScope.(DrawScope.() -> Unit) -> Unit = remember(baseScrim) {
			{ drawBackdropContent ->
				drawRect(
					color = baseScrim,
					topLeft = Offset(-64f, -64f),
					size = Size(size.width + 128f, size.height + 128f),
				)
				drawBackdropContent()
			}
		}
		val effectsLambda: BackdropEffectScope.() -> Unit = remember(isDark, blurPx) {
			{
				colorControls(
					brightness = if (isDark) -0.02f else 0.0f,
					contrast = 1.06f,
					saturation = 1.25f,
				)
				blur(blurPx)
			}
		}
		val resolvedScrim = baseScrim.copy(alpha = scrimAlpha.coerceIn(0f, 1f))
		val onDrawSurfaceLambda: DrawScope.() -> Unit = remember(resolvedScrim) {
			{
				drawRect(
					color = resolvedScrim,
					size = size,
				)
			}
		}
		return this.drawPlainBackdrop(
			backdrop = backdrop,
			shape = shapeLambda,
			shapeKey = shape,
			backdropScale = scale,
			backdropMinIntervalNs = backdropMinIntervalNs,
			onDrawBackdrop = onDrawBackdropLambda,
			effects = effectsLambda,
			onDrawSurface = onDrawSurfaceLambda,
		)
	}

	return this
		.clip(shape)
		.background(baseScrim.copy(alpha = 0.94f))
}
