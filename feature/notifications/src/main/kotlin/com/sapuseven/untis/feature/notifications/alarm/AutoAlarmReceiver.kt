package com.sapuseven.untis.feature.notifications.alarm

import android.Manifest
import android.app.PendingIntent
import android.app.PendingIntent.FLAG_IMMUTABLE
import android.app.PendingIntent.FLAG_UPDATE_CURRENT
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.util.Log
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.sapuseven.untis.core.domain.repository.UserRepository
import com.sapuseven.untis.core.domain.service.AutoAlarmService
import com.sapuseven.untis.core.domain.service.EventNotificationService
import com.sapuseven.untis.core.domain.service.HomeworkNotificationService
import com.sapuseven.untis.feature.notifications.R
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class AutoAlarmReceiver : BroadcastReceiver() {
	@Inject
	lateinit var userRepository: UserRepository

	@Inject
	lateinit var autoAlarmService: AutoAlarmService

	@Inject
	lateinit var autoAlarmRepository: AutoAlarmRepository

	companion object {
		private const val LOG_TAG = "AutoAlarmReceiver"

		const val ACTION_TRIGGER = "org.kardani.ultrauntis.alarm.TRIGGER"
		const val ACTION_DISMISS = "org.kardani.ultrauntis.alarm.DISMISS"
		const val ACTION_SNOOZE = "org.kardani.ultrauntis.alarm.SNOOZE"

		const val EXTRA_LONG_USER_ID = "org.kardani.ultrauntis.alarm.userId"
		const val EXTRA_STRING_SUBJECT = "org.kardani.ultrauntis.alarm.subject"
		const val EXTRA_STRING_ROOM = "org.kardani.ultrauntis.alarm.room"
		const val EXTRA_STRING_LESSON_START = "org.kardani.ultrauntis.alarm.lessonStart"
	}

	override fun onReceive(context: Context, intent: Intent) {
		val pendingResult = goAsync()
		val userId = intent.getLongExtra(EXTRA_LONG_USER_ID, -1L)
		val subject = intent.getStringExtra(EXTRA_STRING_SUBJECT).orEmpty().ifBlank { "First lesson" }
		val room = intent.getStringExtra(EXTRA_STRING_ROOM).orEmpty()
		val lessonStart = intent.getStringExtra(EXTRA_STRING_LESSON_START).orEmpty()

		CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
			try {
				when (intent.action) {
					ACTION_TRIGGER -> handleTrigger(context, userId, subject, room, lessonStart)
					ACTION_DISMISS -> {
						if (userId > 0L) {
							NotificationManagerCompat.from(context).cancel(autoAlarmRepository.notificationIdForUser(userId))
							userRepository.getUserById(userId)?.let { autoAlarmService.syncAlarmForUser(it) }
						}
					}

					ACTION_SNOOZE -> {
						if (userId > 0L) {
							NotificationManagerCompat.from(context).cancel(autoAlarmRepository.notificationIdForUser(userId))
							val snoozeMillis = System.currentTimeMillis() + 10 * 60 * 1000L
							autoAlarmRepository.scheduleAlarm(
								userId = userId,
								triggerEpochMillis = snoozeMillis,
								subject = subject,
								room = room,
								lessonStartText = lessonStart,
							)
						}
					}
				}
			} catch (t: Throwable) {
				Log.e(LOG_TAG, "Error handling alarm action ${intent.action}", t)
			} finally {
				pendingResult.finish()
			}
		}
	}

	private suspend fun handleTrigger(
		context: Context,
		userId: Long,
		subject: String,
		room: String,
		lessonStart: String,
	) {
		autoAlarmRepository.ensureAlarmChannel()
		val notificationId = autoAlarmRepository.notificationIdForUser(userId)

		val activityIntent = Intent(context, AutoAlarmActivity::class.java).apply {
			putExtra(EXTRA_LONG_USER_ID, userId)
			putExtra(EXTRA_STRING_SUBJECT, subject)
			putExtra(EXTRA_STRING_ROOM, room)
			putExtra(EXTRA_STRING_LESSON_START, lessonStart)
			flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
		}
		val fullScreenIntent = PendingIntent.getActivity(
			context,
			notificationId,
			activityIntent,
			FLAG_IMMUTABLE or FLAG_UPDATE_CURRENT,
		)

		val dismissIntent = PendingIntent.getBroadcast(
			context,
			notificationId + 1,
			Intent(context, AutoAlarmReceiver::class.java).apply {
				action = ACTION_DISMISS
				putExtra(EXTRA_LONG_USER_ID, userId)
			},
			FLAG_IMMUTABLE or FLAG_UPDATE_CURRENT,
		)

		val snoozeIntent = PendingIntent.getBroadcast(
			context,
			notificationId + 2,
			Intent(context, AutoAlarmReceiver::class.java).apply {
				action = ACTION_SNOOZE
				putExtra(EXTRA_LONG_USER_ID, userId)
				putExtra(EXTRA_STRING_SUBJECT, subject)
				putExtra(EXTRA_STRING_ROOM, room)
				putExtra(EXTRA_STRING_LESSON_START, lessonStart)
			},
			FLAG_IMMUTABLE or FLAG_UPDATE_CURRENT,
		)

		val body = if (room.isNotBlank()) {
			context.getString(R.string.feature_notifications_alarm_lesson_info_room, subject, room, lessonStart)
		} else {
			context.getString(R.string.feature_notifications_alarm_lesson_info, subject, lessonStart)
		}

		val notification = NotificationCompat.Builder(context, AutoAlarmRepository.CHANNEL_ID_WAKEUP_ALARM)
			.setSmallIcon(R.drawable.feature_notifications_clock)
			.setContentTitle(context.getString(R.string.feature_notifications_alarm_title))
			.setContentText(body)
			.setCategory(NotificationCompat.CATEGORY_ALARM)
			.setPriority(NotificationCompat.PRIORITY_MAX)
			.setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
			.setOngoing(true)
			.setAutoCancel(false)
			.setFullScreenIntent(fullScreenIntent, true)
			.setContentIntent(fullScreenIntent)
			.addAction(0, context.getString(R.string.feature_notifications_alarm_snooze), snoozeIntent)
			.addAction(0, context.getString(R.string.feature_notifications_alarm_dismiss), dismissIntent)
			.build()

		if (ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
			NotificationManagerCompat.from(context).notify(notificationId, notification)
		}

		// Launch alarm ring UI when allowed by OS/foreground state
		runCatching { context.startActivity(activityIntent) }

		// Pre-schedule tomorrow's wake-up alarm right away as well
		if (userId > 0L) {
			userRepository.getUserById(userId)?.let { autoAlarmService.syncAlarmForUser(it) }
		}
	}
}

@AndroidEntryPoint
class AutoAlarmBootReceiver : BroadcastReceiver() {
	@Inject
	lateinit var userRepository: UserRepository

	@Inject
	lateinit var autoAlarmService: AutoAlarmService

	@Inject
	lateinit var homeworkNotificationService: HomeworkNotificationService

	@Inject
	lateinit var eventNotificationService: EventNotificationService

	override fun onReceive(context: Context, intent: Intent) {
		val action = intent.action ?: return
		if (
			action != Intent.ACTION_BOOT_COMPLETED &&
			action != Intent.ACTION_TIME_CHANGED &&
			action != Intent.ACTION_TIMEZONE_CHANGED
		) return

		val pendingResult = goAsync()
		CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
			try {
				userRepository.observeAllUsers().first().forEach { user ->
					autoAlarmService.syncAlarmForUser(user)
				}
				homeworkNotificationService.syncAllUsers()
				eventNotificationService.syncAllUsers()
			} catch (t: Throwable) {
				Log.e("AutoAlarmBootReceiver", "Failed to reschedule alarms after $action", t)
			} finally {
				pendingResult.finish()
			}
		}
	}
}
