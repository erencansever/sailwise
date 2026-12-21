# Sailwise ⛴️

[![Android CI](https://github.com/erencansever/sailwise/actions/workflows/android-ci.yml/badge.svg)](https://github.com/erencansever/sailwise/actions/workflows/android-ci.yml)

A ferry trip companion for Android: browse routes and sailings, follow delays in real time, save trips, and keep your boarding pass available **offline** — because there is rarely good signal at sea.

Built with Kotlin and Jetpack Compose as a portfolio project, with a strong focus on **AI-assisted development done responsibly**: every AI contribution is reviewed, verified and documented in the [AI Playbook](docs/ai-playbook.md).

> Sailwise is an independent personal project. It is not affiliated with, or endorsed by, any ferry operator.

## What this project demonstrates

| Skill | Where to find it |
|---|---|
| Kotlin & Jetpack Compose | All UI — `app/src/main/java/.../ui` |
| Modern architecture (MVVM / MVI) | `SailingsViewModel`: events in (`SailingsEvent`), one immutable `SailingsUiState` out |
| Android Jetpack & Material Design | Navigation, Room, Lifecycle, Hilt, Material 3 |
| REST APIs & third-party libraries | Retrofit, OkHttp, kotlinx.serialization, Room, ZXing |
| Unit & UI testing | 63 unit + 20 instrumented tests, 92% line coverage — see [Testing](#testing) |
| Code review & Git workflow | One feature branch + pull request per step |
| CI/CD | [`android-ci.yml`](.github/workflows/android-ci.yml) on every PR; [`mock-api-pages.yml`](.github/workflows/mock-api-pages.yml) deploys the API |
| AI-assisted development | [AI Playbook](docs/ai-playbook.md): prompts, model comparison, AI mistakes caught in review |
| Debugging & profiling | Notes in the AI Playbook and PRs — *Step 8* |

## Status

🚧 Early development — see the roadmap below.

## Tech stack

| Area | Choice |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose, Material 3 |
| Architecture | MVVM with unidirectional data flow (MVI-style `UiState`) |
| Networking | Retrofit + OkHttp + kotlinx.serialization, [static mock API](mock-api/README.md) on GitHub Pages |
| Persistence | Room: API document cache + trips table, exported schema (`app/schemas`) |
| Navigation | Navigation Compose (type-safe routes) |
| DI | Hilt (KSP) |
| Testing | JUnit, coroutines-test, Turbine, MockWebServer, contract tests, Room instrumented tests, Compose UI tests with accessibility checks, Hilt end-to-end test, Kover |
| CI | GitHub Actions: unit tests, 85% coverage gate, lint, release build, instrumented tests on an emulator |
| Build | Gradle Kotlin DSL, version catalog |

## Roadmap

- [x] **0 · Setup** — Gradle scaffold, Compose, Material 3 theme
- [x] **1 · Architecture** — packages, Hilt, Navigation, theme
- [x] **2 · Data layer** — mock API, Retrofit, DTO → domain mapping, repository
- [x] **3 · Sailings** — route & sailing list, search and filters
- [x] **4 · Sailing details** — delay/cancellation status, loading/error/empty states
- [x] **5 · My trips & offline** — Room cache, offline-first repository, QR boarding pass
- [x] **6 · Tests** — unit tests and Compose UI tests
- [x] **7 · CI** — build, test and lint on every pull request
- [ ] **8 · AI Playbook & docs** — screenshots, architecture diagram
- [ ] **9 · Release** — signed release build, Play internal testing

## Screenshots

| Delays | Cancellations | Dark theme | Errors |
|---|---|---|---|
| ![Delayed sailing](docs/screenshots/sailings-delayed.png) | ![Cancelled sailing](docs/screenshots/sailings-cancelled.png) | ![Dark theme](docs/screenshots/sailings-dark.png) | ![Error state](docs/screenshots/sailings-error.png) |

| My trips | Boarding pass (works offline) | Offline mode |
|---|---|---|
| ![My trips](docs/screenshots/trips.png) | ![Boarding pass](docs/screenshots/boarding-pass.png) | ![Offline banner](docs/screenshots/offline.png) |

| Details: cancelled | Details: delayed, overnight |
|---|---|
| ![Cancelled details](docs/screenshots/details-cancelled.png) | ![Delayed overnight details](docs/screenshots/details-delayed-overnight.png) |

## Getting started

Requirements: Android Studio (latest stable), JDK 17+.

```bash
git clone https://github.com/erencansever/sailwise.git
cd sailwise
./gradlew assembleDebug        # build
./gradlew testDebugUnitTest    # unit tests
```

## Testing

| Layer | What | Where | Run with |
|---|---|---|---|
| Unit (JVM) | ViewModels, repositories (MockWebServer), scheduler, search, mappers, QR, mock-API contract | `app/src/test` | `./gradlew testDebugUnitTest` |
| Instrumented | Room DAOs on real SQLite; Compose UI tests for every screen with **automatic accessibility checks** | `app/src/androidTest` | `./gradlew connectedDebugAndroidTest` |
| End to end | Real app + navigation + Hilt; repositories replaced via `@TestInstallIn` — book a trip → boarding pass → My trips | `SaveTripJourneyTest` | (same) |
| Coverage | Kover, generated code and composables excluded; build fails below **85%** | `app/build.gradle.kts` | `./gradlew koverHtmlReportDebug koverVerifyDebug` |

Current coverage (unit tests): **92% of lines**, 76% of branches. Domain 99%, data 98%, UI logic (ViewModels, formatting) 85%.
Shared fakes live in `app/src/sharedTest` and are used by both test source sets.

### Running against a local mock API

Debug builds can point at a local copy of [`mock-api/`](mock-api/README.md), handy for editing data or testing offline:

```bash
python3 -m http.server 8000 --bind 0.0.0.0 --directory mock-api   # serve the files
adb reverse tcp:8000 tcp:8000                                      # emulator/device localhost:8000 -> your machine
./gradlew installDebug -Psailwise.apiBaseUrl=http://localhost:8000/v1/
```

Cleartext HTTP to `localhost` is allowed in debug builds only (`app/src/debug/res/xml/network_security_config.xml`).

## License

[MIT](LICENSE)
