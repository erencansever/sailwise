# Sailwise

[![Android CI](https://github.com/erencansever/sailwise/actions/workflows/android-ci.yml/badge.svg)](https://github.com/erencansever/sailwise/actions/workflows/android-ci.yml)
![Kotlin](https://img.shields.io/badge/Kotlin-2.5-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![Min SDK](https://img.shields.io/badge/minSdk-26-3DDC84?logo=android&logoColor=white)
![Coverage](https://img.shields.io/badge/coverage-92%25-success)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

Sailwise is an Android app for ferry passengers. It shows upcoming sailings with live delay and cancellation status, lets passengers save trips, and keeps their boarding passes available offline.

The project is written in Kotlin with Jetpack Compose and follows Android's recommended architecture: a Compose UI driven by immutable state, ViewModels, repositories, and an offline-first data layer built on Retrofit and Room. It is fully tested, with unit tests, Compose UI tests and an end-to-end test, and every change runs through CI.

> Sailwise is an independent portfolio project. Routes, vessels and fares are fictional sample data, served by a [mock API](mock-api/README.md).

<p align="center">
  <img src="docs/screenshots/sailings-delayed.png" width="200" alt="Sailings list with a delayed sailing">
  <img src="docs/screenshots/details-delayed-overnight.png" width="200" alt="Sailing details with an overnight arrival">
  <img src="docs/screenshots/trips.png" width="200" alt="My trips">
  <img src="docs/screenshots/boarding-pass.png" width="200" alt="Boarding pass with a QR code">
</p>

## Contents

- [Features](#features)
- [Tech stack](#tech-stack)
- [Architecture](#architecture)
- [Testing](#testing)
- [Engineering practices](#engineering-practices)
- [Getting started](#getting-started)
- [Project structure](#project-structure)
- [Documentation](#documentation)

## Features

- **Sailings:** the timetable for the next seven days, with search by port, city or vessel (case- and accent-insensitive) and a filter for cancelled sailings.
- **Live status:** delays with the expected departure time, cancellations with their reason, and the time of the last status update.
- **Local times:** departures in the origin port's time zone and arrivals in the destination's, including the arrival date for overnight crossings.
- **Saved trips:** passengers save a sailing under their name and receive a booking reference. Upcoming and past trips are listed separately, with swipe-to-delete and undo.
- **Offline boarding pass:** a QR code generated on the device, available without a connection, shown at full screen brightness.
- **Offline mode:** the last successful timetable is cached, and the app shows its age when the network is unavailable.
- **Quality:** light and dark themes, support for small screens (320 dp), TalkBack actions, and localized date, time and currency formatting.

## Tech stack

| Area | Libraries and tools |
|---|---|
| Language | Kotlin 2.5, Coroutines, Flow |
| UI | Jetpack Compose, Material 3, Navigation Compose (type-safe routes) |
| Architecture | MVVM with unidirectional data flow (MVI-style state and events), Hilt |
| Networking | Retrofit, OkHttp, kotlinx.serialization |
| Persistence | Room (exported schema), offline-first repository |
| Other | ZXing (QR codes), `java.time` |
| Testing | JUnit 4, kotlinx-coroutines-test, Turbine, MockWebServer, Compose UI Test, Accessibility Test Framework, Hilt testing, Kover |
| Build and CI | Gradle Kotlin DSL, version catalog, AGP 9, R8, GitHub Actions |

## Architecture

The app follows the [guide to app architecture](https://developer.android.com/topic/architecture) with three layers.

```mermaid
flowchart LR
    UI["UI<br/>Compose screens"] -- events --> VM["ViewModels<br/>StateFlow of UiState"]
    VM -- state --> UI
    VM --> REPO(["Repository interfaces"])
    REPO --> NET["Remote<br/>Retrofit"]
    REPO --> DB[("Local<br/>Room")]
    REPO --> DOM["Domain logic<br/>scheduling, search"]
```

- **UI layer.** Each screen has a stateful entry point that collects state with `collectAsStateWithLifecycle`, and a stateless composable that renders a single immutable `UiState` and reports user actions as events. This makes every screen previewable and testable in isolation.
- **Domain layer.** Pure Kotlin models and logic, with no Android dependencies. `SailingScheduler` turns weekly timetables into dated sailings and applies live status updates.
- **Data layer.** Repositories return `DataResult` values instead of throwing, so the UI can show a specific message for each error type. Sailings are fetched network-first, with the last successful response cached in Room as a fallback. Saved trips are stored only in Room and exposed as `Flow`s, so the UI updates as soon as the data changes.
- **Dependency injection.** Hilt, with assisted injection for navigation arguments and build-type-specific modules (HTTP logging and a network simulator in debug builds only).

The key design decisions, and the alternatives that were considered, are described in [docs/architecture.md](docs/architecture.md).

## Testing

| Level | Scope | Location |
|---|---|---|
| Unit | ViewModels with fake repositories, repositories against MockWebServer, domain logic, mappers, QR encoding, and a contract test for the mock API | `app/src/test` |
| Instrumented | Room DAOs on SQLite; Compose UI tests for every screen, with automatic accessibility checks | `app/src/androidTest` |
| End-to-end | The full app with real navigation and Hilt wiring, and test doubles injected via `@TestInstallIn` | `SaveTripJourneyTest` |

- 63 unit tests and 20 instrumented tests.
- 92% line coverage of application logic, measured with Kover. CI fails the build if coverage drops below 85%.
- UI tests are verified on a full-size phone and on a 320 × 640 dp screen.

```bash
./gradlew testDebugUnitTest            # unit tests
./gradlew connectedDebugAndroidTest    # instrumented tests (emulator or device)
./gradlew koverHtmlReportDebug         # coverage report: app/build/reports/kover/htmlDebug
```

## Engineering practices

- **Code review.** Each feature was developed on its own branch and merged through a pull request. Every pull request describes the change, how it was verified, and any trade-offs.
- **Continuous integration.** [GitHub Actions](.github/workflows/android-ci.yml) runs unit tests, the coverage gate, Android Lint and an R8 release build on every pull request, and runs the instrumented tests on an Android emulator in parallel. A [second workflow](.github/workflows/mock-api-pages.yml) deploys the mock API to GitHub Pages.
- **Static analysis.** Android Lint runs with zero warnings.
- **AI-assisted development.** The project was built with an AI coding assistant. All AI-generated code went through the same review, tests, Lint and manual checks as any other change. The [AI development log](docs/ai-playbook.md) records the prompting practices used, how AI output was verified, and the 20 issues found in AI-generated code before it was merged, along with how each one was caught.

## Getting started

**Requirements:** Android Studio (latest stable) and JDK 17 or later.

```bash
git clone https://github.com/erencansever/sailwise.git
cd sailwise
./gradlew installDebug
```

The app loads its data from `https://erencansever.github.io/sailwise/v1/`. To work offline, or to change the sample data, debug builds can use a local copy of the API:

```bash
python3 -m http.server 8000 --bind 0.0.0.0 --directory mock-api
adb reverse tcp:8000 tcp:8000
./gradlew installDebug -Psailwise.apiBaseUrl=http://localhost:8000/v1/
```

## Project structure

```
app/src/main/java/dev/erencansever/sailwise/
├── data/
│   ├── local/        Room database, DAOs and entities
│   ├── remote/       Retrofit API and DTOs
│   ├── mapper/       DTO → domain mapping
│   ├── repository/   Repository implementations
│   └── di/           Network, database and data bindings
├── domain/
│   ├── model/        Sailing, Route, Port, Trip, …
│   ├── repository/   Repository interfaces
│   ├── schedule/     Timetable → dated sailings
│   └── search/       Search and filtering
└── ui/
    ├── sailings/     Sailings list
    ├── details/      Sailing details and saving a trip
    ├── trips/        My trips
    ├── boardingpass/ Boarding pass with QR code
    ├── navigation/   Type-safe routes and NavHost
    └── theme/        Material 3 theme
mock-api/             Static JSON API, deployed to GitHub Pages
```

## Documentation

- [Architecture and design decisions](docs/architecture.md)
- [AI development log](docs/ai-playbook.md)
- [Mock API reference](mock-api/README.md)

## License

Released under the [MIT License](LICENSE).
