# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

HÄS is a Kotlin Multiplatform (KMP) transit app for Berlin showing real-time next departures for saved route pairs (home → school) using the free BVG REST v6 API. It targets Android (Jetpack Compose) and iOS (SwiftUI).

## Build & Run Commands

### Android
```bash
# Build debug APK
./gradlew :androidApp:assembleDebug

# Install on connected device
./gradlew :androidApp:installDebug

# Build shared module only
./gradlew :shared:build
```

### iOS
Open `iosApp/iosApp.xcodeproj` in Xcode and run. The shared KMP framework is built automatically via the Gradle build phase.

### Common Gradle Tasks
```bash
# Clean build
./gradlew clean

# Generate SQLDelight queries/types
./gradlew :shared:generateCommonMainHasDatabaseInterface

# Check all modules compile
./gradlew build
```

> Prerequisites: JDK 17, Android Studio Iguana (or newer), Xcode 15 (for iOS builds).
> If `gradlew` is missing, generate the wrapper once with `gradle wrapper` (requires a system-installed Gradle, e.g. via SDKMAN: `sdk install gradle`).

## Architecture

The app uses a layered architecture inside the `shared` KMP module, consumed by platform-specific UIs.

```
shared/commonMain/
├── api/         BvgApiClient.kt — Ktor HTTP client; calls BVG REST v6
├── data/        RouteRepository.kt (SQLDelight CRUD), DepartureRepository.kt (60s polling)
├── domain/      Models.kt — Route, Stop, Departure, LineProduct
├── presentation/ MainViewModel.kt, AdminViewModel.kt — StateFlow-based state
└── Di.kt        Koin module wiring all layers together
```

**Data flow:**
1. `MainViewModel` loads routes from `RouteRepository` (SQLDelight)
2. `DepartureRepository.startAutoRefresh()` polls BVG API every 60 seconds per route
3. Results flow through `StateFlow<Map<routeId, DepartureState>>` to the UI
4. `DepartureState` is a sealed interface: `Loading | Success | Empty | Error`

**Platform modules** (`androidMain` / `iosMain`) only provide:
- SQLDelight database drivers
- `PlatformDateTime` (ISO 8601 parsing via `java.time` on Android, `NSDate` on iOS)

**Dependency injection** uses Koin. The shared Koin module is in `Di.kt`; Android initializes it in `HasApplication`, iOS in a `HasApp.init()` call.

## Key Technologies

| Concern | Library |
|---------|---------|
| HTTP | Ktor 2.3 (multiplatform) |
| Local DB | SQLDelight 2.0 (`HasDatabase.sq` schema) |
| DI | Koin 3.5 |
| Reactive state | Kotlin StateFlow + coroutines |
| Android UI | Jetpack Compose + Material3 |
| iOS UI | SwiftUI + SKIE (bridges StateFlow → AsyncStream) |
| Transit data | BVG REST v6 (`https://v6.bvg.transport.rest`) — no API key needed |

## SQLDelight

The schema and queries live in `shared/src/commonMain/sqldelight/com/has/data/db/HasDatabase.sq`. After editing `.sq` files, regenerate the Kotlin types:
```bash
./gradlew :shared:generateCommonMainHasDatabaseInterface
```

## Adding a New City

The BVG client is Berlin-specific. To support another city, replace the base URL in `BvgApiClient.kt` with a compatible HAFAS REST endpoint (Hamburg, Munich, Deutsche Bahn national all use the same interface).