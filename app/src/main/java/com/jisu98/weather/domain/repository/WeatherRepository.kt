package com.jisu98.weather.domain.repository

import com.jisu98.weather.domain.model.CurrentWeather
import com.jisu98.weather.domain.model.DailyForecast
import com.jisu98.weather.domain.model.HourlyForecast

interface WeatherRepository {
    suspend fun getCurrentWeather(lat: Double, lon: Double): Result<CurrentWeather>
    suspend fun getHourlyForecast(lat: Double, lon: Double): Result<List<HourlyForecast>>
    suspend fun getDailyForecast(lat: Double, lon: Double): Result<List<DailyForecast>>
}
