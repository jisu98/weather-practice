package com.jisu98.weather.presentation.favorite

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jisu98.weather.domain.model.City
import com.jisu98.weather.domain.usecase.ManageFavoriteUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class FavoriteViewModel @Inject constructor(
    private val manageFavoriteUseCase: ManageFavoriteUseCase,
) : ViewModel() {
    private val _uiState = MutableStateFlow(FavoriteContract.UiState())
    val uiState: StateFlow<FavoriteContract.UiState> = _uiState.asStateFlow()

    private val _effect = MutableSharedFlow<FavoriteContract.Effect>()
    val effect: SharedFlow<FavoriteContract.Effect> = _effect.asSharedFlow()

    init {
        loadFavorites()
    }

    fun onIntent(intent: FavoriteContract.Intent) {
        when (intent) {
            FavoriteContract.Intent.LoadFavorites -> loadFavorites()
            is FavoriteContract.Intent.RemoveFavorite -> removeFavorite(intent.cityId)
            is FavoriteContract.Intent.CitySelected -> selectCity(intent.city)
        }
    }

    private fun loadFavorites() {
        val favorites = manageFavoriteUseCase.getFavorites()

        _uiState.update { it.copy(favorites = favorites, error = null) }
    }

    private fun removeFavorite(cityId: String) {
        manageFavoriteUseCase.removeFavorite(cityId)
        loadFavorites()
    }

    private fun selectCity(city: City) {
        viewModelScope.launch { _effect.emit(FavoriteContract.Effect.NavigateToWeather(city)) }
    }
}
