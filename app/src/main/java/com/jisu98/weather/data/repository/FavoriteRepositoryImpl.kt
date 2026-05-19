package com.jisu98.weather.data.repository

import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.jisu98.weather.domain.model.City
import com.jisu98.weather.domain.repository.FavoriteRepository
import androidx.core.content.edit

// TODO: AppModule에서 @Singleton + @Inject constructor로 연결 (@ApplicationContext로 SharedPreferences 주입)
class FavoriteRepositoryImpl(
    private val prefs: SharedPreferences,
    private val gson: Gson,
) : FavoriteRepository {
    override fun getFavorites(): List<City> {
        val json = prefs.getString(KEY_FAVORITES, null) ?: return emptyList()
        val type = object : TypeToken<List<FavoriteCityDto>>() {}.type

        return gson.fromJson<List<FavoriteCityDto>>(json, type)
            ?.map { it.toDomain() }
            ?: emptyList()
    }

    override fun addFavorite(city: City) {
        val updated = getFavorites() + city

        save(updated)
    }

    override fun removeFavorite(cityId: String) {
        save(getFavorites().filter { it.id != cityId })
    }

    override fun isFavorite(cityId: String): Boolean =
        getFavorites().any { it.id == cityId }

    private fun save(cities: List<City>) {
        val json = gson.toJson(cities.map { it.toDto() })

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
)

private fun FavoriteCityDto.toDomain() = City(
    id = id,
    name = name,
    latitude = latitude,
    longitude = longitude,
    countryCode = countryCode,
)

private fun City.toDto() = FavoriteCityDto(
    id = id,
    name = name,
    latitude = latitude,
    longitude = longitude,
    countryCode = countryCode,
)
