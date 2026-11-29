package com.sapuseven.untis.feature.notifications.events

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class EventNotificationReceiver : BroadcastReceiver() {
	companion object {
		const val EXTRA_LONG_USER_ID = "extra_long_user_id"
		const val EXTRA_INT_NOTIFICATION_ID = "extra_int_notification_id"
		const val EXTRA_STRING_DATE_LABEL = "extra_string_date_label"
		const val EXTRA_INT_COUNT = "extra_int_count"
		const val EXTRA_STRING_LIST_LINES = "extra_string_list_lines"
	}

	@Inject
	lateinit var eventNotificationRepository: EventNotificationRepository

	override fun onReceive(context: Context, intent: Intent) {
		val notificationId = intent.getIntExtra(EXTRA_INT_NOTIFICATION_ID, -1)
		if (notificationId == -1) return
		val dateLabel = intent.getStringExtra(EXTRA_STRING_DATE_LABEL).orEmpty()
		val count = intent.getIntExtra(EXTRA_INT_COUNT, 1).coerceAtLeast(1)
		val lines = intent.getStringArrayListExtra(EXTRA_STRING_LIST_LINES).orEmpty()

		eventNotificationRepository.showExamReminderNow(
			notificationId = notificationId,
			dateLabel = dateLabel,
			itemCount = count,
			lines = lines,
		)
	}
}
