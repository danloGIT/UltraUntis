package com.sapuseven.untis.core.ui.dev

import java.util.Locale
import kotlin.math.roundToInt

const val CURRENT_PERFORMANCE_BENCHMARK_VERSION = 3

enum class PerformanceTier(val id: String, val label: String) {
	ULTRA("ultra", "Ultra"),
	BALANCED("balanced", "Balanced"),
	PERFORMANCE("performance", "Performance"),
	LITE("lite", "Lite"),
}

data class PerformanceTuningRecommendation(
	val tier: PerformanceTier,
	val liquidGlassEnable: Boolean,
	val liquidGlassBlurDp: Float,
	val dynamicBlurEnable: Boolean,
	val dynamicBlurIntensityDp: Float,
	val liquidGlassRenderScale: Float,
	val lessonCancelledGlowEnable: Boolean,
	val enableSharedTransitions: Boolean,
	val fastAnimations: Boolean,
	val measuredAvgFps: Float,
	val measuredP95FrameMs: Float,
	val jankRatio: Float,
	val summary: String,
)

object PerformanceAutoTuner {
	fun tierFromId(id: String?): PerformanceTier? =
		PerformanceTier.entries.firstOrNull { it.id.equals(id, ignoreCase = true) }

	fun evaluate(
		avgFps: Float,
		p95FrameMs: Float,
		jankFrames: Int,
		totalFrames: Int,
		targetRefreshRateHz: Float = 60f,
	): PerformanceTuningRecommendation {
		if (totalFrames <= 0 || !avgFps.isFinite() || !p95FrameMs.isFinite() || avgFps <= 0f || p95FrameMs <= 0f) {
			return PerformanceTuningRecommendation(
				tier = PerformanceTier.BALANCED,
				liquidGlassEnable = true,
				liquidGlassBlurDp = 5f,
				dynamicBlurEnable = true,
				dynamicBlurIntensityDp = 14f,
				liquidGlassRenderScale = 0.65f,
				lessonCancelledGlowEnable = true,
				enableSharedTransitions = true,
				fastAnimations = false,
				measuredAvgFps = 0f,
				measuredP95FrameMs = 0f,
				jankRatio = 0f,
				summary = "Scale 65% • Glass 5dp • Dynamic Blur 14dp • Glow On • Transitions On",
			)
		}

		val safeTotal = totalFrames.coerceAtLeast(1)
		val safeJank = jankFrames.coerceIn(0, safeTotal)
		val jankRatio = (safeJank.toFloat() / safeTotal.toFloat()).coerceIn(0f, 1f)
		val refresh = if (targetRefreshRateHz.isFinite()) targetRefreshRateHz.coerceIn(60f, 240f) else 60f
		val targetFrameMs = 1000f / refresh
		val fpsRatio = (avgFps / refresh).coerceIn(0f, 1.25f)

		val tier = when {
			avgFps >= 54f && p95FrameMs <= 21f && jankRatio <= 0.08f -> PerformanceTier.ULTRA
			avgFps >= 44f && p95FrameMs <= 28f && jankRatio <= 0.22f -> PerformanceTier.BALANCED
			avgFps >= 32f && p95FrameMs <= 40f -> PerformanceTier.PERFORMANCE
			else -> PerformanceTier.LITE
		}

		val renderScale = when (tier) {
			PerformanceTier.ULTRA -> {
				val sustainedNative = if (refresh >= 90f) {
					(fpsRatio >= 0.88f || avgFps >= 110f) &&
						p95FrameMs <= maxOf(targetFrameMs * 1.65f, 12.5f) &&
						jankRatio <= 0.05f
				} else {
					avgFps >= 57f && p95FrameMs <= 18.5f && jankRatio <= 0.04f
				}
				when {
					sustainedNative -> 1.0f
					refresh >= 120f && avgFps < 80f -> 0.75f
					else -> 0.85f
				}
			}
			PerformanceTier.BALANCED -> 0.60f
			PerformanceTier.PERFORMANCE -> 0.42f
			PerformanceTier.LITE -> 0.35f
		}
		val scaleLabel = if (renderScale >= 0.99f) "Native 100%" else "Scale ${(renderScale * 100f).roundToInt()}%"
		val halfHz = (refresh * 0.5f).coerceIn(24f, 90f).roundToInt()

		val recommendation = when (tier) {
			PerformanceTier.ULTRA -> PerformanceTuningRecommendation(
				tier = PerformanceTier.ULTRA,
				liquidGlassEnable = true,
				liquidGlassBlurDp = 5f,
				dynamicBlurEnable = true,
				dynamicBlurIntensityDp = 20f,
				liquidGlassRenderScale = renderScale,
				lessonCancelledGlowEnable = true,
				enableSharedTransitions = true,
				fastAnimations = false,
				measuredAvgFps = avgFps,
				measuredP95FrameMs = p95FrameMs,
				jankRatio = jankRatio,
				summary = "$scaleLabel • Glass 5dp • Dynamic Blur 20dp • Glow On • Transitions On",
			)
			PerformanceTier.BALANCED -> PerformanceTuningRecommendation(
				tier = PerformanceTier.BALANCED,
				liquidGlassEnable = true,
				liquidGlassBlurDp = 12f,
				dynamicBlurEnable = true,
				dynamicBlurIntensityDp = 16f,
				liquidGlassRenderScale = renderScale,
				lessonCancelledGlowEnable = true,
				enableSharedTransitions = true,
				fastAnimations = false,
				measuredAvgFps = avgFps,
				measuredP95FrameMs = p95FrameMs,
				jankRatio = jankRatio,
				summary = "$scaleLabel • Half-Rate Glass (${halfHz}Hz) • Glass 12dp • Dynamic Blur 16dp • Glow On",
			)
			PerformanceTier.PERFORMANCE -> PerformanceTuningRecommendation(
				tier = PerformanceTier.PERFORMANCE,
				liquidGlassEnable = true,
				liquidGlassBlurDp = 16f,
				dynamicBlurEnable = true,
				dynamicBlurIntensityDp = 14f,
				liquidGlassRenderScale = renderScale,
				lessonCancelledGlowEnable = false,
				enableSharedTransitions = true,
				fastAnimations = false,
				measuredAvgFps = avgFps,
				measuredP95FrameMs = p95FrameMs,
				jankRatio = jankRatio,
				summary = "$scaleLabel • Half-Rate Glass (${halfHz}Hz) • Glass 16dp • Dynamic Blur 14dp • Glow Off",
			)
			PerformanceTier.LITE -> PerformanceTuningRecommendation(
				tier = PerformanceTier.LITE,
				liquidGlassEnable = true,
				liquidGlassBlurDp = 22f,
				dynamicBlurEnable = false,
				dynamicBlurIntensityDp = 0f,
				liquidGlassRenderScale = renderScale,
				lessonCancelledGlowEnable = false,
				enableSharedTransitions = false,
				fastAnimations = true,
				measuredAvgFps = avgFps,
				measuredP95FrameMs = p95FrameMs,
				jankRatio = jankRatio,
				summary = "$scaleLabel • Half-Rate Glass (${halfHz}Hz) • Glass 22dp • Dynamic Blur Off • Fast Animations On",
			)
		}

		return recommendation.copy(
			summary = String.format(
				Locale.US,
				"%s (%d FPS, p95 %.1fms): %s",
				tier.label,
				avgFps.roundToInt(),
				p95FrameMs,
				recommendation.summary,
			)
		)
	}
}
