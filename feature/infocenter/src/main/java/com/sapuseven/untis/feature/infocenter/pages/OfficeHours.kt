package com.sapuseven.untis.feature.infocenter.pages

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sapuseven.untis.core.model.officehours.OfficeHour
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.LocalAnimationSpeedScale
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.UltraSurfaceCard
import com.sapuseven.untis.core.ui.common.ultraDuration
import com.sapuseven.untis.core.ui.common.ultraEntrance
import com.sapuseven.untis.core.ui.common.ultraSpring
import com.sapuseven.untis.core.ui.dev.DemoDataMasker
import com.sapuseven.untis.core.ui.dev.LocalDemoMode
import com.sapuseven.untis.feature.infocenter.LocalInfoCenterContentPadding
import com.sapuseven.untis.feature.infocenter.LocalInfoCenterScrollBehavior
import com.sapuseven.untis.feature.infocenter.LocalInfoCenterScrollToTopSignal
import com.sapuseven.untis.feature.infocenter.R
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.toJavaLocalDateTime
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun InfoCenterOfficeHours(
	uiState: OfficeHoursUiState,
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
		label = "InfoCenter Office Hours Content",
	) { state ->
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
								item(key = "officehours-asymmetric-summary") {
									val firstSlot = officeHours.firstOrNull()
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
												verticalArrangement = Arrangement.spacedBy(4.dp),
												modifier = Modifier.padding(14.dp)
											) {
												EditorialKickerText(
													text = stringResource(id = R.string.feature_infocenter_officehours_upcoming),
													isDark = isDark,
												)
												Text(
													text = firstSlot?.teacher?.longName.orEmpty().ifBlank {
														stringResource(id = R.string.feature_infocenter_page_officehours)
													},
													fontSize = 15.sp,
													fontWeight = FontWeight.SemiBold,
													color = UltraPalette.textPrimary(isDark),
													maxLines = 1,
													overflow = TextOverflow.Ellipsis,
												)
												if (firstSlot != null && isValidDisplayTimestamp(firstSlot.startDateTime)) {
													TabularMetricText(
														text = firstSlot.startDateTime.toJavaLocalDateTime()
															.format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)),
														color = MiuixTheme.colorScheme.primary,
														fontSize = 12.sp,
													)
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
													text = stringResource(id = R.string.feature_infocenter_page_officehours),
													isDark = isDark,
												)
												TabularMetricText(
													text = officeHours.size.toString(),
													color = MiuixTheme.colorScheme.primary,
													fontSize = 22.sp,
													fontWeight = FontWeight.Bold,
												)
											}
										}
									}
								}

								itemsIndexed(
									items = officeHours,
									key = { idx, item -> "oh-$idx-${item.teacher.id}-${item.startDateTime}" }
								) { idx, item ->
									OfficeHourItem(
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
private fun OfficeHourItem(
	item: OfficeHour,
	isDark: Boolean,
	modifier: Modifier = Modifier,
) {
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

	InfoCenterCard(
		modifier = modifier.fillMaxWidth(),
	) {
		Column(
			verticalArrangement = Arrangement.spacedBy(4.dp),
			modifier = Modifier
				.fillMaxWidth()
				.padding(horizontal = 16.dp, vertical = 12.dp)
		) {
			if (isValidDisplayTimestamp(item.startDateTime) && isValidDisplayTimestamp(item.endDateTime)) {
				TabularMetricText(
					text = formatOfficeHourTime(item.startDateTime, item.endDateTime),
					color = MiuixTheme.colorScheme.primary,
					fontSize = 12.sp,
				)
			}
			Text(
				text = teacherName,
				style = MiuixTheme.textStyles.body1,
				fontWeight = FontWeight.SemiBold,
				color = UltraPalette.textPrimary(isDark),
			)
			if (body.isNotBlank()) {
				Text(
					text = body,
					style = MiuixTheme.textStyles.body2,
					color = UltraPalette.textSecondary(isDark),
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
