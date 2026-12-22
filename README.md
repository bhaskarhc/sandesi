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
- Gmail and Calendar setup: [`docs/SETUP-GMAIL.md`](docs/SETUP-GMAIL.md)
- Play Store and billing checklist: [`docs/PLAY-COMPLIANCE.md`](docs/PLAY-COMPLIANCE.md), [`docs/PRIVACY-POLICY.md`](docs/PRIVACY-POLICY.md)

## Build an APK and install it on your phone

You need JDK 17 and the Android SDK (installing Android Studio gives you both). On the phone, enable
**Settings > About phone > tap Build number 7 times**, then **Developer options > USB debugging**.

**Debug APK (easiest, for testing)**

```
cd sandesi-app
./gradlew :app:assembleDebug
```

The file is `sandesi-app/app/build/outputs/apk/debug/app-debug.apk`. Install it either way:

- USB: connect the phone, accept the debugging prompt, run `adb install -r app/build/outputs/apk/debug/app-debug.apk`
- No cable: copy the APK to the phone (Drive, AirDrop-style share, email), open it, and allow "Install unknown apps" for that app when asked.

The debug build has **Pro unlocked** so every feature can be tried.

**Signed release APK (what you would publish or share)**

1. Create a key once and keep it outside the repo:
   `keytool -genkeypair -v -keystore ~/sandesi-release.jks -alias sandesi -keyalg RSA -keysize 2048 -validity 10000`
2. Put the details in `~/.gradle/gradle.properties` (not in the project):
   ```
   SANDESI_KEYSTORE=/Users/you/sandesi-release.jks
   SANDESI_KEYSTORE_PASSWORD=...
   SANDESI_KEY_ALIAS=sandesi
   SANDESI_KEY_PASSWORD=...
   ```
3. `./gradlew :app:assembleRelease` gives `app/build/outputs/apk/release/app-release.apk`.
   For Play Store upload use an App Bundle instead: `./gradlew :app:bundleRelease`.

Release builds use the Free plan (5 pending payments, no Gmail/Calendar) until the Play Billing product exists.

**First run on the phone**

1. Open Sandesi, tap **Set as default SMS app** and accept (this is what lets it see bank messages).
2. Allow notifications. Allow exact alarms and disable battery optimisation if the Sync health card asks.
3. Payments tab: add a payment, then send yourself a bank-style SMS (or wait for a real one) to watch it complete.
4. Gmail and Calendar only work after you create the Google OAuth client with **your phone build's signing SHA-1**
   (see `docs/SETUP-GMAIL.md`). A debug APK built on another machine has a different SHA-1.

To go back to your old SMS app: Android **Settings > Apps > Default apps > SMS app**.

## Testing

```
cd sandesi-app
./gradlew :domain:test :app:testDebugUnitTest      # 85 fast unit tests (parser, matcher, use cases, mappers, helpers)
./gradlew :app:connectedDebugAndroidTest           # 36 on-device tests; needs an emulator or phone
```

The on-device tests are Compose UI tests of every reusable component (light and dark) plus end-to-end flows that drive the
real `MainActivity` with an in-memory database and fakes for SMS, billing and alarms (`app/src/androidTest/.../di/TestModules.kt`):
messages, add/edit/delete/pay payments, validation, free-plan limit, settings, and the headline scenario where a confirmation
SMS completes the rent reminder. Also covers the encrypted database file.

## Project layout

`sandesi-app` has two Gradle modules: `:domain` (pure Kotlin business logic, no Android: parser, matcher, use cases)
and `:app` (UI, Android components, data layer).
