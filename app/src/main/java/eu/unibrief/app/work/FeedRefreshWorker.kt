package eu.unibrief.app.work

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import eu.unibrief.app.data.preferences.AppPreferences
import eu.unibrief.app.data.repository.UniBriefRepository
import eu.unibrief.app.widget.UniBriefWidgetProvider

class FeedRefreshWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        val prefs = AppPreferences(context)
        if (!prefs.backgroundRefreshEnabled()) {
            return Result.success()
        }
        return try {
            val repository = UniBriefRepository(context)
            val results = repository.refreshFollowedFeeds()
            val newArticles = results.sumOf { it.newArticleCount }
            if (newArticles > 0) {
                UniBriefWidgetProvider.refreshAll(context)
                if (prefs.notificationsEnabled()) {
                    NewArticleNotifier.showNewArticlesNotification(
                        context = context,
                        newArticleCount = newArticles,
                        firstFeedName = results.firstOrNull { it.newArticleCount > 0 }?.feed?.displayName(prefs.isEnglishPreferred())
                    )
                }
            }
            if (results.any { !it.success }) Result.retry() else Result.success()
        } catch (e: Exception) {
            Result.retry()
        }
    }
}
