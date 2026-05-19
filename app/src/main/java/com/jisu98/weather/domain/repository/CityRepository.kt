package com.jisu98.weather.domain.repository

import com.jisu98.weather.domain.model.City

interface CityRepository {
    suspend fun searchCities(name: String): Result<List<City>>
}
