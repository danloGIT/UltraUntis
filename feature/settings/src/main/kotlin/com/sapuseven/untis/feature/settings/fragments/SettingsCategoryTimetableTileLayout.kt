package com.sapuseven.untis.feature.settings.fragments

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraSurfaceCard
import com.sapuseven.untis.core.ui.preferences.PreferenceGroup
import com.sapuseven.untis.core.ui.preferences.SliderPreference
import com.sapuseven.untis.core.ui.preferences.SwitchPreference
import com.sapuseven.untis.feature.settings.R
import com.sapuseven.untis.feature.settings.SettingsViewModel
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import kotlin.math.roundToInt

@Composable
fun SettingsCategoryTimetableTileLayout(viewModel: SettingsViewModel) {
	val userSettings by viewModel.userSettingsDataSource.getSettings().collectAsStateWithLifecycle(initialValue = null)
	val isDark = LocalIsDarkTheme.current

	val paddingDp = (if (userSettings?.hasTimetableItemPadding() == true) userSettings!!.timetableItemPadding else 2).coerceIn(0, 8)
	val cornerDp = (if (userSettings?.hasTimetableItemCornerRadius() == true) userSettings!!.timetableItemCornerRadius else 10).coerceIn(0, 20)
	val boldName = if (userSettings?.hasTimetableBoldLessonName() == true) userSettings!!.timetableBoldLessonName else true
	val centeredInfo = if (userSettings?.hasTimetableCenteredLessonInfo() == true) userSettings!!.timetableCenteredLessonInfo else true
	val nameSizeSp = (if (userSettings?.hasTimetableLessonNameFontSize() == true && userSettings!!.timetableLessonNameFontSize > 0) userSettings!!.timetableLessonNameFontSize else 13).coerceIn(10, 22)
	val infoSizeSp = (if (userSettings?.hasTimetableLessonInfoFontSize() == true && userSettings!!.timetableLessonInfoFontSize > 0) userSettings!!.timetableLessonInfoFontSize else 11).coerceIn(8, 18)

	// Live mini-preview card updating as sliders move
	UltraSurfaceCard(
		cornerRadius = 16.dp,
		insideMargin = PaddingValues(12.dp),
		modifier = Modifier
			.fillMaxWidth()
			.padding(horizontal = 12.dp, vertical = 6.dp),
	) {
		Row(
			modifier = Modifier
				.fillMaxWidth()
				.height(84.dp),
		) {
			SampleTile(
				subject = "Math",
				teacher = "Mueller",
				room = "R204",
				bg = if (isDark) Color(0xFF2B2418) else Color(0xFFFBF3E4),
				accent = if (isDark) Color(0xFFE59D2C) else Color(0xFFC97A00),
				textColor = if (isDark) Color(0xFFF6EDE0) else Color(0xFF2D2006),
				paddingDp = paddingDp,
				cornerDp = cornerDp,
				boldName = boldName,
				centeredInfo = centeredInfo,
				nameSizeSp = nameSizeSp,
				infoSizeSp = infoSizeSp,
				modifier = Modifier.weight(1f),
			)
			SampleTile(
				subject = "Eng",
				teacher = "Schmidt",
				room = "R108",
				bg = if (isDark) Color(0xFF1E2B2A) else Color(0xFFE6F4F1),
				accent = if (isDark) Color(0xFF34C7A9) else Color(0xFF0F8B72),
				textColor = if (isDark) Color(0xFFE4F7F3) else Color(0xFF0D2E27),
				paddingDp = paddingDp,
				cornerDp = cornerDp,
				boldName = boldName,
				centeredInfo = centeredInfo,
				nameSizeSp = nameSizeSp,
				infoSizeSp = infoSizeSp,
				modifier = Modifier.weight(1f),
			)
		}
	}

	PreferenceGroup(stringResource(R.string.feature_settings_group_tile_geometry)) {
		SliderPreference(
			valueRange = 0f..8f,
			steps = 7,
			title = stringResource(R.string.feature_settings_pref_tile_padding),
			leadingContent = {
				Icon(
					painter = painterResource(id = R.drawable.settings_timetable_padding),
					contentDescription = null,
					tint = Color(0xFF5E5CE6),
				)
			},
			showSeekBarValue = true,
			unit = " dp",
			defaultValue = 2f,
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { (if (it.hasTimetableItemPadding()) it.timetableItemPadding else 2).coerceIn(0, 8).toFloat() },
			onValueChange = { timetableItemPadding = it.roundToInt().coerceIn(0, 8) },
		)

		SliderPreference(
			valueRange = 0f..20f,
			steps = 19,
			title = stringResource(R.string.feature_settings_pref_tile_corner_radius),
			leadingContent = {
				Icon(
					painter = painterResource(id = R.drawable.settings_timetable_rounded_corner),
					contentDescription = null,
					tint = Color(0xFFFF4F79),
				)
			},
			showSeekBarValue = true,
			unit = " dp",
			defaultValue = 10f,
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { (if (it.hasTimetableItemCornerRadius()) it.timetableItemCornerRadius else 10).coerceIn(0, 20).toFloat() },
			onValueChange = { timetableItemCornerRadius = it.roundToInt().coerceIn(0, 20) },
		)
	}

	PreferenceGroup(stringResource(R.string.feature_settings_group_typography)) {
		SwitchPreference(
			title = stringResource(R.string.feature_settings_pref_bold_subject),
			leadingContent = {
				Icon(
					painter = painterResource(id = R.drawable.settings_timetable_format_bold),
					contentDescription = null,
					tint = Color(0xFFFF9F0A),
				)
			},
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { if (it.hasTimetableBoldLessonName()) it.timetableBoldLessonName else true },
			onValueChange = { timetableBoldLessonName = it },
		)

		SwitchPreference(
			title = stringResource(R.string.feature_settings_pref_center_lesson_details),
			leadingContent = {
				Icon(
					painter = painterResource(id = R.drawable.settings_timetable_align_center),
					contentDescription = null,
					tint = Color(0xFF00C7BE),
				)
			},
			settingsDataSource = viewModel.userSettingsDataSource,
			value = { if (it.hasTimetableCenteredLessonInfo()) it.timetableCenteredLessonInfo else true },
			onValueChange = { timetableCenteredLessonInfo = it },
		)

		SliderPreference(
			valueRange = 10f..22f,
			steps = 11,
			title = stringResource(R.string.feature_settings_pref_subject_font_size),
			leadingContent = {
				Icon(
					painter = painterResource(id = R.drawable.settings_timetable_font_size),
					contentDescription = null,
					tint = Color(0xFF32ADE6),
				)
			},
			showSeekBarValue = true,
			unit = " sp",
			defaultValue = 13f,
			settingsDataSource = viewModel.userSettingsDataSource,
			value = {
				(if (it.hasTimetableLessonNameFontSize() && it.timetableLessonNameFontSize > 0) it.timetableLessonNameFontSize else 13)
					.coerceIn(10, 22).toFloat()
			},
			onValueChange = { timetableLessonNameFontSize = it.roundToInt().coerceIn(10, 22) },
		)

		SliderPreference(
			valueRange = 8f..18f,
			steps = 9,
			title = stringResource(R.string.feature_settings_pref_details_font_size),
			leadingContent = {
				Icon(
					painter = painterResource(id = R.drawable.settings_timetable_font_size),
					contentDescription = null,
					tint = Color(0xFFBF5AF2),
				)
			},
			showSeekBarValue = true,
			unit = " sp",
			defaultValue = 11f,
			settingsDataSource = viewModel.userSettingsDataSource,
			value = {
				(if (it.hasTimetableLessonInfoFontSize() && it.timetableLessonInfoFontSize > 0) it.timetableLessonInfoFontSize else 11)
					.coerceIn(8, 18).toFloat()
			},
			onValueChange = { timetableLessonInfoFontSize = it.roundToInt().coerceIn(8, 18) },
		)
	}
}

@Composable
private fun SampleTile(
	subject: String,
	teacher: String,
	room: String,
	bg: Color,
	accent: Color,
	textColor: Color,
	paddingDp: Int,
	cornerDp: Int,
	boldName: Boolean,
	centeredInfo: Boolean,
	nameSizeSp: Int,
	infoSizeSp: Int,
	modifier: Modifier = Modifier,
) {
	val align = if (centeredInfo) Alignment.CenterHorizontally else Alignment.Start
	val textAlign = if (centeredInfo) TextAlign.Center else TextAlign.Start
	Box(
		modifier = modifier
			.padding(paddingDp.dp)
			.clip(SquircleShape(cornerDp.dp))
			.background(bg)
			.padding(horizontal = 8.dp, vertical = 6.dp),
	) {
		Box(
			modifier = Modifier
				.align(Alignment.CenterStart)
				.width(3.dp)
				.height(52.dp)
				.clip(RoundedCornerShape(2.dp))
				.background(accent),
		)
		Column(
			horizontalAlignment = align,
			verticalArrangement = Arrangement.SpaceBetween,
			modifier = Modifier
				.fillMaxWidth()
				.padding(start = 8.dp),
		) {
			Text(
				text = subject,
				fontSize = nameSizeSp.sp,
				fontWeight = if (boldName) FontWeight.Bold else FontWeight.Normal,
				color = textColor,
				maxLines = 1,
				overflow = TextOverflow.Ellipsis,
				textAlign = textAlign,
				modifier = Modifier.fillMaxWidth(),
			)
			Column(
				horizontalAlignment = align,
				modifier = Modifier.fillMaxWidth(),
			) {
				Text(
					text = teacher,
					fontSize = (infoSizeSp - 1).coerceAtLeast(8).sp,
					color = textColor.copy(alpha = 0.78f),
					maxLines = 1,
					overflow = TextOverflow.Ellipsis,
					textAlign = textAlign,
					modifier = Modifier.fillMaxWidth(),
				)
				Text(
					text = room,
					fontSize = infoSizeSp.sp,
					fontWeight = FontWeight.Medium,
					color = textColor.copy(alpha = 0.90f),
					maxLines = 1,
					overflow = TextOverflow.Ellipsis,
					textAlign = textAlign,
					modifier = Modifier.fillMaxWidth(),
				)
			}
		}
	}
}
