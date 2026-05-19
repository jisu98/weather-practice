package com.jisu98.weather.domain.model

data class City(
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val countryCode: String,
)
