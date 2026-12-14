package com.sapuseven.untis.core.ui.glass

import android.graphics.BlendMode as AndroidBlendMode
import android.graphics.LinearGradient
import android.graphics.RenderEffect as AndroidRenderEffect
import android.graphics.Shader
import android.os.Build
import android.util.Log
import androidx.annotation.FloatRange
import androidx.annotation.RequiresApi
import androidx.compose.foundation.shape.AbsoluteRoundedCornerShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ColorMatrixColorFilter
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asAndroidColorFilter
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.util.fastCoerceAtLeast
import kotlin.math.ceil
import kotlin.math.roundToInt

private const val TAG = "UltraGlass"

private fun Size.isRenderable(): Boolean =
	width.isFinite() && height.isFinite() && width > 1f && height > 1f

sealed interface BackdropEffectScope : Density, RuntimeShaderCache {
	val size: Size
	val layoutDirection: LayoutDirection
	val shape: Shape
	var padding: Float
	var renderEffect: RenderEffect?
}

internal abstract class BackdropEffectScopeImpl : BackdropEffectScope, RuntimeShaderCache {
	override var density: Float = 1f
	override var fontScale: Float = 1f
	override var size: Size = Size.Unspecified
	override var layoutDirection: LayoutDirection = LayoutDirection.Ltr
	override var padding: Float = 0f
	override var renderEffect: RenderEffect? = null
	internal var contentScale: Float = 1f

	private val runtimeShaderCache = RuntimeShaderCacheImpl()

	@RequiresApi(Build.VERSION_CODES.TIRAMISU)
	override fun obtainRuntimeShader(key: String, string: String): RuntimeShader {
		return runtimeShaderCache.obtainRuntimeShader(key, string)
	}

	fun update(scope: DrawScope, contentScale: Float = 1f): Boolean {
		val newDensity = scope.density
		val newFontScale = scope.fontScale
		val newSize = if (contentScale != 1f) scope.size * contentScale else scope.size
		val newLayoutDirection = scope.layoutDirection

		val changed = newDensity != density ||
			newFontScale != fontScale ||
			newSize != size ||
			newLayoutDirection != layoutDirection ||
			contentScale != this.contentScale

		if (changed) {
			density = newDensity
			fontScale = newFontScale
			size = newSize
			layoutDirection = newLayoutDirection
			this.contentScale = contentScale
		}
		return changed
	}

	fun apply(effects: BackdropEffectScope.() -> Unit) {
		padding = 0f
		renderEffect = null
		effects()
	}

	fun reset() {
		density = 1f
		fontScale = 1f
		size = Size.Unspecified
		layoutDirection = LayoutDirection.Ltr
		padding = 0f
		renderEffect = null
		contentScale = 1f
		runtimeShaderCache.clear()
	}
}

@RequiresApi(Build.VERSION_CODES.S)
internal fun RenderEffect?.chain(other: RenderEffect): RenderEffect {
	return if (this != null) {
		android.graphics.RenderEffect.createChainEffect(
			other.asAndroidRenderEffect(),
			this.asAndroidRenderEffect(),
		).asComposeRenderEffect()
	} else {
		other
	}
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal fun RuntimeShaderEffect(
	runtimeShader: RuntimeShader,
	uniformShaderName: String,
): RenderEffect {
	return android.graphics.RenderEffect.createRuntimeShaderEffect(
		runtimeShader.asAndroidRuntimeShader(),
		uniformShaderName,
	).asComposeRenderEffect()
}

@RequiresApi(Build.VERSION_CODES.S)
internal fun ColorFilterEffect(
	renderEffect: RenderEffect?,
	colorFilter: ColorFilter,
): RenderEffect {
	return if (renderEffect != null) {
		android.graphics.RenderEffect.createColorFilterEffect(
			colorFilter.asAndroidColorFilter(),
			renderEffect.asAndroidRenderEffect(),
		).asComposeRenderEffect()
	} else {
		android.graphics.RenderEffect.createColorFilterEffect(
			colorFilter.asAndroidColorFilter(),
		).asComposeRenderEffect()
	}
}

fun BackdropEffectScope.effect(effect: RenderEffect) {
	if (!isRenderEffectSupported()) return
	renderEffect = renderEffect.chain(effect)
}

fun BackdropEffectScope.blur(
	@FloatRange(from = 0.0) radius: Float,
	edgeTreatment: TileMode = TileMode.Clamp,
) {
	if (!isRenderEffectSupported()) return
	if (!radius.isFinite() || radius <= 0f) return

	if (edgeTreatment != TileMode.Clamp || renderEffect != null) {
		if (radius > padding) {
			padding = radius
		}
	}

	renderEffect = BlurEffect(
		renderEffect,
		radius,
		radius,
		edgeTreatment,
	)
}

fun BackdropEffectScope.colorFilter(colorFilter: ColorFilter) {
	if (!isRenderEffectSupported()) return
	renderEffect = ColorFilterEffect(renderEffect, colorFilter)
}

fun BackdropEffectScope.colorControls(
	brightness: Float = 0f,
	contrast: Float = 1f,
	saturation: Float = 1f,
) {
	if (brightness == 0f && contrast == 1f && saturation == 1f) return
	colorFilter(colorControlsColorFilter(brightness, contrast, saturation))
}

private val VibrantColorFilter = colorControlsColorFilter(saturation = 1.5f)

fun BackdropEffectScope.vibrancy() {
	colorFilter(VibrantColorFilter)
}

private fun colorControlsColorFilter(
	brightness: Float = 0f,
	contrast: Float = 1f,
	saturation: Float = 1f,
): ColorFilter {
	val invSat = 1f - saturation
	val r = 0.213f * invSat
	val g = 0.715f * invSat
	val b = 0.072f * invSat

	val c = contrast
	val t = (0.5f - c * 0.5f + brightness) * 255f
	val s = saturation

	val cr = c * r
	val cg = c * g
	val cb = c * b
	val cs = c * s

	val colorMatrix = ColorMatrix(
		floatArrayOf(
			cr + cs, cg, cb, 0f, t,
			cr, cg + cs, cb, 0f, t,
			cr, cg, cb + cs, 0f, t,
			0f, 0f, 0f, 1f, 0f,
		)
	)
	return ColorMatrixColorFilter(colorMatrix)
}

fun BackdropEffectScope.lens(
	@FloatRange(from = 0.0) refractionHeight: Float,
	@FloatRange(from = 0.0) refractionAmount: Float,
	depthEffect: Boolean = true,
	chromaticAberration: Boolean = true,
) {
	if (!isRuntimeShaderSupported()) return
	if (!size.isRenderable()) return
	if (!refractionHeight.isFinite() || !refractionAmount.isFinite() || refractionHeight <= 0f || refractionAmount <= 0f) return

	if (padding > 0f) {
		padding = (padding - refractionHeight).fastCoerceAtLeast(0f)
	}

	val cornerRadii = extractCornerRadii()
	runCatching {
		val shader = if (!chromaticAberration) {
			obtainRuntimeShader("Refraction", RoundedRectRefractionShaderString)
		} else {
			obtainRuntimeShader("RefractionWithDispersion", RoundedRectRefractionWithDispersionShaderString)
		}
		shader.apply {
			setFloatUniform("size", size.width, size.height)
			setFloatUniform("offset", -padding, -padding)
			setFloatUniform("cornerRadii", cornerRadii)
			setFloatUniform("refractionHeight", refractionHeight)
			setFloatUniform("refractionAmount", -refractionAmount)
			setFloatUniform("depthEffect", if (depthEffect) 1f else 0f)
			if (chromaticAberration) {
				setFloatUniform("chromaticAberration", 1f)
			}
		}
		effect(RuntimeShaderEffect(shader, "content"))
	}.onFailure {
		Log.e(TAG, "lens shader failed", it)
	}
}

fun BackdropEffectScope.liquidGlass3D(
	@FloatRange(from = 0.0) bevelDepth: Float,
	@FloatRange(from = 0.0) thickness: Float,
	ior: Float = 1.50f,
	dispersion: Float = 0.055f,
	isDark: Boolean,
	surfaceTint: Color,
	surfaceTintAlpha: Float,
	pullOffsetX: Float = 0f,
	pullOffsetY: Float = 0f,
	pressAmount: Float = 0f,
) {
	if (!isRuntimeShaderSupported()) return
	if (!size.isRenderable()) return
	if (!bevelDepth.isFinite() || !thickness.isFinite() || bevelDepth <= 0f || thickness <= 0f) return

	val neededPadding = thickness * 1.45f
	if (neededPadding > padding) {
		padding = neededPadding
	}
	val layerW = (size.width + padding * 2f - 1f).coerceAtLeast(1f)
	val layerH = (size.height + padding * 2f - 1f).coerceAtLeast(1f)

	val cornerRadii = extractCornerRadii()
	runCatching {
		val shader = obtainRuntimeShader("LiquidGlass3D", LiquidGlass3DShaderString)
		shader.apply {
			setFloatUniform("size", size.width, size.height)
			setFloatUniform("offset", -padding, -padding)
			setFloatUniform("layerSize", layerW, layerH)
			setFloatUniform("cornerRadii", cornerRadii)
			setFloatUniform("bevelDepth", bevelDepth)
			setFloatUniform("thickness", thickness)
			setFloatUniform("ior", ior)
			setFloatUniform("dispersion", dispersion)
			setFloatUniform("isDark", if (isDark) 1f else 0f)
			setFloatUniform("surfaceTintAlpha", surfaceTintAlpha.coerceIn(0f, 1f))
			setFloatUniform("pullOffset", pullOffsetX.coerceIn(-1.5f, 1.5f), pullOffsetY.coerceIn(-1.5f, 1.5f))
			setFloatUniform("pressAmount", pressAmount.coerceIn(0f, 1f))
			setColorUniform("surfaceTint", surfaceTint.copy(alpha = 1f))
		}
		effect(RuntimeShaderEffect(shader, "content"))
	}.onFailure {
		Log.e(TAG, "liquidGlass3D shader failed", it)
	}
}

internal fun quinticStep(u: Float): Float {
	val c = u.coerceIn(0f, 1f)
	return c * c * c * (c * (c * 6f - 15f) + 10f)
}

private fun alphaArgbColor(alpha: Float): Int =
	((alpha.coerceIn(0f, 1f) * 255f).roundToInt() shl 24) or 0x00FFFFFF

private fun buildVerticalAlphaGradient(
	y0: Float,
	y1: Float,
	frostedAtTop: Boolean,
	alphaAtRaw: (Float) -> Float,
): LinearGradient {
	val steps = 12
	val colors = IntArray(steps + 1)
	val positions = FloatArray(steps + 1)
	for (i in 0..steps) {
		val pos = i.toFloat() / steps.toFloat()
		val raw = if (frostedAtTop) 1f - pos else pos
		positions[i] = pos
		colors[i] = alphaArgbColor(alphaAtRaw(raw))
	}
	return LinearGradient(
		0f,
		y0,
		0f,
		y1,
		colors,
		positions,
		Shader.TileMode.CLAMP,
	)
}

private class MonotonicStopBuilder {
	private val entries = ArrayList<Pair<Float, Float>>(24)

	fun add(pos: Float, alpha: Float) {
		val clampedPos = pos.coerceIn(0f, 1f)
		val clampedAlpha = alpha.coerceIn(0f, 1f)
		val lastPos = entries.lastOrNull()?.first
		val safePos = if (lastPos == null) clampedPos else maxOf(clampedPos, lastPos)
		if (lastPos != null && kotlin.math.abs(safePos - lastPos) < 1e-5f) {
			entries[entries.lastIndex] = lastPos to clampedAlpha
		} else {
			entries.add(safePos to clampedAlpha)
		}
	}

	fun buildGradient(heightPx: Float): LinearGradient {
		if (entries.isEmpty()) {
			entries.add(0f to 1f)
			entries.add(1f to 1f)
		} else if (entries.size == 1) {
			entries.add(1f to entries[0].second)
		}
		val colors = IntArray(entries.size) { idx -> alphaArgbColor(entries[idx].second) }
		val positions = FloatArray(entries.size) { idx -> entries[idx].first }
		positions[0] = 0f
		positions[positions.lastIndex] = 1f
		return LinearGradient(
			0f,
			0f,
			0f,
			heightPx,
			colors,
			positions,
			Shader.TileMode.CLAMP,
		)
	}
}

fun BackdropEffectScope.progressiveFrostedBlur(
	@FloatRange(from = 0.0) maxRadius: Float,
	frostedAtTop: Boolean,
) {
	if (!isRenderEffectSupported()) return
	if (!size.isRenderable()) return

	val safeMaxR = if (maxRadius.isFinite()) maxRadius.coerceAtLeast(0f) else 0f
	if (safeMaxR <= 0.5f) return

	val pad = ceil(safeMaxR).coerceAtLeast(1f)
	if (pad > padding) {
		padding = pad
	}

	val y0 = padding
	val y1 = padding + size.height
	if (y1 <= y0 + 1f) return

	val r1 = (safeMaxR * 0.24f).coerceAtLeast(1.25f)
	val r2 = (safeMaxR * 0.56f).coerceAtLeast(2.25f)
	val r3 = safeMaxR.coerceAtLeast(3.25f)

	val grad1 = buildVerticalAlphaGradient(y0, y1, frostedAtTop) { raw -> quinticStep((raw - 0.05f) / 0.43f) }
	val grad2 = buildVerticalAlphaGradient(y0, y1, frostedAtTop) { raw -> quinticStep((raw - 0.18f) / 0.52f) }
	val grad3 = buildVerticalAlphaGradient(y0, y1, frostedAtTop) { raw -> quinticStep((raw - 0.40f) / 0.56f) }

	val blur1 = AndroidRenderEffect.createBlurEffect(r1, r1, Shader.TileMode.CLAMP)
	val blur2 = AndroidRenderEffect.createBlurEffect(r2, r2, Shader.TileMode.CLAMP)
	val blur3 = AndroidRenderEffect.createBlurEffect(r3, r3, Shader.TileMode.CLAMP)

	val band1 = AndroidRenderEffect.createBlendModeEffect(
		blur1,
		AndroidRenderEffect.createShaderEffect(grad1),
		AndroidBlendMode.DST_IN,
	)
	val band2 = AndroidRenderEffect.createBlendModeEffect(
		blur2,
		AndroidRenderEffect.createShaderEffect(grad2),
		AndroidBlendMode.DST_IN,
	)
	val band3 = AndroidRenderEffect.createBlendModeEffect(
		blur3,
		AndroidRenderEffect.createShaderEffect(grad3),
		AndroidBlendMode.DST_IN,
	)

	val prog12 = AndroidRenderEffect.createBlendModeEffect(band1, band2, AndroidBlendMode.SRC_OVER)
	val prog123 = AndroidRenderEffect.createBlendModeEffect(prog12, band3, AndroidBlendMode.SRC_OVER)
	effect(prog123.asComposeRenderEffect())
}

@RequiresApi(Build.VERSION_CODES.S)
internal fun createSubmenuEdgeBlurEffect(
	heightPx: Float,
	topBlurPx: Float,
	bottomBlurPx: Float,
	blurRadiusPx: Float,
): RenderEffect? {
	if (!heightPx.isFinite() || heightPx <= 4f) return null
	if (!blurRadiusPx.isFinite() || blurRadiusPx <= 0.5f) return null
	val safeTop = if (topBlurPx.isFinite()) topBlurPx.coerceAtLeast(0f) else 0f
	val safeBottom = if (bottomBlurPx.isFinite()) bottomBlurPx.coerceAtLeast(0f) else 0f
	if (safeTop <= 0.5f && safeBottom <= 0.5f) return null
	if (safeTop + safeBottom >= heightPx * 0.72f) return null

	val topFrac = (safeTop / heightPx).coerceIn(0f, 0.45f)
	val bottomStartFrac = (1f - (safeBottom / heightPx)).coerceIn(0.55f, 1f)

	val centerBuilder = MonotonicStopBuilder()
	if (safeTop > 0.5f && topFrac > 0.001f) {
		for (i in 0..4) {
			val u = i / 4f
			centerBuilder.add(u * topFrac, quinticStep(u))
		}
	} else {
		centerBuilder.add(0f, 1f)
	}
	if (bottomStartFrac > topFrac + 0.002f) {
		centerBuilder.add(bottomStartFrac, 1f)
	}
	if (safeBottom > 0.5f && bottomStartFrac < 0.999f) {
		val span = 1f - bottomStartFrac
		for (i in 1..4) {
			val u = i / 4f
			centerBuilder.add(bottomStartFrac + u * span, 1f - quinticStep(u))
		}
	} else {
		centerBuilder.add(1f, 1f)
	}

	val edgeBuilder = MonotonicStopBuilder()
	if (safeTop > 0.5f && topFrac > 0.001f) {
		val peak = topFrac * 0.42f
		edgeBuilder.add(0f, 0f)
		edgeBuilder.add(peak * 0.5f, 0.85f * quinticStep(0.5f))
		edgeBuilder.add(peak, 0.85f)
		edgeBuilder.add(peak + (topFrac - peak) * 0.5f, 0.85f * (1f - quinticStep(0.5f)))
		edgeBuilder.add(topFrac, 0f)
	} else {
		edgeBuilder.add(0f, 0f)
	}
	if (bottomStartFrac > topFrac + 0.002f) {
		edgeBuilder.add(bottomStartFrac, 0f)
	}
	if (safeBottom > 0.5f && bottomStartFrac < 0.999f) {
		val span = 1f - bottomStartFrac
		val peak = 1f - span * 0.42f
		edgeBuilder.add(bottomStartFrac + (peak - bottomStartFrac) * 0.5f, 0.85f * quinticStep(0.5f))
		edgeBuilder.add(peak, 0.85f)
		edgeBuilder.add(peak + (1f - peak) * 0.5f, 0.85f * (1f - quinticStep(0.5f)))
		edgeBuilder.add(1f, 0f)
	} else {
		edgeBuilder.add(1f, 0f)
	}

	val sharp = AndroidRenderEffect.createOffsetEffect(0f, 0f)
	val blurred = AndroidRenderEffect.createBlurEffect(
		blurRadiusPx,
		blurRadiusPx,
		Shader.TileMode.CLAMP,
	)
	val sharpMasked = AndroidRenderEffect.createBlendModeEffect(
		sharp,
		AndroidRenderEffect.createShaderEffect(centerBuilder.buildGradient(heightPx)),
		AndroidBlendMode.DST_IN,
	)
	val blurMasked = AndroidRenderEffect.createBlendModeEffect(
		blurred,
		AndroidRenderEffect.createShaderEffect(edgeBuilder.buildGradient(heightPx)),
		AndroidBlendMode.DST_IN,
	)
	return AndroidRenderEffect.createBlendModeEffect(
		blurMasked,
		sharpMasked,
		AndroidBlendMode.SRC_OVER,
	).asComposeRenderEffect()
}

private fun sanitizeRadius(radius: Float, maxRadius: Float): Float =
	if (radius.isFinite()) radius.coerceIn(0f, maxRadius) else 0f

private fun BackdropEffectScope.extractCornerRadii(): FloatArray {
	val scale = (this as? BackdropEffectScopeImpl)?.contentScale ?: 1f
	val unscaledSize = if (scale != 1f && scale > 0f) {
		Size(size.width / scale, size.height / scale)
	} else {
		size
	}
	val maxRadius = (size.minDimension / 2f).let { if (it.isFinite() && it >= 0f) it else 0f }
	return when (val s = shape) {
		is AbsoluteRoundedCornerShape -> {
			val topLeft = s.topStart.toPx(unscaledSize, this) * scale
			val topRight = s.topEnd.toPx(unscaledSize, this) * scale
			val bottomRight = s.bottomEnd.toPx(unscaledSize, this) * scale
			val bottomLeft = s.bottomStart.toPx(unscaledSize, this) * scale
			floatArrayOf(
				sanitizeRadius(topLeft, maxRadius),
				sanitizeRadius(topRight, maxRadius),
				sanitizeRadius(bottomRight, maxRadius),
				sanitizeRadius(bottomLeft, maxRadius),
			)
		}

		is CornerBasedShape -> {
			val isLtr = layoutDirection == LayoutDirection.Ltr
			val topLeft = (if (isLtr) s.topStart.toPx(unscaledSize, this) else s.topEnd.toPx(unscaledSize, this)) * scale
			val topRight = (if (isLtr) s.topEnd.toPx(unscaledSize, this) else s.topStart.toPx(unscaledSize, this)) * scale
			val bottomRight = (if (isLtr) s.bottomEnd.toPx(unscaledSize, this) else s.bottomStart.toPx(unscaledSize, this)) * scale
			val bottomLeft = (if (isLtr) s.bottomStart.toPx(unscaledSize, this) else s.bottomEnd.toPx(unscaledSize, this)) * scale
			floatArrayOf(
				sanitizeRadius(topLeft, maxRadius),
				sanitizeRadius(topRight, maxRadius),
				sanitizeRadius(bottomRight, maxRadius),
				sanitizeRadius(bottomLeft, maxRadius),
			)
		}

		else -> FloatArray(4) { 0f }
	}
}
