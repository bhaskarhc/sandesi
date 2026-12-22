# Sandesi Privacy Policy

_Draft for publication. Replace the contact email and host this page at a public HTTPS URL before submitting to Google Play._

**Last updated:** 22 December 2026

Sandesi is a message and payment-reminder app. We designed it so that your messages stay on your phone.

## What Sandesi accesses and why

| Data | Why | Where it goes |
|---|---|---|
| SMS and MMS (as the default SMS app) | Show your inbox, send messages, and detect bank/UPI payment confirmations to mark your reminders as paid | Stays on your device |
| Gmail (read-only, only if you connect it; Pro) | Find bills and payment receipts | Read on your device; never uploaded by us |
| Google Calendar (only if you connect it; Pro) | Create, update and delete calendar events for your scheduled payments | Sent only to your own Google Calendar |
| Notifications and alarms | Remind you when a payment is due | Stays on your device |
| Payments you enter (title, amount, due date, optional UPI id) | Reminders and the home-screen widget | Stored in an encrypted database on your device |

## What we do NOT do

- We do not run a server that receives your messages, emails or payments.
- We do not sell or share your data, and we do not use it for advertising.
- We do not send message content to any AI or analytics service.
- We do not upload crash reports; crash information is kept in a small local file with amounts, numbers, UPI ids and emails removed.

## Storage and security

Payments and detected transactions are stored in an SQLCipher-encrypted database. The key is protected by the Android Keystore. Gmail and Calendar access uses Google's OAuth with the minimum read-only or events-only scopes; Sandesi never sees your Google password and you can revoke access at any time in your Google Account or in Sandesi Settings.

## Network use

- Google APIs (Gmail, Calendar) when you have connected them.
- Google Play Billing for the optional Pro purchase.
- An optional download of an updated list of bank message patterns (contains no personal data and is sent without any identifier).

## Your choices

- Disconnect Gmail or Calendar in Settings at any time.
- Remove all data by clearing app storage or uninstalling.
- You can stop using Sandesi as your default SMS app in Android settings.

## Google API Services User Data Policy

Sandesi's use and transfer of information received from Google APIs adheres to the
[Google API Services User Data Policy](https://developers.google.com/terms/api-services-user-data-policy),
including the Limited Use requirements.

## Contact

hcbhaskar7@gmail.com
