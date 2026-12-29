package com.sapuseven.untis.feature.timetable.weekview

import android.text.format.DateFormat
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sapuseven.untis.core.model.timetable.TimeGridUnit
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraHaptic
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.rememberUltraHaptics
import kotlinx.datetime.toJavaLocalTime
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val dayNameFormat = DateTimeFormatter.ofPattern("EEE")
private val dayNumberFormat = DateTimeFormatter.ofPattern("d")
private val timeFormat12h = DateTimeFormatter.ofPattern("h:mm")
private val timeFormat24h = DateTimeFormatter.ofPattern("H:mm")

@Composable
fun WeekViewHeaderDay(
	day: LocalDate,
	modifier: Modifier = Modifier,
	isToday: Boolean = false,
	onClick: ((day: LocalDate) -> Unit)? = null
) {
	val isDark = LocalIsDarkTheme.current
	val todayPillBg = MiuixTheme.colorScheme.primary
	val todayOnPrimary = MiuixTheme.colorScheme.onPrimary
	val todayInk = remember(isToday, isDark, todayPillBg, todayOnPrimary) {
		if (!isToday) {
			Color.Unspecified
		} else {
			UltraPalette.ensureReadableTextColor(
				preferred = todayOnPrimary,
				background = todayPillBg,
				surface = if (isDark) Color(0xFF121214) else Color(0xFFF6F6F3),
			)
		}
	}
	val dayNameColor = if (isToday) MiuixTheme.colorScheme.primary else UltraPalette.textSecondary(isDark)
	val dayNumberColor = if (isToday) todayInk else UltraPalette.textPrimary(isDark)
	val clickModifier = if (onClick != null) {
		val performHaptic = rememberUltraHaptics()
		Modifier.clickable {
			performHaptic(UltraHaptic.Tick)
			onClick(day)
		}
	} else {
		Modifier
	}

	Column(
		horizontalAlignment = Alignment.CenterHorizontally,
		verticalArrangement = Arrangement.spacedBy(2.dp),
		modifier = modifier
			.fillMaxWidth()
			.padding(horizontal = 2.dp, vertical = 4.dp)
			.clip(SquircleShape(10.dp))
			.then(clickModifier)
			.padding(vertical = 2.dp)
	) {
		Text(
			text = dayNameFormat.format(day),
			textAlign = TextAlign.Center,
			fontSize = 11.sp,
			fontWeight = FontWeight.Medium,
			maxLines = 1,
			color = dayNameColor,
		)
		Box(
			contentAlignment = Alignment.Center,
			modifier = Modifier
				.widthIn(min = 28.dp)
				.height(24.dp)
				.clip(SquircleShape(8.dp))
				.then(
					if (isToday) {
						Modifier.background(todayPillBg)
					} else {
						Modifier
					}
				)
				.padding(horizontal = 6.dp)
		) {
			Text(
				text = dayNumberFormat.format(day),
				textAlign = TextAlign.Center,
				style = TextStyle(fontFeatureSettings = "tnum", fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
				maxLines = 1,
				color = dayNumberColor,
			)
		}
	}
}

@Preview(showBackground = true)
@Composable
fun WeekViewHeaderDayPreview() {
	WeekViewHeaderDay(
		day = LocalDate.now(),
		isToday = true,
		modifier = Modifier.sizeIn(maxWidth = 72.dp)
	)
}

@Composable
fun WeekViewHeader(
	startDate: LocalDate,
	currentDate: LocalDate,
	numDays: Int,
	modifier: Modifier = Modifier,
	dayHeader: @Composable (day: LocalDate) -> Unit = { WeekViewHeaderDay(day = it, isToday = currentDate == it) },
) {
	Row(
		modifier = modifier.fillMaxWidth()
	) {
		repeat(numDays) { i ->
			Box(modifier = Modifier.weight(1f)) {
				dayHeader(startDate.plusDays(i.toLong()))
			}
		}
	}
}

@Preview(showBackground = true)
@Composable
fun WeekViewHeaderPreview() {
	WeekViewHeader(
		startDate = LocalDate.now(),
		currentDate = LocalDate.now().plusDays(1),
		numDays = 5,
		modifier = Modifier.sizeIn(maxWidth = 360.dp)
	)
}

@Composable
fun WeekViewSidebarLabel(
	hour: TimeGridUnit,
	hideTimeStamps: Boolean = false,
	modifier: Modifier = Modifier,
	slotHeight: Dp = 56.dp,
	is24Hour: Boolean = DateFormat.is24HourFormat(LocalContext.current),
) {
	val timeFormat = if (is24Hour) timeFormat24h else timeFormat12h
	val isDark = LocalIsDarkTheme.current
	val mutedInk = UltraPalette.textMuted(isDark)
	val tabularStyle = TextStyle(fontFeatureSettings = "tnum", fontSize = 9.5.sp)

	Box(
		modifier = modifier
			.fillMaxSize()
			.padding(horizontal = 4.dp, vertical = 2.dp)
	) {
		val showStart = !hideTimeStamps && slotHeight >= 36.dp
		val showEnd = !hideTimeStamps && slotHeight >= 48.dp

		if (showStart) {
			Text(
				text = timeFormat.format(hour.startTime.toJavaLocalTime()),
				style = tabularStyle,
				maxLines = 1,
				color = mutedInk,
				modifier = Modifier.align(Alignment.TopCenter)
			)
		}
		Text(
			text = hour.label,
			style = TextStyle(fontFeatureSettings = "tnum", fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
			maxLines = 1,
			color = UltraPalette.textPrimary(isDark),
			modifier = Modifier.align(Alignment.Center)
		)
		if (showEnd) {
			Text(
				text = timeFormat.format(hour.endTime.toJavaLocalTime()),
				style = tabularStyle,
				maxLines = 1,
				color = mutedInk,
				modifier = Modifier.align(Alignment.BottomCenter)
			)
		}
	}
}

@Preview(showBackground = true)
@Composable
fun BasicSidebarLabelPreview() {
	WeekViewStyle {
		WeekViewSidebarLabel(
			hour = TimeGridUnit(
				"1",
				kotlinx.datetime.LocalTime(9, 45),
				kotlinx.datetime.LocalTime(10, 30)
			),
			modifier = Modifier.sizeIn(maxHeight = 64.dp, maxWidth = 54.dp)
		)
	}
}

@Composable
fun WeekViewSidebar(
	startTime: LocalTime,
	endTime: LocalTime,
	hourHeight: Dp,
	endTimeOffset: Dp = 0.dp,
	modifier: Modifier = Modifier,
	hourList: List<TimeGridUnit>,
	hideTimeStamps: Boolean = false,
	label: @Composable ((hour: TimeGridUnit) -> Unit)? = null,
) {
	val context = LocalContext.current
	val is24Hour = remember(context) { DateFormat.is24HourFormat(context) }
	val totalMinutes = Duration.between(startTime, endTime).toMinutes().coerceAtLeast(60L)
	val hourSeparatorColor = MiuixTheme.colorScheme.dividerLine.copy(alpha = 0.34f)
	val boundaryTimes = remember(hourList) {
		hourList.flatMap { listOf(it.startTime, it.endTime) }.toSet()
	}

	Box(
		modifier = modifier
			.height(hourHeight * (totalMinutes / 60f) + endTimeOffset)
			.fillMaxWidth()
			.drawBehind {
				boundaryTimes.forEach { boundary ->
					val yPos = (Duration.between(startTime, boundary.toJavaLocalTime()).toMinutes() / 60f) *
						hourHeight.toPx()
					if (yPos > 1f && yPos < size.height - 1f) {
						drawLine(
							color = hourSeparatorColor,
							start = Offset(6.dp.toPx(), yPos),
							end = Offset(size.width, yPos),
							strokeWidth = 0.75f,
						)
					}
				}
			}
	) {
		hourList.forEach { hour ->
			val topOffset = hourHeight *
				(Duration.between(startTime, hour.startTime.toJavaLocalTime()).toMinutes() / 60f)

			val height = hourHeight *
				(Duration.between(hour.startTime.toJavaLocalTime(), hour.endTime.toJavaLocalTime()).toMinutes() / 60f)

			Box(
				modifier = Modifier
					.offset(y = topOffset)
					.height(height)
					.fillMaxWidth()
			) {
				if (label != null) {
					label(hour)
				} else {
					val durationMins = (hour.endTime.hour * 60 + hour.endTime.minute) -
						(hour.startTime.hour * 60 + hour.startTime.minute)
					WeekViewSidebarLabel(
						hour = hour,
						hideTimeStamps = hideTimeStamps,
						slotHeight = hourHeight * (durationMins.coerceAtLeast(1) / 60f),
						is24Hour = is24Hour,
					)
				}
			}
		}
	}
}
