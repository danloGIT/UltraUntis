package com.sapuseven.untis.feature.infocenter.pages.messages

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import com.sapuseven.untis.core.model.timetable.Attachment
import com.sapuseven.untis.core.ui.branding.LocalIsDarkTheme
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.ultraShimmer
import com.sapuseven.untis.feature.infocenter.R
import com.sapuseven.untis.feature.infocenter.pages.TabularMetricText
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
	hasAttachments: Boolean = false,
	onShowAttachments: () -> Unit = {}
) {
	val isDark = LocalIsDarkTheme.current
	Row(
		verticalAlignment = Alignment.Top,
		modifier = modifier
			.fillMaxWidth()
			.padding(horizontal = 16.dp, vertical = 12.dp),
	) {
		imageUrl?.let {
			val painter = rememberAsyncImagePainter(imageUrl, contentScale = ContentScale.Crop)
			Image(
				painter = painter,
				contentScale = ContentScale.Crop,
				contentDescription = null,
				modifier = Modifier
					.padding(end = 12.dp, top = 2.dp)
					.size(36.dp)
					.clip(CircleShape)
					.ultraShimmer(visible = painter.state !is AsyncImagePainter.State.Success, cornerRadius = 18.dp)
			)
		}

		Column(
			verticalArrangement = Arrangement.spacedBy(4.dp),
			modifier = Modifier.weight(1f),
		) {
			Row(
				verticalAlignment = Alignment.CenterVertically,
				horizontalArrangement = Arrangement.SpaceBetween,
				modifier = Modifier.fillMaxWidth()
			) {
				Row(
					verticalAlignment = Alignment.CenterVertically,
					horizontalArrangement = Arrangement.spacedBy(6.dp),
					modifier = Modifier.weight(1f)
				) {
					if (unread) {
						Box(
							modifier = Modifier
								.size(7.dp)
								.clip(CircleShape)
								.background(MiuixTheme.colorScheme.primary)
						)
					}
					val headerLabel = sender?.takeIf { it.isNotBlank() }
						?: stringResource(id = R.string.feature_infocenter_page_messagesofday)
					Text(
						text = headerLabel,
						maxLines = 1,
						overflow = TextOverflow.Ellipsis,
						fontSize = 12.5.sp,
						fontWeight = if (unread) FontWeight.SemiBold else FontWeight.Medium,
						color = if (unread) MiuixTheme.colorScheme.primary else UltraPalette.textSecondary(isDark),
					)
				}

				time?.takeIf(::isValidDisplayTimestamp)?.let { validTime ->
					Spacer(Modifier.width(8.dp))
					val timeText = if (validTime.date == Clock.System.todayIn(TimeZone.currentSystemDefault())) {
						validTime.toJavaLocalDateTime().format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT))
					} else {
						validTime.toJavaLocalDateTime().format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM))
					}
					TabularMetricText(
						text = timeText,
						fontSize = 11.5.sp,
						fontWeight = if (unread) FontWeight.SemiBold else FontWeight.Normal,
						color = if (unread) MiuixTheme.colorScheme.primary else UltraPalette.textMuted(isDark),
					)
				}
			}

			subject.takeIf { it.isNotBlank() }?.let {
				Text(
					text = it,
					maxLines = 1,
					overflow = TextOverflow.Ellipsis,
					fontSize = 15.sp,
					fontWeight = if (unread) FontWeight.Bold else FontWeight.SemiBold,
					color = UltraPalette.textPrimary(isDark),
				)
			}

			body?.takeIf { it.isNotBlank() }?.let { rawBody ->
				val parsedBody = remember(rawBody) { AnnotatedString.fromHtml(rawBody) }
				Text(
					text = parsedBody,
					maxLines = 2,
					overflow = TextOverflow.Ellipsis,
					fontSize = 13.sp,
					lineHeight = 18.sp,
					color = UltraPalette.textSecondary(isDark),
				)
			}
		}

		if (hasAttachments || !attachments.isNullOrEmpty()) {
			IconButton(
				onClick = onShowAttachments,
				modifier = Modifier.padding(start = 4.dp)
			) {
				Icon(
					painter = painterResource(id = R.drawable.feature_infocenter_attachments),
					contentDescription = stringResource(id = R.string.feature_infocenter_messages_attachments),
					tint = MiuixTheme.colorScheme.primary,
				)
			}
		}
	}
}
