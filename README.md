# HÄS — Quick Transit App

A minimal Kotlin Multiplatform app for teenagers in Berlin.
Shows the next BVG bus/tram/train for preconfigured source→destination pairs.

This was done because daughter is very "just-in-time" and wants to know the next bus or train. Or rather because I liked to dabble with 1) mobile development, 2) Kotlin, 3) Kotlin Multiplatform. Normal BVG app or Google Maps has too many bells and whistles. This thing lets one preconfigure the stop and the destination to one thing that is routinely travelled, like a way to school. Result is a "curated" very quick to view traffic schedule viewing experience that you can have running to the traffic stop while getting your pants on. The time is not from the current location of the user but the stop that the user wants to use because .... oh well, I like it that way.

This thing was done in THREE HOURS. Artificial intelligence is a helluva drug!

```
BOS    🚌 M85    5 min    ↻
Sport  🚊 M13    3 min    ↻
Alex   🚆 S41   12 min    ↻
```

---

## Screenshots

|              Departures               | Routes | Add route — pick stop | Add route — ready | Edit route |
|:-------------------------------------:|:---:|:---:|:---:|:---:|
| ![Departures screen](assets/deps.png) | ![Routes screen](assets/routes.png) | ![Add route — stop picker](assets/addRoute.png) | ![Add route — ready to save](assets/addRoute2.png) | ![Edit route](assets/editRoute.png) |

---

## Architecture

```
┌─────────────────────────────────────────────────┐
│                  shared (KMP)                   │
│                                                 │
│  api/                                           │
│    BvgApiClient.kt   → GET /locations/nearby    │
│                      → GET /locations           │
│                      → GET /journeys            │
│    NominatimClient.kt → address geocoding       │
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
| Geocoding | [Nominatim / OpenStreetMap](https://nominatim.openstreetmap.org) (no key needed) |

---

## API Usage

All requests go directly from the device. **No backend required.**

### Source stop picker — find stops near an address (two steps)

**Step 1:** Geocode the typed address via Nominatim:
```
GET https://nominatim.openstreetmap.org/search
  ?q=Belziger+Str.+35&format=json&countrycodes=de&limit=6
```
Returns lat/lng for the address.

**Step 2:** Find nearby BVG stops at those coordinates:
```
GET https://v6.bvg.transport.rest/locations/nearby
  ?latitude=52.48&longitude=13.35&results=20&distance=1200&stops=true
```

### Destination picker — address only

Same Nominatim geocoding as step 1. The destination is stored as coordinates; the nearest BVG stop is resolved automatically on save (used for journey queries).

### Next journey — main screen data
```
GET https://v6.bvg.transport.rest/journeys
  ?from=900000044201   ← BVG stop ID (source stop)
  &to=900000044678     ← BVG stop ID (nearest to destination)
  &results=3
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
- Android Gradle Plugin 9.0+
- Gradle 9.4+
- JDK 21+
- Xcode 15+ (iOS only)

### Android

```bash
./gradlew :androidApp:assembleDebug
./gradlew :androidApp:installDebug
```

Or run directly from Android Studio with the `androidApp` configuration selected.

### iOS

```bash
# 1. Build the shared framework
./gradlew :shared:linkDebugFrameworkIosSimulatorArm64

# 2. Open iosApp/iosApp.xcodeproj in Xcode and run on simulator
```

### Gradle properties (gradle.properties)

The following properties are set for Windows compatibility and performance:

```properties
org.gradle.jvmargs=-Xmx4g -XX:MaxMetaspaceSize=1g -Djava.io.tmpdir=C:/Users/<you>/AppData/Local/Temp
org.gradle.parallel=true
org.gradle.caching=true
kotlin.native.ignoreDisabledTargets=true
```

> The `java.io.tmpdir` override is needed on Windows to avoid SQLDelight's sqlite-jdbc
> trying to extract a native DLL to `C:\WINDOWS\` (requires admin rights).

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
│       │   │   ├── BvgApiClient.kt        # Ktor HTTP + DTOs
│       │   │   └── NominatimClient.kt     # Address geocoding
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
│   ├── proguard-rules.pro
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

## Route Configuration Flow

1. Tap **+** on the main screen to open the route form
2. **Source stop**: type an address → pick from Nominatim suggestions → pick a nearby BVG stop
3. **Destination**: type an address → pick from Nominatim suggestions (coordinates stored directly)
4. On save, the nearest BVG stop to the destination is resolved automatically for journey queries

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

The BVG REST API is Berlin-specific. For other cities, swap the base URL in `BvgApiClient.kt`:

| City | API base |
|---|---|
| Berlin (BVG) | `https://v6.bvg.transport.rest` |
| Hamburg (HVV) | `https://v6.hvv.transport.rest` |
| München (MVV) | `https://v6.mvv.transport.rest` |
| All Germany (DB) | `https://v6.db.transport.rest` |

All share the same HAFAS REST API interface — no code changes needed beyond the base URL.
Nominatim geocoding works for all German cities without any changes.
