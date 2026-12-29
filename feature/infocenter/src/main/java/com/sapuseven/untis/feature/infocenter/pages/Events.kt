package com.sapuseven.untis.feature.infocenter.pages

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.zIndex
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sapuseven.untis.core.model.timetable.Element
import com.sapuseven.untis.core.model.timetable.Exam
import com.sapuseven.untis.core.model.timetable.Homework
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.LocalAnimationSpeedScale
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraHaptic
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.UltraSurfaceCard
import com.sapuseven.untis.core.ui.common.rememberUltraHaptics
import com.sapuseven.untis.core.ui.common.ultraButtonEdgeGlow
import com.sapuseven.untis.core.ui.common.ultraDuration
import com.sapuseven.untis.core.ui.common.ultraEntrance
import com.sapuseven.untis.core.ui.common.ultraPressScale
import com.sapuseven.untis.core.ui.common.ultraSpring
import com.sapuseven.untis.core.ui.dialogs.AddCustomHomeworkDialog
import com.sapuseven.untis.feature.infocenter.HomeworkStats
import com.sapuseven.untis.feature.infocenter.LocalInfoCenterContentPadding
import com.sapuseven.untis.feature.infocenter.LocalInfoCenterScrollBehavior
import com.sapuseven.untis.feature.infocenter.LocalInfoCenterScrollToTopSignal
import com.sapuseven.untis.feature.infocenter.R
import com.sapuseven.untis.feature.infocenter.computeHomeworkStats
import kotlinx.coroutines.delay
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.daysUntil
import kotlinx.datetime.toJavaLocalDate
import kotlinx.datetime.toJavaLocalDateTime
import kotlinx.datetime.todayIn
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
import kotlin.math.roundToInt

@Composable
fun InfoCenterEvents(
	uiState: EventsUiState,
	subjects: List<Element> = emptyList(),
	homeworkStats: HomeworkStats? = null,
	onAddCustomHomework: (subject: Element?, endDate: LocalDate, text: String) -> Unit = { _, _, _ -> },
	onToggleCustomHomework: (homeworkId: Long, completed: Boolean) -> Unit = { _, _ -> },
	onDeleteCustomHomework: (homeworkId: Long) -> Unit = {},
	onRetry: () -> Unit = {},
) {
	val infoPadding = LocalInfoCenterContentPadding.current
	val scrollBehavior = LocalInfoCenterScrollBehavior.current
	val scrollToTopSignal = LocalInfoCenterScrollToTopSignal.current
	val scrollModifier = scrollBehavior?.let { Modifier.nestedScroll(it.nestedScrollConnection) } ?: Modifier
	val listState = rememberLazyListState()
	val performHaptic = rememberUltraHaptics()
	val isDark = LocalIsDarkTheme.current
	val speedScale = LocalAnimationSpeedScale.current
	val today = remember { Clock.System.todayIn(TimeZone.currentSystemDefault()) }
	var showAddDialog by remember { mutableStateOf(false) }

	LaunchedEffect(scrollToTopSignal) {
		if (scrollToTopSignal > 0) {
			listState.animateScrollToItem(0)
		}
	}

	AnimatedContent(
		targetState = uiState,
		contentKey = { state -> if (state is EventsUiState.Loading) "loading" else "success" },
		transitionSpec = {
			(fadeIn(tween(ultraDuration(220, speedScale), easing = FastOutSlowInEasing)) +
				slideInVertically(ultraSpring(dampingRatio = 0.82f, baseStiffness = 380f, speedScale = speedScale)) { it / 24 } +
				scaleIn(ultraSpring(dampingRatio = 0.84f, baseStiffness = 400f, speedScale = speedScale), initialScale = 0.98f)) togetherWith
				fadeOut(tween(ultraDuration(150, speedScale)))
		},
		label = "InfoCenter Events Content",
	) { state ->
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
			if (state is EventsUiState.Success) {
				val hwItems = state.homework.getOrNull().orEmpty()
				val resolvedStats = homeworkStats ?: computeHomeworkStats(hwItems, today)
				val nextExam = state.exams.getOrNull()
					.orEmpty()
					.filter { it.startDateTime.date >= today }
					.minByOrNull { it.startDateTime }

				item(key = "events-asymmetric-bento") {
					EventsAsymmetricBento(
						stats = resolvedStats,
						nextExam = nextExam,
						today = today,
						isDark = isDark,
						onAddHomework = {
							performHaptic(UltraHaptic.Tap)
							showAddDialog = true
						},
						modifier = Modifier.ultraEntrance(index = 0),
					)
				}
			}

			item(key = "exams-header") {
				SmallTitle(
					text = stringResource(R.string.feature_infocenter_exam),
					insideMargin = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
					modifier = Modifier.fillMaxWidth()
				)
			}

			when (state) {
				EventsUiState.Loading -> item(key = "exams-loading") { InfoCenterLoading() }
				is EventsUiState.Success -> {
					if (state.examsLoading) {
						item(key = "exams-loading") { InfoCenterLoading() }
					} else {
						state.exams.fold(
							onSuccess = { examsList ->
								if (state.isExamsEmpty) {
									item(key = "exams-empty") {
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
									itemsIndexed(examsList, key = { _, it -> "exam-${it.id}-${it.startDateTime}" }) { idx, item ->
										ExamItem(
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
							},
							onFailure = { item(key = "exams-error") { InfoCenterError(it, onRetry = onRetry) } }
						)
					}
				}
			}

			item(key = "homework-header") {
				SmallTitle(
					text = stringResource(R.string.feature_infocenter_homework),
					insideMargin = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
					modifier = Modifier.fillMaxWidth()
				)
			}

			when (state) {
				EventsUiState.Loading -> item(key = "homework-loading") { InfoCenterLoading() }
				is EventsUiState.Success -> {
					if (state.homeworkLoading) {
						item(key = "homework-loading") { InfoCenterLoading() }
					} else {
						state.homework.fold(
							onSuccess = { hwList ->
								if (state.isHomeworkEmpty) {
									item(key = "homework-empty") {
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
									itemsIndexed(hwList, key = { _, hw -> hw.id }) { _, item ->
										HomeworkItem(
											item = item,
											today = today,
											onToggleComplete = { completed ->
												onToggleCustomHomework(item.id, completed)
											},
											onDelete = {
												onDeleteCustomHomework(item.id)
											},
											modifier = Modifier.animateItem(
												fadeInSpec = tween(ultraDuration(180, speedScale)),
												fadeOutSpec = tween(ultraDuration(140, speedScale)),
												placementSpec = ultraSpring(dampingRatio = 0.78f, baseStiffness = 300f, speedScale = speedScale),
											),
										)
									}
								}
							},
							onFailure = { item(key = "homework-error") { InfoCenterError(it, onRetry = onRetry) } }
						)
					}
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
private fun EventsAsymmetricBento(
	stats: HomeworkStats,
	nextExam: Exam?,
	today: LocalDate,
	isDark: Boolean,
	onAddHomework: () -> Unit,
	modifier: Modifier = Modifier,
) {
	val primaryColor = MiuixTheme.colorScheme.primary
	val completedBarColor = UltraPalette.textMuted(isDark).copy(alpha = 0.42f)
	val hairlineColor = UltraPalette.hairline(isDark)
	val speedScale = LocalAnimationSpeedScale.current

	var appeared by remember { mutableStateOf(false) }
	LaunchedEffect(Unit) { appeared = true }

	val animPercent by animateIntAsState(
		targetValue = if (appeared) (stats.completionRatio * 100f).roundToInt() else 0,
		animationSpec = ultraSpring(dampingRatio = 0.80f, baseStiffness = 320f, speedScale = speedScale),
		label = "hwStatsPercent",
	)
	val animCompleted by animateIntAsState(
		targetValue = if (appeared) stats.completedCount else 0,
		animationSpec = ultraSpring(dampingRatio = 0.80f, baseStiffness = 320f, speedScale = speedScale),
		label = "hwStatsCompleted",
	)
	val maxBucketCount = stats.dailyBuckets.maxOfOrNull { it.totalCount }?.coerceAtLeast(1) ?: 1
	val barSpring = ultraSpring<Float>(dampingRatio = 0.72f, baseStiffness = 320f, speedScale = speedScale)
	val animTotalFracs = List(7) { idx ->
		val bucket = stats.dailyBuckets.getOrNull(idx)
		val target = if (appeared && bucket != null && bucket.totalCount > 0) {
			bucket.totalCount.toFloat() / maxBucketCount.toFloat()
		} else {
			0f
		}
		animateFloatAsState(targetValue = target, animationSpec = barSpring, label = "hwBarTotal$idx").value
	}
	val animDoneFracs = List(7) { idx ->
		val bucket = stats.dailyBuckets.getOrNull(idx)
		val target = if (appeared && bucket != null && bucket.completedCount > 0) {
			bucket.completedCount.toFloat() / maxBucketCount.toFloat()
		} else {
			0f
		}
		animateFloatAsState(targetValue = target, animationSpec = barSpring, label = "hwBarDone$idx").value
	}

	Row(
		horizontalArrangement = Arrangement.spacedBy(8.dp),
		modifier = modifier
			.fillMaxWidth()
			.height(IntrinsicSize.Min)
	) {
		InfoCenterCard(
			modifier = Modifier
				.weight(1.55f)
				.fillMaxHeight()
		) {
			Column(
				verticalArrangement = Arrangement.spacedBy(10.dp),
				modifier = Modifier
					.fillMaxSize()
					.padding(horizontal = 14.dp, vertical = 12.dp)
			) {
				Row(
					verticalAlignment = Alignment.CenterVertically,
					horizontalArrangement = Arrangement.SpaceBetween,
					modifier = Modifier.fillMaxWidth()
				) {
					EditorialKickerText(
						text = stringResource(id = R.string.feature_infocenter_homework_stats_title),
						isDark = isDark,
					)
					TabularMetricText(
						text = "$animPercent%",
						color = primaryColor,
						fontSize = 12.sp,
						fontWeight = FontWeight.SemiBold,
					)
				}

				Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
					TabularMetricText(
						text = stringResource(
							id = R.string.feature_infocenter_homework_stats_fraction,
							animCompleted,
							stats.totalCount,
						),
						color = UltraPalette.textPrimary(isDark),
						fontSize = 18.sp,
						fontWeight = FontWeight.Bold,
					)
					Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
						TabularMetricText(
							text = stringResource(id = R.string.feature_infocenter_homework_stats_pending, stats.pendingCount),
							color = UltraPalette.textSecondary(isDark),
							fontSize = 11.5.sp,
						)
						if (stats.overdueCount > 0) {
							TabularMetricText(
								text = stringResource(id = R.string.feature_infocenter_homework_stats_overdue, stats.overdueCount),
								color = MiuixTheme.colorScheme.error,
								fontSize = 11.5.sp,
								fontWeight = FontWeight.SemiBold,
							)
						}
					}
				}

				if (stats.dailyBuckets.isNotEmpty()) {
					Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
						Canvas(
							modifier = Modifier
								.fillMaxWidth()
								.height(44.dp)
						) {
							val baselineY = size.height - 1f
							drawLine(
								color = hairlineColor,
								start = Offset(0f, baselineY),
								end = Offset(size.width, baselineY),
								strokeWidth = 1.dp.toPx(),
							)
							drawLine(
								color = hairlineColor.copy(alpha = 0.55f),
								start = Offset(0f, baselineY * 0.5f),
								end = Offset(size.width, baselineY * 0.5f),
								strokeWidth = 0.75.dp.toPx(),
							)

							val count = stats.dailyBuckets.size.coerceAtLeast(1)
							val slotW = size.width / count
							val barW = (slotW * 0.46f).coerceIn(6.dp.toPx(), 16.dp.toPx())
							val maxBarH = (size.height - 6.dp.toPx()).coerceAtLeast(8f)
							val radius = CornerRadius(3.dp.toPx(), 3.dp.toPx())

							stats.dailyBuckets.take(7).forEachIndexed { idx, bucket ->
								val barX = idx * slotW + (slotW - barW) * 0.5f
								val total = bucket.totalCount
								if (total == 0) {
									drawRoundRect(
										color = hairlineColor,
										topLeft = Offset(barX, baselineY - 2.dp.toPx()),
										size = Size(barW, 2.dp.toPx()),
										cornerRadius = radius,
									)
								} else {
									val totalH = animTotalFracs[idx] * maxBarH
									val doneH = (animDoneFracs[idx] * maxBarH).coerceAtMost(totalH)
									val pendingH = (totalH - doneH).coerceAtLeast(0f)

									var cursorY = baselineY
									if (doneH > 0.5f) {
										cursorY -= doneH
										drawRoundRect(
											color = completedBarColor,
											topLeft = Offset(barX, cursorY),
											size = Size(barW, doneH),
											cornerRadius = radius,
										)
									}
									if (pendingH > 0.5f) {
										val pendingTop = (cursorY - pendingH).coerceAtLeast(0f)
										drawRoundRect(
											color = primaryColor,
											topLeft = Offset(barX, pendingTop),
											size = Size(barW, (cursorY - pendingTop).coerceAtLeast(2f)),
											cornerRadius = radius,
										)
									}
								}
							}
						}
						Row(
							horizontalArrangement = Arrangement.SpaceBetween,
							modifier = Modifier.fillMaxWidth()
						) {
							stats.dailyBuckets.forEach { bucket ->
								TabularMetricText(
									text = bucket.dayShortLabel,
									color = UltraPalette.textMuted(isDark),
									fontSize = 10.sp,
									modifier = Modifier.weight(1f),
								)
							}
						}
					}
				}
			}
		}

		Column(
			verticalArrangement = Arrangement.spacedBy(8.dp),
			modifier = Modifier
				.weight(1f)
				.fillMaxHeight()
		) {
			UltraSurfaceCard(
				cornerRadius = 16.dp,
				insideMargin = PaddingValues(12.dp),
				modifier = Modifier
					.fillMaxWidth()
					.weight(1f, fill = false)
			) {
				Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
					EditorialKickerText(
						text = stringResource(id = R.string.feature_infocenter_events_next_exam),
						isDark = isDark,
					)
					if (nextExam != null) {
						val daysUntilExam = today.daysUntil(nextExam.startDateTime.date)
						TabularMetricText(
							text = if (daysUntilExam <= 0) {
								stringResource(id = R.string.feature_infocenter_events_today)
							} else {
								stringResource(id = R.string.feature_infocenter_events_days_left, daysUntilExam)
							},
							color = MiuixTheme.colorScheme.error,
							fontSize = 17.sp,
							fontWeight = FontWeight.Bold,
						)
						Text(
							text = nextExam.subject?.shortName?.takeIf { it.isNotBlank() }
								?: nextExam.name.orEmpty(),
							fontSize = 12.5.sp,
							fontWeight = FontWeight.Medium,
							color = UltraPalette.textSecondary(isDark),
							maxLines = 2,
							overflow = TextOverflow.Ellipsis,
						)
					} else {
						Text(
							text = stringResource(id = R.string.feature_infocenter_events_next_exam_none),
							fontSize = 12.5.sp,
							color = UltraPalette.textMuted(isDark),
							maxLines = 2,
							overflow = TextOverflow.Ellipsis,
						)
					}
				}
			}

			val addShape = SquircleShape(16.dp)
			val addInteraction = remember { MutableInteractionSource() }
			Row(
				verticalAlignment = Alignment.CenterVertically,
				horizontalArrangement = Arrangement.Center,
				modifier = Modifier
					.fillMaxWidth()
					.ultraPressScale(addInteraction, pressedScale = 0.96f)
					.clip(addShape)
					.background(primaryColor)
					.ultraButtonEdgeGlow(
						shape = addShape,
						glowColor = primaryColor,
						isDark = isDark,
						intensity = 1.1f,
					)
					.clickable(
						interactionSource = addInteraction,
						indication = LocalIndication.current,
						onClick = onAddHomework,
					)
					.padding(horizontal = 10.dp, vertical = 12.dp)
			) {
				Icon(
					imageVector = MiuixIcons.Glass.Add,
					contentDescription = null,
					tint = MiuixTheme.colorScheme.onPrimary,
					modifier = Modifier.size(16.dp),
				)
				Spacer(Modifier.width(4.dp))
				Text(
					text = stringResource(id = com.sapuseven.untis.core.ui.R.string.core_ui_homework_add),
					fontSize = 12.5.sp,
					fontWeight = FontWeight.SemiBold,
					color = MiuixTheme.colorScheme.onPrimary,
					maxLines = 1,
					overflow = TextOverflow.Ellipsis,
				)
			}
		}
	}
}

@Composable
private fun ExamItem(
	item: Exam,
	isDark: Boolean,
	modifier: Modifier = Modifier,
) {
	val subject = item.subject?.shortName.orEmpty()
	val warningAccent = if (isDark) Color(0xFFFFD60A) else Color(0xFFD97706)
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
					text = formatExamTime(item.startDateTime, item.endDateTime),
					color = warningAccent,
					fontSize = 12.sp,
					fontWeight = FontWeight.SemiBold,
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
				color = UltraPalette.textPrimary(isDark),
			)
		}
	}
}

@Composable
private fun HomeworkItem(
	item: Homework,
	today: LocalDate,
	onToggleComplete: (Boolean) -> Unit,
	onDelete: () -> Unit,
	modifier: Modifier = Modifier,
) {
	val isDark = LocalIsDarkTheme.current
	val speedScale = LocalAnimationSpeedScale.current
	val performHaptic = rememberUltraHaptics()
	val isOverdue = !item.completed && isValidDisplayDate(item.endDate) && item.endDate < today

	val checkPop = remember { Animatable(1f) }
	var isShuffling by remember { mutableStateOf(false) }
	var lastCompleted by remember { mutableStateOf(item.completed) }
	LaunchedEffect(item.completed) {
		if (item.completed != lastCompleted) {
			lastCompleted = item.completed
			isShuffling = true
			if (item.completed) {
				checkPop.snapTo(1.20f)
				checkPop.animateTo(
					targetValue = 1f,
					animationSpec = ultraSpring(dampingRatio = 0.50f, baseStiffness = 500f, speedScale = speedScale),
				)
			}
			delay(ultraDuration(420, speedScale).toLong())
			isShuffling = false
		}
	}

	val checkBg by animateColorAsState(
		targetValue = if (item.completed) MiuixTheme.colorScheme.primary else Color.Transparent,
		animationSpec = tween(ultraDuration(180, speedScale)),
		label = "hwCheckBg",
	)
	val checkBorder by animateColorAsState(
		targetValue = if (item.completed) MiuixTheme.colorScheme.primary else UltraPalette.textMuted(isDark),
		animationSpec = tween(ultraDuration(180, speedScale)),
		label = "hwCheckBorder",
	)
	val titleColor by animateColorAsState(
		targetValue = if (item.completed) UltraPalette.textMuted(isDark) else UltraPalette.textPrimary(isDark),
		animationSpec = tween(ultraDuration(200, speedScale)),
		label = "hwTitleColor",
	)
	val bodyColor by animateColorAsState(
		targetValue = if (item.completed) UltraPalette.textMuted(isDark) else UltraPalette.textSecondary(isDark),
		animationSpec = tween(ultraDuration(200, speedScale)),
		label = "hwBodyColor",
	)
	val itemAlpha by animateFloatAsState(
		targetValue = if (item.completed) 0.78f else 1f,
		animationSpec = tween(ultraDuration(200, speedScale)),
		label = "hwItemAlpha",
	)

	InfoCenterCard(
		onClick = {
			performHaptic(if (!item.completed) UltraHaptic.Confirm else UltraHaptic.Tick)
			onToggleComplete(!item.completed)
		},
		modifier = modifier
			.fillMaxWidth()
			.zIndex(if (isShuffling) 1f else 0f)
			.alpha(itemAlpha),
	) {
		Row(
			verticalAlignment = Alignment.CenterVertically,
			modifier = Modifier
				.fillMaxWidth()
				.padding(horizontal = 14.dp, vertical = 12.dp)
		) {
			Box(
				contentAlignment = Alignment.Center,
				modifier = Modifier
					.size(28.dp)
					.graphicsLayer {
						scaleX = checkPop.value
						scaleY = checkPop.value
					}
					.clip(CircleShape)
					.background(checkBg)
					.border(
						width = 1.6.dp,
						color = checkBorder,
						shape = CircleShape,
					)
					.clickable {
						performHaptic(if (!item.completed) UltraHaptic.Confirm else UltraHaptic.Tick)
						onToggleComplete(!item.completed)
					}
			) {
				androidx.compose.animation.AnimatedVisibility(
					visible = item.completed,
					enter = scaleIn(ultraSpring(dampingRatio = 0.55f, baseStiffness = 520f, speedScale = speedScale)) + fadeIn(),
					exit = scaleOut(targetScale = 0.6f) + fadeOut(),
				) {
					Icon(
						imageVector = MiuixIcons.Ok,
						contentDescription = stringResource(id = com.sapuseven.untis.core.ui.R.string.core_ui_homework_mark_done),
						tint = MiuixTheme.colorScheme.onPrimary,
						modifier = Modifier.size(15.dp),
					)
				}
			}
			Spacer(Modifier.width(12.dp))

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
							TabularMetricText(
								text = item.endDate.toJavaLocalDate()
									.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)),
								fontSize = 11.5.sp,
								fontWeight = FontWeight.Medium,
								color = when {
									item.completed -> UltraPalette.textMuted(isDark)
									isOverdue -> MiuixTheme.colorScheme.error
									else -> MiuixTheme.colorScheme.primary
								},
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
						color = titleColor,
					)
				}
				if (item.text.isNotBlank()) {
					Text(
						text = item.text,
						style = TextStyle(
							fontSize = MiuixTheme.textStyles.body2.fontSize,
							textDecoration = if (item.completed) TextDecoration.LineThrough else TextDecoration.None,
						),
						color = bodyColor,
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
		val homework: Result<List<Homework>>,
		val examsLoading: Boolean = false,
		val homeworkLoading: Boolean = false,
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
