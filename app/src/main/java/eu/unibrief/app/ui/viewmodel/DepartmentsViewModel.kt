package eu.unibrief.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import eu.unibrief.app.data.model.DepartmentFeed
import eu.unibrief.app.data.repository.UniBriefRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class GroupedDepartmentFeeds(
    val mainFeeds: List<DepartmentFeed>,
    val departmentFeeds: List<DepartmentFeed>
)

class DepartmentsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = UniBriefRepository(application)

    private val _uiState = MutableStateFlow<UiState<GroupedDepartmentFeeds>>(UiState.Loading)
    val uiState: StateFlow<UiState<GroupedDepartmentFeeds>> = _uiState.asStateFlow()

    fun loadDepartmentFeeds(universityFile: String, forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            repository.getDepartmentFeeds(universityFile, forceRefresh).collect { result ->
                result.fold(
                    onSuccess = { feeds ->
                        if (feeds.isEmpty()) {
                            _uiState.value = UiState.Empty
                        } else {
                            val mainFeeds = feeds.filter { it.isMain }
                            val depFeeds = feeds.filter { !it.isMain }
                            _uiState.value = UiState.Success(
                                GroupedDepartmentFeeds(
                                    mainFeeds = mainFeeds,
                                    departmentFeeds = depFeeds
                                )
                            )
                        }
                    },
                    onFailure = { throwable ->
                        _uiState.value = UiState.Error(
                            throwable.localizedMessage ?: "Failed to load department feeds"
                        )
                    }
                )
            }
        }
    }
}
