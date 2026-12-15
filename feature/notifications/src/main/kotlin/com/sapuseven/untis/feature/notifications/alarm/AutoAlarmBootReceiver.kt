package com.sapuseven.untis.feature.notifications.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.sapuseven.untis.core.domain.repository.UserRepository
import com.sapuseven.untis.core.domain.service.AutoAlarmService
import com.sapuseven.untis.core.domain.service.EventNotificationService
import com.sapuseven.untis.core.domain.service.HomeworkNotificationService
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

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
				autoAlarmService.ensurePeriodicSyncScheduled()
				userRepository.observeAllUsers().first().forEach { user ->
					autoAlarmService.syncAlarmForUser(user)
				}
				homeworkNotificationService.syncAllUsers()
				eventNotificationService.syncAllUsers()
			} catch (t: Throwable) {
				Log.e("AutoAlarmBootReceiver", "Failed to reschedule notifications after $action", t)
			} finally {
				pendingResult.finish()
			}
		}
	}
}
