package com.sapuseven.untis.feature.timetable.weekview

import android.graphics.BlurMaskFilter
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.PaintingStyle
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativePaint
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import com.sapuseven.untis.feature.timetable.R
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt
import androidx.core.graphics.ColorUtils
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.LocalUltraSoftOuterRing
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.ultraPressScale
import com.sapuseven.untis.core.ui.common.ifNotNull
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.Colors
import top.yukonga.miuix.kmp.theme.MiuixTheme

private val WatermarkLineFractions = floatArrayOf(0.28f, 0.48f, 0.68f)

@Immutable
data class ResolvedEventPalette(
	val containerColor: Color,
	val pastContainerColor: Color,
	val accentColor: Color,
	val primaryTextColor: Color,
	val secondaryTextColor: Color,
	val specularTopColor: Color,
	val specularBottomColor: Color,
)

@Immutable
sealed class EventStyle(
	private val colorForScheme: (Colors, Boolean) -> Color,
	private val accentForScheme: (Colors, Boolean) -> Color,
	private val primaryTextForScheme: (Colors, Boolean) -> Color,
	private val secondaryTextForScheme: (Colors, Boolean) -> Color,
) {
	object Transparent : EventStyle(
		colorForScheme = { _, _ -> Color.Transparent },
		accentForScheme = { _, _ -> Color.Transparent },
		primaryTextForScheme = { c, _ -> c.onSurface },
		secondaryTextForScheme = { c, _ -> c.onSurfaceVariantSummary },
	)

	@Immutable
	object Holiday : EventStyle(
		colorForScheme = { _, dark -> if (dark) Color(0xFF1F2430).copy(alpha = 0.72f) else Color(0xFFE9EEF7).copy(alpha = 0.85f) },
		accentForScheme = { _, dark -> if (dark) Color(0xFF7B93C9) else Color(0xFF4F6AA8) },
		primaryTextForScheme = { _, dark -> if (dark) Color(0xFFD2DCEF) else Color(0xFF2B3C63) },
		secondaryTextForScheme = { _, dark -> if (dark) Color(0xFF9EB0D1) else Color(0xFF546894) },
	)

	object Regular : EventStyle(
		colorForScheme = { _, dark -> if (dark) Color(0xFF2B2418).copy(alpha = 0.90f) else Color(0xFFFBF3E4).copy(alpha = 0.94f) },
		accentForScheme = { _, dark -> if (dark) Color(0xFFE59D2C) else Color(0xFFC97A00) },
		primaryTextForScheme = { _, dark -> if (dark) Color(0xFFF6EDE0) else Color(0xFF2D2006) },
		secondaryTextForScheme = { _, dark -> if (dark) Color(0xFFB5A68E) else Color(0xFF70582C) },
	)

	object Substitution : EventStyle(
		colorForScheme = { _, dark -> if (dark) Color(0xFF231E33).copy(alpha = 0.92f) else Color(0xFFF1EDFA).copy(alpha = 0.94f) },
		accentForScheme = { _, dark -> if (dark) Color(0xFF9C84EB) else Color(0xFF6B46C1) },
		primaryTextForScheme = { _, dark -> if (dark) Color(0xFFECE8FA) else Color(0xFF241447) },
		secondaryTextForScheme = { _, dark -> if (dark) Color(0xFFABA1CC) else Color(0xFF5D468F) },
	)

	object Cancelled : EventStyle(
		colorForScheme = { _, dark -> if (dark) Color(0xFF222227).copy(alpha = 0.86f) else Color(0xFFF0F0F2).copy(alpha = 0.88f) },
		accentForScheme = { _, dark -> if (dark) Color(0xFF8A8A94) else Color(0xFF75757E) },
		primaryTextForScheme = { _, dark -> if (dark) Color(0xFFA0A0AA) else Color(0xFF585860) },
		secondaryTextForScheme = { _, dark -> if (dark) Color(0xFF74747E) else Color(0xFF7D7D86) },
	)

	object Exam : EventStyle(
		colorForScheme = { _, dark -> if (dark) Color(0xFF311B21).copy(alpha = 0.92f) else Color(0xFFFBECEF).copy(alpha = 0.94f) },
		accentForScheme = { _, dark -> if (dark) Color(0xFFE86477) else Color(0xFFC82843) },
		primaryTextForScheme = { _, dark -> if (dark) Color(0xFFFAE8EB) else Color(0xFF4B0F1B) },
		secondaryTextForScheme = { _, dark -> if (dark) Color(0xFFC99CA4) else Color(0xFF8A3E4D) },
	)

	object ThemePrimary : EventStyle(
		colorForScheme = { c, dark -> c.primaryContainer.copy(alpha = if (dark) 0.68f else 0.80f) },
		accentForScheme = { c, _ -> c.primary },
		primaryTextForScheme = { c, _ -> c.onPrimaryContainer },
		secondaryTextForScheme = { c, _ -> c.onPrimaryContainer.copy(alpha = 0.78f) },
	)

	object ThemeSecondary : EventStyle(
		colorForScheme = { c, dark -> c.secondaryContainer.copy(alpha = if (dark) 0.68f else 0.80f) },
		accentForScheme = { c, _ -> c.secondary },
		primaryTextForScheme = { c, _ -> c.onSecondaryContainer },
		secondaryTextForScheme = { c, _ -> c.onSecondaryContainer.copy(alpha = 0.78f) },
	)

	object ThemeTertiary : EventStyle(
		colorForScheme = { c, dark -> c.tertiaryContainer.copy(alpha = if (dark) 0.68f else 0.80f) },
		accentForScheme = { c, _ -> c.primary },
		primaryTextForScheme = { c, _ -> c.onTertiaryContainer },
		secondaryTextForScheme = { c, _ -> c.onTertiaryContainer.copy(alpha = 0.78f) },
	)

	object ThemeError : EventStyle(
		colorForScheme = { c, dark -> c.errorContainer.copy(alpha = if (dark) 0.68f else 0.80f) },
		accentForScheme = { c, _ -> c.error },
		primaryTextForScheme = { c, _ -> c.onErrorContainer },
		secondaryTextForScheme = { c, _ -> c.onErrorContainer.copy(alpha = 0.78f) },
	)

	data class Custom(val color: Color, val textStyle: TextStyle? = null) : EventStyle(
		colorForScheme = { _, dark ->
			if (color == Color.Transparent) Color.Transparent
			else color.copy(alpha = (color.alpha * if (dark) 0.84f else 0.90f).coerceAtLeast(0.75f))
		},
		accentForScheme = { _, dark ->
			if (dark) lerp(color, Color.White, 0.35f) else lerp(color, Color.Black, 0.28f)
		},
		primaryTextForScheme = { c, _ ->
			UltraPalette.ensureReadableTextColor(
				preferred = textStyle?.color,
				background = color,
				surface = c.surface,
			)
		},
		secondaryTextForScheme = { c, _ ->
			UltraPalette.ensureReadableTextColor(
				preferred = textStyle?.color,
				background = color,
				surface = c.surface,
			).copy(alpha = 0.82f)
		},
	)

	/**
	 * Retained as a pure no-op to keep [EventStyle] immutable; cancelled strikethrough
	 * is applied directly by [WeekViewEvent] via `eventStyle.cancelledCrossOutEnabled`.
	 */
	fun withTextStyle(@Suppress("UNUSED_PARAMETER") textStyle: TextStyle): EventStyle = this

	@Composable
	fun resolvePalette(): ResolvedEventPalette {
		val colors = MiuixTheme.colorScheme
		val isDark = LocalIsDarkTheme.current
		val bg = colorForScheme(colors, isDark)
		val accent = accentForScheme(colors, isDark)
		val pastBg = if (bg == Color.Transparent) {
			Color.Transparent
		} else {
			lerp(bg, colors.surface.copy(alpha = bg.alpha * 0.85f), if (isDark) 0.26f else 0.18f)
		}
		val rawPrimaryText = primaryTextForScheme(colors, isDark)
		val primaryText = if (this === Transparent) {
			rawPrimaryText
		} else {
			UltraPalette.ensureReadableTextColor(
				preferred = rawPrimaryText,
				background = bg,
				surface = colors.surface,
			)
		}
		val secondaryText = if (this === Transparent) {
			secondaryTextForScheme(colors, isDark)
		} else {
			primaryText.copy(alpha = 0.84f)
		}
		return ResolvedEventPalette(
			containerColor = bg,
			pastContainerColor = pastBg,
			accentColor = accent,
			primaryTextColor = primaryText,
			secondaryTextColor = secondaryText,
			specularTopColor = if (bg == Color.Transparent) Color.Transparent else lerp(UltraPalette.hairline(isDark), accent.copy(alpha = 0.24f), 0.5f),
			specularBottomColor = if (bg == Color.Transparent) Color.Transparent else UltraPalette.hairline(isDark),
		)
	}

	@Composable
	fun color() = colorForScheme(MiuixTheme.colorScheme, LocalIsDarkTheme.current)

	@Composable
	fun pastColor() = resolvePalette().pastContainerColor

	@Composable
	fun textStyle(): TextStyle {
		val primary = primaryTextForScheme(MiuixTheme.colorScheme, LocalIsDarkTheme.current)
		return TextStyle(color = primary)
	}

	companion object {
		private fun contrastingTextColor(background: Color): Color {
			val blackContrast = ColorUtils.calculateContrast(Color.Black.toArgb(), background.toArgb())
			val whiteContrast = ColorUtils.calculateContrast(Color.White.toArgb(), background.toArgb())
			return if (blackContrast > whiteContrast) Color(0xFF1A1A1A) else Color.White
		}
	}
}

@Immutable
data class WeekViewEvent<T>(
	val id: Long,
	val title: CharSequence,
	val top: CharSequence = "",
	val bottom: CharSequence = "",
	val eventStyle: EventStyle,
	val start: LocalDateTime,
	val end: LocalDateTime,
	val data: T? = null,
	val hasHomework: Boolean = false,
	val hasInfo: Boolean = false,
	val isSubstitution: Boolean = false,
	val isExam: Boolean = false,
	val isCancelled: Boolean = false,
	val numSimultaneous: Int = 1, // relative width is determined by columnSpan / numSimultaneous
	val offsetSteps: Int = 0, // x-offset in multiples of column width
	val columnSpan: Int = 1, // contiguous unoccupied columns this event can occupy
	val simultaneousData: List<T> = emptyList(),
	val simultaneousSelfIndex: Int = 0,
	val daySpan: Int = 1,
	val isArranged: Boolean = false,
)

@Immutable
data class WeekViewHoliday(
	val title: CharSequence,
	val colorScheme: EventStyle,
	val start: LocalDate,
	val end: LocalDate,
)

@Composable
fun <T> WeekViewEvent(
	event: WeekViewEvent<T>,
	modifier: Modifier = Modifier,
	currentTime: LocalDateTime = Clock.System.now().toLocalDateTime(TimeZone.currentSystemDefault()),
	innerPadding: Dp = 6.dp,
	onClick: (() -> Unit)? = null,
) {
	val isFullDayEvent = event.data == null
	val holidayTextMeasurer = if (isFullDayEvent) rememberTextMeasurer() else null
	val happyHolidaysText = if (isFullDayEvent) stringResource(R.string.feature_timetable_happy_holidays) else ""
	val eventStyle = LocalWeekViewEventStyle.current
	val outerPadding = eventStyle.padding.coerceIn(0, 8).dp
	val baseCornerRadius = eventStyle.cornerRadius.coerceIn(0, 20).dp
	val isMultiColumn = event.numSimultaneous > 1 && event.columnSpan < event.numSimultaneous
	val horizontalOuterPadding = if (isMultiColumn) 1.dp else outerPadding

	val palette = event.eventStyle.resolvePalette()
	val baseTextStyle = event.eventStyle.textStyle()
	val containerColor = palette.containerColor
	val pastContainerColor = palette.pastContainerColor
	val primaryTextColor = palette.primaryTextColor
	val secondaryTextColor = palette.secondaryTextColor

	val isCancelled = event.isCancelled || event.eventStyle === EventStyle.Cancelled
	val contentAlpha = if (isCancelled) 0.78f else 1f
	val accentWidthDp = 3.dp
	val isDark = LocalIsDarkTheme.current
	val useSoftOuterRing = LocalUltraSoftOuterRing.current
	val view = LocalView.current

	val holidayTextStyle = MiuixTheme.textStyles.body1 + eventStyle.lessonNameStyle

	val cancelledRed = eventStyle.cancelledOutlineColor ?: Color(0xFFFF3B30)
	val examYellow = eventStyle.examOutlineColor ?: if (isDark) Color(0xFFFFD60A) else Color(0xFFEAB308)
	val irregularPurple = eventStyle.irregularOutlineColor ?: if (isDark) Color(0xFFA855F7) else Color(0xFF9333EA)
	val borderStrokeWidthPx = (eventStyle.outlineWidthPx.coerceIn(2, 10) * 2).toFloat()

	val showExamBorder = event.isExam && eventStyle.examOutlineEnabled
	val showIrregularBorder = event.isSubstitution && eventStyle.irregularOutlineEnabled
	val showCancelledBorder = isCancelled && eventStyle.cancelledOutlineEnabled
	val showCancelledGlow = isCancelled && eventStyle.cancelledGlowEnabled
	val cancelledGlowScale = eventStyle.cancelledGlowIntensity.coerceIn(0f, 2f)
	val hasEffectiveCancelledGlow = showCancelledGlow && cancelledGlowScale > 0.01f
	val showCancelledCrossOut = isCancelled && eventStyle.cancelledCrossOutEnabled

	val division = remember(event.start, event.end, currentTime, isFullDayEvent) {
		if (isFullDayEvent) 0f else computeTimeDivision(event.start, event.end, currentTime)
	}
	val accentColor = when {
		isCancelled -> cancelledRed
		event.isExam -> examYellow
		event.isSubstitution -> irregularPurple
		else -> palette.accentColor
	}

	val eventInteraction = remember { MutableInteractionSource() }
	val pressScaleModifier = if (onClick != null && event.data != null) {
		Modifier.ultraPressScale(eventInteraction, pressedScale = 0.965f)
	} else {
		Modifier
	}
	val clickableModifier = if (onClick != null && event.data != null) {
		Modifier.clickable(
			interactionSource = eventInteraction,
			indication = LocalIndication.current,
		) {
			view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
			onClick()
		}
	} else {
		Modifier
	}

	val titleAnnotated = remember(event.title) { event.title.asAnnotatedString() }

	Box(
		modifier = Modifier
			.fillMaxSize()
			.padding(horizontal = horizontalOuterPadding, vertical = outerPadding)
	) {
		val effectiveCornerRadius = baseCornerRadius
		val tileShape = remember(effectiveCornerRadius) { SquircleShape(effectiveCornerRadius) }

		val outerGlowModifier = if (!isFullDayEvent && useSoftOuterRing) {
			// Flat soft-ring style for lessons ONLY: disable shadows & lighting everywhere on lessons,
			// and draw a flush touching outer ring exclusively on cancelled lessons.
			if (showCancelledBorder || hasEffectiveCancelledGlow) {
				Modifier.drawWithCache {
					val ringWidthDp = 2.5.dp
					val ringWidthPx = ringWidthDp.toPx()
					val ringExpandPx = ringWidthPx * 0.5f
					val outerShape = SquircleShape(effectiveCornerRadius + ringWidthDp * 0.5f)
					val outerOutline = outerShape.createOutline(
						Size(size.width + ringExpandPx * 2f, size.height + ringExpandPx * 2f),
						layoutDirection,
						this,
					)
					val intensityBoost = if (hasEffectiveCancelledGlow) cancelledGlowScale.coerceIn(0.30f, 1.5f) else 1f
					val alpha = ((if (isDark) 0.44f else 0.32f) * intensityBoost).coerceIn(0.14f, 0.68f)
					val ringColor = cancelledRed.copy(alpha = alpha)
					val ringStroke = Stroke(width = ringWidthPx)
					onDrawBehind {
						translate(-ringExpandPx, -ringExpandPx) {
							drawOutline(outline = outerOutline, color = ringColor, style = ringStroke)
						}
					}
				}
			} else {
				Modifier
			}
		} else if (!isFullDayEvent && hasEffectiveCancelledGlow) {
			Modifier.drawWithCache {
				val isCompactWidth = size.width < 46.dp.toPx()
				val isUltraCompactWidth = size.width < 34.dp.toPx()
				val effectiveBorderStrokeWidthPx = when {
					isUltraCompactWidth -> minOf(borderStrokeWidthPx, 5.5f)
					isCompactWidth -> minOf(borderStrokeWidthPx, 7.5f)
					else -> borderStrokeWidthPx
				}
				val outline = tileShape.createOutline(size, layoutDirection, this)
				val wideBlurPx = (14f * (0.55f + 0.45f * cancelledGlowScale)).dp.toPx().coerceAtLeast(1f)
				val coreBlurPx = (6f * (0.60f + 0.40f * cancelledGlowScale)).dp.toPx().coerceAtLeast(1f)
				val wideGlowAlpha = ((if (isDark) 0.52f else 0.36f) * cancelledGlowScale).coerceIn(0f, 0.92f)
				val coreGlowAlpha = ((if (isDark) 0.74f else 0.52f) * cancelledGlowScale).coerceIn(0f, 0.98f)
				val wideGlowPaint = Paint().apply {
					style = PaintingStyle.Stroke
					strokeWidth = effectiveBorderStrokeWidthPx + 10.dp.toPx()
					color = cancelledRed.copy(alpha = wideGlowAlpha)
					nativePaint.maskFilter = BlurMaskFilter(wideBlurPx, BlurMaskFilter.Blur.NORMAL)
				}
				val coreGlowPaint = Paint().apply {
					style = PaintingStyle.Stroke
					strokeWidth = effectiveBorderStrokeWidthPx + 4.dp.toPx()
					color = lerp(cancelledRed, Color.White, 0.16f).copy(alpha = coreGlowAlpha)
					nativePaint.maskFilter = BlurMaskFilter(coreBlurPx, BlurMaskFilter.Blur.NORMAL)
				}
				onDrawBehind {
					drawContext.canvas.drawOutline(outline, wideGlowPaint)
					drawContext.canvas.drawOutline(outline, coreGlowPaint)
				}
			}
		} else if (!isFullDayEvent) {
			// Realistic progressively-softening cast shadows: near sharp umbra -> mid soft penumbra -> far ambient
			Modifier.drawWithCache {
				val outline = tileShape.createOutline(size, layoutDirection, this)
				val nearOffsetX = 0.5.dp.toPx()
				val nearOffsetY = 1.5.dp.toPx()
				val midOffsetX = 1.0.dp.toPx()
				val midOffsetY = 4.5.dp.toPx()
				val farOffsetX = 1.5.dp.toPx()
				val farOffsetY = 9.5.dp.toPx()
				val nearPaint = Paint().apply {
					style = PaintingStyle.Fill
					color = Color.Black.copy(alpha = if (isDark) 0.34f else 0.16f)
					nativePaint.maskFilter = BlurMaskFilter(2.5.dp.toPx().coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
				}
				val midPaint = Paint().apply {
					style = PaintingStyle.Fill
					color = Color.Black.copy(alpha = if (isDark) 0.24f else 0.11f)
					nativePaint.maskFilter = BlurMaskFilter(7.dp.toPx().coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
				}
				val farPaint = Paint().apply {
					style = PaintingStyle.Fill
					color = Color.Black.copy(alpha = if (isDark) 0.16f else 0.065f)
					nativePaint.maskFilter = BlurMaskFilter(15.dp.toPx().coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
				}
				onDrawBehind {
					translate(farOffsetX, farOffsetY) {
						drawContext.canvas.drawOutline(outline, farPaint)
					}
					translate(midOffsetX, midOffsetY) {
						drawContext.canvas.drawOutline(outline, midPaint)
					}
					translate(nearOffsetX, nearOffsetY) {
						drawContext.canvas.drawOutline(outline, nearPaint)
					}
				}
			}
		} else {
			Modifier
		}

		Box(
			modifier = Modifier
				.fillMaxSize()
				.then(pressScaleModifier)
				.then(modifier)
				.then(outerGlowModifier)
				.clip(tileShape)
				.drawWithCache {
					val isCompactWidth = size.width < 46.dp.toPx()
					val isUltraCompactWidth = size.width < 34.dp.toPx()
					val effectiveBorderStrokeWidthPx = when {
						isUltraCompactWidth -> minOf(borderStrokeWidthPx, 5.5f)
						isCompactWidth -> minOf(borderStrokeWidthPx, 7.5f)
						else -> borderStrokeWidthPx
					}
					val insideGlowStrokeExtra = if (isUltraCompactWidth) 3f else if (isCompactWidth) 4f else 6f
					val outline = tileShape.createOutline(size, layoutDirection, this)
					val barInsetX = 4.dp.toPx()
					val barInsetY = 5.dp.toPx()
					val accentW = accentWidthDp.toPx()
					val barHeight = (size.height - barInsetY * 2f).coerceAtLeast(4.dp.toPx())
					val accentCorner = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
					val crossOutGlowStroke = if (isUltraCompactWidth) 5f else 8f
					val crossOutCoreStroke = if (isUltraCompactWidth) 2.2f else 3.5f
					val crossOutGlowColor = cancelledRed.copy(alpha = if (isDark) 0.56f else 0.38f)
					val crossOutCoreColor = cancelledRed.copy(alpha = 0.94f)
					val innerGlowPaint = if (!useSoftOuterRing && hasEffectiveCancelledGlow) {
						Paint().apply {
							style = PaintingStyle.Stroke
							strokeWidth = effectiveBorderStrokeWidthPx + insideGlowStrokeExtra + 3.dp.toPx()
							color = cancelledRed.copy(
								alpha = ((if (isDark) 0.44f else 0.28f) * cancelledGlowScale).coerceIn(0f, 0.85f)
							)
							nativePaint.maskFilter = BlurMaskFilter(
								6.dp.toPx().coerceAtLeast(1f),
								BlurMaskFilter.Blur.NORMAL,
							)
						}
					} else {
						null
					}
					val activeBorderStroke = Stroke(width = effectiveBorderStrokeWidthPx)
					val subtleBorderStroke = Stroke(width = 0.75.dp.toPx())
					val crossOutGlowPaint = if (!useSoftOuterRing) {
						Paint().apply {
							style = PaintingStyle.Stroke
							strokeWidth = crossOutGlowStroke + 3.dp.toPx()
							color = crossOutGlowColor
							strokeCap = StrokeCap.Round
							nativePaint.maskFilter = BlurMaskFilter(5.dp.toPx().coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
						}
					} else {
						null
					}

					onDrawWithContent {
						if (isFullDayEvent) {
							drawRect(color = containerColor)
						} else {
							drawVerticalSplitRect(
								topColor = pastContainerColor,
								bottomColor = containerColor,
								topLeft = Offset.Zero,
								size = size,
								division = division,
							)
							if (event.hasHomework) {
								drawHomeworkBackgroundWatermark(
									inkColor = primaryTextColor,
									isDark = isDark,
								)
							}
							if (!isCompactWidth) {
								drawRoundRect(
									color = accentColor,
									topLeft = Offset(barInsetX, barInsetY),
									size = Size(accentW, barHeight),
									cornerRadius = accentCorner,
								)
							}
						}

						drawContent()

						if (isFullDayEvent) {
							drawOutline(outline = outline, color = palette.specularTopColor, style = subtleBorderStroke)
							if (event.daySpan == 1) {
								val measurer = holidayTextMeasurer!!
								val maxTextLen = (size.height - 16.dp.toPx()).roundToInt().coerceAtLeast(1)
								val holidayResolvedStyle = holidayTextStyle.copy(color = primaryTextColor)
								val textLayout = measurer.measure(
									text = titleAnnotated,
									style = holidayResolvedStyle,
									overflow = TextOverflow.Ellipsis,
									softWrap = false,
									maxLines = 1,
									constraints = Constraints(maxWidth = maxTextLen),
								)
								val subtitleStyle = holidayTextStyle.copy(
									color = secondaryTextColor,
									fontSize = 11.5.sp,
									fontWeight = FontWeight.Medium,
								)
								val subtitleLayout = measurer.measure(
									text = AnnotatedString(happyHolidaysText),
									style = subtitleStyle,
									overflow = TextOverflow.Ellipsis,
									softWrap = false,
									maxLines = 1,
									constraints = Constraints(maxWidth = maxTextLen),
								)
								val subtitleGapPx = 4.dp.toPx()
								val combinedHeightPx = textLayout.size.height + subtitleGapPx + subtitleLayout.size.height
								val canFitSubtitle = size.width >= combinedHeightPx + 8.dp.toPx()
								rotate(90f, Offset.Zero) {
									if (canFitSubtitle) {
										val topStart = -(size.width + combinedHeightPx) * 0.5f
										translate(
											left = (size.height - textLayout.size.width) * 0.5f,
											top = topStart,
										) {
											drawText(textLayout)
										}
										translate(
											left = (size.height - subtitleLayout.size.width) * 0.5f,
											top = topStart + textLayout.size.height + subtitleGapPx,
										) {
											drawText(subtitleLayout)
										}
									} else {
										translate(
											left = (size.height - textLayout.size.width) * 0.5f,
											top = -(size.width + textLayout.size.height) * 0.5f,
										) {
											drawText(textLayout)
										}
									}
								}
							}
						} else {
							innerGlowPaint?.let { drawContext.canvas.drawOutline(outline, it) }
							if (showCancelledCrossOut) {
								val p1 = Offset(4f, size.height - 4f)
								val p2 = Offset(size.width - 4f, 4f)
								crossOutGlowPaint?.let { drawContext.canvas.drawLine(p1, p2, it) }
								drawLine(
									color = crossOutCoreColor,
									start = p1,
									end = p2,
									strokeWidth = crossOutCoreStroke,
									cap = StrokeCap.Round,
								)
							}
							when {
								showCancelledBorder -> drawOutline(outline = outline, color = cancelledRed, style = activeBorderStroke)
								showExamBorder -> drawOutline(outline = outline, color = examYellow, style = activeBorderStroke)
								showIrregularBorder -> drawOutline(outline = outline, color = irregularPurple, style = activeBorderStroke)
								else -> drawOutline(outline = outline, color = palette.specularTopColor, style = subtleBorderStroke)
							}
						}
					}
				}
				.then(clickableModifier)
				.alpha(contentAlpha)
		) {
			if (!isFullDayEvent) {
				val topAnnotated = remember(event.top) { event.top.asAnnotatedString() }
				val bottomAnnotated = remember(event.bottom) { event.bottom.asAnnotatedString() }
				val showTeacherCandidate = topAnnotated.isNotBlank()
				val showRoomCandidate = bottomAnnotated.isNotBlank()
				val hasCornerDots = event.hasHomework || event.hasInfo || (event.isSubstitution && !event.isExam)
				val hasDots = event.isExam || hasCornerDots
				val isUltraCompactHint = event.numSimultaneous >= 3 && event.columnSpan == 1

				val baseSubjectFontSp = if (eventStyle.lessonNameStyle.fontSize.isSpecified) {
					eventStyle.lessonNameStyle.fontSize.value
				} else {
					12.5f
				}
				val effectiveSubjectFontSize = if (isUltraCompactHint) {
					(baseSubjectFontSp * 0.85f).coerceAtLeast(9.5f).sp
				} else {
					baseSubjectFontSp.sp
				}

				val subjectStyle = TextStyle(
					fontSize = effectiveSubjectFontSize,
					fontWeight = FontWeight.SemiBold,
					color = primaryTextColor,
					textDecoration = if (showCancelledCrossOut) TextDecoration.LineThrough else baseTextStyle.textDecoration,
				)

				val roomStyle = TextStyle(
					fontSize = if (eventStyle.lessonInfoStyle.fontSize.isSpecified) {
						eventStyle.lessonInfoStyle.fontSize
					} else {
						11.sp
					},
					fontWeight = FontWeight.Medium,
					color = primaryTextColor.copy(alpha = 0.90f),
					textDecoration = if (showCancelledCrossOut) TextDecoration.LineThrough else null,
				)

				val teacherStyle = TextStyle(
					fontSize = if (eventStyle.lessonInfoStyle.fontSize.isSpecified) {
						(eventStyle.lessonInfoStyle.fontSize.value - 1f).coerceAtLeast(9.5f).sp
					} else {
						10.sp
					},
					fontWeight = FontWeight.Normal,
					color = secondaryTextColor,
					textDecoration = if (showCancelledCrossOut) TextDecoration.LineThrough else null,
				)

				Layout(
					modifier = Modifier.fillMaxSize(),
					content = {
						Text(
							text = titleAnnotated,
							style = subjectStyle,
							maxLines = 1,
							overflow = TextOverflow.Ellipsis,
							modifier = Modifier.layoutId("subject"),
						)
						if (hasDots) {
							Row(
								horizontalArrangement = Arrangement.spacedBy(2.dp),
								modifier = Modifier.layoutId("dots"),
							) {
								if (event.isExam) {
									CornerIndicatorDot(color = palette.accentColor)
								} else {
									if (event.hasHomework) {
										CornerIndicatorDot(color = palette.accentColor)
									}
									if (event.hasInfo) {
										CornerIndicatorDot(color = secondaryTextColor)
									}
									if (event.isSubstitution && !event.hasHomework && !event.hasInfo) {
										CornerIndicatorDot(color = palette.accentColor)
									}
								}
							}
						}
						if (showTeacherCandidate) {
							Text(
								text = topAnnotated,
								style = teacherStyle,
								maxLines = 1,
								overflow = TextOverflow.Ellipsis,
								modifier = Modifier.layoutId("teacher"),
							)
						}
						if (showRoomCandidate) {
							Text(
								text = bottomAnnotated,
								style = roomStyle,
								maxLines = 1,
								overflow = TextOverflow.Ellipsis,
								modifier = Modifier.layoutId("room"),
							)
						}
					},
				) { measurables, constraints ->
					val totalW = constraints.maxWidth
					val totalH = constraints.maxHeight
					val compact = totalW < 46.dp.roundToPx()
					val startPadPx = if (compact) 4.dp.roundToPx() else 11.dp.roundToPx()
					val endPadPx = if (compact) 3.dp.roundToPx() else innerPadding.roundToPx()
					val topPadPx = 5.dp.roundToPx()
					val bottomPadPx = 5.dp.roundToPx()
					val maxW = (totalW - startPadPx - endPadPx).coerceAtLeast(0)
					val maxH = (totalH - topPadPx - bottomPadPx).coerceAtLeast(0)

					val allowDots = if (event.isExam) {
						maxW >= 60.dp.roundToPx() && maxH >= 32.dp.roundToPx()
					} else {
						maxW >= 42.dp.roundToPx()
					}
					val allowRoom = maxH >= 34.dp.roundToPx()
					val allowTeacher = maxH >= 52.dp.roundToPx()

					val subjectMeasurable = measurables.first { it.layoutId == "subject" }
					val dotsMeasurable = if (allowDots) measurables.firstOrNull { it.layoutId == "dots" } else null
					val teacherMeasurable = if (allowTeacher) measurables.firstOrNull { it.layoutId == "teacher" } else null
					val roomMeasurable = if (allowRoom) measurables.firstOrNull { it.layoutId == "room" } else null

					val childConstraints = constraints.copy(minWidth = 0, maxWidth = maxW, minHeight = 0, maxHeight = maxH)
					val dotsPlaceable = dotsMeasurable?.measure(childConstraints)
					val dotGapPx = if (dotsPlaceable != null) 3.dp.roundToPx() else 0
					val subjectMaxW = (maxW - (dotsPlaceable?.width ?: 0) - dotGapPx).coerceAtLeast(0)
					val subjectPlaceable = subjectMeasurable.measure(
						childConstraints.copy(maxWidth = subjectMaxW)
					)
					val teacherPlaceable = teacherMeasurable?.measure(childConstraints)
					val roomPlaceable = roomMeasurable?.measure(childConstraints)

					val lineGapPx = 1.dp.roundToPx()
					val topRowH = maxOf(subjectPlaceable.height, dotsPlaceable?.height ?: 0)
					val bottomH = (teacherPlaceable?.height ?: 0) +
						(if (teacherPlaceable != null && roomPlaceable != null) lineGapPx else 0) +
						(roomPlaceable?.height ?: 0)

					layout(totalW, totalH) {
						subjectPlaceable.placeRelative(
							x = startPadPx,
							y = topPadPx + ((topRowH - subjectPlaceable.height) / 2).coerceAtLeast(0),
						)
						dotsPlaceable?.placeRelative(
							x = startPadPx + (maxW - dotsPlaceable.width).coerceAtLeast(0),
							y = topPadPx + ((topRowH - dotsPlaceable.height) / 2).coerceAtLeast(0),
						)
						var bottomY = topPadPx + (maxH - bottomH).coerceAtLeast(topRowH)
						teacherPlaceable?.let {
							it.placeRelative(startPadPx, bottomY)
							bottomY += it.height + lineGapPx
						}
						roomPlaceable?.placeRelative(startPadPx, bottomY)
					}
				}
			} else if (event.daySpan >= 2) {
				Column(
					modifier = Modifier
						.fillMaxSize()
						.padding(horizontal = 16.dp, vertical = 12.dp),
					horizontalAlignment = Alignment.CenterHorizontally,
					verticalArrangement = Arrangement.Center,
				) {
					Text(
						text = titleAnnotated,
						color = primaryTextColor,
						fontSize = 18.sp,
						fontWeight = FontWeight.SemiBold,
						textAlign = TextAlign.Center,
						maxLines = 2,
						overflow = TextOverflow.Ellipsis,
					)
					Spacer(modifier = Modifier.height(6.dp))
					Text(
						text = happyHolidaysText,
						color = secondaryTextColor,
						fontSize = 13.sp,
						fontWeight = FontWeight.Medium,
						textAlign = TextAlign.Center,
						maxLines = 2,
						overflow = TextOverflow.Ellipsis,
					)
				}
			}
		}
	}
}

@Composable
private fun CornerIndicatorDot(color: Color) {
	Box(
		modifier = Modifier
			.size(5.dp)
			.clip(CircleShape)
			.background(color)
	)
}

/**
 * Draws a clean notebook + pencil homework watermark tucked into the upper area of the lesson tile
 * so subject, teacher, and room text remain crystal-clear.
 */
private fun DrawScope.drawHomeworkBackgroundWatermark(
	inkColor: Color,
	isDark: Boolean,
) {
	drawRect(color = inkColor.copy(alpha = if (isDark) 0.03f else 0.025f))

	val glyphSize = minOf(size.width * 0.60f, size.height * 0.56f).coerceAtLeast(18f)
	val pageW = glyphSize * 0.74f
	val pageH = glyphSize * 0.92f
	val originX = (size.width - pageW * 0.88f).coerceAtLeast(size.width * 0.28f)
	val originY = (size.height * 0.06f).coerceAtLeast(2f)
	val pivot = Offset(originX + pageW * 0.5f, originY + pageH * 0.5f)

	rotate(degrees = -12f, pivot = pivot) {
		val corner = CornerRadius(pageW * 0.14f, pageW * 0.14f)
		drawRoundRect(
			color = inkColor.copy(alpha = if (isDark) 0.11f else 0.09f),
			topLeft = Offset(originX, originY),
			size = Size(pageW, pageH),
			cornerRadius = corner,
		)
		drawRoundRect(
			color = inkColor.copy(alpha = if (isDark) 0.22f else 0.18f),
			topLeft = Offset(originX, originY),
			size = Size(pageW, pageH),
			cornerRadius = corner,
			style = Stroke(width = (pageW * 0.085f).coerceIn(1.5f, 4f)),
		)
		val lineStroke = (pageW * 0.075f).coerceIn(1.4f, 3.5f)
		val lineLeft = originX + pageW * 0.20f
		val lineRight = originX + pageW * 0.80f
		for (idx in WatermarkLineFractions.indices) {
			val yFrac = WatermarkLineFractions[idx]
			val endX = if (idx == 2) originX + pageW * 0.60f else lineRight
			drawLine(
				color = inkColor.copy(alpha = if (isDark) 0.18f else 0.14f),
				start = Offset(lineLeft, originY + pageH * yFrac),
				end = Offset(endX, originY + pageH * yFrac),
				strokeWidth = lineStroke,
				cap = StrokeCap.Round,
			)
		}
		// Bold pencil slash across the upper-right notebook corner
		drawLine(
			color = inkColor.copy(alpha = if (isDark) 0.26f else 0.22f),
			start = Offset(originX + pageW * 0.52f, originY + pageH * 0.78f),
			end = Offset(originX + pageW * 1.02f, originY + pageH * 0.26f),
			strokeWidth = (pageW * 0.12f).coerceIn(2.2f, 5.5f),
			cap = StrokeCap.Round,
		)
	}
}

private fun CharSequence.asAnnotatedString(): AnnotatedString = let {
	it as? AnnotatedString ?: AnnotatedString(it.toString())
}

private fun computeTimeDivision(
	start: LocalDateTime,
	end: LocalDateTime,
	currentTime: LocalDateTime,
): Float {
	val startMin = start.date.toEpochDays() * 1440L + start.hour * 60L + start.minute
	val endMin = end.date.toEpochDays() * 1440L + end.hour * 60L + end.minute
	val curMin = currentTime.date.toEpochDays() * 1440L + currentTime.hour * 60L + currentTime.minute
	val duration = (endMin - startMin).coerceAtLeast(1L)
	return ((curMin - startMin).toFloat() / duration.toFloat()).coerceIn(0f, 1f)
}

@Preview(showBackground = true)
@Composable
fun EventPreview() {
	WeekViewStyle {
		WeekViewEvent(
			event = WeekViewEvent(
				id = 1,
				title = "Math",
				eventStyle = EventStyle.Regular,
				start = LocalDateTime.parse("2021-05-18T09:00:00"),
				end = LocalDateTime.parse("2021-05-18T11:00:00"),
				top = "Mueller",
				bottom = "R204",
				data = "test",
				hasHomework = true,
			),
			currentTime = LocalDateTime.parse("2021-05-18T09:30:00"),
			modifier = Modifier.sizeIn(maxHeight = 68.dp, maxWidth = 76.dp)
		)
	}
}

@Preview(showBackground = true)
@Composable
fun EventStyledPreview() {
	WeekViewStyle(
		weekViewEventStyle = WeekViewEventStyle(
			padding = 2,
			cornerRadius = 10,
			lessonNameStyle = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold),
			lessonInfoStyle = TextStyle(fontSize = 11.sp),
			lessonInfoCentered = false,
		)
	) {
		WeekViewEvent(
			event = WeekViewEvent(
				id = 1,
				title = "Physics",
				eventStyle = EventStyle.Substitution,
				start = LocalDateTime.parse("2021-05-18T09:00:00"),
				end = LocalDateTime.parse("2021-05-18T11:00:00"),
				top = "Beck",
				bottom = "Lab 2",
				data = "test",
				isSubstitution = true,
			),
			currentTime = LocalDateTime.parse("2021-05-18T10:30:00"),
			modifier = Modifier.sizeIn(maxHeight = 68.dp, maxWidth = 76.dp)
		)
	}
}

@Preview(showBackground = true)
@Composable
fun HolidayEventPreview() {
	WeekViewStyle {
		WeekViewEvent(
			event = WeekViewEvent<Nothing>(
				id = 1,
				title = "Test Holiday",
				eventStyle = EventStyle.Transparent,
				start = LocalDateTime.parse("2021-05-18T00:00:00"),
				end = LocalDateTime.parse("2021-05-18T23:59:59"),
			),
			modifier = Modifier.sizeIn(maxHeight = 192.dp, maxWidth = 72.dp)
		)
	}
}
