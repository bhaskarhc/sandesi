# Sandesi — Phase 1 Architecture

> Status: draft. Blocks 1 is fully designed; Blocks 2–5 are outlined and pending review.

## 1. Goals

Sandesi is a native Android app (Kotlin) that:

1. Replaces the default SMS app (`ROLE_SMS`).
2. Shows notifications and manages scheduled payments, reminders and to-dos.
3. Creates, modifies and deletes Google Calendar events.
4. Analyses Gmail for bills, reminders and payment confirmations.
5. Auto-completes reminders when a payment confirmation (SMS or email) arrives.
   Example: ₹20,000 rent on the 1st of every month → confirmation SMS → reminder marked `PAID`.
6. Puts home-screen widgets and actionable notifications first.

## 2. Principles

- **Local-first.** Raw SMS and Gmail content never leave the device. Zero server cost,
  better privacy, smaller Google restricted-scope (CASA) surface.
- **Deterministic core.** Amounts, dates and matches are computed by code. (AI arrives in Phase 2
  and only suggests; it never invents numbers.)
- **Pure-Kotlin domain.** Parsing and matching have no Android dependencies, so they are unit-testable on the JVM.
- **Small, ordered issues.** One task at a time, each with acceptance criteria and a test.

## 3. Tech stack

| Concern | Choice | Why |
|---|---|---|
| Language | Kotlin (100% native) | Widgets, `ROLE_SMS` and background work all need native Android |
| UI | Jetpack Compose | Declarative, testable |
| Widgets | Jetpack Glance 1.2.0 | Compose-style widgets |
| Storage | Room + SQLCipher, DataStore, Flow | Encrypted, reactive |
| Background | WorkManager (sync), AlarmManager (exact reminders) | Right tool per timing need |
| DI | Hilt | Standard, compile-time checked |
| Network | Retrofit or Ktor | Gmail / Calendar REST |
| Google APIs | Gmail `gmail.readonly`, Calendar `calendar.events` | Minimum scopes |

Why not Flutter: it cannot render Dart UI in widgets, needs native receivers for `ROLE_SMS`,
and a headless engine is more likely to be killed by OEM battery savers.

## 4. Architecture diagram

```mermaid
flowchart TB
    subgraph B1["Block 1 - Ingestion"]
        SMS["Default SMS/MMS handler (ROLE_SMS)"]
        GM["Gmail sync worker (WorkManager)"]
        MAN["Manual entry (rent, bills)"]
    end

    subgraph B2["Block 2 - Parsing and matching (pure Kotlin)"]
        NORM["Message normalizer"]
        PARSE["Rule-based parser (JSON regex rules)"]
        DEDUP["Deduplicator (amount + date + UTR)"]
        MATCH["Payment auto-matcher"]
    end

    subgraph B3["Block 3 - Storage and Calendar"]
        DB[("Encrypted Room DB (SQLCipher)")]
        DS[("DataStore")]
        CAL["Calendar sync engine"]
    end

    subgraph B4["Block 4 - User surfaces"]
        WID["Glance widgets"]
        NOTIF["Actionable notifications"]
        UI["Compose UI (inbox, payments, calendar)"]
    end

    subgraph B5["Block 5 - Commercial and ops"]
        RC["Remote rule updater (Remote Config)"]
        BILL["Play Billing (free/pro)"]
        COMP["Play + OAuth compliance"]
        CRASH["Crashlytics (no PII)"]
    end

    SMS -->|RawIncomingMessage| NORM
    GM -->|RawIncomingMessage| NORM
    MAN --> DB
    NORM --> PARSE --> DEDUP --> MATCH
    MATCH --> DB
    DB <--> CAL
    DB --> WID
    DB --> NOTIF
    DB --> UI
    UI --> DB
    NOTIF -->|Mark Paid / Snooze| DB
    WID -->|Mark Paid| DB
    RC -.->|updated rules| PARSE
    GM -.->|historyId| DS
    CAL <-->|Calendar API| GCAL["Google Calendar"]
    GM <-->|Gmail API| GAPI["Gmail"]
```

## 5. End-to-end flow: rent example

```mermaid
sequenceDiagram
    participant U as User
    participant A as AlarmManager
    participant N as Notification
    participant S as SMS/Gmail ingestion
    participant P as Parser + Matcher
    participant D as Room DB
    participant W as Widget

    U->>D: Schedule Rs 20,000 rent, monthly on the 1st
    A->>N: Due-date alarm (setExactAndAllowWhileIdle)
    N->>U: "Rent due" [Mark Paid][Snooze][Pay via UPI]
    U->>U: Pays via UPI app
    S->>P: Debit SMS / email (RawIncomingMessage)
    P->>P: Normalize, parse, dedupe (amount+date+UTR)
    P->>D: Match pending rent, status = PAID
    D->>W: Refresh widget
    D->>N: Cancel pending reminder
```

## 6. Block 1 — Ingestion (designed)

### 6.1 Default SMS/MMS handler

Four required manifest components:

1. `SmsDeliverReceiver` — `BROADCAST_SMS` + `SMS_DELIVER`.
2. `MmsDeliverReceiver` — `BROADCAST_WAP_PUSH` + `WAP_PUSH_DELIVER` (`application/vnd.wap.mms-message`).
3. `ComposeSmsActivity` — `SEND` / `SENDTO` for `sms:`, `smsto:`, `mms:`, `mmsto:`.
4. `HeadlessSmsSendService` — `SEND_RESPOND_VIA_MESSAGE` + `RESPOND_VIA_MESSAGE`.

Rules:

- Request the role with `RoleManager.createRequestRoleIntent(ROLE_SMS)` (Android 10+).
- As default app, write each incoming SMS to `Telephony.Sms.Inbox.CONTENT_URI` ourselves.
- Keep `onReceive()` well under the 10 s limit. Hand parsing and widget refresh to an expedited
  `OneTimeWorkRequest`.
- MMS: `SmsManager.downloadMultimediaMessage()` plus an open-source PDU parser; do not hand-roll PDU parsing.
- Trade-off: replacing Google Messages loses RCS (Google restricts RCS APIs).

### 6.2 Gmail delta sync

- **Initial:** `users.messages.list` with a narrow query
  `(debited OR paid OR UPI OR receipt OR rent OR bill) newer_than:7d`; store latest `historyId` in DataStore.
- **Periodic (30–60 min, WorkManager):** `users.history.list(startHistoryId, historyTypes=[messageAdded])`.
  Fetch metadata first; fetch the full body only if relevant.
- **Expired `historyId` (HTTP 404):** fall back to `newer_than:2d`.
- **On demand:** on app open or widget refresh tap.

### 6.3 Battery and Doze

| Path | Mechanism | Note |
|---|---|---|
| Incoming SMS | `SMS_DELIVER` → expedited WorkManager | Bypasses Doze reliably |
| Gmail sync | Periodic WorkManager | Deferred to maintenance windows; acceptable for receipts |
| Due-date reminders | `setExactAndAllowWhileIdle()` | Fires on time |
| OEM killers | "Sync Health" banner (`isIgnoringBatteryOptimizations()`) | Non-intrusive, in Settings |

### 6.4 Block 1 → Block 2 contract

```kotlin
enum class IngestionSource { SMS, GMAIL }

data class RawIncomingMessage(
    val sourceId: String,          // Telephony SMS ID or Gmail message ID
    val source: IngestionSource,
    val sender: String,            // "VM-HDFCBK" or "alerts@hdfcbank.net"
    val subject: String?,          // null for SMS
    val body: String,              // plain text (HTML stripped for Gmail)
    val receivedAtMillis: Long
)
```

## 7. Block 2 — Parsing and matching (outline, pending review)

- **Normalizer:** trim, unify whitespace and currency formats (`Rs.`, `INR`, `₹`), strip HTML.
- **Rule-based parser:** JSON rule files (bank/UPI sender patterns and regexes) that extract amount,
  direction (debit/credit), date, UTR/reference, merchant. Rules are versioned and remotely updatable.
- **Deduplicator:** key = hash(`amount` + `date` + `UTR`) so an SMS and an email for the same payment count once.
- **Auto-matcher:** match a debit to a pending scheduled payment by amount (with tolerance rules),
  due-window and payee hints; mark `PAID`. Ambiguous matches go to the user for confirmation.
- **Tests:** a sample-SMS corpus (synthetic only) with expected outputs per bank.

## 8. Block 3 — Storage and Calendar (outline, pending review)

- Encrypted Room DB (SQLCipher); key held in Android Keystore.
- Candidate entities: `Message`, `Transaction`, `ScheduledPayment`, `Reminder`, `CalendarLink`, `ParserRuleVersion`.
- Calendar sync: reminders map to events (create/modify/delete); store the event ID in `CalendarLink`.
- DataStore: `historyId`, settings, sync state.

## 9. Block 4 — Surfaces (outline, pending review)

- **Glance widgets:** Upcoming Bills and Today's Schedule, each with an inline Mark Paid action.
- **Notifications:** Mark Paid, Snooze, Pay via UPI.
- **Compose UI:** SMS inbox and threads, payments dashboard, calendar view, settings (Sync Health).

## 10. Block 5 — Commercial and ops (outline, pending review)

- Remote rule updates via Firebase Remote Config (no Play Store release needed for new bank formats).
- Play Billing: free and Pro tiers.
- Compliance: Play default-SMS permissions declaration; Gmail OAuth verification.
- Crashlytics with zero PII.

## 11. Proposed package layout

```text
com.bhc.sandesi/
├── data/
│   ├── local/        # AppDatabase, DAOs
│   ├── remote/       # GmailSyncClient, CalendarSyncClient
│   └── repository/
├── domain/           # parser, deduplicator, TransactionMatcher (pure Kotlin)
├── sms/              # SmsDeliverReceiver, MmsDeliverReceiver, ComposeSmsActivity, HeadlessSmsSendService
├── worker/           # GmailSyncWorker, ReminderAlarmReceiver
├── widget/           # UpcomingBillsWidget, MarkPaidActionCallback
└── ui/               # inbox/, payments/, calendar/, settings/
```

## 12. Risks

| Risk | Mitigation |
|---|---|
| Play rejects default-SMS declaration | Prepare the core-use-case justification early (Task 14) |
| Gmail restricted-scope verification | Local-only processing; minimum scope; no server storage |
| OEM background kills | Sync Health banner; exact alarms; expedited work for SMS |
| Bank SMS format drift | Remote-updatable JSON rules plus a sample corpus |
| Losing RCS | Documented trade-off; communicate to users |

## 13. Phase 2 (out of scope here)

Scheduled encrypted SMS backup to Google Drive, and on-device AI for categorisation and suggestions.
Phase 1 keeps the parser and storage interfaces clean so these plug in later.
