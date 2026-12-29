# ADR 0001: Alternate side assistant

Status: Accepted. Replaces the ticket location map ADR.

Gotham helps people with a car in New York City avoid alternate side tickets and spend less time sitting in the car. You save where you parked, and the app tells you the posted window and when tickets have usually been written on that block. Everything runs on the phone from public city data. Terms are in `GLOSSARY.md`.

## Decisions

- **Ticket window from the block's own history:** Built from three years of code 21 tickets near the parked spot, for the same weekday. It runs from the low percentile of each day's first ticket to the high percentile of each day's last ticket.
- **Risk level:** 5%, 10% or 20% at each end, default 5%. The app calls these "Careful", "Balanced" and "Relaxed", and gives the numbers in fine print.
- **Thin history:** With fewer than 10 ticketed days for that weekday, show only the posted window.
- **Honest limits:** Always show when the posted window starts. The full posted hours are one tap away, in the details. The data only covers days when a ticket was written, so the app never calls a time safe.
- **When unsure, alert:** Only a confirmed alternate side suspension silences an alert, and a slow network never delays one.
- **Suspensions:** The city's yearly calendar, plus 311's undocumented same-day feed for snow days. If you would have had to move, you are told about the suspension and its reason.
- **Alerts:** Two, both configurable: 8 PM the night before, and 30 minutes before the posted start. Both show the ticket window.
- **One vehicle, one parked spot:** Supporting several vehicles added steps everywhere for few people. A vehicle is required. The spot stays until deleted or replaced, because many people sit in the car or return to the same block. The user always picks the side, since GPS cannot tell reliably.
- **Listed signs only:** Rules come from the city's sign data (`nfid-uabd`). Blocks without listed signs are not supported.
- **The app opens on Parking:** It shows the parked spot on a map and answers "do I need to move?". There is no Home tab.
- **Ticket map:** Only a map view of the user's own tickets. `nc67-uf89` stays authoritative for amounts and status. Addresses come from the fiscal-year datasets, joined on `summons_number`, then geocoded with GeoSearch.

## Evidence

Measured on 150 recently ticketed addresses, using three years of history to predict September to November 2026:

| Risk at each end | Ticket before the window | Ticket after the window |
|---|---|---|
| 5% | 5% | 7% |
| 10% | 10% | 11% |
| 20% | 19% | 21% |

- Going from one to three years raised the block-weekdays with 10 or more tickets from 51% to 81%. Accuracy barely changed.
- 241 of 438 block-weekdays had 10 or more ticketed days. Real coverage will be lower, since the sample favors ticketed blocks.

## Considered options

- **Backend or precomputed data:** Would help thin blocks and allow fixes without an app update, but adds a pipeline to maintain. Revisit if thin blocks prove a real problem.
- **Officer route map:** Rejected. In five precincts, officers ticketed two blocks in their usual order only 63 to 76% of the time (50% is chance), and the data runs about a month behind.
- **Map of where to park:** Out of scope.
- **Typing in rules from a sign:** Rejected.

## Consequences

- Fiscal-year dataset IDs are hardcoded and need an app update each July.
- The 311 feed can change without notice. If it fails, alerts still fire.
- The privacy policy must cover location, since coordinates are sent to GeoSearch.
