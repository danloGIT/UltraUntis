package com.sapuseven.untis.feature.infocenter.pages

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sapuseven.untis.core.model.absences.Absence
import com.sapuseven.untis.core.model.absences.Excuse
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.LocalAnimationSpeedScale
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.UltraSurfaceCard
import com.sapuseven.untis.core.ui.common.ultraDuration
import com.sapuseven.untis.core.ui.common.ultraEntrance
import com.sapuseven.untis.core.ui.common.ultraSpring
import com.sapuseven.untis.feature.infocenter.LocalInfoCenterContentPadding
import com.sapuseven.untis.feature.infocenter.LocalInfoCenterScrollBehavior
import com.sapuseven.untis.feature.infocenter.LocalInfoCenterScrollToTopSignal
import com.sapuseven.untis.feature.infocenter.R
import kotlinx.datetime.toJavaLocalDateTime
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun InfoCenterAbsences(
	uiState: AbsencesUiState,
	onRetry: () -> Unit = {},
) {
	val infoPadding = LocalInfoCenterContentPadding.current
	val scrollBehavior = LocalInfoCenterScrollBehavior.current
	val scrollToTopSignal = LocalInfoCenterScrollToTopSignal.current
	val scrollModifier = scrollBehavior?.let { Modifier.nestedScroll(it.nestedScrollConnection) } ?: Modifier
	val listState = rememberLazyListState()
	val isDark = LocalIsDarkTheme.current
	val speedScale = LocalAnimationSpeedScale.current

	LaunchedEffect(scrollToTopSignal) {
		if (scrollToTopSignal > 0) {
			listState.animateScrollToItem(0)
		}
	}

	AnimatedContent(
		targetState = uiState,
		transitionSpec = {
			(fadeIn(tween(ultraDuration(220, speedScale), easing = FastOutSlowInEasing)) +
				slideInVertically(ultraSpring(dampingRatio = 0.82f, baseStiffness = 380f, speedScale = speedScale)) { it / 24 } +
				scaleIn(ultraSpring(dampingRatio = 0.84f, baseStiffness = 400f, speedScale = speedScale), initialScale = 0.98f)) togetherWith
				fadeOut(tween(ultraDuration(150, speedScale)))
		},
		label = "InfoCenter Absences Content",
	) { state ->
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
							val excusedCount = absences.count { it.excuse?.excused == true }
							val unexcusedCount = absences.size - excusedCount
							val targetRatio = if (absences.isNotEmpty()) (excusedCount.toFloat() / absences.size).coerceIn(0f, 1f) else 1f
							var appeared by remember { mutableStateOf(false) }
							LaunchedEffect(Unit) { appeared = true }
							val animatedRatio by animateFloatAsState(
								targetValue = if (appeared) targetRatio else 0f,
								animationSpec = ultraSpring(dampingRatio = 0.76f, baseStiffness = 280f, speedScale = speedScale),
								label = "excusedRatioProgress",
							)

							LazyColumn(
								state = listState,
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
								item(key = "absences-asymmetric-ledger") {
									Row(
										horizontalArrangement = Arrangement.spacedBy(8.dp),
										modifier = Modifier
											.fillMaxWidth()
											.height(IntrinsicSize.Min)
											.ultraEntrance(index = 0)
									) {
										InfoCenterCard(
											modifier = Modifier
												.weight(1.55f)
												.fillMaxHeight()
										) {
											Column(
												verticalArrangement = Arrangement.spacedBy(8.dp),
												modifier = Modifier.padding(14.dp)
											) {
												EditorialKickerText(
													text = stringResource(id = R.string.feature_infocenter_absences_summary_title),
													isDark = isDark,
												)
												TabularMetricText(
													text = stringResource(id = R.string.feature_infocenter_absences_count_excused, excusedCount),
													color = UltraPalette.textPrimary(isDark),
													fontSize = 17.sp,
													fontWeight = FontWeight.Bold,
												)
												Row(
													horizontalArrangement = Arrangement.spacedBy(2.dp),
													modifier = Modifier
														.fillMaxWidth()
														.height(6.dp)
														.clip(RoundedCornerShape(3.dp))
														.background(UltraPalette.hairline(isDark))
												) {
													if (animatedRatio > 0.005f) {
														Box(
															modifier = Modifier
																.fillMaxWidth(animatedRatio)
																.fillMaxHeight()
																.background(MiuixTheme.colorScheme.primary)
														)
													}
												}
											}
										}
										UltraSurfaceCard(
											cornerRadius = 16.dp,
											insideMargin = PaddingValues(14.dp),
											modifier = Modifier
												.weight(1f)
												.fillMaxHeight()
										) {
											Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
												EditorialKickerText(
													text = stringResource(id = R.string.feature_infocenter_absence_unexcused),
													isDark = isDark,
												)
												TabularMetricText(
													text = unexcusedCount.toString(),
													color = if (unexcusedCount > 0) MiuixTheme.colorScheme.error else UltraPalette.textPrimary(isDark),
													fontSize = 22.sp,
													fontWeight = FontWeight.Bold,
												)
											}
										}
									}
								}

								itemsIndexed(
									items = absences,
									key = { idx, item -> "abs-$idx-${item.startDateTime}-${item.endDateTime}" }
								) { idx, item ->
									AbsenceItem(
										item = item,
										isDark = isDark,
										modifier = Modifier
											.animateItem(
												fadeInSpec = tween(ultraDuration(200, speedScale)),
												fadeOutSpec = tween(ultraDuration(140, speedScale)),
												placementSpec = ultraSpring(dampingRatio = 0.80f, baseStiffness = 380f, speedScale = speedScale),
											)
											.then(if (idx < 6) Modifier.ultraEntrance(index = idx + 1) else Modifier),
									)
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
						) { InfoCenterError(it, onRetry = onRetry) }
					}
				)
			}
		}
	}
}

@Composable
private fun AbsenceItem(
	item: Absence,
	isDark: Boolean,
	modifier: Modifier = Modifier,
) {
	val excused = item.excuse?.excused ?: false
	val statusColor = if (excused) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.error

	InfoCenterCard(
		modifier = modifier.fillMaxWidth(),
	) {
		Column(
			verticalArrangement = Arrangement.spacedBy(6.dp),
			modifier = Modifier
				.fillMaxWidth()
				.padding(horizontal = 16.dp, vertical = 12.dp)
		) {
			Row(
				verticalAlignment = Alignment.CenterVertically,
				horizontalArrangement = Arrangement.SpaceBetween,
				modifier = Modifier.fillMaxWidth()
			) {
				if (isValidDisplayTimestamp(item.startDateTime)) {
					TabularMetricText(
						text = item.startDateTime.toJavaLocalDateTime()
							.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)),
						color = UltraPalette.textPrimary(isDark),
						fontSize = 15.sp,
						fontWeight = FontWeight.SemiBold,
					)
				}
				if (isValidDisplayTimestamp(item.startDateTime) && isValidDisplayTimestamp(item.endDateTime)) {
					TabularMetricText(
						text = stringResource(
							R.string.feature_infocenter_absences_timerange,
							item.startDateTime.toJavaLocalDateTime()
								.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)),
							item.endDateTime.toJavaLocalDateTime()
								.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
						),
						color = UltraPalette.textSecondary(isDark),
						fontSize = 12.sp,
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
				color = UltraPalette.textSecondary(isDark),
			)

			if (item.text.isNotBlank()) {
				Text(
					text = item.text,
					style = MiuixTheme.textStyles.body2,
					color = UltraPalette.textPrimary(isDark),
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
				fontSize = 11.5.sp,
				fontWeight = FontWeight.SemiBold,
				color = statusColor,
				modifier = Modifier
					.clip(SquircleShape(8.dp))
					.background(statusColor.copy(alpha = 0.12f))
					.padding(horizontal = 8.dp, vertical = 3.dp),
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
