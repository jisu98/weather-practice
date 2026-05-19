package com.jisu98.weather.di

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.jisu98.weather.data.cache.WeatherMemoryCache
import com.jisu98.weather.data.repository.CityRepositoryImpl
import com.jisu98.weather.data.repository.FavoriteRepositoryImpl
import com.jisu98.weather.data.repository.WeatherRepositoryImpl
import com.jisu98.weather.domain.model.CurrentWeather
import com.jisu98.weather.domain.model.DailyForecast
import com.jisu98.weather.domain.model.HourlyForecast
import com.jisu98.weather.domain.repository.CityRepository
import com.jisu98.weather.domain.repository.FavoriteRepository
import com.jisu98.weather.domain.repository.WeatherRepository
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class AppModule {
    @Binds
    @Singleton
    abstract fun bindWeatherRepository(impl: WeatherRepositoryImpl): WeatherRepository

    @Binds
    @Singleton
    abstract fun bindCityRepository(impl: CityRepositoryImpl): CityRepository

    @Binds
    @Singleton
    abstract fun bindFavoriteRepository(impl: FavoriteRepositoryImpl): FavoriteRepository

    companion object {
        @Provides
        @Singleton
        fun provideGson(): Gson = Gson()

        @Provides
        @Singleton
        fun provideSharedPreferences(@ApplicationContext context: Context): SharedPreferences =
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        @Provides
        @Singleton
        @Named("current")
        fun provideCurrentWeatherCache(): WeatherMemoryCache<CurrentWeather> = WeatherMemoryCache()

        @Provides
        @Singleton
        @Named("hourly")
        fun provideHourlyForecastCache(): WeatherMemoryCache<List<HourlyForecast>> =
            WeatherMemoryCache()

        @Provides
        @Singleton
        @Named("daily")
        fun provideDailyForecastCache(): WeatherMemoryCache<List<DailyForecast>> =
            WeatherMemoryCache()

        private const val PREFS_NAME = "weather_prefs"
    }
}
