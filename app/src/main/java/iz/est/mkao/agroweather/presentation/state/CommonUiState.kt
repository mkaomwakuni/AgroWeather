package iz.est.mkao.agroweather.presentation.state

/**
 * Common loading states across the application
 */
enum class LoadingState {
    Idle,
    Loading,
    LoadingWeather,
    LoadingExtendedForecast,
    LoadingCities,
    Refreshing,
    Success,
}

/**
 * Common error handling for UI states
 */
sealed class UiError(
    val message: String,
    val cause: Throwable? = null,
) {
    class NetworkError(message: String = "Network connection failed", cause: Throwable? = null) :
        UiError(message, cause)

    class ApiError(message: String = "Service unavailable", cause: Throwable? = null) :
        UiError(message, cause)

    class LocationError(message: String = "Location not found", cause: Throwable? = null) :
        UiError(message, cause)

    class UnknownError(message: String = "An unexpected error occurred", cause: Throwable? = null) :
        UiError(message, cause)

    companion object {
        fun fromThrowable(throwable: Throwable): UiError {
            return when {
                throwable.message?.contains("network", ignoreCase = true) == true -> NetworkError(
                    cause = throwable
                )

                throwable.message?.contains(
                    "not found",
                    ignoreCase = true
                ) == true -> LocationError(cause = throwable)

                throwable.message?.contains(
                    "api",
                    ignoreCase = true
                ) == true -> ApiError(cause = throwable)

                else -> UnknownError(throwable.message ?: "Unknown error", throwable)
            }
        }
    }
}

/**
 * Generic wrapper for UI state with loading, error, and success states
 */
data class UiState<T>(
    val data: T? = null,
    val loadingState: LoadingState = LoadingState.Idle,
    val error: UiError? = null,
    val isRefreshing: Boolean = false,
) {
    val isLoading: Boolean get() = loadingState == LoadingState.Loading
    val isError: Boolean get() = error != null
    val isSuccess: Boolean get() = loadingState == LoadingState.Success && error == null
    val errorMessage: String? get() = error?.message
}

/**
 * Extension functions for easier state management
 */
fun <T> UiState<T>.loading(): UiState<T> = copy(loadingState = LoadingState.Loading, error = null)
fun <T> UiState<T>.success(data: T): UiState<T> =
    copy(data = data, loadingState = LoadingState.Success, error = null)

fun <T> UiState<T>.error(error: UiError): UiState<T> =
    copy(error = error, loadingState = LoadingState.Idle)

fun <T> UiState<T>.error(message: String, throwable: Throwable? = null): UiState<T> =
    copy(error = UiError.UnknownError(message, throwable), loadingState = LoadingState.Idle)

fun <T> UiState<T>.idle(): UiState<T> = copy(loadingState = LoadingState.Idle, error = null)
fun <T> UiState<T>.refreshing(isRefreshing: Boolean): UiState<T> = copy(isRefreshing = isRefreshing)