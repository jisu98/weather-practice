package com.jisu98.weather.presentation.search

import com.jisu98.weather.domain.model.City

object SearchContract {
    sealed interface Intent {
        data class QueryChanged(val query: String) : Intent
        data class CitySelected(val city: City) : Intent
        data object ClearQuery : Intent
        data class ToggleFavorite(val city: City) : Intent
    }

    data class UiState(
        val query: String = "",
        val results: List<City> = emptyList(),
        val isLoading: Boolean = false,
        val error: String? = null,
        val favorites: Set<String> = emptySet(),
    )

    sealed interface Effect {
        data class NavigateToWeather(val city: City) : Effect
    }
}
