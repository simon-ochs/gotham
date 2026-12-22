# ADR 0001: Ticket location data and map (#19)

Status: Accepted

## Context

- `nc67-uf89` (amounts and status) has no address or coordinates, only `precinct` and `county`.
- `TicketDto.violationLocation` maps to `violation_location`, which does not exist, so it is always null.
- "Parking Violations Issued - Fiscal Year N" datasets have `house_number`, `street_name` and `intersecting_street`, but no amounts, status or lat/lon.
- Join test on one vehicle: 19 of 20 tickets matched on `summons_number`. The miss was the newest ticket, probably not yet published.
- Camera tickets match but carry intersection strings such as `NB MILL AVE @ AVE U`. Street names come in mixed formats (`E 82nd St`, `EAST 81 STREET`).

## Decisions

- **Source of truth:** `nc67-uf89` stays authoritative for amounts and status. Fiscal-year datasets only enrich tickets with an address.
- **Architecture:** On-device with a Room cache. No backend. Enrichment sits behind a repository interface so it can move later. `gotham-data` is parked.
- **Dataset selection:** A hardcoded map of fiscal year to dataset ID (FY2026 `9mwx-gamw`, FY2027 `pvqr-7yc4`), chosen from the ticket issue date (fiscal year runs July to June). Summons numbers are batched with `summons_number in (...)`. Unknown fiscal year leaves the ticket `PENDING`. The map needs an update each July.
- **Geocoding:** NYC Planning Labs GeoSearch via Retrofit, after normalizing street names (`EAST 81 STREET` to `E 81 St`).
- **Schema:** Nullable `address`, `latitude`, `longitude` plus `locationStatus` (`PENDING`, `RESOLVED`, `FAILED`) on the ticket table. Requires a Room migration and a migration test.
- **When it runs:** Inside the existing daily sync worker, only for tickets not yet `RESOLVED`. Unpublished tickets are retried for about 14 days, then marked `FAILED`.
- **Map:** Google Maps Compose. API key in `local.properties`. A list/map toggle on the tickets screen shows the filtered tickets. A pin info window tap opens the existing ticket detail screen, which has a "View on map" action. A "N tickets in view" note shows the count on screen.
- **No fallbacks in v1:** No precinct centroids and no camera-intersection parsing. Tickets that fail to match or geocode have no pin.
- **Measure first:** Debug builds log per-ticket outcomes (address found, geocoded, failed). Fallbacks are added only if the real miss rate justifies them.

## Delivery

- Step 1: Data and enrichment (Room migration, fiscal-year lookup, geocoding, sync integration, tests). Done.
- Step 2: Map UI (Maps Compose, tickets screen toggle, view on map from ticket detail, in-view count). Done.

## Follow-ups

- Marker clustering, or one pin per address, since tickets at the same address currently stack.
- Parse camera intersection strings into cross-street geocode queries, if the logs show it matters.
- Precinct centroid fallback, if the logs show it matters. It would also give #20 an area key.
- Revisit a shared backend if server-side features arrive, such as summons images.
