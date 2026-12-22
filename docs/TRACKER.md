# Sandesi — Task Tracker

Single source of truth for progress. Update the status and date when a task is finished.
Status: `[ ]` pending · `[~]` in progress · `[x]` done

Rule: one task at a time, each with a test or verification. Details: [ARCHITECTURE-PHASE1.md](ARCHITECTURE-PHASE1.md).

## Phase 1

| # | Status | Task | Depends on | Done on | Verification |
|---|---|---|---|---|---|
| 1 | [x] | Scaffold project (Gradle, Compose, Hilt, Room, `:app` + `:domain`) | - | 2026-12-22 | `assembleDebug` passes |
| 2 | [x] | Domain models (`RawIncomingMessage`, `ParsedTransaction`, `ScheduledPayment`, `Recurrence`) | 1 | 2026-12-22 | `:domain:test` passes |
| 3 | [x] | Encrypted Room DB (SQLCipher), DAOs, repositories, DataStore | 2 | 2026-12-22 | `EncryptedDatabaseTest` 3/3 pass on emulator (DB file is not plain SQLite); mapper unit tests pass |
| 4 | [x] | Parsing engine: normalizer + JSON regex rules for Indian banks/UPI + sample-SMS tests | 2 | 2026-12-22 | `:domain:test` passes (11 parser tests) |
| 5 | [x] | Deduplicator (amount + date + UTR) and payment auto-matcher | 3, 4 | 2026-12-22 | `:domain:test` passes (rent SMS -> PAID -> next month; SMS+email duplicate; ambiguity) |
| 6 | [x] | Default SMS role: 4 manifest components, role request, Telephony inbox write, expedited worker | 3 | 2026-12-22 | Emulator: app held SMS role, test SMS stored in inbox, worker result SUCCESS, no crashes |
| 7 | [x] | SMS inbox, thread and compose UI | 6 | 2026-12-22 | Builds; inbox row visible on emulator; `ConversationBuilder` unit tests pass. Thread/compose UI not yet exercised by hand |
| 8 | [x] | Payments and reminders: manual/recurring entry, exact alarms, Mark Paid / Snooze notifications | 5 | 2026-12-22 | Emulator: added rent via UI -> alarm fired -> notification with 3 actions -> confirmation SMS auto-marked PAID and rolled to next month; DB migration 1->2 ran on existing data. Notification button taps not yet exercised by hand |
| 9 | [x] | Glance widgets: Upcoming Bills and Today, with Mark Paid | 8 | 2026-12-22 | Emulator: widget pinned from app, shows bills, tapping Paid completed payment and rolled 22 Jan -> 22 Feb. `WidgetBillsSelector` unit tests pass. "Today's schedule" is merged into this one widget (overdue/today/upcoming sections); calendar events join it in task 11 |
| 10 | [x] | Gmail delta sync: OAuth, `historyId`, WorkManager, 404 fallback | 5 | 2026-12-22 | Domain: 15 unit tests (first run, incremental, expired->2-day fallback, unrelated mail never downloaded, failure keeps bookmark, MIME/HTML extraction). Device: Settings "Connect Gmail" launches Google's consent activity, no crash. **Not verified against a real mailbox**: needs the OAuth client in `SETUP-GMAIL.md` |
| 11 | [x] | Google Calendar sync: create / modify / delete events | 8 | 2026-12-22 | Domain: 6 `CalendarSyncTest` cases (create, modify in place, paid -> next event, delete, disabled no-op, failure + backfill repair). Device: DB migration 2->3 kept data; Edit and Delete (with confirm) verified. **Not verified against real Google Calendar**: needs the OAuth client in `SETUP-GMAIL.md` with the Calendar API enabled |
| 12 | [x] | Sync Health banner and settings (battery optimisation, OEM guidance) | 10 | 2026-12-22 | `SyncHealthEvaluatorTest` (5 cases). Emulator: inbox banner "1 issue" and Settings section with battery explanation render. OEM guidance text not seen on-device (emulator is a Google phone) but covered by unit tests |
| 13 | [x] | MMS handling: WAP push receiver, download, PDU parser | 6 | 2026-12-22 | Uses open-source `android-smsmms` PduParser. 3 `MmsPdusTest` cases parse hand-built notification/retrieve-conf PDUs (text part kept, image ignored, garbage -> null) + 4 mapper tests; R8 release build OK. **Not verified end to end**: real MMS download needs a SIM with MMS data, the emulator has none |
| 14 | [x] | Play compliance and billing: SMS declaration, Gmail OAuth verification, privacy policy, Play Billing, Remote Config rules, Crashlytics | 9 | 2026-12-22 | Code + 11 unit tests (entitlements, remote-rule selection, PII scrubber); debug and R8 release builds pass. Docs: `PRIVACY-POLICY.md`, `PLAY-COMPLIANCE.md`. **Needs you**: Play Console product `sandesi_pro` + declaration forms, hosted policy URL, optional `RULES_URL`, Firebase only if you want Crashlytics (local scrubbed crash log used instead) |

## Polish (post Phase 1)

| # | Status | Task | Done on | Verification |
|---|---|---|---|---|
| 17 | [x] | UI theme: "Indigo Ink + Saffron" Material 3 palette, light/dark, bottom navigation, hero card, status chips, avatars, gradient chat bubbles, edge-to-edge | 2026-12-22 | Emulator screenshots in light and dark (`docs/assets/`); `PaymentsOverviewTest`, `AvatarInitialTest` |
| 18 | [x] | App logo and launcher icon (adaptive, themed monochrome, notification icon) | 2026-12-22 | Emulator: icon visible in launcher; adaptive + monochrome vectors, status-bar icon wired into notifications; `docs/assets/logo.svg` + 512 px Play icon |
| 19 | [x] | UI and functional tests (Compose UI tests + Hilt end-to-end flow tests) | 2026-12-22 | 121 tests, 0 failures: 74 domain unit + 11 app unit + 36 on-device (14 component UI tests incl. dark theme, 19 end-to-end flows, 3 encrypted-DB tests). Found and fixed a real accessibility gap (FAB had no accessible name). Signed R8 release build smoke-tested on the emulator |
| 20 | [x] | Messages page: 4 tabs (Personal default, Spam & promotions, Transactions, OTP) with on-device rule classifier, unread badges, per-tab snippets, "Clear expired OTPs" | 2026-12-22 | `MessageClassifierTest` (11) + 9 `MessagesFlowTest` on-device; full suite 39 on-device tests green |
| 21 | [x] | Banking page (replaces Payments): tabs Accounts / Bills / Insights; accounts derived from bank SMS (bank, ••last4, balance, month spend); account detail with transactions by month; spend categories, top merchants; one-time SMS history import; DB v4 migration | 2026-12-22 | 9 new domain tests (`BankingTest`) + 4 on-device `BankingFlowTest`; full suite 43 on-device green; emulator screenshots in `docs/assets/banking-*` |

## Phase 2

| # | Status | Task | Depends on | Done on | Verification |
|---|---|---|---|---|---|
| 15 | [ ] | Google Drive backup: scheduled encrypted incremental backup (`drive.appdata`), restore with dedupe | 14 | | |
| 16 | [ ] | On-device AI: categorisation, smart reminder suggestions, notification shortcuts, PII redaction | 5 | | |

## Notes

- **Emulator test:** `./gradlew :app:connectedDebugAndroidTest` (needs a running emulator/device).
- **Not yet done by hand:** tapping through thread/compose screens, sending an SMS from the app, and the system role dialog (role was granted via `adb shell cmd role`).
- Task 16 only needs the parser and matcher (task 5), so it can start earlier if wanted.
- Suggested first milestone: tasks 1–5 (rent example works end to end in tests, before any Android role work).
