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
import com.sapuseven.untis.core.model.absences.Absence
import com.sapuseven.untis.core.model.absences.Excuse
import com.sapuseven.untis.feature.infocenter.LocalInfoCenterContentPadding
import com.sapuseven.untis.feature.infocenter.LocalInfoCenterScrollBehavior
import com.sapuseven.untis.feature.infocenter.R
import kotlinx.datetime.toJavaLocalDateTime
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun InfoCenterAbsences(uiState: AbsencesUiState) {
	val infoPadding = LocalInfoCenterContentPadding.current
	val scrollBehavior = LocalInfoCenterScrollBehavior.current
	val scrollModifier = scrollBehavior?.let { Modifier.nestedScroll(it.nestedScrollConnection) } ?: Modifier

	Crossfade(targetState = uiState, label = "InfoCenter Absences Content") { state ->
		when (state) {
			AbsencesUiState.Loading -> Box(Modifier.fillMaxSize().padding(infoPadding)) { InfoCenterLoading() }
			AbsencesUiState.Hidden -> {}
			is AbsencesUiState.Success -> {
				state.absences.fold(
					onSuccess = { absences ->
						if (state.isEmpty) {
							Box(Modifier.fillMaxSize().padding(infoPadding)) {
								Text(
									text = stringResource(R.string.feature_infocenter_absences_empty),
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
								items(absences) {
									AbsenceItem(it)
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
private fun AbsenceItem(item: Absence) {
	val excused = item.excuse?.excused ?: false

	InfoCenterCard(modifier = Modifier.fillMaxWidth()) {
		Column(
			verticalArrangement = Arrangement.spacedBy(4.dp),
			modifier = Modifier
				.fillMaxWidth()
				.padding(16.dp)
		) {
			if (isValidDisplayTimestamp(item.startDateTime)) {
				Text(
					text = item.startDateTime.toJavaLocalDateTime()
						.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG)),
					style = MiuixTheme.textStyles.body1,
					fontWeight = FontWeight.SemiBold,
					color = MiuixTheme.colorScheme.onSurface
				)

				if (isValidDisplayTimestamp(item.endDateTime)) {
					Text(
						text = stringResource(
							R.string.feature_infocenter_absences_timerange,
							item.startDateTime.toJavaLocalDateTime()
								.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)),
							item.endDateTime.toJavaLocalDateTime()
								.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
						),
						style = MiuixTheme.textStyles.body2,
						color = MiuixTheme.colorScheme.onSurfaceVariantSummary
					)
				}
			}

			Text(
				text = stringResource(
					R.string.feature_infocenter_absence_reason,
					if (item.absenceReason.isNotEmpty())
						item.absenceReason.replaceFirstChar { it.uppercase() }
					else
						stringResource(R.string.feature_infocenter_absence_reason_unknown)
				),
				style = MiuixTheme.textStyles.body2,
				color = MiuixTheme.colorScheme.onSurfaceVariantSummary
			)

			if (item.text.isNotBlank()) {
				Text(
					text = item.text,
					style = MiuixTheme.textStyles.body2,
					color = MiuixTheme.colorScheme.onSurface
				)
			}

			Text(
				text = item.excuse?.text?.let {
					stringResource(
						if (excused)
							R.string.feature_infocenter_absence_excused_status
						else
							R.string.feature_infocenter_absence_unexcused_status,
						it
					)
				} ?: stringResource(
					if (excused)
						R.string.feature_infocenter_absence_excused
					else
						R.string.feature_infocenter_absence_unexcused
				),
				style = MiuixTheme.textStyles.footnote1,
				fontWeight = FontWeight.Medium,
				color = if (excused) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.error
			)
		}
	}
}

sealed interface AbsencesUiState {
	data object Loading : AbsencesUiState

	data object Hidden : AbsencesUiState

	data class Success(
		val absences: Result<List<Absence>>,
		val excuses: List<Excuse>
	) : AbsencesUiState {
		val isEmpty: Boolean get() = absences.getOrDefault(emptyList()).isEmpty()
	}
}
