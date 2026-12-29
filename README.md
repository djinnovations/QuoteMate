# QuoteMate

Quotations, invoices, inventory and profit reports for small businesses.
Kotlin Multiplatform with a shared Compose UI for Android and iOS. Works offline.

## Run it

**Android:** open this folder in Android Studio 2025.3.4 or newer and run `androidApp`, or:

    ./gradlew :androidApp:installDebug

**iOS:** open `iosApp/iosApp.xcodeproj` in Xcode and run the `iosApp` scheme. The Kotlin framework is built
automatically. For a physical iPhone, set `TEAM_ID` in `iosApp/Configuration/Config.xcconfig`.

**Tests:**

    ./gradlew testAndroidHostTest iosSimulatorArm64Test

You need JDK 17, Android SDK 37 and, for iOS, Xcode. `local.properties` points to your Android SDK and isn't shared.

## Where things are

| Path | What it holds |
|---|---|
| `androidApp/`, `iosApp/` | Thin app entry points |
| `shared/` | Navigation, home tabs, Koin start-up, the iOS framework |
| `core/domain` | Models, unit and GST calculations, use cases, repository interfaces |
| `core/data` | Room database, repositories, starter catalogue |
| `core/document` | PDF templates and layout, platform PDF drawing and sharing |
| `core/designsystem` | Colours, fonts, icons and components from the Stitch designs |
| `feature/*` | One module per area: `dashboard`, `inventory`, `quotebuilder`, `preview`, `reports`, `profile` |
| `build-logic/` | Gradle convention plugins shared by all modules |

Read [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md) before making structural changes.
