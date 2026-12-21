package com.sapuseven.untis.feature.timetable.details

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sapuseven.untis.core.domain.timetable.classes
import com.sapuseven.untis.core.domain.timetable.isCancelled
import com.sapuseven.untis.core.domain.timetable.isExam
import com.sapuseven.untis.core.domain.timetable.isIrregular
import com.sapuseven.untis.core.domain.timetable.rooms
import com.sapuseven.untis.core.domain.timetable.subjects
import com.sapuseven.untis.core.domain.timetable.teachers
import com.sapuseven.untis.core.domain.timetable.toLongString
import com.sapuseven.untis.core.model.timetable.Attachment
import com.sapuseven.untis.core.model.timetable.Element
import com.sapuseven.untis.core.model.timetable.Homework
import com.sapuseven.untis.core.model.timetable.InfoTextType
import com.sapuseven.untis.core.model.timetable.Period
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.dev.DemoDataMasker
import com.sapuseven.untis.core.ui.dev.LocalDemoMode
import com.sapuseven.untis.core.ui.common.ClickableUrlText
import com.sapuseven.untis.core.ui.common.HorizontalPagerIndicator
import com.sapuseven.untis.core.ui.common.LocalAnimationSpeedScale
import com.sapuseven.untis.core.ui.common.LocalInGlassOverlay
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraBottomSheet
import com.sapuseven.untis.core.ui.common.UltraHaptic
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.UltraProgressiveBlurContainer
import com.sapuseven.untis.core.ui.common.UltraSurfaceCard
import com.sapuseven.untis.core.ui.common.rememberUltraHaptics
import com.sapuseven.untis.core.ui.common.ultraButtonEdgeGlow
import com.sapuseven.untis.core.ui.common.ultraGlowGradientSurface
import com.sapuseven.untis.core.ui.common.ultraPressScale
import com.sapuseven.untis.core.ui.common.ultraTween
import com.sapuseven.untis.core.ui.dialogs.AddCustomHomeworkDialog
import com.sapuseven.untis.core.ui.dialogs.AttachmentsDialog
import com.sapuseven.untis.feature.timetable.R
import com.sapuseven.untis.feature.timetable.weekview.EventStyle
import kotlinx.coroutines.launch
import kotlinx.datetime.LocalDate
import kotlinx.datetime.toJavaLocalDate
import kotlinx.datetime.toJavaLocalDateTime
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.extended.Ok
import top.yukonga.miuix.kmp.icon.glass.Add
import top.yukonga.miuix.kmp.icon.glass.Close
import top.yukonga.miuix.kmp.icon.glass.Delete
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun PeriodDetailsBottomSheet(
	show: Boolean,
	periods: List<Period>,
	initialIndex: Int,
	subjects: List<Element> = emptyList(),
	customHomeworks: List<Homework> = emptyList(),
	completedHomeworkIds: Set<Long> = emptySet(),
	locallyCancelledPeriodIds: Set<Long> = emptySet(),
	onDismiss: () -> Unit,
	onElementClick: (Element) -> Unit,
	onAddCustomHomework: (subject: Element?, startDate: LocalDate, endDate: LocalDate, text: String) -> Unit = { _, _, _, _ -> },
	onToggleCustomHomework: (homeworkId: Long, completed: Boolean) -> Unit = { _, _ -> },
	onDeleteCustomHomework: (homeworkId: Long) -> Unit = {},
	onTogglePeriodLocallyCancelled: (periodId: Long) -> Unit = {},
	onHidePeriod: (periodId: Long) -> Unit = {},
) {
	var attachmentsDialog by rememberSaveable { mutableStateOf<List<Attachment>?>(null) }
	var addHomeworkContext by remember { mutableStateOf<Pair<Element?, LocalDate>?>(null) }

	val safeInitial = initialIndex.coerceIn(0, (periods.size - 1).coerceAtLeast(0))
	val pagerState = rememberPagerState(initialPage = safeInitial) { periods.size }

	UltraBottomSheet(
		show = show && periods.isNotEmpty(),
		onDismissRequest = onDismiss,
		title = stringResource(id = R.string.feature_timetable_lesson_details),
		insideMargin = DpSize(0.dp, 8.dp),
		showEdgeBlur = false,
		useGlass = true,
		reactiveGlass = false,
		edgeToEdge = true,
		endAction = {
			IconButton(onClick = onDismiss) {
				Icon(
					imageVector = MiuixIcons.Glass.Close,
					contentDescription = stringResource(id = R.string.feature_timetable_close),
					tint = MiuixTheme.colorScheme.onSurface
				)
			}
		},
		footer = if (periods.size > 1) {
			{
				val footerIsDark = LocalIsDarkTheme.current
				Row(
					verticalAlignment = Alignment.CenterVertically,
					horizontalArrangement = Arrangement.SpaceBetween,
					modifier = Modifier
						.fillMaxWidth()
						.navigationBarsPadding()
						.padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 14.dp)
				) {
					Text(
						text = stringResource(id = com.sapuseven.untis.core.ui.R.string.core_ui_swipe_between_lessons),
						fontSize = 11.5.sp,
						color = UltraPalette.textSecondary(footerIsDark),
					)
					HorizontalPagerIndicator(
						pagerState = pagerState,
						activeColor = MiuixTheme.colorScheme.primary,
						inactiveColor = UltraPalette.textMuted(footerIsDark).copy(alpha = 0.35f),
						indicatorWidth = 7.dp,
						indicatorHeight = 7.dp,
						spacing = 6.dp,
					)
				}
			}
		} else {
			null
		},
	) {
		val isDark = LocalIsDarkTheme.current
		val inGlassOverlay = LocalInGlassOverlay.current
		val raisedBg = if (inGlassOverlay) {
			UltraPalette.raised(isDark).copy(alpha = if (isDark) 0.44f else 0.54f)
		} else {
			UltraPalette.raised(isDark)
		}
		val performHaptic = rememberUltraHaptics()
		val speedScale = LocalAnimationSpeedScale.current
		val scope = rememberCoroutineScope()

		LaunchedEffect(periods, safeInitial) {
			if (pagerState.currentPage != safeInitial) {
				pagerState.scrollToPage(safeInitial)
			}
		}

		var initialSettled by remember(periods) { mutableStateOf(true) }
		LaunchedEffect(pagerState.settledPage) {
			if (initialSettled) {
				initialSettled = false
			} else {
				performHaptic(UltraHaptic.Tick)
			}
		}

		Column(
			verticalArrangement = Arrangement.spacedBy(10.dp),
			modifier = Modifier.fillMaxWidth()
		) {
			if (periods.size > 1) {
				Row(
					horizontalArrangement = Arrangement.spacedBy(8.dp),
					modifier = Modifier
						.fillMaxWidth()
						.horizontalScroll(rememberScrollState())
						.padding(horizontal = 24.dp)
				) {
					periods.forEachIndexed { idx, candidate ->
						val selected = idx == pagerState.currentPage
						val chipInteraction = remember { MutableInteractionSource() }
						val chipShape = remember { SquircleShape(10.dp) }
						val chipBg by animateColorAsState(
							targetValue = if (selected) MiuixTheme.colorScheme.primary else raisedBg,
							animationSpec = ultraTween(180, speedScale),
							label = "lessonChipBg",
						)
						val chipTextColor by animateColorAsState(
							targetValue = if (selected) MiuixTheme.colorScheme.onPrimary else UltraPalette.textPrimary(isDark),
							animationSpec = ultraTween(180, speedScale),
							label = "lessonChipText",
						)
						val chipText = candidate.subjects.joinToString(", ") { it.shortName }
							.ifBlank { candidate.exam?.name ?: "#${idx + 1}" }
						Box(
							modifier = Modifier
								.ultraPressScale(chipInteraction, pressedScale = 0.94f)
								.clip(chipShape)
								.background(chipBg)
								.ultraGlowGradientSurface(
									shape = chipShape,
									isPrimary = selected,
									isDark = isDark,
									intensity = if (selected) 0.95f else 0.72f,
								)
								.clickable(
									interactionSource = chipInteraction,
									indication = LocalIndication.current,
								) {
									performHaptic(UltraHaptic.Tap)
									scope.launch { pagerState.animateScrollToPage(idx) }
								}
								.padding(horizontal = 12.dp, vertical = 7.dp)
						) {
							Text(
								text = chipText,
								fontSize = 12.sp,
								fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
								color = chipTextColor,
							)
						}
					}
				}
			}

			UltraProgressiveBlurContainer(
				modifier = Modifier
					.fillMaxWidth()
					.weight(1f, fill = false),
				showTopBlur = false,
				showBottomBlur = false,
				startBlurWidth = 22.dp,
				endBlurWidth = 22.dp,
				showStartBlur = periods.size > 1 && pagerState.canScrollBackward,
				showEndBlur = periods.size > 1 && pagerState.canScrollForward,
			) {
				HorizontalPager(
					state = pagerState,
					beyondViewportPageCount = 1,
					contentPadding = PaddingValues(horizontal = 24.dp),
					pageSpacing = 28.dp,
					verticalAlignment = Alignment.Top,
					modifier = Modifier.fillMaxWidth(),
				) { pageIndex ->
					val period = periods.getOrNull(pageIndex) ?: return@HorizontalPager
					PeriodDetailsPageContent(
						period = period,
						customHomeworks = customHomeworks,
						completedHomeworkIds = completedHomeworkIds,
						isLocallyCancelled = period.id in locallyCancelledPeriodIds,
						isDark = isDark,
						hasFooter = periods.size > 1,
						onElementClick = onElementClick,
						onOpenAttachments = { attachmentsDialog = it },
						onOpenAddHomework = { subj, periodDate ->
							addHomeworkContext = subj to periodDate
						},
						onToggleCustomHomework = onToggleCustomHomework,
						onDeleteCustomHomework = onDeleteCustomHomework,
						onToggleLocallyCancelled = { onTogglePeriodLocallyCancelled(period.id) },
						onHideLesson = { onHidePeriod(period.id) },
					)
				}
			}
		}
	}

	val dialogCtx = addHomeworkContext
	AddCustomHomeworkDialog(
		show = dialogCtx != null,
		subjects = subjects,
		initialSubject = dialogCtx?.first,
		initialDueDate = (dialogCtx?.second?.toJavaLocalDate() ?: java.time.LocalDate.now()).plusDays(1),
		minDate = dialogCtx?.second?.toJavaLocalDate() ?: java.time.LocalDate.now(),
		onDismiss = { addHomeworkContext = null },
		onSave = { selectedSubj, text, dueJavaDate ->
			val startKtDate = dialogCtx?.second ?: LocalDate(dueJavaDate.year, dueJavaDate.monthValue, dueJavaDate.dayOfMonth)
			val endKtDate = LocalDate(dueJavaDate.year, dueJavaDate.monthValue, dueJavaDate.dayOfMonth)
			onAddCustomHomework(selectedSubj, startKtDate, endKtDate, text)
		},
	)

	attachmentsDialog?.let { attachments ->
		AttachmentsDialog(
			attachments = attachments,
			onDismiss = { attachmentsDialog = null }
		)
	}
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PeriodDetailsPageContent(
	period: Period,
	customHomeworks: List<Homework>,
	completedHomeworkIds: Set<Long>,
	isLocallyCancelled: Boolean,
	isDark: Boolean,
	hasFooter: Boolean = false,
	onElementClick: (Element) -> Unit,
	onOpenAttachments: (List<Attachment>) -> Unit,
	onOpenAddHomework: (subject: Element?, periodDate: LocalDate) -> Unit,
	onToggleCustomHomework: (homeworkId: Long, completed: Boolean) -> Unit,
	onDeleteCustomHomework: (homeworkId: Long) -> Unit,
	onToggleLocallyCancelled: () -> Unit,
	onHideLesson: () -> Unit,
) {
	val isDemoMode = LocalDemoMode.current
	val inGlassOverlay = LocalInGlassOverlay.current
	val raisedBg = if (inGlassOverlay) {
		UltraPalette.raised(isDark).copy(alpha = if (isDark) 0.44f else 0.54f)
	} else {
		UltraPalette.raised(isDark)
	}
	val period = remember(period, isDemoMode) {
		if (isDemoMode) DemoDataMasker.maskPeriod(period) else period
	}
	val uriHandler = LocalUriHandler.current
	val performHaptic = rememberUltraHaptics()
	val hairline = UltraPalette.hairline(isDark)
	val effectivelyCancelled = period.isCancelled() || isLocallyCancelled

	val statusStyle = when {
		period.isExam() -> EventStyle.Exam
		effectivelyCancelled -> EventStyle.Cancelled
		period.isIrregular() -> EventStyle.Substitution
		else -> EventStyle.Regular
	}
	val palette = statusStyle.resolvePalette()
	val statusLabel = when {
		period.isExam() -> stringResource(id = R.string.feature_timetable_exam)
		effectivelyCancelled -> stringResource(id = R.string.feature_timetable_lesson_cancelled, "").trim().removeSuffix("()").trim()
		period.isIrregular() -> stringResource(id = R.string.feature_timetable_lesson_irregular, "").trim().removeSuffix("()").trim()
		else -> null
	}

	val subjectTitle = period.subjects.toLongString().ifBlank {
		period.exam?.name ?: "?"
	}
	val startDt = period.startDateTime.toJavaLocalDateTime()
	val endDt = period.endDateTime.toJavaLocalDateTime()
	val periodDate = period.startDateTime.date
	val dateText = startDt.format(DateTimeFormatter.ofPattern("EEE, MMM d"))
	val timeRange = stringResource(
		R.string.feature_timetable_main_dialog_itemdetails_timeformat,
		startDt.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)),
		endDt.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
	)

	val matchingCustomHomeworks = remember(customHomeworks, period.id, periodDate) {
		val periodSubjectIds = period.subjects.map { it.id }.toSet()
		customHomeworks.filter { hw ->
			val subjId = hw.subject?.id
			when {
				subjId != null && periodSubjectIds.contains(subjId) -> true
				subjId == null && (hw.startDate == periodDate || hw.endDate == periodDate) -> true
				else -> false
			}
		}
	}

	val scrollState = rememberScrollState()
	UltraProgressiveBlurContainer(
		modifier = Modifier
			.fillMaxWidth()
			.heightIn(min = 220.dp),
		topBlurHeight = 28.dp,
		bottomBlurHeight = 32.dp,
		showTopBlur = scrollState.canScrollBackward,
		showBottomBlur = scrollState.canScrollForward,
	) {
		Column(
			verticalArrangement = Arrangement.spacedBy(12.dp),
			modifier = Modifier
				.fillMaxWidth()
				.verticalScroll(scrollState)
				.then(if (!hasFooter) Modifier.navigationBarsPadding() else Modifier)
				.padding(top = 6.dp, bottom = 16.dp)
		) {
		// Editorial Hero Card
		UltraSurfaceCard(
			cornerRadius = 16.dp,
			insideMargin = PaddingValues(16.dp),
			modifier = Modifier.fillMaxWidth()
		) {
			Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
				Row(
					horizontalArrangement = Arrangement.SpaceBetween,
					verticalAlignment = Alignment.CenterVertically,
					modifier = Modifier.fillMaxWidth()
				) {
					if (statusLabel != null) {
						Row(
							verticalAlignment = Alignment.CenterVertically,
							horizontalArrangement = Arrangement.spacedBy(6.dp),
						) {
							Box(
								modifier = Modifier
									.size(7.dp)
									.clip(CircleShape)
									.background(palette.accentColor)
							)
							Text(
								text = statusLabel.replace("(", "").replace(")", "").replaceFirstChar { it.uppercase() },
								fontSize = 12.sp,
								fontWeight = FontWeight.Medium,
								color = palette.accentColor,
							)
						}
					} else {
						Spacer(Modifier.width(1.dp))
					}
					Text(
						text = "$dateText · $timeRange",
						style = TextStyle(fontFeatureSettings = "tnum", fontSize = 12.sp),
						color = UltraPalette.textSecondary(isDark),
					)
				}

				Text(
					text = subjectTitle,
					style = TextStyle(
						fontSize = 20.sp,
						fontWeight = FontWeight.SemiBold,
						textDecoration = if (effectivelyCancelled) TextDecoration.LineThrough else TextDecoration.None,
					),
					color = UltraPalette.textPrimary(isDark),
				)
			}
		}

		// Elements Card (Rooms, Teachers, Classes)
		if (period.rooms.isNotEmpty() || period.teachers.isNotEmpty() || period.classes.isNotEmpty()) {
			UltraSurfaceCard(
				cornerRadius = 16.dp,
				insideMargin = PaddingValues(vertical = 4.dp),
				modifier = Modifier.fillMaxWidth()
			) {
				Column {
					if (period.rooms.isNotEmpty()) {
						ElementSheetRow(
							iconRes = com.sapuseven.untis.core.ui.R.drawable.core_ui_rooms,
							label = stringResource(id = R.string.feature_timetable_rooms),
							elements = period.rooms,
							useLongName = false,
							isDark = isDark,
							onElementClick = onElementClick
						)
					}
					if (period.teachers.isNotEmpty()) {
						if (period.rooms.isNotEmpty()) {
							HorizontalDivider(
								color = hairline,
								modifier = Modifier.padding(horizontal = 16.dp)
							)
						}
						ElementSheetRow(
							iconRes = com.sapuseven.untis.core.ui.R.drawable.core_ui_teachers,
							label = stringResource(id = R.string.feature_timetable_teachers),
							elements = period.teachers,
							useLongName = true,
							isDark = isDark,
							onElementClick = onElementClick
						)
					}
					if (period.classes.isNotEmpty()) {
						if (period.rooms.isNotEmpty() || period.teachers.isNotEmpty()) {
							HorizontalDivider(
								color = hairline,
								modifier = Modifier.padding(horizontal = 16.dp)
							)
						}
						ElementSheetRow(
							iconRes = com.sapuseven.untis.core.ui.R.drawable.core_ui_classes,
							label = stringResource(id = R.string.feature_timetable_classes),
							elements = period.classes,
							useLongName = false,
							isDark = isDark,
							onElementClick = onElementClick
						)
					}
				}
			}
		}

		// Substitution / Lesson Info Card
		if (period.infoTexts.isNotEmpty()) {
			SmallTitle(
				text = stringResource(id = R.string.feature_timetable_lesson_info),
				insideMargin = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
			)
			UltraSurfaceCard(
				cornerRadius = 16.dp,
				insideMargin = PaddingValues(16.dp),
				modifier = Modifier.fillMaxWidth()
			) {
				SelectionContainer {
					Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
						period.infoTexts.forEachIndexed { idx, info ->
							if (idx > 0) {
								HorizontalDivider(color = hairline)
							}
							Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
								if (info.type == InfoTextType.SUBSTITUTION_INFO) {
									Text(
										text = "Substitution",
										fontSize = 12.sp,
										fontWeight = FontWeight.Medium,
										color = MiuixTheme.colorScheme.primary
									)
								}
								Text(
									text = info.text,
									fontSize = 14.sp,
									color = UltraPalette.textPrimary(isDark)
								)
							}
						}
					}
				}
			}
		}

		// Homework Section (teacher + personal user homework)
		Row(
			verticalAlignment = Alignment.CenterVertically,
			horizontalArrangement = Arrangement.SpaceBetween,
			modifier = Modifier
				.fillMaxWidth()
				.padding(horizontal = 4.dp, vertical = 2.dp)
		) {
			SmallTitle(
				text = stringResource(id = R.string.feature_timetable_homework),
				insideMargin = PaddingValues(0.dp),
			)
			val addHwInteraction = remember { MutableInteractionSource() }
			val addHwShape = remember { SquircleShape(10.dp) }
			Row(
				verticalAlignment = Alignment.CenterVertically,
				horizontalArrangement = Arrangement.spacedBy(4.dp),
				modifier = Modifier
					.ultraPressScale(addHwInteraction, pressedScale = 0.94f)
					.clip(addHwShape)
					.background(MiuixTheme.colorScheme.primary.copy(alpha = 0.14f))
					.ultraGlowGradientSurface(
						shape = addHwShape,
						isPrimary = true,
						isDark = isDark,
						intensity = 0.78f,
					)
					.clickable(
						interactionSource = addHwInteraction,
						indication = LocalIndication.current,
					) {
						performHaptic(UltraHaptic.Tap)
						onOpenAddHomework(period.subjects.firstOrNull(), periodDate)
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

		val allHomeworks = remember(period.homeworks, matchingCustomHomeworks) {
			val periodHws = period.homeworks.map { it to false }
			val customEntries = matchingCustomHomeworks.map { it to true }
			customEntries + periodHws.filterNot { (remoteHw, _) ->
				matchingCustomHomeworks.any { it.id == remoteHw.id }
			}
		}

		UltraSurfaceCard(
			cornerRadius = 16.dp,
			insideMargin = PaddingValues(vertical = 4.dp),
			modifier = Modifier.fillMaxWidth()
		) {
			if (allHomeworks.isEmpty()) {
				Text(
					text = stringResource(id = com.sapuseven.untis.core.ui.R.string.core_ui_homework_empty_hint),
					fontSize = 13.sp,
					color = UltraPalette.textSecondary(isDark),
					modifier = Modifier
						.fillMaxWidth()
						.padding(horizontal = 16.dp, vertical = 12.dp)
				)
			} else {
				Column {
					allHomeworks.forEachIndexed { idx, (homeWork, isCustomEntry) ->
						val isCustom = isCustomEntry || homeWork.isCustom
						val isCompleted = homeWork.completed || (!isCustom && homeWork.id in completedHomeworkIds)
						if (idx > 0) {
							HorizontalDivider(
								color = hairline,
								modifier = Modifier.padding(horizontal = 16.dp)
							)
						}
						val checkInteraction = remember { MutableInteractionSource() }
						val speedScale = LocalAnimationSpeedScale.current
						val checkBg by animateColorAsState(
							targetValue = if (isCompleted) MiuixTheme.colorScheme.primary else Color.Transparent,
							animationSpec = ultraTween(180, speedScale),
							label = "hwCheckBg",
						)
						val checkBorder by animateColorAsState(
							targetValue = if (isCompleted) MiuixTheme.colorScheme.primary else UltraPalette.textMuted(isDark),
							animationSpec = ultraTween(180, speedScale),
							label = "hwCheckBorder",
						)
						Row(
							verticalAlignment = Alignment.CenterVertically,
							modifier = Modifier
								.fillMaxWidth()
								.padding(
									start = 16.dp,
									end = if (isCustom || homeWork.attachments.isNotEmpty()) 6.dp else 16.dp,
									top = 12.dp,
									bottom = 12.dp,
								)
						) {
							Box(
								contentAlignment = Alignment.Center,
								modifier = Modifier
									.size(28.dp)
									.ultraPressScale(checkInteraction, pressedScale = 0.86f)
									.clip(CircleShape)
									.background(checkBg)
									.border(
										width = 1.6.dp,
										color = checkBorder,
										shape = CircleShape,
									)
									.clickable(
										interactionSource = checkInteraction,
										indication = LocalIndication.current,
									) {
										performHaptic(if (!isCompleted) UltraHaptic.Confirm else UltraHaptic.Tick)
										onToggleCustomHomework(homeWork.id, !isCompleted)
									}
							) {
								if (isCompleted) {
									Icon(
										imageVector = MiuixIcons.Ok,
										contentDescription = stringResource(id = com.sapuseven.untis.core.ui.R.string.core_ui_homework_mark_done),
										tint = MiuixTheme.colorScheme.onPrimary,
										modifier = Modifier.size(16.dp),
									)
								}
							}
							Spacer(Modifier.width(12.dp))
							Column(
								verticalArrangement = Arrangement.spacedBy(3.dp),
								modifier = Modifier.weight(1f)
							) {
								if (isCompleted) {
									Text(
										text = homeWork.text,
										style = TextStyle(
											fontSize = 14.sp,
											textDecoration = TextDecoration.LineThrough,
										),
										color = UltraPalette.textMuted(isDark),
									)
								} else {
									ClickableUrlText(
										text = homeWork.text,
										style = TextStyle(
											fontSize = 14.sp,
											color = UltraPalette.textPrimary(isDark),
										)
									) {
										uriHandler.openUri(it)
									}
								}
								Row(
									verticalAlignment = Alignment.CenterVertically,
									horizontalArrangement = Arrangement.spacedBy(8.dp),
								) {
									Text(
										text = stringResource(
											id = R.string.feature_timetable_homeworks_due_time,
											homeWork.endDate.toJavaLocalDate().format(
												DateTimeFormatter.ofPattern(
													stringResource(R.string.feature_timetable_homeworks_due_time_format)
												)
											)
										),
										style = TextStyle(fontFeatureSettings = "tnum", fontSize = 12.sp),
										color = UltraPalette.textSecondary(isDark)
									)
									if (isCustom) {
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
							if (isCustom) {
								IconButton(
									onClick = {
										performHaptic(UltraHaptic.Tap)
										onDeleteCustomHomework(homeWork.id)
									}
								) {
									Icon(
										imageVector = MiuixIcons.Glass.Delete,
										contentDescription = stringResource(id = com.sapuseven.untis.core.ui.R.string.core_ui_homework_delete),
										tint = UltraPalette.textMuted(isDark),
										modifier = Modifier.size(18.dp),
									)
								}
							} else if (homeWork.attachments.isNotEmpty()) {
								IconButton(onClick = { onOpenAttachments(homeWork.attachments) }) {
									Icon(
										painter = painterResource(id = R.drawable.infocenter_attachments),
										contentDescription = stringResource(id = R.string.feature_timetable_infocenter_messages_attachments),
										tint = MiuixTheme.colorScheme.primary
									)
								}
							}
						}
					}
				}
			}
		}

		// Exam Card
		period.exam?.let { exam ->
			SmallTitle(
				text = stringResource(id = R.string.feature_timetable_exam),
				insideMargin = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
			)
			UltraSurfaceCard(
				cornerRadius = 16.dp,
				insideMargin = PaddingValues(16.dp),
				modifier = Modifier.fillMaxWidth()
			) {
				Row(verticalAlignment = Alignment.CenterVertically) {
					Box(
						contentAlignment = Alignment.Center,
						modifier = Modifier
							.size(32.dp)
							.clip(SquircleShape(8.dp))
							.background(MiuixTheme.colorScheme.error.copy(alpha = 0.14f))
					) {
						Icon(
							painter = painterResource(id = R.drawable.infocenter_exam),
							contentDescription = null,
							tint = MiuixTheme.colorScheme.error,
							modifier = Modifier.size(18.dp)
						)
					}
					Spacer(Modifier.width(12.dp))
					Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
						Text(
							text = exam.name ?: stringResource(id = R.string.feature_timetable_exam),
							fontSize = 15.sp,
							fontWeight = FontWeight.Medium,
							color = UltraPalette.textPrimary(isDark)
						)
						exam.text?.takeIf { it.isNotBlank() }?.let {
							Text(
								text = it,
								fontSize = 13.sp,
								color = UltraPalette.textSecondary(isDark)
							)
						}
					}
				}
			}
		}

		// Online Period Card
		if (period.onlinePeriod == true) {
			UltraSurfaceCard(
				cornerRadius = 16.dp,
				insideMargin = PaddingValues(
					start = 16.dp,
					end = if (period.onlinePeriodLink != null) 6.dp else 16.dp,
					top = 12.dp,
					bottom = 12.dp,
				),
				modifier = Modifier.fillMaxWidth()
			) {
				Row(
					verticalAlignment = Alignment.CenterVertically,
					modifier = Modifier.fillMaxWidth()
				) {
					Box(
						contentAlignment = Alignment.Center,
						modifier = Modifier
							.size(32.dp)
							.clip(SquircleShape(8.dp))
							.background(raisedBg)
					) {
						Icon(
							painter = painterResource(id = R.drawable.feature_timetable_lesson_online),
							contentDescription = null,
							tint = UltraPalette.textSecondary(isDark),
							modifier = Modifier.size(18.dp)
						)
					}
					Spacer(Modifier.width(12.dp))
					Text(
						text = stringResource(R.string.feature_timetable_lesson_online),
						fontSize = 14.sp,
						fontWeight = FontWeight.Medium,
						color = UltraPalette.textPrimary(isDark),
						modifier = Modifier.weight(1f)
					)
					period.onlinePeriodLink?.let { link ->
						IconButton(onClick = { uriHandler.openUri(link) }) {
							Icon(
								painter = painterResource(id = R.drawable.feature_timetable_open_in_new),
								contentDescription = stringResource(R.string.feature_timetable_open_link),
								tint = MiuixTheme.colorScheme.primary
							)
						}
					}
				}
			}
		}

		// Local Lesson Controls (Hide / Cancel locally)
		SmallTitle(
			text = stringResource(id = R.string.feature_timetable_lesson_actions_title),
			insideMargin = PaddingValues(horizontal = 4.dp, vertical = 4.dp),
		)
		Row(
			horizontalArrangement = Arrangement.spacedBy(10.dp),
			modifier = Modifier.fillMaxWidth()
		) {
			if (!period.isCancelled()) {
				val cancelShape = SquircleShape(14.dp)
				val cancelInteraction = remember { MutableInteractionSource() }
				val accentColor = if (isLocallyCancelled) MiuixTheme.colorScheme.primary else MiuixTheme.colorScheme.error
				Box(
					contentAlignment = Alignment.Center,
					modifier = Modifier
						.weight(1f)
						.ultraPressScale(cancelInteraction, pressedScale = 0.96f)
						.clip(cancelShape)
						.background(accentColor.copy(alpha = 0.14f))
						.ultraButtonEdgeGlow(
							shape = cancelShape,
							glowColor = accentColor,
							isDark = isDark,
							intensity = 0.85f,
						)
						.clickable(
							interactionSource = cancelInteraction,
							indication = LocalIndication.current,
						) {
							performHaptic(if (isLocallyCancelled) UltraHaptic.Tick else UltraHaptic.Confirm)
							onToggleLocallyCancelled()
						}
						.padding(horizontal = 12.dp, vertical = 12.dp)
				) {
					Text(
						text = stringResource(
							id = if (isLocallyCancelled) {
								R.string.feature_timetable_lesson_action_restore_cancelled
							} else {
								R.string.feature_timetable_lesson_action_mark_cancelled
							}
						),
						fontSize = 13.sp,
						fontWeight = FontWeight.SemiBold,
						color = accentColor,
						maxLines = 1,
						overflow = TextOverflow.Ellipsis,
					)
				}
			}
			val hideShape = SquircleShape(14.dp)
			val hideInteraction = remember { MutableInteractionSource() }
			Box(
				contentAlignment = Alignment.Center,
				modifier = Modifier
					.weight(1f)
					.ultraPressScale(hideInteraction, pressedScale = 0.96f)
					.clip(hideShape)
					.background(raisedBg)
					.ultraButtonEdgeGlow(
						shape = hideShape,
						glowColor = UltraPalette.textSecondary(isDark),
						isDark = isDark,
						intensity = 0.68f,
					)
					.clickable(
						interactionSource = hideInteraction,
						indication = LocalIndication.current,
					) {
						performHaptic(UltraHaptic.Tap)
						onHideLesson()
					}
					.padding(horizontal = 12.dp, vertical = 12.dp)
			) {
				Text(
					text = stringResource(id = R.string.feature_timetable_lesson_action_hide),
					fontSize = 13.sp,
					fontWeight = FontWeight.SemiBold,
					color = UltraPalette.textPrimary(isDark),
					maxLines = 1,
					overflow = TextOverflow.Ellipsis,
				)
			}
		}
	}
	}
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ElementSheetRow(
	iconRes: Int,
	label: String,
	elements: List<Element>,
	useLongName: Boolean,
	isDark: Boolean,
	onElementClick: (Element) -> Unit,
) {
	val inGlassOverlay = LocalInGlassOverlay.current
	val raisedBg = if (inGlassOverlay) {
		UltraPalette.raised(isDark).copy(alpha = if (isDark) 0.44f else 0.54f)
	} else {
		UltraPalette.raised(isDark)
	}
	Row(
		verticalAlignment = Alignment.CenterVertically,
		modifier = Modifier
			.fillMaxWidth()
			.padding(horizontal = 16.dp, vertical = 12.dp)
	) {
		Box(
			contentAlignment = Alignment.Center,
			modifier = Modifier
				.size(32.dp)
				.clip(SquircleShape(8.dp))
				.background(raisedBg)
		) {
			Icon(
				painter = painterResource(id = iconRes),
				contentDescription = label,
				tint = UltraPalette.textSecondary(isDark),
				modifier = Modifier.size(18.dp)
			)
		}
		Spacer(Modifier.width(12.dp))
		Column(
			verticalArrangement = Arrangement.spacedBy(4.dp),
			modifier = Modifier.weight(1f)
		) {
			Text(
				text = label,
				fontSize = 12.sp,
				color = UltraPalette.textSecondary(isDark)
			)
			FlowRow(
				horizontalArrangement = Arrangement.spacedBy(8.dp),
				verticalArrangement = Arrangement.spacedBy(6.dp),
			) {
				val sorted = elements.sortedBy { it.replaced }
				sorted.forEach { element ->
					val text = if (useLongName) {
						element.longName.ifBlank { element.shortName }
					} else {
						element.shortName.ifBlank { element.longName }
					}
					val chipInteraction = remember { MutableInteractionSource() }
					val chipShape = remember { SquircleShape(8.dp) }
					Text(
						text = text,
						style = TextStyle(
							fontSize = 13.sp,
							fontWeight = if (element.replaced) FontWeight.Normal else FontWeight.Medium,
							textDecoration = if (element.replaced) TextDecoration.LineThrough else TextDecoration.None
						),
						color = if (element.replaced) {
							UltraPalette.textMuted(isDark)
						} else {
							UltraPalette.textPrimary(isDark)
						},
						maxLines = 1,
						overflow = TextOverflow.Ellipsis,
						modifier = Modifier
							.then(if (element.timetableAllowed) Modifier.ultraPressScale(chipInteraction, pressedScale = 0.94f) else Modifier)
							.clip(chipShape)
							.background(
								if (element.replaced) Color.Transparent
								else raisedBg
							)
							.then(
								if (!element.replaced) {
									Modifier.ultraGlowGradientSurface(
										shape = chipShape,
										isPrimary = false,
										isDark = isDark,
										intensity = 0.65f,
									)
								} else {
									Modifier
								}
							)
							.clickable(
								enabled = element.timetableAllowed,
								interactionSource = chipInteraction,
								indication = LocalIndication.current,
							) { onElementClick(element) }
							.padding(horizontal = 10.dp, vertical = 4.dp)
					)
				}
			}
		}
	}
}
