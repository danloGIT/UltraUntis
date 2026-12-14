package com.sapuseven.untis.core.ui.datepicker

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import com.sapuseven.untis.core.ui.common.UltraTheme
import io.github.suqi8.coui.kmp.basic.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.sapuseven.untis.core.ui.common.conditional
import com.sapuseven.untis.core.ui.common.ifNotNull
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.TemporalAdjusters
import java.util.Locale

@Composable
fun DatePickerGrid(
	date: LocalDate,
	selectedDay: LocalDate,
	onClick: (day: LocalDate) -> Unit
) {
	Column {
		Row(
			modifier = Modifier.padding(bottom = 8.dp)
		) {
			(1..WEEK_LENGTH).forEach {
				DatePickerGridItem(
					text = DayOfWeek.of(it)
						.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
					modifier = Modifier
						.weight(1f)
						.aspectRatio(1f),
					defaultTextColor = UltraTheme.colorScheme.onSurface
				)
			}
		}

		val weekRange = date.with(TemporalAdjusters.firstDayOfMonth()).dayOfMonth..date.with(TemporalAdjusters.lastDayOfMonth()).dayOfMonth
		val emptySpacesBefore = date.with(TemporalAdjusters.firstDayOfMonth()).dayOfWeek.minus(1).value
		val emptySpacesAfter = WEEK_LENGTH * MAX_WEEK_LINES - emptySpacesBefore - weekRange.count()

		LazyVerticalGrid(
			modifier = Modifier
				.fillMaxWidth(),
			columns = GridCells.Fixed(WEEK_LENGTH),
			userScrollEnabled = false,
			content = {
				items(emptySpacesBefore) {
					DatePickerGridItem(
						text = "",
						modifier = Modifier
							.fillMaxWidth()
							.aspectRatio(1f, true)
					)
				}

				items(weekRange.toList()) {
					val day = date.withDayOfMonth(it)

					DatePickerGridItem(
						text = day.format(DateTimeFormatter.ofPattern("d")),
						modifier = Modifier
							.fillMaxWidth()
							.aspectRatio(1f, true),
						isToday = day == LocalDate.now(),
						isSelected = day == selectedDay
					) {
						onClick(day)
					}

					/*if (it > 0) {
						val day = getGeneratedDay(it, currentMonth, currentYear)
						val isCurrentDay = day == currentDay
						KalendarDay(
							kalendarDay = day.toKalendarDay(),
							modifier = Modifier,
							kalendarEvents = kalendarEvents,
							isCurrentDay = isCurrentDay,
							onCurrentDayClick = { kalendarDay, events ->
								selectedKalendarDate.value = kalendarDay.localDate
								onCurrentDayClick(kalendarDay, events)
							},
							selectedKalendarDay = selectedKalendarDate.value,
							kalendarDayColors = kalendarDayColors,
							dotColor = kalendarThemeColor.headerTextColor,
							dayBackgroundColor = kalendarThemeColor.dayBackgroundColor,
						)
					}*/
				}

				items(emptySpacesAfter) {
					DatePickerGridItem(
						text = "",
						modifier = Modifier
							.fillMaxWidth()
							.aspectRatio(1f, true)
					)
				}
			}
		)
	}
}

@Composable
fun DatePickerGridItem(
	text: String,
	modifier: Modifier = Modifier,
	isToday: Boolean = false,
	isSelected: Boolean = false,
	defaultTextColor: Color = UltraTheme.colorScheme.onSurfaceVariantSummary,
	onClick: (() -> Unit)? = null
) {
	Box(
		modifier = modifier
			.clip(CircleShape)
			.conditional(isSelected) {
				background(UltraTheme.colorScheme.primaryContainer)
			}
			.conditional(!isSelected) {
				Modifier
					.conditional(isToday) {
						border(1.dp, UltraTheme.colorScheme.secondary, CircleShape)
					}
					.ifNotNull(onClick) {
						clickable(onClick = it)
					}
			},
		contentAlignment = Alignment.Center
	) {
		Text(
			text = text,
			color = if (isSelected)
				UltraTheme.colorScheme.onPrimaryContainer
			else if (isToday)
				UltraTheme.colorScheme.secondary
			else
				defaultTextColor,
			style = UltraTheme.textStyles.title4
		)
	}
}

private const val WEEK_LENGTH = 7
private const val MAX_WEEK_LINES = 6
