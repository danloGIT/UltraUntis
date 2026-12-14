package com.sapuseven.untis.core.ui.common

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.branding.LocalIsOledTheme
import com.sapuseven.untis.core.ui.coui.LocalCouiBackdrop
import com.sapuseven.untis.core.ui.coui.LocalCouiBlurEnabled
import com.sapuseven.untis.core.ui.coui.ProvideCouiBlur
import com.sapuseven.untis.core.ui.coui.ProvideCouiSlotBlur
import com.sapuseven.untis.core.ui.coui.rememberCouiPageBackdrop
import com.sapuseven.untis.core.ui.glass.Backdrop
import com.sapuseven.untis.core.ui.glass.LocalBackdrop as GlassLocalBackdrop
import com.sapuseven.untis.core.ui.glass.LocalLiquidGlassConfig
import com.sapuseven.untis.core.ui.glass.isRenderEffectSupported
import com.sapuseven.untis.core.ui.glass.layerBackdrop
import com.sapuseven.untis.core.ui.glass.rememberLayerBackdrop
import com.sapuseven.untis.core.ui.glass.ultraFrostedBar
import com.sapuseven.untis.core.ui.glass.ultraSurface
import io.github.suqi8.coui.kmp.basic.FabPosition
import io.github.suqi8.coui.kmp.basic.Scaffold
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.basic.ToolbarPosition
import io.github.suqi8.coui.kmp.basic.glowScrollOffsetPx
import io.github.suqi8.coui.kmp.blur.TopAppBarGlow
import io.github.suqi8.coui.kmp.blur.isRuntimeShaderSupported as isCouiRuntimeShaderSupported
import io.github.suqi8.coui.kmp.blur.layerBackdrop as couiLayerBackdrop
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.theme.LocalContentColor
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.tanh

val LocalBackdrop = GlassLocalBackdrop

typealias EdgeSpecular = com.sapuseven.untis.core.ui.glass.EdgeSpecular

@Composable
fun Modifier.liquidGlassBar(
	backdrop: Backdrop? = LocalBackdrop.current,
	shape: Shape = RectangleShape,
	blurRadius: Dp = 14.dp,
	darkAlpha: Float = 0.48f,
	lightAlpha: Float = 0.58f,
	edge: EdgeSpecular = EdgeSpecular.Bottom,
	strokeWidth: Dp = 0.75.dp,
): Modifier = ultraFrostedBar(
	backdrop = backdrop,
	shape = shape,
	blurRadius = blurRadius,
	darkAlpha = darkAlpha,
	lightAlpha = lightAlpha,
	edge = edge,
	strokeWidth = strokeWidth,
)

@Composable
fun Modifier.ultraGlassPanel(
	backdrop: Backdrop? = LocalBackdrop.current,
	shape: CornerBasedShape = RoundedCornerShape(22.dp),
	blurRadius: Dp = 14.dp,
	refractionHeight: Dp = 20.dp,
	refractionAmount: Dp = 34.dp,
	chromaticAberration: Boolean = true,
	isOverlay: Boolean = false,
	tintColor: Color? = null,
	enableShadow: Boolean = true,
	reactive: Boolean = true,
	reactiveStrength: Float = 1f,
	fallbackColor: Color = Color.Unspecified,
): Modifier = ultraSurface(
	backdrop = backdrop,
	shape = shape,
	blurRadius = blurRadius,
	refractionHeight = refractionHeight,
	refractionAmount = refractionAmount,
	chromaticAberration = chromaticAberration,
	isOverlay = isOverlay,
	tintColor = tintColor,
	enableShadow = enableShadow,
	reactive = reactive,
	reactiveStrength = reactiveStrength,
	fallbackColor = fallbackColor,
)

/**
 * Clean opaque canvas behind the scrollable scene so [LayerBackdrop] never samples transparent pixels.
 */
@Composable
fun AmbientGlassCanvas(
	modifier: Modifier = Modifier,
) {
	val isDark = LocalIsDarkTheme.current
	val canvasColor = UltraPalette.canvas(isDark)

	Box(
		modifier = modifier.drawBehind {
			drawRect(color = canvasColor)
		}
	)
}

/**
 * Quiet raised architectural surface card using the neutral ramp + hairline border and squircle corners.
 */
@Composable
fun UltraSurfaceCard(
	modifier: Modifier = Modifier,
	cornerRadius: Dp = 20.dp,
	insideMargin: PaddingValues = PaddingValues(0.dp),
	backgroundColor: Color? = null,
	onClick: (() -> Unit)? = null,
	content: @Composable ColumnScope.() -> Unit,
) {
	val isDark = LocalIsDarkTheme.current
	val inGlassOverlay = LocalInGlassOverlay.current
	val shape = remember(cornerRadius) { SquircleShape(cornerRadius) }
	val bg = when {
		backgroundColor != null -> backgroundColor
		inGlassOverlay && isDark -> UltraPalette.card(isDark).copy(alpha = 0.36f)
		inGlassOverlay -> Color.White.copy(alpha = 0.48f)
		else -> UltraPalette.card(isDark)
	}
	val border = when {
		backgroundColor == null && inGlassOverlay && isDark -> Color.White.copy(alpha = 0.14f)
		backgroundColor == null && inGlassOverlay -> Color.Black.copy(alpha = 0.10f)
		else -> UltraPalette.hairline(isDark)
	}
	val performHaptic = rememberUltraHaptics()
	val interactionSource = remember { MutableInteractionSource() }

	CompositionLocalProvider(LocalContentColor provides UltraPalette.textPrimary(isDark)) {
		Column(
			modifier = modifier
				.then(
					if (onClick != null) Modifier.ultraPressScale(interactionSource, pressedScale = 0.985f)
					else Modifier
				)
				.clip(shape)
				.background(bg)
				.then(
					if (onClick != null) {
						Modifier.clickable(
							interactionSource = interactionSource,
							indication = LocalIndication.current,
							onClick = {
								performHaptic(UltraHaptic.Tap)
								onClick()
							},
						)
					} else {
						Modifier
					}
				)
				.border(1.dp, border, shape)
				.padding(insideMargin),
			content = content,
		)
	}
}

@Composable
fun UltraGlassScaffold(
	modifier: Modifier = Modifier,
	topBar: @Composable () -> Unit = {},
	bottomBar: @Composable () -> Unit = {},
	floatingActionButton: @Composable () -> Unit = {},
	floatingActionButtonPosition: UltraFabPosition = UltraFabPosition.End,
	floatingToolbar: @Composable () -> Unit = {},
	floatingToolbarPosition: UltraToolbarPosition = UltraToolbarPosition.BottomCenter,
	snackbarHost: @Composable () -> Unit = {},
	containerColor: Color = UltraPalette.canvas(LocalIsDarkTheme.current),
	contentWindowInsets: WindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout),
	enableBackdrop: Boolean = true,
	ambientBackground: Boolean = true,
	backdropOverride: Backdrop? = null,
	content: @Composable (PaddingValues) -> Unit,
) {
	val couiFabPos = when (floatingActionButtonPosition) {
		UltraFabPosition.Start -> FabPosition.Start
		UltraFabPosition.Center -> FabPosition.Center
		UltraFabPosition.End -> FabPosition.End
		UltraFabPosition.EndOverlay -> FabPosition.EndOverlay
	}
	val couiToolbarPos = when (floatingToolbarPosition) {
		UltraToolbarPosition.TopStart -> ToolbarPosition.TopStart
		UltraToolbarPosition.TopCenter -> ToolbarPosition.TopCenter
		UltraToolbarPosition.TopEnd -> ToolbarPosition.TopEnd
		UltraToolbarPosition.BottomStart -> ToolbarPosition.BottomStart
		UltraToolbarPosition.BottomCenter -> ToolbarPosition.BottomCenter
		UltraToolbarPosition.BottomEnd -> ToolbarPosition.BottomEnd
	}
	val glassConfig = LocalLiquidGlassConfig.current
	val couiBackdrop = if (enableBackdrop) rememberCouiPageBackdrop() else null
	val ownBackdrop = if (
		enableBackdrop &&
		backdropOverride == null &&
		glassConfig.enabled &&
		glassConfig.realRefractionEnabled &&
		isRenderEffectSupported()
	) {
		rememberLayerBackdrop()
	} else {
		null
	}
	val backdrop = backdropOverride ?: ownBackdrop
	ProvideCouiBlur(backdrop = couiBackdrop, enabled = LocalCouiBlurEnabled.current) {
		CompositionLocalProvider(LocalBackdrop provides backdrop) {
			UltraOverlayHost(modifier = modifier) {
				Scaffold(
					modifier = Modifier.fillMaxSize(),
					topBar = { ProvideCouiSlotBlur(backdrop = couiBackdrop, content = topBar) },
					bottomBar = { ProvideCouiSlotBlur(backdrop = couiBackdrop, content = bottomBar) },
					floatingActionButton = { ProvideCouiSlotBlur(backdrop = couiBackdrop, content = floatingActionButton) },
					floatingActionButtonPosition = couiFabPos,
					floatingToolbar = { ProvideCouiSlotBlur(backdrop = couiBackdrop, content = floatingToolbar) },
					floatingToolbarPosition = couiToolbarPos,
					snackbarHost = snackbarHost,
					popupHost = {},
					containerColor = containerColor,
					contentWindowInsets = contentWindowInsets,
				) { innerPadding ->
					Box(
						modifier = Modifier
							.fillMaxSize()
							.then(if (couiBackdrop != null) Modifier.couiLayerBackdrop(couiBackdrop) else Modifier)
							.then(if (ownBackdrop != null) Modifier.layerBackdrop(ownBackdrop) else Modifier)
					) {
						if (ambientBackground) {
							AmbientGlassCanvas(modifier = Modifier.fillMaxSize())
						}
						content(innerPadding)
					}
				}
			}
		}
	}
}

@Composable
fun UltraGlassTopAppBar(
	title: String,
	modifier: Modifier = Modifier,
	@Suppress("UNUSED_PARAMETER") expandable: Boolean = true,
	@Suppress("UNUSED_PARAMETER") progressiveBlur: Boolean = false,
	isContentScrolled: Boolean? = null,
	@Suppress("UNUSED_PARAMETER") largeTitle: String = title,
	subtitle: String = "",
	scrollBehavior: UltraScrollBehavior? = null,
	defaultWindowInsetsPadding: Boolean = true,
	navigationIcon: @Composable () -> Unit = {},
	actions: @Composable RowScope.() -> Unit = {},
	bottomContent: @Composable () -> Unit = {},
) {
	val backdrop = LocalBackdrop.current
	val couiBackdrop = LocalCouiBackdrop.current
	val glassConfig = LocalLiquidGlassConfig.current
	val couiBlurEnabled = LocalCouiBlurEnabled.current
	val isDark = LocalIsDarkTheme.current
	val speedScale = LocalAnimationSpeedScale.current
	val useRealRefraction = glassConfig.enabled &&
		glassConfig.realRefractionEnabled &&
		backdrop != null &&
		isRenderEffectSupported()
	val useCouiGlow = !useRealRefraction && couiBackdrop != null && couiBlurEnabled && isCouiRuntimeShaderSupported()
	val barSurfaceColor = UltraTheme.colorScheme.backgroundWithCard
	val glowScrollPx = scrollBehavior?.coui?.glowScrollOffsetPx() ?: if (isContentScrolled == true) 120f else 0f

	Box(
		modifier = modifier
			.fillMaxWidth()
			.then(
				when {
					useRealRefraction -> Modifier.ultraFrostedBar(
						backdrop = backdrop,
						shape = RectangleShape,
						blurRadius = 14.dp,
						darkAlpha = 0.50f,
						lightAlpha = 0.62f,
						edge = EdgeSpecular.Bottom,
					)
					useCouiGlow -> Modifier
					else -> Modifier.background(barSurfaceColor)
				}
			)
	) {
		val innerColumn: @Composable () -> Unit = {
			Column(
				modifier = Modifier
					.fillMaxWidth()
					.then(if (defaultWindowInsetsPadding) Modifier.statusBarsPadding() else Modifier)
			) {
				Row(
					verticalAlignment = Alignment.CenterVertically,
					modifier = Modifier
						.fillMaxWidth()
						.heightIn(min = 56.dp)
						.padding(horizontal = 12.dp, vertical = 8.dp)
				) {
					navigationIcon()
					Spacer(Modifier.width(10.dp))
					Column(modifier = Modifier.weight(1f)) {
						AnimatedContent(
							targetState = title,
							transitionSpec = {
								(fadeIn(tween(ultraDuration(220, speedScale))) + slideInVertically(tween(ultraDuration(240, speedScale), easing = FastOutSlowInEasing)) { it / 4 }) togetherWith
									(fadeOut(tween(ultraDuration(150, speedScale))) + slideOutVertically(tween(ultraDuration(180, speedScale))) { -it / 4 })
							},
							label = "topBarTitle",
						) { currentTitle ->
							Text(
								text = currentTitle,
								fontSize = 18.sp,
								fontWeight = FontWeight.SemiBold,
								color = UltraPalette.textPrimary(isDark),
								maxLines = 1,
								overflow = TextOverflow.Ellipsis,
							)
						}
						AnimatedContent(
							targetState = subtitle,
							transitionSpec = {
								(fadeIn(tween(ultraDuration(200, speedScale))) + slideInVertically(tween(ultraDuration(220, speedScale), easing = FastOutSlowInEasing)) { it / 4 }) togetherWith
									(fadeOut(tween(ultraDuration(140, speedScale))) + slideOutVertically(tween(ultraDuration(160, speedScale))) { -it / 4 })
							},
							label = "topBarSubtitle",
						) { currentSubtitle ->
							if (currentSubtitle.isNotBlank()) {
								Text(
									text = currentSubtitle,
									fontSize = 12.sp,
									color = UltraPalette.textSecondary(isDark),
									maxLines = 1,
									overflow = TextOverflow.Ellipsis,
								)
							}
						}
					}
					Row(
						verticalAlignment = Alignment.CenterVertically,
						horizontalArrangement = Arrangement.spacedBy(6.dp),
						content = actions,
					)
				}
				bottomContent()
			}
		}

		if (useCouiGlow && couiBackdrop != null) {
			TopAppBarGlow(
				backdrop = couiBackdrop,
				scrollOffsetPx = glowScrollPx,
				isDark = COUITheme.colorScheme.isDark,
				baseColor = barSurfaceColor,
				enabled = true,
			) {
				innerColumn()
			}
		} else {
			innerColumn()
		}
	}
}

@Composable
fun UltraGlassIconButton(
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	@Suppress("UNUSED_PARAMETER") inheritTopBarMaterial: Boolean = true,
	content: @Composable () -> Unit,
) {
	val isDark = LocalIsDarkTheme.current
	val performHaptic = rememberUltraHaptics()
	val interactionSource = remember { MutableInteractionSource() }
	val pressed by interactionSource.collectIsPressedAsState()
	val scale by animateFloatAsState(
		targetValue = if (pressed) 0.90f else 1f,
		animationSpec = spring(dampingRatio = 0.55f, stiffness = 540f),
		label = "glassIconBounce",
	)
	Box(
		contentAlignment = Alignment.Center,
		modifier = modifier
			.size(40.dp)
			.graphicsLayer {
				scaleX = scale
				scaleY = scale
			}
			.ultraSurface(
				backdrop = LocalBackdrop.current,
				shape = CircleShape,
				blurRadius = 6.dp,
				refractionHeight = 14.dp,
				refractionAmount = 22.dp,
				chromaticAberration = true,
				isOverlay = true,
				enableShadow = false,
				reactiveStrength = 1.15f,
				fallbackColor = UltraPalette.raised(isDark).copy(alpha = 0.88f),
			)
			.clip(CircleShape)
			.clickable(
				interactionSource = interactionSource,
				indication = LocalIndication.current,
				onClick = {
					performHaptic(UltraHaptic.Tap)
					onClick()
				},
			)
	) {
		content()
	}
}

/**
 * Adds a crisp directional glowing edge to 2D buttons.
 * In dark mode renders an illuminated top-left specular rim + subtle outer bloom;
 * in light mode inverts to a realistic dark-tinted bevel + restrained accent rim.
 */
@Composable
fun Modifier.ultraButtonEdgeGlow(
	shape: Shape = RoundedCornerShape(14.dp),
	glowColor: Color = UltraTheme.colorScheme.primary,
	isDark: Boolean = LocalIsDarkTheme.current,
	enabled: Boolean = true,
	intensity: Float = 1f,
): Modifier {
	val resolvedGlow = if (glowColor == Color.Unspecified) UltraTheme.colorScheme.primary else glowColor
	val factor = (if (enabled) 1f else 0.35f) * intensity.coerceIn(0f, 1.5f)
	return this.drawWithCache {
		val outline = shape.createOutline(size, layoutDirection, this)
		val diagonalBrush = if (isDark) {
			Brush.linearGradient(
				colors = listOf(
					Color.White.copy(alpha = (0.64f * factor).coerceIn(0f, 1f)),
					resolvedGlow.copy(alpha = (0.76f * factor).coerceIn(0f, 1f)),
					resolvedGlow.copy(alpha = (0.28f * factor).coerceIn(0f, 1f)),
				),
				start = Offset.Zero,
				end = Offset(size.width, size.height),
			)
		} else {
			Brush.linearGradient(
				colors = listOf(
					Color.Black.copy(alpha = (0.20f * factor).coerceIn(0f, 1f)),
					resolvedGlow.copy(alpha = (0.36f * factor).coerceIn(0f, 1f)),
					Color.Black.copy(alpha = (0.10f * factor).coerceIn(0f, 1f)),
				),
				start = Offset.Zero,
				end = Offset(size.width, size.height),
			)
		}
		val bloomStrokeWidth = 2.6.dp.toPx()
		val rimStrokeWidth = 1.15.dp.toPx()
		val bloomColor = if (isDark) {
			resolvedGlow.copy(alpha = (0.28f * factor).coerceIn(0f, 1f))
		} else {
			resolvedGlow.copy(alpha = (0.12f * factor).coerceIn(0f, 1f))
		}
		onDrawWithContent {
			drawContent()
			drawOutline(
				outline = outline,
				color = bloomColor,
				style = Stroke(width = bloomStrokeWidth),
			)
			drawOutline(
				outline = outline,
				brush = diagonalBrush,
				style = Stroke(width = rimStrokeWidth),
			)
		}
	}
}

data class UltraDockItem(
	val label: String,
	val icon: @Composable (tint: Color) -> Unit,
)

@Composable
fun UltraGlassFloatingDock(
	items: List<UltraDockItem>,
	selectedIndex: Int,
	onSelect: (Int) -> Unit,
	modifier: Modifier = Modifier,
	backdrop: Backdrop? = LocalBackdrop.current,
) {
	if (items.isEmpty()) return
	val isDark = LocalIsDarkTheme.current
	val isOled = LocalIsOledTheme.current
	val performHaptic = rememberUltraHaptics()
	val deviceCorners = rememberDeviceCornerRadii()
	val dockRadius = deviceCorners.concentricBottomRadius(14.dp, min = 28.dp, max = 36.dp)
	val pillRadius = (dockRadius - 6.dp).coerceAtLeast(22.dp)
	val dockShape = remember(dockRadius) { RoundedCornerShape(dockRadius) }
	val pillShape = remember(pillRadius) { RoundedCornerShape(pillRadius) }

	val clampedSelected = selectedIndex.coerceIn(0, items.lastIndex)
	val scope = rememberCoroutineScope()
	val speedScale = LocalAnimationSpeedScale.current
	val animPos = remember { Animatable(clampedSelected.toFloat()) }
	val dockPull = remember { Animatable(0f) }
	var isDragging by remember { mutableStateOf(false) }
	var dragPos by remember { mutableFloatStateOf(clampedSelected.toFloat()) }
	var lastDragTab by remember { mutableIntStateOf(clampedSelected) }

	LaunchedEffect(clampedSelected) {
		if (!isDragging) {
			animPos.animateTo(
				targetValue = clampedSelected.toFloat(),
				animationSpec = ultraSpring(
					dampingRatio = 0.58f,
					baseStiffness = 400f,
					speedScale = speedScale,
				),
			)
		}
	}

	val currentPos = if (isDragging) dragPos else animPos.value
	val travelDelta = abs(currentPos - clampedSelected)
	val overscroll = when {
		currentPos < 0f -> -currentPos
		currentPos > items.lastIndex -> currentPos - items.lastIndex
		else -> 0f
	}
	val isMoving = isDragging || travelDelta > 0.03f
	val liftProgress by animateFloatAsState(
		targetValue = if (isMoving) 1f else 0f,
		animationSpec = ultraSpring(dampingRatio = 0.62f, baseStiffness = 460f, speedScale = speedScale),
		label = "dockPillLift",
	)
	val velocitySquash = (abs(animPos.velocity) * 0.044f + abs(dockPull.value) * 0.055f).coerceIn(0f, 0.16f)
	val pillScaleX = (1f + velocitySquash + 0.04f * liftProgress + overscroll * 0.18f).coerceAtMost(1.16f)
	val pillScaleY = (1f - velocitySquash * 0.50f - overscroll * 0.12f + 0.045f * liftProgress).coerceIn(0.90f, 1.07f)
	val dockPullValue = dockPull.value
	val density = LocalDensity.current

	val pillBrush = if (isDark) {
		val topAlpha = (if (isOled) 0.28f else 0.26f) + 0.08f * liftProgress
		val botAlpha = (if (isOled) 0.09f else 0.08f) + 0.04f * liftProgress
		Brush.verticalGradient(listOf(Color.White.copy(alpha = topAlpha), Color.White.copy(alpha = botAlpha)))
	} else {
		Brush.verticalGradient(
			listOf(
				Color.White.copy(alpha = 0.80f + 0.12f * liftProgress),
				Color.White.copy(alpha = 0.44f + 0.14f * liftProgress),
			)
		)
	}

	BoxWithConstraints(
		modifier = modifier
			.graphicsLayer {
				translationX = 0f
				scaleX = (1f + abs(dockPullValue) * 0.038f).coerceAtMost(1.044f)
				scaleY = (1f - abs(dockPullValue) * 0.024f).coerceAtLeast(0.972f)
			}
			.ultraSurface(
				backdrop = backdrop,
				shape = dockShape,
				refractionHeight = 22.dp,
				refractionAmount = 34.dp,
				chromaticAberration = true,
				isOverlay = true,
				reactive = false,
				fallbackColor = UltraPalette.card(isDark).copy(alpha = 0.96f),
			)
			.padding(6.dp)
	) {
		val itemCount = items.size.coerceAtLeast(1)
		val slotWidth = maxWidth / itemCount
		val pillWidth = slotWidth.coerceAtLeast(1.dp)
		val slotWidthPx = with(density) { slotWidth.toPx() }.coerceAtLeast(1f)
		val maxIndex = (itemCount - 1).toFloat()

		Box(
			modifier = Modifier
				.offset(x = slotWidth * currentPos.coerceIn(-0.08f, maxIndex + 0.08f))
				.width(pillWidth)
				.height(50.dp)
				.graphicsLayer {
					scaleX = pillScaleX
					scaleY = pillScaleY
					translationY = -1.75.dp.toPx() * liftProgress
				}
				.clip(pillShape)
				.background(pillBrush)
		)

		Row(
			verticalAlignment = Alignment.CenterVertically,
			modifier = Modifier
				.fillMaxWidth()
				.pointerInput(itemCount) {
					fun rubberBand(raw: Float): Float = when {
						raw < 0f -> -0.10f * tanh((-raw / 0.60f).toDouble()).toFloat()
						raw > maxIndex -> maxIndex + 0.10f * tanh(((raw - maxIndex) / 0.60f).toDouble()).toFloat()
						else -> raw
					}
					var dragOriginX = 0f
					detectHorizontalDragGestures(
						onDragStart = { startOffset ->
							isDragging = true
							dragOriginX = startOffset.x
							dragPos = rubberBand(startOffset.x / slotWidthPx - 0.5f)
							lastDragTab = dragPos.roundToInt().coerceIn(0, itemCount - 1)
							performHaptic(UltraHaptic.GestureStart)
						},
						onHorizontalDrag = { change, _ ->
							change.consume()
							dragPos = rubberBand(change.position.x / slotWidthPx - 0.5f)
							val pullNorm = tanh(((change.position.x - dragOriginX) / (slotWidthPx * 1.4f)).toDouble()).toFloat()
							scope.launch { dockPull.snapTo(pullNorm) }
							val hoveringTab = dragPos.roundToInt().coerceIn(0, itemCount - 1)
							if (hoveringTab != lastDragTab) {
								lastDragTab = hoveringTab
								performHaptic(UltraHaptic.Tick)
							}
						},
						onDragEnd = {
							val targetIndex = dragPos.roundToInt().coerceIn(0, itemCount - 1)
							val releasePos = dragPos
							isDragging = false
							performHaptic(UltraHaptic.Confirm)
							scope.launch {
								animPos.snapTo(releasePos)
								animPos.animateTo(
									targetValue = targetIndex.toFloat(),
									animationSpec = ultraSpring(dampingRatio = 0.58f, baseStiffness = 400f, speedScale = speedScale),
								)
							}
							scope.launch {
								dockPull.animateTo(
									targetValue = 0f,
									animationSpec = ultraSpring(dampingRatio = 0.56f, baseStiffness = 380f, speedScale = speedScale),
								)
							}
							onSelect(targetIndex)
						},
						onDragCancel = {
							val releasePos = dragPos
							isDragging = false
							scope.launch {
								animPos.snapTo(releasePos)
								animPos.animateTo(
									targetValue = clampedSelected.toFloat(),
									animationSpec = ultraSpring(dampingRatio = 0.58f, baseStiffness = 400f, speedScale = speedScale),
								)
							}
							scope.launch {
								dockPull.animateTo(
									targetValue = 0f,
									animationSpec = ultraSpring(dampingRatio = 0.56f, baseStiffness = 380f, speedScale = speedScale),
								)
							}
						},
					)
				}
		) {
			items.forEachIndexed { index, item ->
				val selected = index == clampedSelected
				val targetTint = if (selected) {
					UltraTheme.colorScheme.primary
				} else {
					UltraPalette.textSecondary(isDark)
				}
				val tint by animateColorAsState(
					targetValue = targetTint,
					animationSpec = tween(durationMillis = ultraDuration(220, speedScale), easing = FastOutSlowInEasing),
					label = "dockItemTint$index",
				)
				val iconScale by animateFloatAsState(
					targetValue = if (selected) 1.08f else 1f,
					animationSpec = ultraSpring(dampingRatio = 0.58f, baseStiffness = 460f, speedScale = speedScale),
					label = "dockItemIconScale$index",
				)
				val iconLift by animateFloatAsState(
					targetValue = if (selected) -1f else 0f,
					animationSpec = ultraSpring(dampingRatio = 0.65f, baseStiffness = 440f, speedScale = speedScale),
					label = "dockItemIconLift$index",
				)
				Column(
					horizontalAlignment = Alignment.CenterHorizontally,
					verticalArrangement = Arrangement.Center,
					modifier = Modifier
						.weight(1f)
						.height(50.dp)
						.ultraPressBounce(pressedScale = 0.94f, shape = pillShape) {
							onSelect(index)
						}
						.padding(horizontal = 4.dp)
				) {
					Box(
						modifier = Modifier.graphicsLayer {
							scaleX = iconScale
							scaleY = iconScale
							translationY = iconLift.dp.toPx()
						}
					) {
						item.icon(tint)
					}
					Spacer(Modifier.height(2.dp))
					Text(
						text = item.label,
						fontSize = 11.sp,
						fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
						maxLines = 1,
						overflow = TextOverflow.Ellipsis,
						color = tint,
					)
				}
			}
		}
	}
}
