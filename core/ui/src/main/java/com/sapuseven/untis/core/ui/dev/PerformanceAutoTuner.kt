package com.sapuseven.untis.core.ui.dev

import java.util.Locale
import kotlin.math.roundToInt

const val CURRENT_PERFORMANCE_BENCHMARK_VERSION = 1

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
				liquidGlassBlurDp = 10f,
				dynamicBlurEnable = true,
				dynamicBlurIntensityDp = 11f,
				lessonCancelledGlowEnable = true,
				enableSharedTransitions = true,
				fastAnimations = false,
				measuredAvgFps = 0f,
				measuredP95FrameMs = 0f,
				jankRatio = 0f,
				summary = "Glass 10dp • Dynamic Blur 11dp • Glow On • Transitions On",
			)
		}

		val safeTotal = totalFrames.coerceAtLeast(1)
		val safeJank = jankFrames.coerceIn(0, safeTotal)
		val jankRatio = (safeJank.toFloat() / safeTotal.toFloat()).coerceIn(0f, 1f)
		// Normalize thresholds softly for high-refresh panels while keeping deterministic 60Hz baseline
		val _refresh = if (targetRefreshRateHz.isFinite()) targetRefreshRateHz.coerceAtLeast(60f) else 60f

		val tier = when {
			avgFps >= 54f && p95FrameMs <= 21f && jankRatio <= 0.08f -> PerformanceTier.ULTRA
			avgFps >= 44f && p95FrameMs <= 28f && jankRatio <= 0.22f -> PerformanceTier.BALANCED
			avgFps >= 32f && p95FrameMs <= 40f -> PerformanceTier.PERFORMANCE
			else -> PerformanceTier.LITE
		}

		val recommendation = when (tier) {
			PerformanceTier.ULTRA -> PerformanceTuningRecommendation(
				tier = PerformanceTier.ULTRA,
				liquidGlassEnable = true,
				liquidGlassBlurDp = 14f,
				dynamicBlurEnable = true,
				dynamicBlurIntensityDp = 16f,
				lessonCancelledGlowEnable = true,
				enableSharedTransitions = true,
				fastAnimations = false,
				measuredAvgFps = avgFps,
				measuredP95FrameMs = p95FrameMs,
				jankRatio = jankRatio,
				summary = "Glass 14dp • Dynamic Blur 16dp • Glow On • Transitions On",
			)
			PerformanceTier.BALANCED -> PerformanceTuningRecommendation(
				tier = PerformanceTier.BALANCED,
				liquidGlassEnable = true,
				liquidGlassBlurDp = 10f,
				dynamicBlurEnable = true,
				dynamicBlurIntensityDp = 11f,
				lessonCancelledGlowEnable = true,
				enableSharedTransitions = true,
				fastAnimations = false,
				measuredAvgFps = avgFps,
				measuredP95FrameMs = p95FrameMs,
				jankRatio = jankRatio,
				summary = "Glass 10dp • Dynamic Blur 11dp • Glow On • Transitions On",
			)
			PerformanceTier.PERFORMANCE -> PerformanceTuningRecommendation(
				tier = PerformanceTier.PERFORMANCE,
				liquidGlassEnable = true,
				liquidGlassBlurDp = 0f,
				dynamicBlurEnable = true,
				dynamicBlurIntensityDp = 8f,
				lessonCancelledGlowEnable = false,
				enableSharedTransitions = true,
				fastAnimations = false,
				measuredAvgFps = avgFps,
				measuredP95FrameMs = p95FrameMs,
				jankRatio = jankRatio,
				summary = "Glass 0dp (Clear) • Dynamic Blur 8dp • Glow Off",
			)
			PerformanceTier.LITE -> PerformanceTuningRecommendation(
				tier = PerformanceTier.LITE,
				liquidGlassEnable = false,
				liquidGlassBlurDp = 0f,
				dynamicBlurEnable = false,
				dynamicBlurIntensityDp = 0f,
				lessonCancelledGlowEnable = false,
				enableSharedTransitions = false,
				fastAnimations = true,
				measuredAvgFps = avgFps,
				measuredP95FrameMs = p95FrameMs,
				jankRatio = jankRatio,
				summary = "Glass Off • Dynamic Blur Off • Fast Animations On",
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
