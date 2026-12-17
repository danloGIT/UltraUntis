package com.sapuseven.untis.feature.infocenter.pages

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.MessageBubble
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.UltraSurfaceCard
import com.sapuseven.untis.core.ui.common.ultraPressScale
import com.sapuseven.untis.core.ui.common.ultraShimmer
import com.sapuseven.untis.feature.infocenter.R
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun InfoCenterCard(
	modifier: Modifier = Modifier,
	insideMargin: PaddingValues = PaddingValues(0.dp),
	backgroundColor: Color? = null,
	onClick: (() -> Unit)? = null,
	content: @Composable ColumnScope.() -> Unit,
) {
	UltraSurfaceCard(
		modifier = modifier,
		cornerRadius = 16.dp,
		insideMargin = insideMargin,
		backgroundColor = backgroundColor,
		onClick = onClick,
		content = content,
	)
}

@Composable
internal fun TabularMetricText(
	text: String,
	color: Color,
	fontSize: androidx.compose.ui.unit.TextUnit = 12.sp,
	fontWeight: FontWeight = FontWeight.Medium,
	modifier: Modifier = Modifier,
) {
	Text(
		text = text,
		style = TextStyle(
			fontFeatureSettings = "tnum",
			fontSize = fontSize,
			fontWeight = fontWeight,
		),
		color = color,
		modifier = modifier,
	)
}

@Composable
internal fun EditorialKickerText(
	text: String,
	isDark: Boolean = LocalIsDarkTheme.current,
	color: Color = UltraPalette.textMuted(isDark),
	modifier: Modifier = Modifier,
) {
	Text(
		text = text,
		fontSize = 11.5.sp,
		fontWeight = FontWeight.Medium,
		color = color,
		modifier = modifier,
	)
}

internal fun isValidDisplayTimestamp(dateTime: LocalDateTime?): Boolean {
	if (dateTime == null || dateTime.year < 2000) return false
	return dateTime.toInstant(TimeZone.currentSystemDefault()).toEpochMilliseconds() > 0L
}

internal fun isValidDisplayDate(date: LocalDate?): Boolean =
	date != null && date.year >= 2000

@Composable
internal fun CardLoading() {
	InfoCenterCard(
		modifier = Modifier
			.fillMaxWidth()
			.height(92.dp)
	) {
		Box(
			modifier = Modifier
				.fillMaxSize()
				.ultraShimmer(visible = true, cornerRadius = 16.dp)
		)
	}
}

@Composable
internal fun InfoCenterLoading() {
	Column(
		verticalArrangement = Arrangement.spacedBy(8.dp),
		modifier = Modifier
			.fillMaxWidth()
			.padding(horizontal = 16.dp, vertical = 12.dp)
	) {
		Box(
			modifier = Modifier
				.fillMaxWidth(0.75f)
				.height(18.dp)
				.ultraShimmer(visible = true, cornerRadius = 6.dp)
		)
		Box(
			modifier = Modifier
				.fillMaxWidth()
				.height(14.dp)
				.ultraShimmer(visible = true, cornerRadius = 6.dp)
		)
	}
}

@Composable
internal fun InfoCenterError(
	error: Throwable,
	onRetry: (() -> Unit)? = null,
) {
	Column(
		verticalArrangement = Arrangement.spacedBy(8.dp),
		modifier = Modifier.fillMaxWidth(),
	) {
		MessageBubble(
			modifier = Modifier.fillMaxWidth(),
			icon = {
				Icon(
					painter = painterResource(id = com.sapuseven.untis.core.ui.R.drawable.core_ui_error),
					contentDescription = stringResource(id = R.string.feature_infocenter_error)
				)
			},
			messageText = R.string.feature_infocenter_errormessagedictionary_generic,
			messageTextRaw = error.message
		)
		if (onRetry != null) {
			val shape = SquircleShape(10.dp)
			val interaction = remember { MutableInteractionSource() }
			Row(
				horizontalArrangement = Arrangement.End,
				modifier = Modifier.fillMaxWidth()
			) {
				Box(
					contentAlignment = Alignment.Center,
					modifier = Modifier
						.ultraPressScale(interaction, pressedScale = 0.95f)
						.clip(shape)
						.background(MiuixTheme.colorScheme.primaryContainer)
						.clickable(
							interactionSource = interaction,
							indication = LocalIndication.current,
							onClick = onRetry,
						)
						.padding(horizontal = 14.dp, vertical = 7.dp)
				) {
					Text(
						text = stringResource(id = com.sapuseven.untis.core.ui.R.string.all_reload),
						fontSize = 12.5.sp,
						fontWeight = FontWeight.SemiBold,
						color = MiuixTheme.colorScheme.onPrimaryContainer,
					)
				}
			}
		}
	}
}

@Preview
@Composable
private fun InfoCenterLoadingPreview() {
	InfoCenterLoading()
}
