package com.jisu98.weather.presentation.search

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.jisu98.weather.domain.model.City

@Composable
fun SearchScreen(
    viewModel: SearchViewModel,
    onNavigateToWeather: (City) -> Unit,
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                is SearchContract.Effect.NavigateToWeather -> onNavigateToWeather(effect.city)
            }
        }
    }

    SearchContent(
        uiState = uiState,
        onIntent = viewModel::onIntent,
    )
}

@Composable
private fun SearchContent(
    uiState: SearchContract.UiState,
    onIntent: (SearchContract.Intent) -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = uiState.query,
            onValueChange = { onIntent(SearchContract.Intent.QueryChanged(it)) },
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            placeholder = { Text("도시 이름을 입력하세요") },
            trailingIcon = {
                if (uiState.query.isNotEmpty()) {
                    TextButton(onClick = { onIntent(SearchContract.Intent.ClearQuery) }) {
                        Text("✕")
                    }
                }
            },
            singleLine = true,
        )

        when {
            uiState.isLoading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }

            uiState.error != null -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(text = uiState.error)
                }
            }

            else -> {
                LazyColumn {
                    items(uiState.results, key = { it.id }) { city ->
                        CityItem(
                            city = city,
                            isFavorite = city.id in uiState.favorites,
                            onClick = { onIntent(SearchContract.Intent.CitySelected(city)) },
                            onToggleFavorite = { onIntent(SearchContract.Intent.ToggleFavorite(city)) },
                        )
                        HorizontalDivider()
                    }
                }
            }
        }
    }
}

@Composable
private fun CityItem(
    city: City,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    ListItem(
        headlineContent = { Text(city.name) },
        supportingContent = { Text(city.countryCode) },
        trailingContent = {
            TextButton(onClick = onToggleFavorite) {
                Text(if (isFavorite) "★" else "☆")
            }
        },
        modifier = Modifier.clickable(onClick = onClick),
    )
}
