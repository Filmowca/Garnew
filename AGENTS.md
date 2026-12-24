# AGENTS.md — Engineering Guide for AI Agents

## Project Overview
**Garnew** (`com.garnew.app`) is a 100% local-first Android wellness app for Garmin users built with **Kotlin 2.0.21**, **Jetpack Compose (Material 3 / Material You)**, **Clean Architecture + MVVM**, **Hilt**, **Room**, **DataStore + Android Keystore**, **WorkManager**, **Jetpack Glance**, and **Retrofit + Kotlinx Serialization**.

## Architecture & Key Packages
- `app/src/main/java/com/garnew/app/domain/engine/`: Pure-Kotlin deterministic analytics engines (`BaselineEngine`, `ReadinessEngine`, `FitnessAgeEngine`, `HealthRadarEngine`, `HabitCorrelationEngine`, `InsightsTranslatorEngine`). Keep them framework-free and unit-testable via `GarnewTextProvider`.
- `app/src/main/java/com/garnew/app/data/`: Room (`local/`), encrypted DataStore (`preferences/`), Garmin Personal API client & isolated `GarminDtoMapper` (`remote/`), `GarminDataSource` implementations (`source/`), SAF JSON backup (`backup/`), GitHub Releases updater (`updater/`), and `AndroidGarnewTextProvider` (`text/`).
- `app/src/main/java/com/garnew/app/ui/`: 8-palette Material You + Pastel + Monochrome + AMOLED True Black theme (`theme/`), custom Compose `Canvas` charts (`components/`), 3-step onboarding & categorized Settings Hub (`screens/`), navigation (`navigation/`), and `StateFlow` ViewModel (`viewmodel/`).
- `app/src/main/java/com/garnew/app/notification/` & `worker/` & `widget/`: Watch-optimized notifications, WorkManager background tasks, and Jetpack Glance widget.

## Non-Negotiable Constraints
1. **Privacy & Local-First:** Never add ads, analytics, crash trackers, or third-party telemetry. Keep `android:allowBackup="false"` and never export the Garmin API token in plain-text JSON backups.
2. **Flavor Separation:** `REQUEST_INSTALL_PACKAGES` and `FileProvider` belong **only** in `app/src/github/AndroidManifest.xml`. The `galaxy` flavor must never declare `REQUEST_INSTALL_PACKAGES` (`BuildConfig.ENABLE_IN_APP_UPDATER = false`).
3. **Bilingual EN/PL:** All user-facing strings must live in `values/strings.xml` (EN default) and `values-pl/strings.xml` (PL). Built-in tags and demo text use canonical keys in `CanonicalTags`.
4. **Medical Disclaimer:** Never present metrics as medical diagnosis or medical advice.

## Build & Verification Commands
```bash
./gradlew testGithubDebugUnitTest
./gradlew assembleGithubDebug
./gradlew assembleGalaxyDebug
./gradlew assembleGithubRelease
```
