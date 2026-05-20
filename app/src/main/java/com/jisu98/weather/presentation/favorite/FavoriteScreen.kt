package com.jisu98.weather.presentation.favorite

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.jisu98.weather.domain.model.City

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoriteScreen(
    viewModel: FavoriteViewModel,
    onNavigateToWeather: (City) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is FavoriteContract.Effect.NavigateToWeather -> onNavigateToWeather(effect.city)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("즐겨찾기") })
        },
    ) { paddingValues ->
        FavoriteContent(
            uiState = uiState,
            onIntent = viewModel::onIntent,
            modifier = Modifier.padding(paddingValues),
        )
    }
}

@Composable
private fun FavoriteContent(
    uiState: FavoriteContract.UiState,
    onIntent: (FavoriteContract.Intent) -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        uiState.error != null -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(text = uiState.error)
            }
        }
        uiState.favorites.isEmpty() -> {
            Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "즐겨찾기한 도시가 없습니다",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        else -> {
            LazyColumn(modifier = modifier.fillMaxSize()) {
                items(uiState.favorites, key = { it.id }) { city ->
                    FavoriteCityItem(
                        city = city,
                        onClick = { onIntent(FavoriteContract.Intent.CitySelected(city)) },
                        onRemove = { onIntent(FavoriteContract.Intent.RemoveFavorite(city.id)) },
                    )
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun FavoriteCityItem(
    city: City,
    onClick: () -> Unit,
    onRemove: () -> Unit,
) {
    ListItem(
        headlineContent = { Text(city.name) },
        supportingContent = { Text(city.countryCode) },
        trailingContent = {
            TextButton(onClick = onRemove) {
                Text("삭제")
            }
        },
        modifier = Modifier.clickable(onClick = onClick),
    )
}
