package com.sapuseven.untis.feature.timetable.weekview

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.TextStyles

data class WeekViewEventStyle(
	val padding: Int,
	val cornerRadius: Int,
	val lessonNameStyle: TextStyle,
	val lessonInfoStyle: TextStyle,
	val lessonInfoCentered: Boolean,
	val examOutlineEnabled: Boolean = true,
	val irregularOutlineEnabled: Boolean = true,
	val cancelledOutlineEnabled: Boolean = true,
	val cancelledGlowEnabled: Boolean = true,
	val cancelledGlowIntensity: Float = 1.0f,
	val cancelledCrossOutEnabled: Boolean = true,
	val outlineWidthPx: Int = 5,
	val examOutlineColor: Color? = null,
	val irregularOutlineColor: Color? = null,
	val cancelledOutlineColor: Color? = null,
) {
	companion object {
		fun default(): WeekViewEventStyle = WeekViewEventStyle(
			padding = 2,
			cornerRadius = 10,
			lessonNameStyle = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold),
			lessonInfoStyle = TextStyle(fontSize = 11.sp),
			lessonInfoCentered = false,
		)

		fun default(textStyles: TextStyles): WeekViewEventStyle = WeekViewEventStyle(
			padding = 2,
			cornerRadius = 10,
			lessonNameStyle = textStyles.body1.copy(fontSize = 13.sp, fontWeight = FontWeight.Bold),
			lessonInfoStyle = textStyles.footnote1.copy(fontSize = 11.sp),
			lessonInfoCentered = false,
		)
	}
}

val LocalWeekViewEventStyle = staticCompositionLocalOf<WeekViewEventStyle> {
	error("No WeekViewEventStyle provided")
}

@Composable
fun WeekViewStyle(
	weekViewEventStyle: WeekViewEventStyle = WeekViewEventStyle.default(MiuixTheme.textStyles),
	content: @Composable () -> Unit
) {
	CompositionLocalProvider(LocalWeekViewEventStyle provides weekViewEventStyle, content = content)
}
