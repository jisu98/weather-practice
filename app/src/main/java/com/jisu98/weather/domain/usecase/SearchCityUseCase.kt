package com.jisu98.weather.domain.usecase

import com.jisu98.weather.domain.model.City
import com.jisu98.weather.domain.repository.CityRepository

class SearchCityUseCase(private val cityRepository: CityRepository) {
    suspend operator fun invoke(name: String): Result<List<City>> =
        cityRepository.searchCities(name)
}
