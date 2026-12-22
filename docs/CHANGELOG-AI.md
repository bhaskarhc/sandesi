# AI Change Log

Changes made by Copilot with explicit owner approval.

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
