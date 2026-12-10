package eu.unibrief.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import eu.unibrief.app.data.model.Country
import eu.unibrief.app.data.repository.UniBriefRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CountriesViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = UniBriefRepository(application)

    private val _uiState = MutableStateFlow<UiState<List<Country>>>(UiState.Loading)
    val uiState: StateFlow<UiState<List<Country>>> = _uiState.asStateFlow()

    init {
        loadCountries()
    }

    fun loadCountries(forceRefresh: Boolean = false) {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            repository.getCountries(forceRefresh).collect { result ->
                result.fold(
                    onSuccess = { countries ->
                        if (countries.isEmpty()) {
                            _uiState.value = UiState.Empty
                        } else {
                            _uiState.value = UiState.Success(countries)
                        }
                    },
                    onFailure = { throwable ->
                        _uiState.value = UiState.Error(
                            throwable.localizedMessage ?: "Failed to load countries"
                        )
                    }
                )
            }
        }
    }
}
