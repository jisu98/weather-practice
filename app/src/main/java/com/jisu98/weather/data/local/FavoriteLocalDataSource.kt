package com.jisu98.weather.data.local

import android.content.SharedPreferences
import androidx.core.content.edit
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.jisu98.weather.domain.model.City
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class FavoriteLocalDataSource @Inject constructor(
    private val prefs: SharedPreferences,
    private val gson: Gson,
) {
    fun getFavorites(): List<City> {
        val json = prefs.getString(KEY_FAVORITES, null) ?: return emptyList()
        val type = object : TypeToken<List<FavoriteCityDto>>() {}.type

        return gson.fromJson<List<FavoriteCityDto>>(json, type)
            ?.map { it.toDomain() }
            ?: emptyList()
    }

    fun saveFavorites(cities: List<City>) {
        val json = gson.toJson(cities.map { FavoriteCityDto.fromDomain(it) })

        prefs.edit { putString(KEY_FAVORITES, json) }
    }

    companion object {
        private const val KEY_FAVORITES = "favorite_cities"
    }
}

private data class FavoriteCityDto(
    val version: Int = 1,
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val countryCode: String,
) {
    fun toDomain() = City(
        id = id,
        name = name,
        latitude = latitude,
        longitude = longitude,
        countryCode = countryCode,
    )

    companion object {
        fun fromDomain(city: City) = FavoriteCityDto(
            id = city.id,
            name = city.name,
            latitude = city.latitude,
            longitude = city.longitude,
            countryCode = city.countryCode,
        )
    }
}
