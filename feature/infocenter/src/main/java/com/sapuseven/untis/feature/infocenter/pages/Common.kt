package com.sapuseven.untis.feature.infocenter.pages

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.sapuseven.untis.core.ui.common.MessageBubble
import com.sapuseven.untis.core.ui.common.UltraSurfaceCard
import com.sapuseven.untis.core.ui.common.ultraShimmer
import com.sapuseven.untis.feature.infocenter.R
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import top.yukonga.miuix.kmp.basic.Icon

@Composable
internal fun InfoCenterCard(
	modifier: Modifier = Modifier,
	insideMargin: PaddingValues = PaddingValues(0.dp),
	onClick: (() -> Unit)? = null,
	content: @Composable ColumnScope.() -> Unit,
) {
	UltraSurfaceCard(
		modifier = modifier,
		cornerRadius = 16.dp,
		insideMargin = insideMargin,
		onClick = onClick,
		content = content,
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
internal fun InfoCenterError(error: Throwable) {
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
}

@Preview
@Composable
private fun InfoCenterLoadingPreview() {
	InfoCenterLoading()
}
