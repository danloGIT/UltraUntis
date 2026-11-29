package com.sapuseven.untis.core.ui.datepicker

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.ChevronBackward
import top.yukonga.miuix.kmp.icon.glass.ChevronForward
import top.yukonga.miuix.kmp.theme.MiuixTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sapuseven.untis.core.ui.R
import java.time.LocalDate
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalAnimationApi::class)
@Composable
fun DatePickerHeader(
	modifier: Modifier = Modifier,
	date: LocalDate,
	onPreviousClick: () -> Unit = {},
	onNextClick: () -> Unit = {},
) {
	val isNext = remember { mutableStateOf(true) }
	Row(
		modifier = modifier
            .padding(start = 8.dp, top = 8.dp)
            .fillMaxWidth(),
		horizontalArrangement = Arrangement.SpaceBetween,
		verticalAlignment = Alignment.CenterVertically
	) {
		AnimatedContent(
			targetState = date,
			transitionSpec = {
				if (targetState > initialState) {
					(slideInVertically { height -> height } + fadeIn()).togetherWith(slideOutVertically { height -> -height } + fadeOut())
				} else {
					(slideInVertically { height -> -height } + fadeIn()).togetherWith(slideOutVertically { height -> height } + fadeOut())
				}.using(SizeTransform(clip = false))
			}
		) {
			Text(
				text = getTitleText(it),
				color = MiuixTheme.colorScheme.onSurface,
				style = MiuixTheme.textStyles.title4
			)
		}

		Row(
			horizontalArrangement = Arrangement.End,
		) {
			IconButton(
				onClick = {
					isNext.value = false
					onPreviousClick()
				},
				modifier = modifier.clip(CircleShape)
			) {
				Icon(
					imageVector = MiuixIcons.Glass.ChevronBackward,
					contentDescription = stringResource(R.string.all_datepicker_month_previous)
				)
			}

			IconButton(
				onClick = {
					isNext.value = false
					onNextClick()
				},
				modifier = modifier.clip(CircleShape)
			) {
				Icon(
					imageVector = MiuixIcons.Glass.ChevronForward,
					contentDescription = stringResource(R.string.all_datepicker_month_next)
				)
			}
		}
	}
}

internal fun getTitleText(date: LocalDate): String =
	date.format(DateTimeFormatter.ofPattern("MMMM y"))
