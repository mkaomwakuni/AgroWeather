package iz.est.mkao.agroweather.presentation.suggestion

import iz.est.mkao.agroweather.data.model.WeatherResponse
import iz.est.mkao.agroweather.presentation.state.LoadingState
import iz.est.mkao.agroweather.presentation.state.UiError

data class SuggestionUiState(
    val weatherData: WeatherResponse? = null,
    val weatherLoadingState: LoadingState = LoadingState.Idle,
    val error: UiError? = null,
    val lastFetchTime: Long = 0L,
)