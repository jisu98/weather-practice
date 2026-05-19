package com.jisu98.weather.data.remote.dto

import com.google.gson.annotations.SerializedName

data class CurrentWeatherResponseDto(
    @SerializedName("current") val current: CurrentDto,
) {
    data class CurrentDto(
        @SerializedName("temperature_2m") val temperatureCelsius: Double,
        @SerializedName("relative_humidity_2m") val relativeHumidity: Int,
        @SerializedName("weather_code") val weatherCode: Int,
        @SerializedName("wind_speed_10m") val windSpeedKmh: Double,
    )
}

data class HourlyResponseDto(
    @SerializedName("hourly") val hourly: HourlyDto,
) {
    data class HourlyDto(
        @SerializedName("time") val time: List<String>,
        @SerializedName("temperature_2m") val temperatureCelsius: List<Double>,
        @SerializedName("weather_code") val weatherCode: List<Int>,
    )
}

data class DailyResponseDto(
    @SerializedName("daily") val daily: DailyDto,
) {
    data class DailyDto(
        @SerializedName("time") val time: List<String>,
        @SerializedName("temperature_2m_max") val maxTemperatureCelsius: List<Double>,
        @SerializedName("temperature_2m_min") val minTemperatureCelsius: List<Double>,
        @SerializedName("weather_code") val weatherCode: List<Int>,
    )
}
