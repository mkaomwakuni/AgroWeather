package iz.est.mkao.agroweather.presentation.news

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import iz.est.mkao.agroweather.data.repository.NewsRepository
import iz.est.mkao.agroweather.presentation.state.UiError
import iz.est.mkao.agroweather.util.Result
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class NewsViewModel @Inject constructor(
    private val newsRepository: NewsRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(NewsUiState())
    val uiState: StateFlow<NewsUiState> = _uiState.asStateFlow()

    init {
        loadLatestNews()
    }

    fun loadLatestNews() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            when (val result = newsRepository.getLatestAgriculturalNews()) {
                is Result.Success -> {
                    _uiState.value = _uiState.value.copy(
                        news = result.data,
                        isLoading = false,
                        error = null,
                    )
                }
                is Result.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = UiError.fromThrowable(result.exception),
                    )
                }
                is Result.Loading -> {
                    // Keep loading state
                }
            }
        }
    }

    fun searchNews(query: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            when (val result = newsRepository.searchAgriculturalNews(query)) {
                is Result.Success -> {
                    _uiState.value = _uiState.value.copy(
                        news = result.data,
                        isLoading = false,
                        error = null,
                    )
                }
                is Result.Error -> {
                    _uiState.value = _uiState.value.copy(
                        isLoading = false,
                        error = UiError.fromThrowable(result.exception),
                    )
                }
                is Result.Loading -> {
                    // Keep loading state
                }
            }
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }
}
