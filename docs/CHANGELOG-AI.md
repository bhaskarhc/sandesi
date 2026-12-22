# AI Change Log

Changes made by Copilot with explicit owner approval.

## 2026-12-22 (banking)

- **What:** "Payments" became "Banking" with Accounts / Bills / Insights tabs. New domain code: `TransactionEnricher`, `BankRegistry`, `SpendCategorizer`, `AccountsBuilder`, `SpendInsights`, `ImportSmsHistoryUseCase`. Database v4 (migration 3->4 adds bank/account/balance/category columns to `transactions`).
- **Why:** Owner asked for an SMS Organizer style Banking page.
- **Files touched:** `domain/.../banking/*`, `ParsedTransaction`, parser, `ui/banking/*`, `SandesiNavHost`, `PaymentsScreen` (now the Bills tab), Room entity/DAO/mapper/migration, tests, docs.
- **Revert:** `git revert` the commit (the migration only adds nullable columns).

## 2026-12-22 (messages tabs)

- **What:** Messages screen now has 4 tabs (Personal default, Spam & promotions, Transactions, OTP) driven by a pure-Kotlin `MessageClassifier`; `SmsRepository` now exposes all messages and supports deleting (for clearing expired OTPs).
- **Why:** Owner asked for an SMS Organizer style inbox.
- **Files touched:** `domain/.../sms/*`, `SmsRepository`, `TelephonySmsRepository`, `ui/inbox/*`, `MessagesFlowTest`, docs.
- **Revert:** `git revert` the commit.

## 2026-12-22 (later)

- **What:** UI theme, logo/launcher icon, and a test suite (Compose component tests + Hilt end-to-end tests); optional release signing via Gradle properties; README build/test guide.
- **Why:** Owner asked for a rich Material 3 theme matching the phone's dark/light mode, a use-case-matched logo, and tests; one commit per task.
- **Files touched:** `sandesi-app/app/src/main/**` (ui/, res/), `sandesi-app/app/src/androidTest/**`, `sandesi-app/app/build.gradle.kts`, `gradle/libs.versions.toml`, `README.md`, `docs/`.
- **Also (device):** ran the instrumented suite on the owner's emulator (the test run uninstalls the app afterwards, which clears its data and its default-SMS role) and installed a debug-key-signed release build for a smoke test. Revert: reinstall / reset the emulator.
- **Revert:** `git revert` the three commits.

## 2026-12-22

- **What:** Created the project folder `sandesi/` (renamed from `payassist-android`, then `sandesha`),
  copied `.github/copilot-instructions.md` from `odometer-2026`, and added `docs/ARCHITECTURE-PHASE1.md`
  and this file.
- **Why:** Owner requested a new project, a Phase 1 architecture diagram and the start of the doc.
- **Files touched:** `sandesi/.github/copilot-instructions.md`, `sandesi/docs/ARCHITECTURE-PHASE1.md`,
  `sandesi/docs/CHANGELOG-AI.md`.
- **Revert:** delete the `sandesi/` folder (nothing outside it was changed).

- **What:** Phase 1 tasks 1–2. Added code rules to `.github/copilot-instructions.md`; scaffolded Gradle
  (`:app` Android + `:domain` pure Kotlin, version catalog, wrapper, `.gitignore`); added a placeholder
  Compose home screen, Hilt application class, and domain models with a unit test.
- **Why:** Owner asked to start implementing Phase 1 with Kotlin-learning-friendly, maintainable code.
- **Files touched:** everything under `sandesi/` (`app/`, `domain/`, `gradle/`, root Gradle files).
- **Revert:** delete the added files, or `git revert` once the repo is under version control.

- **What:** Moved the Android project (`app/`, `domain/`, `gradle/`, Gradle root files, `.gitignore`) into `sandesi-app/`; added a root `.gitignore`.
- **Why:** Owner asked to keep app files in a `sandesi-app` folder, with `.github/` and `docs/` at the repo root.
- **Revert:** move the contents of `sandesi-app/` back up one level.

- **What:** Added `docs/TRACKER.md` (task list with status).
- **Why:** Owner asked for a tracker updated as tasks finish.
- **Revert:** delete `docs/TRACKER.md`.

- **What:** Implemented Phase 1 tasks 3-10 under `sandesi-app/` (encrypted Room DB + migration, parser, dedupe/matcher, default-SMS role, inbox UI, payments + reminders, Glance widget, Gmail sync) and added `docs/SETUP-GMAIL.md`.
- **Why:** Owner asked to implement all Phase 1 tasks one after another.
- **Files touched:** `sandesi-app/**`, `docs/TRACKER.md`, `docs/SETUP-GMAIL.md`.
- **Also (device):** on the owner's emulator I ran `adb shell cmd role add-role-holder`, `pm grant POST_NOTIFICATIONS`, `appops set SCHEDULE_EXACT_ALARM allow`, installed the debug APK and pinned the widget. Revert: uninstall `com.bhc.sandesi` / reset the emulator.
- **Revert:** `git revert` the relevant commits.

- **What:** Created the git repository for `sandesi` with remote `git@github-personal:bhaskarhc/sandesi.git` and pushed `main`.
- **Why:** Owner asked to maintain source control; remote uses the `github-personal` SSH alias (key `id_ed25519_personal`), identity comes from the existing `includeIf` for `~/go/src/bhc/`.
- **Files touched:** `.git/`, `README.md`, `.gitignore`.
- **Revert:** delete the remote repo and `.git/`.
