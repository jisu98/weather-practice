package com.jisu98.weather.presentation.weather

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext

@Composable
fun WeatherScreen(viewModel: WeatherViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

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
                    // TODO: SnackbarHostState 연결
                }
            }
        }
    }

    WeatherContent(
        uiState = uiState,
        onIntent = viewModel::onIntent,
    )
}

@Composable
private fun WeatherContent(
    uiState: WeatherContract.UiState,
    onIntent: (WeatherContract.Intent) -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        when {
            uiState.isLoading -> CircularProgressIndicator()
            uiState.locationPermission == LocationPermissionState.PermanentlyDenied -> {
                // TODO: 권한 영구 거부 안내 UI
            }
            uiState.currentWeather != null -> {
                // TODO: 현재 날씨 / 시간별 / 주간 예보 UI
            }
            uiState.error != null -> {
                Text(
                    text = when (val error = uiState.error) {
                        is WeatherError.NetworkError -> error.message
                        WeatherError.LocationUnavailable -> "위치를 확인할 수 없습니다"
                        is WeatherError.PartialError -> "일부 날씨 정보를 불러오지 못했습니다"
                    },
                )
            }
            else -> {
                // TODO: 초기 상태 — 위치 권한 요청 UI
            }
        }
    }
}
