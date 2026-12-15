package com.sapuseven.untis.feature.notifications.infocenter

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.sapuseven.untis.core.domain.service.InfoCenterNotificationService
import com.sapuseven.untis.core.domain.util.runSuspendCatching
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject

@HiltWorker
class InfoCenterSyncWorker @AssistedInject constructor(
	@Assisted context: Context,
	@Assisted params: WorkerParameters,
	private val infoCenterNotificationService: InfoCenterNotificationService,
) : CoroutineWorker(context, params) {

	override suspend fun doWork(): Result {
		runSuspendCatching {
			infoCenterNotificationService.syncAllUsers()
		}
		return Result.success()
	}
}
