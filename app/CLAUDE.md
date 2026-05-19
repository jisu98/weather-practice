# CLAUDE.md — Weather App

## 프로젝트 개요

- **앱 이름**: Weather
- **패키지명**: `com.jisu98.weather`


위치 기반 날씨 앱. Clean Architecture + MVI 패턴.
Open-Meteo API 사용 (무료, API 키 불필요).

---

## 기술 스택

| 영역 | 라이브러리 |
|------|-----------|
| 언어 | Kotlin |
| UI | Jetpack Compose |
| 아키텍처 | Clean Architecture + MVI |
| DI | Hilt |
| 비동기 | Coroutines + StateFlow |
| 네트워크 | Retrofit2 + OkHttp |
| 로컬 저장 | SharedPreferences (Room 사용 금지) |
| 테스트 | JUnit4 + MockK + kotlinx-coroutines-test |
| 커버리지 | Jacoco |
| 코드 품질 | ktlint 또는 detekt |

---

## 패키지 구조

```
com.example.weatherapp/
├── di/
│   ├── NetworkModule.kt
│   └── AppModule.kt
├── domain/
│   ├── model/
│   │   ├── Weather.kt
│   │   ├── HourlyForecast.kt
│   │   ├── DailyForecast.kt
│   │   ├── City.kt
│   │   └── WeatherCondition.kt       # WMO 코드 → sealed class
│   ├── repository/
│   │   ├── WeatherRepository.kt      # interface
│   │   ├── CityRepository.kt         # interface
│   │   └── FavoriteRepository.kt     # interface
│   └── usecase/
│       ├── GetWeatherUseCase.kt
│       ├── SearchCityUseCase.kt
│       └── ManageFavoriteUseCase.kt
├── data/
│   ├── remote/
│   │   ├── api/
│   │   │   ├── WeatherApiService.kt
│   │   │   └── GeocodingApiService.kt
│   │   └── dto/
│   │       ├── WeatherResponseDto.kt
│   │       └── GeocodingResponseDto.kt
│   ├── local/
│   │   └── FavoriteLocalDataSource.kt
│   ├── cache/
│   │   └── WeatherMemoryCache.kt
│   ├── mapper/
│   │   └── WmoWeatherMapper.kt
│   └── repository/
│       ├── WeatherRepositoryImpl.kt
│       ├── CityRepositoryImpl.kt
│       └── FavoriteRepositoryImpl.kt
└── presentation/
    ├── weather/
    │   ├── WeatherScreen.kt
    │   ├── WeatherViewModel.kt
    │   └── WeatherContract.kt
    ├── search/
    │   ├── SearchScreen.kt
    │   ├── SearchViewModel.kt
    │   └── SearchContract.kt
    ├── favorite/
    │   ├── FavoriteScreen.kt
    │   ├── FavoriteViewModel.kt
    │   └── FavoriteContract.kt
    └── component/
        ├── WeatherIconMapper.kt
        └── common/                   # 공통 Composable
```

---

## 아키텍처 규칙

### 레이어 의존성 방향
```
Presentation → Domain ← Data
```
- **Domain 레이어는 Android 프레임워크에 의존하지 않는다.** 순수 Kotlin만 사용.
- **Data 레이어는 Domain의 interface를 구현**한다. Hilt로 주입.
- **Presentation 레이어는 Domain UseCase만 호출**한다. Repository를 직접 참조하지 않는다.

### MVI 패턴
각 화면은 `*Contract.kt` 파일에 아래 세 가지를 sealed class로 정의한다:

```kotlin
// 예시: WeatherContract.kt
object WeatherContract {
    sealed interface Intent { ... }
    data class UiState( ... )
    sealed interface Effect { ... }  // 일회성 이벤트 (navigation, toast 등)
}
```

- **Intent** → ViewModel로 들어오는 사용자 액션
- **UiState** → Compose가 구독하는 단일 상태 (StateFlow)
- **Effect** → Navigation, Snackbar 등 일회성 사이드 이펙트 (SharedFlow)

### ViewModel 규칙
- Android 프레임워크 클래스를 직접 import하지 않는다 (`Context`, `LocationManager` 등).
- 위치 권한 상태는 `LocationPermissionState` (sealed class) 형태로만 받는다.
- `viewModelScope` + `Dispatchers.IO`는 UseCase 내부에서 처리, ViewModel은 코루틴 스코프만 관리.

---

## API 명세

Base URL: `https://api.open-meteo.com`
Geocoding Base URL: `https://geocoding-api.open-meteo.com`

### 현재 날씨
```
GET /v1/forecast
  ?latitude={lat}&longitude={lon}
  &current=temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m
```

### 시간별 예보 (24시간)
```
GET /v1/forecast
  ?latitude={lat}&longitude={lon}
  &hourly=temperature_2m,weather_code
  &forecast_days=1
```

### 주간 예보 (7일)
```
GET /v1/forecast
  ?latitude={lat}&longitude={lon}
  &daily=temperature_2m_max,temperature_2m_min,weather_code
```

### 도시 검색
```
GET /v1/search
  ?name={city_name}&count=5&language=ko
```

---

## 핵심 구현 규칙

### 캐시 전략
- 위치: `WeatherRepositoryImpl` 내부 (`WeatherMemoryCache` 주입)
- TTL: 10분
- 캐시 키: `"${lat.roundTo(2)}_${lon.roundTo(2)}"` (소수점 2자리 반올림)
- **네트워크 오류 시**: 만료된 캐시라도 반환 + `UiState.error` 필드에 메시지 세팅

```kotlin
// 캐시 폴백 흐름
suspend fun getWeather(lat: Double, lon: Double): Result<WeatherData> {
    val cached = cache.get(key)
    if (cached != null && !cached.isExpired()) return Result.success(cached.data)
    return try {
        val fresh = api.fetchWeather(lat, lon)
        cache.put(key, fresh)
        Result.success(fresh)
    } catch (e: Exception) {
        val stale = cache.getStale(key)  // 만료 캐시도 반환 가능
        if (stale != null) Result.success(stale.data)  // UiState에 별도 표시
        else Result.failure(e)
    }
}
```

### 3개 API 동시 호출
`GetWeatherUseCase`에서 `async/await`으로 병렬 호출, 부분 성공 허용:

```kotlin
val current = async { weatherRepo.getCurrentWeather(lat, lon) }
val hourly  = async { weatherRepo.getHourlyForecast(lat, lon) }
val daily   = async { weatherRepo.getDailyForecast(lat, lon) }
// 하나 실패해도 나머지는 표시, UiState에 부분 오류 반영
```

### WMO 코드 변환
- `WeatherCondition` sealed class는 **domain/model**에 위치 (Android 의존성 없음)
- 코드 → `WeatherCondition` 매핑은 **data/mapper/WmoWeatherMapper.kt**
- `WeatherCondition` → Compose Icon 매핑은 **presentation/component/WeatherIconMapper.kt**

| 코드 | WeatherCondition |
|------|-----------------|
| 0 | Clear |
| 1, 2, 3 | PartlyCloudy / Cloudy / Overcast |
| 51, 53, 55 | Drizzle |
| 61, 63, 65 | Rain |
| 71, 73, 75 | Snow |
| 95 | Thunderstorm |

### 위치 권한 처리
- 권한 요청 UI: Composable (`rememberPermissionState` — Accompanist or 공식 Activity Result API)
- ViewModel은 `LocationPermissionState`만 받음:
  ```kotlin
  sealed interface LocationPermissionState {
      object Granted : LocationPermissionState
      object Denied : LocationPermissionState
      object PermanentlyDenied : LocationPermissionState
  }
  ```
- 영구 거부 시 → `Effect.NavigateToSettings` 발행 → Composable에서 `Intent.openAppSettings()` 처리

### 즐겨찾기 직렬화
- SharedPreferences에 JSON 문자열로 저장 (`kotlinx.serialization` 또는 `Gson`)
- 키: `"favorite_cities"`
- 스키마 변경 대비: 버전 필드 포함

```kotlin
@Serializable
data class FavoriteCityDto(
    val version: Int = 1,
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val countryCode: String
)
```

### 검색 디바운스
```kotlin
// SearchViewModel
searchQuery
    .debounce(300)
    .filter { it.length >= 2 }
    .flatMapLatest { searchCityUseCase(it) }
    .stateIn(viewModelScope, ...)
```

---

## UiState 모델링

```kotlin
data class WeatherUiState(
    val isLoading: Boolean = false,
    val currentWeather: CurrentWeather? = null,
    val hourlyForecast: List<HourlyForecast> = emptyList(),
    val dailyForecast: List<DailyForecast> = emptyList(),
    val locationName: String = "",
    val lastUpdated: Instant? = null,
    val error: WeatherError? = null,       // null = 에러 없음
    val isFromCache: Boolean = false,      // 캐시 데이터 여부 표시용
    val locationPermission: LocationPermissionState = LocationPermissionState.Granted
)

sealed interface WeatherError {
    data class NetworkError(val message: String) : WeatherError
    object LocationUnavailable : WeatherError
    data class PartialError(val failedSections: List<String>) : WeatherError
}
```

---

## 테스트 규칙

- 커버리지 목표: **domain + presentation 레이어 70% 이상** (Jacoco)
- 테스트 파일 위치: `src/test/` (유닛), `src/androidTest/` (UI — 최소화)
- 테스트 함수명은 영어로 작성한다
- Given-When-Then 구조로 작성한다
- **반드시 테스트해야 할 항목**:
    - [ ] `GetWeatherUseCase` — 캐시 히트 / 미스 / 만료 폴백
    - [ ] `WeatherViewModel` — Intent → UiState 전환 (로딩/성공/실패/캐시)
    - [ ] `SearchViewModel` — 디바운스, 빈 쿼리 무시
    - [ ] `LocationPermissionState` 전환 로직
    - [ ] `WmoWeatherMapper` — 경계값 (0, 95, 미정의 코드)
    - [ ] `ManageFavoriteUseCase` — 추가/삭제/중복 방지

```kotlin
@Test
fun `given valid location, when load weather succeeds, then uiState reflects weather data`() = runTest {
    // given
    val fakeUseCase = mockk<GetWeatherUseCase>()
    coEvery { fakeUseCase(...) } returns Result.success(fakeWeatherData)
    val viewModel = WeatherViewModel(fakeUseCase, ...)

    // when
    viewModel.onIntent(WeatherContract.Intent.LoadWeather(lat, lon))

    // then
    viewModel.uiState.test {
        assertEquals(false, awaitItem().isLoading)
        assertEquals(fakeWeatherData, awaitItem().currentWeather)
    }
}
```

---

## 코드 품질

- **ktlint** 또는 **detekt** 중 하나 이상 적용, 린트 경고 0개 유지
- `./gradlew ktlintCheck` / `./gradlew detekt` 로컬에서 통과 후 커밋
- 커밋 전 `./gradlew test jacocoTestReport` 실행해서 커버리지 확인

---

## 세션 시작 시

작업 지시 전에 반드시 아래 순서로 확인한다:
1. CLAUDE.md 전체를 읽는다
2. 이전 작업에서 TODO로 남긴 항목을 확인한다
3. 불명확한 사항은 구현 전에 질문한다

---

## 결정 로그

설계 결정이 생길 때마다 아래에 한 줄씩 추가한다.
Chat과 Code 양쪽에서 작업할 때 컨텍스트 동기화 기준점으로 사용한다.

<!-- 형식: - YYYY-MM-DD: <결정 내용> (<이유 한 줄>) -->

---

## 작업 방식

- 요청한 범위만 구현한다. 범위 외 파일을 건드려야 할 경우 목록을 먼저 나열하고 확인을 받는다
- 한 단계 완료 후 **반드시 멈추고** 다음 지시를 기다린다
- 파일 생성 전 구현할 파일 목록을 먼저 나열하고 확인을 받는다
- 아직 구현하지 않을 연결부는 TODO 주석으로만 표시한다

```kotlin
// TODO: WeatherRepositoryImpl 구현 후 연결
```

- 코드 블록 시작 시 첫 줄에 빈 줄을 넣지 않는다
- 함수 내 논리적 단계 사이에 빈 줄로 구분한다. 단, 한 줄짜리 단순 반환은 빈 줄 없이 붙여 쓴다
- `return` / `Result.success` / `Result.failure` 등 반환문 앞에는 빈 줄을 넣는다. 단, 함수 전체가 반환문 한 줄인 경우는 제외한다
- 연속된 `val` / `var` 선언은 붙여 쓰고, 마지막 선언 뒤에 빈 줄을 넣는다

---

## 작업 우선순위 (권장 순서)

1. **Domain 레이어** — model, repository interface, usecase (Android 의존성 없으므로 먼저)
2. **Data 레이어** — DTO, Mapper, Cache, RepositoryImpl, DI 모듈
3. **Presentation 레이어** — Contract → ViewModel → Screen 순
4. **테스트** — 각 레이어 구현 직후 작성 (나중에 몰아쓰지 않기)
5. **README.md + DECISIONS.md** — 마지막에 작성

---

## 커밋 컨벤션

형식: `<type>(<scope>): <subject>`

| type | 용도 |
|------|------|
| `feat` | 새 기능 |
| `fix` | 버그 수정 |
| `chore` | 빌드 설정, 의존성, 툴링 등 코드 변경 없는 작업 |
| `refactor` | 기능 변경 없는 코드 구조 개선 |
| `style` | 포맷팅, trailing comma 등 코드 의미 변경 없음 |
| `test` | 테스트 추가/수정 |
| `docs` | 문서 수정 |
| `perf` | 성능 개선 |

- subject는 소문자로 시작, 마침표 없음
- 현재형 동사로 작성 (`added` ❌ → `add` ✅)
- scope는 레이어나 기능 단위 (`search`, `favorite`, `domain`, `di` 등)
- 한 커밋은 한 가지 변경만
- 작업 완료 후 커밋하지 않고, 추천 커밋명만 안내

---

## 주의사항

- `WeatherMemoryCache`는 **싱글턴**으로 Hilt에 바인딩 (`@Singleton`)
- `SharedPreferences`는 `Context`가 필요하므로 Hilt `@ApplicationContext`로 주입
- Compose `LaunchedEffect`에서 `Effect`(일회성 이벤트) 수집
- `coroutineScope.async` 병렬 호출 시 예외 전파 주의 → `supervisorScope` 사용
- 좌표 소수점 반올림 시 `kotlin.math.round` 대신 `BigDecimal` 사용 (부동소수점 오차 방지)