package com.sapuseven.untis.feature.timetable.weekview

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import com.sapuseven.untis.core.ui.common.SmallCircularProgressIndicator
import com.sapuseven.untis.core.ui.common.UltraHaptic
import com.sapuseven.untis.core.ui.common.rememberUltraHaptics
import com.sapuseven.untis.feature.timetable.R
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.LinearProgressIndicator
import top.yukonga.miuix.kmp.basic.ProgressIndicatorDefaults
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.Refresh
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Stable
interface WeekViewPullToRefreshState {
	val distanceFraction: Float
	val isAnimating: Boolean
	suspend fun animateToThreshold()
	suspend fun animateToHidden()
	suspend fun snapTo(targetValue: Float)
}

internal class WeekViewPullToRefreshStateImpl private constructor(
	private val anim: Animatable<Float, AnimationVector1D>
) : WeekViewPullToRefreshState {
	constructor() : this(Animatable(0f, Float.VectorConverter))

	override val distanceFraction
		get() = anim.value

	override val isAnimating: Boolean
		get() = anim.isRunning

	override suspend fun animateToThreshold() {
		// Intentionally no-op so WeekViewPullRefreshIndicator handles its own threshold animation smoothly.
	}

	override suspend fun animateToHidden() {
		anim.animateTo(0f)
	}

	override suspend fun snapTo(targetValue: Float) {
		anim.snapTo(targetValue)
	}

	companion object {
		val Saver = Saver<WeekViewPullToRefreshStateImpl, Float>(
			save = { it.anim.value },
			restore = { WeekViewPullToRefreshStateImpl(Animatable(it, Float.VectorConverter)) }
		)
	}
}

@Composable
fun rememberWeekViewPullToRefreshState(): WeekViewPullToRefreshState {
	return rememberSaveable(saver = WeekViewPullToRefreshStateImpl.Saver) {
		WeekViewPullToRefreshStateImpl()
	}
}

fun Modifier.weekViewPullToRefresh(
	isRefreshing: Boolean,
	state: WeekViewPullToRefreshState,
	enabled: Boolean = true,
	threshold: Dp = 80.dp,
	onRefresh: () -> Unit,
): Modifier = composed {
	val density = LocalDensity.current
	val thresholdPx = with(density) { threshold.toPx() }
	val scope = rememberCoroutineScope()
	val currentOnRefresh by rememberUpdatedState(onRefresh)
	val currentIsRefreshing by rememberUpdatedState(isRefreshing)
	val currentEnabled by rememberUpdatedState(enabled)
	val performHaptic = rememberUltraHaptics()
	val currentPerformHaptic by rememberUpdatedState(performHaptic)
	var verticalPull by remember { mutableFloatStateOf(0f) }
	var crossedThreshold by remember { mutableStateOf(false) }

	LaunchedEffect(isRefreshing) {
		if (!isRefreshing) {
			verticalPull = 0f
			crossedThreshold = false
			state.animateToHidden()
		}
	}

	val connection = remember(thresholdPx, state) {
		object : NestedScrollConnection {
			override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
				if (!currentEnabled || currentIsRefreshing) return Offset.Zero
				if (source == NestedScrollSource.UserInput && available.y < 0 && verticalPull > 0f) {
					val consumedY = available.y.coerceAtLeast(-verticalPull)
					verticalPull = (verticalPull + consumedY).coerceAtLeast(0f)
					val nowCrossed = verticalPull >= thresholdPx
					if (nowCrossed && !crossedThreshold) {
						crossedThreshold = true
						currentPerformHaptic(UltraHaptic.Tick)
					} else if (!nowCrossed) {
						crossedThreshold = false
					}
					scope.launch { state.snapTo((verticalPull / thresholdPx).coerceIn(0f, 1.5f)) }
					return Offset(0f, consumedY)
				}
				return Offset.Zero
			}

			override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
				if (!currentEnabled || currentIsRefreshing) return Offset.Zero
				if (source == NestedScrollSource.UserInput && available.y > 0) {
					verticalPull += available.y * 0.5f
					val nowCrossed = verticalPull >= thresholdPx
					if (nowCrossed && !crossedThreshold) {
						crossedThreshold = true
						currentPerformHaptic(UltraHaptic.Tick)
					} else if (!nowCrossed) {
						crossedThreshold = false
					}
					scope.launch { state.snapTo((verticalPull / thresholdPx).coerceIn(0f, 1.5f)) }
					return Offset(0f, available.y)
				}
				return Offset.Zero
			}

			override suspend fun onPreFling(available: Velocity): Velocity {
				if (verticalPull > 0f && !currentIsRefreshing) {
					val fraction = verticalPull / thresholdPx
					verticalPull = 0f
					crossedThreshold = false
					if (fraction >= 1f) {
						currentOnRefresh()
					} else {
						state.animateToHidden()
					}
				}
				return Velocity.Zero
			}
		}
	}

	this.nestedScroll(connection)
}

@Composable
fun WeekViewPullRefreshIndicator(
	refreshing: Boolean,
	state: WeekViewPullToRefreshState,
	collapsing: Boolean = true,
	backgroundColor: Color = MiuixTheme.colorScheme.primary,
	contentColor: Color = MiuixTheme.colorScheme.onPrimary,
	containerColor: Color = MiuixTheme.colorScheme.primaryContainer,
	collapsedHeight: Int = 4,
	triggerHeight: Int = 32,
	modifier: Modifier = Modifier
) {
	val pullDistance by animateDpAsState(
		targetValue = when {
			refreshing -> if (collapsing) collapsedHeight.dp else triggerHeight.dp
			else -> (state.distanceFraction * triggerHeight).dp
		}, label = "pullDistance"
	)
	val iconRotation by animateFloatAsState(
		targetValue = when {
			state.distanceFraction in 0f..1f -> (state.distanceFraction * 180f)
			state.distanceFraction > 1f -> (180f + (((state.distanceFraction - 1f) * .2f) * 180f))
			else -> 0f
		}, label = "iconRotation"
	)

	Box(
		modifier = modifier
			.height(pullDistance)
			.background(backgroundColor)
	) {
		Row(
			verticalAlignment = Alignment.CenterVertically,
			modifier = Modifier
				.align(Alignment.Center)
				.alpha(
					when {
						(refreshing && collapsing) -> 0f
						(refreshing) -> 1f
						else -> (state.distanceFraction - .2f).coerceIn(0f, 1f)
					}
				)
		) {
			val refreshLabel = stringResource(id = R.string.feature_timetable_pull_refresh)
			if (!refreshing || collapsing) {
				Icon(
					imageVector = MiuixIcons.Glass.Refresh,
					contentDescription = refreshLabel,
					tint = contentColor,
					modifier = Modifier
						.size(18.dp)
						.rotate(iconRotation)
				)
			} else {
				SmallCircularProgressIndicator(color = contentColor)
			}

			Text(
				text = refreshLabel,
				color = contentColor,
				fontWeight = FontWeight.Bold,
				modifier = Modifier.padding(start = 8.dp)
			)
		}

		if (refreshing && collapsing) {
			LinearProgressIndicator(
				modifier = Modifier.fillMaxSize(),
				colors = ProgressIndicatorDefaults.progressIndicatorColors(
					foregroundColor = backgroundColor,
					backgroundColor = containerColor
				)
			)
		}
	}
}

@Preview
@Composable
fun WeekViewPullRefreshIndicator_Refreshing_Preview() {
	val state = object : WeekViewPullToRefreshState {
		override val distanceFraction: Float get() = 1f
		override val isAnimating: Boolean get() = true
		override suspend fun animateToHidden() {}
		override suspend fun animateToThreshold() {}
		override suspend fun snapTo(targetValue: Float) {}
	}

	Box(
		modifier = Modifier
			.size(200.dp, 100.dp)
			.background(MiuixTheme.colorScheme.surface)
	) {
		WeekViewPullRefreshIndicator(
			refreshing = true, state = state, collapsing = false, modifier = Modifier.fillMaxWidth()
		)
	}
}

@Preview
@Composable
fun WeekViewPullRefreshIndicator_CollapsingRefreshing_Preview() {
	val state = object : WeekViewPullToRefreshState {
		override val distanceFraction: Float get() = 1f
		override val isAnimating: Boolean get() = true
		override suspend fun animateToHidden() {}
		override suspend fun animateToThreshold() {}
		override suspend fun snapTo(targetValue: Float) {}
	}

	Box(
		modifier = Modifier
			.size(200.dp, 100.dp)
			.background(Color.Gray)
	) {
		WeekViewPullRefreshIndicator(
			refreshing = true, state = state, collapsing = true, modifier = Modifier.fillMaxWidth()
		)
	}
}
