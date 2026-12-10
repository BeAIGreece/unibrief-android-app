package eu.unibrief.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import eu.unibrief.app.data.model.Article
import eu.unibrief.app.data.repository.UniBriefRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class ArticlesViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = UniBriefRepository(application)

    private val _uiState = MutableStateFlow<UiState<List<Article>>>(UiState.Loading)
    val uiState: StateFlow<UiState<List<Article>>> = _uiState.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private var currentRssUrl: String? = null
    private var currentUniversityName: String? = null
    private var currentDepartmentName: String? = null

    fun loadArticles(
        rssUrl: String,
        universityName: String? = null,
        departmentName: String? = null
    ) {
        currentRssUrl = rssUrl
        currentUniversityName = universityName
        currentDepartmentName = departmentName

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
