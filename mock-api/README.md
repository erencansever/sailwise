# Sailwise mock API

Static JSON served by GitHub Pages at **https://erencansever.github.io/sailwise/v1/** and deployed by
[`.github/workflows/mock-api-pages.yml`](../.github/workflows/mock-api-pages.yml) on every push to `main`.

Routes, vessels and prices are fictional sample data.

| Endpoint | Description |
|---|---|
| `GET /v1/routes.json` | Routes with ports, vessel, duration, weekly timetable and lowest price |
| `GET /v1/status.json` | Live status overrides (delays, cancellations) for today's sailings |

## Why a timetable instead of a list of dated sailings?

A static file cannot know what "today" is. Ferry operators publish **weekly timetables**, so the API does the same and the
app generates concrete sailings for any date (`SailingScheduler`). Status entries are keyed by `route_id` + `departure_time`
and apply to that day's sailing.

## Schemas

**Route** — `departures[].days` uses ISO-8601 weekdays (1 = Monday … 7 = Sunday); `time` is local time at the
**origin** port; `price_from.amount_minor` is in the currency's minor unit (cents, kuruş…).

**Port** — every port has its own IANA `time_zone`. Arrival times are shown in the **destination** port's local time,
as on a ticket: Dover 10:00 + 90 min arrives in Calais at 12:30, not 11:30.

**Status** — `status` is `ON_TIME`, `DELAYED` (with `delay_minutes`) or `CANCELLED`; `reason` is optional.
Entries apply only to sailings departing on the **local date of `updated_at`** at the route's origin. The deploy
workflow re-stamps `updated_at` every 6 hours, so the published feed always describes today. (GitHub disables
scheduled workflows after 60 days without repository activity; re-enable it from the Actions tab if that happens.) (The file in the repo keeps
a fixed date: when serving it locally, statuses apply to that date.)
Unknown status values are ignored by the app so the API can evolve without breaking older clients.

A contract test (`MockApiContractTest`) parses these files with the app's real DTOs, so a broken edit fails the build.
