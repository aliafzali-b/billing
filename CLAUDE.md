# Billing

Android app for several users. It finds bank transactions in SMS messages with templates that the user defines
per bank card, and sends them to a Google Sheet in that user's own account. In code a transaction is a `Bill`.
See `README.md` for the module table, Google setup and release setup.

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
- Features depend on `shared:domain` and `core:*`, never on each other or on the data and database modules.
- Keep domain models, database entities and API models separate. Map between them in `shared:data`.
- The UI reads from Room. Anything imported or synced is written to Room first.
- Use constructor injection. Only Koin module files and `BillingApplication` may use Koin, plus `koinViewModel()` in route composables.
- Put new Koin modules in `appModule` so that `DependencyGraphTest` checks them.
- iOS will use Swift and SwiftUI, so keep ViewModels in the Android feature modules.

## Code rules

- Store money as `Money` (whole minor units plus currency). Never use `Double` or `Float`.
- Bill IDs come from the SMS content, so repeated imports must not create duplicates. Do not change how they are calculated.
- Never log, upload or store full SMS text. Do not put real messages in tests; anonymise them first.
- SMS rules belong to the user's templates, not to the parser. `BankPreset` only fills in a new card. Parser changes need a test in `TemplateBillParserTest`, including a message that must not match.
- When a user-visible feature changes, update the guide in `feature:guide`.
- The app is Persian only and always right-to-left. User-visible text goes in `values/strings.xml`. Show dates and numbers with the helpers in `core:designsystem` (solar Hijri calendar, Persian digits).
- Build screens from `AppScreen`, `FormScreen`, `Section` and `EmptyState` in `core:designsystem`.
- Rial and toman are the only currencies.
- A card balance is the one the bank writes in its newest SMS. Transactions only check it (`findBalanceGaps`), they never replace it. Never send it to the sheet.
- The note is the main detail of a transaction. Show it before the category and tags, which are optional.
- `suggestTransfers` only suggests transfers between the user's own cards. The user confirms each one, and its fee still counts as spending.
- Expected income is an `InstallmentPlan` with `isIncome`. The forecast ends at the next salary and never counts that salary.
- Use `SolarDate` for due dates. A bill never marks an installment as paid until the user confirms it.
- Never tie the app to a Google account. No email address in code; the user chooses the account on their phone.
- Send sheet values with `RAW`, and keep the ID column first. It prevents duplicates.
- Find a sheet row by its ID, and the category, tags and note columns by name. Never overwrite columns the user added.
- Request only the `drive.file` Google scope.
- Versions live only in `gradle/libs.versions.toml`. Update AGP, Kotlin and KSP together.
- Shared Gradle configuration lives in `build-logic`.
- When the database version increases, commit the schema files from the CI artifact and add a migration with a test.

## Secrets

- The release keystore and its passwords exist only in GitHub Secrets. `app/debug.keystore` is the only key in Git.
- Never commit Google credentials, sheet links or tokens.
