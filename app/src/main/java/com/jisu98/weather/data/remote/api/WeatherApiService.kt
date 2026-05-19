package com.jisu98.weather.data.remote.api

import com.jisu98.weather.data.remote.dto.CurrentWeatherResponseDto
import com.jisu98.weather.data.remote.dto.DailyResponseDto
import com.jisu98.weather.data.remote.dto.HourlyResponseDto
import retrofit2.http.GET
import retrofit2.http.Query

interface WeatherApiService {
    @GET("v1/forecast")
    suspend fun getCurrentWeather(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String,
    ): CurrentWeatherResponseDto

    @GET("v1/forecast")
    suspend fun getHourlyForecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("hourly") hourly: String,
        @Query("forecast_days") forecastDays: Int,
    ): HourlyResponseDto

    @GET("v1/forecast")
    suspend fun getDailyForecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("daily") daily: String,
    ): DailyResponseDto
}
