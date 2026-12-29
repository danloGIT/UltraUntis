package com.sapuseven.untis.core.ui.common

import android.graphics.BlurMaskFilter
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativePaint
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.branding.LocalIsOledTheme
import com.sapuseven.untis.core.ui.glass.Backdrop
import com.sapuseven.untis.core.ui.glass.LocalBackdrop as GlassLocalBackdrop
import com.sapuseven.untis.core.ui.glass.LocalLiquidGlassConfig
import com.sapuseven.untis.core.ui.glass.layerBackdrop
import com.sapuseven.untis.core.ui.glass.rememberLayerBackdrop
import com.sapuseven.untis.core.ui.glass.ultraFrostedBar
import com.sapuseven.untis.core.ui.glass.ultraLiquidGlass
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.FabPosition
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.ToolbarPosition
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.math.tanh

val LocalBackdrop = GlassLocalBackdrop
val LocalUltraGlowSurfaceEnabled = compositionLocalOf { true }
val LocalUltraCardBorderEnabled = compositionLocalOf { true }
val LocalUltraSoftOuterRing = compositionLocalOf { false }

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
	shape: Shape = SquircleShape(22.dp),
	blurRadius: Dp = 14.dp,
	refractionHeight: Dp = 20.dp,
	refractionAmount: Dp = 34.dp,
	chromaticAberration: Boolean = true,
	isOverlay: Boolean = false,
	tintColor: Color? = null,
	enableShadow: Boolean = true,
	reactive: Boolean = true,
	reactiveStrength: Float = 1f,
	allowTilt: Boolean = false,
	fallbackColor: Color = Color.Unspecified,
): Modifier = ultraLiquidGlass(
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
	allowTilt = allowTilt,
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
	showBorder: Boolean = LocalUltraCardBorderEnabled.current,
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
	val glowSurfaceEnabled = LocalUltraGlowSurfaceEnabled.current
	val performHaptic = rememberUltraHaptics()
	val interactionSource = remember { MutableInteractionSource() }

	CompositionLocalProvider(LocalContentColor provides UltraPalette.textPrimary(isDark)) {
		Column(
			modifier = modifier
				.then(
					if (onClick != null) Modifier.ultraPressScale(interactionSource, pressedScale = 0.985f, bouncy = false)
					else Modifier
				)
				.clip(shape)
				.background(bg)
				.then(
					if (glowSurfaceEnabled) {
						Modifier.ultraGlowGradientSurface(
							shape = shape,
							isPrimary = false,
							surfaceColor = bg,
							backgroundColor = UltraPalette.canvas(isDark),
							isDark = isDark,
							intensity = if (onClick != null) 0.85f else 0.65f,
						)
					} else {
						Modifier
					}
				)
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
				.then(if (!glowSurfaceEnabled && showBorder) Modifier.border(1.dp, border, shape) else Modifier)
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
	floatingActionButtonPosition: FabPosition = FabPosition.End,
	floatingToolbar: @Composable () -> Unit = {},
	floatingToolbarPosition: ToolbarPosition = ToolbarPosition.BottomCenter,
	snackbarHost: @Composable () -> Unit = {},
	containerColor: Color = UltraPalette.canvas(LocalIsDarkTheme.current),
	contentWindowInsets: WindowInsets = WindowInsets.systemBars.union(WindowInsets.displayCutout),
	enableBackdrop: Boolean = true,
	ambientBackground: Boolean = true,
	content: @Composable (PaddingValues) -> Unit,
) {
	val glassConfig = LocalLiquidGlassConfig.current
	val backdrop = if (enableBackdrop && (glassConfig.enabled || glassConfig.dynamicBlurEnabled) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
		rememberLayerBackdrop()
	} else {
		null
	}
	CompositionLocalProvider(LocalBackdrop provides backdrop) {
		UltraOverlayHost(modifier = modifier) {
			Scaffold(
				modifier = Modifier.fillMaxSize(),
				topBar = topBar,
				bottomBar = bottomBar,
				floatingActionButton = floatingActionButton,
				floatingActionButtonPosition = floatingActionButtonPosition,
				floatingToolbar = floatingToolbar,
				floatingToolbarPosition = floatingToolbarPosition,
				snackbarHost = snackbarHost,
				popupHost = {},
				containerColor = containerColor,
				contentWindowInsets = contentWindowInsets,
			) { innerPadding ->
				Box(
					modifier = Modifier
						.fillMaxSize()
						.then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier)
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

@Composable
fun UltraGlassTopAppBar(
	title: String,
	modifier: Modifier = Modifier,
	@Suppress("UNUSED_PARAMETER") expandable: Boolean = true,
	@Suppress("UNUSED_PARAMETER") progressiveBlur: Boolean = false,
	@Suppress("UNUSED_PARAMETER") isContentScrolled: Boolean? = null,
	@Suppress("UNUSED_PARAMETER") largeTitle: String = title,
	subtitle: String = "",
	@Suppress("UNUSED_PARAMETER") scrollBehavior: ScrollBehavior? = null,
	defaultWindowInsetsPadding: Boolean = true,
	navigationIcon: @Composable () -> Unit = {},
	actions: @Composable RowScope.() -> Unit = {},
	bottomContent: @Composable () -> Unit = {},
) {
	val backdrop = LocalBackdrop.current
	val isDark = LocalIsDarkTheme.current
	val speedScale = LocalAnimationSpeedScale.current

	Column(
		modifier = modifier
			.fillMaxWidth()
			.ultraFrostedBar(
				backdrop = backdrop,
				shape = RectangleShape,
				blurRadius = 14.dp,
				darkAlpha = 0.50f,
				lightAlpha = 0.62f,
				edge = EdgeSpecular.Bottom,
			)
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

@Composable
fun UltraGlassIconButton(
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
	@Suppress("UNUSED_PARAMETER") inheritTopBarMaterial: Boolean = true,
	content: @Composable () -> Unit,
) {
	val isDark = LocalIsDarkTheme.current
	val speedScale = LocalAnimationSpeedScale.current
	val performHaptic = rememberUltraHaptics()
	val interactionSource = remember { MutableInteractionSource() }
	val pressed by interactionSource.collectIsPressedAsState()
	val scale by animateFloatAsState(
		targetValue = if (pressed) 0.91f else 1f,
		animationSpec = ultraPressSpring(speedScale = speedScale),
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
			.ultraLiquidGlass(
				backdrop = LocalBackdrop.current,
				shape = CircleShape,
				blurRadius = 6.dp,
				refractionHeight = 14.dp,
				refractionAmount = 22.dp,
				chromaticAberration = true,
				enableShadow = false,
				reactiveStrength = 1.15f,
				allowTilt = false,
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
 * Applies a soft, diffused Free Rooms–style Ultra Glass optical glaze and inner rim glow
 * ONLY when there is stark contrast against the surrounding background (drawing nothing when
 * background colors are nearly identical), with zero crisp 2D stroke borders.
 */
@Composable
fun Modifier.ultraGlowGradientSurface(
	shape: Shape = SquircleShape(14.dp),
	accentColor: Color = MiuixTheme.colorScheme.primary,
	isPrimary: Boolean = false,
	hasStarkContrast: Boolean = isPrimary,
	surfaceColor: Color = Color.Unspecified,
	backgroundColor: Color = Color.Unspecified,
	isDark: Boolean = LocalIsDarkTheme.current,
	enabled: Boolean = true,
	intensity: Float = 1f,
): Modifier {
	if (!LocalUltraGlowSurfaceEnabled.current) return this
	val isStarkContrast = if (surfaceColor != Color.Unspecified && backgroundColor != Color.Unspecified) {
		val lumaDelta = abs(surfaceColor.luminance() - backgroundColor.luminance())
		val chromaDelta = maxOf(
			abs(surfaceColor.red - backgroundColor.red),
			abs(surfaceColor.green - backgroundColor.green),
			abs(surfaceColor.blue - backgroundColor.blue),
		)
		lumaDelta >= 0.14f || chromaDelta >= 0.22f
	} else {
		hasStarkContrast || isPrimary
	}
	if (!isStarkContrast) return this

	val resolvedAccent = if (accentColor == Color.Unspecified) MiuixTheme.colorScheme.primary else accentColor
	val factor = (if (enabled) 1f else 0.35f) * intensity.coerceIn(0f, 1.5f)
	return this.drawWithCache {
		val outline = shape.createOutline(size, layoutDirection, this)
		val clipShapePath = Path().apply { addOutline(outline) }
		val sheenBrush = when {
			isPrimary && isDark -> Brush.verticalGradient(
				colors = listOf(
					Color.White.copy(alpha = (0.20f * factor).coerceIn(0f, 0.38f)),
					resolvedAccent.copy(alpha = (0.06f * factor).coerceIn(0f, 0.18f)),
					Color.Black.copy(alpha = (0.10f * factor).coerceIn(0f, 0.24f)),
				)
			)
			isPrimary -> Brush.verticalGradient(
				colors = listOf(
					Color.White.copy(alpha = (0.24f * factor).coerceIn(0f, 0.42f)),
					Color.Transparent,
					Color.Black.copy(alpha = (0.06f * factor).coerceIn(0f, 0.16f)),
				)
			)
			isDark -> Brush.verticalGradient(
				colors = listOf(
					Color.White.copy(alpha = (0.09f * factor).coerceIn(0f, 0.20f)),
					Color.Transparent,
					Color.Black.copy(alpha = (0.06f * factor).coerceIn(0f, 0.14f)),
				)
			)
			else -> Brush.verticalGradient(
				colors = listOf(
					Color.White.copy(alpha = (0.24f * factor).coerceIn(0f, 0.38f)),
					Color.Transparent,
					Color.Black.copy(alpha = (0.04f * factor).coerceIn(0f, 0.10f)),
				)
			)
		}

		val innerGlowRadiusPx = 6.dp.toPx().coerceAtLeast(1f)
		val innerGlowPaint = Paint().apply {
			style = PaintingStyle.Stroke
			strokeWidth = 7.dp.toPx()
			color = if (isDark) {
				if (isPrimary) lerp(resolvedAccent, Color.White, 0.36f).copy(alpha = (0.50f * factor).coerceIn(0f, 0.72f))
				else Color.White.copy(alpha = (0.34f * factor).coerceIn(0f, 0.56f))
			} else {
				if (isPrimary) Color.White.copy(alpha = (0.42f * factor).coerceIn(0f, 0.65f))
				else Color.Black.copy(alpha = (0.14f * factor).coerceIn(0f, 0.28f))
			}
			nativePaint.maskFilter = BlurMaskFilter(innerGlowRadiusPx, BlurMaskFilter.Blur.NORMAL)
		}

		val hotEdgePaint = Paint().apply {
			style = PaintingStyle.Stroke
			strokeWidth = 1.6.dp.toPx()
			color = if (isDark) {
				if (isPrimary) Color.White.copy(alpha = (0.48f * factor).coerceIn(0f, 0.70f))
				else Color.White.copy(alpha = (0.24f * factor).coerceIn(0f, 0.42f))
			} else {
				if (isPrimary) Color.White.copy(alpha = (0.48f * factor).coerceIn(0f, 0.68f))
				else Color.Black.copy(alpha = (0.09f * factor).coerceIn(0f, 0.18f))
			}
			nativePaint.maskFilter = BlurMaskFilter(1.8.dp.toPx().coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
		}

		val outerWideBloomPaint = if (enabled) {
			Paint().apply {
				style = PaintingStyle.Fill
				color = if (isPrimary) {
					resolvedAccent.copy(alpha = (if (isDark) 0.44f else 0.24f) * factor.coerceIn(0f, 1.3f))
				} else {
					(if (isDark) Color.White else Color.Black).copy(alpha = (if (isDark) 0.14f else 0.08f) * factor.coerceIn(0f, 1.2f))
				}
				nativePaint.maskFilter = BlurMaskFilter(
					(if (isPrimary) 18.dp else 12.dp).toPx().coerceAtLeast(1f),
					BlurMaskFilter.Blur.OUTER,
				)
			}
		} else {
			null
		}

		val outerCoreBloomPaint = if (isPrimary && enabled) {
			Paint().apply {
				style = PaintingStyle.Fill
				color = lerp(resolvedAccent, Color.White, 0.22f)
					.copy(alpha = (if (isDark) 0.64f else 0.36f) * factor.coerceIn(0f, 1.3f))
				nativePaint.maskFilter = BlurMaskFilter(7.dp.toPx().coerceAtLeast(1f), BlurMaskFilter.Blur.OUTER)
			}
		} else {
			null
		}

		onDrawWithContent {
			outerWideBloomPaint?.let { drawContext.canvas.drawOutline(outline, it) }
			outerCoreBloomPaint?.let { drawContext.canvas.drawOutline(outline, it) }
			drawContent()
			clipPath(clipShapePath) {
				drawRect(brush = sheenBrush, size = size)
				drawContext.canvas.drawOutline(outline, innerGlowPaint)
				drawContext.canvas.drawOutline(outline, hotEdgePaint)
			}
		}
	}
}

/**
 * Adds a soft diffused Free Rooms–style Ultra Glass optical glow to primary buttons.
 */
@Composable
fun Modifier.ultraButtonEdgeGlow(
	shape: Shape = RoundedCornerShape(14.dp),
	glowColor: Color = MiuixTheme.colorScheme.primary,
	isDark: Boolean = LocalIsDarkTheme.current,
	enabled: Boolean = true,
	intensity: Float = 1f,
): Modifier = ultraGlowGradientSurface(
	shape = shape,
	accentColor = glowColor,
	isPrimary = true,
	hasStarkContrast = true,
	isDark = isDark,
	enabled = enabled,
	intensity = intensity,
)

data class UltraDockItem(
	val label: String,
	val showPressHighlight: Boolean = false,
	val icon: @Composable (tint: Color) -> Unit,
)

@Composable
fun UltraGlassFloatingDock(
	items: List<UltraDockItem>,
	selectedIndex: Int,
	onSelect: (Int) -> Unit,
	modifier: Modifier = Modifier,
	backdrop: Backdrop? = LocalBackdrop.current,
	dockGroupKey: Any = "default",
) {
	if (items.isEmpty()) return
	val isDark = LocalIsDarkTheme.current
	val isOled = LocalIsOledTheme.current
	val performHaptic = rememberUltraHaptics()
	val deviceCorners = rememberDeviceCornerRadii()
	val dockRadius = deviceCorners.sheetBottomRadius(inset = 14.dp, fallback = 30.dp, min = 26.dp, max = 38.dp)
	val pillRadius = (dockRadius - 6.dp).coerceAtLeast(20.dp)
	val dockShape = remember(dockRadius) { SquircleShape(dockRadius) }
	val pillShape = remember(pillRadius) { SquircleShape(pillRadius) }

	val clampedSelected = selectedIndex.coerceIn(0, items.lastIndex)
	val scope = rememberCoroutineScope()
	val speedScale = LocalAnimationSpeedScale.current
	val bubblePosAnim = remember { Animatable(clampedSelected.toFloat()) }
	val dockShiftAnim = remember { Animatable(0f) }
	val dragExpand = remember { Animatable(0f) }
	val stretchAnim = remember { Animatable(0f) }
	var isDragging by remember { mutableStateOf(false) }
	var targetDragPos by remember { mutableFloatStateOf(clampedSelected.toFloat()) }
	var targetDockShiftDp by remember { mutableFloatStateOf(0f) }
	var lastDragTab by remember { mutableIntStateOf(clampedSelected) }

	// Viscous liquid follower during drag: subtle bubble lag + gentle horizontal nav-bar glide
	LaunchedEffect(isDragging) {
		if (!isDragging) return@LaunchedEffect
		var pos = bubblePosAnim.value
		var vel = 0f
		var shift = dockShiftAnim.value
		var shiftVel = 0f
		var lastNanos = 0L
		val bubbleK = 165f
		val bubbleC = 22.0f
		val shiftK = 145f
		val shiftC = 21.0f

		while (isDragging) {
			withFrameNanos { frameNanos ->
				val dt = if (lastNanos == 0L) 0.016f else ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.032f)
				lastNanos = frameNanos

				val acc = bubbleK * (targetDragPos - pos) - bubbleC * vel
				vel += acc * dt
				pos += vel * dt

				val sAcc = shiftK * (targetDockShiftDp - shift) - shiftC * shiftVel
				shiftVel += sAcc * dt
				shift = (shift + shiftVel * dt).coerceIn(-7f, 7f)
			}
			bubblePosAnim.snapTo(pos)
			dockShiftAnim.snapTo(shift)
		}
	}

	LaunchedEffect(clampedSelected, items.size) {
		if (!isDragging) {
			val delta = clampedSelected.toFloat() - bubblePosAnim.value
			val distance = abs(delta)
			if (distance > 0.25f) {
				val dir = sign(delta)
				launch {
					dockShiftAnim.animateTo(
						targetValue = dir * 2.5f,
						animationSpec = tween(durationMillis = ultraDuration(130, speedScale)),
					)
					dockShiftAnim.animateTo(
						targetValue = 0f,
						animationSpec = spring(dampingRatio = 0.74f, stiffness = 195f),
					)
					dockShiftAnim.snapTo(0f)
				}
				launch {
					stretchAnim.animateTo(
						targetValue = dir * (distance * 0.09f).coerceIn(0.06f, 0.18f),
						animationSpec = tween(durationMillis = ultraDuration(130, speedScale)),
					)
					stretchAnim.animateTo(
						targetValue = 0f,
						initialVelocity = -dir * (distance * 0.9f).coerceIn(0.8f, 1.8f),
						animationSpec = spring(dampingRatio = 0.60f, stiffness = 195f),
					)
					stretchAnim.snapTo(0f)
				}
			}
			bubblePosAnim.animateTo(
				targetValue = clampedSelected.toFloat(),
				animationSpec = spring(dampingRatio = 0.74f, stiffness = 225f),
			)
		}
	}

	val density = LocalDensity.current
	val glassConfig = LocalLiquidGlassConfig.current
	val isGlassLensActive by remember { derivedStateOf { isDragging || dragExpand.value > 0.01f } }
	val canUseRefractiveLens = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && glassConfig.enabled && backdrop != null
	val dockLayerBackdrop = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
		rememberLayerBackdrop()
	} else {
		null
	}
	val bubbleBackdrop: Backdrop? = if (canUseRefractiveLens && dockLayerBackdrop != null) {
		remember(backdrop, dockLayerBackdrop) {
			CompositeBackdrop(lower = backdrop, upper = dockLayerBackdrop)
		}
	} else {
		backdrop
	}

	BoxWithConstraints(
		modifier = modifier
			.graphicsLayer {
				// Move the whole Nav bar horizontally with the moving selector, with zero stretching
				translationX = dockShiftAnim.value.dp.toPx()
				scaleX = 1f
				scaleY = 1f
				rotationX = 0f
				rotationY = 0f
			}
	) {
		val itemCount = items.size.coerceAtLeast(1)
		val rawSlotWidth = ((maxWidth - 12.dp) / itemCount).coerceAtLeast(1.dp)
		val animatedSlotWidth by animateDpAsState(
			targetValue = rawSlotWidth,
			animationSpec = ultraSmoothSpring(speedScale = speedScale),
			label = "dockSlotWidth",
		)
		val slotWidthPx = with(density) { rawSlotWidth.toPx() }.coerceAtLeast(1f)
		val animatedSlotWidthPx = with(density) { animatedSlotWidth.toPx() }.coerceAtLeast(1f)
		val maxIndex = (itemCount - 1).toFloat()

		// Dock base box records shell + idle pill + icons/labels into dockLayerBackdrop ONLY while dragging
		Box(
			modifier = Modifier
				.fillMaxWidth()
				.height(62.dp)
				.pointerInput(Unit) {
					detectVerticalDragGestures { change, _ ->
						change.consume()
					}
				}
				.then(
					if (isGlassLensActive && canUseRefractiveLens && dockLayerBackdrop != null) {
						Modifier.layerBackdrop(dockLayerBackdrop)
					} else {
						Modifier
					}
				)
		) {
		// Layer 1: Dock glass shell — zero vertical or horizontal stretching, zero tilt
		Box(
			modifier = Modifier
				.matchParentSize()
				.ultraLiquidGlass(
					backdrop = backdrop,
					shape = dockShape,
					refractionHeight = 22.dp,
					refractionAmount = 34.dp,
					chromaticAberration = true,
					reactive = false,
					allowTilt = false,
					fallbackColor = UltraPalette.card(isDark).copy(alpha = 0.96f),
				)
		)

		// Layer 2A: Borderless idle selection pill — fades out smoothly as the refractive drag lens takes over
		Box(
			contentAlignment = Alignment.CenterStart,
			modifier = Modifier
				.matchParentSize()
				.padding(horizontal = 6.dp)
		) {
			Box(
				modifier = Modifier
					.width(animatedSlotWidth)
					.height(50.dp)
					.graphicsLayer {
						val currentPos = bubblePosAnim.value
						val clampedXPos = currentPos.coerceIn(-0.10f, maxIndex + 0.10f)
						val rawExpand = dragExpand.value
						val rawStretch = stretchAnim.value
						val isIdle = !isDragging && abs(rawExpand) < 0.002f && abs(rawStretch) < 0.002f
						alpha = (1f - rawExpand.coerceIn(0f, 1f)).coerceIn(0f, 1f)
						translationX = clampedXPos * animatedSlotWidthPx
						if (isIdle) {
							scaleX = 1f
							scaleY = 1f
						} else {
							val expand = rawExpand.coerceIn(0f, 1.05f)
							val s = rawStretch.coerceIn(-0.22f, 0.24f)
							val baseScaleX = 1f + 0.11f * expand
							val baseScaleY = 1f + 0.34f * expand
							scaleX = (baseScaleX * (1f + s * 0.56f)).coerceIn(0.84f, 1.32f)
							scaleY = (baseScaleY * (1f - s * 0.48f)).coerceIn(0.76f, 1.34f)
						}
					}
					.drawWithCache {
						val topAlpha = if (isDark) {
							if (isOled) 0.28f else 0.26f
						} else {
							0.80f
						}
						val botAlpha = if (isDark) {
							if (isOled) 0.09f else 0.08f
						} else {
							0.44f
						}
						val fillBrush = Brush.verticalGradient(
							listOf(
								Color.White.copy(alpha = topAlpha),
								Color.White.copy(alpha = botAlpha),
							)
						)
						val outline = pillShape.createOutline(size, layoutDirection, this)
						onDrawBehind {
							drawOutline(outline = outline, brush = fillBrush)
						}
					}
			)
		}

		// Layer 3: Morphing tab icons, labels, and smoothed horizontal bubble drag gesture
		val deadzonePx = with(density) { 2.8.dp.toPx() }
		val currentOnSelect by rememberUpdatedState(onSelect)
		val currentClampedSelected by rememberUpdatedState(clampedSelected)
		val currentPerformHaptic by rememberUpdatedState(performHaptic)
		Box(
			modifier = Modifier
				.fillMaxWidth()
				.padding(6.dp)
				.pointerInput(itemCount, slotWidthPx, maxIndex, deadzonePx) {
					fun rubberBand(raw: Float): Float = when {
						raw < 0f -> -0.10f * tanh((-raw / 0.55f).toDouble()).toFloat()
						raw > maxIndex -> maxIndex + 0.10f * tanh(((raw - maxIndex) / 0.55f).toDouble()).toFloat()
						else -> raw
					}
					var anchorX = 0f
					var filteredX = 0f
					var prevFilteredX = 0f
					var prevTimeMs = 0L
					var dragStartRawTab = 0f
					var latestRawTab = 0f
					var smoothedVel = 0f
					var recentPeakVel = 0f
					var stopReboundJob: Job? = null
					var expandJob: Job? = null
					var stretchJob: Job? = null
					var releasePosJob: Job? = null
					var releaseShiftJob: Job? = null

					fun triggerStopBounce(peakVel: Float) {
						val kick = -(peakVel.coerceIn(-8f, 8f)) * 0.38f
						stretchJob?.cancel()
						stretchJob = scope.launch {
							stretchAnim.animateTo(
								targetValue = 0f,
								initialVelocity = kick,
								animationSpec = spring(dampingRatio = 0.60f, stiffness = 195f),
							)
							stretchAnim.snapTo(0f)
						}
					}

					fun computeDockShift(rawTab: Float): Float {
						val travelShift = tanh(((rawTab - dragStartRawTab) / 1.8).toDouble()).toFloat() * 4.5f
						val edgePush = when {
							rawTab < 0f -> -tanh((-rawTab / 0.55).toDouble()).toFloat() * 3.5f
							rawTab > maxIndex -> tanh(((rawTab - maxIndex) / 0.55).toDouble()).toFloat() * 3.5f
							else -> 0f
						}
						return (travelShift + edgePush).coerceIn(-7f, 7f)
					}

					detectHorizontalDragGestures(
						onDragStart = { startOffset ->
							stopReboundJob?.cancel()
							expandJob?.cancel()
							stretchJob?.cancel()
							releasePosJob?.cancel()
							releaseShiftJob?.cancel()
							val shiftPx = dockShiftAnim.value * density.density
							val unshiftedX = startOffset.x + shiftPx
							val rawStart = unshiftedX / slotWidthPx - 0.5f
							dragStartRawTab = rawStart
							latestRawTab = rawStart
							anchorX = unshiftedX
							filteredX = unshiftedX
							prevFilteredX = unshiftedX
							prevTimeMs = 0L
							smoothedVel = 0f
							recentPeakVel = 0f
							targetDragPos = rubberBand(rawStart)
							targetDockShiftDp = 0f
							isDragging = true
							lastDragTab = targetDragPos.roundToInt().coerceIn(0, itemCount - 1)
							expandJob = scope.launch {
								dragExpand.animateTo(
									targetValue = 1f,
									animationSpec = spring(dampingRatio = 0.74f, stiffness = 240f),
								)
							}
							currentPerformHaptic(UltraHaptic.GestureStart)
						},
						onHorizontalDrag = { change, _ ->
							change.consume()
							val shiftPx = dockShiftAnim.value * density.density
							val unshiftedX = change.position.x + shiftPx
							latestRawTab = unshiftedX / slotWidthPx - 0.5f
							// Ignore minuscule hand trembles inside deadzone
							if (abs(unshiftedX - anchorX) < deadzonePx) {
								smoothedVel *= 0.72f
								return@detectHorizontalDragGestures
							}
							anchorX = unshiftedX
							filteredX += (unshiftedX - filteredX) * 0.68f
							val rawTab = filteredX / slotWidthPx - 0.5f
							targetDragPos = rubberBand(rawTab)
							targetDockShiftDp = computeDockShift(rawTab)

							// Signed velocity in slots/second: right (>0) widens, left (<0) slims/elongates
							val nowMs = change.uptimeMillis
							if (prevTimeMs > 0L) {
								val dtSec = ((nowMs - prevTimeMs).coerceAtLeast(1L)) / 1000f
								val instVel = (filteredX - prevFilteredX) / slotWidthPx / dtSec
								smoothedVel = smoothedVel * 0.50f + instVel * 0.50f
							} else {
								smoothedVel = ((filteredX - prevFilteredX) / slotWidthPx) * 60f
							}
							prevFilteredX = filteredX
							prevTimeMs = nowMs

							if (abs(smoothedVel) > abs(recentPeakVel)) {
								recentPeakVel = smoothedVel
							}

							val signedLag = targetDragPos - bubblePosAnim.value
							if (abs(smoothedVel) > 0.85f || abs(signedLag) > 0.14f) {
								val targetStretch = (smoothedVel * 0.038f + signedLag * 0.18f).coerceIn(-0.22f, 0.24f)
								stretchJob?.cancel()
								stretchJob = scope.launch {
									stretchAnim.snapTo(stretchAnim.value + (targetStretch - stretchAnim.value) * 0.26f)
								}
							} else if (abs(recentPeakVel) > 1.4f && abs(smoothedVel) < 0.45f) {
								val peak = recentPeakVel
								recentPeakVel = 0f
								triggerStopBounce(peak)
							}

							// If finger stops moving suddenly while staying down, trigger opposite viscous rebound
							stopReboundJob?.cancel()
							stopReboundJob = scope.launch {
								delay(65L)
								val peak = recentPeakVel
								smoothedVel = 0f
								recentPeakVel = 0f
								if (abs(peak) > 1.3f) {
									triggerStopBounce(peak)
								} else if (abs(stretchAnim.value) > 0.01f) {
									stretchAnim.animateTo(0f, spring(dampingRatio = 0.62f, stiffness = 200f))
									stretchAnim.snapTo(0f)
								}
							}

							val hoveringTab = targetDragPos.roundToInt().coerceIn(0, itemCount - 1)
							if (hoveringTab != lastDragTab) {
								lastDragTab = hoveringTab
								currentPerformHaptic(UltraHaptic.Tick)
							}
						},
						onDragEnd = {
							stopReboundJob?.cancel()
							expandJob?.cancel()
							stretchJob?.cancel()
							val targetIndex = latestRawTab.roundToInt().coerceIn(0, itemCount - 1)
							val peak = if (abs(recentPeakVel) >= abs(smoothedVel)) recentPeakVel else smoothedVel
							targetDockShiftDp = 0f
							isDragging = false
							currentPerformHaptic(UltraHaptic.Confirm)
							releasePosJob = scope.launch {
								bubblePosAnim.animateTo(
									targetValue = targetIndex.toFloat(),
									animationSpec = spring(dampingRatio = 0.74f, stiffness = 225f),
								)
							}
							expandJob = scope.launch {
								dragExpand.animateTo(
									targetValue = 0f,
									animationSpec = spring(dampingRatio = 0.74f, stiffness = 240f),
								)
								dragExpand.snapTo(0f)
							}
							releaseShiftJob = scope.launch {
								dockShiftAnim.animateTo(
									targetValue = 0f,
									animationSpec = spring(dampingRatio = 0.74f, stiffness = 195f),
								)
								dockShiftAnim.snapTo(0f)
							}
							triggerStopBounce(if (abs(peak) > 0.4f) peak else sign(targetIndex - bubblePosAnim.value) * 1.4f)
							currentOnSelect(targetIndex)
						},
						onDragCancel = {
							stopReboundJob?.cancel()
							expandJob?.cancel()
							stretchJob?.cancel()
							val peak = if (abs(recentPeakVel) >= abs(smoothedVel)) recentPeakVel else smoothedVel
							targetDockShiftDp = 0f
							isDragging = false
							releasePosJob = scope.launch {
								bubblePosAnim.animateTo(
									targetValue = currentClampedSelected.toFloat(),
									animationSpec = spring(dampingRatio = 0.74f, stiffness = 225f),
								)
							}
							expandJob = scope.launch {
								dragExpand.animateTo(
									targetValue = 0f,
									animationSpec = spring(dampingRatio = 0.74f, stiffness = 240f),
								)
								dragExpand.snapTo(0f)
							}
							releaseShiftJob = scope.launch {
								dockShiftAnim.animateTo(
									targetValue = 0f,
									animationSpec = spring(dampingRatio = 0.74f, stiffness = 195f),
								)
								dockShiftAnim.snapTo(0f)
							}
							triggerStopBounce(if (abs(peak) > 0.4f) peak else 1.2f)
						},
					)
				}
		) {
			AnimatedContent(
				targetState = dockGroupKey to items,
				contentKey = { it.first },
				transitionSpec = {
					(fadeIn(tween(ultraDuration(220, speedScale), easing = FastOutSlowInEasing)) +
						scaleIn(ultraSmoothSpring(speedScale), initialScale = 0.78f)) togetherWith
						(fadeOut(tween(ultraDuration(140, speedScale))) +
							scaleOut(tween(ultraDuration(150, speedScale)), targetScale = 0.78f))
				},
				label = "dockItemsMorph",
				modifier = Modifier.fillMaxWidth(),
			) { (_, currentItems) ->
				val safeSelected = selectedIndex.coerceIn(0, (currentItems.size - 1).coerceAtLeast(0))
				Row(
					verticalAlignment = Alignment.CenterVertically,
					modifier = Modifier.fillMaxWidth(),
				) {
					currentItems.forEachIndexed { index, item ->
						val selected = index == safeSelected
						val targetTint = if (selected) {
							MiuixTheme.colorScheme.primary
						} else {
							UltraPalette.textSecondary(isDark)
						}
						val tint by animateColorAsState(
							targetValue = targetTint,
							animationSpec = ultraTween(baseMs = 220, speedScale = speedScale),
							label = "dockItemTint$index",
						)
						val iconScale by animateFloatAsState(
							targetValue = if (selected) 1.08f else 1f,
							animationSpec = ultraLiquidSpring(speedScale = speedScale),
							label = "dockItemIconScale$index",
						)
						val iconLift by animateFloatAsState(
							targetValue = if (selected) -1f else 0f,
							animationSpec = ultraSmoothSpring(speedScale = speedScale),
							label = "dockItemIconLift$index",
						)
						val itemInteraction = remember { MutableInteractionSource() }
						Column(
							horizontalAlignment = Alignment.CenterHorizontally,
							verticalArrangement = Arrangement.Center,
							modifier = Modifier
								.weight(1f)
								.height(50.dp)
								.ultraPressScale(itemInteraction, pressedScale = 0.94f)
								.clip(pillShape)
								.clickable(
									interactionSource = itemInteraction,
									indication = if (item.showPressHighlight) LocalIndication.current else null,
									onClick = {
										performHaptic(UltraHaptic.Tap)
										onSelect(index)
									},
								)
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
		}

		// Layer 2B: Borderless refractive Ultra Glass dragging selection lens floating ON TOP of dock & icons
		if (isGlassLensActive) {
			UltraDockDragLens(
				bubblePosAnim = bubblePosAnim,
				dragExpand = dragExpand,
				stretchAnim = stretchAnim,
				maxIndex = maxIndex,
				animatedSlotWidthPx = animatedSlotWidthPx,
				bubbleBackdrop = bubbleBackdrop,
				isDark = isDark,
			)
		}
	}
}

@Composable
private fun UltraDockDragLens(
	bubblePosAnim: Animatable<Float, *>,
	dragExpand: Animatable<Float, *>,
	stretchAnim: Animatable<Float, *>,
	maxIndex: Float,
	animatedSlotWidthPx: Float,
	bubbleBackdrop: Backdrop?,
	isDark: Boolean,
) {
	val density = LocalDensity.current
	val baseHPx = with(density) { 50.dp.toPx() }
	val padStartPx = with(density) { 6.dp.toPx() }
	val centerYPx = with(density) { 31.dp.toPx() }

	Box(
		modifier = Modifier
			.layout { measurable, _ ->
				val currentPos = bubblePosAnim.value.coerceIn(-0.10f, maxIndex + 0.10f)
				val expand = dragExpand.value.coerceIn(0f, 1.05f)
				val s = stretchAnim.value.coerceIn(-0.22f, 0.24f)
				val effScaleX = ((1f + 0.24f * expand) * (1f + s * 0.50f)).coerceIn(0.88f, 1.44f)
				val effScaleY = ((1f + 0.50f * expand) * (1f - s * 0.42f)).coerceIn(0.80f, 1.54f)
				val curW = (animatedSlotWidthPx * effScaleX).roundToInt().coerceAtLeast(1)
				val curH = (baseHPx * effScaleY).roundToInt().coerceAtLeast(1)
				val centerX = padStartPx + (currentPos + 0.5f) * animatedSlotWidthPx
				val leftPx = (centerX - curW * 0.5f).roundToInt()
				val topPx = (centerYPx - curH * 0.5f).roundToInt()
				val placeable = measurable.measure(Constraints.fixed(curW, curH))
				layout(0, 0) {
					placeable.placeWithLayer(leftPx, topPx) {
						alpha = dragExpand.value.coerceIn(0f, 1f)
					}
				}
			}
			.ultraLiquidGlass(
				backdrop = bubbleBackdrop,
				shape = CircleShape,
				blurRadius = 0.dp,
				refractionHeight = 8.dp,
				refractionAmount = 12.dp,
				chromaticAberration = true,
				isOverlay = false,
				tintColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.White.copy(alpha = 0.16f),
				enableShadow = false,
				reactive = false,
				allowTilt = false,
				externalPullX = (stretchAnim.value * 2.5f).coerceIn(-0.85f, 0.85f),
				liquidPhase = bubblePosAnim.value * 2.4f,
				liquidWobble = (abs(stretchAnim.value) * 3.0f).coerceIn(0f, 0.72f),
				fallbackColor = Color.White.copy(alpha = if (isDark) 0.14f else 0.34f),
			)
	)
}
