# Billing

Android app that reads SMS messages, finds bills in them and will store the billing data in a Google Sheet.
The Google Sheets part is not built yet. See `README.md` for the module table and release setup.

## Environment

- Windows 11 and VS Code. Do not require Android Studio, a local Android SDK or an emulator.
- All Android builds and tests run in GitHub Actions. Never claim that the app builds unless a CI run shows it.
- Google's Maven repository returned 404 from this PC (December 2026), so Gradle could not resolve Android dependencies locally.
- Device testing uses a USB phone and `adb install -r app-debug.apk`.

## CI commands

```
./gradlew jvmTest                                  # shared modules
./gradlew testDebugUnitTest                        # Android modules, including the Koin graph check
./gradlew :app:lintDebug
./gradlew :shared:domain:compileKotlinIosArm64     # keeps the domain free of Java and Android code
./gradlew :app:assembleDebug
```

## Architecture rules

- `shared:*` is Kotlin Multiplatform. Android code goes only in `androidMain`, `core:*`, `feature:*` or `app`.
- `shared:domain` has no Android, Room, Ktor or Koin dependency.
- Features depend on `shared:domain` and `core:designsystem`, never on each other or on the data and database modules.
- Keep domain models, database entities and API models separate. Map between them in `shared:data`.
- The UI reads from Room. Anything imported or synced is written to Room first.
- Use constructor injection. Only Koin module files and `BillingApplication` may use Koin, plus `koinViewModel()` in route composables.
- Put new Koin modules in `appModule` so that `DependencyGraphTest` checks them.
- iOS will use Swift and SwiftUI, so keep ViewModels in the Android feature modules.

## Code rules

- Store money as `Money` (whole minor units plus currency). Never use `Double` or `Float`.
- Bill IDs come from the SMS content, so repeated imports must not create duplicates. Do not change how they are calculated.
- Never log, upload or store full SMS text. Do not put real messages in tests; anonymise them first.
- Every new SMS format needs a test in `KeywordBillParserTest`, including a message that must not match.
- User-visible text goes in `strings.xml`.
- Versions live only in `gradle/libs.versions.toml`. Update AGP, Kotlin and KSP together.
- Shared Gradle configuration lives in `build-logic`.
- When the database version increases, commit the schema files from the CI artifact and add a migration with a test.

## Secrets

- The release keystore and its passwords exist only in GitHub Secrets. `app/debug.keystore` is the only key in Git.
- Never commit Google credentials, sheet links or tokens.
