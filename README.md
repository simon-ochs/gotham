# Gotham

A native Android app (Kotlin) that tracks NYC parking tickets via the NYC Open Data API. Users can register up to 5 vehicles, receive notifications when new tickets appear, and get reminded about unpaid tickets.

<p align="center">
  <img src="assets/store-listing/v1/2.png" width="30%" alt="Home screen listing tracked vehicles and the total amount owed">
  <img src="assets/store-listing/v1/3.png" width="30%" alt="Tickets screen with new tickets highlighted">
  <img src="assets/store-listing/v1/6.png" width="30%" alt="Map of ticket locations">
</p>

## Features

- Track up to 5 vehicles
- Daily background checks
- Push notifications for new tickets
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
