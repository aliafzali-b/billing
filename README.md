# Billing

An Android app that finds bank transactions in SMS messages, using templates the user defines for each
bank card, and sends them to a Google Sheet in the user's own account. The app is in Persian.

## Modules

| Module | Purpose |
|---|---|
| `app` | Entry point, navigation, Koin startup |
| `core:autosend` | Background import and sending when an SMS arrives |
| `core:designsystem` | Compose theme and shared labels |
| `core:googleauth` | Google sign-in and access to the user's sheet |
| `core:reminders` | Daily reminders of unpaid installments |
| `core:sms` | Reads the Android SMS inbox |
| `feature:bills` | Transactions, with their category, tags and note |
| `feature:cards` | Bank cards and their SMS templates |
| `feature:guide` | In-app user guide |
| `feature:dashboard` | First screen: balances, their check, income and spending since the last salary, and a forecast until the next one |
| `feature:installments` | Installments and expected income, with due dates and payments |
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

The developer does this once for all users. Users only sign in with Google inside the app. Google sometimes
renames the buttons on these pages.

1. **Create a project.** In the [Google Cloud console](https://console.cloud.google.com), open the project list,
   choose **New project**, and select the project after it is created.
2. **Enable the API.** Open the [Google Sheets API](https://console.cloud.google.com/apis/library/sheets.googleapis.com)
   page, check that the right project is selected, and choose **Enable**.
3. **Set up the sign-in screen.** Open [Google Auth Platform](https://console.cloud.google.com/auth/overview) and
   choose **Get started**. Enter the app name and support email, choose **External** as the audience, and enter a
   contact email.
4. **Add test users.** On the **Audience** page, add the Google account of everyone who will try the app.
5. **Register the Android app.** On the **Clients** page, create a client of type **Android** for each build that is
   signed with a different key:

   | Build | Package name | SHA-1 |
   |---|---|---|
   | Debug | `com.example.billing.debug` | `4F:12:E2:A9:A2:01:72:41:C4:5A:5A:4A:45:76:3D:9F:A8:00:C0:63` |
   | Release | The final application ID | SHA-1 of the key that signs the installed app |

6. **Try it.** Tap **ارسال به شیت** in the app and sign in. A sheet named `تراکنش‌ها` should appear in that account.
   New settings can take a few minutes or longer to work.
7. **Publish the sign-in screen.** While its status is **Testing**, each user's access ends after 7 days, and automatic
   sending stops until they sign in again. When the test works, choose **Publish app** on the **Audience** page. This
   does not publish the app on Google Play.

No key or client ID goes into the code. The app uses only the `drive.file` scope, so it can open just the
sheet it created. Google does not treat this scope as sensitive, so it normally needs no security review, but adding a
logo may require brand verification. The sheet's first column (`شناسه`) prevents duplicates, so users should not remove it.
The app finds the category, tags and note columns (`دسته`, `تگ‌ها`, `یادداشت`) by their names, so users should not rename them.

## Database changes

CI uploads the generated Room schemas as `room-schemas`. Commit them to `shared/database/schemas/`, and add a migration and a test whenever the version increases.
