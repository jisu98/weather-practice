package com.jisu98.weather.domain.model

data class DailyForecast(
    val date: String, // ISO format: "2024-01-15"
    val maxTemperatureCelsius: Double,
    val minTemperatureCelsius: Double,
    val condition: WeatherCondition,
)
