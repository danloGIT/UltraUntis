package com.sapuseven.untis.feature.timetable.mapper

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import com.sapuseven.untis.core.datastore.effectiveSchoolBackgrounds
import com.sapuseven.untis.core.datastore.model.UserSettings
import com.sapuseven.untis.core.domain.timetable.ELEMENT_NAME_SEPARATOR
import com.sapuseven.untis.core.domain.timetable.classes
import com.sapuseven.untis.core.domain.timetable.isCancelled
import com.sapuseven.untis.core.domain.timetable.isExam
import com.sapuseven.untis.core.domain.timetable.isIrregular
import com.sapuseven.untis.core.domain.timetable.rooms
import com.sapuseven.untis.core.domain.timetable.subjects
import com.sapuseven.untis.core.domain.timetable.teachers
import com.sapuseven.untis.core.domain.timetable.toShortString
import com.sapuseven.untis.core.model.timetable.Element
import com.sapuseven.untis.core.model.timetable.ElementType
import com.sapuseven.untis.core.model.timetable.Period
import com.sapuseven.untis.feature.timetable.weekview.EventStyle
import com.sapuseven.untis.feature.timetable.weekview.WeekViewEvent
import kotlinx.datetime.LocalDate
import javax.inject.Inject

class TimetableMapper @Inject constructor() {
	fun mapPeriodsToWeekViewEvents(
		periods: List<Period>,
		contextType: ElementType? = null,
		userSettings: UserSettings? = null,
		homeworkBySubjectAndDate: Set<Pair<Long, LocalDate>> = emptySet(),
	): List<WeekViewEvent<Period>> {
		val hideCancelled = userSettings?.timetableHideCancelled ?: false
		val hiddenPeriodIds = userSettings?.hiddenPeriodIdsList?.toSet().orEmpty()
		val locallyCancelledIds = userSettings?.locallyCancelledPeriodIdsList?.toSet().orEmpty()
		val substitutionsIrregular = userSettings?.substitutionsIrregularOrDefault() ?: true

		return periods
			.asSequence()
			.filterNot { it.id in hiddenPeriodIds }
			.filterNot { hideCancelled && (it.isCancelled() || it.id in locallyCancelledIds) }
			.map { period ->
				val hasReplacedElement = period.hasReplacedElements()
				period.forceIrregular = substitutionsIrregular && hasReplacedElement
				mapPeriodToWeekViewEvent(
					period = period,
					contextType = contextType,
					userSettings = userSettings,
					includeReplacements = true,
					homeworkBySubjectAndDate = homeworkBySubjectAndDate,
					isCancelledOverride = period.isCancelled() || period.id in locallyCancelledIds,
				)
			}
			.toList()
	}

	fun mapPeriodToWeekViewEvent(
		period: Period,
		contextType: ElementType? = null,
		userSettings: UserSettings? = null,
		includeReplacements: Boolean = true,
		homeworkBySubjectAndDate: Set<Pair<Long, LocalDate>> = emptySet(),
		isCancelledOverride: Boolean? = null,
	): WeekViewEvent<Period> {
		val substitutionsIrregular = userSettings?.substitutionsIrregularOrDefault() ?: true
		if (substitutionsIrregular && period.hasReplacedElements()) {
			period.forceIrregular = true
		}

		val locallyCancelledIds = userSettings?.locallyCancelledPeriodIdsList?.toSet().orEmpty()
		val isCancelled = isCancelledOverride ?: (period.isCancelled() || period.id in locallyCancelledIds)
		val isExam = period.isExam()
		val isIrregular = period.isIrregular()
		val periodDate = period.startDateTime.date
		val hasHomework = period.homeworks.isNotEmpty() ||
			period.subjects.any { (it.id to periodDate) in homeworkBySubjectAndDate }

		return WeekViewEvent(
			id = period.id,
			title = period.subjects.toShortString().ifBlank {
				period.exam?.name ?: "?"
			},
			top = (
				if (contextType == ElementType.TEACHER)
					period.classes.toShortAnnotatedString(includeReplacements)
				else
					period.teachers.toShortAnnotatedString(includeReplacements)
				),
			bottom = (
				if (contextType == ElementType.ROOM)
					period.classes.toShortAnnotatedString(includeReplacements)
				else
					period.rooms.toShortAnnotatedString(includeReplacements)
				),
			eventStyle = resolveEventStyle(period, userSettings, isCancelled),
			start = period.startDateTime,
			end = period.endDateTime,
			data = period,
			hasHomework = hasHomework,
			hasInfo = period.infoTexts.isNotEmpty(),
			isSubstitution = isIrregular,
			isExam = isExam,
			isCancelled = isCancelled,
		)
	}

	private fun resolveEventStyle(
		period: Period,
		userSettings: UserSettings?,
		isCancelled: Boolean = period.isCancelled(),
	): EventStyle {
		val schoolBg = period.resolveSchoolColorStyle(isCancelled)
		val schoolFlags = userSettings.effectiveSchoolBackgrounds()

		fun UserSettings?.usableColor(hasColor: Boolean, argb: Int): Color? =
			this?.takeIf { hasColor && argb != 0 }
				?.let { Color(it.let { _ -> argb }) }
				?.takeIf { it.isUsableBackgroundColor() }

		val customRegularColor = userSettings?.let { userSettings.usableColor(it.hasBackgroundRegular(), it.backgroundRegular) }
		val customExamColor = userSettings?.let { userSettings.usableColor(it.hasBackgroundExam(), it.backgroundExam) }
		val customIrregularColor = userSettings?.let { userSettings.usableColor(it.hasBackgroundIrregular(), it.backgroundIrregular) }
		val customCancelledColor = userSettings?.let { userSettings.usableColor(it.hasBackgroundCancelled(), it.backgroundCancelled) }

		// Default to regular subject color; allow explicit per-status custom (or school) colors when configured.
		val regularBaseStyle = when {
			schoolFlags.contains("regular") && schoolBg != null -> schoolBg
			customRegularColor != null -> EventStyle.Custom(customRegularColor)
			else -> EventStyle.Regular
		}

		val baseStyle = when {
			isCancelled -> when {
				!schoolFlags.contains("cancelled") && customCancelledColor != null -> EventStyle.Custom(customCancelledColor)
				schoolFlags.contains("cancelled") && schoolBg != null -> schoolBg
				else -> regularBaseStyle
			}
			period.isExam() -> when {
				!schoolFlags.contains("exam") && customExamColor != null -> EventStyle.Custom(customExamColor)
				schoolFlags.contains("exam") && schoolBg != null -> schoolBg
				else -> regularBaseStyle
			}
			period.isIrregular() -> when {
				!schoolFlags.contains("irregular") && customIrregularColor != null -> EventStyle.Custom(customIrregularColor)
				schoolFlags.contains("irregular") && schoolBg != null -> schoolBg
				else -> regularBaseStyle
			}
			else -> regularBaseStyle
		}

		val crossOutEnabled = if (userSettings?.hasLessonCancelledCrossOutEnable() == true) {
			userSettings.lessonCancelledCrossOutEnable
		} else {
			true
		}
		return if (isCancelled && crossOutEnabled) {
			baseStyle.withTextStyle(TextStyle(textDecoration = TextDecoration.LineThrough))
		} else {
			baseStyle
		}
	}

	private fun Period.resolveSchoolColorStyle(isCancelled: Boolean = isCancelled()): EventStyle.Custom? {
		val parsedBg = subjects.firstNotNullOfOrNull { parseUsableSchoolColor(it.backColor) }
			?: if (!isExam() && !isIrregular() && !isCancelled) {
				parseUsableSchoolColor(innerBackColor, rejectNearWhite = true)
					?: parseUsableSchoolColor(backColor, rejectNearWhite = true)
			} else {
				null
			}
			?: return null
		return EventStyle.Custom(color = parsedBg, textStyle = null)
	}

	private fun parseUsableSchoolColor(raw: String?, rejectNearWhite: Boolean = false): Color? {
		val cleaned = raw?.trim()?.takeIf { it.isNotBlank() } ?: return null
		val hex = cleaned.removePrefix("#")
		val argb = when (hex.length) {
			6 -> hex.toLongOrNull(16)?.or(0xFF000000L) ?: return null
			8 -> hex.toLongOrNull(16) ?: return null
			else -> return null
		}
		val parsed = Color(argb.toInt())
		return parsed.takeIf { it.isUsableBackgroundColor(rejectNearWhite) }
	}

	private fun Color.isUsableBackgroundColor(rejectNearWhite: Boolean = false): Boolean {
		if (alpha < 0.10f) return false
		val isNearBlack = red < 0.08f && green < 0.08f && blue < 0.08f
		if (isNearBlack) return false
		if (rejectNearWhite && red > 0.96f && green > 0.96f && blue > 0.96f) return false
		return true
	}

	private fun Period.hasReplacedElements(): Boolean =
		classes.any { it.replaced } ||
			teachers.any { it.replaced } ||
			subjects.any { it.replaced } ||
			rooms.any { it.replaced }

	private fun UserSettings.substitutionsIrregularOrDefault(): Boolean =
		if (hasTimetableSubstitutionsIrregular()) timetableSubstitutionsIrregular else true
}

private fun List<Element>.toShortAnnotatedString(showReplacements: Boolean): AnnotatedString {
	return buildAnnotatedString {
		var appendedAny = false
		forEach { element ->
			if (!showReplacements && element.replaced) return@forEach
			if (appendedAny) append(ELEMENT_NAME_SEPARATOR)
			appendedAny = true

			if (element.replaced) {
				withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) {
					append(element.shortName)
				}
			} else {
				append(element.shortName)
			}
		}
	}
}
