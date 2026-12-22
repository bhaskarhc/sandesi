# Play Store compliance and operations checklist

What Sandesi needs before a public release, what is already built, and what only you can do (accounts, forms).

## 1. Default SMS app: Permissions Declaration Form

Google restricts `READ_SMS`, `SEND_SMS`, `RECEIVE_SMS`, `RECEIVE_MMS`, `RECEIVE_WAP_PUSH`. An app may request them only
if it is the user's **default SMS handler**, and it must submit the *Permissions Declaration Form* in Play Console.

- Core functionality to declare: "Default SMS app (send, receive, manage SMS/MMS)".
- Already satisfied in code: the four required components (`SmsDeliverReceiver`, `MmsDeliverReceiver`, `ComposeSmsActivity`,
  `HeadlessSmsSendService`) are declared and the app requests `RoleManager.ROLE_SMS`.
- Suggested justification text: "Sandesi is a full SMS/MMS app. Reading incoming SMS is required to show the user's
  conversations and to detect bank payment confirmations that mark the user's own reminders as paid. All processing is on-device."
- Provide a short screen recording: request default role -> inbox -> sending a message -> payment auto-marked paid.

## 2. Data safety form (Play Console)

| Question | Answer |
|---|---|
| Data collected | SMS/MMS, emails (only if user connects Gmail), calendar events (only if connected), financial info (amounts in messages) |
| Data shared with third parties | No |
| Processed only on device | Yes (nothing sent to our servers) |
| Encrypted in transit | Yes (HTTPS for Google APIs) |
| Can users request deletion | Yes: clear storage / uninstall; disconnect Google in Settings |

Link the hosted [privacy policy](PRIVACY-POLICY.md).

## 3. Gmail restricted-scope verification (only for public release with Gmail)

`gmail.readonly` is a **restricted scope**. Public apps must pass Google's OAuth verification and an annual **CASA** security assessment.

- Keep everything on-device (already true) so the assessment scope stays small.
- Prepare: privacy policy URL, homepage, demo video showing the consent screen and each use of Gmail data, justification of the scope.
- Until verified, the app works for up to 100 *test users* in "Testing" mode (see `SETUP-GMAIL.md`).

## 4. Play Billing (Pro)

Code is in `billing/PlayBillingManager.kt` and uses a **one-time in-app product** with id `sandesi_pro`.

1. Play Console > Monetize > Products > In-app products > create `sandesi_pro` (active, set a price).
2. Upload a build to an internal-testing track and add yourself as a licence tester.
3. Install from the testing track (billing only works for apps installed from Play) and tap **Upgrade to Pro** in Settings.

Debug builds are always Pro so every feature can be tested without a listing. Free plan limits live in
`domain/.../entitlement/EntitlementPolicy.kt` (5 pending payments; Gmail and Calendar are Pro).

## 5. Remote bank-rule updates

New bank SMS formats can ship without an app update.

1. Host a rules JSON (same shape as `domain/src/main/resources/parser/default_rules.json`) with a **higher `version`**,
   e.g. as a file in a public GitHub repo (raw URL).
2. Set the URL in `app/build.gradle.kts`: `buildConfigField("String", "RULES_URL", "\"https://.../rules.json\"")`.
3. The app downloads it daily (HTTPS only, max 256 KB, no user data sent). The file is used only if it parses, has rules and is
   newer than the bundled one; otherwise the bundled rules stay. New rules apply on the next app start.

Firebase Remote Config is an alternative; it needs `google-services.json` from your Firebase project, which is why a plain HTTPS file is used by default.

## 6. Crash reporting without personal data

`diagnostics/LocalCrashReporter.kt` writes crashes to a local `crash.log` with amounts, numbers, UPI ids and emails removed
(`domain/.../privacy/PiiScrubber.kt`, unit-tested). Nothing is uploaded.

To add Firebase Crashlytics later:
1. Add the Firebase project and `google-services.json` (git-ignored).
2. Add the Crashlytics Gradle plugin and SDK.
3. In `LocalCrashReporter.record`, also call `FirebaseCrashlytics.getInstance().recordException(...)` with a **scrubbed copy** of the
   exception (message passed through `PiiScrubber.scrub`) and never log message text as custom keys.
4. Update the Data safety form (crash logs: collected, not linked to identity).

## 7. Release signing

Generate an upload key, keep it **outside the repo** (`*.jks`/`*.keystore` are git-ignored), and enrol in Play App Signing. See `README.md` for the build commands.
