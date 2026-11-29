package com.sapuseven.untis.feature.notifications.events

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.PendingIntent.FLAG_IMMUTABLE
import android.app.PendingIntent.FLAG_NO_CREATE
import android.app.PendingIntent.FLAG_UPDATE_CURRENT
import android.content.Context
import android.content.Context.ALARM_SERVICE
import android.content.Context.MODE_PRIVATE
import android.content.Context.NOTIFICATION_SERVICE
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.edit
import com.sapuseven.untis.core.data.system.setBest
import com.sapuseven.untis.core.domain.service.ScheduledAlarmInfo
import com.sapuseven.untis.feature.notifications.R
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class EventNotificationRepository @Inject constructor(
	@param:ApplicationContext private val context: Context,
) {
	companion object {
		private const val LOG_TAG = "EventNotifRepo"
		private const val PREFS_NAME = "ultrauntis_event_notifications"
		private const val KEY_ACTIVE_EXAM_IDS_PREFIX = "exam_active_ids_"
		private const val KEY_ACTIVE_ALERT_IDS_PREFIX = "alert_active_ids_"
		private const val KEY_SHOWN_PREFIX = "event_shown_"

		const val CHANNEL_ID_EXAMS = "notifications.exams"
		const val CHANNEL_ID_CANCELLED = "notifications.cancelled"
		const val CHANNEL_ID_IRREGULAR = "notifications.irregular"
		const val CHANNEL_ID_NEXT_ALARM = "alarms.upcoming"
	}

	private val prefs by lazy { context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE) }

	fun ensureChannels() {
		if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
		val manager = context.getSystemService(NOTIFICATION_SERVICE) as NotificationManager
		listOf(
			NotificationChannel(
				CHANNEL_ID_EXAMS,
				context.getString(R.string.feature_notifications_channel_exams),
				NotificationManager.IMPORTANCE_DEFAULT,
			).apply {
				description = context.getString(R.string.feature_notifications_channel_exams_desc)
			},
			NotificationChannel(
				CHANNEL_ID_CANCELLED,
				context.getString(R.string.feature_notifications_channel_cancelled),
				NotificationManager.IMPORTANCE_DEFAULT,
			).apply {
				description = context.getString(R.string.feature_notifications_channel_cancelled_desc)
			},
			NotificationChannel(
				CHANNEL_ID_IRREGULAR,
				context.getString(R.string.feature_notifications_channel_irregular),
				NotificationManager.IMPORTANCE_DEFAULT,
			).apply {
				description = context.getString(R.string.feature_notifications_channel_irregular_desc)
			},
			NotificationChannel(
				CHANNEL_ID_NEXT_ALARM,
				context.getString(R.string.feature_notifications_channel_next_alarm),
				NotificationManager.IMPORTANCE_LOW,
			).apply {
				description = context.getString(R.string.feature_notifications_channel_next_alarm_desc)
			},
		).forEach { manager.createNotificationChannel(it) }
	}

	fun examNotificationId(userId: Long, examDate: LocalDate): Int =
		(8_000_000L + (userId * 997L) + examDate.toEpochDays()).toInt()

	fun cancelledNotificationId(userId: Long, date: LocalDate): Int =
		(8_300_000L + (userId * 997L) + date.toEpochDays()).toInt()

	fun irregularNotificationId(userId: Long, date: LocalDate): Int =
		(8_600_000L + (userId * 997L) + date.toEpochDays()).toInt()

	fun nextAlarmNotificationId(userId: Long): Int =
		(8_900_000L + (userId * 997L)).toInt()

	@SuppressLint("MissingPermission")
	fun scheduleExamReminder(
		userId: Long,
		triggerTime: Instant,
		examDate: LocalDate,
		dateLabel: String,
		itemCount: Int,
		lines: ArrayList<String>,
	) {
		ensureChannels()
		val alarmManager = context.getSystemService(ALARM_SERVICE) as AlarmManager
		val requestCode = examNotificationId(userId, examDate)
		val intent = Intent(context, EventNotificationReceiver::class.java).apply {
			putExtra(EventNotificationReceiver.EXTRA_LONG_USER_ID, userId)
			putExtra(EventNotificationReceiver.EXTRA_INT_NOTIFICATION_ID, requestCode)
			putExtra(EventNotificationReceiver.EXTRA_STRING_DATE_LABEL, dateLabel)
			putExtra(EventNotificationReceiver.EXTRA_INT_COUNT, itemCount)
			putStringArrayListExtra(EventNotificationReceiver.EXTRA_STRING_LIST_LINES, lines)
		}
		val pendingIntent = PendingIntent.getBroadcast(
			context,
			requestCode,
			intent,
			FLAG_IMMUTABLE or FLAG_UPDATE_CURRENT,
		)

		runCatching {
			alarmManager.setBest(triggerTime, pendingIntent)
			rememberId(KEY_ACTIVE_EXAM_IDS_PREFIX + userId, requestCode)
		}.onFailure {
			Log.e(LOG_TAG, "Failed to schedule exam reminder for userId=$userId date=$examDate", it)
		}
	}

	fun showExamReminderOnce(
		userId: Long,
		examDate: LocalDate,
		dateLabel: String,
		itemCount: Int,
		lines: List<String>,
		fingerprint: String,
	) {
		val key = "${KEY_SHOWN_PREFIX}exam_${userId}_${examDate}"
		if (prefs.getString(key, null) == fingerprint) return
		prefs.edit { putString(key, fingerprint) }
		val id = examNotificationId(userId, examDate)
		rememberId(KEY_ACTIVE_EXAM_IDS_PREFIX + userId, id)
		showExamReminderNow(id, dateLabel, itemCount, lines)
	}

	fun showExamReminderNow(
		notificationId: Int,
		dateLabel: String,
		itemCount: Int,
		lines: List<String>,
	) {
		val title = context.resources.getQuantityString(
			R.plurals.feature_notifications_exam_title,
			itemCount,
			itemCount,
			dateLabel,
		)
		postInboxNotification(
			channelId = CHANNEL_ID_EXAMS,
			notificationId = notificationId,
			title = title,
			lines = lines,
			category = NotificationCompat.CATEGORY_EVENT,
		)
	}

	fun showCancelledAlertOnce(
		userId: Long,
		date: LocalDate,
		dateLabel: String,
		lines: List<String>,
		fingerprint: String,
	) {
		val key = "${KEY_SHOWN_PREFIX}cancelled_${userId}_${date}"
		if (prefs.getString(key, null) == fingerprint) return
		prefs.edit { putString(key, fingerprint) }
		val id = cancelledNotificationId(userId, date)
		rememberId(KEY_ACTIVE_ALERT_IDS_PREFIX + userId, id)
		val title = context.resources.getQuantityString(
			R.plurals.feature_notifications_cancelled_title,
			lines.size,
			lines.size,
			dateLabel,
		)
		postInboxNotification(
			channelId = CHANNEL_ID_CANCELLED,
			notificationId = id,
			title = title,
			lines = lines,
			category = NotificationCompat.CATEGORY_STATUS,
		)
	}

	fun showIrregularAlertOnce(
		userId: Long,
		date: LocalDate,
		dateLabel: String,
		lines: List<String>,
		fingerprint: String,
	) {
		val key = "${KEY_SHOWN_PREFIX}irregular_${userId}_${date}"
		if (prefs.getString(key, null) == fingerprint) return
		prefs.edit { putString(key, fingerprint) }
		val id = irregularNotificationId(userId, date)
		rememberId(KEY_ACTIVE_ALERT_IDS_PREFIX + userId, id)
		val title = context.resources.getQuantityString(
			R.plurals.feature_notifications_irregular_title,
			lines.size,
			lines.size,
			dateLabel,
		)
		postInboxNotification(
			channelId = CHANNEL_ID_IRREGULAR,
			notificationId = id,
			title = title,
			lines = lines,
			category = NotificationCompat.CATEGORY_STATUS,
		)
	}

	fun showOrUpdateNextAlarmNotification(userId: Long, info: ScheduledAlarmInfo) {
		ensureChannels()
		if (!canPostNotifications()) return
		val id = nextAlarmNotificationId(userId)
		val title = context.getString(R.string.feature_notifications_next_alarm_title, info.dayLabel, "%02d:%02d".format(info.hour, info.minute))
		val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
		val contentIntent = launchIntent?.let {
			PendingIntent.getActivity(context, id, it, FLAG_IMMUTABLE or FLAG_UPDATE_CURRENT)
		}
		val builder = NotificationCompat.Builder(context, CHANNEL_ID_NEXT_ALARM)
			.setSmallIcon(R.drawable.feature_notifications_messages)
			.setContentTitle(title)
			.setContentText(info.lessonSummary)
			.setOngoing(true)
			.setOnlyAlertOnce(true)
			.setPriority(NotificationCompat.PRIORITY_LOW)
			.setCategory(NotificationCompat.CATEGORY_ALARM)

		if (contentIntent != null) {
			builder.setContentIntent(contentIntent)
		}

		NotificationManagerCompat.from(context).notify(id, builder.build())
	}

	fun cancelNextAlarmNotification(userId: Long) {
		NotificationManagerCompat.from(context).cancel(nextAlarmNotificationId(userId))
	}

	fun cancelExamReminders(userId: Long) {
		val alarmManager = context.getSystemService(ALARM_SERVICE) as AlarmManager
		val key = KEY_ACTIVE_EXAM_IDS_PREFIX + userId
		val ids = prefs.getStringSet(key, emptySet()).orEmpty()
		val notificationManager = NotificationManagerCompat.from(context)

		ids.forEach { rawId ->
			val requestCode = rawId.toIntOrNull() ?: return@forEach
			val existing = PendingIntent.getBroadcast(
				context,
				requestCode,
				Intent(context, EventNotificationReceiver::class.java),
				FLAG_IMMUTABLE or FLAG_NO_CREATE,
			)
			if (existing != null) {
				alarmManager.cancel(existing)
				existing.cancel()
			}
			notificationManager.cancel(requestCode)
		}
		prefs.edit { remove(key) }
	}

	fun cancelAlertNotifications(userId: Long) {
		val key = KEY_ACTIVE_ALERT_IDS_PREFIX + userId
		val ids = prefs.getStringSet(key, emptySet()).orEmpty()
		val notificationManager = NotificationManagerCompat.from(context)
		ids.forEach { rawId ->
			rawId.toIntOrNull()?.let { notificationManager.cancel(it) }
		}
		prefs.edit { remove(key) }
	}

	fun cancelAllForUser(userId: Long) {
		cancelExamReminders(userId)
		cancelAlertNotifications(userId)
	}

	private fun postInboxNotification(
		channelId: String,
		notificationId: Int,
		title: String,
		lines: List<String>,
		category: String,
	) {
		ensureChannels()
		if (!canPostNotifications()) return
		val summary = lines.firstOrNull().orEmpty()
		val launchIntent = context.packageManager.getLaunchIntentForPackage(context.packageName)
		val contentIntent = launchIntent?.let {
			PendingIntent.getActivity(context, notificationId, it, FLAG_IMMUTABLE or FLAG_UPDATE_CURRENT)
		}

		val inbox = NotificationCompat.InboxStyle().setBigContentTitle(title)
		lines.take(6).forEach { inbox.addLine(it) }
		if (lines.size > 6) {
			inbox.setSummaryText("+${lines.size - 6}")
		}

		val builder = NotificationCompat.Builder(context, channelId)
			.setSmallIcon(R.drawable.feature_notifications_messages)
			.setContentTitle(title)
			.setContentText(summary)
			.setStyle(inbox)
			.setPriority(NotificationCompat.PRIORITY_DEFAULT)
			.setCategory(category)
			.setAutoCancel(true)

		if (contentIntent != null) {
			builder.setContentIntent(contentIntent)
		}

		NotificationManagerCompat.from(context).notify(notificationId, builder.build())
	}

	private fun canPostNotifications(): Boolean {
		return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
			ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
		} else {
			true
		}
	}

	private fun rememberId(key: String, id: Int) {
		val updated = prefs.getStringSet(key, emptySet()).orEmpty().toMutableSet()
		updated.add(id.toString())
		prefs.edit { putStringSet(key, updated) }
	}
}
