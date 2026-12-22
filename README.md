# Billing

An Android app that finds bills in SMS messages. Sending them to Google Sheets is planned, not built yet.

## Modules

| Module | Purpose |
|---|---|
| `app` | Entry point, navigation, Koin startup |
| `core:designsystem` | Compose theme |
| `core:sms` | Reads the Android SMS inbox |
| `feature:bills` | Bills screen |
| `shared:domain` | Business rules and SMS parsing. No Android code. |
| `shared:data` | Repository implementations |
| `shared:database` | Room database |
| `shared:di` | Koin wiring for the shared modules |
| `build-logic` | Shared Gradle configuration |

Features depend on `shared:domain` and never on each other, on `shared:data` or on `shared:database`.

## Builds

GitHub Actions runs all builds. Each push to `main` runs the tests and then uploads a `debug-apk` artifact.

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

## Database changes

CI uploads the generated Room schemas as `room-schemas`. Commit them to `shared/database/schemas/`, and add a migration and a test whenever the version increases.
