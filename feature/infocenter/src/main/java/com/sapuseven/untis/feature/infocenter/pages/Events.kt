package com.sapuseven.untis.feature.infocenter.pages

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sapuseven.untis.core.model.timetable.Element
import com.sapuseven.untis.core.model.timetable.Exam
import com.sapuseven.untis.core.model.timetable.Homework
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraHaptic
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.rememberUltraHaptics
import com.sapuseven.untis.core.ui.dialogs.AddCustomHomeworkDialog
import com.sapuseven.untis.feature.infocenter.LocalInfoCenterContentPadding
import com.sapuseven.untis.feature.infocenter.LocalInfoCenterScrollBehavior
import com.sapuseven.untis.feature.infocenter.R
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.toJavaLocalDate
import kotlinx.datetime.toJavaLocalDateTime
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Ok
import top.yukonga.miuix.kmp.icon.glass.Add
import top.yukonga.miuix.kmp.icon.glass.Delete
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun InfoCenterEvents(
	uiState: EventsUiState,
	subjects: List<Element> = emptyList(),
	onAddCustomHomework: (subject: Element?, endDate: LocalDate, text: String) -> Unit = { _, _, _ -> },
	onToggleCustomHomework: (homeworkId: Long, completed: Boolean) -> Unit = { _, _ -> },
	onDeleteCustomHomework: (homeworkId: Long) -> Unit = {},
) {
	val infoPadding = LocalInfoCenterContentPadding.current
	val scrollBehavior = LocalInfoCenterScrollBehavior.current
	val scrollModifier = scrollBehavior?.let { Modifier.nestedScroll(it.nestedScrollConnection) } ?: Modifier
	val performHaptic = rememberUltraHaptics()
	var showAddDialog by remember { mutableStateOf(false) }

	Crossfade(targetState = uiState, label = "InfoCenter Events Content") { state ->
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
			item {
				SmallTitle(
					text = stringResource(R.string.feature_infocenter_exam),
					insideMargin = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
					modifier = Modifier.fillMaxWidth()
				)
			}

			when (state) {
				EventsUiState.Loading -> item { InfoCenterLoading() }
				is EventsUiState.Success -> {
					state.exams.fold(
						onSuccess = {
							if (state.isExamsEmpty) {
								item {
									Text(
										text = stringResource(R.string.feature_infocenter_exams_empty),
										style = MiuixTheme.textStyles.body1,
										color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
										textAlign = TextAlign.Center,
										modifier = Modifier
											.fillMaxWidth()
											.padding(12.dp)
									)
								}
							} else {
								items(it) { item -> ExamItem(item) }
							}
						},
						onFailure = { item { InfoCenterError(it) } }
					)
				}
			}

			item {
				Row(
					verticalAlignment = Alignment.CenterVertically,
					horizontalArrangement = Arrangement.SpaceBetween,
					modifier = Modifier
						.fillMaxWidth()
						.padding(start = 12.dp, end = 4.dp, top = 12.dp, bottom = 4.dp)
				) {
					SmallTitle(
						text = stringResource(R.string.feature_infocenter_homework),
						insideMargin = PaddingValues(0.dp),
					)
					Row(
						verticalAlignment = Alignment.CenterVertically,
						horizontalArrangement = Arrangement.spacedBy(4.dp),
						modifier = Modifier
							.clip(SquircleShape(10.dp))
							.background(MiuixTheme.colorScheme.primary.copy(alpha = 0.14f))
							.clickable {
								performHaptic(UltraHaptic.Tap)
								showAddDialog = true
							}
							.padding(horizontal = 10.dp, vertical = 5.dp)
					) {
						Icon(
							imageVector = MiuixIcons.Glass.Add,
							contentDescription = null,
							tint = MiuixTheme.colorScheme.primary,
							modifier = Modifier.size(15.dp),
						)
						Text(
							text = stringResource(id = com.sapuseven.untis.core.ui.R.string.core_ui_homework_add),
							fontSize = 12.sp,
							fontWeight = FontWeight.SemiBold,
							color = MiuixTheme.colorScheme.primary,
						)
					}
				}
			}

			when (state) {
				EventsUiState.Loading -> item { InfoCenterLoading() }
				is EventsUiState.Success -> {
					state.homework.fold(
						onSuccess = {
							if (state.isHomeworkEmpty) {
								item {
									Text(
										text = stringResource(R.string.feature_infocenter_homework_empty),
										style = MiuixTheme.textStyles.body1,
										color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
										textAlign = TextAlign.Center,
										modifier = Modifier
											.fillMaxWidth()
											.padding(12.dp)
									)
								}
							} else {
								items(it, key = { hw -> hw.id }) { item ->
									HomeworkItem(
										item = item,
										onToggleComplete = { completed ->
											onToggleCustomHomework(item.id, completed)
										},
										onDelete = {
											onDeleteCustomHomework(item.id)
										},
									)
								}
							}
						},
						onFailure = { item { InfoCenterError(it) } }
					)
				}
			}
		}
	}

	AddCustomHomeworkDialog(
		show = showAddDialog,
		subjects = subjects,
		initialSubject = null,
		initialDueDate = java.time.LocalDate.now().plusDays(1),
		minDate = java.time.LocalDate.now(),
		onDismiss = { showAddDialog = false },
		onSave = { subject, text, dueJavaDate ->
			onAddCustomHomework(
				subject,
				LocalDate(dueJavaDate.year, dueJavaDate.monthValue, dueJavaDate.dayOfMonth),
				text,
			)
		},
	)
}

@Composable
private fun ExamItem(item: Exam) {
	val subject = item.subject?.shortName.orEmpty()
	InfoCenterCard(modifier = Modifier.fillMaxWidth()) {
		Column(
			verticalArrangement = Arrangement.spacedBy(4.dp),
			modifier = Modifier
				.fillMaxWidth()
				.padding(16.dp)
		) {
			if (isValidDisplayTimestamp(item.startDateTime) && isValidDisplayTimestamp(item.endDateTime)) {
				Text(
					text = formatExamTime(item.startDateTime, item.endDateTime),
					style = MiuixTheme.textStyles.footnote1,
					color = MiuixTheme.colorScheme.primary
				)
			}
			Text(
				text = item.name?.takeIf { subject.isEmpty() || it.contains(subject) }
					?: stringResource(
						R.string.feature_infocenter_events_exam_name_long,
						subject,
						item.name ?: subject
					),
				style = MiuixTheme.textStyles.body1,
				fontWeight = FontWeight.SemiBold,
				color = MiuixTheme.colorScheme.onSurface
			)
		}
	}
}

@Composable
private fun HomeworkItem(
	item: Homework,
	onToggleComplete: (Boolean) -> Unit,
	onDelete: () -> Unit,
) {
	val isDark = LocalIsDarkTheme.current
	val performHaptic = rememberUltraHaptics()
	InfoCenterCard(modifier = Modifier.fillMaxWidth()) {
		Row(
			verticalAlignment = Alignment.CenterVertically,
			modifier = Modifier
				.fillMaxWidth()
				.padding(16.dp)
		) {
			if (item.isCustom) {
				Box(
					contentAlignment = Alignment.Center,
					modifier = Modifier
						.size(26.dp)
						.clip(CircleShape)
						.background(
							if (item.completed) MiuixTheme.colorScheme.primary
							else Color.Transparent
						)
						.border(
							width = 1.6.dp,
							color = if (item.completed) MiuixTheme.colorScheme.primary else UltraPalette.textMuted(isDark),
							shape = CircleShape,
						)
						.clickable {
							performHaptic(if (!item.completed) UltraHaptic.Confirm else UltraHaptic.Tick)
							onToggleComplete(!item.completed)
						}
				) {
					if (item.completed) {
						Icon(
							imageVector = MiuixIcons.Ok,
							contentDescription = stringResource(id = com.sapuseven.untis.core.ui.R.string.core_ui_homework_mark_done),
							tint = MiuixTheme.colorScheme.onPrimary,
							modifier = Modifier.size(15.dp),
						)
					}
				}
				Spacer(Modifier.width(12.dp))
			}

			Column(
				verticalArrangement = Arrangement.spacedBy(4.dp),
				modifier = Modifier.weight(1f)
			) {
				val hasValidDueDate = isValidDisplayDate(item.endDate)
				if (hasValidDueDate || item.isCustom) {
					Row(
						verticalAlignment = Alignment.CenterVertically,
						horizontalArrangement = Arrangement.spacedBy(8.dp),
					) {
						if (hasValidDueDate) {
							Text(
								text = item.endDate.toJavaLocalDate()
									.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)),
								style = MiuixTheme.textStyles.footnote1,
								color = MiuixTheme.colorScheme.primary
							)
						}
						if (item.isCustom) {
							Text(
								text = stringResource(id = com.sapuseven.untis.core.ui.R.string.core_ui_homework_personal_badge),
								fontSize = 10.5.sp,
								fontWeight = FontWeight.Medium,
								color = MiuixTheme.colorScheme.primary,
								modifier = Modifier
									.clip(SquircleShape(6.dp))
									.background(MiuixTheme.colorScheme.primary.copy(alpha = 0.14f))
									.padding(horizontal = 6.dp, vertical = 2.dp)
							)
						}
					}
				}
				item.subject?.let {
					Text(
						text = it.longName.ifBlank { it.shortName },
						style = MiuixTheme.textStyles.body1,
						fontWeight = FontWeight.SemiBold,
						color = if (item.completed) UltraPalette.textMuted(isDark) else MiuixTheme.colorScheme.onSurface
					)
				}
				if (item.text.isNotBlank()) {
					Text(
						text = item.text,
						style = TextStyle(
							fontSize = MiuixTheme.textStyles.body2.fontSize,
							textDecoration = if (item.completed) TextDecoration.LineThrough else TextDecoration.None,
						),
						color = if (item.completed) UltraPalette.textMuted(isDark) else MiuixTheme.colorScheme.onSurfaceVariantSummary
					)
				}
			}

			if (item.isCustom) {
				IconButton(
					onClick = {
						performHaptic(UltraHaptic.Tap)
						onDelete()
					}
				) {
					Icon(
						imageVector = MiuixIcons.Glass.Delete,
						contentDescription = stringResource(id = com.sapuseven.untis.core.ui.R.string.core_ui_homework_delete),
						tint = UltraPalette.textMuted(isDark),
						modifier = Modifier.size(18.dp),
					)
				}
			}
		}
	}
}

@Composable
private fun formatExamTime(startDateTime: LocalDateTime, endDateTime: LocalDateTime): String {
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

sealed interface EventsUiState {
	data object Loading : EventsUiState

	data class Success(
		val exams: Result<List<Exam>>,
		val homework: Result<List<Homework>>
	) : EventsUiState {
		constructor(exams: List<Exam>, homework: List<Homework>) : this(
			Result.success(exams),
			Result.success(homework)
		)

		val isExamsEmpty: Boolean
			get() = exams.getOrNull()?.isEmpty() ?: true

		val isHomeworkEmpty: Boolean
			get() = homework.getOrNull()?.isEmpty() ?: true
	}
}
