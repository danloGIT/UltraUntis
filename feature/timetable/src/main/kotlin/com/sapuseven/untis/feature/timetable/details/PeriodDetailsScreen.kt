package com.sapuseven.untis.feature.timetable.details

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.sapuseven.untis.core.model.timetable.ElementType
import com.sapuseven.untis.core.model.timetable.Period
import com.sapuseven.untis.core.ui.common.ClickableUrlText
import com.sapuseven.untis.core.ui.common.HorizontalPagerIndicator
import com.sapuseven.untis.core.ui.common.LocalAnimationSpeedScale
import com.sapuseven.untis.core.ui.common.UltraGlassIconButton
import com.sapuseven.untis.core.ui.common.UltraGlassScaffold
import com.sapuseven.untis.core.ui.common.UltraGlassTopAppBar
import com.sapuseven.untis.core.ui.common.oHealthCardCloseSpring
import com.sapuseven.untis.core.ui.common.oHealthCardOpenSpring
import com.sapuseven.untis.core.ui.dev.DemoDataMasker
import com.sapuseven.untis.core.ui.dev.LocalDemoMode
import com.sapuseven.untis.core.ui.functional.None
import com.sapuseven.untis.core.ui.functional.bottomInsets
import com.sapuseven.untis.feature.timetable.R
import kotlinx.datetime.toJavaLocalDate
import kotlinx.datetime.toJavaLocalDateTime
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Surface
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.Close
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
internal fun PeriodDetailsScreen(
	viewModel: PeriodDetailsViewModel = hiltViewModel(),
	sharedTransitionScope: SharedTransitionScope,
	animatedVisibilityScope: AnimatedVisibilityScope,
	initialPeriodId: Long,
	onBackClick: () -> Unit,
	onElementClick: (id: Long?, type: ElementType?) -> Unit,
) = with(sharedTransitionScope) {
	val uiState by viewModel.uiState.collectAsStateWithLifecycle()
	val pagerState = rememberPagerState(uiState.initialPeriod) { uiState.periods.size }
	val speedScale = LocalAnimationSpeedScale.current

	UltraGlassScaffold(
		topBar = {
			UltraGlassTopAppBar(
				title = stringResource(id = R.string.feature_timetable_lesson_details),
				expandable = false,
				navigationIcon = {
					UltraGlassIconButton(onClick = onBackClick) {
						Icon(
							imageVector = MiuixIcons.Glass.Close,
							contentDescription = stringResource(id = com.sapuseven.untis.core.ui.R.string.core_ui_action_close),
							tint = MiuixTheme.colorScheme.onSurface
						)
					}
				}
			)
		},
		contentWindowInsets = WindowInsets.None,
		modifier = Modifier.sharedBounds(
			sharedContentState = rememberSharedContentState(
				key = "period-${uiState.periods.getOrNull(pagerState.currentPage)?.id ?: initialPeriodId}"
			),
			animatedVisibilityScope = animatedVisibilityScope,
			boundsTransform = { initialBounds, targetBounds ->
				val isExpanding = (targetBounds.width * targetBounds.height) >= (initialBounds.width * initialBounds.height)
				if (isExpanding) oHealthCardOpenSpring(speedScale) else oHealthCardCloseSpring(speedScale)
			},
		)
	) { paddingValues ->
		Surface(
			modifier = Modifier
				.fillMaxSize()
				.padding(paddingValues),
			color = MiuixTheme.colorScheme.surface,
		) {
			Column(
				horizontalAlignment = Alignment.CenterHorizontally,
				modifier = Modifier.fillMaxSize()
			) {
				HorizontalPager(
					state = pagerState,
					modifier = Modifier.weight(1f)
				) { page ->
					uiState.periods.getOrNull(page)?.also { period ->
						TimetableItemDetailsDialogPage(
							period = period,
							periodData = null,
							onElementClick = { onElementClick(it.id, it.type) },
						)
					}
				}

				if (uiState.periods.size > 1) {
					HorizontalPagerIndicator(
						pagerState = pagerState,
						activeColor = MiuixTheme.colorScheme.primary,
						inactiveColor = MiuixTheme.colorScheme.onSurface.copy(alpha = 0.3f),
						modifier = Modifier
							.align(Alignment.CenterHorizontally)
							.padding(16.dp)
							.bottomInsets()
					)
				}
			}
		}
	}
}

@Composable
private fun TimetableItemDetailsDialogPage(
	period: Period,
	periodData: Nothing?,
	error: Throwable? = null,
	onElementClick: (element: Element) -> Unit,
) {
	val isDemoMode = LocalDemoMode.current
	val period = remember(period, isDemoMode) {
		if (isDemoMode) DemoDataMasker.maskPeriod(period) else period
	}
	val uriHandler = LocalUriHandler.current
	val title = period.subjects.toLongString().let { subjectTitle ->
		when {
			period.isCancelled() -> stringResource(R.string.feature_timetable_lesson_cancelled, subjectTitle)
			period.isIrregular() -> stringResource(R.string.feature_timetable_lesson_irregular, subjectTitle)
			period.isExam() -> stringResource(R.string.feature_timetable_lesson_exam, subjectTitle)
			else -> subjectTitle
		}
	}

	val time = stringResource(
		R.string.feature_timetable_main_dialog_itemdetails_timeformat,
		period.startDateTime.toJavaLocalDateTime().format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT)),
		period.endDateTime.toJavaLocalDateTime().format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
	)

	var attachmentsDialog by rememberSaveable { mutableStateOf<List<Attachment>?>(null) }

	Column(
		horizontalAlignment = Alignment.CenterHorizontally,
		modifier = Modifier
			.fillMaxSize()
			.verticalScroll(rememberScrollState())
			.padding(horizontal = 16.dp)
			.bottomInsets()
	) {
		Icon(
			painter = painterResource(com.sapuseven.untis.core.ui.R.drawable.core_ui_subject),
			contentDescription = null,
			tint = MiuixTheme.colorScheme.primary,
			modifier = Modifier
				.padding(top = 24.dp, bottom = 10.dp)
				.size(48.dp)
		)

		Text(
			text = title,
			style = MiuixTheme.textStyles.title2,
			fontWeight = FontWeight.Bold,
			textAlign = TextAlign.Center,
			color = MiuixTheme.colorScheme.onBackground,
			modifier = Modifier.padding(horizontal = 8.dp)
		)

		Text(
			text = time,
			style = MiuixTheme.textStyles.subtitle,
			color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
			modifier = Modifier.padding(top = 6.dp)
		)

		HorizontalDivider(
			color = MiuixTheme.colorScheme.dividerLine,
			modifier = Modifier.padding(vertical = 20.dp)
		)

		Card(
			insideMargin = PaddingValues(vertical = 4.dp),
			modifier = Modifier.fillMaxWidth()
		) {
			Column {
				TimetableItemDetailsDialogElement(
					elements = period.teachers,
					onElementClick = { onElementClick(it) },
					useLongName = true,
					icon = {
						Icon(
							painter = painterResource(id = com.sapuseven.untis.core.ui.R.drawable.core_ui_teachers),
							contentDescription = stringResource(id = R.string.feature_timetable_teachers),
							tint = MiuixTheme.colorScheme.onSurface,
							modifier = Modifier.size(22.dp)
						)
					}
				)

				TimetableItemDetailsDialogElement(
					elements = period.classes,
					onElementClick = { onElementClick(it) },
					icon = {
						Icon(
							painter = painterResource(id = com.sapuseven.untis.core.ui.R.drawable.core_ui_classes),
							contentDescription = stringResource(id = R.string.feature_timetable_classes),
							tint = MiuixTheme.colorScheme.onSurface,
							modifier = Modifier.size(22.dp)
						)
					}
				)

				TimetableItemDetailsDialogElement(
					elements = period.rooms,
					onElementClick = { onElementClick(it) },
					icon = {
						Icon(
							painter = painterResource(id = com.sapuseven.untis.core.ui.R.drawable.core_ui_rooms),
							contentDescription = stringResource(id = R.string.feature_timetable_rooms),
							tint = MiuixTheme.colorScheme.onSurface,
							modifier = Modifier.size(22.dp)
						)
					}
				)

				period.infoTexts.forEach { infoText ->
					SelectionContainer {
						PeriodDetailRow(
							leadingContent = {
								Icon(
									painter = painterResource(id = R.drawable.feature_timetable_info),
									contentDescription = stringResource(id = R.string.feature_timetable_lesson_info),
									tint = MiuixTheme.colorScheme.onSurface,
									modifier = Modifier.size(22.dp)
								)
							},
							headlineContent = {
								Text(
									text = infoText.text,
									style = MiuixTheme.textStyles.body1,
									color = MiuixTheme.colorScheme.onSurface
								)
							}
						)
					}
				}

				period.homeworks.forEach { homeWork ->
					val endDate = homeWork.endDate
					PeriodDetailRow(
						leadingContent = {
							Icon(
								painter = painterResource(id = R.drawable.infocenter_homework),
								contentDescription = stringResource(id = R.string.feature_timetable_homework),
								tint = MiuixTheme.colorScheme.onSurface,
								modifier = Modifier.size(22.dp)
							)
						},
						headlineContent = {
							ClickableUrlText(
								text = homeWork.text,
								style = MiuixTheme.textStyles.body1.copy(
									color = MiuixTheme.colorScheme.onSurface
								)
							) {
								uriHandler.openUri(it)
							}
						},
						supportingContent = {
							Text(
								text = stringResource(
									id = R.string.feature_timetable_homeworks_due_time,
									endDate.toJavaLocalDate().format(
										DateTimeFormatter.ofPattern(
											stringResource(R.string.feature_timetable_homeworks_due_time_format)
										)
									)
								),
								style = MiuixTheme.textStyles.body2,
								color = MiuixTheme.colorScheme.onSurfaceVariantSummary
							)
						},
						trailingContent = if (homeWork.attachments.isNotEmpty()) {
							{
								IconButton(onClick = { attachmentsDialog = homeWork.attachments }) {
									Icon(
										painter = painterResource(id = R.drawable.infocenter_attachments),
										contentDescription = stringResource(id = R.string.feature_timetable_infocenter_messages_attachments),
										tint = MiuixTheme.colorScheme.primary
									)
								}
							}
						} else null
					)
				}

				period.exam?.also { exam ->
					PeriodDetailRow(
						leadingContent = {
							Icon(
								painter = painterResource(id = R.drawable.infocenter_exam),
								contentDescription = stringResource(id = R.string.feature_timetable_exam),
								tint = MiuixTheme.colorScheme.error,
								modifier = Modifier.size(22.dp)
							)
						},
						headlineContent = {
							Text(
								text = exam.name ?: stringResource(id = R.string.feature_timetable_exam),
								style = MiuixTheme.textStyles.body1,
								fontWeight = FontWeight.SemiBold,
								color = MiuixTheme.colorScheme.onSurface
							)
						},
						supportingContent = exam.text?.let {
							{
								Text(
									text = it,
									style = MiuixTheme.textStyles.body2,
									color = MiuixTheme.colorScheme.onSurfaceVariantSummary
								)
							}
						}
					)
				}

				if (period.onlinePeriod == true) {
					PeriodDetailRow(
						leadingContent = {
							Icon(
								painter = painterResource(id = R.drawable.feature_timetable_lesson_online),
								contentDescription = stringResource(id = R.string.feature_timetable_lesson_info),
								tint = MiuixTheme.colorScheme.onSurface,
								modifier = Modifier.size(22.dp)
							)
						},
						headlineContent = {
							Text(
								text = stringResource(R.string.feature_timetable_lesson_online),
								style = MiuixTheme.textStyles.body1,
								color = MiuixTheme.colorScheme.onSurface
							)
						},
						trailingContent = period.onlinePeriodLink?.let { link ->
							{
								IconButton(onClick = { uriHandler.openUri(link) }) {
									Icon(
										painter = painterResource(id = R.drawable.feature_timetable_open_in_new),
										contentDescription = stringResource(R.string.feature_timetable_open_link),
										tint = MiuixTheme.colorScheme.primary
									)
								}
							}
						}
					)
				}
			}
		}
	}

	attachmentsDialog?.let { attachments ->
		com.sapuseven.untis.core.ui.dialogs.AttachmentsDialog(
			attachments = attachments,
			onDismiss = { attachmentsDialog = null }
		)
	}
}

@Composable
private fun PeriodDetailRow(
	leadingContent: (@Composable () -> Unit)? = null,
	headlineContent: @Composable () -> Unit,
	supportingContent: (@Composable () -> Unit)? = null,
	trailingContent: (@Composable () -> Unit)? = null,
) {
	Row(
		verticalAlignment = Alignment.CenterVertically,
		modifier = Modifier
			.fillMaxWidth()
			.padding(horizontal = 16.dp, vertical = 12.dp)
	) {
		if (leadingContent != null) {
			Box(modifier = Modifier.padding(end = 16.dp)) {
				leadingContent()
			}
		}
		Column(
			verticalArrangement = Arrangement.spacedBy(2.dp),
			modifier = Modifier.weight(1f)
		) {
			headlineContent()
			supportingContent?.invoke()
		}
		if (trailingContent != null) {
			Spacer(Modifier.width(8.dp))
			trailingContent()
		}
	}
}

@Composable
private fun TimetableItemDetailsDialogElement(
	elements: List<Element>,
	icon: (@Composable () -> Unit)? = null,
	useLongName: Boolean = false,
	onElementClick: (element: Element) -> Unit
) {
	if (elements.isNotEmpty()) {
		PeriodDetailRow(
			leadingContent = icon,
			headlineContent = {
				Row(
					modifier = Modifier.horizontalScroll(rememberScrollState()),
					horizontalArrangement = Arrangement.spacedBy(8.dp)
				) {
					elements.forEach { element ->
						Text(
							text = if (useLongName) element.longName else element.shortName,
							style = MiuixTheme.textStyles.body1.let {
								if (element.replaced) it.copy(textDecoration = TextDecoration.LineThrough) else it
							},
							color = MiuixTheme.colorScheme.onSurface,
							modifier = Modifier
								.clip(RoundedCornerShape(50))
								.clickable { onElementClick(element) }
								.padding(8.dp)
						)
					}
				}
			}
		)
	}
}
