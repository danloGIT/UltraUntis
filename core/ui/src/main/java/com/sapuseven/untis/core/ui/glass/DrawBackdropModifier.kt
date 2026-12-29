package com.sapuseven.untis.core.ui.glass

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.neverEqualPolicy
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.ObserverModifierNode
import androidx.compose.ui.node.observeReads
import androidx.compose.ui.node.requireDensity
import androidx.compose.ui.node.requireGraphicsContext
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.toIntSize

@Immutable
internal class ShapeProvider(
	private val shapeKey: Any,
	val shapeBlock: () -> Shape,
) {
	constructor(shapeBlock: () -> Shape) : this(shapeBlock, shapeBlock)

	private var _shape: Shape? = null
	private var _outline: Outline? = null
	private var _size: Size = Size.Unspecified
	private var _layoutDirection: LayoutDirection? = null
	private var _density: Float? = null

	val innerShape: Shape
		get() = shapeBlock()

	val shape: Shape = object : Shape {
		override fun createOutline(
			size: Size,
			layoutDirection: LayoutDirection,
			density: Density,
		): Outline {
			val targetShape = shapeBlock()
			if (_shape != targetShape) {
				_shape = targetShape
				_outline = null
			}
			if (_outline == null || _size != size || _layoutDirection != layoutDirection || _density != density.density) {
				_size = size
				_layoutDirection = layoutDirection
				_density = density.density
				_outline = targetShape.createOutline(size, layoutDirection, density)
			}
			return _outline!!
		}
	}

	override fun equals(other: Any?): Boolean {
		if (this === other) return true
		if (other !is ShapeProvider) return false
		return shapeKey == other.shapeKey
	}

	override fun hashCode(): Int = shapeKey.hashCode()
}

internal fun DrawScope.recordLayer(
	node: DelegatableNode,
	layer: GraphicsLayer,
	size: IntSize = this.size.toIntSize(),
	block: DrawScope.() -> Unit,
) {
	val safeSize = IntSize(size.width.coerceAtLeast(1), size.height.coerceAtLeast(1))
	val density = node.requireDensity()
	layer.record(safeSize) {
		val prevDensity = drawContext.density
		drawContext.density = density
		try {
			this.block()
		} finally {
			drawContext.density = prevDensity
		}
	}
}

private val DefaultHighlight: () -> Highlight? = { Highlight.Default }
private val DefaultShadow: () -> Shadow? = { Shadow.Default }
private val DefaultOnDrawBackdrop: DrawScope.(DrawScope.() -> Unit) -> Unit = { it() }

fun Modifier.drawPlainBackdrop(
	backdrop: Backdrop,
	shape: () -> Shape,
	effects: BackdropEffectScope.() -> Unit,
	layerBlock: (GraphicsLayerScope.() -> Unit)? = null,
	exportedBackdrop: LayerBackdrop? = null,
	onDrawBehind: (DrawScope.() -> Unit)? = null,
	onDrawBackdrop: DrawScope.(drawBackdrop: DrawScope.() -> Unit) -> Unit = DefaultOnDrawBackdrop,
	onDrawSurface: (DrawScope.() -> Unit)? = null,
	onDrawFront: (DrawScope.() -> Unit)? = null,
	backdropScale: Float = 1f,
	backdropMinIntervalNs: Long = 0L,
	shapeKey: Any? = null,
): Modifier {
	val shapeProvider = ShapeProvider(shapeKey ?: shape, shape)
	return this
		.then(if (layerBlock != null) Modifier.graphicsLayer(layerBlock) else Modifier)
		.then(
			DrawBackdropElement(
				backdrop = backdrop,
				shapeProvider = shapeProvider,
				effects = effects,
				layerBlock = layerBlock,
				exportedBackdrop = exportedBackdrop,
				onDrawBehind = onDrawBehind,
				onDrawBackdrop = onDrawBackdrop,
				onDrawSurface = onDrawSurface,
				onDrawFront = onDrawFront,
				backdropScale = backdropScale.coerceIn(0.1f, 1f),
				backdropMinIntervalNs = backdropMinIntervalNs.coerceAtLeast(0L),
			)
		)
}

fun Modifier.drawBackdrop(
	backdrop: Backdrop,
	shape: () -> Shape,
	effects: BackdropEffectScope.() -> Unit,
	highlight: (() -> Highlight?)? = DefaultHighlight,
	shadow: (() -> Shadow?)? = DefaultShadow,
	layerBlock: (GraphicsLayerScope.() -> Unit)? = null,
	exportedBackdrop: LayerBackdrop? = null,
	onDrawBehind: (DrawScope.() -> Unit)? = null,
	onDrawBackdrop: DrawScope.(drawBackdrop: DrawScope.() -> Unit) -> Unit = DefaultOnDrawBackdrop,
	onDrawSurface: (DrawScope.() -> Unit)? = null,
	onDrawFront: (DrawScope.() -> Unit)? = null,
	backdropScale: Float = 1f,
	backdropMinIntervalNs: Long = 0L,
	shapeKey: Any? = null,
): Modifier {
	val shapeProvider = ShapeProvider(shapeKey ?: shape, shape)
	return this
		.then(if (layerBlock != null) Modifier.graphicsLayer(layerBlock) else Modifier)
		.then(
			if (shadow != null) ShadowElement(shapeProvider = shapeProvider, shadow = shadow)
			else Modifier
		)
		.then(
			if (highlight != null) HighlightElement(shapeProvider = shapeProvider, highlight = highlight)
			else Modifier
		)
		.then(
			DrawBackdropElement(
				backdrop = backdrop,
				shapeProvider = shapeProvider,
				effects = effects,
				layerBlock = layerBlock,
				exportedBackdrop = exportedBackdrop,
				onDrawBehind = onDrawBehind,
				onDrawBackdrop = onDrawBackdrop,
				onDrawSurface = onDrawSurface,
				onDrawFront = onDrawFront,
				backdropScale = backdropScale.coerceIn(0.1f, 1f),
				backdropMinIntervalNs = backdropMinIntervalNs.coerceAtLeast(0L),
			)
		)
}

private class DrawBackdropElement(
	val backdrop: Backdrop,
	val shapeProvider: ShapeProvider,
	val effects: BackdropEffectScope.() -> Unit,
	val layerBlock: (GraphicsLayerScope.() -> Unit)?,
	val exportedBackdrop: LayerBackdrop?,
	val onDrawBehind: (DrawScope.() -> Unit)?,
	val onDrawBackdrop: DrawScope.(drawBackdrop: DrawScope.() -> Unit) -> Unit,
	val onDrawSurface: (DrawScope.() -> Unit)?,
	val onDrawFront: (DrawScope.() -> Unit)?,
	val backdropScale: Float,
	val backdropMinIntervalNs: Long,
) : ModifierNodeElement<DrawBackdropNode>() {
	override fun create(): DrawBackdropNode = DrawBackdropNode(
		backdrop = backdrop,
		shapeProvider = shapeProvider,
		effects = effects,
		layerBlock = layerBlock,
		exportedBackdrop = exportedBackdrop,
		onDrawBehind = onDrawBehind,
		onDrawBackdrop = onDrawBackdrop,
		onDrawSurface = onDrawSurface,
		onDrawFront = onDrawFront,
		backdropScale = backdropScale,
		backdropMinIntervalNs = backdropMinIntervalNs,
	)

	override fun update(node: DrawBackdropNode) {
		val effectsChanged = node.backdrop != backdrop ||
			node.shapeProvider != shapeProvider ||
			node.effects != effects ||
			node.backdropScale != backdropScale
		val intervalChanged = node.backdropMinIntervalNs != backdropMinIntervalNs
		node.backdrop = backdrop
		node.shapeProvider = shapeProvider
		node.effects = effects
		node.layerBlock = layerBlock
		if (node.exportedBackdrop != exportedBackdrop) {
			node.exportedBackdrop?.layerCoordinates = null
			node.exportedBackdrop = exportedBackdrop
		}
		node.onDrawBehind = onDrawBehind
		node.onDrawBackdrop = onDrawBackdrop
		node.onDrawSurface = onDrawSurface
		node.onDrawFront = onDrawFront
		node.backdropScale = backdropScale
		node.backdropMinIntervalNs = backdropMinIntervalNs
		if (effectsChanged || intervalChanged) {
			node.invalidateDrawCache()
		}
	}

	override fun InspectorInfo.inspectableProperties() {
		name = "drawBackdrop"
		properties["backdrop"] = backdrop
		properties["shapeProvider"] = shapeProvider
		properties["backdropScale"] = backdropScale
		properties["backdropMinIntervalNs"] = backdropMinIntervalNs
	}

	override fun equals(other: Any?): Boolean {
		if (this === other) return true
		if (other !is DrawBackdropElement) return false
		return backdrop == other.backdrop &&
			shapeProvider == other.shapeProvider &&
			effects == other.effects &&
			layerBlock == other.layerBlock &&
			exportedBackdrop == other.exportedBackdrop &&
			onDrawBehind == other.onDrawBehind &&
			onDrawBackdrop == other.onDrawBackdrop &&
			onDrawSurface == other.onDrawSurface &&
			onDrawFront == other.onDrawFront &&
			backdropScale == other.backdropScale &&
			backdropMinIntervalNs == other.backdropMinIntervalNs
	}

	override fun hashCode(): Int {
		var result = backdrop.hashCode()
		result = 31 * result + shapeProvider.hashCode()
		result = 31 * result + effects.hashCode()
		result = 31 * result + (layerBlock?.hashCode() ?: 0)
		result = 31 * result + (exportedBackdrop?.hashCode() ?: 0)
		result = 31 * result + (onDrawBehind?.hashCode() ?: 0)
		result = 31 * result + onDrawBackdrop.hashCode()
		result = 31 * result + (onDrawSurface?.hashCode() ?: 0)
		result = 31 * result + (onDrawFront?.hashCode() ?: 0)
		result = 31 * result + backdropScale.hashCode()
		result = 31 * result + backdropMinIntervalNs.hashCode()
		return result
	}
}

private class DrawBackdropNode(
	var backdrop: Backdrop,
	var shapeProvider: ShapeProvider,
	var effects: BackdropEffectScope.() -> Unit,
	var layerBlock: (GraphicsLayerScope.() -> Unit)?,
	var exportedBackdrop: LayerBackdrop?,
	var onDrawBehind: (DrawScope.() -> Unit)?,
	var onDrawBackdrop: DrawScope.(drawBackdrop: DrawScope.() -> Unit) -> Unit,
	var onDrawSurface: (DrawScope.() -> Unit)?,
	var onDrawFront: (DrawScope.() -> Unit)?,
	var backdropScale: Float,
	var backdropMinIntervalNs: Long,
) : LayoutModifierNode, DrawModifierNode, GlobalPositionAwareModifierNode, ObserverModifierNode, Modifier.Node() {

	private val effectScope = object : BackdropEffectScopeImpl() {
		override val shape: Shape get() = shapeProvider.innerShape
	}

	private var graphicsLayer: GraphicsLayer? = null

	private val layoutLayerBlock: GraphicsLayerScope.() -> Unit = {
		clip = true
		shape = shapeProvider.shape
	}

	private var layoutCoordinates: LayoutCoordinates? by mutableStateOf(null, neverEqualPolicy())
	private var padding by mutableFloatStateOf(0f)
	private var lastBackdropRecordNs: Long = 0L
	private var lastRecordedSize: IntSize = IntSize.Zero
	private var lastRecordedPadding: Float = Float.NaN
	private var lastRecordedScale: Float = Float.NaN
	private var forceNextRecord: Boolean = true

	private val recordBackdropBlock: (DrawScope.() -> Unit) = {
		val canvas = drawContext.canvas
		val pad = padding
		val sc = backdropScale

		if (pad != 0f) canvas.translate(pad, pad)
		if (sc != 1f) canvas.scale(sc, sc)

		onDrawBackdrop {
			with(backdrop) {
				drawBackdrop(
					density = effectScope,
					coordinates = layoutCoordinates,
					layerBlock = layerBlock,
				)
			}
		}

		if (sc != 1f) canvas.scale(1f / sc, 1f / sc)
		if (pad != 0f) canvas.translate(-pad, -pad)
	}

	private val drawRecordedBackdrop: DrawScope.() -> Unit = {
		val layer = graphicsLayer
		if (layer != null) {
			val sc = backdropScale
			if (sc != 1f) {
				scale(1f / sc, pivot = Offset.Zero) {
					drawLayer(layer)
				}
			} else {
				drawLayer(layer)
			}
		}
	}

	private val drawBackdropLayer: DrawScope.() -> Unit = {
		val layer = graphicsLayer
		if (layer != null && size.width.isFinite() && size.height.isFinite() && size.width >= 1f && size.height >= 1f) {
			val pad = padding
			val sc = backdropScale
			val targetSize = IntSize(
				((size.width * sc).toInt() + pad.toInt() * 2).coerceAtLeast(1),
				((size.height * sc).toInt() + pad.toInt() * 2).coerceAtLeast(1),
			)
			val nowNs = if (backdropMinIntervalNs > 0L) System.nanoTime() else 0L
			val shouldRecord = forceNextRecord ||
				backdropMinIntervalNs <= 0L ||
				lastRecordedSize != targetSize ||
				lastRecordedPadding != pad ||
				lastRecordedScale != sc ||
				(nowNs - lastBackdropRecordNs) >= backdropMinIntervalNs
			if (shouldRecord) {
				recordLayer(
					this@DrawBackdropNode,
					layer,
					size = targetSize,
					block = recordBackdropBlock,
				)
				layer.topLeft = if (pad != 0f) IntOffset(-pad.toInt(), -pad.toInt()) else IntOffset.Zero
				lastBackdropRecordNs = nowNs
				lastRecordedSize = targetSize
				lastRecordedPadding = pad
				lastRecordedScale = sc
				forceNextRecord = false
			}
			drawRecordedBackdrop()
		}
	}

	override fun MeasureScope.measure(
		measurable: Measurable,
		constraints: Constraints,
	): MeasureResult {
		val placeable = measurable.measure(constraints)
		return layout(placeable.width, placeable.height) {
			placeable.placeWithLayer(IntOffset.Zero, layerBlock = layoutLayerBlock)
		}
	}

	override fun ContentDrawScope.draw() {
		if (!size.width.isFinite() || !size.height.isFinite() || size.width < 1f || size.height < 1f) {
			drawContent()
			return
		}
		if (effectScope.update(this, backdropScale)) {
			observeEffects()
		}

		onDrawBehind?.invoke(this)
		drawBackdropLayer()
		onDrawSurface?.invoke(this)
		exportedBackdrop?.let { exported ->
			exported.isRecording = true
			try {
				recordLayer(this@DrawBackdropNode, exported.graphicsLayer) {
					onDrawBehind?.invoke(this)
					drawRecordedBackdrop()
					onDrawSurface?.invoke(this)
					onDrawFront?.invoke(this)
				}
			} finally {
				exported.isRecording = false
			}
		}
		drawContent()
		onDrawFront?.invoke(this)
	}

	override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
		if (coordinates.isAttached) {
			layoutCoordinates = if (backdrop.isCoordinatesDependent) coordinates else null
			exportedBackdrop?.layerCoordinates = coordinates
		} else {
			layoutCoordinates = null
			exportedBackdrop?.layerCoordinates = null
		}
	}

	override fun onObservedReadsChanged() {
		invalidateDrawCache()
	}

	fun invalidateDrawCache() {
		forceNextRecord = true
		observeEffects()
	}

	private fun observeEffects() {
		observeReads { updateEffects() }
	}

	private fun updateEffects() {
		if (!isRenderEffectSupported()) return
		val w = effectScope.size.width
		val h = effectScope.size.height
		if (!w.isFinite() || !h.isFinite() || w <= 1f || h <= 1f) {
			graphicsLayer?.renderEffect = null
			padding = 0f
			return
		}
		effectScope.apply(effects)
		graphicsLayer?.renderEffect = effectScope.renderEffect
		padding = effectScope.padding
	}

	override fun onAttach() {
		forceNextRecord = true
		graphicsLayer = requireGraphicsContext().createGraphicsLayer()
		observeEffects()
	}

	override fun onDetach() {
		graphicsLayer?.let { requireGraphicsContext().releaseGraphicsLayer(it) }
		graphicsLayer = null
		effectScope.reset()
		layoutCoordinates = null
		exportedBackdrop?.layerCoordinates = null
		forceNextRecord = true
		lastBackdropRecordNs = 0L
		lastRecordedSize = IntSize.Zero
		lastRecordedPadding = Float.NaN
		lastRecordedScale = Float.NaN
	}
}
