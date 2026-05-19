package com.jisu98.weather.data.repository

import com.jisu98.weather.data.cache.WeatherMemoryCache
import com.jisu98.weather.data.mapper.WmoWeatherMapper
import com.jisu98.weather.data.remote.api.WeatherApiService
import com.jisu98.weather.data.remote.dto.CurrentWeatherResponseDto
import com.jisu98.weather.data.remote.dto.DailyResponseDto
import com.jisu98.weather.data.remote.dto.HourlyResponseDto
import com.jisu98.weather.domain.model.CurrentWeather
import com.jisu98.weather.domain.model.DailyForecast
import com.jisu98.weather.domain.model.HourlyForecast
import com.jisu98.weather.domain.repository.WeatherRepository
import javax.inject.Inject
import javax.inject.Named

class WeatherRepositoryImpl @Inject constructor(
    private val api: WeatherApiService,
    @field:Named("current") private val currentCache: WeatherMemoryCache<CurrentWeather>,
    @field:Named("hourly") private val hourlyCache: WeatherMemoryCache<List<HourlyForecast>>,
    @field:Named("daily") private val dailyCache: WeatherMemoryCache<List<DailyForecast>>,
) : WeatherRepository {
    override suspend fun getCurrentWeather(lat: Double, lon: Double): Result<CurrentWeather> {
        val key = WeatherMemoryCache.cacheKey(lat, lon)

        currentCache.get(key)?.let { return Result.success(it.data) }

        return try {
            val model = api.getCurrentWeather(lat, lon, CURRENT_FIELDS).current.toDomain()

            currentCache.put(key, model)

            Result.success(model)
        } catch (e: Exception) {
            currentCache.getStale(key)
                ?.let { Result.success(it.data) }
                ?: Result.failure(e)
        }
    }

    override suspend fun getHourlyForecast(lat: Double, lon: Double): Result<List<HourlyForecast>> {
        val key = WeatherMemoryCache.cacheKey(lat, lon)

        hourlyCache.get(key)?.let { return Result.success(it.data) }

        return try {
            val model = api.getHourlyForecast(lat, lon, HOURLY_FIELDS, HOURLY_FORECAST_DAYS)
                .hourly
                .toDomain()

            hourlyCache.put(key, model)

            Result.success(model)
        } catch (e: Exception) {
            hourlyCache.getStale(key)
                ?.let { Result.success(it.data) }
                ?: Result.failure(e)
        }
    }

    override suspend fun getDailyForecast(lat: Double, lon: Double): Result<List<DailyForecast>> {
        val key = WeatherMemoryCache.cacheKey(lat, lon)

        dailyCache.get(key)?.let { return Result.success(it.data) }

        return try {
            val model = api.getDailyForecast(lat, lon, DAILY_FIELDS).daily.toDomain()

            dailyCache.put(key, model)

            Result.success(model)
        } catch (e: Exception) {
            dailyCache.getStale(key)
                ?.let { Result.success(it.data) }
                ?: Result.failure(e)
        }
    }

    companion object {
        private const val CURRENT_FIELDS =
            "temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m"
        private const val HOURLY_FIELDS = "temperature_2m,weather_code"
        private const val DAILY_FIELDS = "temperature_2m_max,temperature_2m_min,weather_code"
        private const val HOURLY_FORECAST_DAYS = 1
    }
}

private fun CurrentWeatherResponseDto.CurrentDto.toDomain() = CurrentWeather(
    temperatureCelsius = temperatureCelsius,
    relativeHumidity = relativeHumidity,
    condition = WmoWeatherMapper.map(weatherCode),
    windSpeedKmh = windSpeedKmh,
)

private fun HourlyResponseDto.HourlyDto.toDomain(): List<HourlyForecast> =
    time.indices.map { i ->
        HourlyForecast(
            time = time[i],
            temperatureCelsius = temperatureCelsius[i],
            condition = WmoWeatherMapper.map(weatherCode[i]),
        )
    }

private fun DailyResponseDto.DailyDto.toDomain(): List<DailyForecast> =
    time.indices.map { i ->
        DailyForecast(
            date = time[i],
            maxTemperatureCelsius = maxTemperatureCelsius[i],
            minTemperatureCelsius = minTemperatureCelsius[i],
            condition = WmoWeatherMapper.map(weatherCode[i]),
        )
    }
