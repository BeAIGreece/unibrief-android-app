package eu.unibrief.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import eu.unibrief.app.data.export.DataExport
import eu.unibrief.app.data.local.FollowedFeedEntity
import eu.unibrief.app.data.preferences.AppLanguage
import eu.unibrief.app.data.preferences.AppPreferences
import eu.unibrief.app.data.repository.UniBriefRepository
import eu.unibrief.app.widget.UniBriefWidgetProvider
import eu.unibrief.app.work.FeedRefreshScheduler
import eu.unibrief.app.work.NewArticleNotifier
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application
    private val prefs = AppPreferences(application)
    private val repository = UniBriefRepository(application)

    val language: Flow<AppLanguage> = prefs.languageFlow()
    val notificationsEnabled: Flow<Boolean> = prefs.notificationsFlow()
    val backgroundRefreshEnabled: Flow<Boolean> = prefs.backgroundRefreshFlow()
    val readerFontSize: Flow<Int> = prefs.readerFontSizeFlow()

    val followedFeeds: StateFlow<List<FollowedFeedEntity>> = repository.getFollowedFeeds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setLanguage(language: AppLanguage) {
        prefs.language = language
        UniBriefWidgetProvider.refreshAll(app)
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        prefs.notificationsEnabledSetting = enabled
        if (enabled) {
            NewArticleNotifier.ensureChannel(app)
        }
    }

    fun setBackgroundRefreshEnabled(enabled: Boolean) {
        prefs.backgroundRefreshEnabledSetting = enabled
        // Scheduler cancels the unique work when disabled, (re-)enqueues when enabled.
        FeedRefreshScheduler.schedulePeriodicRefresh(app)
    }

    fun setReaderFontSize(size: Int) {
        prefs.readerFontSizeSetting = size
    }

    fun unfollowFeed(rssUrl: String) {
        viewModelScope.launch {
            repository.unfollowFeed(rssUrl)
            UniBriefWidgetProvider.refreshAll(app)
        }
    }

    suspend fun buildExportJson(): String {
        return DataExport.buildExportJson(
            bookmarks = repository.getBookmarkEntitiesOnce(),
            feeds = repository.getFollowedFeedsOnce()
        )
    }

    suspend fun buildOpml(): String {
        return DataExport.buildOpml(repository.getFollowedFeedsOnce())
    }

    /** Returns false when [text] is not a UniBrief export file. */
    suspend fun importJson(text: String): Boolean {
        val parsed = DataExport.parseImportJson(text) ?: return false
        repository.importData(parsed.first, parsed.second)
        UniBriefWidgetProvider.refreshAll(app)
        FeedRefreshScheduler.schedulePeriodicRefresh(app)
        return true
    }
}
