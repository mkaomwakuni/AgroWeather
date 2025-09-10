package iz.est.mkao.agroweather.presentation.weather

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import iz.est.mkao.agroweather.data.model.City
import iz.est.mkao.agroweather.data.preferences.UserPreferences
import iz.est.mkao.agroweather.data.repository.CityRepository
import iz.est.mkao.agroweather.domain.repository.WeatherRepository
import iz.est.mkao.agroweather.domain.usecase.irrigation.CalculateIrrigationSuitabilityUseCase
import iz.est.mkao.agroweather.domain.usecase.weather.GetWeatherDescriptionsUseCase
import iz.est.mkao.agroweather.domain.usecase.weather.GetWeatherGradientUseCase
import iz.est.mkao.agroweather.presentation.state.LoadingState
import iz.est.mkao.agroweather.presentation.state.UiError
import iz.est.mkao.agroweather.util.TemperatureUtils
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

@HiltViewModel
class WeatherViewModel @Inject constructor(
    private val weatherRepository: WeatherRepository,
    private val cityRepository: CityRepository,
    private val userPreferences: UserPreferences,
    private val calculateIrrigationSuitabilityUseCase: CalculateIrrigationSuitabilityUseCase,
    private val getWeatherGradientUseCase: GetWeatherGradientUseCase,
    private val getWeatherDescriptionsUseCase: GetWeatherDescriptionsUseCase,
    val temperatureUtils: TemperatureUtils,
) : ViewModel() {

    private val _uiState = MutableStateFlow(WeatherUiState())
    val uiState: StateFlow<WeatherUiState> = _uiState.asStateFlow()

    init {
        loadCities()
        loadDefaultCity()
    }

    fun loadWeatherData(location: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                loadingState = LoadingState.LoadingWeather,
                error = null,
            )

            weatherRepository.getWeatherData(location).fold(
                onSuccess = { weatherResponse ->
                    _uiState.value = _uiState.value.copy(
                        weatherData = weatherResponse,
                        loadingState = LoadingState.Idle,
                        error = null,
                    )
                },
                onFailure = { exception ->
                    _uiState.value = _uiState.value.copy(
                        loadingState = LoadingState.Idle,
                        error = UiError.fromThrowable(exception),
                    )
                },
            )
        }
    }

    fun loadExtendedForecast(location: String, days: Int = 16) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                loadingState = LoadingState.LoadingExtendedForecast,
            )

            val endDate = LocalDate.now().plusDays(days.toLong())

            weatherRepository.getWeatherDataForDateRange(
                location = location,
                startDate = LocalDate.now(),
                endDate = endDate,
            ).fold(
                onSuccess = { weatherResponse ->
                    val irrigationSuitabilities = weatherResponse.days.map { day ->
                        calculateIrrigationSuitabilityUseCase(day)
                    }

                    _uiState.value = _uiState.value.copy(
                        extendedForecast = weatherResponse.days,
                        irrigationSuitabilities = irrigationSuitabilities,
                        loadingState = LoadingState.Idle,
                    )
                },
                onFailure = { exception ->
                    _uiState.value = _uiState.value.copy(
                        loadingState = LoadingState.Idle,
                        error = UiError.fromThrowable(exception),
                    )
                },
            )
        }
    }

    fun refreshWeather(location: String) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(loadingState = LoadingState.Refreshing)
            loadWeatherData(location)
            loadExtendedForecast(location)
        }
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(error = null)
    }

    fun getWeatherGradient(iconCode: String, temperature: Double) =
        getWeatherGradientUseCase(iconCode, temperature)

    fun getWeatherDescriptions() = getWeatherDescriptionsUseCase

    private fun loadCities() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(loadingState = LoadingState.LoadingCities)

            try {
                cityRepository.getCities().collect { cities ->
                    _uiState.value = _uiState.value.copy(
                        availableCities = cities,
                        loadingState = LoadingState.Idle,
                    )
                }
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    loadingState = LoadingState.Idle,
                    error = UiError.fromThrowable(e),
                )
            }
        }
    }

    private fun loadDefaultCity() {
        viewModelScope.launch {
            try {
                val selectedCity = if (userPreferences.useCurrentLocation) {
                    // Use current location - for now use default city
                    cityRepository.getDefaultCity()
                } else {
                    // Use selected city from preferences
                    val savedLocation = userPreferences.defaultLocation
                    cityRepository.getCityByName(savedLocation) ?: cityRepository.getDefaultCity()
                }

                _uiState.value = _uiState.value.copy(selectedCity = selectedCity)
                loadWeatherData(selectedCity.getLocationString())
                loadExtendedForecast(selectedCity.getLocationString())
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    error = UiError.fromThrowable(e),
                )
            }
        }
    }

    fun selectCity(city: City) {
        _uiState.value = _uiState.value.copy(selectedCity = city)

        // Save selected city to preferences for synchronization
        userPreferences.updateLocationSettings(
            useCurrentLocation = false,
            location = city.name,
            latitude = city.latitude,
            longitude = city.longitude,
        )

        loadWeatherData(city.getLocationString())
        loadExtendedForecast(city.getLocationString())
    }

    fun searchCities(query: String) {
        viewModelScope.launch {
            cityRepository.searchCities(query).collect { cities ->
                _uiState.value = _uiState.value.copy(
                    availableCities = cities,
                )
            }
        }
    }

    fun refreshWeatherForSelectedCity() {
        _uiState.value.selectedCity?.let { city ->
            refreshWeather(city.getLocationString())
        }
    }

    /**
     * Refresh location from user preferences (called when returning from settings)
     */
    fun refreshLocationFromPreferences() {
        loadDefaultCity()
    }
}
