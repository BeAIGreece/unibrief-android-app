package eu.unibrief.app

import android.app.Application
import eu.unibrief.app.work.FeedRefreshScheduler
import eu.unibrief.app.work.NewArticleNotifier

class UniBriefApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        NewArticleNotifier.ensureChannel(this)
        FeedRefreshScheduler.schedulePeriodicRefresh(this)
    }
}
