package com.sapuseven.untis.core.ui.glass

import android.os.Build
import androidx.annotation.ChecksSdkIntAtLeast
import androidx.annotation.RequiresApi
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.Density

interface Backdrop {
	val isCoordinatesDependent: Boolean

	fun DrawScope.drawBackdrop(
		density: Density,
		coordinates: LayoutCoordinates?,
		layerBlock: (GraphicsLayerScope.() -> Unit)? = null,
	)
}

@ChecksSdkIntAtLeast(Build.VERSION_CODES.S)
fun isRenderEffectSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

@ChecksSdkIntAtLeast(Build.VERSION_CODES.TIRAMISU)
fun isRuntimeShaderSupported(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

interface RuntimeShader {
	fun setFloatUniform(name: String, value: Float)
	fun setFloatUniform(name: String, value1: Float, value2: Float)
	fun setFloatUniform(name: String, value1: Float, value2: Float, value3: Float)
	fun setFloatUniform(name: String, value1: Float, value2: Float, value3: Float, value4: Float)
	fun setFloatUniform(name: String, values: FloatArray)
	fun setIntUniform(name: String, value: Int)
	fun setIntUniform(name: String, value1: Int, value2: Int)
	fun setIntUniform(name: String, value1: Int, value2: Int, value3: Int)
	fun setIntUniform(name: String, value1: Int, value2: Int, value3: Int, value4: Int)
	fun setIntUniform(name: String, values: IntArray)
	fun setColorUniform(name: String, color: Color)
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
fun RuntimeShader(shaderString: String): RuntimeShader {
	val shader = android.graphics.RuntimeShader(shaderString)
	return AndroidRuntimeShader(shader)
}

fun RuntimeShader.asComposeShader(): Shader = asAndroidRuntimeShader()

fun RuntimeShader.asAndroidRuntimeShader(): android.graphics.RuntimeShader =
	(this as AndroidRuntimeShader).shader

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
internal class AndroidRuntimeShader(
	val shader: android.graphics.RuntimeShader,
) : RuntimeShader {
	override fun setFloatUniform(name: String, value: Float) = shader.setFloatUniform(name, value)

	override fun setFloatUniform(name: String, value1: Float, value2: Float) =
		shader.setFloatUniform(name, value1, value2)

	override fun setFloatUniform(name: String, value1: Float, value2: Float, value3: Float) =
		shader.setFloatUniform(name, value1, value2, value3)

	override fun setFloatUniform(
		name: String,
		value1: Float,
		value2: Float,
		value3: Float,
		value4: Float,
	) = shader.setFloatUniform(name, value1, value2, value3, value4)

	override fun setFloatUniform(name: String, values: FloatArray) = shader.setFloatUniform(name, values)

	override fun setIntUniform(name: String, value: Int) = shader.setIntUniform(name, value)

	override fun setIntUniform(name: String, value1: Int, value2: Int) =
		shader.setIntUniform(name, value1, value2)

	override fun setIntUniform(name: String, value1: Int, value2: Int, value3: Int) =
		shader.setIntUniform(name, value1, value2, value3)

	override fun setIntUniform(
		name: String,
		value1: Int,
		value2: Int,
		value3: Int,
		value4: Int,
	) = shader.setIntUniform(name, value1, value2, value3, value4)

	override fun setIntUniform(name: String, values: IntArray) = shader.setIntUniform(name, values)

	override fun setColorUniform(name: String, color: Color) = shader.setColorUniform(name, color.toArgb())
}

sealed interface RuntimeShaderCache {
	fun obtainRuntimeShader(key: String, string: String): RuntimeShader
}

internal class RuntimeShaderCacheImpl : RuntimeShaderCache {
	private val runtimeShaders = mutableMapOf<String, RuntimeShader>()

	@RequiresApi(Build.VERSION_CODES.TIRAMISU)
	override fun obtainRuntimeShader(key: String, string: String): RuntimeShader {
		return runtimeShaders.getOrPut(key) { RuntimeShader(string) }
	}

	fun clear() {
		runtimeShaders.clear()
	}
}
