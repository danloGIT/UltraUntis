package com.sapuseven.untis.feature.settings

import android.os.Build
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Transition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.LocalAnimationSpeedScale
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraFluidEasing
import com.sapuseven.untis.core.ui.common.UltraGlassIconButton
import com.sapuseven.untis.core.ui.common.UltraGlassScaffold
import com.sapuseven.untis.core.ui.common.UltraGlassTopAppBar
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.ultraDuration
import com.sapuseven.untis.core.ui.functional.None
import com.sapuseven.untis.feature.settings.navigation.SettingsTransitionState
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.Back
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.roundToInt

@Composable
fun SettingsExpandBlurContainer(
	routeKey: String,
	navController: NavController,
	entryId: String,
	transition: Transition<EnterExitState>,
	transitionState: SettingsTransitionState,
	modifier: Modifier = Modifier,
	content: @Composable () -> Unit,
) {
	val isDark = LocalIsDarkTheme.current
	val speedScale = LocalAnimationSpeedScale.current
	val isDirectFromHome = remember(routeKey) {
		transitionState.activeRouteKey == routeKey && transitionState.originBounds != null
	}
	val matchedBounds = remember(routeKey) {
		if (transitionState.activeRouteKey == routeKey) transitionState.originBounds else null
	}
	val matchedCornerDp = remember(routeKey) {
		if (transitionState.activeRouteKey == routeKey) transitionState.originCornerRadius else 14.dp
	}
	val matchedPreview = remember(routeKey) {
		if (transitionState.activeRouteKey == routeKey) transitionState.originPreview else null
	}
	val progress = remember { Animatable(0f) }

	val isPopping = transition.targetState == EnterExitState.PostExit &&
		navController.currentBackStackEntry?.id != entryId &&
		navController.previousBackStackEntry?.id != entryId

	LaunchedEffect(isPopping) {
		if (!isPopping) {
			if (isDirectFromHome) {
				transitionState.isTransitioning = true
			}
			progress.animateTo(
				targetValue = 1f,
				animationSpec = tween(
					durationMillis = ultraDuration(420, speedScale),
					easing = UltraFluidEasing,
				),
			) {
				if (isDirectFromHome) {
					transitionState.expandProgress = value
				}
			}
			if (isDirectFromHome) {
				transitionState.expandProgress = 1f
			}
		} else {
			if (isDirectFromHome) {
				transitionState.isTransitioning = true
			}
			progress.animateTo(
				targetValue = 0f,
				animationSpec = tween(
					durationMillis = ultraDuration(380, speedScale),
					easing = FastOutSlowInEasing,
				),
			) {
				if (isDirectFromHome) {
					transitionState.expandProgress = value
				}
			}
			if (isDirectFromHome) {
				transitionState.finishClose()
			}
		}
	}

	DisposableEffect(Unit) {
		onDispose {
			if (isDirectFromHome && transitionState.activeRouteKey == routeKey && transition.targetState == EnterExitState.PostExit) {
				transitionState.finishClose()
			}
		}
	}

	val density = LocalDensity.current
	var rootOffset by remember { mutableStateOf(Offset.Zero) }
	BoxWithConstraints(
		modifier = modifier
			.fillMaxSize()
			.onGloballyPositioned { rootOffset = it.positionInRoot() }
	) {
		val fullWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
		val fullHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
		val fallbackWidth = fullWidthPx * 0.88f
		val fallbackHeight = with(density) { 64.dp.toPx() }
		val startLeft = matchedBounds?.let { it.left - rootOffset.x } ?: ((fullWidthPx - fallbackWidth) * 0.5f)
		val startTop = matchedBounds?.let { it.top - rootOffset.y } ?: (fullHeightPx * 0.42f - fallbackHeight * 0.5f)
		val startWidth = matchedBounds?.width?.takeIf { it > 0f } ?: fallbackWidth
		val startHeight = matchedBounds?.height?.takeIf { it > 0f } ?: fallbackHeight

		val p = progress.value.coerceIn(0f, 1f)
		val curLeft = startLeft * (1f - p)
		val curTop = startTop * (1f - p)
		val curWidth = startWidth + (fullWidthPx - startWidth) * p
		val curHeight = startHeight + (fullHeightPx - startHeight) * p
		val cornerDp = matchedCornerDp * (1f - p)
		val expandShape = SquircleShape(cornerDp)
		val surfaceColor = lerp(UltraPalette.card(isDark), UltraPalette.canvas(isDark), p)
		val sourceAlpha = (1f - (p / 0.40f)).coerceIn(0f, 1f)
		val contentAlpha = ((p - 0.45f) / 0.40f).coerceIn(0f, 1f)

		Box(
			modifier = Modifier
				.offset { IntOffset(curLeft.roundToInt(), curTop.roundToInt()) }
				.size(
					width = with(density) { curWidth.toDp() },
					height = with(density) { curHeight.toDp() },
				)
				.then(if (p < 0.999f) Modifier.clip(expandShape) else Modifier)
				.background(surfaceColor)
		) {
			if (matchedPreview != null && sourceAlpha > 0.005f) {
				Box(
					contentAlignment = Alignment.Center,
					modifier = Modifier
						.fillMaxSize()
						.graphicsLayer { alpha = sourceAlpha }
				) {
					Box(
						modifier = Modifier.requiredSize(
							width = with(density) { startWidth.toDp() },
							height = with(density) { startHeight.toDp() },
						)
					) {
						matchedPreview()
					}
				}
			}

			Box(
				modifier = Modifier
					.fillMaxSize()
					.graphicsLayer {
						alpha = contentAlpha
						val blurDp = 8f * (1f - contentAlpha)
						renderEffect = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && contentAlpha > 0.01f && blurDp > 0.15f) {
							val px = blurDp.dp.toPx()
							BlurEffect(px, px, TileMode.Clamp)
						} else {
							null
						}
					}
			) {
				content()
			}
		}
	}
}

@Composable
fun SettingsCategoryScreen(
	navController: NavHostController,
	title: String?,
	routeKey: String,
	entryId: String,
	transition: Transition<EnterExitState>,
	transitionState: SettingsTransitionState,
	viewModel: SettingsViewModel = hiltViewModel(),
	content: @Composable (SettingsViewModel) -> Unit
) {
	SettingsExpandBlurContainer(
		routeKey = routeKey,
		navController = navController,
		entryId = entryId,
		transition = transition,
		transitionState = transitionState,
	) {
		UltraGlassScaffold(
			topBar = {
				UltraGlassTopAppBar(
					title = title ?: stringResource(id = R.string.feature_settings_activity_title_settings),
					expandable = false,
					navigationIcon = {
						UltraGlassIconButton(onClick = { navController.navigateUp() }) {
							Icon(
								imageVector = MiuixIcons.Glass.Back,
								contentDescription = stringResource(id = com.sapuseven.untis.core.ui.R.string.all_back),
								tint = MiuixTheme.colorScheme.onSurface
							)
						}
					}
				)
			},
			contentWindowInsets = WindowInsets.None
		) { innerPadding ->
			val bottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
			Column(
				modifier = Modifier
					.fillMaxSize()
					.verticalScroll(rememberScrollState())
					.padding(
						top = innerPadding.calculateTopPadding() + 8.dp,
						bottom = innerPadding.calculateBottomPadding() + bottomInset + 24.dp,
					),
			) {
				content(viewModel)
			}
		}
	}
}
