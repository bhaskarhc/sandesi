# sandesi

Sandesi is a native Android app (Kotlin, Jetpack Compose) that replaces the default SMS app and
turns payment messages from SMS and Gmail into reminders: a rent confirmation SMS automatically
marks the matching reminder as paid. Everything is processed on the device.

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
