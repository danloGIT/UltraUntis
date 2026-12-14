package com.sapuseven.untis.feature.infocenter.pages.messages

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.sapuseven.untis.core.model.messages.OutgoingAttachment
import com.sapuseven.untis.core.model.timetable.Attachment
import com.sapuseven.untis.core.ui.common.SmallCircularProgressIndicator
import com.sapuseven.untis.core.ui.common.SquircleShape
import com.sapuseven.untis.core.ui.common.UltraHaptic
import com.sapuseven.untis.core.ui.common.UltraPalette
import com.sapuseven.untis.core.ui.common.rememberUltraHaptics
import com.sapuseven.untis.core.ui.common.ultraPressScale
import com.sapuseven.untis.feature.infocenter.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import com.sapuseven.untis.core.ui.common.UltraIcon
import com.sapuseven.untis.core.ui.common.UltraIcons
import com.sapuseven.untis.core.ui.common.UltraText
import com.sapuseven.untis.core.ui.common.UltraTheme

internal const val DEFAULT_MAX_ATTACHMENT_COUNT = 5
internal const val DEFAULT_MAX_ATTACHMENT_BYTES = 15L * 1024L * 1024L

internal fun attachmentKey(attachment: Attachment): String =
	"${attachment.messageId ?: 0}:${attachment.storageId ?: attachment.id}:${attachment.name}"

internal fun formatFileSize(bytes: Long): String = when {
	bytes < 1024L -> "$bytes B"
	bytes < 1024L * 1024L -> String.format(Locale.getDefault(), "%.0f KB", bytes / 1024.0)
	else -> String.format(Locale.getDefault(), "%.1f MB", bytes / (1024.0 * 1024.0))
}

internal fun openDownloadedAttachment(context: Context, file: File): Boolean = runCatching {
	val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
	val ext = file.extension.lowercase(Locale.ROOT)
	val mimeType = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "*/*"
	val viewIntent = Intent(Intent.ACTION_VIEW).apply {
		setDataAndType(uri, mimeType)
		addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
		addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
	}
	try {
		context.startActivity(viewIntent)
	} catch (_: Throwable) {
		val shareIntent = Intent(Intent.ACTION_SEND).apply {
			type = mimeType
			putExtra(Intent.EXTRA_STREAM, uri)
			addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
		}
		val chooser = Intent.createChooser(shareIntent, file.name).apply {
			addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
		}
		context.startActivity(chooser)
	}
	true
}.getOrDefault(false)

internal suspend fun readOutgoingAttachments(
	context: Context,
	uris: List<Uri>,
	existing: List<OutgoingAttachment>,
	maxFileCount: Int,
	maxFileSizeBytes: Long,
): Pair<List<OutgoingAttachment>, String?> = withContext(Dispatchers.IO) {
	if (uris.isEmpty()) return@withContext existing to null

	val resolver = context.contentResolver
	val added = ArrayList<OutgoingAttachment>(uris.size)
	var errorMsg: String? = null

	for (uri in uris) {
		if (existing.size + added.size >= maxFileCount) {
			errorMsg = context.getString(R.string.feature_infocenter_messages_attachment_limit, maxFileCount)
			break
		}

		var displayName: String? = null
		var reportedSize: Long = -1L
		runCatching {
			resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
				?.use { cursor ->
					if (cursor.moveToFirst()) {
						val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
						if (nameIdx >= 0) displayName = cursor.getString(nameIdx)
						val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
						if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) reportedSize = cursor.getLong(sizeIdx)
					}
				}
		}

		if (reportedSize > maxFileSizeBytes) {
			errorMsg = context.getString(
				R.string.feature_infocenter_messages_attachment_too_large,
				formatFileSize(maxFileSizeBytes),
			)
			continue
		}

		val bytes = runCatching {
			resolver.openInputStream(uri)?.use { input ->
				input.readBytes()
			}
		}.getOrNull()

		if (bytes == null) {
			errorMsg = context.getString(R.string.feature_infocenter_messages_attachment_read_error)
			continue
		}

		if (bytes.size.toLong() > maxFileSizeBytes) {
			errorMsg = context.getString(
				R.string.feature_infocenter_messages_attachment_too_large,
				formatFileSize(maxFileSizeBytes),
			)
			continue
		}

		val mimeType = resolver.getType(uri)
			?: displayName?.substringAfterLast('.', "")
				?.lowercase(Locale.ROOT)
				?.let { MimeTypeMap.getSingleton().getMimeTypeFromExtension(it) }
			?: "application/octet-stream"

		val cleanName = displayName?.takeIf { it.isNotBlank() }
			?: uri.lastPathSegment?.substringAfterLast('/')?.takeIf { it.isNotBlank() }
			?: "attachment_${System.currentTimeMillis()}"

		added += OutgoingAttachment(
			fileName = cleanName,
			mimeType = mimeType,
			bytes = bytes,
		)
	}

	(existing + added) to errorMsg
}

@Composable
internal fun MessageAttachmentRow(
	attachment: Attachment,
	isDownloading: Boolean,
	isDark: Boolean,
	onClick: () -> Unit,
	modifier: Modifier = Modifier,
) {
	val shape = remember { SquircleShape(12.dp) }
	val badgeShape = remember { SquircleShape(8.dp) }
	val interactionSource = remember { MutableInteractionSource() }
	val performHaptic = rememberUltraHaptics()
	val ext = remember(attachment.name) {
		attachment.name.substringAfterLast('.', "").uppercase(Locale.ROOT).take(4)
	}

	Row(
		verticalAlignment = Alignment.CenterVertically,
		modifier = modifier
			.fillMaxWidth()
			.ultraPressScale(interactionSource, pressedScale = 0.98f)
			.clip(shape)
			.background(UltraPalette.raised(isDark))
			.border(0.75.dp, UltraPalette.hairline(isDark), shape)
			.clickable(
				interactionSource = interactionSource,
				indication = LocalIndication.current,
				enabled = !isDownloading,
			) {
				performHaptic(UltraHaptic.Tap)
				onClick()
			}
			.padding(horizontal = 12.dp, vertical = 10.dp)
	) {
		Box(
			contentAlignment = Alignment.Center,
			modifier = Modifier
				.size(32.dp)
				.clip(badgeShape)
				.background(UltraTheme.colorScheme.primary.copy(alpha = 0.14f))
		) {
			if (ext.isNotEmpty()) {
				UltraText(
					text = ext,
					fontSize = 10.sp,
					fontWeight = FontWeight.Bold,
					color = UltraTheme.colorScheme.primary,
					maxLines = 1,
				)
			} else {
				UltraIcon(
					painter = painterResource(id = com.sapuseven.untis.core.ui.R.drawable.core_ui_document),
					tint = UltraTheme.colorScheme.primary,
					contentDescription = null,
					modifier = Modifier.size(16.dp),
				)
			}
		}

		Spacer(Modifier.width(10.dp))

		Column(modifier = Modifier.weight(1f)) {
			UltraText(
				text = attachment.name,
				fontSize = 13.5.sp,
				fontWeight = FontWeight.Medium,
				color = UltraPalette.textPrimary(isDark),
				maxLines = 1,
				overflow = TextOverflow.Ellipsis,
			)
			if (isDownloading) {
				UltraText(
					text = stringResource(id = R.string.feature_infocenter_messages_attachment_downloading),
					fontSize = 11.sp,
					color = UltraTheme.colorScheme.primary,
				)
			}
		}

		if (isDownloading) {
			Spacer(Modifier.width(8.dp))
			SmallCircularProgressIndicator(modifier = Modifier.size(16.dp))
		}
	}
}

@Composable
internal fun PickedAttachmentsRow(
	attachments: List<OutgoingAttachment>,
	isDark: Boolean,
	onRemove: (Int) -> Unit,
	modifier: Modifier = Modifier,
) {
	if (attachments.isEmpty()) return
	val performHaptic = rememberUltraHaptics()
	val chipShape = remember { SquircleShape(10.dp) }

	Row(
		horizontalArrangement = Arrangement.spacedBy(8.dp),
		modifier = modifier
			.fillMaxWidth()
			.horizontalScroll(rememberScrollState())
	) {
		attachments.forEachIndexed { index, item ->
			Row(
				verticalAlignment = Alignment.CenterVertically,
				horizontalArrangement = Arrangement.spacedBy(6.dp),
				modifier = Modifier
					.clip(chipShape)
					.background(UltraPalette.raised(isDark))
					.border(0.75.dp, UltraPalette.hairline(isDark), chipShape)
					.padding(start = 10.dp, end = 6.dp, top = 6.dp, bottom = 6.dp)
			) {
				Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
					UltraText(
						text = item.fileName,
						fontSize = 12.sp,
						fontWeight = FontWeight.Medium,
						color = UltraPalette.textPrimary(isDark),
						maxLines = 1,
						overflow = TextOverflow.Ellipsis,
					)
					UltraText(
						text = formatFileSize(item.sizeBytes.toLong()),
						fontSize = 10.5.sp,
						color = UltraPalette.textMuted(isDark),
					)
				}
				Box(
					contentAlignment = Alignment.Center,
					modifier = Modifier
						.size(22.dp)
						.clip(SquircleShape(6.dp))
						.clickable {
							performHaptic(UltraHaptic.Tick)
							onRemove(index)
						}
				) {
					UltraIcon(
						imageVector = UltraIcons.Close,
						contentDescription = stringResource(id = R.string.feature_infocenter_delete),
						tint = UltraPalette.textSecondary(isDark),
						modifier = Modifier.size(14.dp),
					)
				}
			}
		}
	}
}
