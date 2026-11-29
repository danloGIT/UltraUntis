package com.sapuseven.untis.feature.notifications.homework

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class HomeworkNotificationReceiver : BroadcastReceiver() {
	@Inject
	lateinit var homeworkNotificationRepository: HomeworkNotificationRepository

	override fun onReceive(context: Context, intent: Intent) {
		val notificationId = intent.getIntExtra(EXTRA_INT_NOTIFICATION_ID, -1)
		val dueLabel = intent.getStringExtra(EXTRA_STRING_DUE_LABEL).orEmpty()
		val count = intent.getIntExtra(EXTRA_INT_COUNT, 0)
		val lines = intent.getStringArrayListExtra(EXTRA_STRING_LIST_LINES).orEmpty()

		if (notificationId != -1 && count > 0) {
			homeworkNotificationRepository.showReminderNow(
				notificationId = notificationId,
				dueDateLabel = dueLabel,
				itemCount = count,
				lines = lines,
			)
		}
	}

	companion object {
		const val EXTRA_LONG_USER_ID = "org.kardani.ultrauntis.hw.userId"
		const val EXTRA_INT_NOTIFICATION_ID = "org.kardani.ultrauntis.hw.notificationId"
		const val EXTRA_STRING_DUE_LABEL = "org.kardani.ultrauntis.hw.dueLabel"
		const val EXTRA_INT_COUNT = "org.kardani.ultrauntis.hw.count"
		const val EXTRA_STRING_LIST_LINES = "org.kardani.ultrauntis.hw.lines"
	}
}
