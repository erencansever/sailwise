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

## Caught & corrected

Cases where AI output was wrong or suboptimal, and how it was caught.

| # | Step | What the AI did | How it was caught | Fix |
|---|---|---|---|---|
| 1 | 0 · Setup | Set `compileSdk = 37`, but Compose BOM `2026.12.00` requires compiling against API **37.1+** | `./gradlew assembleDebug` failed with AGP's dependency-metadata check | Added `compileSdkMinor = 2`; AGP downloaded `android-37.2` automatically |
| 2 | 1 · Architecture | Paired the latest Hilt (2.61) with Kotlin 2.5.0 without checking compatibility | `hiltJavaCompileDebug` failed: Hilt's bundled `kotlin-metadata-jvm` only reads metadata up to 2.4 | Pinned `kotlin-metadata-jvm` 2.5.0 on the `ksp` classpath, with a comment explaining why |
| 3 | 1 · Architecture | Followed a lint warning (`ObsoleteSdkInt`) and moved the adaptive icon to `mipmap-anydpi` | Build broke: the icon was dropped from merged resources (`mipmap/ic_launcher not found`) | Reverted to `mipmap-anydpi-v26`; suppressed that one warning for that folder in `lint.xml`, with the reason |
| 4 | 1 · Architecture | Built a custom color scheme but left Material 3's default (purple-tinted) surfaces | Screenshot review on the emulator — the build and tests could not catch it | Added blue-neutral `background` / `surface` / `surfaceContainer` colors |
| 5 | 2 · Data layer | Wrote a "dropped connection" test with MockWebServer's `SocketEffect.CloseSocket` plus a custom `Dispatcher` | The test failed: the app reported `Parsing`, not `Network`. A scratch test showed the effect is applied *after* the request is read, so the server sent an empty `200` — the test was wrong, not the app | Simulate an unreachable server by closing it; added a separate test that pins "empty 200 → Parsing" |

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
