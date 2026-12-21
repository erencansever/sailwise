# Architecture

Sailwise follows Android's [recommended app architecture](https://developer.android.com/topic/architecture): a UI layer driven by
immutable state, a data layer behind repository interfaces, and a small, pure-Kotlin domain layer in between.

```mermaid
flowchart TB
    subgraph UI["UI layer: Jetpack Compose"]
        direction LR
        S["Screen (stateful)<br/>collects state"] --> C["Content (stateless)<br/>state in, events out"]
        C -- "SailingsEvent…" --> VM["ViewModel<br/>StateFlow of UiState"]
        VM -- "UiState" --> S
    end
    subgraph Domain["Domain: pure Kotlin"]
        direction LR
        M["Models<br/>Sailing · Route · Port · Trip"]
        SCH["SailingScheduler<br/>timetable → dated sailings"]
        SR["SailingSearch"]
        R1(["SailingsRepository"])
        R2(["TripsRepository"])
    end
    subgraph Data["Data layer"]
        direction LR
        DSR["DefaultSailingsRepository<br/>network first, cache fallback"]
        DTR["DefaultTripsRepository"]
        API["Retrofit<br/>SailwiseApi"]
        DB[("Room<br/>cached_documents · trips")]
    end
    VM --> R1 & R2
    R1 -.implemented by.-> DSR
    R2 -.implemented by.-> DTR
    DSR --> API & DB & SCH
    DTR --> DB
    API --> GH["GitHub Pages<br/>mock-api/v1"]
```

## Decisions

Each decision lists the alternative that was rejected and why.

### 1. One immutable UI state per screen, user actions as events (MVI)
`SailingsViewModel` keeps a private state and **derives** a single `SailingsUiState` from it; the screen sends `SailingsEvent`s.
Filtering is computed from the source data on every change, so the list can never disagree with the search box.
*Rejected:* several independent `StateFlow`s (impossible combinations such as "loading and error" become representable).

### 2. Errors are values
Repositories return `DataResult<T>` = `Success | Failure(DataError.Network | Server(code) | Parsing)`. The compiler forces every
caller to handle failure, and the UI can show a specific message. `safeCall` always rethrows `CancellationException`.
*Rejected:* exceptions across layers (easy to forget; cancellation easily swallowed).

### 3. The API publishes timetables, not dated sailings
A static file cannot know what "today" is, so the mock API publishes weekly timetables, as ferry operators do, plus a status
feed. `SailingScheduler` builds the sailings for any date. Status entries apply only to the feed's own date (bug #13 in the
[AI playbook](ai-playbook.md)).

### 4. Every port has its own time zone
Departures are shown in the origin's local time and arrivals in the destination's, like a printed ticket: Dover 10:00 + 90 min
arrives in Calais at **12:30**. The first version had one zone per route (playbook #9).

### 5. Offline: network first, cache as fallback
Every good response is stored in Room; when the network or server fails, the last stored timetable is used and the UI says
how old it is. *Rejected:* cache-first (stale delay information is worse than a short wait when online).
The timetable is stored as **JSON documents**: it is small, always read as a whole, and its schema belongs to the API.
**Trips** are data the user owns, so they get real columns, an index and observable queries.

### 6. A trip keeps its own copy of the sailing
The boarding pass reads only from Room, so it opens in airplane mode even if the timetable was never cached. A unique index on
`sailing_id` prevents double bookings; booking references avoid ambiguous characters (0/O, 1/I/L).

### 7. Navigation arguments via assisted injection
Type-safe routes are decoded in the NavHost (`toRoute()`) and passed to the ViewModel with Hilt assisted injection.
*Rejected:* `SavedStateHandle.toRoute()` inside the ViewModel (needs Android's `Uri`, so tests would need Robolectric; playbook #10).

### 8. Dependency injection with Hilt, build-type modules
Debug builds add HTTP logging and a network simulator (latency, random failures); release builds add no interceptors.
Tests replace whole modules with `@TestInstallIn`.

### 9. Testing strategy
Many fast JVM tests for logic (ViewModels with fake repositories, MockWebServer for HTTP, a contract test for the mock API),
instrumented tests for what needs Android (Room on real SQLite, Compose UI with accessibility checks), and **one** end-to-end
journey. Coverage is measured on logic only and gated at 85% in CI. See [README › Testing](../README.md#testing).
