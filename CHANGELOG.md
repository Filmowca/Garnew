# Changelog

All notable changes to **Garnew** are documented in this file.

## [1.0.0] - 2026-12-24

### Added
- **Core Wellness Dashboard (`Today`):** 3 animated Material You progress rings (**Readiness**, adaptive **Movement Goal**, **Sleep**), plain-language “In Brief” summary, 7-day Sleep Debt & suggested bedtime, Health Radar card, 5-second Check-in card, and Fitness Age mini-card.
- **Fitness Age & Health Radar (`Health`):** 5-pillar Fitness Age & Aging Pace engine (RHR, HRV, sleep regularity/duration, daily steps, weekly intensity minutes), top 1–2 improvement levers, 5 overnight biomarker range bars, and **Recovery Mode (Illness)** with streak protection, recovery guidance, medical disclaimer, and 48-hour follow-up check-in.
- **Habit Journal & Local Correlations (`Journal`):** 5-second tag & symptom check-in, custom tags, minimum-sample correlation engine (4+ days with vs 4+ without), progress bars for pending tags, and early symptom precursor detection.
- **Refreshed Garmin Trends (`Trends`):** 7-day / 30-day Compose `Canvas` charts for Sleep Stages, HRV & RHR with shaded 30-day norm bands, Stress & Body Battery, and Activities — each with contextual explanations.
- **Bilingual Support (EN default + PL):** Full `values/strings.xml` + `values-pl/strings.xml` localization with Per-App Language switcher (`System / English / Polski`).
- **Material You + 6 Pastels + Monochrome + AMOLED True Black:** Dynamic Color (Android 12+), Sage, Lavender, Peach, Sky, Sand, Blush, Monochrome, Light/Dark/System themes, and `#000000` AMOLED True Black.
- **Categorized Settings Hub & 3-Step Onboarding:** Calm skippable onboarding (replayable from *About Garnew*) and structured settings sub-screens with live single-line summaries.
- **Data Sources & Security:** 45-day coherent local Demo Mode, official Garmin Connect Personal API REST client with AES-256-GCM **Android Keystore** token encryption, `allowBackup="false"`, and versioned pretty-printed **JSON SAF Backup** (never exporting API keys in plain text).
- **Distribution Flavors (`github` & `galaxy`):** Dedicated `github` flavor with built-in GitHub Releases In-App Updater (`FileProvider` + APK verification) and `galaxy` flavor strictly omitting `REQUEST_INSTALL_PACKAGES` for Samsung Galaxy Store.
- **Garmin Watch Notifications & Glance Widget:** Watch-optimized Morning Summary, interactive Health Radar alerts (`I feel OK`, `Stress / Fatigue`, `Infection symptoms`), WorkManager background sync, and Jetpack Glance Material You home screen widget.
- **Voluntary Support Card & Documentation:** Non-intrusive delayed support prompt (Suppi.pl / Ko-fi), bilingual Privacy Policy, Source-Available License, CI/Release workflows, and interactive GitHub Pages demo (`docs/index.html`).
