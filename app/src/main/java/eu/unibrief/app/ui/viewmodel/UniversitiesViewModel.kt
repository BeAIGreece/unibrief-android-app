package eu.unibrief.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import eu.unibrief.app.data.model.University
import eu.unibrief.app.data.repository.UniBriefRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class UniversitiesViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = UniBriefRepository(application)

    private val _uiState = MutableStateFlow<UiState<List<University>>>(UiState.Loading)
    val uiState: StateFlow<UiState<List<University>>> = _uiState.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private var allUniversities: List<University> = emptyList()
    private var currentCountryFile: String? = null

    fun loadUniversities(countryFile: String, forceRefresh: Boolean = false) {
        currentCountryFile = countryFile
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            repository.getUniversities(countryFile, forceRefresh).collect { result ->
                result.fold(
                    onSuccess = { list ->
                        allUniversities = list
                        applyFilter(_searchQuery.value)
                    },
                    onFailure = { throwable ->
                        _uiState.value = UiState.Error(
                            throwable.localizedMessage ?: "Failed to load universities"
                        )
                    }
                )
            }
        }
    }

    fun onSearchQueryChange(newQuery: String) {
        _searchQuery.value = newQuery
        applyFilter(newQuery)
    }

    private fun applyFilter(query: String) {
        val filtered = if (query.isBlank()) {
            allUniversities
        } else {
            allUniversities.filter {
                it.name.contains(query, ignoreCase = true) ||
                        it.short.contains(query, ignoreCase = true) ||
                        it.domain.contains(query, ignoreCase = true)
            }
        }
        if (filtered.isEmpty()) {
            _uiState.value = if (allUniversities.isEmpty()) UiState.Empty else UiState.Success(emptyList())
        } else {
            _uiState.value = UiState.Success(filtered)
        }
    }
}
