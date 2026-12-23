# Billing

An Android app that finds bank transactions in SMS messages, using templates the user defines for each
bank card, and sends them to a Google Sheet in the user's own account.

## Modules

| Module | Purpose |
|---|---|
| `app` | Entry point, navigation, Koin startup |
| `core:autosend` | Background import and sending when an SMS arrives |
| `core:designsystem` | Compose theme and shared labels |
| `core:googleauth` | Google sign-in and access to the user's sheet |
| `core:sms` | Reads the Android SMS inbox |
| `feature:bills` | Transactions screen |
| `feature:cards` | Bank cards and their SMS templates |
| `feature:guide` | In-app user guide |
| `shared:domain` | Business rules and SMS parsing. No Android code. |
| `shared:data` | Repository implementations |
| `shared:database` | Room database |
| `shared:network` | Google Sheets API |
| `shared:di` | Koin wiring for the shared modules |
| `build-logic` | Shared Gradle configuration |

Features depend on `shared:domain` and never on each other, on `shared:data` or on `shared:database`.

## Builds

GitHub Actions runs all builds. Each push to `main` builds a `debug-apk` artifact and runs the tests at the same
time, so check that the whole run is green before sharing the APK. Pushes that only change `.md` files are skipped.

To install it on a USB device with [Platform-Tools](https://developer.android.com/tools/releases/platform-tools):

```powershell
adb install -r app-debug.apk
```

`app/debug.keystore` is shared on purpose so that new debug builds install over old ones. It must never sign a release.

## Release builds

Run the **Release** workflow by hand or push a tag such as `v1.2.0`. It needs these repository secrets:

- `RELEASE_KEYSTORE_BASE64`: the keystore file, Base64-encoded
- `RELEASE_KEYSTORE_PASSWORD`
- `RELEASE_KEY_ALIAS`
- `RELEASE_KEY_PASSWORD`

Keep an offline backup of the keystore.

## Google setup

1. Create a Google Cloud project and enable the **Google Sheets API**.
2. Set up the OAuth consent screen as **External** and add the test users.
3. Create an OAuth client of type **Android** for each build that is signed with a different key:
   - Debug: package `com.example.billing.debug` and the SHA-1 of `app/debug.keystore`
   - Release: the final application ID and the SHA-1 of the key that signs the installed app

No key or client ID goes into the code. The app uses only the `drive.file` scope, so it can open just the
sheet it created. The sheet's ID column prevents duplicates, so users should not remove it.

## Database changes

CI uploads the generated Room schemas as `room-schemas`. Commit them to `shared/database/schemas/`, and add a migration and a test whenever the version increases.
