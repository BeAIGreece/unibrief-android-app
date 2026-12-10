package eu.unibrief.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import eu.unibrief.app.data.local.FollowedFeedEntity
import eu.unibrief.app.data.model.Article
import eu.unibrief.app.data.repository.UniBriefRepository
import eu.unibrief.app.widget.UniBriefWidgetProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ArticlesViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = UniBriefRepository(application)

    private val _app = application

    private val _isFollowed = MutableStateFlow(false)
    val isFollowed: kotlinx.coroutines.flow.StateFlow<Boolean> = _isFollowed.asStateFlow()

    private var currentFeed: FollowedFeedEntity? = null

    fun toggleFollow() {
        val url = currentRssUrl ?: return
        viewModelScope.launch {
            if (_isFollowed.value) {
                repository.unfollowFeed(url)
            } else {
                val entity = currentFeed ?: FollowedFeedEntity(
                    rssUrl = url,
                    universityName = currentUniversityName.orEmpty(),
                    departmentName = currentDepartmentName.orEmpty(),
                    name = currentDepartmentName.orEmpty(),
                    nameEn = currentFeedNameEn?.takeIf { it.isNotBlank() },
                    type = currentFeedType.ifBlank { "department" }
                )
                repository.followFeed(entity)
            }
            _isFollowed.value = !_isFollowed.value
            UniBriefWidgetProvider.refreshAll(_app)
        }
    }

    private val _uiState = MutableStateFlow<UiState<List<Article>>>(UiState.Loading)
    val uiState: StateFlow<UiState<List<Article>>> = _uiState.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private var currentRssUrl: String? = null
    private var currentUniversityName: String? = null
    private var currentDepartmentName: String? = null
    private var currentFeedNameEn: String? = null
    private var currentFeedType: String = "department"

    fun loadArticles(
        rssUrl: String,
        universityName: String? = null,
        departmentName: String? = null,
        feedNameEn: String? = null,
        feedType: String = "department"
    ) {
        currentRssUrl = rssUrl
        currentUniversityName = universityName
        currentDepartmentName = departmentName
        currentFeedNameEn = feedNameEn
        currentFeedType = feedType

        // Restore the persisted follow state (and the stored feed metadata, if any)
        // so the star reflects reality and re-following keeps the original row data.
        viewModelScope.launch {
            _isFollowed.value =
                runCatching { repository.isFollowed(rssUrl).first() }.getOrDefault(false)
            currentFeed = runCatching {
                repository.getFollowedFeedsOnce().firstOrNull { it.rssUrl == rssUrl }
            }.getOrNull()
        }

        fetchArticles(isPullToRefresh = false)
    }

    fun refreshArticles() {
        if (currentRssUrl != null) {
            fetchArticles(isPullToRefresh = true)
        }
    }

    private fun fetchArticles(isPullToRefresh: Boolean) {
        val url = currentRssUrl ?: return
        viewModelScope.launch {
            if (isPullToRefresh) {
                _isRefreshing.value = true
            } else {
                _uiState.value = UiState.Loading
            }

            repository.getArticles(url, currentUniversityName, currentDepartmentName).collect { result ->
                _isRefreshing.value = false
                result.fold(
                    onSuccess = { articles ->
                        if (articles.isEmpty()) {
                            _uiState.value = UiState.Empty
                        } else {
                            _uiState.value = UiState.Success(articles)
                        }
                    },
                    onFailure = { throwable ->
                        _uiState.value = UiState.Error(
                            throwable.localizedMessage ?: "Failed to parse feed"
                        )
                    }
                )
            }
        }
    }

    fun toggleBookmark(article: Article) {
        viewModelScope.launch {
            repository.toggleBookmark(article, currentUniversityName, currentDepartmentName)
            // Update local state in _uiState if Success
            val currentState = _uiState.value
            if (currentState is UiState.Success) {
                val updatedList = currentState.data.map {
                    if (it.link == article.link) it.copy(isBookmarked = !it.isBookmarked) else it
                }
                _uiState.value = UiState.Success(updatedList)
            }
        }
    }
}
