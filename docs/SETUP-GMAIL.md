# Gmail setup (one-time, per developer)

Sandesi reads Gmail with the read-only scope `https://www.googleapis.com/auth/gmail.readonly`.
Google only grants that scope to apps that are registered in a Google Cloud project, so the OAuth
client below must exist before **Connect Gmail** (Settings) can succeed. The code needs no secret:
Android apps are identified by package name + signing-key fingerprint.

## Steps

1. Open <https://console.cloud.google.com/> and create a project (e.g. `sandesi-dev`).
2. **APIs & Services > Library**: enable **Gmail API** and **Google Calendar API**.
3. **APIs & Services > OAuth consent screen**: user type *External*, add yourself as a *Test user*,
   add the scopes `.../auth/gmail.readonly` and `.../auth/calendar.events`.
4. **APIs & Services > Credentials > Create credentials > OAuth client ID**:
   - Application type: **Android**
   - Package name: `com.bhc.sandesi`
   - SHA-1: the fingerprint of the key that signs your build. For debug builds:
     ```
     keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android | grep SHA1
     ```
5. Install the debug build, open **Settings > Connect Gmail**, approve the consent screen.

While the consent screen is in *Testing* mode, tokens expire after 7 days; reconnect when asked.

## Going to production (later task)

Public release needs Google's OAuth app verification and, because `gmail.readonly` is a *restricted*
scope, an annual CASA security assessment. Keeping all processing on the device (no server copy of
email) keeps that assessment small. Tracked in `TRACKER.md` task 14.
