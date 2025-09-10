package iz.est.mkao.agroweather.presentation.weather

import iz.est.mkao.agroweather.data.model.City
import iz.est.mkao.agroweather.data.model.DayWeather
import iz.est.mkao.agroweather.data.model.WeatherResponse
import iz.est.mkao.agroweather.domain.model.IrrigationSuitability
import iz.est.mkao.agroweather.presentation.state.LoadingState
import iz.est.mkao.agroweather.presentation.state.UiError

data class WeatherUiState(
    val weatherData: WeatherResponse? = null,
    val extendedForecast: List<DayWeather> = emptyList(),
    val irrigationSuitabilities: List<IrrigationSuitability> = emptyList(),
    val selectedCity: City? = null,
    val availableCities: List<City> = emptyList(),
    val loadingState: LoadingState = LoadingState.Idle,
    val error: UiError? = null,
)
