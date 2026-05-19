package com.jisu98.weather.presentation.weather

import com.jisu98.weather.domain.model.CurrentWeather
import com.jisu98.weather.domain.model.DailyForecast
import com.jisu98.weather.domain.model.HourlyForecast

object WeatherContract {
    sealed interface Intent {
        data class LoadWeather(val lat: Double, val lon: Double) : Intent
        data object RetryLoad : Intent
        data class PermissionStateChanged(val state: LocationPermissionState) : Intent
    }

    data class UiState(
        val isLoading: Boolean = false,
        val currentWeather: CurrentWeather? = null,
        val hourlyForecast: List<HourlyForecast> = emptyList(),
        val dailyForecast: List<DailyForecast> = emptyList(),
        val locationName: String = "",
        val lastUpdated: Long? = null,
        val error: WeatherError? = null,
        val isFromCache: Boolean = false,
        val locationPermission: LocationPermissionState = LocationPermissionState.Granted,
    )

    sealed interface Effect {
        data object NavigateToSettings : Effect
        data class ShowSnackbar(val message: String) : Effect
    }
}

sealed interface LocationPermissionState {
    data object Granted : LocationPermissionState
    data object Denied : LocationPermissionState
    data object PermanentlyDenied : LocationPermissionState
}

sealed interface WeatherError {
    data class NetworkError(val message: String) : WeatherError
    data object LocationUnavailable : WeatherError
    data class PartialError(val failedSections: List<String>) : WeatherError
}
