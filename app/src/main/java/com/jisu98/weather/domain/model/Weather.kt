package com.jisu98.weather.domain.model

data class CurrentWeather(
    val temperatureCelsius: Double,
    val relativeHumidity: Int,
    val condition: WeatherCondition,
    val windSpeedKmh: Double,
)
