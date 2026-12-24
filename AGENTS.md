# AGENTS.md — Engineering Guide for AI Agents

## Project Overview
**Garnew** (`com.garnew.app`) is a 100% local-first Android wellness & sport companion for Garmin users built with **Kotlin 2.0.21**, **Jetpack Compose (Material 3 Expressive / Material You)**, **Clean Architecture + MVVM**, **Hilt**, **Room (v3 + MIGRATION_2_3)**, **DataStore + Android Keystore**, **WorkManager**, **Jetpack Glance (3 widgets)**, **Android Health Connect (read-only opt-in)**, **Quick Settings Tiles (3)**, and **Retrofit + Kotlinx Serialization**.

## Architecture & Key Packages
- `app/src/main/java/com/garnew/app/domain/engine/`: 15 pure-Kotlin deterministic analytics & sport engines (`BaselineEngine`, `ReadinessEngine`, `FitnessAgeEngine`, `HealthRadarEngine`, `HabitCorrelationEngine`, `InsightsTranslatorEngine`, `TrainingLoadEngine`, `FormComparatorEngine`, `StreakAndBadgeEngine`, `HeartRateZoneCalculator`, `WeightTrendEngine`, `HydrationAndCaffeineEngine`, `CircadianEngine`, `CycleEngine`, `WrappedSummaryEngine`). Keep them framework-free and unit-testable via `GarnewTextProvider`, and never use Kotlin default parameter values on Hilt `@Inject constructor(...)`.
- `app/src/main/java/com/garnew/app/data/`: Room v3 (`local/`), encrypted DataStore (`preferences/`), Garmin Personal API client & isolated `GarminDtoMapper` (`remote/`), `GarminDataSource` & read-only `HealthConnectDataSource` (`source/`), local SAF `.GPX`/`.FIT` parser (`importer/`), native `HealthPdfReportGenerator` (`report/`), SAF JSON backup `schemaVersion = 2` (`backup/`), GitHub Releases updater (`updater/`), and `AndroidGarnewTextProvider` (`text/`).
- `app/src/main/java/com/garnew/app/ui/`: 8-palette Material You + 6 Pastels + Monochrome + AMOLED True Black theme & `GarnewMotion`/`ExpressiveShapes` (`theme/`), custom touch-scrubbable Compose `Canvas` wellness & sport charts (`components/`), PNG Share Card renderer (`share/`), 4-tab navigation (`Today`, `Sport`, `Health`, `Journal`) + Privacy Mode toggle (`navigation/`), screens including `BreathingExerciseScreen`, `WrappedScreen`, `BodyPainMapSheet` (`screens/`), and `StateFlow` ViewModel (`viewmodel/`).
- `app/src/main/java/com/garnew/app/notification/`, `tile/`, `worker/`, `widget/`: Garmin watch-optimized notifications (Morning Brief, Health Radar, Post-workout RPE, Gear & Supplements), 3 Quick Settings `TileService`s, WorkManager background tasks, and 3 Jetpack Glance widgets (`4×2`, `2×2`, `4×1`).

## Non-Negotiable Constraints
1. **Privacy & Local-First:** Never add ads, analytics, crash trackers, or third-party telemetry. Keep `android:allowBackup="false"` and never export the Garmin API token in plain-text JSON backups.
2. **Flavor Separation:** `REQUEST_INSTALL_PACKAGES` belongs **only** in `app/src/github/AndroidManifest.xml`. The `galaxy` flavor must never declare `REQUEST_INSTALL_PACKAGES` (`BuildConfig.ENABLE_IN_APP_UPDATER = false`). (`FileProvider` in `main` serves Share Cards in `shares/` for both flavors and APK updates in `updates/` for `github`).
3. **Bilingual EN/PL:** All user-facing strings must live in `values/strings.xml` (EN default) and `values-pl/strings.xml` (PL). Built-in tags and demo text use canonical keys in `CanonicalTags`.
4. **Medical Disclaimer:** Never present metrics as medical diagnosis or medical advice.

## Build & Verification Commands
```bash
./gradlew testGithubDebugUnitTest
./gradlew assembleGithubDebug
./gradlew assembleGalaxyDebug
./gradlew assembleGithubRelease
```
