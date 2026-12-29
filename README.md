# Gotham

A native Android app (Kotlin) that helps NYC drivers avoid alternate side tickets and keep track of the ones they have. Save where you parked to see when restrictions begin and when tickets are usually written on that block.

<p align="center">
  <img src="assets/store-listing/v1/3.png" width="30%" alt="Tickets screen with new tickets highlighted">
  <img src="assets/store-listing/v1/7.png" width="30%" alt="Sample summons image for a ticket">
  <img src="assets/store-listing/v1/6.png" width="30%" alt="Map of ticket locations">
</p>

## Features

- One vehicle and its parked spot, shown on a map
- Alerts the evening before and shortly before alternate side parking
- Ticket times for your block, from three years of city data
- Alternate side suspensions, including same-day ones
- Daily checks and notifications for new tickets
- Periodic unpaid reminders
- Payment deadline reminders
- Tickets plotted on a map
- Offline support with local caching

## Build

```bash
./gradlew assembleDebug     # Debug build
./gradlew installDebug      # Install on connected device
./gradlew test              # Unit tests
```

The map needs a Google Maps API key (Maps SDK for Android). Add `MAPS_API_KEY=<key>` to `local.properties`.

Release builds (`assembleRelease`) require a local `keystore.properties`.

## License

MIT
