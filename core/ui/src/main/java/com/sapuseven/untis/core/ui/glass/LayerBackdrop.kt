package com.sapuseven.untis.core.ui.glass

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.DefaultCameraDistance
import androidx.compose.ui.graphics.DefaultShadowColor
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.DrawTransform
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.unit.Density
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val DefaultOnDraw: ContentDrawScope.() -> Unit = { drawContent() }

@Composable
fun rememberLayerBackdrop(
	graphicsLayer: GraphicsLayer = rememberGraphicsLayer(),
	allowDescendantSampling: Boolean = false,
	onDraw: ContentDrawScope.() -> Unit = DefaultOnDraw,
): LayerBackdrop {
	return remember(graphicsLayer, allowDescendantSampling, onDraw) {
		LayerBackdrop(graphicsLayer, onDraw, allowDescendantSampling)
	}
}

@Stable
class LayerBackdrop internal constructor(
	val graphicsLayer: GraphicsLayer,
	internal val onDraw: ContentDrawScope.() -> Unit,
	internal val allowDescendantSampling: Boolean = false,
) : Backdrop {
	override val isCoordinatesDependent: Boolean = true

	internal var layerCoordinates: LayoutCoordinates? by mutableStateOf(null)
	internal var isRecording: Boolean = false

	private var inverseLayerScope: InverseLayerScope? = null

	override fun DrawScope.drawBackdrop(
		density: Density,
		coordinates: LayoutCoordinates?,
		layerBlock: (GraphicsLayerScope.() -> Unit)?,
	) {
		if (isRecording) return
		val targetCoords = coordinates ?: return
		val srcCoords = layerCoordinates ?: return
		if (!targetCoords.isAttached || !srcCoords.isAttached) return
		if (!allowDescendantSampling) {
			var parent: LayoutCoordinates? = targetCoords
			while (parent != null) {
				if (parent == srcCoords) return
				parent = parent.parentCoordinates
			}
		}
		if (graphicsLayer.size.width <= 0 || graphicsLayer.size.height <= 0) return

		val offset = try {
			srcCoords.localPositionOf(targetCoords)
		} catch (_: Exception) {
			targetCoords.positionInWindow() - srcCoords.positionInWindow()
		}
		if (!offset.x.isFinite() || !offset.y.isFinite()) return

		withTransform({
			if (layerBlock != null) {
				with(obtainInverseLayerScope()) { inverseTransform(density, layerBlock) }
			}
			translate(-offset.x, -offset.y)
		}) {
			drawLayer(graphicsLayer)
		}
	}

	private fun obtainInverseLayerScope(): InverseLayerScope {
		return inverseLayerScope?.apply { reset() }
			?: InverseLayerScope().also { inverseLayerScope = it }
	}
}

fun Modifier.layerBackdrop(backdrop: LayerBackdrop): Modifier =
	this then LayerBackdropElement(backdrop)

private class LayerBackdropElement(
	val backdrop: LayerBackdrop,
) : ModifierNodeElement<LayerBackdropNode>() {
	override fun create(): LayerBackdropNode = LayerBackdropNode(backdrop)

	override fun update(node: LayerBackdropNode) {
		if (node.backdrop != backdrop) {
			node.backdrop.layerCoordinates = null
			node.backdrop = backdrop
		}
		node.invalidateDraw()
	}

	override fun InspectorInfo.inspectableProperties() {
		name = "layerBackdrop"
		properties["backdrop"] = backdrop
	}

	override fun equals(other: Any?): Boolean {
		if (this === other) return true
		if (other !is LayerBackdropElement) return false
		return backdrop == other.backdrop
	}

	override fun hashCode(): Int = backdrop.hashCode()
}

private class LayerBackdropNode(
	var backdrop: LayerBackdrop,
) : DrawModifierNode, GlobalPositionAwareModifierNode, Modifier.Node() {
	override fun ContentDrawScope.draw() {
		if (size.width < 1f || size.height < 1f) {
			drawContent()
			return
		}
		backdrop.isRecording = true
		try {
			recordLayer(this@LayerBackdropNode, backdrop.graphicsLayer) {
				backdrop.onDraw(this@draw)
			}
		} finally {
			backdrop.isRecording = false
		}
		drawLayer(backdrop.graphicsLayer)
	}

	override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
		backdrop.layerCoordinates = if (coordinates.isAttached) coordinates else null
	}

	override fun onDetach() {
		backdrop.layerCoordinates = null
	}
}

internal class InverseLayerScope : GraphicsLayerScope {
	override var size: Size = Size.Unspecified
	override var density: Float = 1f
	override var fontScale: Float = 1f

	override var scaleX: Float = 1f
	override var scaleY: Float = 1f
	override var alpha: Float = 0f
	override var translationX: Float = 0f
	override var translationY: Float = 0f
	override var shadowElevation: Float = 0f
	override var ambientShadowColor: Color = DefaultShadowColor
	override var spotShadowColor: Color = DefaultShadowColor
	override var rotationX: Float = 0f
	override var rotationY: Float = 0f
	override var rotationZ: Float = 0f
	override var cameraDistance: Float = DefaultCameraDistance
	override var transformOrigin: TransformOrigin = TransformOrigin.Center
	override var shape: Shape = RectangleShape
	override var clip: Boolean = false
	override var renderEffect: RenderEffect? = null
	override var blendMode: BlendMode = BlendMode.SrcOver
	override var colorFilter: ColorFilter? = null
	override var compositingStrategy: CompositingStrategy = CompositingStrategy.Auto

	private var matrix: Matrix? = null

	fun DrawTransform.inverseTransform(
		density: Density,
		layerBlock: GraphicsLayerScope.() -> Unit,
	) {
		this@InverseLayerScope.size = size
		this@InverseLayerScope.density = density.density
		fontScale = density.fontScale
		layerBlock()
		inverseTransformAtTopLeft(
			rotationZ = rotationZ,
			scaleX = scaleX,
			scaleY = scaleY,
		)
	}

	fun reset() {
		size = Size.Unspecified
		density = 1f
		fontScale = 1f
		scaleX = 1f
		scaleY = 1f
		alpha = 1f
		translationX = 0f
		translationY = 0f
		shadowElevation = 0f
		ambientShadowColor = DefaultShadowColor
		spotShadowColor = DefaultShadowColor
		rotationX = 0f
		rotationY = 0f
		rotationZ = 0f
		cameraDistance = DefaultCameraDistance
		transformOrigin = TransformOrigin.Center
		shape = RectangleShape
		clip = false
		renderEffect = null
		blendMode = BlendMode.SrcOver
		colorFilter = null
		compositingStrategy = CompositingStrategy.Auto
		matrix = null
	}

	private fun DrawTransform.inverseTransformAtTopLeft(
		rotationZ: Float = 0f,
		scaleX: Float = 1f,
		scaleY: Float = 1f,
	) {
		if (rotationZ == 0f) {
			if (scaleX != 0f && scaleY != 0f) {
				scale(1f / scaleX, 1f / scaleY, Offset.Zero)
			}
			return
		}

		val m = matrix ?: Matrix().also { matrix = it }
		if (m.values.size < 16) return

		val rz = rotationZ * (PI / 180.0)
		val rsz = sin(rz).toFloat()
		val rcz = cos(rz).toFloat()

		val a00 = rcz * scaleX
		val a01 = rsz * scaleY
		val a10 = -rsz * scaleX
		val a11 = rcz * scaleY

		val det = a00 * a11 - a01 * a10
		if (det == 0f) return
		val invDet = 1f / det
		m[0, 0] = a11 * invDet
		m[0, 1] = -a01 * invDet
		m[1, 0] = -a10 * invDet
		m[1, 1] = a00 * invDet

		transform(m)
	}
}
