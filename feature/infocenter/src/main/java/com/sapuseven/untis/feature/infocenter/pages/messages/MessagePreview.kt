package com.sapuseven.untis.feature.infocenter.pages.messages

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import com.sapuseven.untis.core.model.timetable.Attachment
import com.sapuseven.untis.core.ui.common.ultraShimmer
import com.sapuseven.untis.feature.infocenter.R
import com.sapuseven.untis.feature.infocenter.pages.isValidDisplayTimestamp
import kotlinx.datetime.Clock
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toJavaLocalDateTime
import kotlinx.datetime.todayIn
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun MessagePreview(
	subject: String,
	modifier: Modifier = Modifier,
	body: String? = null,
	sender: String? = null,
	imageUrl: String? = null,
	time: LocalDateTime? = null,
	unread: Boolean = false,
	attachments: List<Attachment>? = null,
	onShowAttachments: () -> Unit = {}
) {
	val textContent = @Composable {
		Column {
			subject.takeIf { it.isNotBlank() }?.let {
				Text(
					text = subject,
					maxLines = 1,
					overflow = TextOverflow.Ellipsis,
					fontWeight = if (unread) FontWeight.Bold else FontWeight.Medium,
					style = MiuixTheme.textStyles.body1,
					color = MiuixTheme.colorScheme.onSurface
				)
			}
			body?.let {
				Text(
					text = AnnotatedString.fromHtml(body),
					maxLines = 1,
					overflow = TextOverflow.Ellipsis,
					fontWeight = if (unread) FontWeight.SemiBold else FontWeight.Normal,
					style = MiuixTheme.textStyles.body2,
					color = MiuixTheme.colorScheme.onSurfaceVariantSummary
				)
			}
		}
	}

	Row(
		modifier = modifier
			.fillMaxWidth()
			.padding(horizontal = 16.dp, vertical = 14.dp),
	) {
		imageUrl?.let {
			val painter = rememberAsyncImagePainter(imageUrl, contentScale = ContentScale.Crop)

			Image(
				painter = painter,
				contentScale = ContentScale.Crop,
				contentDescription = null,
				modifier = Modifier
					.padding(end = 14.dp)
					.size(40.dp)
					.clip(shape = CircleShape)
					.ultraShimmer(visible = painter.state !is AsyncImagePainter.State.Success, cornerRadius = 20.dp)
			)
		}

		Column(modifier = Modifier.weight(1f)) {
			sender?.let {
				Text(
					text = sender,
					maxLines = 1,
					overflow = TextOverflow.Ellipsis,
					style = MiuixTheme.textStyles.title4,
					color = MiuixTheme.colorScheme.onSurface
				)
			}
			textContent()
		}

		Column(
			horizontalAlignment = Alignment.End,
			modifier = Modifier.padding(start = 12.dp)
		) {
			time?.takeIf(::isValidDisplayTimestamp)?.let { validTime ->
				Text(
					text = if (validTime.date == Clock.System.todayIn(TimeZone.currentSystemDefault()))
						validTime.toJavaLocalDateTime().format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
					else
						validTime.toJavaLocalDateTime().format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)),
					style = MiuixTheme.textStyles.footnote1,
					color = MiuixTheme.colorScheme.onSurfaceVariantSummary
				)
			}
			attachments?.takeIf { it.isNotEmpty() }?.let {
				IconButton(onClick = { onShowAttachments() }) {
					Icon(
						painter = painterResource(id = R.drawable.feature_infocenter_attachments),
						contentDescription = stringResource(id = R.string.feature_infocenter_messages_attachments),
						tint = MiuixTheme.colorScheme.primary
					)
				}
			}
		}
	}
}
