# Sailwise ⛴️

[![Android CI](https://github.com/erencansever/sailwise/actions/workflows/android-ci.yml/badge.svg)](https://github.com/erencansever/sailwise/actions/workflows/android-ci.yml)

A ferry trip companion for Android: browse sailings, follow delays and cancellations, save trips, and keep your boarding pass available **offline**, because there is rarely good signal at sea.

Built with Kotlin and Jetpack Compose, and built **with an AI coding agent**. Every AI contribution went through a pull request, a build, tests, Lint and a look at the running app. The [AI Playbook](docs/ai-playbook.md) records the 20 AI mistakes caught along the way and how.

> Sailwise is an independent personal project. Routes, vessels and prices are fictional sample data. It is not affiliated with, or endorsed by, any ferry operator.

| Delays | Details | My trips | Boarding pass, offline |
|---|---|---|---|
| ![Delayed sailing](docs/screenshots/sailings-delayed.png) | ![Delayed overnight sailing](docs/screenshots/details-delayed-overnight.png) | ![My trips](docs/screenshots/trips.png) | ![Boarding pass](docs/screenshots/boarding-pass.png) |

## Features

- **Sailings** for the next 7 days, with case- and accent-insensitive search (`cesme` finds Çeşme) and a hide-cancelled filter
- **Live status:** delays with the new departure time, cancellations with the reason, when the status was last updated
- **Correct local times:** departures in the origin port's time zone, arrivals in the destination's, the arrival date for overnight crossings
- **Save a trip** with a passenger name and get a booking reference (demo only: no payment, no real reservation)
- **Boarding pass with a QR code** that works in airplane mode, at full screen brightness
- **Offline mode:** the last timetable is cached and the app says how old it is
- Light and dark theme, small screens (320 dp), TalkBack actions, pull-to-refresh, undo

## What this project demonstrates

| Skill | Where to find it |
|---|---|
| Kotlin & Jetpack Compose | All UI in `app/src/main/java/.../ui`, stateful screen + stateless content split |
| Modern architecture (MVVM / MVI) | One immutable `UiState` per screen, user intents as events: [architecture](docs/architecture.md) |
| Android Jetpack & Material Design | Navigation (type-safe routes), Room, Lifecycle, Hilt, Material 3 |
| REST APIs & third-party libraries | Retrofit, OkHttp, kotlinx.serialization, Room, ZXing; a [mock API](mock-api/README.md) on GitHub Pages |
| Unit & UI testing | 63 unit + 20 instrumented tests, accessibility checks, 92% line coverage: [Testing](#testing) |
| Code review & Git workflow | One feature branch and pull request per step, with what changed, how it was verified and how AI was used |
| CI/CD | [`android-ci.yml`](.github/workflows/android-ci.yml) on every PR; [`mock-api-pages.yml`](.github/workflows/mock-api-pages.yml) deploys the API |
| AI-assisted development | [AI Playbook](docs/ai-playbook.md): prompt patterns, verification techniques, 20 caught mistakes |
| Debugging | Reproducing CI's small emulator locally, scratch tests to tell a wrong test from a wrong app, emulator networking (playbook #5, #18, #19, step 3 log) |

## Three stories from the AI Playbook

1. **The bug the tests couldn't see (#9).** The first data model had one time zone per route, so a Dover 10:00 sailing "arrived" in Calais at 11:30 instead of 12:30. All tests passed: they were written with the same wrong assumption. A domain question found it: *which local time does a real ticket print?*
2. **CI as a new device (#19).** The first CI run failed an accessibility check for a 32 dp touch target. Reproducing CI's 320 dp emulator locally revealed that the sailing card broke on small screens: the duration wrapped letter by letter. It was fixed, and all UI tests now run at two screen sizes.
3. **Check the checker.** When the accessibility checks reported *zero* problems, a deliberately broken 10 dp button confirmed they were actually running before the result was trusted.

## Architecture

```mermaid
flowchart LR
    UI["Compose UI<br/>Screen → Content"] -- events --> VM["ViewModels<br/>StateFlow of UiState"]
    VM -- state --> UI
    VM --> REPO(["Repositories<br/>(domain interfaces)"])
    REPO --> NET["Retrofit<br/>mock API on GitHub Pages"]
    REPO --> DB[("Room<br/>cache + trips")]
    REPO --> DOM["Domain<br/>SailingScheduler · SailingSearch"]
```

Nine design decisions, each with the alternative that was rejected, are in [docs/architecture.md](docs/architecture.md).

## Tech stack

| Area | Choice |
|---|---|
| Language | Kotlin 2.5 |
| UI | Jetpack Compose, Material 3 |
| Architecture | MVVM with unidirectional data flow (MVI-style `UiState` and events) |
| Networking | Retrofit, OkHttp, kotlinx.serialization |
| Persistence | Room: API document cache + trips table, exported schema in `app/schemas` |
| Navigation | Navigation Compose with type-safe routes |
| DI | Hilt (KSP), assisted injection for navigation arguments |
| Testing | JUnit, coroutines-test, Turbine, MockWebServer, Compose UI tests, Accessibility Test Framework, Hilt testing, Kover |
| CI | GitHub Actions: unit tests, 85% coverage gate, Lint, R8 release build, instrumented tests on an emulator |
| Build | Gradle Kotlin DSL, version catalog, AGP 9 |

## Getting started

Requirements: Android Studio (latest stable), JDK 17+.

```bash
git clone https://github.com/erencansever/sailwise.git
cd sailwise
./gradlew installDebug          # build and install on a connected device or emulator
```

The app reads its data from https://erencansever.github.io/sailwise/v1/.

## Testing

| Layer | What | Where | Run with |
|---|---|---|---|
| Unit (JVM) | ViewModels, repositories (MockWebServer), scheduler, search, mappers, QR, mock-API contract | `app/src/test` | `./gradlew testDebugUnitTest` |
| Instrumented | Room DAOs on real SQLite; Compose UI tests for every screen with **automatic accessibility checks** | `app/src/androidTest` | `./gradlew connectedDebugAndroidTest` |
| End to end | Real app, navigation and Hilt; repositories replaced via `@TestInstallIn`: book a trip → boarding pass → My trips | `SaveTripJourneyTest` | (same) |
| Coverage | Kover; generated code and composables excluded; build fails below **85%** | `app/build.gradle.kts` | `./gradlew koverHtmlReportDebug koverVerifyDebug` |

Current coverage (unit tests): **92% of lines**, 76% of branches. Domain 99%, data 98%, UI logic (ViewModels, formatting) 85%.
Instrumented tests are verified on a full-size phone and on a 320×640 mdpi screen. Shared fakes live in `app/src/sharedTest`.

### Running against a local mock API

Debug builds can point at a local copy of [`mock-api/`](mock-api/README.md), handy for editing data or testing offline:

```bash
python3 -m http.server 8000 --bind 0.0.0.0 --directory mock-api   # serve the files
adb reverse tcp:8000 tcp:8000                                      # emulator/device localhost:8000 -> your machine
./gradlew installDebug -Psailwise.apiBaseUrl=http://localhost:8000/v1/
```

Cleartext HTTP to `localhost` is allowed in debug builds only (`app/src/debug/res/xml/network_security_config.xml`).

## Roadmap

- [x] **0 · Setup**: Gradle scaffold, Compose, Material 3
- [x] **1 · Architecture**: Hilt, type-safe navigation, theme
- [x] **2 · Data layer**: mock API, Retrofit, domain models, repository
- [x] **3 · Sailings**: list, search, filters, refresh
- [x] **4 · Sailing details**: status, per-port local times, share
- [x] **5 · My trips & offline**: Room cache, saved trips, QR boarding pass
- [x] **6 · Tests**: Compose UI, end-to-end, accessibility, coverage
- [x] **7 · CI**: GitHub Actions on every pull request
- [x] **8 · Documentation**: architecture, AI Playbook
- [ ] **9 · Release**: signed release build, Play internal testing

## License

[MIT](LICENSE)
