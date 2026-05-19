package com.jisu98.weather.domain.model

data class HourlyForecast(
    val time: String, // ISO format: "2024-01-15T14:00"
    val temperatureCelsius: Double,
    val condition: WeatherCondition,
)
