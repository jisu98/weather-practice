package com.jisu98.weather.data.cache

import java.math.BigDecimal
import java.math.RoundingMode

class WeatherMemoryCache<T> {
    private val store = mutableMapOf<String, CacheEntry<T>>()

    fun get(key: String): CacheEntry<T>? = store[key]?.takeIf { !it.isExpired() }

    fun getStale(key: String): CacheEntry<T>? = store[key]

    fun put(key: String, data: T) {
        store[key] = CacheEntry(data)
    }

    companion object {
        fun cacheKey(lat: Double, lon: Double): String {
            val roundedLat = BigDecimal(lat).setScale(2, RoundingMode.HALF_UP)
            val roundedLon = BigDecimal(lon).setScale(2, RoundingMode.HALF_UP)
            return "${roundedLat}_${roundedLon}"
        }
    }
}

data class CacheEntry<T>(
    val data: T,
    private val cachedAt: Long = System.currentTimeMillis(),
) {
    fun isExpired(): Boolean = System.currentTimeMillis() - cachedAt > TTL_MILLIS

    companion object {
        private const val TTL_MILLIS = 10 * 60 * 1000L
    }
}
