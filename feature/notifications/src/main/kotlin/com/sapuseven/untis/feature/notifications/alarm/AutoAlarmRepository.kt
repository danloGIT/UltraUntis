package com.sapuseven.untis.feature.notifications.alarm

import android.content.Context
import android.content.Intent
import android.provider.AlarmClock
import android.util.Log
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.edit
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.sapuseven.untis.core.domain.service.ScheduledAlarmInfo
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AutoAlarmRepository @Inject constructor(
	@param:ApplicationContext private val context: Context,
) {
	companion object {
		private const val LOG_TAG = "AutoAlarmRepository"
		private const val PREFS_NAME = "auto_alarm_sync_state"
		private const val KEY_DAY_PREFIX = "alarm_"
		private const val UNIQUE_WORK_NAME = "AutoAlarmPeriodicSync"
		private const val LEGACY_NOTIFICATION_ID_OFFSET = 8801
		private const val DISPATCH_DELAY_MS = 300L
	}

	private val prefs by lazy {
		context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
	}

	private fun dayKey(userId: Long, calendarDayOfWeek: Int): String =
		"$KEY_DAY_PREFIX${userId}_$calendarDayOfWeek"

	suspend fun syncSystemClockAlarms(
		userId: Long,
		alarms: List<ScheduledAlarmInfo>,
		force: Boolean = false,
	): Int {
		val activeKeys = alarms.mapTo(HashSet()) { dayKey(userId, it.calendarDayOfWeek) }
		val userPrefix = "$KEY_DAY_PREFIX${userId}_"
		val staleKeys = prefs.all.keys.filter { it.startsWith(userPrefix) && it !in activeKeys }
		if (staleKeys.isNotEmpty()) {
			prefs.edit {
				staleKeys.forEach { remove(it) }
			}
		}

		var syncedCount = 0
		var dispatchedAny = false

		for (info in alarms) {
			val key = dayKey(userId, info.calendarDayOfWeek)
			val fingerprint = "${info.hour}:${info.minute}"
			val previous = prefs.getString(key, null)
			if (!force && previous == fingerprint) continue

			if (dispatchedAny) {
				delay(DISPATCH_DELAY_MS)
			}

			val clockIntent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
				putExtra(AlarmClock.EXTRA_HOUR, info.hour)
				putExtra(AlarmClock.EXTRA_MINUTES, info.minute)
				putExtra(AlarmClock.EXTRA_DAYS, arrayListOf(info.calendarDayOfWeek))
				putExtra(AlarmClock.EXTRA_MESSAGE, "UltraUntis · ${info.dayLabel}")
				putExtra(AlarmClock.EXTRA_SKIP_UI, true)
				flags = Intent.FLAG_ACTIVITY_NEW_TASK
			}

			try {
				context.startActivity(clockIntent)
				prefs.edit { putString(key, fingerprint) }
				syncedCount++
				dispatchedAny = true
				Log.d(
					LOG_TAG,
					"Synced system Clock alarm for user#$userId (${info.dayLabel} at ${"%02d:%02d".format(info.hour, info.minute)})",
				)
			} catch (e: CancellationException) {
				throw e
			} catch (t: Throwable) {
				// Leave key unsaved so the next foreground sync retries cleanly.
				Log.w(LOG_TAG, "Unable to sync Clock alarm for ${info.dayLabel} (user#$userId)", t)
			}
		}

		return syncedCount
	}

	fun clearSyncedState(userId: Long) {
		val userPrefix = "$KEY_DAY_PREFIX${userId}_"
		val keysToRemove = prefs.all.keys.filter { it.startsWith(userPrefix) }
		if (keysToRemove.isNotEmpty()) {
			prefs.edit {
				keysToRemove.forEach { remove(it) }
			}
		}
		val legacyNotificationId = (userId.hashCode() * 31) + LEGACY_NOTIFICATION_ID_OFFSET
		NotificationManagerCompat.from(context).cancel(legacyNotificationId)
	}

	fun schedulePeriodicSync(intervalHours: Int) {
		val clampedHours = intervalHours.coerceIn(1, 12).toLong()
		val request = PeriodicWorkRequestBuilder<AutoAlarmSyncWorker>(clampedHours, TimeUnit.HOURS)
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
}
