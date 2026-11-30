package com.sapuseven.untis.feature.infocenter.pages

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.sapuseven.untis.core.model.officehours.OfficeHour
import com.sapuseven.untis.core.ui.dev.DemoDataMasker
import com.sapuseven.untis.core.ui.dev.LocalDemoMode
import com.sapuseven.untis.feature.infocenter.LocalInfoCenterContentPadding
import com.sapuseven.untis.feature.infocenter.LocalInfoCenterScrollBehavior
import com.sapuseven.untis.feature.infocenter.R
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.toJavaLocalDateTime
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun InfoCenterOfficeHours(uiState: OfficeHoursUiState) {
	val infoPadding = LocalInfoCenterContentPadding.current
	val scrollBehavior = LocalInfoCenterScrollBehavior.current
	val scrollModifier = scrollBehavior?.let { Modifier.nestedScroll(it.nestedScrollConnection) } ?: Modifier

	Crossfade(targetState = uiState, label = "InfoCenter Office Hours Content") { state ->
		when (state) {
			OfficeHoursUiState.Loading -> Box(Modifier.fillMaxSize().padding(infoPadding)) { InfoCenterLoading() }
			OfficeHoursUiState.Hidden -> {}
			is OfficeHoursUiState.Success -> {
				state.officeHours.fold(
					onSuccess = { officeHours ->
						if (state.isEmpty) {
							Box(Modifier.fillMaxSize().padding(infoPadding)) {
								Text(
									text = stringResource(R.string.feature_infocenter_officehours_empty),
									style = MiuixTheme.textStyles.body1,
									color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
									textAlign = TextAlign.Center,
									modifier = Modifier
										.fillMaxWidth()
										.padding(24.dp)
								)
							}
						} else {
							LazyColumn(
								horizontalAlignment = Alignment.CenterHorizontally,
								verticalArrangement = Arrangement.spacedBy(8.dp),
								contentPadding = PaddingValues(
									start = 12.dp,
									end = 12.dp,
									top = infoPadding.calculateTopPadding() + 8.dp,
									bottom = infoPadding.calculateBottomPadding() + 16.dp
								),
								modifier = Modifier
									.fillMaxSize()
									.then(scrollModifier)
							) {
								items(officeHours) {
									OfficeHourItem(it)
								}
							}
						}
					},
					onFailure = {
						Box(
							Modifier
								.fillMaxSize()
								.padding(infoPadding)
								.padding(horizontal = 12.dp, vertical = 8.dp)
						) { InfoCenterError(it) }
					}
				)
			}
		}
	}
}

@Composable
private fun OfficeHourItem(item: OfficeHour) {
	val isDemoMode = LocalDemoMode.current
	val teacherName = if (isDemoMode) {
		DemoDataMasker.maskTeacherDisplayName(item.teacher.longName, item.teacher.id)
	} else {
		item.teacher.longName
	}
	val roomsLabel = if (isDemoMode) DemoDataMasker.maskRoomLabel(item.displayNameRooms) else item.displayNameRooms
	val phoneLabel = if (isDemoMode && item.registrationInfo.phone?.isNotEmpty() == true) "+49 89 123456" else item.registrationInfo.phone
	val emailLabel = if (isDemoMode && item.registrationInfo.email?.isNotEmpty() == true) "sekretariat@goethe-gym.de" else item.registrationInfo.email
	val body = listOf(
		roomsLabel,
		phoneLabel,
		emailLabel,
	).filter { it?.isNotEmpty() == true }.joinToString("\n")

	InfoCenterCard(modifier = Modifier.fillMaxWidth()) {
		Column(
			verticalArrangement = Arrangement.spacedBy(4.dp),
			modifier = Modifier
				.fillMaxWidth()
				.padding(16.dp)
		) {
			if (isValidDisplayTimestamp(item.startDateTime) && isValidDisplayTimestamp(item.endDateTime)) {
				Text(
					text = formatOfficeHourTime(item.startDateTime, item.endDateTime),
					style = MiuixTheme.textStyles.footnote1,
					color = MiuixTheme.colorScheme.primary
				)
			}
			Text(
				text = teacherName,
				style = MiuixTheme.textStyles.body1,
				fontWeight = FontWeight.SemiBold,
				color = MiuixTheme.colorScheme.onSurface
			)
			if (body.isNotBlank()) {
				Text(
					text = body,
					style = MiuixTheme.textStyles.body2,
					color = MiuixTheme.colorScheme.onSurfaceVariantSummary
				)
			}
		}
	}
}

@Composable
private fun formatOfficeHourTime(
	startDateTime: LocalDateTime,
	endDateTime: LocalDateTime,
): String {
	return stringResource(
		if (startDateTime.dayOfYear == endDateTime.dayOfYear)
			R.string.feature_infocenter_timeformat_sameday
		else
			R.string.feature_infocenter_timeformat,
		startDateTime.toJavaLocalDateTime()
			.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)),
		startDateTime.toJavaLocalDateTime()
			.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)),
		endDateTime.toJavaLocalDateTime()
			.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)),
		endDateTime.toJavaLocalDateTime()
			.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
	)
}

sealed interface OfficeHoursUiState {
	data object Loading : OfficeHoursUiState

	data object Hidden : OfficeHoursUiState

	data class Success(
		val officeHours: Result<List<OfficeHour>>
	) : OfficeHoursUiState {
		val isEmpty: Boolean get() = officeHours.getOrDefault(emptyList()).isEmpty()
	}
}
