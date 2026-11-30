package com.sapuseven.untis.core.ui.common

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.ColorUtils
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.branding.LocalIsOledTheme
import com.sapuseven.untis.core.ui.glass.Backdrop
import com.sapuseven.untis.core.ui.glass.LocalBackdrop as GlassLocalBackdrop
import com.sapuseven.untis.core.ui.glass.LocalLiquidGlassConfig
import com.sapuseven.untis.core.ui.glass.layerBackdrop
import com.sapuseven.untis.core.ui.glass.rememberLayerBackdrop
import com.sapuseven.untis.core.ui.glass.ultraFrostedBar
import com.sapuseven.untis.core.ui.glass.ultraLiquidGlass
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.FabPosition
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.basic.ScrollBehavior
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.ToolbarPosition
import top.yukonga.miuix.kmp.squircle.SquircleDefaults
import top.yukonga.miuix.kmp.squircle.addSquircleRect
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.tanh

val LocalBackdrop = GlassLocalBackdrop

typealias EdgeSpecular = com.sapuseven.untis.core.ui.glass.EdgeSpecular

/**
 * Swiss-timetable & graphite / OLED-black / warm-paper neutral ramp.
 * All tokens react live to both dark mode and true `#000000` OLED mode.
 */
object UltraPalette {
	@Composable
	fun canvas(isDark: Boolean, isOled: Boolean = LocalIsOledTheme.current): Color = when {
		isDark && isOled -> Color.Black
		isDark -> Color(0xFF121214)
		else -> Color(0xFFF6F6F3)
	}

	@Composable
	fun rail(isDark: Boolean, isOled: Boolean = LocalIsOledTheme.current): Color = when {
		isDark && isOled -> Color.Black
		isDark -> Color(0xFF0E0E10)
		else -> Color(0xFFEFEFEC)
	}

	@Composable
	fun card(isDark: Boolean, isOled: Boolean = LocalIsOledTheme.current): Color = when {
		isDark && isOled -> Color(0xFF0C0C0F)
		isDark -> Color(0xFF1A1A1E)
		else -> Color(0xFFFFFFFF)
	}

	@Composable
	fun raised(isDark: Boolean, isOled: Boolean = LocalIsOledTheme.current): Color = when {
		isDark && isOled -> Color(0xFF16161C)
		isDark -> Color(0xFF242429)
		else -> Color(0xFFECECE8)
	}

	@Composable
	fun hairline(isDark: Boolean, isOled: Boolean = LocalIsOledTheme.current): Color = when {
		isDark && isOled -> Color.White.copy(alpha = 0.11f)
		isDark -> Color.White.copy(alpha = 0.08f)
		else -> Color.Black.copy(alpha = 0.08f)
	}

	@Composable
	fun textPrimary(isDark: Boolean): Color {
		val target = if (isDark) Color(0xFFEFEFF2) else Color(0xFF161618)
		val speedScale = LocalAnimationSpeedScale.current
		val animated by animateColorAsState(
			targetValue = target,
			animationSpec = tween(durationMillis = ultraDuration(260, speedScale), easing = FastOutSlowInEasing),
			label = "ultraTextPrimary",
		)
		return animated
	}

	@Composable
	fun textSecondary(isDark: Boolean): Color {
		val target = if (isDark) Color(0xFFA8A8B2) else Color(0xFF4E4E56)
		val speedScale = LocalAnimationSpeedScale.current
		val animated by animateColorAsState(
			targetValue = target,
			animationSpec = tween(durationMillis = ultraDuration(260, speedScale), easing = FastOutSlowInEasing),
			label = "ultraTextSecondary",
		)
		return animated
	}

	@Composable
	fun textMuted(isDark: Boolean): Color {
		val target = if (isDark) Color(0xFF83838D) else Color(0xFF6B6B74)
		val speedScale = LocalAnimationSpeedScale.current
		val animated by animateColorAsState(
			targetValue = target,
			animationSpec = tween(durationMillis = ultraDuration(260, speedScale), easing = FastOutSlowInEasing),
			label = "ultraTextMuted",
		)
		return animated
	}

	/**
	 * Guarantees readable contrast against [background] (composited over [surface]) so text
	 * never becomes unreadable or dark-on-dark / light-on-light.
	 */
	fun ensureReadableTextColor(
		preferred: Color? = null,
		background: Color,
		surface: Color,
	): Color {
		val opaqueSurface = surface.copy(alpha = 1f)
		val resolvedBg = if (background == Color.Transparent) {
			opaqueSurface
		} else {
			background.compositeOver(opaqueSurface)
		}
		val bgArgb = resolvedBg.toArgb()
		if (preferred != null && preferred != Color.Unspecified) {
			val preferredArgb = preferred.copy(alpha = 1f).toArgb()
			if (ColorUtils.calculateContrast(preferredArgb, bgArgb) >= 4.5) {
				return preferred.copy(alpha = 1f)
			}
		}
		val darkInk = Color(0xFF141414)
		val lightInk = Color.White
		val darkContrast = ColorUtils.calculateContrast(darkInk.toArgb(), bgArgb)
		val lightContrast = ColorUtils.calculateContrast(lightInk.toArgb(), bgArgb)
		return if (darkContrast >= lightContrast) darkInk else lightInk
	}
}

@Composable
fun Modifier.ultraPressScale(
	interactionSource: MutableInteractionSource,
	pressedScale: Float = 0.96f,
): Modifier {
	val pressed by interactionSource.collectIsPressedAsState()
	val speedScale = LocalAnimationSpeedScale.current
	val scale by animateFloatAsState(
		targetValue = if (pressed) pressedScale else 1f,
		animationSpec = ultraSpring(dampingRatio = 0.55f, baseStiffness = 520f, speedScale = speedScale),
		label = "ultraPressBounce",
	)
	return this.graphicsLayer {
		scaleX = scale
		scaleY = scale
	}
}

fun Modifier.ultraEntrance(
	index: Int = 0,
	distance: Dp = 12.dp,
): Modifier = composed {
	val progress = remember { Animatable(0f) }
	val distPx = with(LocalDensity.current) { distance.toPx() }
	val speedScale = LocalAnimationSpeedScale.current
	LaunchedEffect(Unit) {
		if (index > 0) {
			kotlinx.coroutines.delay((index * ultraDuration(30, speedScale).toLong()).coerceAtMost(280L))
		}
		progress.animateTo(
			targetValue = 1f,
			animationSpec = ultraSpring(dampingRatio = 0.82f, baseStiffness = 360f, speedScale = speedScale),
		)
	}
	graphicsLayer {
		val p = progress.value
		alpha = p.coerceIn(0f, 1f)
		translationY = (1f - p) * distPx
		val s = 0.985f + 0.015f * p
		scaleX = s
		scaleY = s
	}
}

fun Modifier.ultraPressBounce(
	pressedScale: Float = 0.96f,
	haptic: UltraHaptic? = UltraHaptic.Tap,
	shape: Shape? = null,
	onClick: (() -> Unit)? = null,
): Modifier = composed {
	val performHaptic = rememberUltraHaptics()
	val interactionSource = remember { MutableInteractionSource() }
	this
		.ultraPressScale(interactionSource, pressedScale)
		.then(if (shape != null) Modifier.clip(shape) else Modifier)
		.then(
			if (onClick != null) {
				Modifier.clickable(
					interactionSource = interactionSource,
					indication = LocalIndication.current,
					onClick = {
						if (haptic != null) performHaptic(haptic)
						onClick()
					},
				)
			} else {
				Modifier
			}
		)
}

@Stable
internal class UltraOverlayEntry(
	val key: Any,
	initialContent: @Composable () -> Unit,
) {
	var content: @Composable () -> Unit = initialContent
}

@Stable
class UltraOverlayController {
	internal val entries = mutableStateListOf<UltraOverlayEntry>()

	internal fun register(key: Any, content: @Composable () -> Unit) {
		val existing = entries.firstOrNull { it.key == key }
		if (existing != null) {
			existing.content = content
		} else {
			entries.add(UltraOverlayEntry(key, content))
		}
	}

	internal fun unregister(key: Any) {
		entries.removeAll { it.key == key }
	}
}

val LocalUltraOverlayHost = compositionLocalOf<UltraOverlayController?> { null }

/**
 * Hosts modals/sheets in the same window ABOVE the [LayerBackdrop] scene so Liquid Glass sheets
 * and dialogs sample the underlying screen at 1:1 coordinates without Miuix's crashing NavigationBackHandler.
 */
@Composable
fun UltraOverlayHost(
	modifier: Modifier = Modifier,
	content: @Composable () -> Unit,
) {
	val controller = remember { UltraOverlayController() }
	CompositionLocalProvider(LocalUltraOverlayHost provides controller) {
		Box(modifier = modifier.fillMaxSize()) {
			content()
			controller.entries.forEach { entry ->
				key(entry.key) {
					entry.content()
				}
			}
		}
	}
}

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
	val shape = remember(cornerRadius) { SquircleShape(cornerRadius) }
	val bg = backgroundColor ?: UltraPalette.card(isDark)
	val border = UltraPalette.hairline(isDark)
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
	var isDragging by remember { mutableStateOf(false) }
	var dragPos by remember { mutableFloatStateOf(clampedSelected.toFloat()) }
	var lastDragTab by remember { mutableIntStateOf(clampedSelected) }

	LaunchedEffect(clampedSelected) {
		if (!isDragging) {
			animPos.animateTo(
				targetValue = clampedSelected.toFloat(),
				animationSpec = ultraSpring(
					dampingRatio = 0.74f,
					baseStiffness = 340f,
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
	val isMoving = isDragging || travelDelta > 0.04f
	val liftProgress by animateFloatAsState(
		targetValue = if (isMoving) 1f else 0f,
		animationSpec = ultraSpring(dampingRatio = 0.68f, baseStiffness = 480f, speedScale = speedScale),
		label = "dockPillLift",
	)
	val velocitySquash = (abs(animPos.velocity) * 0.042f).coerceIn(0f, 0.18f)
	val pillScaleX = 1f + velocitySquash + 0.04f * liftProgress + overscroll * 0.25f
	val pillScaleY = (1f - velocitySquash * 0.65f - overscroll * 0.18f + 0.08f * liftProgress).coerceAtLeast(0.84f)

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
			.ultraLiquidGlass(
				backdrop = backdrop,
				shape = dockShape,
				refractionHeight = 22.dp,
				refractionAmount = 34.dp,
				chromaticAberration = true,
				reactiveStrength = 1.0f,
				fallbackColor = UltraPalette.card(isDark).copy(alpha = 0.96f),
			)
			.padding(6.dp)
	) {
		val itemCount = items.size.coerceAtLeast(1)
		val slotWidth = maxWidth / itemCount
		val pillWidth = slotWidth.coerceAtLeast(1.dp)
		val density = LocalDensity.current
		val slotWidthPx = with(density) { slotWidth.toPx() }.coerceAtLeast(1f)
		val maxIndex = (itemCount - 1).toFloat()

		Box(
			modifier = Modifier
				.offset(x = slotWidth * currentPos.coerceIn(-0.18f, maxIndex + 0.18f))
				.width(pillWidth)
				.height(50.dp)
				.graphicsLayer {
					scaleX = pillScaleX
					scaleY = pillScaleY
					translationY = -2.dp.toPx() * liftProgress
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
						raw < 0f -> -0.22f * tanh((-raw / 0.65f).toDouble()).toFloat()
						raw > maxIndex -> maxIndex + 0.22f * tanh(((raw - maxIndex) / 0.65f).toDouble()).toFloat()
						else -> raw
					}
					detectHorizontalDragGestures(
						onDragStart = { startOffset ->
							isDragging = true
							dragPos = rubberBand(startOffset.x / slotWidthPx - 0.5f)
							lastDragTab = dragPos.roundToInt().coerceIn(0, itemCount - 1)
							performHaptic(UltraHaptic.GestureStart)
						},
						onHorizontalDrag = { change, _ ->
							change.consume()
							dragPos = rubberBand(change.position.x / slotWidthPx - 0.5f)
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
									animationSpec = spring(dampingRatio = 0.74f, stiffness = 340f),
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
									animationSpec = spring(dampingRatio = 0.74f, stiffness = 340f),
								)
							}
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

@Composable
fun UltraDialog(
	show: Boolean,
	onDismissRequest: (() -> Unit)? = null,
	modifier: Modifier = Modifier,
	title: String? = null,
	summary: String? = null,
	insideMargin: DpSize = DpSize(20.dp, 20.dp),
	outsideMargin: DpSize = DpSize(20.dp, 24.dp),
	maxWidth: Dp = 400.dp,
	content: @Composable () -> Unit,
) {
	val overlayHost = LocalUltraOverlayHost.current
	val overlayKey = remember { Any() }
	val visibleState = remember { MutableTransitionState(false) }

	LaunchedEffect(show) {
		visibleState.targetState = show
	}

	val isActive = show || visibleState.currentState || !visibleState.isIdle
	if (!isActive) return

	val isDark = LocalIsDarkTheme.current
	val isOled = LocalIsOledTheme.current
	val speedScale = LocalAnimationSpeedScale.current
	val backdrop = if (overlayHost != null) LocalBackdrop.current else null
	val deviceCorners = rememberDeviceCornerRadii()
	val cornerRadius = deviceCorners.concentricBottomRadius(14.dp, min = 26.dp, max = 36.dp)
	val dialogShape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
	val scrimColor = Color.Black.copy(alpha = if (isDark && isOled) 0.68f else if (isDark) 0.54f else 0.32f)

	val overlayContent: @Composable () -> Unit = {
		BackHandler(enabled = show && onDismissRequest != null) {
			onDismissRequest?.invoke()
		}
		Box(modifier = Modifier.fillMaxSize()) {
			AnimatedVisibility(
				visibleState = visibleState,
				enter = fadeIn(tween(ultraDuration(200, speedScale))),
				exit = fadeOut(tween(ultraDuration(150, speedScale))),
			) {
				Box(
					modifier = Modifier
						.fillMaxSize()
						.background(scrimColor)
						.clickable(
							interactionSource = remember { MutableInteractionSource() },
							indication = null,
						) { onDismissRequest?.invoke() }
				)
			}

			AnimatedVisibility(
				visibleState = visibleState,
				enter = fadeIn(tween(ultraDuration(180, speedScale))) + scaleIn(
					initialScale = 0.88f,
					animationSpec = ultraSpring(dampingRatio = 0.72f, baseStiffness = 420f, speedScale = speedScale),
				),
				exit = fadeOut(tween(ultraDuration(140, speedScale))) + scaleOut(
					targetScale = 0.90f,
					animationSpec = tween(ultraDuration(140, speedScale)),
				),
				modifier = Modifier.align(Alignment.Center),
			) {
				Column(
					modifier = modifier
						.padding(horizontal = outsideMargin.width, vertical = outsideMargin.height)
						.widthIn(max = maxWidth)
						.fillMaxWidth()
						.ultraLiquidGlass(
							backdrop = backdrop,
							shape = dialogShape,
							blurRadius = 14.dp,
							refractionHeight = 22.dp,
							refractionAmount = 26.dp,
							chromaticAberration = true,
							isOverlay = true,
							reactiveStrength = 0.65f,
							fallbackColor = UltraPalette.card(isDark).copy(alpha = 0.96f),
						)
						.clickable(
							interactionSource = remember { MutableInteractionSource() },
							indication = null,
						) {}
						.padding(horizontal = insideMargin.width, vertical = insideMargin.height)
				) {
					CompositionLocalProvider(LocalContentColor provides UltraPalette.textPrimary(isDark)) {
						if (!title.isNullOrBlank()) {
							Text(
								text = title,
								fontSize = 18.sp,
								fontWeight = FontWeight.SemiBold,
								color = UltraPalette.textPrimary(isDark),
								textAlign = TextAlign.Center,
								modifier = Modifier
									.fillMaxWidth()
									.padding(bottom = if (summary.isNullOrBlank()) 12.dp else 6.dp)
							)
						}
						if (!summary.isNullOrBlank()) {
							Text(
								text = summary,
								fontSize = 14.sp,
								color = UltraPalette.textSecondary(isDark),
								textAlign = TextAlign.Center,
								modifier = Modifier
									.fillMaxWidth()
									.padding(bottom = 14.dp)
							)
						}
						content()
					}
				}
			}
		}
	}

	if (overlayHost != null) {
		SideEffect {
			overlayHost.register(overlayKey, overlayContent)
		}
		DisposableEffect(overlayHost, overlayKey) {
			onDispose { overlayHost.unregister(overlayKey) }
		}
	} else {
		Dialog(
			onDismissRequest = { onDismissRequest?.invoke() },
			properties = DialogProperties(
				usePlatformDefaultWidth = false,
				dismissOnBackPress = onDismissRequest != null,
				dismissOnClickOutside = onDismissRequest != null,
			),
		) {
			overlayContent()
		}
	}
}

@Composable
fun UltraBottomSheet(
	show: Boolean,
	onDismissRequest: (() -> Unit)? = null,
	modifier: Modifier = Modifier,
	title: String? = null,
	startAction: @Composable (() -> Unit)? = null,
	endAction: @Composable (() -> Unit)? = null,
	insideMargin: DpSize = DpSize(16.dp, 8.dp),
	allowDismiss: Boolean = true,
	content: @Composable () -> Unit,
) {
	val overlayHost = LocalUltraOverlayHost.current
	val overlayKey = remember { Any() }
	val visibleState = remember { MutableTransitionState(false) }

	LaunchedEffect(show) {
		visibleState.targetState = show
	}

	val isActive = show || visibleState.currentState || !visibleState.isIdle
	if (!isActive) return

	val isDark = LocalIsDarkTheme.current
	val isOled = LocalIsOledTheme.current
	val speedScale = LocalAnimationSpeedScale.current
	val backdrop = if (overlayHost != null) LocalBackdrop.current else null
	val deviceCorners = rememberDeviceCornerRadii()
	val useFloatingBezel = deviceCorners.hasRoundedDisplay
	val bottomCorner = if (useFloatingBezel) deviceCorners.concentricBottomRadius(10.dp, min = 24.dp, max = 40.dp) else 0.dp
	val sheetShape = remember(useFloatingBezel, bottomCorner) {
		RoundedCornerShape(
			topStart = 30.dp,
			topEnd = 30.dp,
			bottomStart = bottomCorner,
			bottomEnd = bottomCorner,
		)
	}
	val scrimColor = Color.Black.copy(alpha = if (isDark && isOled) 0.68f else if (isDark) 0.54f else 0.32f)
	val maxSheetHeight = (LocalConfiguration.current.screenHeightDp.dp * 0.86f).coerceAtLeast(240.dp)
	val density = LocalDensity.current
	val dismissThresholdPx = with(density) { 96.dp.toPx() }
	val performHaptic = rememberUltraHaptics()
	val scope = rememberCoroutineScope()
	val dragOffset = remember { Animatable(0f) }
	var crossedDismissThreshold by remember { mutableStateOf(false) }

	LaunchedEffect(show) {
		if (show) {
			dragOffset.snapTo(0f)
			crossedDismissThreshold = false
			performHaptic(UltraHaptic.Tap)
		}
	}

	val overlayContent: @Composable () -> Unit = {
		BackHandler(enabled = show && allowDismiss) {
			onDismissRequest?.invoke()
		}
		Box(modifier = Modifier.fillMaxSize()) {
			AnimatedVisibility(
				visibleState = visibleState,
				enter = fadeIn(tween(ultraDuration(220, speedScale))),
				exit = fadeOut(tween(ultraDuration(180, speedScale))),
			) {
				Box(
					modifier = Modifier
						.fillMaxSize()
						.background(scrimColor)
						.clickable(
							interactionSource = remember { MutableInteractionSource() },
							indication = null,
						) {
							if (allowDismiss) onDismissRequest?.invoke()
						}
				)
			}

			AnimatedVisibility(
				visibleState = visibleState,
				enter = slideInVertically(
					initialOffsetY = { it },
					animationSpec = ultraSpring(dampingRatio = 0.82f, baseStiffness = 380f, speedScale = speedScale),
				) + fadeIn(tween(ultraDuration(180, speedScale))),
				exit = slideOutVertically(
					targetOffsetY = { it },
					animationSpec = ultraSpring(dampingRatio = 0.90f, baseStiffness = 460f, speedScale = speedScale),
				) + fadeOut(tween(ultraDuration(150, speedScale))),
				modifier = Modifier
					.align(Alignment.BottomCenter)
					.then(
						if (useFloatingBezel) {
							Modifier
								.navigationBarsPadding()
								.padding(horizontal = 10.dp, vertical = 10.dp)
						} else {
							Modifier
						}
					),
			) {
				Column(
					modifier = modifier
						.offset { IntOffset(0, dragOffset.value.roundToInt().coerceAtLeast(0)) }
						.widthIn(max = 560.dp)
						.fillMaxWidth()
						.heightIn(max = maxSheetHeight)
						.imePadding()
						.ultraLiquidGlass(
							backdrop = backdrop,
							shape = sheetShape,
							blurRadius = 14.dp,
							refractionHeight = 24.dp,
							refractionAmount = 28.dp,
							chromaticAberration = true,
							isOverlay = true,
							reactiveStrength = 0.55f,
							fallbackColor = UltraPalette.card(isDark).copy(alpha = 0.96f),
						)
						.clickable(
							interactionSource = remember { MutableInteractionSource() },
							indication = null,
						) {}
				) {
					Column(
						horizontalAlignment = Alignment.CenterHorizontally,
						modifier = Modifier
							.fillMaxWidth()
							.then(
								if (allowDismiss) {
									Modifier.pointerInput(Unit) {
										detectVerticalDragGestures(
											onVerticalDrag = { _, delta ->
												scope.launch {
													val next = (dragOffset.value + delta).coerceAtLeast(0f)
													val nowCrossed = next >= dismissThresholdPx
													if (nowCrossed != crossedDismissThreshold) {
														crossedDismissThreshold = nowCrossed
														performHaptic(UltraHaptic.Tick)
													}
													dragOffset.snapTo(next)
												}
											},
											onDragEnd = {
												scope.launch {
													if (dragOffset.value >= dismissThresholdPx) {
														onDismissRequest?.invoke()
													} else {
														dragOffset.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = 400f))
													}
												}
											},
											onDragCancel = {
												scope.launch {
													dragOffset.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = 400f))
												}
											},
										)
									}
								} else {
									Modifier
								}
							)
							.padding(top = 10.dp)
					) {
						Box(
							modifier = Modifier
								.width(38.dp)
								.height(4.dp)
								.clip(CircleShape)
								.background(UltraPalette.textMuted(isDark).copy(alpha = 0.44f))
						)

						if (title != null || startAction != null || endAction != null) {
							Box(
								modifier = Modifier
									.fillMaxWidth()
									.padding(horizontal = 16.dp, vertical = 8.dp)
							) {
								if (startAction != null) {
									Box(modifier = Modifier.align(Alignment.CenterStart)) {
										startAction()
									}
								}
								if (!title.isNullOrBlank()) {
									Text(
										text = title,
										fontSize = 18.sp,
										fontWeight = FontWeight.SemiBold,
										color = UltraPalette.textPrimary(isDark),
										maxLines = 1,
										overflow = TextOverflow.Ellipsis,
										textAlign = TextAlign.Center,
										modifier = Modifier
											.align(Alignment.Center)
											.padding(horizontal = 44.dp)
									)
								}
								if (endAction != null) {
									Box(modifier = Modifier.align(Alignment.CenterEnd)) {
										endAction()
									}
								}
							}
						} else {
							Spacer(Modifier.height(8.dp))
						}
					}

					Box(
						modifier = Modifier
							.fillMaxWidth()
							.padding(horizontal = insideMargin.width, vertical = insideMargin.height)
					) {
						CompositionLocalProvider(LocalContentColor provides UltraPalette.textPrimary(isDark)) {
							content()
						}
					}
				}
			}
		}
	}

	if (overlayHost != null) {
		SideEffect {
			overlayHost.register(overlayKey, overlayContent)
		}
		DisposableEffect(overlayHost, overlayKey) {
			onDispose { overlayHost.unregister(overlayKey) }
		}
	} else {
		Dialog(
			onDismissRequest = { if (allowDismiss) onDismissRequest?.invoke() },
			properties = DialogProperties(
				usePlatformDefaultWidth = false,
				dismissOnBackPress = allowDismiss,
				dismissOnClickOutside = allowDismiss,
			),
		) {
			overlayContent()
		}
	}
}

fun Modifier.ultraShimmer(
	visible: Boolean,
	cornerRadius: Dp = 10.dp,
): Modifier = if (!visible) {
	this
} else {
	composed {
		val transition = rememberInfiniteTransition(label = "ultraShimmer")
		val alpha by transition.animateFloat(
			initialValue = 0.25f,
			targetValue = 0.55f,
			animationSpec = infiniteRepeatable(
				animation = tween(durationMillis = 900),
				repeatMode = RepeatMode.Reverse,
			),
			label = "ultraShimmerAlpha",
		)
		this
			.clip(RoundedCornerShape(cornerRadius))
			.background(MiuixTheme.colorScheme.surfaceContainerHighest.copy(alpha = alpha))
	}
}

class SquircleShape(
	private val cornerRadius: Dp,
	private val extension: Float = SquircleDefaults.Extension,
) : Shape {
	override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
		if (!size.width.isFinite() || !size.height.isFinite() || size.width <= 0f || size.height <= 0f) {
			return Outline.Rectangle(androidx.compose.ui.geometry.Rect.Zero)
		}
		val clampedRadius = with(density) { cornerRadius.toPx() }.coerceIn(0f, minOf(size.width, size.height) / 2f)
		val path = Path().apply {
			addSquircleRect(
				width = size.width,
				height = size.height,
				cornerRadius = clampedRadius,
				extension = extension,
			)
		}
		return Outline.Generic(path)
	}
}
