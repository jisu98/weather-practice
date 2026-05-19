package com.jisu98.weather.data.repository

import com.jisu98.weather.data.remote.api.GeocodingApiService
import com.jisu98.weather.data.remote.dto.GeocodingResponseDto
import com.jisu98.weather.domain.model.City
import com.jisu98.weather.domain.repository.CityRepository

// TODO: AppModule에서 @Singleton + @Inject constructor로 연결
class CityRepositoryImpl(
    private val api: GeocodingApiService,
) : CityRepository {
    override suspend fun searchCities(name: String): Result<List<City>> = try {
        val cities = api.searchCities(name, count = SEARCH_COUNT, language = SEARCH_LANGUAGE)
            .results
            ?.map { it.toDomain() }
            ?: emptyList()

        Result.success(cities)
    } catch (e: Exception) {
        Result.failure(e)
    }

    companion object {
        private const val SEARCH_COUNT = 5
        private const val SEARCH_LANGUAGE = "ko"
    }
}

private fun GeocodingResponseDto.GeocodingResultDto.toDomain() = City(
    id = id.toString(),
    name = name,
    latitude = latitude,
    longitude = longitude,
    countryCode = countryCode,
)
