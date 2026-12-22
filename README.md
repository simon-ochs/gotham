# Gotham

Gotham is a native Android app (Kotlin) that tracks NYC parking tickets via the NYC Open Data API. Users can register up to 5 vehicles, receive notifications when new tickets appear, and get reminded about unpaid tickets.

## Features

- Track up to 5 vehicles
- Daily background checks at 8am
- Push notifications for new tickets
- Periodic unpaid reminders
- Payment deadline reminders
- Map of ticket locations, from the tickets screen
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
