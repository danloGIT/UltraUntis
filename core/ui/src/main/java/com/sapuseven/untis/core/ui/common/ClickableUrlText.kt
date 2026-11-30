package com.sapuseven.untis.core.ui.common

import androidx.compose.foundation.text.ClickableText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.utils.TextUtils.annotateUrls
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun ClickableUrlText(
	text: String,
	modifier: Modifier = Modifier,
	style: TextStyle = MiuixTheme.textStyles.body1.copy(
		color = UltraPalette.textPrimary(LocalIsDarkTheme.current)
	),
	softWrap: Boolean = true,
	overflow: TextOverflow = TextOverflow.Clip,
	maxLines: Int = Int.MAX_VALUE,
	onTextLayout: (TextLayoutResult) -> Unit = {},
	onClick: (String) -> Unit
) {
	val isDark = LocalIsDarkTheme.current
	val fallbackInk = UltraPalette.textPrimary(isDark)
	val resolvedColor = style.color.takeOrElse {
		LocalContentColor.current.takeOrElse { fallbackInk }
	}.let { candidate ->
		if (candidate == Color.Black && isDark) fallbackInk else candidate
	}
	val annotatedText = annotateUrls(text)
	ClickableText(
		annotatedText,
		modifier = modifier,
		style = style.copy(color = resolvedColor),
		softWrap = softWrap,
		overflow = overflow,
		maxLines = maxLines,
		onTextLayout = onTextLayout,
		onClick = { clickPos ->
			annotatedText.getStringAnnotations(tag = "url", start = clickPos, end = clickPos)
				.firstOrNull()
				?.let {
					onClick(it.item)
				}
		}
	)
}
