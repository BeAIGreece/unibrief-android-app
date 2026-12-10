package eu.unibrief.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import eu.unibrief.app.data.model.DepartmentFeed
import eu.unibrief.app.data.repository.UniBriefRepository
import eu.unibrief.app.widget.UniBriefWidgetProvider
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class GroupedDepartmentFeeds(
    val mainFeeds: List<DepartmentFeed>,
    val departmentFeeds: List<DepartmentFeed>
)

/**
 * Backing view model for the two-pane Departments screen.
 *
 * [departmentsState] feeds the left pane when a feed is selected;
 * [articlesState] feeds the right pane.
 */
class DepartmentsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = UniBriefRepository(application)

    private val _appForWidget = application

    /** Followed feeds, used to render star/follow state on each feed row. */
    val followedFeeds: StateFlow<List<eu.unibrief.app.data.local.FollowedFeedEntity>> =
        repository.getFollowedFeeds()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun toggleFollow(feed: DepartmentFeed, universityName: String) {
        viewModelScope.launch {
            repository.toggleFollow(feed, universityName)
            UniBriefWidgetProvider.refreshAll(_appForWidget)
        }
    }

    /** Full screen: all feeds for one university, grouped by type. */
    private val _uiState = MutableStateFlow<UiState<GroupedDepartmentFeeds>>(UiState.Loading)
    val uiState: StateFlow<UiState<GroupedDepartmentFeeds>> = _uiState.asStateFlow()

    /** Two-pane left pane: feeds for the currently selected university. */
    private val _departmentsState = MutableStateFlow<UiState<GroupedDepartmentFeeds>>(UiState.Loading)
    val departmentsState: StateFlow<UiState<GroupedDepartmentFeeds>> = _departmentsState.asStateFlow()

    /** Two-pane right pane: articles for the currently selected feed. */
    private val _articlesState = MutableStateFlow<UiState<List<eu.unibrief.app.data.model.Article>>>(UiState.Loading)
    val articlesState: StateFlow<UiState<List<eu.unibrief.app.data.model.Article>>> = _articlesState.asStateFlow()

    private val _selectedFeedRssUrl = MutableStateFlow<String?>(null)
    val selectedFeedRssUrl: StateFlow<String?> = _selectedFeedRssUrl.asStateFlow()

    private var currentUniversityFile: String? = null
    private var currentUniversityName: String? = null

    fun loadDepartmentFeeds(universityFile: String, forceRefresh: Boolean = false) {
        currentUniversityFile = universityFile
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            _departmentsState.value = UiState.Loading
            repository.getDepartmentFeeds(universityFile, forceRefresh).collect { result ->
                result.fold(
                    onSuccess = { feeds ->
                        val grouped = if (feeds.isEmpty()) {
                            null
                        } else {
                            GroupedDepartmentFeeds(
                                mainFeeds = feeds.filter { it.isMain },
                                departmentFeeds = feeds.filter { !it.isMain }
                            )
                        }
                        if (grouped == null) {
                            _uiState.value = UiState.Empty
                            _departmentsState.value = UiState.Empty
                        } else {
                            _uiState.value = UiState.Success(grouped)
                            _departmentsState.value = UiState.Success(grouped)
                        }
                    },
                    onFailure = { throwable ->
                        val message = throwable.localizedMessage ?: "Failed to load department feeds"
                        _uiState.value = UiState.Error(message)
                        _departmentsState.value = UiState.Error(message)
                    }
                )
            }
        }
    }

    /** Loads the feed list for the two-pane left pane. */
    fun loadDepartments(file: String) {
        currentUniversityFile = file
        loadDepartmentFeeds(file)
    }

    fun selectFeed(feed: DepartmentFeed) {
        val url = feed.rssUrl
        _selectedFeedRssUrl.value = url
        viewModelScope.launch {
            _articlesState.value = UiState.Loading
            repository.getArticles(url, currentUniversityName, feed.name, feed.nameEn).collect { result ->
                result.fold(
                    onSuccess = { articles ->
                        if (articles.isEmpty()) {
                            _articlesState.value = UiState.Empty
                        } else {
                            _articlesState.value = UiState.Success(articles)
                        }
                    },
                    onFailure = { throwable ->
                        _articlesState.value = UiState.Error(
                            throwable.localizedMessage ?: "Failed to parse feed"
                        )
                    }
                )
            }
        }
    }

    fun setUniversityName(name: String?) {
        currentUniversityName = name
    }

    fun toggleBookmark(article: eu.unibrief.app.data.model.Article) {
        viewModelScope.launch {
            repository.toggleBookmark(article, currentUniversityName, null)
        }
        val current = _articlesState.value
        if (current is UiState.Success) {
            _articlesState.value = UiState.Success(
                current.data.map { item ->
                    if (item.link == article.link) item.copy(isBookmarked = !item.isBookmarked) else item
                }
            )
        }
    }
}
