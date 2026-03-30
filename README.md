# HÄS — Quick Transit App

A minimal Kotlin Multiplatform app for teenagers in Berlin.
Shows the next BVG bus/tram/train for preconfigured source→destination pairs.

```
BOS    🚌 M85    5 min    ↻
Sport  🚊 M13    3 min    ↻
Alex   🚆 S41   12 min    ↻
```

---

## Architecture

```
┌─────────────────────────────────────────────────┐
│                  shared (KMP)                   │
│                                                 │
│  api/          BvgApiClient (Ktor)              │
│    BvgApiClient.kt   → GET /stops/nearby        │
│                      → GET /locations           │
│                      → GET /journeys            │
│                                                 │
│  data/         Repositories + SQLDelight DB     │
│    RouteRepository.kt    persist saved routes   │
│    DepartureRepository.kt  fetch + auto-poll    │
│                                                 │
│  domain/       Pure Kotlin data classes         │
│    Models.kt   Route, Stop, Departure, etc.     │
│                                                 │
│  presentation/ Shared ViewModels (StateFlow)    │
│    MainViewModel.kt    departures list          │
│    AdminViewModel.kt   route CRUD               │
└────────────────┬────────────────────────────────┘
                 │
       ┌─────────┴──────────┐
       ▼                    ▼
  androidApp             iosApp
  (Jetpack Compose)      (SwiftUI + SKIE)
```

## Tech Stack

| Concern | Library |
|---|---|
| HTTP client | [Ktor](https://ktor.io/) 2.3 |
| Local storage | [SQLDelight](https://cashapp.github.io/sqldelight/) 2.0 |
| DI | [Koin](https://insert-koin.io/) 3.5 |
| Reactive state | Kotlin `StateFlow` / coroutines |
| Android UI | Jetpack Compose + Material3 |
| iOS UI | SwiftUI |
| iOS StateFlow bridge | [SKIE](https://skie.touchlab.co/) |
| Transit data | [BVG REST v6](https://v6.bvg.transport.rest) (no key needed) |

---

## BVG REST API — Key Endpoints

All requests go directly from the device. **No backend required.**

### Find stops near GPS location (source stop picker)
```
GET https://v6.bvg.transport.rest/stops/nearby
  ?latitude=52.468&longitude=13.322&results=8
```

### Search stop/place by name (destination picker)
```
GET https://v6.bvg.transport.rest/locations
  ?query=Berthold-Otto-Schule&results=5&stops=true
```

### Next journey between two stops (main screen data)
```
GET https://v6.bvg.transport.rest/journeys
  ?from=900000044201   ← BVG stop ID for Albertstr.
  &to=900000044678     ← BVG stop ID for destination
  &results=1
```

Response → `journeys[0].legs[0]` contains:
- `departure` — realtime ISO datetime
- `plannedDeparture` — scheduled ISO datetime  
- `line.name` — e.g. `"M85"`
- `line.product` — `"bus"` / `"suburban"` / `"subway"` / `"tram"`
- `direction` — headsign string

---

## Project Setup

### Prerequisites

- Android Studio Iguana or later (with KMP plugin)
- Xcode 15+
- JDK 17+

### Android

```bash
# Clone and open in Android Studio
# Run :androidApp on emulator or device
./gradlew :androidApp:installDebug
```

### iOS

```bash
# 1. Build the shared framework first
./gradlew :shared:linkDebugFrameworkIosSimulatorArm64

# 2. Install SKIE plugin in shared/build.gradle.kts:
#    id("co.touchlab.skie") version "0.8.4"

# 3. Open iosApp/iosApp.xcodeproj in Xcode
# 4. Run on simulator
```

### Add SKIE for iOS (StateFlow → AsyncStream)

In `shared/build.gradle.kts`, add:
```kotlin
plugins {
    // ... existing plugins ...
    id("co.touchlab.skie") version "0.8.4"
}
```

In `gradle/libs.versions.toml`:
```toml
[plugins]
skie = { id = "co.touchlab.skie", version = "0.8.4" }
```

---

## Project Structure

```
has-app/
├── gradle/
│   └── libs.versions.toml          # Version catalog
├── shared/
│   ├── build.gradle.kts
│   └── src/
│       ├── commonMain/kotlin/com/has/
│       │   ├── api/
│       │   │   └── BvgApiClient.kt        # Ktor HTTP + DTOs
│       │   ├── data/
│       │   │   ├── RouteRepository.kt     # SQLDelight CRUD
│       │   │   └── DepartureRepository.kt # Live polling
│       │   ├── domain/
│       │   │   └── Models.kt              # Route, Stop, Departure
│       │   ├── presentation/
│       │   │   ├── MainViewModel.kt       # Departures screen VM
│       │   │   └── AdminViewModel.kt      # Route management VM
│       │   └── Di.kt                      # Koin shared module
│       ├── androidMain/kotlin/com/has/
│       │   ├── PlatformDateTime.kt        # java.time ISO parsing
│       │   └── PlatformDi.kt              # Android SQLDelight driver
│       ├── iosMain/kotlin/com/has/
│       │   ├── PlatformDateTime.kt        # NSDate ISO parsing
│       │   ├── PlatformDi.kt              # Native SQLDelight driver
│       │   └── KoinHelper.kt              # initKoin() for Swift
│       └── commonMain/sqldelight/
│           └── com/has/data/db/
│               └── HasDatabase.sq         # SQL schema + queries
├── androidApp/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── kotlin/com/has/android/
│       │   ├── MainActivity.kt            # Entry point + nav
│       │   ├── HasApplication.kt          # Koin init
│       │   ├── theme/Theme.kt             # Dark departure-board theme
│       │   └── ui/
│       │       ├── components/Components.kt  # LineChip, ArrivalBadge, etc.
│       │       ├── main/MainScreen.kt        # Departures list
│       │       └── admin/AdminScreen.kt      # Route CRUD + form sheet
│       ├── AndroidManifest.xml
│       └── res/values/themes.xml
└── iosApp/
    └── iosApp/
        └── ContentView.swift              # SwiftUI screens + VM wrappers
```

---

## Auto-refresh Logic

- `DepartureRepository.startAutoRefresh()` launches a coroutine that:
  1. Calls `BvgApiClient.nextDeparture()` for every route
  2. Updates `StateFlow<Map<Long, DepartureState>>`
  3. `delay(60_000)` and repeats
- User can trigger immediate refresh per-row or all-at-once
- `DepartureState` is a sealed interface: `Loading | Success | Empty | Error`

---

## Adding More Cities

The BVG REST API is Berlin-specific. For other cities, swap the base URL:

| City | API base |
|---|---|
| Berlin (BVG) | `https://v6.bvg.transport.rest` |
| Hamburg (HVV) | `https://v6.hvv.transport.rest` |
| München (MVV) | `https://v6.mvv.transport.rest` |
| All Germany (DB) | `https://v6.db.transport.rest` |

All share the same HAFAS REST API interface — no code changes needed beyond the base URL.
