package com.sapuseven.untis.feature.settings

import android.os.Build
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Transition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.LocalAnimationSpeedScale
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraGlassIconButton
import com.sapuseven.untis.core.ui.common.UltraGlassScaffold
import com.sapuseven.untis.core.ui.common.UltraGlassTopAppBar
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.computeOHealthMorphBounds
import com.sapuseven.untis.core.ui.common.computeOHealthPredictiveSway
import com.sapuseven.untis.core.ui.common.oHealthCardCloseProgressSpring
import com.sapuseven.untis.core.ui.common.oHealthCardOpenProgressSpring
import com.sapuseven.untis.core.ui.common.oHealthMorphCornerRadius
import com.sapuseven.untis.core.ui.common.oHealthPredictiveSwayReleaseSpring
import com.sapuseven.untis.core.ui.common.oHealthPredictiveSwayReleaseVelocityPx
import com.sapuseven.untis.core.ui.common.rememberDeviceCornerRadii
import com.sapuseven.untis.core.ui.functional.None
import com.sapuseven.untis.feature.settings.navigation.SettingsTransitionState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.Back
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.abs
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
	val ownToken = remember(entryId) { transitionState.transitionToken }
	val isDirectFromHome = remember(entryId, routeKey) {
		transitionState.activeRouteKey == routeKey && transitionState.originBounds != null
	}
	val matchedBounds = remember(entryId, routeKey) {
		if (transitionState.activeRouteKey == routeKey) transitionState.originBounds else null
	}
	val matchedCornerDp = remember(entryId, routeKey) {
		if (transitionState.activeRouteKey == routeKey) transitionState.originCornerRadius else 14.dp
	}
	val matchedPreview = remember(entryId, routeKey) {
		if (transitionState.activeRouteKey == routeKey) transitionState.originPreview else null
	}
	val isOwningTransition = isDirectFromHome && transitionState.transitionToken == ownToken
	val density = LocalDensity.current
	val progress = remember { Animatable(0f) }
	val swayX = remember { Animatable(0f) }
	val swayY = remember { Animatable(0f) }
	val swayRot = remember { Animatable(0f) }
	var containerWidthPx by remember { mutableFloatStateOf(1080f) }
	val maxSwayYPx = with(density) { 38.dp.toPx() }
	var lastSwipeEdge by remember { mutableIntStateOf(0) }
	var lastBackProgress by remember { mutableFloatStateOf(0f) }
	var popTriggered by remember { mutableStateOf(false) }
	var hasFinishedPop by remember { mutableStateOf(false) }
	var isPredictiveScrubbing by remember { mutableStateOf(false) }

	// Predictive edge-back scrubbing drives the fitted ColorOS/OHealth sway & curved-arc release
	PredictiveBackHandler(enabled = !popTriggered && navController.currentBackStackEntry?.id == entryId) { progressFlow ->
		isPredictiveScrubbing = true
		var initialTouchY: Float? = null
		try {
			progressFlow.collect { backEvent ->
				val startY = initialTouchY ?: backEvent.touchY.also { initialTouchY = it }
				lastSwipeEdge = backEvent.swipeEdge
				lastBackProgress = backEvent.progress.coerceIn(0f, 1f)
				if (isOwningTransition) {
					transitionState.isTransitioning = true
				}
				val sway = computeOHealthPredictiveSway(
					backProgress = backEvent.progress,
					swipeEdge = backEvent.swipeEdge,
					touchDeltaY = backEvent.touchY - startY,
					containerWidthPx = containerWidthPx,
					maxSwayYPx = maxSwayYPx,
				)
				progress.snapTo(sway.morphProgress)
				swayX.snapTo(sway.offsetX)
				swayY.snapTo(sway.offsetY)
				swayRot.snapTo(sway.rotationZ)
				if (isOwningTransition) {
					transitionState.expandProgress = sway.morphProgress
				}
			}
			isPredictiveScrubbing = false
			popTriggered = true
			navController.navigateUp()
		} catch (_: CancellationException) {
			isPredictiveScrubbing = false
			lastBackProgress = 0f
			val springSpec = oHealthCardOpenProgressSpring(speedScale)
			coroutineScope {
				launch { swayX.animateTo(0f, springSpec) }
				launch { swayY.animateTo(0f, springSpec) }
				launch { swayRot.animateTo(0f, springSpec) }
				progress.animateTo(targetValue = 1f, animationSpec = springSpec) {
					if (isOwningTransition) {
						transitionState.expandProgress = value.coerceIn(0f, 1f)
					}
				}
			}
			if (isOwningTransition) {
				transitionState.expandProgress = 1f
			}
		}
	}

	val isPopping = transition.targetState == EnterExitState.PostExit &&
		navController.currentBackStackEntry?.id != entryId &&
		navController.previousBackStackEntry?.id != entryId

	LaunchedEffect(isPopping, isPredictiveScrubbing) {
		if (isPredictiveScrubbing) return@LaunchedEffect
		if (!isPopping) {
			hasFinishedPop = false
			if (isOwningTransition) {
				transitionState.isTransitioning = true
			}
			val openSpring = oHealthCardOpenProgressSpring(speedScale)
			coroutineScope {
				launch { swayX.animateTo(0f, openSpring) }
				launch { swayY.animateTo(0f, openSpring) }
				launch { swayRot.animateTo(0f, openSpring) }
				progress.animateTo(targetValue = 1f, animationSpec = openSpring) {
					if (isOwningTransition) {
						transitionState.expandProgress = value.coerceIn(0f, 1f)
					}
				}
			}
			if (isOwningTransition) {
				transitionState.expandProgress = 1f
			}
		} else {
			if (isDirectFromHome && transitionState.transitionToken != ownToken) {
				hasFinishedPop = true
				return@LaunchedEffect
			}
			if (isOwningTransition) {
				transitionState.isTransitioning = true
			}
			val closeSpring = oHealthCardCloseProgressSpring(speedScale)
			val releaseVelX = oHealthPredictiveSwayReleaseVelocityPx(
				swipeEdge = lastSwipeEdge,
				containerWidthPx = containerWidthPx,
				backProgress = lastBackProgress,
				speedScale = speedScale,
			)
			val swayReleaseSpring = if (lastBackProgress > 0.001f) {
				oHealthPredictiveSwayReleaseSpring(speedScale)
			} else {
				closeSpring
			}
			coroutineScope {
				launch { swayX.animateTo(0f, initialVelocity = releaseVelX, animationSpec = swayReleaseSpring) }
				launch { swayY.animateTo(0f, closeSpring) }
				launch { swayRot.animateTo(0f, closeSpring) }
				progress.animateTo(targetValue = 0f, animationSpec = closeSpring) {
					if (isOwningTransition) {
						transitionState.expandProgress = value.coerceIn(0f, 1f)
					}
				}
			}
			lastBackProgress = 0f
			hasFinishedPop = true
			if (isDirectFromHome) {
				transitionState.finishClose(expectedToken = ownToken)
			}
		}
	}

	DisposableEffect(Unit) {
		onDispose {
			if (isDirectFromHome && transitionState.transitionToken == ownToken && transition.targetState == EnterExitState.PostExit) {
				transitionState.finishClose(expectedToken = ownToken)
			}
		}
	}

	if (hasFinishedPop || (isPopping && isDirectFromHome && transitionState.transitionToken != ownToken)) {
		return
	}

	SideEffect {
		if (isOwningTransition && !hasFinishedPop) {
			transitionState.isOverlayMounted = true
		}
	}

	val peakCornerDp = rememberDeviceCornerRadii().sheetTopRadius(
		inset = 0.dp,
		fallback = 34.dp,
		min = 24.dp,
		max = 42.dp,
	)
	val shapeCache = remember { HashMap<Int, SquircleShape>(64) }
	val cardColor = UltraPalette.card(isDark)
	val canvasColor = UltraPalette.canvas(isDark)
	var rootOffset by remember { mutableStateOf(Offset.Zero) }
	val scrimBaseAlpha = if (isDark) 0.24f else 0.14f

	val showSourcePreview by remember(matchedPreview) {
		derivedStateOf { matchedPreview != null && progress.value < 0.405f }
	}
	val contentBlurStep by remember {
		derivedStateOf {
			if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
				val pClamped = progress.value.coerceIn(0f, 1f)
				val contentAlpha = ((pClamped - 0.45f) / 0.40f).coerceIn(0f, 1f)
				if (contentAlpha > 0.01f && contentAlpha < 0.99f) {
					((6f * (1f - contentAlpha)) * 2f).roundToInt().coerceAtLeast(0)
				} else {
					0
				}
			} else {
				0
			}
		}
	}
	val contentBlurEffect = remember(contentBlurStep, density) {
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && contentBlurStep > 0) {
			val px = with(density) { (contentBlurStep * 0.5f).dp.toPx() }
			BlurEffect(px, px, TileMode.Clamp)
		} else {
			null
		}
	}

	BoxWithConstraints(
		modifier = modifier
			.fillMaxSize()
			.onGloballyPositioned { rootOffset = it.positionInRoot() }
			.drawBehind {
				val pNow = progress.value.coerceIn(0f, 1f)
				if (pNow > 0.002f && pNow < 0.998f) {
					val scrimAlpha = scrimBaseAlpha * (pNow / 0.75f).coerceIn(0f, 1f)
					if (scrimAlpha > 0.001f) {
						drawRect(Color.Black.copy(alpha = scrimAlpha))
					}
				}
			}
	) {
		val fullWidthPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
		val fullHeightPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)
		SideEffect { containerWidthPx = fullWidthPx }
		val fallbackWidth = fullWidthPx * 0.88f
		val fallbackHeight = with(density) { 64.dp.toPx() }
		val startLeft = matchedBounds?.let { it.left - rootOffset.x } ?: ((fullWidthPx - fallbackWidth) * 0.5f)
		val startTop = matchedBounds?.let { it.top - rootOffset.y } ?: (fullHeightPx * 0.42f - fallbackHeight * 0.5f)
		val startWidth = matchedBounds?.width?.takeIf { it > 0f } ?: fallbackWidth
		val startHeight = matchedBounds?.height?.takeIf { it > 0f } ?: fallbackHeight
		val fullWidthDp = with(density) { fullWidthPx.toDp() }
		val fullHeightDp = with(density) { fullHeightPx.toDp() }
		val startWidthDp = with(density) { startWidth.toDp() }
		val startHeightDp = with(density) { startHeight.toDp() }

		Box(
			modifier = Modifier
				.layout { measurable, _ ->
					val bounds = computeOHealthMorphBounds(
						startLeft = startLeft,
						startTop = startTop,
						startWidth = startWidth,
						startHeight = startHeight,
						fullWidth = fullWidthPx,
						fullHeight = fullHeightPx,
						rawProgress = progress.value,
					)
					val w = bounds.width.roundToInt().coerceAtLeast(1)
					val h = bounds.height.roundToInt().coerceAtLeast(1)
					val placeable = measurable.measure(Constraints.fixed(w, h))
					layout(fullWidthPx.roundToInt(), fullHeightPx.roundToInt()) {
						placeable.place(bounds.left.roundToInt(), bounds.top.roundToInt())
					}
				}
				.graphicsLayer {
					val pClamped = progress.value.coerceIn(0f, 1f)
					alpha = if (isDirectFromHome) 1f else (pClamped / 0.12f).coerceIn(0f, 1f)
					translationX = swayX.value
					translationY = swayY.value
					rotationZ = swayRot.value
					transformOrigin = TransformOrigin(0.5f, 0.55f)
					clip = pClamped < 0.998f || abs(swayX.value) > 0.5f
					val cornerDp = oHealthMorphCornerRadius(matchedCornerDp, peakCornerDp, pClamped)
					val key = (cornerDp.value * 2f).roundToInt().coerceAtLeast(0)
					shape = shapeCache.getOrPut(key) { SquircleShape((key * 0.5f).dp) }
				}
				.drawBehind {
					val pClamped = progress.value.coerceIn(0f, 1f)
					drawRect(color = lerp(cardColor, canvasColor, pClamped))
				}
		) {
			if (showSourcePreview && matchedPreview != null) {
				val arrowProgress = (progress.value.coerceIn(0f, 1f) / 0.40f).coerceIn(0f, 1f)
				Box(
					contentAlignment = Alignment.Center,
					modifier = Modifier
						.fillMaxSize()
						.graphicsLayer {
							val pClamped = progress.value.coerceIn(0f, 1f)
							alpha = (1f - (pClamped / 0.40f)).coerceIn(0f, 1f)
							val bounds = computeOHealthMorphBounds(
								startLeft = startLeft,
								startTop = startTop,
								startWidth = startWidth,
								startHeight = startHeight,
								fullWidth = fullWidthPx,
								fullHeight = fullHeightPx,
								rawProgress = progress.value,
							)
							scaleX = (bounds.width / startWidth).coerceIn(0.96f, 1f)
							scaleY = (bounds.height / startHeight).coerceIn(0.96f, 1f)
						}
				) {
					Box(
						modifier = Modifier.requiredSize(
							width = startWidthDp,
							height = startHeightDp,
						)
					) {
						matchedPreview(arrowProgress)
					}
				}
			}

			Box(
				contentAlignment = Alignment.TopCenter,
				modifier = Modifier
					.fillMaxSize()
					.graphicsLayer {
						val pClamped = progress.value.coerceIn(0f, 1f)
						val contentAlpha = ((pClamped - 0.45f) / 0.40f).coerceIn(0f, 1f)
						val contentZoom = 0.90f + 0.10f * pClamped
						alpha = contentAlpha
						scaleX = contentZoom
						scaleY = contentZoom
						transformOrigin = TransformOrigin(0.5f, 0.25f)
						renderEffect = if (contentAlpha > 0.01f && contentAlpha < 0.99f) contentBlurEffect else null
					}
			) {
				Box(
					modifier = Modifier.requiredSize(width = fullWidthDp, height = fullHeightDp)
				) {
					content()
				}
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
			val isPopping = transition.targetState == EnterExitState.PostExit &&
				navController.currentBackStackEntry?.id != entryId &&
				navController.previousBackStackEntry?.id != entryId
			Column(
				modifier = Modifier
					.fillMaxSize()
					.verticalScroll(rememberScrollState(), enabled = !isPopping)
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
