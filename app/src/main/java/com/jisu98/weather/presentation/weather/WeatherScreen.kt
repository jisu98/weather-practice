package com.jisu98.weather.presentation.weather

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.jisu98.weather.domain.model.WeatherCondition

@Composable
fun WeatherScreen(viewModel: WeatherViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.effect.collect { effect ->
            when (effect) {
                WeatherContract.Effect.NavigateToSettings -> {
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                    }
                    context.startActivity(intent)
                }
                is WeatherContract.Effect.ShowSnackbar -> {
                    snackbarHostState.showSnackbar(effect.message)
                }
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { paddingValues ->
        WeatherContent(
            uiState = uiState,
            onIntent = viewModel::onIntent,
            modifier = Modifier.padding(paddingValues),
        )
    }
}

@Composable
private fun WeatherContent(
    uiState: WeatherContract.UiState,
    onIntent: (WeatherContract.Intent) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        val state = when {
            isGranted -> LocationPermissionState.Granted
            activity?.shouldShowRequestPermissionRationale(Manifest.permission.ACCESS_FINE_LOCATION) == true ->
                LocationPermissionState.Denied
            else -> LocationPermissionState.PermanentlyDenied
        }
        onIntent(WeatherContract.Intent.PermissionStateChanged(state))
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        when {
            uiState.isLoading -> CircularProgressIndicator()
            uiState.locationPermission == LocationPermissionState.PermanentlyDenied -> {
                PermissionPermanentlyDeniedContent(
                    onOpenSettings = {
                        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                            data = Uri.fromParts("package", context.packageName, null)
                        }
                        context.startActivity(intent)
                    },
                )
            }
            uiState.currentWeather != null -> {
                WeatherSuccessContent(
                    uiState = uiState,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            uiState.error != null -> {
                ErrorContent(
                    error = uiState.error,
                    onRetry = { onIntent(WeatherContract.Intent.RetryLoad) },
                )
            }
            else -> {
                RequestPermissionContent(
                    onRequest = {
                        permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                    },
                )
            }
        }
    }
}

@Composable
private fun WeatherSuccessContent(
    uiState: WeatherContract.UiState,
    modifier: Modifier = Modifier,
) {
    val current = uiState.currentWeather ?: return

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Column {
                Text(
                    text = uiState.locationName.ifEmpty { "내 위치" },
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                if (uiState.isFromCache) {
                    Text(
                        text = "캐시된 데이터",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        item {
            CurrentWeatherCard(
                temperatureCelsius = current.temperatureCelsius,
                condition = current.condition,
                humidity = current.relativeHumidity,
                windSpeedKmh = current.windSpeedKmh,
            )
        }

        if (uiState.hourlyForecast.isNotEmpty()) {
            item {
                Column {
                    Text(
                        text = "시간별 예보",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(uiState.hourlyForecast) { forecast ->
                            HourlyForecastItem(
                                time = forecast.time.substringAfterLast("T"),
                                temperatureCelsius = forecast.temperatureCelsius,
                                condition = forecast.condition,
                            )
                        }
                    }
                }
            }
        }

        if (uiState.dailyForecast.isNotEmpty()) {
            item {
                Text(
                    text = "주간 예보",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            items(uiState.dailyForecast) { forecast ->
                DailyForecastItem(
                    date = forecast.date.substring(5),
                    maxTemp = forecast.maxTemperatureCelsius,
                    minTemp = forecast.minTemperatureCelsius,
                    condition = forecast.condition,
                )
            }
        }

        uiState.error?.let { error ->
            item {
                Text(
                    text = when (error) {
                        is WeatherError.NetworkError -> error.message
                        WeatherError.LocationUnavailable -> "위치를 확인할 수 없습니다"
                        is WeatherError.PartialError -> "일부 정보를 불러오지 못했습니다"
                    },
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

@Composable
private fun CurrentWeatherCard(
    temperatureCelsius: Double,
    condition: WeatherCondition,
    humidity: Int,
    windSpeedKmh: Double,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = condition.emoji,
                style = MaterialTheme.typography.displayLarge,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "${temperatureCelsius.toInt()}°C",
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Bold,
            )
            Text(
                text = condition.label,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(16.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "습도",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(text = "$humidity%", style = MaterialTheme.typography.bodyMedium)
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "풍속",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(text = "${windSpeedKmh.toInt()} km/h", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun HourlyForecastItem(
    time: String,
    temperatureCelsius: Double,
    condition: WeatherCondition,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(text = time, style = MaterialTheme.typography.bodySmall)
            Text(text = condition.emoji, style = MaterialTheme.typography.titleMedium)
            Text(
                text = "${temperatureCelsius.toInt()}°",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun DailyForecastItem(
    date: String,
    maxTemp: Double,
    minTemp: Double,
    condition: WeatherCondition,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = date,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.width(48.dp),
        )
        Text(
            text = condition.emoji,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.width(32.dp),
        )
        Text(
            text = condition.label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = "${maxTemp.toInt()}° / ${minTemp.toInt()}°",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun RequestPermissionContent(
    onRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(text = "🌤", style = MaterialTheme.typography.displayLarge)
        Text(
            text = "날씨 정보를 보려면\n위치 권한이 필요합니다",
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
        )
        Button(onClick = onRequest) {
            Text(text = "위치 권한 허용")
        }
    }
}

@Composable
private fun PermissionPermanentlyDeniedContent(
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = "위치 권한이 거부되었습니다",
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = "설정에서 위치 권한을 허용해야\n날씨 정보를 볼 수 있습니다",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Button(onClick = onOpenSettings) {
            Text(text = "설정 열기")
        }
    }
}

@Composable
private fun ErrorContent(
    error: WeatherError,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = when (error) {
                is WeatherError.NetworkError -> error.message
                WeatherError.LocationUnavailable -> "위치를 확인할 수 없습니다"
                is WeatherError.PartialError -> "일부 날씨 정보를 불러오지 못했습니다"
            },
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
        )
        TextButton(onClick = onRetry) {
            Text(text = "다시 시도")
        }
    }
}

private val WeatherCondition.emoji: String
    get() = when (this) {
        WeatherCondition.Clear -> "☀️"
        WeatherCondition.PartlyCloudy -> "⛅"
        WeatherCondition.Cloudy -> "🌥"
        WeatherCondition.Overcast -> "☁️"
        WeatherCondition.Drizzle -> "🌦"
        WeatherCondition.Rain -> "🌧"
        WeatherCondition.Snow -> "❄️"
        WeatherCondition.Thunderstorm -> "⛈"
        is WeatherCondition.Unknown -> "🌡"
    }

private val WeatherCondition.label: String
    get() = when (this) {
        WeatherCondition.Clear -> "맑음"
        WeatherCondition.PartlyCloudy -> "구름 조금"
        WeatherCondition.Cloudy -> "구름 많음"
        WeatherCondition.Overcast -> "흐림"
        WeatherCondition.Drizzle -> "이슬비"
        WeatherCondition.Rain -> "비"
        WeatherCondition.Snow -> "눈"
        WeatherCondition.Thunderstorm -> "뇌우"
        is WeatherCondition.Unknown -> "알 수 없음"
    }
