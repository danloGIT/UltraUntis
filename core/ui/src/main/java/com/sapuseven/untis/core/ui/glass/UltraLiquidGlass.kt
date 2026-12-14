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
import com.sapuseven.untis.core.ui.common.ultraSpring
import com.sapuseven.untis.core.ui.coui.LocalCouiBackdrop
import com.sapuseven.untis.core.ui.coui.LocalCouiBlurEnabled
import io.github.suqi8.coui.kmp.blur.LayerBackdrop
import io.github.suqi8.coui.kmp.blur.MaterialBlurDefaults
import io.github.suqi8.coui.kmp.blur.ViewBlurDefaults
import io.github.suqi8.coui.kmp.blur.couiMaterialBlur
import io.github.suqi8.coui.kmp.blur.couiViewBlur
import io.github.suqi8.coui.kmp.blur.isRuntimeShaderSupported as isCouiRuntimeShaderSupported
import io.github.suqi8.coui.kmp.theme.COUITheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.tanh

@Immutable
data class LiquidGlassConfig(
	val enabled: Boolean = true,
	val blurDp: Float = 14f,
	val dynamicBlurEnabled: Boolean = true,
	val dynamicBlurDp: Float = 16f,
	val realRefractionEnabled: Boolean = false,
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
	shape: CornerBasedShape = RoundedCornerShape(22.dp),
	blurRadius: Dp = 14.dp,
	refractionHeight: Dp = 20.dp,
	refractionAmount: Dp = 32.dp,
	chromaticAberration: Boolean = true,
	isOverlay: Boolean = false,
	tintColor: Color? = null,
	enableShadow: Boolean = true,
	reactive: Boolean = true,
	reactiveStrength: Float = 1f,
	fallbackColor: Color = Color.Unspecified,
): Modifier {
	val isDark = LocalIsDarkTheme.current
	val isOled = LocalIsOledTheme.current
	val glassConfig = LocalLiquidGlassConfig.current
	val density = LocalDensity.current
	val scope = rememberCoroutineScope()

	val configuredBlurDp = glassConfig.blurDp.coerceIn(0f, 28f)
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
			isOverlay && isDark -> 0.54f + 0.18f * frostFactor
			isOverlay -> 0.62f + 0.18f * frostFactor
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
						val pressSpec = ultraSpring<Float>(dampingRatio = 0.66f, baseStiffness = 560f, speedScale = speedScale)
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
							val releaseSpec = ultraSpring<Float>(dampingRatio = 0.56f, baseStiffness = 390f, speedScale = speedScale)
							val pressReleaseSpec = ultraSpring<Float>(dampingRatio = 0.60f, baseStiffness = 430f, speedScale = speedScale)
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
				val px = pullX
				val py = pullY
				val pr = pressAmount
				val absX = abs(px)
				val absY = abs(py)
				val maxExpandPx = with(density) { 8.5.dp.toPx() }
				val maxScaleDeltaX = if (size.width > 1f) (2f * maxExpandPx / size.width).coerceAtMost(0.085f) else 0.06f
				val maxScaleDeltaY = if (size.height > 1f) (2f * maxExpandPx / size.height).coerceAtMost(0.085f) else 0.06f
				val rawDeltaX = (0.018f * pr + 0.082f * absX - 0.036f * absY) * strength
				val rawDeltaY = (0.014f * pr + 0.082f * absY - 0.036f * absX) * strength
				transformOrigin = TransformOrigin.Center
				scaleX = (1f + rawDeltaX.coerceIn(-0.048f, maxScaleDeltaX)).coerceIn(0.945f, 1.085f)
				scaleY = (1f + rawDeltaY.coerceIn(-0.048f, maxScaleDeltaY)).coerceIn(0.945f, 1.085f)
				translationX = 0f
				translationY = 0f
			}
		} else {
			null
		}

		val scale = if (effectiveBlurDp >= 6f) 0.5f else 1f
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
				colorControls(
					brightness = if (isDark) 0.05f else 0.0f,
					contrast = 1.12f,
					saturation = 1.52f,
				)
				if (blurPx > 0.5f) {
					blur(blurPx)
				}
				if (isRuntimeShaderSupported()) {
					liquidGlass3D(
						bevelDepth = bevelPx,
						thickness = thicknessPx,
						ior = 1.50f,
						dispersion = if (chromaticAberration) 0.048f else 0f,
						isDark = isDark,
						surfaceTint = baseTint,
						surfaceTintAlpha = tintAlpha,
						pullOffsetX = if (reactive) pullX * strength * 0.85f else 0f,
						pullOffsetY = if (reactive) pullY * strength * 0.85f else 0f,
						pressAmount = if (reactive) pressAmount * strength else 0f,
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
				layerBlock = elasticLayerBlock,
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
		val configuredDynamicDp = glassConfig.dynamicBlurDp.coerceIn(0f, 28f)
		val radiusScale = (blurRadius.value / 14f).coerceIn(0f, 2.5f)
		val maxBlurDp = (configuredDynamicDp * radiusScale).coerceIn(0f, 28f)
		val scale = if (maxBlurDp >= 14f) 0.5f else 1.0f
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
		val scale = 0.35f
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
			onDrawBackdrop = onDrawBackdropLambda,
			effects = effectsLambda,
			onDrawSurface = onDrawSurfaceLambda,
		)
	}

	return this
		.clip(shape)
		.background(baseScrim.copy(alpha = 0.94f))
}

/**
 * Skin-aware surface modifier that gates experimental AGSL 3D refraction ([ultraLiquidGlass]) behind
 * `LocalLiquidGlassConfig.current.realRefractionEnabled` and `isRuntimeShaderSupported()`, falling back
 * cleanly to COUI 17 material blur ([couiMaterialBlur] / [couiViewBlur]) or COUI card/surface fill.
 */
@Composable
fun Modifier.ultraSurface(
	backdrop: Backdrop? = LocalBackdrop.current,
	couiBackdrop: LayerBackdrop? = LocalCouiBackdrop.current,
	shape: CornerBasedShape = RoundedCornerShape(22.dp),
	blurRadius: Dp = 14.dp,
	refractionHeight: Dp = 20.dp,
	refractionAmount: Dp = 32.dp,
	chromaticAberration: Boolean = true,
	isOverlay: Boolean = false,
	tintColor: Color? = null,
	enableShadow: Boolean = true,
	reactive: Boolean = true,
	reactiveStrength: Float = 1f,
	fallbackColor: Color = Color.Unspecified,
	useCouiBlur: Boolean = isOverlay,
): Modifier {
	val glassConfig = LocalLiquidGlassConfig.current
	val isDark = LocalIsDarkTheme.current
	val couiBlurEnabled = LocalCouiBlurEnabled.current
	val couiColors = COUITheme.colorScheme

	if (glassConfig.enabled &&
		glassConfig.realRefractionEnabled &&
		backdrop != null &&
		isRuntimeShaderSupported()
	) {
		return this.ultraLiquidGlass(
			backdrop = backdrop,
			shape = shape,
			blurRadius = blurRadius,
			refractionHeight = refractionHeight,
			refractionAmount = refractionAmount,
			chromaticAberration = chromaticAberration,
			isOverlay = isOverlay,
			tintColor = tintColor,
			enableShadow = enableShadow,
			reactive = reactive,
			reactiveStrength = reactiveStrength,
			fallbackColor = fallbackColor,
		)
	}

	if (useCouiBlur &&
		couiBlurEnabled &&
		couiBackdrop != null &&
		isCouiRuntimeShaderSupported()
	) {
		val blurModifier = if (isOverlay) {
			Modifier.couiMaterialBlur(
				backdrop = couiBackdrop,
				style = MaterialBlurDefaults.popup(isDark),
				shape = shape,
			)
		} else {
			Modifier.couiViewBlur(
				backdrop = couiBackdrop,
				style = ViewBlurDefaults.frameworkBottomBar(isDark),
				shape = shape,
			)
		}
		return this
			.then(blurModifier)
			.then(
				if (tintColor != null) {
					Modifier.background(tintColor.copy(alpha = tintColor.alpha.coerceAtMost(0.45f)), shape)
				} else {
					Modifier
				}
			)
	}

	val resolvedSurfaceColor = when {
		tintColor != null -> tintColor
		fallbackColor != Color.Unspecified -> fallbackColor
		isOverlay -> couiColors.surface
		else -> couiColors.cardBackground
	}
	return this
		.clip(shape)
		.background(resolvedSurfaceColor)
}
