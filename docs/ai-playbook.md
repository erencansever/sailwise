# AI Playbook

How AI tools are used in Sailwise — what works, what doesn't, and how every AI contribution is verified before it lands in `main`.

## Principles

1. **AI drafts, I decide.** AI output is a proposal. Nothing is merged until I have read it, understood it and can explain it.
2. **Verify with tools, not trust.** Every change must compile, pass tests and lint. "It looks right" is not verification.
3. **Give context, constraints and examples.** Most bad AI output comes from a vague prompt.
4. **Log the misses.** When AI gets something wrong, it is recorded below — those entries are the most useful part of this document.

## Tools used

| Tool | Used for |
|---|---|
| Claude (Anthropic) | Project scaffolding, code generation, refactoring, test drafting, docs |

*More tools and a side-by-side model comparison are added in Step 8.*

## Prompt patterns that work

*Filled in as the project progresses.*

## Verification techniques that work

- **Canary tests for test tooling.** When Compose accessibility checks found *zero* problems, a deliberately broken 10 dp button proved the checks were actually running (`TouchTargetSizeCheck` fired). A silent safety net is only trustworthy once you've seen it catch something.
- **Scratch tests** to settle "is the code or the test wrong?" before changing app code (#5).
- **Domain questions** ("what does a real ticket show?") found the two bugs no test could (#9, #13).

## Caught & corrected

Cases where AI output was wrong or suboptimal, and how it was caught.

| # | Step | What the AI did | How it was caught | Fix |
|---|---|---|---|---|
| 1 | 0 · Setup | Set `compileSdk = 37`, but Compose BOM `2026.12.00` requires compiling against API **37.1+** | `./gradlew assembleDebug` failed with AGP's dependency-metadata check | Added `compileSdkMinor = 2`; AGP downloaded `android-37.2` automatically |
| 2 | 1 · Architecture | Paired the latest Hilt (2.61) with Kotlin 2.5.0 without checking compatibility | `hiltJavaCompileDebug` failed: Hilt's bundled `kotlin-metadata-jvm` only reads metadata up to 2.4 | Pinned `kotlin-metadata-jvm` 2.5.0 on the `ksp` classpath, with a comment explaining why |
| 3 | 1 · Architecture | Followed a lint warning (`ObsoleteSdkInt`) and moved the adaptive icon to `mipmap-anydpi` | Build broke: the icon was dropped from merged resources (`mipmap/ic_launcher not found`) | Reverted to `mipmap-anydpi-v26`; suppressed that one warning for that folder in `lint.xml`, with the reason |
| 4 | 1 · Architecture | Built a custom color scheme but left Material 3's default (purple-tinted) surfaces | Screenshot review on the emulator — the build and tests could not catch it | Added blue-neutral `background` / `surface` / `surfaceContainer` colors |
| 5 | 2 · Data layer | Wrote a "dropped connection" test with MockWebServer's `SocketEffect.CloseSocket` plus a custom `Dispatcher` | The test failed: the app reported `Parsing`, not `Network`. A scratch test showed the effect is applied *after* the request is read, so the server sent an empty `200` — the test was wrong, not the app | Simulate an unreachable server by closing it; added a separate test that pins "empty 200 → Parsing" |
| 6 | 3 · Sailings | Read `Locale.getDefault()` inside composables | Android Lint `NonObservableLocale` (error) | `currentLocale()` reads `LocalConfiguration`, so the UI recomposes when the user changes language |
| 7 | 3 · Sailings | Set only some Material 3 color roles: cards (`surfaceContainerLow`) and dark-theme chips/badges (`secondaryContainer`) fell back to purple defaults | Screenshot review, light and dark — **same class of bug as #4** | Defined the full surface-container scale and dark secondary containers. Takeaway: when theming, define *every* role a component might use |
| 8 | 3 · Sailings | "No matches" message suggested "show cancelled sailings" even when none were hidden | Manual testing on the emulator | Message now depends on the filter state |
| 9 | 2 · Data layer (found in 4) | Modelled one time zone per **route**, so arrivals were shown in the origin's zone: Dover 10:00 + 90 min showed 11:30 instead of 12:30 in Calais | Designing the details screen ("which local time is this?"), not a test — the tests encoded the same wrong assumption | Time zone moved to each **port**; arrivals use the destination's zone; regression test added. The mock API changed in place because nothing is released yet — a public API would need a new version or both fields during migration |
| 10 | 4 · Details | Read navigation arguments with `SavedStateHandle.toRoute()` inside the ViewModel | Unit tests crashed: `toRoute()` needs Android's `Uri` | Decode the route in the NavHost and pass it with **Hilt assisted injection**; the ViewModel is now plain Kotlin and tested without Robolectric |
| 11 | 4 · Details | Overnight crossings showed only the arrival *time* on the details screen | Emulator check of Copenhagen → Oslo (17 h) | Arrival date shown when it differs from the departure date |
| 12 | 5 · Trips & offline | Added `kotlinx-coroutines-test` 1.11 while the app silently resolved coroutines **1.9** through AndroidX | Unit tests passed; **instrumented** tests crashed with `NoSuchMethodError` (app and test APK disagreed) | `kotlinx-coroutines-bom` for app, unit-test and instrumented-test classpaths |
| 13 | 2 · Data layer (found in 5) | Status entries were keyed by route + time only, so today's 18:30 delay also appeared on **every future** 18:30 sailing | Booking tomorrow's sailing on the emulator showed "Status updated" on a day the feed doesn't describe | Statuses apply only to sailings on the local date of `updated_at`; the Pages workflow re-stamps `updated_at` daily so the demo feed stays "today" |
| 14 | 5 · Trips & offline | Undo snackbar used the default short duration (4 s) | Manual test: the undo button was gone before I could reach it | `SnackbarDuration.Long` for snackbars with an action |
| 15 | 6 · Tests | Used APIs that are deprecated in the project's versions (`java.srcDir` in AGP 9, `createComposeRule` v1) — older patterns from training data | Compiler warnings, and with built-in Kotlin the shared test sources were not even compiled | Migrated to `kotlin.directories` and `junit4.v2` rules. Treat warnings as review comments |
| 16 | 6 · Tests | A Compose test drove a text field with a frozen state, so the field reset and emitted an extra `QueryChanged("")` | The test failed; reasoning about controlled inputs showed the test, not the app, was wrong | The test hosts state and applies `QueryChanged` like the ViewModel |
| 17 | 6 · Tests | Picked Kover 0.9.9 as "latest" by reading the *last* entries of Maven metadata, which is in publish order, not version order (0.9.10 and 0.9.11 existed) | Android Lint `NewerVersionAvailable` | Updated to 0.9.11; version lookups should sort semantically or simply trust Lint's check |
| 18 | 7 · CI | A UI test assumed every card fits on screen (`assertIsDisplayed` on the 3rd card) | CI's emulator (320×640, mdpi) is smaller than the local one | Scroll the list (by test tag) to each item before asserting; reproduced CI's screen locally with `adb shell wm size/density` |
| 19 | 3 · Sailings (found in 7) | The sailing card was designed and reviewed only on a large phone: on a 320 dp screen the duration wrapped letter by letter, port names overlapped, times clipped, and the search hint wrapped to two lines | CI's accessibility check flagged a 32 dp touch target on the small screen; reproducing it locally revealed the broken layout ([before](screenshots/narrow-before.png) / [after](screenshots/narrow-after.png)) | Equal-weight time columns, non-wrapping duration, ellipsized port names and hint, `TextAutoSize` for times. All tests now run at two screen sizes |

## Log

### Step 0 · Setup
- **AI:** Looked up the latest stable versions (AGP, Kotlin, Compose BOM, AndroidX) from Google Maven and Maven Central instead of relying on its training data, then generated the Gradle scaffold, version catalog, theme and welcome screen.
- **Verification:** `./gradlew assembleDebug testDebugUnitTest` passes.
- **Lesson:** Library versions in an AI's training data go stale quickly — ask it to check the live repositories, then confirm with a real build.

### Step 1 · Architecture
- **AI:** Added Hilt (KSP), type-safe Navigation Compose with a bottom bar, a stateless/stateful screen split, `UiState` sealed interfaces, an injectable IO dispatcher, a maritime theme and an adaptive launcher icon.
- **Verification:** `assembleDebug`, `testDebugUnitTest` and `lintDebug` (0 issues) pass; the app was installed on an API 37 emulator and both tabs were checked by screenshot.
- **Lessons:**
  - "Latest version of everything" is not a compatibility guarantee — annotation processors lag behind the Kotlin compiler.
  - Linters are advice, not ground truth. A warning fix that breaks the build gets reverted and documented, not forced.
  - Visual bugs need visual review: always look at the running app, not only at a green build.

### Step 2 · Data layer
- **AI:** Designed the mock API (weekly timetable + live status feed instead of dated sailings, so a static file never goes stale), DTOs, mappers, `DataResult`/`DataError`, `SailingScheduler`, the repository and Hilt modules, plus a debug-only network simulator.
- **Verification:** 21 unit tests (scheduler, mappers, repository with MockWebServer, contract test against `mock-api/`), `assembleDebug`, `assembleRelease` (R8) and `lintDebug` (0 issues).
- **Lessons:**
  - A failing test is a question, not a verdict: first prove whether the *code* or the *test* is wrong. A 10-line scratch test answered it in a minute.
  - Ask the AI to check its own assumptions about library behaviour (here: when a MockWebServer socket effect fires) instead of trusting the API name.

### Step 3 · Sailings screen
- **AI:** MVI-style `SailingsViewModel` (events in, one immutable state out), date chips, accent-insensitive search, hide-cancelled filter, pull-to-refresh, status badges, error/empty states, and a debug option to run against a local copy of the mock API.
- **Verification:** 36 unit tests (incl. a race-condition test: a slow response for an old date must never overwrite a newer selection), `lintDebug` 0 issues, release build, and manual checks on the emulator in light and dark mode: delayed, cancelled, empty, no-match, error and retry.
- **Lessons:**
  - Lint knows Compose pitfalls that compile fine. Treat its errors as review comments from a specialist.
  - Two theming bugs of the same kind (#4, #7) mean the *prompt* was the problem: "use a maritime palette" is vague; "define every Material 3 color role, light and dark" is not.
  - Debugging the dev setup counts too: the local server listened on IPv6 only and the emulator's `10.0.2.2` route was blocked; `adb reverse` + `localhost` is the robust option and is now documented.

### Step 4 · Sailing details
- **AI:** Details screen (status, journey with per-port local times, vessel, fares), share sheet, type-safe navigation with assisted injection, `statusUpdatedAt` from the status feed, and the per-port time zone fix.
- **Verification:** 42 unit tests (new: cross-time-zone arrival, details ViewModel, `getSailing`), `lintDebug` 0 issues, release build, emulator checks: cancelled, delayed + overnight, share text, back navigation keeps the search.
- **Lessons:**
  - The most valuable bug this step was in *old* code, and tests didn't catch it because they shared the AI's wrong mental model. Domain review ("what time is shown on a real ticket?") found it.
  - When a library makes code hard to test, change the design rather than adding heavier test tooling.

### Step 5 · Trips & offline
- **AI:** Room database (document cache + trips table with embedded ports and a unique index), network-first repository with cache fallback, booking flow with collision-safe references, My trips (upcoming/past, live status, swipe-to-delete with undo and an accessibility action), offline QR boarding pass, exported Room schema.
- **Verification:** 61 unit tests, **5 instrumented Room tests on the emulator**, lint 0 issues; manual run against the live API: book, boarding pass, airplane mode (cached sailings with an offline banner, boarding pass still opens), delete + undo.
- **Lessons:**
  - Different test layers catch different bugs: #12 was invisible to unit tests, #13 was invisible to all tests because the tests encoded the same assumption — again a domain question found it.
  - Run the real app in the real conditions (airplane mode) instead of trusting that "offline-first" code works.

### Step 6 · Tests
- **AI:** Compose UI tests for every screen, an end-to-end Hilt test with fake repositories (`@TestInstallIn`), automatic accessibility checks, shared test fixtures, Kover coverage with exclusions and an 85% gate.
- **Verification:** 63 unit tests + 20 instrumented tests on the API 37 emulator; coverage 92% lines (domain 99%, data 98%, UI logic 85%).
- **Lessons:**
  - Coverage numbers need curation: the first report (81%) mixed generated code and DI wiring with real logic, and also hid a real gap (`BoardingPassViewModel` had no tests).
  - Test the *contract* of a stateless composable (state in, events out) with a realistic state holder.

### Step 7 · CI
- **AI:** GitHub Actions with two parallel jobs (JVM checks with an 85% coverage gate, lint and R8 release build; instrumented tests on an API 35 emulator), job summary, artifacts, README badge.
- **Verification:** the PR itself. The first runs failed for three different reasons, each worth knowing:
  1. A **transient** plugin resolution error on the runner (the artifact exists on Maven Central and the Plugin Portal; a re-run passed). Don't "fix" flaky infrastructure by changing code.
  2. A UI test that depended on screen size (#18).
  3. A real layout bug on small screens (#19) — the most valuable result of adding CI.
- **Lessons:**
  - CI is not just "running the same tests elsewhere": a different device is a new test case.
  - When CI fails and local passes, reproduce CI's conditions locally before changing anything.
