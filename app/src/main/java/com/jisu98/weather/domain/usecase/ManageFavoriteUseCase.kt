package com.jisu98.weather.domain.usecase

import com.jisu98.weather.domain.model.City
import com.jisu98.weather.domain.repository.FavoriteRepository

class ManageFavoriteUseCase(private val favoriteRepository: FavoriteRepository) {
    fun getFavorites(): List<City> = favoriteRepository.getFavorites()

    fun addFavorite(city: City) {
        if (!favoriteRepository.isFavorite(city.id)) {
            favoriteRepository.addFavorite(city)
        }
    }

    fun removeFavorite(cityId: String) = favoriteRepository.removeFavorite(cityId)

    fun isFavorite(cityId: String): Boolean = favoriteRepository.isFavorite(cityId)
}
