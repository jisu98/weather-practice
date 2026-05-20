package com.jisu98.weather.presentation.favorite

import com.jisu98.weather.domain.model.City

object FavoriteContract {
    sealed interface Intent {
        data object LoadFavorites : Intent
        data class RemoveFavorite(val cityId: String) : Intent
        data class CitySelected(val city: City) : Intent
    }

    data class UiState(
        val favorites: List<City> = emptyList(),
        val error: String? = null,
    )

    sealed interface Effect {
        data class NavigateToWeather(val city: City) : Effect
    }
}
