package com.sapuseven.untis.core.ui.glass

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

fun BackdropEffectScope.progressiveFrostedBlur(
	@FloatRange(from = 0.0) maxRadius: Float,
	maxTintAlpha: Float,
	frostedAtTop: Boolean,
	isDark: Boolean,
	surfaceTint: Color,
) {
	if (!isRuntimeShaderSupported()) return
	if (!size.isRenderable()) return

	val safeMaxR = if (maxRadius.isFinite()) maxRadius.coerceAtLeast(0f) else 0f
	if (safeMaxR > padding) {
		padding = safeMaxR
	}
	val layerW = (size.width + padding * 2f - 1f).coerceAtLeast(1f)
	val layerH = (size.height + padding * 2f - 1f).coerceAtLeast(1f)
	val direction = if (frostedAtTop) -1f else 1f

	runCatching {
		val blurH = obtainRuntimeShader("ProgressiveBlurH", ProgressiveBlurHShaderString).apply {
			setFloatUniform("size", size.width, size.height)
			setFloatUniform("offset", -padding, -padding)
			setFloatUniform("layerSize", layerW, layerH)
			setFloatUniform("maxRadius", safeMaxR)
			setFloatUniform("blurDirection", direction)
		}
		effect(RuntimeShaderEffect(blurH, "content"))

		val blurV = obtainRuntimeShader("ProgressiveBlurV", ProgressiveBlurVShaderString).apply {
			setFloatUniform("size", size.width, size.height)
			setFloatUniform("offset", -padding, -padding)
			setFloatUniform("layerSize", layerW, layerH)
			setFloatUniform("maxRadius", safeMaxR)
			setFloatUniform("blurDirection", direction)
			setFloatUniform("maxTintAlpha", maxTintAlpha.coerceIn(0f, 1f))
			setFloatUniform("isDark", if (isDark) 1f else 0f)
			setColorUniform("surfaceTint", surfaceTint.copy(alpha = 1f))
		}
		effect(RuntimeShaderEffect(blurV, "content"))
	}.onFailure {
		Log.e(TAG, "progressiveFrostedBlur shader failed", it)
		if (safeMaxR > 0.5f) {
			blur(safeMaxR)
		}
	}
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
