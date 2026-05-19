package com.jisu98.weather.presentation.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jisu98.weather.domain.model.City
import com.jisu98.weather.domain.usecase.ManageFavoriteUseCase
import com.jisu98.weather.domain.usecase.SearchCityUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SearchViewModel @Inject constructor(
    private val searchCityUseCase: SearchCityUseCase,
    private val manageFavoriteUseCase: ManageFavoriteUseCase,
) : ViewModel() {
    private val _uiState = MutableStateFlow(SearchContract.UiState())
    val uiState: StateFlow<SearchContract.UiState> = _uiState.asStateFlow()

    private val _effect = MutableSharedFlow<SearchContract.Effect>()
    val effect: SharedFlow<SearchContract.Effect> = _effect.asSharedFlow()

    private val _queryFlow = MutableStateFlow("")

    init {
        observeQuery()
        loadFavorites()
    }

    fun onIntent(intent: SearchContract.Intent) {
        when (intent) {
            is SearchContract.Intent.QueryChanged -> onQueryChanged(intent.query)
            is SearchContract.Intent.ClearQuery -> clearQuery()
            is SearchContract.Intent.CitySelected -> onCitySelected(intent.city)
            is SearchContract.Intent.ToggleFavorite -> toggleFavorite(intent.city)
        }
    }

    private fun onQueryChanged(query: String) {
        _queryFlow.value = query
        _uiState.update { it.copy(query = query) }

        if (query.length < 2) {
            _uiState.update { it.copy(results = emptyList(), isLoading = false, error = null) }
        }
    }

    private fun clearQuery() {
        _queryFlow.value = ""
        _uiState.update { it.copy(query = "", results = emptyList(), isLoading = false, error = null) }
    }

    private fun onCitySelected(city: City) {
        viewModelScope.launch { _effect.emit(SearchContract.Effect.NavigateToWeather(city)) }
    }

    private fun toggleFavorite(city: City) {
        if (manageFavoriteUseCase.isFavorite(city.id)) {
            manageFavoriteUseCase.removeFavorite(city.id)
        } else {
            manageFavoriteUseCase.addFavorite(city)
        }

        loadFavorites()
    }

    private fun loadFavorites() {
        val favoriteIds = manageFavoriteUseCase.getFavorites().map { it.id }.toSet()

        _uiState.update { it.copy(favorites = favoriteIds) }
    }

    @OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
    private fun observeQuery() {
        _queryFlow
            .debounce(300L)
            .filter { it.length >= 2 }
            .mapLatest { query ->
                _uiState.update { it.copy(isLoading = true, error = null) }
                searchCityUseCase(query)
            }
            .onEach { result ->
                _uiState.update { state ->
                    state.copy(
                        isLoading = false,
                        results = result.getOrElse { emptyList() },
                        error = if (result.isFailure) "검색 결과를 불러올 수 없습니다" else null,
                    )
                }
            }
            .launchIn(viewModelScope)
    }
}
