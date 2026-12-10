package eu.unibrief.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import eu.unibrief.app.data.local.FollowedFeedEntity
import eu.unibrief.app.data.model.Article
import eu.unibrief.app.data.repository.UniBriefRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class TimelineFilter { All, Unread }

class HomeViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = UniBriefRepository(application)

    val timeline: StateFlow<List<Article>> = repository.getTimeline()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val followedFeeds: StateFlow<List<FollowedFeedEntity>> = repository.getFollowedFeeds()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val unreadCount: StateFlow<Int> = repository.getUnreadCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val _hasLoaded = MutableStateFlow(false)
    val hasLoaded: StateFlow<Boolean> = _hasLoaded.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _readFilter = MutableStateFlow(TimelineFilter.All)
    val readFilter: StateFlow<TimelineFilter> = _readFilter.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    init {
        viewModelScope.launch {
            val feeds = runCatching { repository.getFollowedFeeds().first() }.getOrDefault(emptyList())
            runCatching { repository.getTimeline().first() }
            _hasLoaded.value = true
            // First time a feed is followed, populate its cache so Home has content (and works offline later).
            if (feeds.any { it.lastFetchedAt == 0L }) {
                refreshFeeds()
            }
        }
    }

    fun refresh() {
        refreshFeeds()
    }

    fun retryFeed(rssUrl: String) {
        if (_isRefreshing.value) return
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                repository.refreshFeed(rssUrl)
            } catch (e: Exception) {
                // refreshFeed records per-feed errors itself; never crash the timeline.
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    private fun refreshFeeds() {
        if (_isRefreshing.value) return
        viewModelScope.launch {
            _isRefreshing.value = true
            try {
                repository.refreshFollowedFeeds()
            } catch (e: Exception) {
                // Per-feed failures are stored on each feed row and shown as error cards.
            } finally {
                _isRefreshing.value = false
            }
        }
    }

    fun onSearchQueryChange(query: String) {
        _searchQuery.value = query
    }

    fun onReadFilterChange(filter: TimelineFilter) {
        _readFilter.value = filter
    }

    fun markRead(link: String) {
        viewModelScope.launch { repository.setArticleRead(link, true) }
    }

    fun setRead(article: Article, isRead: Boolean) {
        viewModelScope.launch { repository.setArticleRead(article.link, isRead) }
    }

    fun toggleRead(article: Article) {
        setRead(article, !article.isRead)
    }

    fun markAllRead() {
        viewModelScope.launch { repository.markAllRead() }
    }

    fun toggleBookmark(article: Article) {
        viewModelScope.launch { repository.toggleBookmark(article) }
    }
}
