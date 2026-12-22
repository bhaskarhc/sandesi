# sandesi

<p align="center"><img src="docs/assets/logo.svg" width="120" alt="Sandesi logo: a message bubble with a check mark"></p>

Sandesi is a native Android app (Kotlin, Jetpack Compose) that replaces the default SMS app and
turns payment messages from SMS and Gmail into reminders: a rent confirmation SMS automatically
marks the matching reminder as paid. Everything is processed on the device.

<p align="center">
  <img src="docs/assets/screenshot-messages-light.png" width="240" alt="Messages tab, light theme">
  <img src="docs/assets/screenshot-payments-light.png" width="240" alt="Payments tab, light theme">
  <img src="docs/assets/screenshot-payments-dark.png" width="240" alt="Payments tab, dark theme">
</p>

The logo is a message bubble (the *sandesam*) with a saffron check (the payment completed), on the app's indigo gradient.
The source is `docs/assets/logo.svg`; `play-store-icon-512.png` is the 512 px render for the Play listing.

- Plan and architecture: [`docs/ARCHITECTURE-PHASE1.md`](docs/ARCHITECTURE-PHASE1.md)
- Task progress: [`docs/TRACKER.md`](docs/TRACKER.md)
- Gmail setup: [`docs/SETUP-GMAIL.md`](docs/SETUP-GMAIL.md)

## Build and test

```
cd sandesi-app
./gradlew :app:assembleDebug      # debug APK
./gradlew :domain:test :app:testDebugUnitTest
./gradlew :app:connectedDebugAndroidTest   # needs an emulator or device
```

Modules: `:domain` (pure Kotlin business logic, no Android) and `:app` (UI, Android components, data layer).
