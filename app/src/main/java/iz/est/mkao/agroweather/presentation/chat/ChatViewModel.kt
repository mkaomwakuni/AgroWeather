package iz.est.mkao.agroweather.presentation.chat

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import iz.est.mkao.agroweather.data.model.WeatherResponse
import iz.est.mkao.agroweather.data.preferences.UserPreferences
import iz.est.mkao.agroweather.domain.repository.WeatherRepository
import iz.est.mkao.agroweather.domain.usecase.GenerateFarmingSuggestionsUseCase
import iz.est.mkao.agroweather.domain.usecase.GetChatMessagesUseCase
import iz.est.mkao.agroweather.domain.usecase.ManageChatSessionsUseCase
import iz.est.mkao.agroweather.domain.usecase.SendMessageUseCase
import iz.est.mkao.agroweather.presentation.state.LoadingState
import iz.est.mkao.agroweather.presentation.state.UiError
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ChatViewModel @Inject constructor(
    private val sendMessageUseCase: SendMessageUseCase,
    private val getChatMessagesUseCase: GetChatMessagesUseCase,
    private val manageChatSessionsUseCase: ManageChatSessionsUseCase,
    private val generateFarmingSuggestionsUseCase: GenerateFarmingSuggestionsUseCase,
    private val weatherRepository: WeatherRepository,
    private val userPreferences: UserPreferences,
) : ViewModel() {

    companion object {
        private const val TAG = "ChatViewModel"
    }

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    private var currentWeatherData: WeatherResponse? = null

    init {
        createInitialSession()

        viewModelScope.launch {
            loadChatSessions()
            fetchCurrentWeather()
        }
    }

    /**
     * Create initial session immediately to avoid timing issues with navigation
     */
    private fun createInitialSession() {
        if (_uiState.value.currentSessionId == null) {
            viewModelScope.launch {
                try {
                    val sessionId = manageChatSessionsUseCase.createNewSession()
                    _uiState.update { it.copy(currentSessionId = sessionId) }

                    Log.d(TAG, "Initial session created: $sessionId")

                    loadMessagesForCurrentSession()
                } catch (e: Exception) {
                    _uiState.update { state ->
                        state.copy(
                            error = UiError.fromThrowable(e),
                        )
                    }
                    Log.e(TAG, "Failed to create initial session", e)
                }
            }
        }
    }

    /**
     * Handle chat-related events from the UI
     */
    fun onEvent(event: ChatEvent) {
        when (event) {
            is ChatEvent.OnMessageInputChange -> {
                _uiState.update { it.copy(currentInput = event.input) }
            }

            is ChatEvent.OnMessageSend -> {
                sendMessage(event.message)
            }

            is ChatEvent.OnGenerateSuggestionClick -> {
                generateFarmingSuggestion()
            }

            is ChatEvent.OnCreateNewSession -> {
                viewModelScope.launch {
                    val sessionId = manageChatSessionsUseCase.createNewSession()
                    _uiState.update {
                        it.copy(
                            currentSessionId = sessionId,
                            isSessionListVisible = false,
                        )
                    }

                    loadMessagesForCurrentSession()
                }
            }

            is ChatEvent.OnSessionSelect -> {
                _uiState.update {
                    it.copy(
                        currentSessionId = event.sessionId,
                        isSessionListVisible = false,
                    )
                }

                loadMessagesForCurrentSession()
            }

            is ChatEvent.OnSessionDelete -> {
                viewModelScope.launch {
                    manageChatSessionsUseCase.deleteSession(event.sessionId)

                    if (_uiState.value.currentSessionId == event.sessionId) {
                        val newSessionId = manageChatSessionsUseCase.createNewSession()
                        _uiState.update { it.copy(currentSessionId = newSessionId) }
                        loadMessagesForCurrentSession()
                    }
                }
            }

            is ChatEvent.OnToggleSessionList -> {
                _uiState.update { it.copy(isSessionListVisible = !it.isSessionListVisible) }
            }

            is ChatEvent.OnSaveSession -> {
                saveCurrentSession()
            }

            is ChatEvent.OnErrorDismiss -> {
                _uiState.update { it.copy(error = null) }
            }
        }
    }

    /**
     * Send a message to the AI assistant with improved error handling
     */
    private fun sendMessage(message: String) {
        Log.d(TAG, "Sending message: [MESSAGE_CONTENT_REDACTED]")

        _uiState.update {
            it.copy(
                currentInput = "",
                sendMessageLoadingState = LoadingState.Loading,
                error = null,
            )
        }

        val currentSessionId = _uiState.value.currentSessionId
        if (currentSessionId == null) {
            Log.d(TAG, "No session available, creating one first...")

            viewModelScope.launch {
                try {
                    val sessionId = manageChatSessionsUseCase.createNewSession()
                    _uiState.update { it.copy(currentSessionId = sessionId) }

                    Log.d(TAG, "Created new session for message: $sessionId")

                    sendMessageWithSession(message, sessionId)
                } catch (e: Exception) {
                    _uiState.update { state ->
                        state.copy(
                            sendMessageLoadingState = LoadingState.Idle,
                            error = UiError.fromThrowable(e),
                        )
                    }
                    Log.e(TAG, "Failed to create session", e)
                }
            }
            return
        }

        sendMessageWithSession(message, currentSessionId)
    }

    /**
     * Send message with a guaranteed session ID
     */
    private fun sendMessageWithSession(message: String, sessionId: String) {
        viewModelScope.launch {
            try {
                sendMessageUseCase(
                    message = message,
                    sessionId = sessionId,
                    weatherData = currentWeatherData,
                )
                    .onSuccess {
                        _uiState.update { state ->
                            state.copy(
                                sendMessageLoadingState = LoadingState.Success,
                            )
                        }
                        Log.d(TAG, "Message sent successfully")
                        loadMessagesForCurrentSession()
                    }
                    .onFailure { error ->
                        _uiState.update { state ->
                            state.copy(
                                sendMessageLoadingState = LoadingState.Idle,
                                error = UiError.fromThrowable(error),
                            )
                        }
                        Log.e(TAG, "Failed to send message", error)
                    }
            } catch (e: Exception) {
                _uiState.update { state ->
                    state.copy(
                        sendMessageLoadingState = LoadingState.Idle,
                        error = UiError.fromThrowable(e),
                    )
                }
                Log.e(TAG, "Unexpected error sending message", e)
            }
        }
    }

    /**
     * Generate farming suggestions based on current weather
     */
    private fun generateFarmingSuggestion() {
        val weatherData = currentWeatherData ?: run {
            _uiState.update {
                it.copy(
                    error = UiError.UnknownError("No weather data available for suggestions. Please wait for weather data to load."),
                    sendMessageLoadingState = LoadingState.Idle,
                )
            }
            return
        }

        val currentSessionId = _uiState.value.currentSessionId ?: return

        Log.d(TAG, "Generating farming suggestion for location: ${weatherData.resolvedAddress}")

        _uiState.update {
            it.copy(
                sendMessageLoadingState = LoadingState.Loading,
                error = null,
            )
        }

        viewModelScope.launch {
            try {
                generateFarmingSuggestionsUseCase(weatherData, currentSessionId)
                    .onSuccess {
                        _uiState.update { state ->
                            state.copy(sendMessageLoadingState = LoadingState.Success)
                        }
                        Log.d(TAG, "Farming suggestion generated successfully")
                        loadMessagesForCurrentSession()
                    }
                    .onFailure { error ->
                        _uiState.update { state ->
                            state.copy(
                                sendMessageLoadingState = LoadingState.Idle,
                                error = UiError.fromThrowable(error),
                            )
                        }
                        Log.e(TAG, "Failed to generate suggestion", error)
                    }
            } catch (e: Exception) {
                _uiState.update { state ->
                    state.copy(
                        sendMessageLoadingState = LoadingState.Idle,
                        error = UiError.fromThrowable(e),
                    )
                }
                Log.e(TAG, "Unexpected error generating suggestion", e)
            }
        }
    }

    /**
     * Load chat sessions
     */
    private fun loadChatSessions() {
        viewModelScope.launch {
            manageChatSessionsUseCase.getAllSessions()
                .catch { error ->
                    _uiState.update {
                        it.copy(
                            error = UiError.fromThrowable(error)
                        )
                    }
                }
                .collect { sessions ->
                    _uiState.update { it.copy(sessions = sessions) }
                }
        }
    }

    /**
     * Load messages for the current session
     */
    private fun loadMessagesForCurrentSession() {
        val sessionId = _uiState.value.currentSessionId ?: return

        viewModelScope.launch {
            getChatMessagesUseCase(sessionId)
                .catch { error ->
                    _uiState.update {
                        it.copy(
                            error = UiError.fromThrowable(error)
                        )
                    }
                }
                .collect { messages ->
                    _uiState.update { it.copy(messages = messages) }
                }
        }
    }

    /**
     * Fetch current weather data to use as context for AI with proper error handling
     */
    private fun fetchCurrentWeather() {
        val locationSettings = userPreferences.getLocationSettings()
        val location = if (locationSettings.useCurrentLocation) {
            "${locationSettings.defaultLatitude},${locationSettings.defaultLongitude}"
        } else {
            locationSettings.defaultLocation
        }

        Log.d(TAG, "Fetching current weather for location: $location")

        _uiState.update { it.copy(weatherLoadingState = LoadingState.Loading) }

        viewModelScope.launch {
            try {
                weatherRepository.getCurrentWeather(location)
                    .onSuccess { weatherResponse ->
                        currentWeatherData = weatherResponse
                        _uiState.update {
                            it.copy(weatherLoadingState = LoadingState.Success)
                        }
                        Log.d(
                            TAG,
                            "Weather data fetched successfully for ${weatherResponse.resolvedAddress}"
                        )
                    }
                    .onFailure { error ->
                        _uiState.update {
                            it.copy(weatherLoadingState = LoadingState.Idle)
                        }
                        Log.w(TAG, "Failed to fetch weather data", error)
                    }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(weatherLoadingState = LoadingState.Idle)
                }
                Log.w(TAG, "Error fetching weather data", e)
            }
        }
    }

    /**
     * Save the current session to favorites
     */
    private fun saveCurrentSession() {
        val currentSessionId = _uiState.value.currentSessionId ?: return
        val messages = _uiState.value.messages

        if (messages.isEmpty()) {
            _uiState.update {
                it.copy(error = UiError.UnknownError("Cannot save empty chat session"))
            }
            return
        }

        viewModelScope.launch {
            try {
                _uiState.update { it.copy(isCurrentSessionSaved = true) }
                Log.d(TAG, "Session $currentSessionId marked as saved")
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(error = UiError.fromThrowable(e))
                }
                Log.e(TAG, "Failed to save session", e)
            }
        }
    }
}
