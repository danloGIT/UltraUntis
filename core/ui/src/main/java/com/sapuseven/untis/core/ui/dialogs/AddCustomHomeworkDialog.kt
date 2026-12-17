package com.sapuseven.untis.core.ui.dialogs

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sapuseven.untis.core.model.timetable.Element
import com.sapuseven.untis.core.ui.R
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraDialog
import com.sapuseven.untis.core.ui.common.UltraHaptic
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.rememberUltraHaptics
import com.sapuseven.untis.core.ui.common.ultraGlowGradientSurface
import top.yukonga.miuix.kmp.basic.ButtonDefaults
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.ChevronBackward
import top.yukonga.miuix.kmp.icon.glass.ChevronForward
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun AddCustomHomeworkDialog(
	show: Boolean,
	subjects: List<Element>,
	initialSubject: Element?,
	initialDueDate: LocalDate,
	minDate: LocalDate = LocalDate.now(),
	onDismiss: () -> Unit,
	onSave: (subject: Element?, text: String, dueDate: LocalDate) -> Unit,
) {
	if (!show) return

	val isDark = LocalIsDarkTheme.current
	val performHaptic = rememberUltraHaptics()
	val today = remember { LocalDate.now() }
	val safeMinDate = remember(minDate, today) { if (minDate.isAfter(today)) today else minDate }

	var text by remember(show) { mutableStateOf("") }
	var selectedSubject by remember(show, initialSubject?.id) { mutableStateOf(initialSubject) }
	var dueDate by remember(show, initialDueDate) {
		mutableStateOf(if (initialDueDate.isBefore(safeMinDate)) safeMinDate else initialDueDate)
	}
	val dateFormatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }

	UltraDialog(
		show = true,
		title = stringResource(id = R.string.core_ui_homework_add),
		onDismissRequest = onDismiss,
	) {
		Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
			val textFieldShape = remember { SquircleShape(16.dp) }
			TextField(
				value = text,
				onValueChange = { text = it },
				label = stringResource(id = R.string.core_ui_homework_placeholder),
				useLabelAsPlaceholder = true,
				singleLine = false,
				maxLines = 4,
				cornerRadius = 16.dp,
				modifier = Modifier
					.fillMaxWidth()
					.ultraGlowGradientSurface(shape = textFieldShape, isPrimary = false, isDark = isDark, intensity = 0.88f),
			)

			if (subjects.isNotEmpty() || initialSubject != null) {
				Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
					Text(
						text = stringResource(id = R.string.core_ui_homework_subject),
						fontSize = 12.sp,
						fontWeight = FontWeight.Medium,
						color = UltraPalette.textSecondary(isDark),
					)
					val options = remember(subjects, initialSubject) {
						val combined = buildList {
							if (initialSubject != null && subjects.none { it.id == initialSubject.id }) {
								add(initialSubject)
							}
							addAll(subjects.sortedBy { it.shortName })
						}
						combined.distinctBy { it.id }
					}
					Row(
						horizontalArrangement = Arrangement.spacedBy(6.dp),
						modifier = Modifier
							.fillMaxWidth()
							.horizontalScroll(rememberScrollState())
					) {
						SubjectPillChip(
							label = stringResource(id = R.string.core_ui_homework_subject_general),
							selected = selectedSubject == null,
							isDark = isDark,
							onClick = {
								performHaptic(UltraHaptic.Tick)
								selectedSubject = null
							},
						)
						options.forEach { subj ->
							val label = subj.shortName.ifBlank { subj.longName }
							SubjectPillChip(
								label = label,
								selected = selectedSubject?.id == subj.id,
								isDark = isDark,
								onClick = {
									performHaptic(UltraHaptic.Tick)
									selectedSubject = subj
								},
							)
						}
					}
				}
			}

			Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
				Text(
					text = stringResource(id = R.string.core_ui_homework_due_date),
					fontSize = 12.sp,
					fontWeight = FontWeight.Medium,
					color = UltraPalette.textSecondary(isDark),
				)
				val dateRowShape = remember { SquircleShape(14.dp) }
				Row(
					verticalAlignment = Alignment.CenterVertically,
					horizontalArrangement = Arrangement.SpaceBetween,
					modifier = Modifier
						.fillMaxWidth()
						.clip(dateRowShape)
						.background(UltraPalette.raised(isDark))
						.ultraGlowGradientSurface(shape = dateRowShape, isPrimary = false, isDark = isDark, intensity = 0.72f)
						.padding(horizontal = 6.dp, vertical = 2.dp)
				) {
					IconButton(
						onClick = {
							val prev = dueDate.minusDays(1)
							if (!prev.isBefore(safeMinDate)) {
								performHaptic(UltraHaptic.Tick)
								dueDate = prev
							}
						},
						enabled = dueDate.isAfter(safeMinDate),
					) {
						Icon(
							imageVector = MiuixIcons.Glass.ChevronBackward,
							contentDescription = null,
							tint = UltraPalette.textPrimary(isDark),
							modifier = Modifier.size(18.dp),
						)
					}
					Text(
						text = dueDate.format(dateFormatter),
						style = TextStyle(fontFeatureSettings = "tnum", fontSize = 14.sp, fontWeight = FontWeight.SemiBold),
						color = UltraPalette.textPrimary(isDark),
					)
					IconButton(
						onClick = {
							performHaptic(UltraHaptic.Tick)
							dueDate = dueDate.plusDays(1)
						},
					) {
						Icon(
							imageVector = MiuixIcons.Glass.ChevronForward,
							contentDescription = null,
							tint = UltraPalette.textPrimary(isDark),
							modifier = Modifier.size(18.dp),
						)
					}
				}

				Row(
					horizontalArrangement = Arrangement.spacedBy(6.dp),
					modifier = Modifier
						.fillMaxWidth()
						.horizontalScroll(rememberScrollState())
				) {
					val quickDates = listOf(
						stringResource(id = R.string.core_ui_homework_tomorrow) to today.plusDays(1),
						stringResource(id = R.string.core_ui_homework_in_2_days) to today.plusDays(2),
						stringResource(id = R.string.core_ui_homework_next_week) to today.plusWeeks(1),
					)
					quickDates.forEach { (label, targetDate) ->
						SubjectPillChip(
							label = label,
							selected = dueDate == targetDate,
							isDark = isDark,
							onClick = {
								performHaptic(UltraHaptic.Tick)
								dueDate = targetDate
							},
						)
					}
				}
			}

			Row(
				horizontalArrangement = Arrangement.spacedBy(8.dp),
				modifier = Modifier.fillMaxWidth()
			) {
				TextButton(
					text = stringResource(id = R.string.all_cancel),
					onClick = onDismiss,
					modifier = Modifier
						.weight(1f)
						.ultraGlowGradientSurface(isPrimary = false, isDark = isDark),
				)
				TextButton(
					text = stringResource(id = R.string.all_save),
					colors = ButtonDefaults.textButtonColorsPrimary(),
					enabled = text.isNotBlank(),
					onClick = {
						val trimmed = text.trim()
						if (trimmed.isNotEmpty()) {
							performHaptic(UltraHaptic.Confirm)
							onSave(selectedSubject, trimmed, dueDate)
							onDismiss()
						}
					},
					modifier = Modifier
						.weight(1f)
						.ultraGlowGradientSurface(isPrimary = true, isDark = isDark, enabled = text.isNotBlank()),
				)
			}
		}
	}
}

@Composable
private fun SubjectPillChip(
	label: String,
	selected: Boolean,
	isDark: Boolean,
	onClick: () -> Unit,
) {
	val chipShape = remember { SquircleShape(10.dp) }
	Box(
		modifier = Modifier
			.clip(chipShape)
			.background(
				if (selected) MiuixTheme.colorScheme.primary
				else UltraPalette.raised(isDark)
			)
			.ultraGlowGradientSurface(
				shape = chipShape,
				isPrimary = selected,
				isDark = isDark,
				intensity = if (selected) 0.92f else 0.72f,
			)
			.clickable(onClick = onClick)
			.padding(horizontal = 11.dp, vertical = 6.dp)
	) {
		Text(
			text = label,
			fontSize = 12.sp,
			fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
			color = if (selected) MiuixTheme.colorScheme.onPrimary else UltraPalette.textPrimary(isDark),
			maxLines = 1,
			overflow = TextOverflow.Ellipsis,
		)
	}
}
