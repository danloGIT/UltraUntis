package com.sapuseven.untis.feature.settings.fragments

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.AmbientGlassCanvas
import com.sapuseven.untis.core.ui.common.LocalAnimationSpeedScale
import com.sapuseven.untis.core.ui.common.UltraGlassIconButton
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.ultraDuration
import com.sapuseven.untis.core.ui.common.ultraSpring
import com.sapuseven.untis.core.ui.common.UltraIcon
import com.sapuseven.untis.core.ui.common.UltraTheme
import com.sapuseven.untis.core.ui.common.UltraText
import com.sapuseven.untis.core.ui.common.UltraIcons
import kotlin.math.abs

private val MANIFESTO_PARAGRAPHS = listOf(
	"Code is the invisible architecture of modern life, dictating how we communicate, work, and perceive reality.",
	"When this foundational logic is locked behind proprietary walls, users are reduced to tenants in their own digital homes.",
	"Open-source software flips this dynamic by treating source code as shared human knowledge rather than a hoarded commodity.",
	"At its heart, coding in the open is an exercise in practical freedom: the liberty to inspect how a tool works, modify it to fit your needs, and share those improvements with the world.",
	"This transparency creates a culture of radical trust, where security is forged through collective scrutiny rather than secrecy.",
	"By removing financial and legal gatekeepers, open source ensures that a curious teenager with a laptop has access to the same industrial-grade tools as a tech giant.",
	"Ultimately, open-source coding proves that when we build together without borders, freedom isn't just an abstract ideal\u2014it is something we can compile, run, and pass on.",
)

@Composable
internal fun AboutEasterEggOverlay(
	show: Boolean,
	onDismiss: () -> Unit,
) {
	val visibleState = remember { MutableTransitionState(false) }
	LaunchedEffect(show) {
		visibleState.targetState = show
	}
	if (!show && !visibleState.currentState && visibleState.isIdle) return

	val isDark = LocalIsDarkTheme.current
	val speedScale = LocalAnimationSpeedScale.current
	val listState = rememberLazyListState()
	val density = LocalDensity.current

	Dialog(
		onDismissRequest = onDismiss,
		properties = DialogProperties(
			usePlatformDefaultWidth = false,
			decorFitsSystemWindows = false,
		),
	) {
		BackHandler(enabled = show) {
			onDismiss()
		}
		AnimatedVisibility(
			visibleState = visibleState,
			enter = fadeIn(tween(ultraDuration(360, speedScale), easing = FastOutSlowInEasing)) +
				scaleIn(
					initialScale = 0.96f,
					animationSpec = ultraSpring(dampingRatio = 0.85f, baseStiffness = 300f, speedScale = speedScale),
				),
			exit = fadeOut(tween(ultraDuration(240, speedScale), easing = FastOutSlowInEasing)) +
				scaleOut(targetScale = 0.97f, animationSpec = tween(ultraDuration(220, speedScale))),
		) {
			BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
				val viewportHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(1f)
				val focalY = viewportHeightPx * 0.46f
				val maxDistPx = (viewportHeightPx * 0.36f).coerceAtLeast(1f)
				val canvasBg = UltraPalette.canvas(isDark)

				AmbientGlassCanvas(modifier = Modifier.fillMaxSize())

				LazyColumn(
					state = listState,
					contentPadding = PaddingValues(
						start = 28.dp,
						end = 28.dp,
						top = maxHeight * 0.34f,
						bottom = maxHeight * 0.42f,
					),
					verticalArrangement = Arrangement.spacedBy(42.dp),
					modifier = Modifier.fillMaxSize(),
				) {
					itemsIndexed(
						items = MANIFESTO_PARAGRAPHS,
						key = { index, _ -> "essay_$index" },
					) { _, paragraph ->
						ScrollFocusContainer(
							focalY = focalY,
							maxDistPx = maxDistPx,
						) { _ ->
							UltraText(
								text = paragraph,
								fontSize = 19.sp,
								lineHeight = 30.sp,
								fontWeight = FontWeight.Normal,
								letterSpacing = 0.15.sp,
								color = UltraPalette.textPrimary(isDark),
							)
						}
					}

					item(key = "calligraphy_signature") {
						ScrollFocusContainer(
							focalY = focalY,
							maxDistPx = maxDistPx,
						) { normalizedDistance ->
							CalligraphySignatureBlock(
								isInFocus = normalizedDistance < 0.45f,
								isDark = isDark,
								speedScale = speedScale,
							)
						}
					}
				}

				// Soft top/bottom atmospheric vignette so text melts gracefully into edges while scrolling
				Box(
					modifier = Modifier
						.fillMaxWidth()
						.height(120.dp)
						.align(Alignment.TopCenter)
						.background(
							Brush.verticalGradient(
								colors = listOf(canvasBg, canvasBg.copy(alpha = 0.72f), Color.Transparent)
							)
						)
				)
				Box(
					modifier = Modifier
						.fillMaxWidth()
						.height(140.dp)
						.align(Alignment.BottomCenter)
						.background(
							Brush.verticalGradient(
								colors = listOf(Color.Transparent, canvasBg.copy(alpha = 0.72f), canvasBg)
							)
						)
				)

				Box(
					modifier = Modifier
						.align(Alignment.TopEnd)
						.statusBarsPadding()
						.padding(top = 12.dp, end = 16.dp)
				) {
					UltraGlassIconButton(onClick = onDismiss) {
						UltraIcon(
							imageVector = UltraIcons.Close,
							contentDescription = stringResource(id = com.sapuseven.untis.core.ui.R.string.core_ui_action_close),
							tint = UltraPalette.textPrimary(isDark),
						)
					}
				}

				Box(
					modifier = Modifier
						.align(Alignment.BottomCenter)
						.navigationBarsPadding()
						.padding(bottom = 18.dp)
				)
			}
		}
	}
}

@Composable
private fun ScrollFocusContainer(
	focalY: Float,
	maxDistPx: Float,
	content: @Composable (normalizedDistance: Float) -> Unit,
) {
	var normalizedDist by remember { mutableFloatStateOf(0.5f) }
	val smoothDist by animateFloatAsState(
		targetValue = normalizedDist,
		animationSpec = tween(durationMillis = 70),
		label = "scrollBlurDist",
	)
	val blurRadius = (smoothDist * smoothDist * 11f).dp
	val itemAlpha = (1f - 0.78f * smoothDist).coerceIn(0.18f, 1f)
	val itemScale = 1f - 0.045f * smoothDist

	Box(
		modifier = Modifier
			.fillMaxWidth()
			.onGloballyPositioned { coords ->
				if (!coords.isAttached) return@onGloballyPositioned
				val centerY = coords.positionInRoot().y + coords.size.height * 0.5f
				normalizedDist = (abs(centerY - focalY) / maxDistPx).coerceIn(0f, 1f)
			}
			.then(
				if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && blurRadius > 0.25.dp) {
					Modifier.blur(blurRadius)
				} else {
					Modifier
				}
			)
			.graphicsLayer {
				alpha = itemAlpha
				scaleX = itemScale
				scaleY = itemScale
			}
	) {
		content(smoothDist)
	}
}

@Composable
private fun CalligraphySignatureBlock(
	isInFocus: Boolean,
	isDark: Boolean,
	speedScale: Float,
) {
	val primaryColor = UltraTheme.colorScheme.primary
	val inkColors = if (isDark) {
		listOf(Color(0xFFF6F2EC), primaryColor, Color(0xFFFF8E72))
	} else {
		listOf(Color(0xFF1F1624), primaryColor, Color(0xFFD94F2A))
	}
	val flourishProgress by animateFloatAsState(
		targetValue = if (isInFocus) 1f else 0f,
		animationSpec = tween(durationMillis = ultraDuration(900, speedScale), easing = FastOutSlowInEasing),
		label = "calligraphyFlourishReveal",
	)

	Column(
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(8.dp),
		modifier = Modifier
			.fillMaxWidth()
			.padding(top = 18.dp, bottom = 8.dp),
	) {
		UltraText(
			text = "Danylo Karpyak",
			textAlign = TextAlign.Center,
			style = TextStyle(
				fontFamily = FontFamily.Cursive,
				fontStyle = FontStyle.Italic,
				fontWeight = FontWeight.Medium,
				fontSize = 40.sp,
				letterSpacing = 0.8.sp,
				brush = Brush.linearGradient(colors = inkColors),
			),
			modifier = Modifier.fillMaxWidth(),
		)

		Canvas(
			modifier = Modifier
				.width(210.dp)
				.height(22.dp),
		) {
			val fullPath = Path().apply {
				moveTo(size.width * 0.06f, size.height * 0.62f)
				cubicTo(
					size.width * 0.28f, size.height * 0.12f,
					size.width * 0.56f, size.height * 0.95f,
					size.width * 0.92f, size.height * 0.28f,
				)
				cubicTo(
					size.width * 0.96f, size.height * 0.18f,
					size.width * 0.86f, size.height * 0.04f,
					size.width * 0.78f, size.height * 0.22f,
				)
			}
			val partialPath = Path()
			val measure = PathMeasure().apply { setPath(fullPath, false) }
			measure.getSegment(0f, measure.length * flourishProgress, partialPath, true)
			drawPath(
				path = partialPath,
				brush = Brush.horizontalGradient(colors = inkColors),
				style = Stroke(
					width = 2.4.dp.toPx(),
					cap = StrokeCap.Round,
					join = StrokeJoin.Round,
				),
			)
		}

		Spacer(Modifier.height(2.dp))
		UltraText(
			text = "UltraUntis · Open Source",
			fontSize = 12.sp,
			letterSpacing = 1.4.sp,
			color = UltraPalette.textSecondary(isDark),
		)
	}
}
