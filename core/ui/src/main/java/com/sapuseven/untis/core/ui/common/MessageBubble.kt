package com.sapuseven.untis.core.ui.common

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.sapuseven.untis.core.ui.R
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CardDefaults
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.theme.LocalContentColor

@Composable
fun MessageBubble(
	modifier: Modifier = Modifier,
	colors: MessageBubbleColors = MessageBubbleDefaults.defaultColors(),
	icon: @Composable (() -> Unit)? = null,
	@StringRes messageText: Int?,
	messageTextRaw: String? = null
) {
	AnimatedValueVisibility(value = messageText) {
		CompositionLocalProvider(LocalContentColor provides colors.contentColor) {
			Card(
				colors = CardDefaults.defaultColors(
					color = colors.containerColor,
					contentColor = colors.contentColor
				),
				insideMargin = PaddingValues(0.dp),
				modifier = modifier
			) {
				Row(verticalAlignment = Alignment.CenterVertically) {
					if (icon != null) {
						Box(
							Modifier
								.align(Alignment.CenterVertically)
								.padding(start = 16.dp, top = 16.dp, bottom = 16.dp)
						) { icon() }
					}

					Column(
						modifier = Modifier
							.weight(1f)
							.padding(vertical = 10.dp)
					) {
						Box(
							Modifier.padding(horizontal = 16.dp),
							contentAlignment = Alignment.CenterStart
						) {
							Text(
								text = stringResource(id = it),
								style = UltraTheme.textStyles.title4,
								fontWeight = FontWeight.SemiBold,
								color = colors.contentColor
							)
						}

						if (messageTextRaw?.isNotBlank() == true) {
							Box(
								Modifier.padding(horizontal = 16.dp),
								contentAlignment = Alignment.CenterStart
							) {
								Text(
									text = messageTextRaw,
									style = UltraTheme.textStyles.body2,
									color = colors.contentColor
								)
							}
						}
					}
				}
			}
		}
	}
}

@Immutable
class MessageBubbleColors(
	val containerColor: Color,
	val contentColor: Color,
)

object MessageBubbleDefaults {
	@Composable
	fun defaultColors() = MessageBubbleColors(
		containerColor = UltraTheme.colorScheme.primary,
		contentColor = UltraTheme.colorScheme.onPrimary,
	)

	@Composable
	fun primaryColors() = MessageBubbleColors(
		containerColor = UltraTheme.colorScheme.primaryContainer,
		contentColor = UltraTheme.colorScheme.onPrimaryContainer,
	)

	@Composable
	fun errorColors() = MessageBubbleColors(
		containerColor = UltraTheme.colorScheme.errorContainer,
		contentColor = UltraTheme.colorScheme.onErrorContainer,
	)
}

@Preview
@Composable
fun MessageBubbleErrorPreview() {
	MessageBubble(
		icon = {
			Icon(
				painter = painterResource(id = R.drawable.core_ui_error),
				contentDescription = stringResource(id = R.string.all_error)
			)
		},
		colors = MessageBubbleDefaults.primaryColors(),
		messageText = R.string.errormessagedictionary_generic,
		messageTextRaw = "Here can be some additional error details that can even be very long"
	)
}

@Preview
@Composable
fun MessageBubbleErrorColorPreview() {
	MessageBubble(
		icon = {
			Icon(
				painter = painterResource(id = R.drawable.core_ui_error),
				contentDescription = stringResource(id = R.string.all_error)
			)
		},
		colors = MessageBubbleDefaults.errorColors(),
		messageText = R.string.errormessagedictionary_generic,
		messageTextRaw = "Here can be some additional error details that can even be very long"
	)
}
