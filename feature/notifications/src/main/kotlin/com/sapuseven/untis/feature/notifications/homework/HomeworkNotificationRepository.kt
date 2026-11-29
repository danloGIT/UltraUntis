package com.sapuseven.untis.feature.notifications.homework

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
import com.sapuseven.untis.feature.notifications.R
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HomeworkNotificationRepository @Inject constructor(
	@param:ApplicationContext private val context: Context,
) {
	companion object {
		private const val LOG_TAG = "HomeworkNotifRepo"
		private const val PREFS_NAME = "ultrauntis_hw_notifications"
		private const val KEY_ACTIVE_IDS_PREFIX = "hw_active_ids_"
		private const val KEY_SHOWN_PREFIX = "hw_shown_"
		const val CHANNEL_ID_HOMEWORK = "notifications.homework"
	}

	private val prefs by lazy { context.getSharedPreferences(PREFS_NAME, MODE_PRIVATE) }

	fun ensureChannel() {
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
			val manager = context.getSystemService(NOTIFICATION_SERVICE) as NotificationManager
			val channel = NotificationChannel(
				CHANNEL_ID_HOMEWORK,
				context.getString(R.string.feature_notifications_channel_homework),
				NotificationManager.IMPORTANCE_DEFAULT,
			).apply {
				description = context.getString(R.string.feature_notifications_channel_homework_desc)
			}
			manager.createNotificationChannel(channel)
		}
	}

	fun notificationId(userId: Long, dueDate: LocalDate): Int =
		(7_000_000L + (userId * 997L) + dueDate.toEpochDays()).toInt()

	@SuppressLint("MissingPermission")
	fun scheduleReminder(
		userId: Long,
		triggerTime: Instant,
		dueDate: LocalDate,
		dueDateLabel: String,
		itemCount: Int,
		lines: ArrayList<String>,
	) {
		ensureChannel()
		val alarmManager = context.getSystemService(ALARM_SERVICE) as AlarmManager
		val requestCode = notificationId(userId, dueDate)
		val intent = buildIntent(
			userId = userId,
			requestCode = requestCode,
			dueDateLabel = dueDateLabel,
			itemCount = itemCount,
			lines = lines,
		)
		val pendingIntent = PendingIntent.getBroadcast(
			context,
			requestCode,
			intent,
			FLAG_IMMUTABLE or FLAG_UPDATE_CURRENT,
		)

		runCatching {
			alarmManager.setBest(triggerTime, pendingIntent)
			rememberRequestCode(userId, requestCode)
		}.onFailure {
			Log.e(LOG_TAG, "Failed to schedule homework notification for userId=$userId due=$dueDate", it)
		}
	}

	fun cancelReminders(userId: Long) {
		val alarmManager = context.getSystemService(ALARM_SERVICE) as AlarmManager
		val key = KEY_ACTIVE_IDS_PREFIX + userId
		val ids = prefs.getStringSet(key, emptySet()).orEmpty()
		val notificationManager = NotificationManagerCompat.from(context)

		ids.forEach { rawId ->
			val requestCode = rawId.toIntOrNull() ?: return@forEach
			val existing = PendingIntent.getBroadcast(
				context,
				requestCode,
				Intent(context, HomeworkNotificationReceiver::class.java),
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

	fun showReminderOnce(
		userId: Long,
		dueDate: LocalDate,
		dueDateLabel: String,
		itemCount: Int,
		lines: List<String>,
		fingerprint: String,
	) {
		val shownKey = "${KEY_SHOWN_PREFIX}${userId}_${dueDate}"
		if (prefs.getString(shownKey, null) == fingerprint) return
		prefs.edit { putString(shownKey, fingerprint) }
		showReminderNow(
			notificationId = notificationId(userId, dueDate),
			dueDateLabel = dueDateLabel,
			itemCount = itemCount,
			lines = lines,
		)
	}

	fun showReminderNow(
		notificationId: Int,
		dueDateLabel: String,
		itemCount: Int,
		lines: List<String>,
	) {
		ensureChannel()
		if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
			ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
		) {
			return
		}

		val title = context.resources.getQuantityString(
			R.plurals.feature_notifications_homework_title,
			itemCount,
			itemCount,
			dueDateLabel,
		)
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

		val builder = NotificationCompat.Builder(context, CHANNEL_ID_HOMEWORK)
			.setSmallIcon(R.drawable.feature_notifications_messages)
			.setContentTitle(title)
			.setContentText(summary)
			.setStyle(inbox)
			.setPriority(NotificationCompat.PRIORITY_DEFAULT)
			.setCategory(NotificationCompat.CATEGORY_REMINDER)
			.setAutoCancel(true)

		if (contentIntent != null) {
			builder.setContentIntent(contentIntent)
		}

		NotificationManagerCompat.from(context).notify(notificationId, builder.build())
	}

	private fun buildIntent(
		userId: Long,
		requestCode: Int,
		dueDateLabel: String,
		itemCount: Int,
		lines: ArrayList<String>,
	): Intent = Intent(context, HomeworkNotificationReceiver::class.java).apply {
		putExtra(HomeworkNotificationReceiver.EXTRA_LONG_USER_ID, userId)
		putExtra(HomeworkNotificationReceiver.EXTRA_INT_NOTIFICATION_ID, requestCode)
		putExtra(HomeworkNotificationReceiver.EXTRA_STRING_DUE_LABEL, dueDateLabel)
		putExtra(HomeworkNotificationReceiver.EXTRA_INT_COUNT, itemCount)
		putStringArrayListExtra(HomeworkNotificationReceiver.EXTRA_STRING_LIST_LINES, lines)
	}

	private fun rememberRequestCode(userId: Long, requestCode: Int) {
		val key = KEY_ACTIVE_IDS_PREFIX + userId
		val updated = prefs.getStringSet(key, emptySet()).orEmpty().toMutableSet()
		updated.add(requestCode.toString())
		prefs.edit { putStringSet(key, updated) }
	}
}
