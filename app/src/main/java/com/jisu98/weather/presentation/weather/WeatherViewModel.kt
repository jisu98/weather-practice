package com.jisu98.weather.presentation.weather

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jisu98.weather.domain.usecase.GetWeatherUseCase
import com.jisu98.weather.domain.usecase.WeatherResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class WeatherViewModel @Inject constructor(
    private val getWeatherUseCase: GetWeatherUseCase,
) : ViewModel() {
    private val _uiState = MutableStateFlow(WeatherContract.UiState())
    val uiState: StateFlow<WeatherContract.UiState> = _uiState.asStateFlow()

    private val _effect = MutableSharedFlow<WeatherContract.Effect>()
    val effect: SharedFlow<WeatherContract.Effect> = _effect.asSharedFlow()

    private var lastLat: Double? = null
    private var lastLon: Double? = null

    fun onIntent(intent: WeatherContract.Intent) {
        when (intent) {
            is WeatherContract.Intent.LoadWeather -> loadWeather(intent.lat, intent.lon)
            is WeatherContract.Intent.RetryLoad -> retryLoad()
            is WeatherContract.Intent.PermissionStateChanged -> handlePermissionState(intent.state)
        }
    }

    private fun loadWeather(lat: Double, lon: Double) {
        lastLat = lat
        lastLon = lon

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, error = null) }

            val result = getWeatherUseCase(lat, lon)

            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    currentWeather = result.currentWeather.getOrNull(),
                    hourlyForecast = result.hourlyForecast.getOrNull() ?: emptyList(),
                    dailyForecast = result.dailyForecast.getOrNull() ?: emptyList(),
                    error = resolveError(result),
                    isFromCache = false,
                    lastUpdated = System.currentTimeMillis(),
                )
            }
        }
    }

    private fun retryLoad() {
        val lat = lastLat ?: return
        val lon = lastLon ?: return

        loadWeather(lat, lon)
    }

    private fun handlePermissionState(state: LocationPermissionState) {
        _uiState.update { it.copy(locationPermission = state) }

        if (state == LocationPermissionState.PermanentlyDenied) {
            viewModelScope.launch { _effect.emit(WeatherContract.Effect.NavigateToSettings) }
        }
    }

    private fun resolveError(result: WeatherResult): WeatherError? {
        val failed = buildList {
            if (result.currentWeather.isFailure) add("current")
            if (result.hourlyForecast.isFailure) add("hourly")
            if (result.dailyForecast.isFailure) add("daily")
        }

        return when {
            failed.size == 3 -> WeatherError.NetworkError("날씨 정보를 불러올 수 없습니다")
            failed.isNotEmpty() -> WeatherError.PartialError(failed)
            else -> null
        }
    }
}
