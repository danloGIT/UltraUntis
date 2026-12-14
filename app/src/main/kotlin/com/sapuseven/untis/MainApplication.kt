package com.sapuseven.untis

import android.app.Application
import android.content.pm.ApplicationInfo
import android.os.StrictMode
import android.os.StrictMode.ThreadPolicy.Builder
import android.util.Log
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.sapuseven.untis.core.datastore.GlobalSettingsDataSource
import com.sapuseven.untis.core.domain.service.AutoAlarmService
import com.sapuseven.untis.worker.DailyWorker
import com.sapuseven.untis.worker.DailyWorker.Companion.TAG_DAILY_WORK
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class MainApplication : Application(), Configuration.Provider {
	@Inject
	lateinit var globalSettings: GlobalSettingsDataSource;

	@Inject
	lateinit var workerFactory: HiltWorkerFactory;

	@Inject
	lateinit var autoAlarmService: AutoAlarmService

	@OptIn(DelicateCoroutinesApi::class)
	override fun onCreate() {
		super.onCreate()

		GlobalScope.launch(Dispatchers.IO) {
			// Defer background worker rescheduling slightly so cold startup prioritizes rendering the timetable.
			delay(4_000L)
			WorkManager.getInstance(applicationContext).apply {
				cancelAllWorkByTag(TAG_DAILY_WORK)
				enqueue(OneTimeWorkRequestBuilder<DailyWorker>().build())
			}
			autoAlarmService.ensurePeriodicSyncScheduled()
		}
	}

	override val workManagerConfiguration: Configuration
		get() = Configuration.Builder()
			.setMinimumLoggingLevel(Log.VERBOSE)
			.setWorkerFactory(workerFactory)
			.build()

	/**
	 * Return true if the application is debuggable.
	 */
	private fun isDebuggable(): Boolean {
		return 0 != applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE
	}

	/**
	 * Set a thread policy that detects all potential problems on the main thread, such as network
	 * and disk access.
	 *
	 * If a problem is found, the offending call will be logged and the application will be killed.
	 */
	private fun setStrictModePolicy() {
		if (isDebuggable()) {
			StrictMode.setThreadPolicy(
				Builder().detectAll().penaltyLog().build(),
			)
		}
	}
}
