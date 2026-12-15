package com.sapuseven.untis.feature.notifications.alarm

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.sapuseven.untis.core.domain.repository.UserRepository
import com.sapuseven.untis.core.domain.service.AutoAlarmService
import com.sapuseven.untis.core.domain.util.runSuspendCatching
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first

@HiltWorker
class AutoAlarmSyncWorker @AssistedInject constructor(
	@Assisted context: Context,
	@Assisted params: WorkerParameters,
	private val userRepository: UserRepository,
	private val autoAlarmService: AutoAlarmService,
) : CoroutineWorker(context, params) {

	override suspend fun doWork(): Result {
		val users = runSuspendCatching { userRepository.observeAllUsers().first() }.getOrDefault(emptyList())
		users.forEach { user ->
			runSuspendCatching {
				autoAlarmService.syncAlarmForUser(user)
			}
		}
		return Result.success()
	}
}
