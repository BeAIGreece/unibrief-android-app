package eu.unibrief.app.work

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import eu.unibrief.app.data.preferences.AppPreferences
import java.util.concurrent.TimeUnit

object FeedRefreshScheduler {

    private const val UNIQUE_WORK_NAME = "unibrief-periodic-refresh"
    private const val INTERVAL_HOURS = 6L

    fun schedulePeriodicRefresh(context: Context) {
        val prefs = AppPreferences(context.applicationContext)
        val workManager = WorkManager.getInstance(context.applicationContext)
        if (!prefs.backgroundRefreshEnabled()) {
            workManager.cancelUniqueWork(UNIQUE_WORK_NAME)
            return
        }
        val request = PeriodicWorkRequestBuilder<FeedRefreshWorker>(INTERVAL_HOURS, TimeUnit.HOURS)
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(NetworkType.CONNECTED)
                    .setRequiresBatteryNotLow(true)
                    .build()
            )
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.MINUTES)
            .addTag("unibrief-refresh")
            .build()
        workManager.enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun cancelPeriodicRefresh(context: Context) {
        WorkManager.getInstance(context.applicationContext).cancelUniqueWork(UNIQUE_WORK_NAME)
    }
}
