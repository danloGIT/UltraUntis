package com.sapuseven.untis.feature.notifications.infocenter

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Context.MODE_PRIVATE
import android.content.Context.NOTIFICATION_SERVICE
import android.content.pm.PackageManager
import android.os.Build
import android.text.Html
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.edit
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.sapuseven.untis.core.model.messages.DirectMessage
import com.sapuseven.untis.core.model.messages.MessageOfDay
import com.sapuseven.untis.feature.notifications.R
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class InfoCenterNotificationRepository @Inject constructor(
	@param:ApplicationContext private val context: Context,
) {
	companion object {
		const val CHANNEL_ID_INFOCENTER = "notifications.infocenter"
		private const val PREFS_NAME = "ultrauntis_infocenter_notif_state"
		private const val KEY_INITIALIZED_PREFIX = "initialized_"
		private const val KEY_SEEN_DIRECT_PREFIX = "seen_direct_"
		private const val KEY_SEEN_MOD_PREFIX = "seen_mod_"
		private const val KEY_ACTIVE_NOTIF_IDS_PREFIX = "active_notif_ids_"
		private const val UNIQUE_WORK_NAME = "InfoCenterPeriodicSync"
		private const val MAX_SEEN_IDS = 150
	}

	private val prefs by lazy { context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE) }

	fun ensureChannel() {
		if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
		val manager = context.getSystemService(NOTIFICATION_SERVICE) as NotificationManager
		val channel = NotificationChannel(
			CHANNEL_ID_INFOCENTER,
			context.getString(R.string.feature_notifications_channel_infocenter),
			NotificationManager.IMPORTANCE_DEFAULT,
		).apply {
			description = context.getString(R.string.feature_notifications_channel_infocenter_desc)
		}
		manager.createNotificationChannel(channel)
	}

	/**
	 * Processes fetched unread direct messages and daily school messages.
	 * On first sync for a user, existing IDs are seeded silently so enabling Info Center alerts
	 * never floods old notifications. Returns the number of newly posted notifications.
	 */
	fun processUpdates(
		userId: Long,
		unreadDirectMessages: List<DirectMessage>,
		messagesOfDay: List<MessageOfDay>,
	): Int {
		val initKey = KEY_INITIALIZED_PREFIX + userId
		val directKey = KEY_SEEN_DIRECT_PREFIX + userId
		val modKey = KEY_SEEN_MOD_PREFIX + userId

		val currentDirectIds = unreadDirectMessages.map { it.id.toString() }
		val currentModIds = messagesOfDay.map { modFingerprint(it) }

		if (!prefs.getBoolean(initKey, false)) {
			prefs.edit {
				putBoolean(initKey, true)
				putStringSet(directKey, currentDirectIds.takeLast(MAX_SEEN_IDS).toSet())
				putStringSet(modKey, currentModIds.takeLast(MAX_SEEN_IDS).toSet())
			}
			return 0
		}

		val seenDirect = prefs.getStringSet(directKey, emptySet()).orEmpty()
		val seenMod = prefs.getStringSet(modKey, emptySet()).orEmpty()

		val newDirect = unreadDirectMessages.filter { it.id.toString() !in seenDirect }
		val newMod = messagesOfDay.filter { modFingerprint(it) !in seenMod }

		val updatedDirect = (seenDirect + currentDirectIds).toList().takeLast(MAX_SEEN_IDS).toSet()
		val updatedMod = (seenMod + currentModIds).toList().takeLast(MAX_SEEN_IDS).toSet()
		prefs.edit {
			putStringSet(directKey, updatedDirect)
			putStringSet(modKey, updatedMod)
		}

		var posted = 0
		if (newDirect.isNotEmpty()) {
			if (newDirect.size == 1) {
				val msg = newDirect.first()
				val senderName = msg.sender?.name?.takeIf { it.isNotBlank() }
					?: context.getString(R.string.feature_notifications_infocenter_default_sender)
				val subject = msg.subject?.takeIf { it.isNotBlank() }
					?: context.getString(R.string.feature_notifications_infocenter_new_message_title)
				val snippet = stripHtml(msg.body.orEmpty())
				val title = "$senderName · $subject"
				val body = snippet.ifBlank { subject }
				if (postNotification(userId, directNotificationId(userId, msg.id), title, listOf(body))) {
					posted++
				}
			} else {
				val title = context.resources.getQuantityString(
					R.plurals.feature_notifications_infocenter_new_messages_title,
					newDirect.size,
					newDirect.size,
				)
				val lines = newDirect.map { msg ->
					val sender = msg.sender?.name?.takeIf { it.isNotBlank() }
					val subj = msg.subject?.takeIf { it.isNotBlank() } ?: stripHtml(msg.body.orEmpty())
					if (!sender.isNullOrBlank() && subj.isNotBlank()) "$sender: $subj" else subj.ifBlank { title }
				}
				if (postNotification(userId, summaryNotificationId(userId, 1), title, lines)) {
					posted++
				}
			}
		}

		if (newMod.isNotEmpty()) {
			val title = context.resources.getQuantityString(
				R.plurals.feature_notifications_infocenter_new_notices_title,
				newMod.size,
				newMod.size,
			)
			val lines = newMod.map { mod ->
				val subj = mod.subject.trim()
				val body = stripHtml(mod.body)
				when {
					subj.isNotBlank() && body.isNotBlank() -> "$subj: $body"
					subj.isNotBlank() -> subj
					else -> body
				}
			}
			if (postNotification(userId, summaryNotificationId(userId, 2), title, lines)) {
				posted++
			}
		}

		return posted
	}

	fun cancelForUser(userId: Long) {
		val key = KEY_ACTIVE_NOTIF_IDS_PREFIX + userId
		val ids = prefs.getStringSet(key, emptySet()).orEmpty()
		val manager = NotificationManagerCompat.from(context)
		ids.forEach { raw -> raw.toIntOrNull()?.let { manager.cancel(it) } }
		prefs.edit {
			remove(key)
			remove(KEY_INITIALIZED_PREFIX + userId)
			remove(KEY_SEEN_DIRECT_PREFIX + userId)
			remove(KEY_SEEN_MOD_PREFIX + userId)
		}
	}

	fun schedulePeriodicSync(intervalHours: Int = 2) {
		val clampedHours = intervalHours.coerceIn(1, 12).toLong()
		val constraints = Constraints.Builder()
			.setRequiredNetworkType(NetworkType.CONNECTED)
			.build()
		val request = PeriodicWorkRequestBuilder<InfoCenterSyncWorker>(clampedHours, TimeUnit.HOURS)
			.setConstraints(constraints)
			.build()
		WorkManager.getInstance(context).enqueueUniquePeriodicWork(
			UNIQUE_WORK_NAME,
			ExistingPeriodicWorkPolicy.UPDATE,
			request,
		)
	}

	fun cancelPeriodicSync() {
		WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
	}

	private fun postNotification(
		userId: Long,
		notificationId: Int,
		title: String,
		lines: List<String>,
	): Boolean {
		ensureChannel()
		if (!canPostNotifications()) return false
		val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
		val contentIntent = launchIntent?.let {
			PendingIntent.getActivity(
				context,
				notificationId,
				it,
				PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
			)
		}

		val summary = lines.firstOrNull().orEmpty()
		val inbox = NotificationCompat.InboxStyle().setBigContentTitle(title)
		lines.take(6).forEach { inbox.addLine(it) }
		if (lines.size > 6) inbox.setSummaryText("+${lines.size - 6}")

		val builder = NotificationCompat.Builder(context, CHANNEL_ID_INFOCENTER)
			.setSmallIcon(R.drawable.feature_notifications_messages)
			.setContentTitle(title)
			.setContentText(summary)
			.setStyle(inbox)
			.setPriority(NotificationCompat.PRIORITY_DEFAULT)
			.setCategory(NotificationCompat.CATEGORY_MESSAGE)
			.setAutoCancel(true)

		if (contentIntent != null) {
			builder.setContentIntent(contentIntent)
		}

		NotificationManagerCompat.from(context).notify(notificationId, builder.build())
		val key = KEY_ACTIVE_NOTIF_IDS_PREFIX + userId
		val updated = prefs.getStringSet(key, emptySet()).orEmpty().toMutableSet()
		updated.add(notificationId.toString())
		prefs.edit { putStringSet(key, updated) }
		return true
	}

	private fun directNotificationId(userId: Long, messageId: Long): Int =
		(9_100_000L + (userId * 997L) + (messageId and 0xFFFFL)).toInt()

	private fun summaryNotificationId(userId: Long, kind: Int): Int =
		(9_500_000L + (userId * 997L) + kind).toInt()

	private fun modFingerprint(mod: MessageOfDay): String =
		"${mod.id}_${mod.subject.hashCode()}_${mod.body.hashCode()}"

	private fun stripHtml(raw: String): String =
		Html.fromHtml(raw, Html.FROM_HTML_MODE_COMPACT)
			.toString()
			.replace('\n', ' ')
			.replace(Regex("\\s+"), " ")
			.trim()

	private fun canPostNotifications(): Boolean {
		return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
			ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
		} else {
			true
		}
	}
}
