# AGENTS.md — Engineering Guide for AI Agents

## Project Overview
**Garnew** (`com.garnew.app`) is a 100% local-first Android wellness & sport companion for Garmin users built with **Kotlin 2.0.21**, **Jetpack Compose (Material 3 Expressive / Material You)**, **Clean Architecture + MVVM**, **Hilt**, **Room (v2)**, **DataStore + Android Keystore**, **WorkManager**, **Jetpack Glance**, and **Retrofit + Kotlinx Serialization**.

## Architecture & Key Packages
- `app/src/main/java/com/garnew/app/domain/engine/`: 10 pure-Kotlin deterministic analytics & sport engines (`BaselineEngine`, `ReadinessEngine`, `FitnessAgeEngine`, `HealthRadarEngine`, `HabitCorrelationEngine`, `InsightsTranslatorEngine`, `TrainingLoadEngine`, `FormComparatorEngine`, `StreakAndBadgeEngine`, `HeartRateZoneCalculator`). Keep them framework-free and unit-testable via `GarnewTextProvider`, and never use Kotlin default parameter values on Hilt `@Inject constructor(...)`.
- `app/src/main/java/com/garnew/app/data/`: Room v2 (`local/` including `GearEntity` and extended GPS/splits/series/RPE `ActivityEntity`), encrypted DataStore (`preferences/`), Garmin Personal API client & isolated `GarminDtoMapper` (`remote/`), `GarminDataSource` implementations (`source/`), local SAF `.GPX`/`.FIT` parser (`importer/`), SAF JSON backup (`backup/`), GitHub Releases updater (`updater/`), and `AndroidGarnewTextProvider` (`text/`).
- `app/src/main/java/com/garnew/app/ui/`: 8-palette Material You + 6 Pastels + Monochrome + AMOLED True Black theme & `GarnewMotion`/`ExpressiveShapes` (`theme/`), custom touch-scrubbable Compose `Canvas` wellness & sport charts (`components/`), PNG Share Card renderer (`share/`), 4-tab navigation (`Today`, `Sport`, `Health`, `Journal`) + Privacy Mode toggle (`navigation/`), screens (`screens/`), and `StateFlow` ViewModel (`viewmodel/`).
- `app/src/main/java/com/garnew/app/notification/` & `worker/` & `widget/`: Garmin watch-optimized notifications (Morning Brief, Health Radar actions, Post-workout RPE actions, Gear alerts), WorkManager background tasks, and Jetpack Glance widget.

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
