package com.jisu98.weather.domain.usecase

import com.jisu98.weather.domain.model.CurrentWeather
import com.jisu98.weather.domain.model.DailyForecast
import com.jisu98.weather.domain.model.HourlyForecast
import com.jisu98.weather.domain.repository.WeatherRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.supervisorScope

data class WeatherResult(
    val currentWeather: Result<CurrentWeather>,
    val hourlyForecast: Result<List<HourlyForecast>>,
    val dailyForecast: Result<List<DailyForecast>>,
)

class GetWeatherUseCase(private val weatherRepository: WeatherRepository) {
    suspend operator fun invoke(lat: Double, lon: Double): WeatherResult = supervisorScope {
        val current = async { weatherRepository.getCurrentWeather(lat, lon) }
        val hourly = async { weatherRepository.getHourlyForecast(lat, lon) }
        val daily = async { weatherRepository.getDailyForecast(lat, lon) }
        WeatherResult(
            currentWeather = current.await(),
            hourlyForecast = hourly.await(),
            dailyForecast = daily.await(),
        )
    }
}
