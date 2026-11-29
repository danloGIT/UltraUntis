package com.sapuseven.untis.feature.notifications.alarm

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.PendingIntent.FLAG_IMMUTABLE
import android.app.PendingIntent.FLAG_UPDATE_CURRENT
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.provider.AlarmClock
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import com.sapuseven.untis.core.domain.service.ScheduledAlarmInfo
import com.sapuseven.untis.feature.notifications.R
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AutoAlarmRepository @Inject constructor(
	@param:ApplicationContext private val context: Context,
	private val zone: TimeZone = TimeZone.currentSystemDefault(),
) {
	companion object {
		private const val LOG_TAG = "AutoAlarmRepository"
		const val CHANNEL_ID_WAKEUP_ALARM = "alarms.wakeup"
		private const val REQUEST_CODE_OFFSET = 7701
		private const val NOTIFICATION_ID_OFFSET = 8801
	}

	fun notificationIdForUser(userId: Long): Int =
		(userId.hashCode() * 31) + NOTIFICATION_ID_OFFSET

	private fun requestCodeForUser(userId: Long): Int =
		(userId.hashCode() * 31) + REQUEST_CODE_OFFSET

	fun ensureAlarmChannel() {
		if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
		val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
		val alarmAudio = AudioAttributes.Builder()
			.setUsage(AudioAttributes.USAGE_ALARM)
			.setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
			.build()

		val channel = NotificationChannel(
			CHANNEL_ID_WAKEUP_ALARM,
			context.getString(R.string.feature_notifications_channel_wakeup_alarm),
			NotificationManager.IMPORTANCE_HIGH,
		).apply {
			description = context.getString(R.string.feature_notifications_channel_wakeup_alarm_desc)
			setSound(RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM), alarmAudio)
			enableVibration(true)
			setBypassDnd(true)
		}
		nm.createNotificationChannel(channel)
	}

	fun scheduleAlarm(
		userId: Long,
		triggerEpochMillis: Long,
		subject: String,
		room: String,
		lessonStartText: String,
	) {
		ensureAlarmChannel()
		val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
		val requestCode = requestCodeForUser(userId)

		val triggerIntent = Intent(context, AutoAlarmReceiver::class.java).apply {
			action = AutoAlarmReceiver.ACTION_TRIGGER
			putExtra(AutoAlarmReceiver.EXTRA_LONG_USER_ID, userId)
			putExtra(AutoAlarmReceiver.EXTRA_STRING_SUBJECT, subject)
			putExtra(AutoAlarmReceiver.EXTRA_STRING_ROOM, room)
			putExtra(AutoAlarmReceiver.EXTRA_STRING_LESSON_START, lessonStartText)
		}

		val triggerPendingIntent = PendingIntent.getBroadcast(
			context,
			requestCode,
			triggerIntent,
			FLAG_IMMUTABLE or FLAG_UPDATE_CURRENT,
		)

		val showActivityIntent = Intent(context, AutoAlarmActivity::class.java).apply {
			putExtra(AutoAlarmReceiver.EXTRA_LONG_USER_ID, userId)
			putExtra(AutoAlarmReceiver.EXTRA_STRING_SUBJECT, subject)
			putExtra(AutoAlarmReceiver.EXTRA_STRING_ROOM, room)
			putExtra(AutoAlarmReceiver.EXTRA_STRING_LESSON_START, lessonStartText)
			flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
		}
		val showPendingIntent = PendingIntent.getActivity(
			context,
			requestCode,
			showActivityIntent,
			FLAG_IMMUTABLE or FLAG_UPDATE_CURRENT,
		)

		try {
			val clockInfo = AlarmManager.AlarmClockInfo(triggerEpochMillis, showPendingIntent)
			alarmManager.setAlarmClock(clockInfo, triggerPendingIntent)
			Log.d(LOG_TAG, "Scheduled alarm clock for user#$userId at ${Instant.fromEpochMilliseconds(triggerEpochMillis)} ($subject @ $lessonStartText)")
		} catch (se: SecurityException) {
			Log.w(LOG_TAG, "Exact alarm permission missing, using inexact fallback for user#$userId", se)
			alarmManager.setWindow(
				AlarmManager.RTC_WAKEUP,
				triggerEpochMillis,
				300_000L,
				triggerPendingIntent,
			)
		}
	}

	fun cancelAlarm(userId: Long) {
		val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
		val intent = Intent(context, AutoAlarmReceiver::class.java).apply {
			action = AutoAlarmReceiver.ACTION_TRIGGER
		}
		val existing = PendingIntent.getBroadcast(
			context,
			requestCodeForUser(userId),
			intent,
			FLAG_IMMUTABLE or PendingIntent.FLAG_NO_CREATE,
		)
		if (existing != null) {
			alarmManager.cancel(existing)
			existing.cancel()
		}
		NotificationManagerCompat.from(context).cancel(notificationIdForUser(userId))
	}

	fun openSystemClockWithAlarm(info: ScheduledAlarmInfo): Boolean {
		val clockIntent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
			putExtra(AlarmClock.EXTRA_HOUR, info.hour)
			putExtra(AlarmClock.EXTRA_MINUTES, info.minute)
			putExtra(AlarmClock.EXTRA_MESSAGE, "UltraUntis · ${info.lessonSummary}")
			putExtra(AlarmClock.EXTRA_SKIP_UI, false)
			flags = Intent.FLAG_ACTIVITY_NEW_TASK
		}
		return runCatching {
			context.startActivity(clockIntent)
			true
		}.getOrElse {
			Log.w(LOG_TAG, "Failed to open system Clock app", it)
			false
		}
	}
}
