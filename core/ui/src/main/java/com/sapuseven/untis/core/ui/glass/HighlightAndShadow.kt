package com.sapuseven.untis.core.ui.glass

import android.graphics.BlurMaskFilter
import android.os.Build
import androidx.annotation.FloatRange
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.nativePaint
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.node.requireGraphicsContext
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastCoerceAtMost
import com.sapuseven.untis.core.ui.common.SquircleShape
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil

@Immutable
data class Highlight(
	val width: Dp = 0.75.dp,
	val blurRadius: Dp = width / 2f,
	@param:FloatRange(from = 0.0, to = 1.0) val alpha: Float = 1f,
	val style: HighlightStyle = HighlightStyle.Default,
) {
	companion object {
		@Stable
		val Default: Highlight = Highlight()

		@Stable
		val Ambient: Highlight = Highlight(style = HighlightStyle.Ambient)

		@Stable
		val Plain: Highlight = Highlight(style = HighlightStyle.Plain)
	}
}

@Immutable
interface HighlightStyle {
	val color: Color
	val blendMode: BlendMode

	fun DrawScope.createShader(
		shape: Shape,
		runtimeShaderCache: RuntimeShaderCache,
	): RuntimeShader?

	@Immutable
	data class Plain(
		override val color: Color = Color.White.copy(alpha = 0.38f),
		override val blendMode: BlendMode = BlendMode.Plus,
	) : HighlightStyle {
		override fun DrawScope.createShader(
			shape: Shape,
			runtimeShaderCache: RuntimeShaderCache,
		): RuntimeShader? = null
	}

	@Immutable
	data class Default(
		override val color: Color = Color.White.copy(alpha = 0.55f),
		override val blendMode: BlendMode = BlendMode.Plus,
		val angle: Float = 45f,
		@param:FloatRange(from = 0.0) val falloff: Float = 1f,
	) : HighlightStyle {
		override fun DrawScope.createShader(
			shape: Shape,
			runtimeShaderCache: RuntimeShaderCache,
		): RuntimeShader? {
			if (!isRuntimeShaderSupported()) return null
			if (!size.width.isFinite() || !size.height.isFinite() || size.width <= 1f || size.height <= 1f) return null
			val key = "Default:${color.value}:$angle:$falloff"
			return runCatching {
				runtimeShaderCache.obtainRuntimeShader(key, DefaultHighlightShaderString).apply {
					setFloatUniform("size", size.width, size.height)
					setFloatUniform("cornerRadii", getCornerRadii(shape))
					setColorUniform("color", color.copy(alpha = 1f))
					setFloatUniform("angle", angle * (PI / 180f).toFloat())
					setFloatUniform("falloff", falloff)
				}
			}.getOrNull()
		}
	}

	@Immutable
	data class Ambient(
		@param:FloatRange(from = 0.0, to = 1.0) val intensity: Float = 0.38f,
	) : HighlightStyle {
		override val color: Color = Color.White.copy(alpha = intensity)
		override val blendMode: BlendMode = DrawScope.DefaultBlendMode

		override fun DrawScope.createShader(
			shape: Shape,
			runtimeShaderCache: RuntimeShaderCache,
		): RuntimeShader? {
			if (!isRuntimeShaderSupported()) return null
			if (!size.width.isFinite() || !size.height.isFinite() || size.width <= 1f || size.height <= 1f) return null
			return runCatching {
				runtimeShaderCache.obtainRuntimeShader("Ambient", AmbientHighlightShaderString).apply {
					setFloatUniform("size", size.width, size.height)
					setFloatUniform("cornerRadii", getCornerRadii(shape))
					setFloatUniform("angle", 45f * (PI / 180f).toFloat())
					setFloatUniform("falloff", 1f)
				}
			}.getOrNull()
		}
	}

	companion object {
		@Stable
		val Default: Default = Default()

		@Stable
		val Ambient: Ambient = Ambient()

		@Stable
		val Plain: Plain = Plain()
	}
}

private fun DrawScope.getCornerRadii(shape: Shape): FloatArray {
	val maxRadius = size.minDimension / 2f
	if (shape is SquircleShape) {
		return shape.resolveCornerRadiiPx(size, layoutDirection, this)
	}
	val cornerShape = shape as? CornerBasedShape ?: return FloatArray(4) { maxRadius }
	val isLtr = layoutDirection == LayoutDirection.Ltr
	val topLeft = if (isLtr) cornerShape.topStart.toPx(size, this) else cornerShape.topEnd.toPx(size, this)
	val topRight = if (isLtr) cornerShape.topEnd.toPx(size, this) else cornerShape.topStart.toPx(size, this)
	val bottomRight = if (isLtr) cornerShape.bottomEnd.toPx(size, this) else cornerShape.bottomStart.toPx(size, this)
	val bottomLeft = if (isLtr) cornerShape.bottomStart.toPx(size, this) else cornerShape.bottomEnd.toPx(size, this)
	return floatArrayOf(
		topLeft.fastCoerceAtMost(maxRadius),
		topRight.fastCoerceAtMost(maxRadius),
		bottomRight.fastCoerceAtMost(maxRadius),
		bottomLeft.fastCoerceAtMost(maxRadius),
	)
}

internal class HighlightElement(
	val shapeProvider: ShapeProvider,
	val highlight: () -> Highlight?,
) : ModifierNodeElement<HighlightNode>() {
	override fun create(): HighlightNode = HighlightNode(shapeProvider, highlight)

	override fun update(node: HighlightNode) {
		node.shapeProvider = shapeProvider
		node.highlight = highlight
		node.invalidateDraw()
	}

	override fun InspectorInfo.inspectableProperties() {
		name = "highlight"
		properties["shapeProvider"] = shapeProvider
		properties["highlight"] = highlight
	}

	override fun equals(other: Any?): Boolean {
		if (this === other) return true
		if (other !is HighlightElement) return false
		return shapeProvider == other.shapeProvider && highlight == other.highlight
	}

	override fun hashCode(): Int {
		var result = shapeProvider.hashCode()
		result = 31 * result + highlight.hashCode()
		return result
	}
}

internal class HighlightNode(
	var shapeProvider: ShapeProvider,
	var highlight: () -> Highlight?,
) : DrawModifierNode, Modifier.Node() {
	override val shouldAutoInvalidate: Boolean = false

	private var highlightLayer: GraphicsLayer? = null
	private val paint = Paint().apply { style = PaintingStyle.Stroke }
	private var clipPath: Path? = null
	private val runtimeShaderCache = RuntimeShaderCacheImpl()

	override fun ContentDrawScope.draw() {
		val hl = highlight()
		if (hl == null || hl.width.value <= 0f || !size.width.isFinite() || !size.height.isFinite() || size.width < 1f || size.height < 1f) {
			drawContent()
			return
		}

		drawContent()

		val layer = highlightLayer ?: return
		val density: Density = this
		val safeSize = IntSize(
			(ceil(size.width).toInt() + 2).coerceAtLeast(1),
			(ceil(size.height).toInt() + 2).coerceAtLeast(1),
		)
		val outline = shapeProvider.shape.createOutline(size, layoutDirection, density)
		val path = if (outline is Outline.Rounded) {
			clipPath ?: Path().also { clipPath = it }
		} else {
			null
		}

		configurePaint(hl)

		layer.alpha = hl.alpha
		layer.blendMode = hl.style.blendMode
		layer.record(safeSize) {
			translate(1f, 1f) {
				val canvas = drawContext.canvas
				canvas.save()
				canvas.clipOutline(outline, path)
				canvas.drawOutline(outline, paint)
				canvas.restore()
			}
		}

		translate(-1f, -1f) {
			drawLayer(layer)
		}
	}

	override fun onAttach() {
		highlightLayer = requireGraphicsContext().createGraphicsLayer()
	}

	override fun onDetach() {
		highlightLayer?.let { requireGraphicsContext().releaseGraphicsLayer(it) }
		highlightLayer = null
		clipPath = null
		runtimeShaderCache.clear()
	}

	private fun DrawScope.configurePaint(highlight: Highlight) {
		paint.color = highlight.style.color
		paint.strokeWidth = ceil(highlight.width.toPx().fastCoerceAtMost(size.minDimension / 2f)) * 2f
		paint.blur(highlight.blurRadius.toPx())
		if (isRuntimeShaderSupported()) {
			val shader = with(highlight.style) {
				createShader(
					shape = shapeProvider.shape,
					runtimeShaderCache = runtimeShaderCache,
				)
			}
			paint.setRuntimeShader(shader)
		}
	}
}

@Immutable
data class Shadow(
	val radius: Dp = 20.dp,
	val offset: DpOffset = DpOffset(0.dp, radius / 4f),
	val color: Color = Color.Black.copy(alpha = 0.14f),
	@param:FloatRange(from = 0.0, to = 1.0) val alpha: Float = 1f,
	val blendMode: BlendMode = DrawScope.DefaultBlendMode,
) {
	companion object {
		@Stable
		val Default: Shadow = Shadow()
	}
}

internal class ShadowElement(
	val shapeProvider: ShapeProvider,
	val shadow: () -> Shadow?,
) : ModifierNodeElement<ShadowNode>() {
	override fun create(): ShadowNode = ShadowNode(shapeProvider, shadow)

	override fun update(node: ShadowNode) {
		node.shapeProvider = shapeProvider
		node.shadow = shadow
		node.invalidateDraw()
	}

	override fun InspectorInfo.inspectableProperties() {
		name = "shadow"
		properties["shapeProvider"] = shapeProvider
		properties["shadow"] = shadow
	}

	override fun equals(other: Any?): Boolean {
		if (this === other) return true
		if (other !is ShadowElement) return false
		return shapeProvider == other.shapeProvider && shadow == other.shadow
	}

	override fun hashCode(): Int {
		var result = shapeProvider.hashCode()
		result = 31 * result + shadow.hashCode()
		return result
	}
}

internal class ShadowNode(
	var shapeProvider: ShapeProvider,
	var shadow: () -> Shadow?,
) : DrawModifierNode, Modifier.Node() {
	override val shouldAutoInvalidate: Boolean = false

	private var shadowLayer: GraphicsLayer? = null
	private val paint = Paint()
	private var clipPath: Path? = null
	private var lastSize: Size = Size.Unspecified
	private var lastLayoutDirection: LayoutDirection? = null
	private var lastDensity: Float = Float.NaN
	private var lastShadow: Shadow? = null
	private var lastShapeProvider: ShapeProvider? = null
	private var cachedOutline: Outline? = null
	private var cachedPad: Float = 0f

	override fun ContentDrawScope.draw() {
		val s = shadow()
		if (s == null ||
			s.alpha <= 0.001f ||
			s.color.alpha <= 0.001f ||
			!size.width.isFinite() ||
			!size.height.isFinite() ||
			size.width < 2f ||
			size.height < 2f
		) {
			drawContent()
			return
		}

		val layer = shadowLayer
		if (layer != null) {
			val offsetX = s.offset.x.toPx()
			val offsetY = s.offset.y.toPx()
			val needsRecord = cachedOutline == null ||
				lastSize != size ||
				lastLayoutDirection != layoutDirection ||
				lastDensity != density ||
				lastShadow != s ||
				lastShapeProvider != shapeProvider

			if (needsRecord) {
				val densityObj: Density = this
				val radius = s.radius.toPx().coerceAtLeast(0f)
				val pad = ceil(radius * 2.5f).coerceAtLeast(1f)
				val shadowSize = IntSize(
					ceil(size.width + pad * 2f).toInt().coerceAtLeast(1),
					ceil(size.height + pad * 2f).toInt().coerceAtLeast(1),
				)
				val outline = shapeProvider.shape.createOutline(size, layoutDirection, densityObj)
				paint.color = s.color
				if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
					paint.blur(0f)
					layer.renderEffect = if (radius > 0.5f) {
						BlurEffect(null, radius, radius, TileMode.Decal)
					} else {
						null
					}
				} else {
					paint.blur(radius)
				}
				layer.alpha = s.alpha
				layer.blendMode = s.blendMode
				layer.record(shadowSize) {
					translate(pad, pad) {
						drawContext.canvas.drawOutline(outline, paint)
					}
				}
				lastSize = size
				lastLayoutDirection = layoutDirection
				lastDensity = density
				lastShadow = s
				lastShapeProvider = shapeProvider
				cachedOutline = outline
				cachedPad = pad
			}

			val outline = cachedOutline ?: return
			val pad = cachedPad
			val path = if (outline is Outline.Rounded) {
				clipPath ?: Path().also { clipPath = it }
			} else {
				null
			}

			// Clip out the component interior instead of recording with Offscreen + BlendMode.Clear,
			// which prevents HWUI from flashing a dark rectangular box during fade/scale transitions.
			val canvas = drawContext.canvas
			canvas.save()
			canvas.clipOutOutline(outline, path)
			translate(offsetX - pad, offsetY - pad) {
				drawLayer(layer)
			}
			canvas.restore()
		}

		drawContent()
	}

	override fun onAttach() {
		shadowLayer = requireGraphicsContext().createGraphicsLayer()
	}

	override fun onDetach() {
		shadowLayer?.let { requireGraphicsContext().releaseGraphicsLayer(it) }
		shadowLayer = null
		clipPath = null
		cachedOutline = null
		lastSize = Size.Unspecified
		lastLayoutDirection = null
		lastDensity = Float.NaN
		lastShadow = null
		lastShapeProvider = null
	}
}

internal fun Canvas.clipOutline(outline: Outline, path: Path?) {
	when (outline) {
		is Outline.Rectangle -> clipRect(outline.rect)
		is Outline.Rounded -> {
			path?.let {
				it.rewind()
				it.addRoundRect(outline.roundRect)
				clipPath(it)
			}
		}

		is Outline.Generic -> clipPath(outline.path)
	}
}

internal fun Canvas.clipOutOutline(outline: Outline, path: Path?) {
	when (outline) {
		is Outline.Rectangle -> clipRect(outline.rect, ClipOp.Difference)
		is Outline.Rounded -> {
			path?.let {
				it.rewind()
				it.addRoundRect(outline.roundRect)
				clipPath(it, ClipOp.Difference)
			}
		}

		is Outline.Generic -> clipPath(outline.path, ClipOp.Difference)
	}
}

internal fun Paint.blur(radius: Float) {
	nativePaint.maskFilter = if (radius > 0f) {
		BlurMaskFilter(radius, BlurMaskFilter.Blur.NORMAL)
	} else {
		null
	}
}

internal fun Paint.setRuntimeShader(runtimeShader: RuntimeShader?) {
	nativePaint.shader = runtimeShader?.asAndroidRuntimeShader()
}
