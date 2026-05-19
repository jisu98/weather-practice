package com.jisu98.weather.domain.model

sealed class WeatherCondition {
    object Clear : WeatherCondition()
    object PartlyCloudy : WeatherCondition()
    object Cloudy : WeatherCondition()
    object Overcast : WeatherCondition()
    object Drizzle : WeatherCondition()
    object Rain : WeatherCondition()
    object Snow : WeatherCondition()
    object Thunderstorm : WeatherCondition()
    data class Unknown(val wmoCode: Int) : WeatherCondition()
}
