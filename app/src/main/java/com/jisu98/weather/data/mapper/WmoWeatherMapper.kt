package com.jisu98.weather.data.mapper

import com.jisu98.weather.domain.model.WeatherCondition

object WmoWeatherMapper {
    fun map(wmoCode: Int): WeatherCondition = when (wmoCode) {
        0 -> WeatherCondition.Clear
        1 -> WeatherCondition.PartlyCloudy
        2 -> WeatherCondition.Cloudy
        3 -> WeatherCondition.Overcast
        51, 53, 55 -> WeatherCondition.Drizzle
        61, 63, 65 -> WeatherCondition.Rain
        71, 73, 75 -> WeatherCondition.Snow
        95 -> WeatherCondition.Thunderstorm
        else -> WeatherCondition.Unknown(wmoCode)
    }
}
