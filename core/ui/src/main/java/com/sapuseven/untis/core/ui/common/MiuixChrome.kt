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
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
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
	val glowSurfaceEnabled = LocalUltraGlowSurfaceEnabled.current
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
					if (glowSurfaceEnabled) {
						Modifier.ultraGlowGradientSurface(
							shape = shape,
							isPrimary = false,
							isDark = isDark,
							intensity = if (onClick != null) 0.92f else 0.68f,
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
	val glowSurfaceEnabled = LocalUltraGlowSurfaceEnabled.current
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
				fallbackColor = UltraPalette.raised(isDark).copy(alpha = 0.88f),
			)
			.then(
				if (glowSurfaceEnabled) {
					Modifier.ultraGlowGradientSurface(
						shape = CircleShape,
						isPrimary = false,
						isDark = isDark,
						intensity = 0.80f,
					)
				} else {
					Modifier
				}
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
 * Applies the luminous glass glaze (subtle vertical sheen + directional Fresnel edge glow)
 * inspired by the Free Rooms FAB across buttons, inputs, and interactive controls outside Settings.
 * Automatically becomes a no-op when [LocalUltraGlowSurfaceEnabled] is `false` (e.g. inside Settings).
 */
@Composable
fun Modifier.ultraGlowGradientSurface(
	shape: Shape = SquircleShape(14.dp),
	accentColor: Color = MiuixTheme.colorScheme.primary,
	isPrimary: Boolean = false,
	isDark: Boolean = LocalIsDarkTheme.current,
	enabled: Boolean = true,
	intensity: Float = 1f,
): Modifier {
	if (!LocalUltraGlowSurfaceEnabled.current) return this
	val resolvedAccent = if (accentColor == Color.Unspecified) MiuixTheme.colorScheme.primary else accentColor
	val factor = (if (enabled) 1f else 0.35f) * intensity.coerceIn(0f, 1.5f)
	return this.drawWithCache {
		val outline = shape.createOutline(size, layoutDirection, this)
		val clipShapePath = Path().apply { addOutline(outline) }
		val sheenBrush = when {
			isPrimary && isDark -> Brush.verticalGradient(
				colors = listOf(
					Color.White.copy(alpha = (0.24f * factor).coerceIn(0f, 0.45f)),
					resolvedAccent.copy(alpha = (0.08f * factor).coerceIn(0f, 0.25f)),
					Color.Black.copy(alpha = (0.14f * factor).coerceIn(0f, 0.30f)),
				)
			)
			isPrimary -> Brush.verticalGradient(
				colors = listOf(
					Color.White.copy(alpha = (0.30f * factor).coerceIn(0f, 0.50f)),
					Color.Transparent,
					Color.Black.copy(alpha = (0.08f * factor).coerceIn(0f, 0.20f)),
				)
			)
			isDark -> Brush.verticalGradient(
				colors = listOf(
					Color.White.copy(alpha = (0.10f * factor).coerceIn(0f, 0.25f)),
					resolvedAccent.copy(alpha = (0.045f * factor).coerceIn(0f, 0.14f)),
					Color.Transparent,
				)
			)
			else -> Brush.verticalGradient(
				colors = listOf(
					Color.White.copy(alpha = (0.36f * factor).coerceIn(0f, 0.55f)),
					resolvedAccent.copy(alpha = (0.03f * factor).coerceIn(0f, 0.12f)),
					Color.Black.copy(alpha = (0.03f * factor).coerceIn(0f, 0.10f)),
				)
			)
		}
		val diagonalRimBrush = when {
			isPrimary && isDark -> Brush.linearGradient(
				colors = listOf(
					Color.White.copy(alpha = (0.58f * factor).coerceIn(0f, 1f)),
					resolvedAccent.copy(alpha = (0.68f * factor).coerceIn(0f, 1f)),
					resolvedAccent.copy(alpha = (0.24f * factor).coerceIn(0f, 1f)),
				),
				start = Offset.Zero,
				end = Offset(size.width, size.height),
			)
			isDark -> Brush.linearGradient(
				colors = listOf(
					Color.White.copy(alpha = (0.34f * factor).coerceIn(0f, 1f)),
					resolvedAccent.copy(alpha = (0.34f * factor).coerceIn(0f, 1f)),
					Color.White.copy(alpha = (0.10f * factor).coerceIn(0f, 1f)),
				),
				start = Offset.Zero,
				end = Offset(size.width, size.height),
			)
			isPrimary -> Brush.linearGradient(
				colors = listOf(
					Color.White.copy(alpha = (0.48f * factor).coerceIn(0f, 1f)),
					resolvedAccent.copy(alpha = (0.42f * factor).coerceIn(0f, 1f)),
					Color.Black.copy(alpha = (0.14f * factor).coerceIn(0f, 1f)),
				),
				start = Offset.Zero,
				end = Offset(size.width, size.height),
			)
			else -> Brush.linearGradient(
				colors = listOf(
					Color.Black.copy(alpha = (0.14f * factor).coerceIn(0f, 1f)),
					resolvedAccent.copy(alpha = (0.28f * factor).coerceIn(0f, 1f)),
					Color.Black.copy(alpha = (0.07f * factor).coerceIn(0f, 1f)),
				),
				start = Offset.Zero,
				end = Offset(size.width, size.height),
			)
		}
		val bloomStrokeWidth = if (isPrimary) 2.6.dp.toPx() else 2.0.dp.toPx()
		val rimStrokeWidth = if (isPrimary) 1.15.dp.toPx() else 0.95.dp.toPx()
		val bloomColor = when {
			isPrimary && isDark -> resolvedAccent.copy(alpha = (0.28f * factor).coerceIn(0f, 1f))
			isPrimary -> resolvedAccent.copy(alpha = (0.13f * factor).coerceIn(0f, 1f))
			isDark -> resolvedAccent.copy(alpha = (0.16f * factor).coerceIn(0f, 1f))
			else -> resolvedAccent.copy(alpha = (0.08f * factor).coerceIn(0f, 1f))
		}
		onDrawWithContent {
			drawContent()
			clipPath(clipShapePath) {
				drawRect(brush = sheenBrush, size = size)
			}
			drawOutline(
				outline = outline,
				color = bloomColor,
				style = Stroke(width = bloomStrokeWidth),
			)
			drawOutline(
				outline = outline,
				brush = diagonalRimBrush,
				style = Stroke(width = rimStrokeWidth),
			)
		}
	}
}

/**
 * Adds a crisp directional glowing edge + subtle Free Rooms glaze to 2D buttons.
 * In dark mode renders an illuminated top-left specular rim + subtle outer bloom;
 * in light mode inverts to a realistic dark-tinted bevel + restrained accent rim.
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
	isDark = isDark,
	enabled = enabled,
	intensity = intensity,
)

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

	// Viscous liquid follower during drag: syrupy bubble lag + cohesive horizontal nav-bar glide
	LaunchedEffect(isDragging) {
		if (!isDragging) return@LaunchedEffect
		var pos = bubblePosAnim.value
		var vel = 0f
		var shift = dockShiftAnim.value
		var shiftVel = 0f
		var lastNanos = 0L
		val bubbleK = 135f
		val bubbleC = 19.5f
		val shiftK = 125f
		val shiftC = 19.0f

		while (isDragging) {
			withFrameNanos { frameNanos ->
				val dt = if (lastNanos == 0L) 0.016f else ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.032f)
				lastNanos = frameNanos

				val acc = bubbleK * (targetDragPos - pos) - bubbleC * vel
				vel += acc * dt
				pos += vel * dt

				val sAcc = shiftK * (targetDockShiftDp - shift) - shiftC * shiftVel
				shiftVel += sAcc * dt
				shift = (shift + shiftVel * dt).coerceIn(-12f, 12f)
			}
			bubblePosAnim.snapTo(pos)
			dockShiftAnim.snapTo(shift)
		}
	}

	LaunchedEffect(clampedSelected) {
		if (!isDragging) {
			val delta = clampedSelected.toFloat() - bubblePosAnim.value
			val distance = abs(delta)
			if (distance > 0.25f) {
				val dir = sign(delta)
				launch {
					dockShiftAnim.animateTo(
						targetValue = dir * 3.5f,
						animationSpec = tween(durationMillis = ultraDuration(140, speedScale)),
					)
					dockShiftAnim.animateTo(
						targetValue = 0f,
						animationSpec = spring(dampingRatio = 0.62f, stiffness = 160f),
					)
				}
				launch {
					stretchAnim.animateTo(
						targetValue = (distance * 0.11f).coerceIn(0.08f, 0.24f),
						animationSpec = tween(durationMillis = ultraDuration(150, speedScale)),
					)
					stretchAnim.animateTo(
						targetValue = 0f,
						initialVelocity = -(distance * 1.3f).coerceIn(1.2f, 2.8f),
						animationSpec = spring(dampingRatio = 0.44f, stiffness = 155f),
					)
				}
			}
			bubblePosAnim.animateTo(
				targetValue = clampedSelected.toFloat(),
				animationSpec = spring(dampingRatio = 0.64f, stiffness = 200f),
			)
		}
	}

	val density = LocalDensity.current

	BoxWithConstraints(
		modifier = modifier
			.graphicsLayer {
				// Move the whole Nav bar horizontally with the moving selector, with zero stretching
				translationX = dockShiftAnim.value.dp.toPx()
				scaleX = 1f
				scaleY = 1f
			}
	) {
		val itemCount = items.size.coerceAtLeast(1)
		val slotWidth = ((maxWidth - 12.dp) / itemCount).coerceAtLeast(1.dp)
		val slotWidthPx = with(density) { slotWidth.toPx() }.coerceAtLeast(1f)
		val maxIndex = (itemCount - 1).toFloat()

		// Layer 1: Dock glass shell — zero vertical or horizontal stretching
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
					fallbackColor = UltraPalette.card(isDark).copy(alpha = 0.96f),
				)
		)

		// Layer 2: Unclipped viscous selection bubble — expands OVER the nav bar when dragged,
		// gets thinner/slimmer when moved quickly left or right, rebounds oppositely on sudden stop,
		// and always returns elastically to its exact original pill shape (scale = 1f, 1f).
		Box(
			contentAlignment = Alignment.CenterStart,
			modifier = Modifier
				.matchParentSize()
				.padding(horizontal = 6.dp)
		) {
			Box(
				modifier = Modifier
					.width(slotWidth)
					.height(50.dp)
					.graphicsLayer {
						val currentPos = bubblePosAnim.value
						val clampedXPos = currentPos.coerceIn(-0.14f, maxIndex + 0.14f)
						val expand = dragExpand.value.coerceIn(0f, 1.15f)
						val s = stretchAnim.value.coerceIn(-0.34f, 0.36f)
						val baseScaleX = 1f + 0.14f * expand
						val baseScaleY = 1f + 0.44f * expand
						translationX = clampedXPos * slotWidthPx
						scaleX = (baseScaleX * (1f + s * 0.78f)).coerceIn(0.76f, 1.50f)
						scaleY = (baseScaleY * (1f - s * 0.65f)).coerceIn(0.66f, 1.54f)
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
						val borderColor = if (isDark) {
							Color.White.copy(alpha = 0.24f)
						} else {
							Color.Black.copy(alpha = 0.10f)
						}
						val outline = pillShape.createOutline(size, layoutDirection, this)
						onDrawBehind {
							drawOutline(outline = outline, brush = fillBrush)
							val expandAlpha = dragExpand.value.coerceIn(0f, 1f)
							if (expandAlpha > 0.02f) {
								drawOutline(
									outline = outline,
									color = borderColor.copy(alpha = borderColor.alpha * expandAlpha),
									style = Stroke(width = 1.dp.toPx()),
								)
							}
						}
					}
			)
		}

		// Layer 3: Tab icons, labels, and viscous horizontal bubble drag gesture
		Row(
			verticalAlignment = Alignment.CenterVertically,
			modifier = Modifier
				.fillMaxWidth()
				.padding(6.dp)
				.pointerInput(itemCount, slotWidthPx, maxIndex) {
					fun rubberBand(raw: Float): Float = when {
						raw < 0f -> -0.14f * tanh((-raw / 0.55f).toDouble()).toFloat()
						raw > maxIndex -> maxIndex + 0.14f * tanh(((raw - maxIndex) / 0.55f).toDouble()).toFloat()
						else -> raw
					}
					var prevUnshiftedX = 0f
					var prevTimeMs = 0L
					var dragStartRawTab = 0f
					var smoothedSpeed = 0f
					var recentPeakSpeed = 0f
					var stopReboundJob: Job? = null
					var expandJob: Job? = null
					var stretchJob: Job? = null
					var releasePosJob: Job? = null
					var releaseShiftJob: Job? = null

					fun triggerStopBounce(peakSpeed: Float) {
						val kick = -(peakSpeed.coerceIn(1.2f, 9f)) * 0.56f
						stretchJob?.cancel()
						stretchJob = scope.launch {
							stretchAnim.animateTo(
								targetValue = 0f,
								initialVelocity = kick,
								animationSpec = spring(dampingRatio = 0.44f, stiffness = 155f),
							)
						}
					}

					fun computeDockShift(rawTab: Float): Float {
						val travelShift = tanh(((rawTab - dragStartRawTab) / 1.7).toDouble()).toFloat() * 6.0f
						val edgePush = when {
							rawTab < 0f -> -tanh((-rawTab / 0.55).toDouble()).toFloat() * 5.0f
							rawTab > maxIndex -> tanh(((rawTab - maxIndex) / 0.55).toDouble()).toFloat() * 5.0f
							else -> 0f
						}
						return (travelShift + edgePush).coerceIn(-10f, 10f)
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
							prevUnshiftedX = unshiftedX
							prevTimeMs = 0L
							smoothedSpeed = 0f
							recentPeakSpeed = 0f
							targetDragPos = rubberBand(rawStart)
							targetDockShiftDp = 0f
							isDragging = true
							lastDragTab = targetDragPos.roundToInt().coerceIn(0, itemCount - 1)
							expandJob = scope.launch {
								dragExpand.animateTo(
									targetValue = 1f,
									animationSpec = spring(dampingRatio = 0.62f, stiffness = 210f),
								)
							}
							performHaptic(UltraHaptic.GestureStart)
						},
						onHorizontalDrag = { change, _ ->
							change.consume()
							val shiftPx = dockShiftAnim.value * density.density
							val unshiftedX = change.position.x + shiftPx
							val rawTab = unshiftedX / slotWidthPx - 0.5f
							targetDragPos = rubberBand(rawTab)
							targetDockShiftDp = computeDockShift(rawTab)

							// Instantaneous speed in slots/second for viscous left/right slimming + sudden stop bounce
							val nowMs = change.uptimeMillis
							if (prevTimeMs > 0L) {
								val dtSec = ((nowMs - prevTimeMs).coerceAtLeast(1L)) / 1000f
								val instSpeed = abs(unshiftedX - prevUnshiftedX) / slotWidthPx / dtSec
								smoothedSpeed = smoothedSpeed * 0.52f + instSpeed * 0.48f
							} else {
								smoothedSpeed = (abs(unshiftedX - prevUnshiftedX) / slotWidthPx) * 60f
							}
							prevUnshiftedX = unshiftedX
							prevTimeMs = nowMs

							if (smoothedSpeed > recentPeakSpeed) {
								recentPeakSpeed = smoothedSpeed
							}

							val lag = abs(targetDragPos - bubblePosAnim.value)
							if (smoothedSpeed > 0.9f || lag > 0.16f) {
								val targetStretch = (smoothedSpeed * 0.056f + lag * 0.28f).coerceIn(0f, 0.36f)
								stretchJob?.cancel()
								stretchJob = scope.launch {
									stretchAnim.snapTo(stretchAnim.value + (targetStretch - stretchAnim.value) * 0.28f)
								}
							} else if (recentPeakSpeed > 1.5f && smoothedSpeed < 0.45f) {
								val peak = recentPeakSpeed
								recentPeakSpeed = 0f
								triggerStopBounce(peak)
							}

							// If finger stops moving suddenly while staying down, trigger opposite viscous rebound
							stopReboundJob?.cancel()
							stopReboundJob = scope.launch {
								delay(65L)
								val peak = recentPeakSpeed
								smoothedSpeed = 0f
								recentPeakSpeed = 0f
								if (peak > 1.4f) {
									triggerStopBounce(peak)
								} else if (abs(stretchAnim.value) > 0.01f) {
									stretchAnim.animateTo(0f, spring(dampingRatio = 0.48f, stiffness = 175f))
								}
							}

							val hoveringTab = targetDragPos.roundToInt().coerceIn(0, itemCount - 1)
							if (hoveringTab != lastDragTab) {
								lastDragTab = hoveringTab
								performHaptic(UltraHaptic.Tick)
							}
						},
						onDragEnd = {
							stopReboundJob?.cancel()
							expandJob?.cancel()
							stretchJob?.cancel()
							val targetIndex = targetDragPos.roundToInt().coerceIn(0, itemCount - 1)
							val peak = maxOf(recentPeakSpeed, smoothedSpeed)
							targetDockShiftDp = 0f
							isDragging = false
							performHaptic(UltraHaptic.Confirm)
							releasePosJob = scope.launch {
								bubblePosAnim.animateTo(
									targetValue = targetIndex.toFloat(),
									animationSpec = spring(dampingRatio = 0.62f, stiffness = 195f),
								)
							}
							expandJob = scope.launch {
								dragExpand.animateTo(
									targetValue = 0f,
									animationSpec = spring(dampingRatio = 0.56f, stiffness = 185f),
								)
							}
							releaseShiftJob = scope.launch {
								dockShiftAnim.animateTo(
									targetValue = 0f,
									animationSpec = spring(dampingRatio = 0.60f, stiffness = 165f),
								)
							}
							triggerStopBounce(maxOf(peak, 1.8f))
							onSelect(targetIndex)
						},
						onDragCancel = {
							stopReboundJob?.cancel()
							expandJob?.cancel()
							stretchJob?.cancel()
							val peak = maxOf(recentPeakSpeed, smoothedSpeed)
							targetDockShiftDp = 0f
							isDragging = false
							releasePosJob = scope.launch {
								bubblePosAnim.animateTo(
									targetValue = clampedSelected.toFloat(),
									animationSpec = spring(dampingRatio = 0.62f, stiffness = 195f),
								)
							}
							expandJob = scope.launch {
								dragExpand.animateTo(
									targetValue = 0f,
									animationSpec = spring(dampingRatio = 0.56f, stiffness = 185f),
								)
							}
							releaseShiftJob = scope.launch {
								dockShiftAnim.animateTo(
									targetValue = 0f,
									animationSpec = spring(dampingRatio = 0.60f, stiffness = 165f),
								)
							}
							triggerStopBounce(maxOf(peak, 1.6f))
						},
					)
				}
		) {
			items.forEachIndexed { index, item ->
				val selected = index == clampedSelected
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
