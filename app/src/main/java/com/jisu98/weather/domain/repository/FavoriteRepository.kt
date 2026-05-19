package com.jisu98.weather.domain.repository

import com.jisu98.weather.domain.model.City

interface FavoriteRepository {
    fun getFavorites(): List<City>
    fun addFavorite(city: City)
    fun removeFavorite(cityId: String)
    fun isFavorite(cityId: String): Boolean
}
