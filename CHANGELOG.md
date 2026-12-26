# Changelog

All notable changes to **Garnew** are documented in this file.

## [1.5.1] - 2026-12-26

### Added
- **Full Official Garmin Personal API v1.0.0 Coverage & Zero-Guesswork Global Rules (Room v9 `MIGRATION_8_9`):**
  - Added official Personal API endpoints: `biometric-service/heartRateZones/v2` (auto-synced HRmax/LTHR/Z1–Z5), `download-service/files/activity/{id}` (original `.FIT`/`.ZIP` for 100% real GPS tracks, per-second HR/pace/elevation/cadence/power series & km splits), `wellness/bodyBattery/reports/daily` (24h Body Battery curve & official events), `wellness/dailyHeartRate` (intraday HR curve + min/max HR), `wellness/daily/spo2acclimation/{date}`, `usersummary/stats/steps/daily` (official dynamic step goal), `usersummary/stats/stress/daily`, `goal-service/goal/user/effective/weightgoal`, `nutrition-service/food/logs/{date}`, and opt-in `periodichealth-service/menstrualcycle/summary/{date}`.
  - Added immediate startup Garmin API health check & prominent Expressive **API Connection Alert Banner** when API is missing or failing.
  - Added new Material 3 Expressive tiles (**Intraday Heart Rate**, **24h Body Battery Curve**, **SpO₂ & Altitude Acclimation**, **Garmin Nutrition**, **Weight Goal Pill**) rendered strictly when real API data exists; missing biomarkers are hidden globally (zero guesswork!).
- **Scientific & Medical Algorithm Upgrades:**
  - `BaselineEngine`: Log-normal `ln(RMSSD)` HRV Z-scores (Plews et al. 2013 / Buchheit 2014).
  - `HealthRadarEngine`: Clinical SpO₂ (`<95%`/`<93%`) & sleep respiration guardrails, omitting missing biomarkers.
  - `HabitCorrelationEngine`: Zero-value pollution fix + Welch t-stat noise gate.
  - `DailyPulseEngine`: Fixed workout triple-counting in Strain, AASM/NSF sleep architecture curves, no double-adding naps on live API Body Battery.
  - `TrainingLoadEngine`: Sex-specific Banister TRIMP, Williams EWMA ACWR, Tanaka HRmax fallback, exact Jack Daniels VDOT quadratic 5K/10K/HM predictions, zero-guesswork VO₂ Max/Load Focus hiding.
  - `FitnessAgeEngine`, `CircadianEngine` (Roenneberg `MSFsc`), `CycleEngine` (no fake late-period wraparound), `StrengthAndMuscleEngine` (exact 1RM at 1 rep), `HydrationAndCaffeineEngine` (post-midnight Night Owl bedtime fix), `WeightTrendEngine` (time-aware EMA).

## [1.5.0] - 2026-12-26

### Added
- **100% On-Device Local AI & ML Suite (Zero Cloud, Zero Telemetry):**
  - **Pure-Kotlin On-Device ML Engine (`LocalMlAnalyticsEngine`):** Runs locally in <20 ms with zero downloads — computes Shrinkage Mahalanobis multivariate anomaly risk across `[HRV, RHR, Resp, NightStress, SpO2, Sleep]`, 5-day Holt double exponential smoothing forecasts (`HRV`, `RHR`, `Sleep`), and L2-regularized Ridge Regression personalized Readiness weights with 1-tap apply to Algorithm Lab.
  - **Local GGUF LLM Runtime (`llama.cpp` via `com.llamatik:library-android:1.10.1`):** Run open-weights LLMs completely offline on your phone with live token streaming, RAM unload, and Geek parameter tuning (`threads`, `contextLength`, `temperature`, `maxTokens`, `Thinking mode`).
  - **4 Curated 1-Tap GGUF Presets + BYOM (Bring Your Own Model):** Download **Qwen3 4B (Q4_K_M)**, **Bielik 4.5B v3 (Q4_K_M)**, **Qwen3 8B (Q4_K_M)**, or **Qwen3 1.7B (Q4_K_M)** directly into private app storage, or import any custom `.gguf` model via Android SAF with GGUF magic header verification.
  - **AI Day / Night Reviews, Notifications & Longitudinal Local History (Room v8 `MIGRATION_7_8`):** Generate Morning/Night Reviews, Evening Day Summaries, or 7–30d Trend Checks (works immediately via On-Device ML or with your loaded GGUF LLM), automatically save them to local Room history (`ai_reviews`), feed prior reviews back into `AiContextBuilder` for longitudinal trend tracking, and optionally deliver each review as a notification to your phone and Garmin watch!

## [1.4.1] - 2026-12-26

### Added
- **API-First Priority & Data Origin Badges (`Garmin API` vs `Calculated`):**
  - Integrated official Garmin Connect Personal API endpoints for **Fitness Age** (`GET /fitnessage-service/fitnessage/v2/{date}` including chronological & achievable fitness age), **VO2 Max / Max MET** (`GET /metrics-service/metrics/maxmet/daily/{start}/{end}`), **HRV Status & Balanced Band** (`status` + `baseline.balancedLow/Upper`), **Body Weight** (`GET /weight-service/weight/range/{start}/{end}`), and **Hydration** (`GET /usersummary-service/stats/hydration/daily/{start}/{end}`).
  - Engines strictly prioritize official Garmin API values first and fall back to local calculations only when Garmin does not provide the metric.
  - Added compact **`DataOriginBadge`** (`Garmin API` vs `Calculated` / `Wyliczone`) inside expanded detail sheets and Algorithm Lab accordions across *Today*, *Health*, *Sport*, and *Algorithms & Formulas*.
  - Room v7 non-destructive `MIGRATION_6_7` preserving all existing local data.

## [1.4.0] - 2026-12-26

### Changed
- **Real API Data Only (Demo Mode Completely Removed):** Deleted `DemoGarminDataSource`, removed the Demo Mode toggle, Demo badge, Demo onboarding option, and all sample gear/supplement/activity/note strings from the codebase. Garnew now operates strictly on your real Garmin Connect Personal API data (plus optional read-only Health Connect and local `.FIT`/`.GPX` imports).
- **Automatic One-Time Legacy Demo Purge (Room v6 `MIGRATION_5_6`):** Automatically deletes any leftover `DEMO` / `@demo_*` records from earlier versions on upgrade while preserving real synced Garmin API data, Health Connect imports, and user-authored records.

## [1.3.2] - 2026-12-26

### Fixed
- **Strict Zero-Fabrication API Sync ("No data" by default):** Removed all hardcoded fallback values (`58 bpm`, `55 ms`, `7h 00m`, `Body Battery 75`, `Stress 30`, `Resp 14.0`, `SpO2 96.5%`) in `GarminDtoMapper`. Missing measurements remain `0`/`null`, are ignored by Baseline/Radar/Readiness/FitnessAge/DailyPulse engines so they never distort averages or trigger false alerts, and render honestly as `—` / *No data*.
- **Exact Garmin Body Battery & Sleep Score (Room v5 `MIGRATION_4_5`):** Stored and displayed Garmin's exact `mostRecentValue`, `chargedValue`, `drainedValue`, and `sleepScores.overall.value` directly instead of simulating Body Battery drain by clock hour or confusing `chargedValue` with morning peak.
- **Honest GPS Route Rendering (No Synthetic Blobs):** Fetches real `geoPolylineDTO.polyline` coordinates from Garmin `activity-service/activity/{id}/details` when available, removes synthetic blob shapes, and displays a clean straight route line (*No exact GPS track*) whenever no exact GPS track exists.

## [1.3.1] - 2026-12-26

### Added
- **Algorithms & Formulas Lab (Geek Mode):** New *Settings → Algorithms & Formulas* screen displaying exact mathematical formulas with today's live plugged-in values, quick presets (*Balanced, HRV-First, Sleep-First, Athlete*), clipboard trace export, and live sliders to customize Readiness weights, Z-score sensitivity, Baseline window, Health Radar thresholds, Sleep Score weights, Strain scale, Recovery multiplier, Muscle recovery τ, Caffeine half-life, and Workout sweat rate (persisted in DataStore & JSON Backup).

### Fixed
- **Clean Data Wipe When Selecting Garmin Personal API:** Fixed an issue where Demo Mode data (metrics, activities, gear, supplements) was eagerly seeded before onboarding finished and persisted after switching to Garmin Personal API. Demo data is now only seeded after Demo Mode is chosen, switching to Garmin Personal API automatically wipes all previous test data, *Today* displays a clean empty sync prompt until real data arrives, and *Settings → Data Source* includes a 1-tap **Clear local data** button.

## [1.3.0] - 2026-12-25

### Added
- **HRV Status (7-Day Rolling vs 21–30d Personal Baseline):** Dedicated Garmin-style `HrvStatusBandChart` in *Health* showing your 7-day rolling HRV curve over your green personal balanced band (`Balanced / Unbalanced / Low / Poor`).
- **Load Focus (28-Day Aerobic & Anaerobic Balance):** Garmin-style 3-bar chart in *Sport* tracking 4-week Low Aerobic (Z1–Z2), High Aerobic (Z3–Z4), and Anaerobic (Z5) load against optimal target ranges with actionable guidance.
- **Body Battery Factors Breakdown:** Detailed charge/drain factor list inside the Body Battery sheet (*Overnight Sleep, Nap Recharge, Workout Strain, Daytime Stress, Late Caffeine*).
- **Sleep Coach & 1-Tap Nap Logger:** Dynamic tonight sleep need combining base goal, daily strain, sleep debt payback, and logged naps (`+15 / +20 / +45 / +90 min`), immediately updating Sleep Coach and Body Battery.
- **In-App Morning Report:** Optional 3-second daily briefing modal shown once per morning (toggleable in *Settings → Notifications* and replayable anytime from *Today*).
- **90D & 1Y Health Trends + Monthly Calendar History:** Expanded *Health* Trends to `7D | 30D | 90D | 1Y` (with automatic weekly/biweekly aggregation) and added a Monthly Calendar sheet to inspect any historical day's complete wellness & workout snapshot.
- **Strength Builder Lite & 8-Muscle Recovery Map (`Bevel`-inspired):** Full local strength logger (`StrengthBuilderScreen` + `StrengthAndMuscleEngine`) tracking weekly tonnage, estimated 1RM (Epley) PRs, and exponential recovery freshness (0–100%) across 8 muscle groups.
- **Room v4 (`MIGRATION_3_4`) & Backup `schemaVersion = 3`:** Preserves all existing data cleanly while adding `nap_logs` and `strength_sets` (backward compatible with v1/v2 JSON backups).

## [1.2.1] - 2026-12-25

### Fixed
- **Garmin Connect Personal API HTTP 401 Fix:** Migrated `GarminPersonalApiService` and `GarminPersonalApiDataSource` from the commercial partner host (`apis.garmin.com`) to the official Personal API host (`https://personal.connectapi.garmin.com/`) with the required two-step authentication flow: `POST /personalapitoken-service/personal-api/personal-api-key/token` (`Authorization: ApiKey <key>`) to obtain a 24h JWT, followed by `Authorization: Bearer <JWT>` calls to `usersummary-service/v2/dailysummaries`, `sleep-service/sleep/dailySleepSummariesByDate`, `hrv-service/hrv/daily/{startDate}/{endDate}`, and `activitylist-service/activities/search/activities` with automatic 28-day window chunking and lenient nested JSON parsing.
- **API Key Sanitization & Cipher Testing:** Added `ApiTokenSanitizer` (strips whitespace, `\r`, `\n`, quotes, and accidental `ApiKey`/`Bearer` prefixes) and JVM unit tests covering the full AES-256-GCM encrypt/decrypt round-trip.

### Added
- **Connection Diagnostics (API Debug) Panel:** Added a token-safe expandable diagnostics card in *Settings → Data Source* showing the exact URL called, masked token preview & auth header format, HTTP status code, `WWW-Authenticate` header, server response preview (up to 400 chars), and a 1-tap **Copy report** button.

## [1.2.0] - 2026-12-25

### Added
- **Compact High-Density Today Dashboard (`TodayScreen` + `DailyPulseEngine`):** Redesigned the Today screen so key biometrics fit cleanly above the fold without scrolling:
  - **Compact Horizontal Readiness Hero:** Animated `94.dp` Readiness Ring paired with *"What today?"* plan and a **Daily Strain (`0.0–21.0`) vs Readiness-Adaptive Target** bar.
  - **Body Battery & Day Stress Tile:** Live energy reserve estimate, overnight charge (`+X`), daytime drain (`−Y`), morning peak marker gauge, stress pill, 7-day sparkline, and tap-to-inspect detail sheet.
  - **Sleep Quality Score (`0–100`) Tile:** Weighted composite score (Duration 35%, Deep+REM 30%, Continuity 20%, Night Calm 15%), grade badge, stages bar, suggested bedtime, and 4-factor breakdown BottomSheet.
  - **Heart Rate & Autonomic Nervous System (ANS) Balance Tile:** Resting HR (`bpm`), HRV (`ms`), Restorative/Balanced/Strained ANS status, 7-day HRV sparkline, and detail BottomSheet.
  - **Weekly WHO Intensity Minutes (`150 min/week`):** Live 7-day cardio goal badge inside the Movement tile + dedicated long-term progress card.
  - **Compact Hydration (`+250 ml`) & Caffeine Strip + Expressive Quick-Action Pills:** Above-the-fold water/caffeine logging (tapping Caffeine opens full decay curve sheet) plus 1-tap Fitness Age, Streak/Shield, 2-min Breathe, and Wrapped pills.

### Changed
- **Visual Cohesion & Research-Backed Information Architecture:** Unified Material 3 Expressive containment tokens (`GarnewTokens`), subtle card hairline borders, editorial section headers (`GarnewSectionHeader`, `GarnewCardHeader`), and active Privacy Mode top-bar indicator across all tabs.
- **Sport & Workout Detail Polish:** Prioritized Hidden Fatigue & Recurring Pain alerts at the top of Sport, added interactive ACWR explanation sheet, placed Compare & `.FIT`/`.GPX` Import directly above Recent Workouts, and upgraded `ActivityDetailScreen` to a localized `2×2` summary Bento with grouped Route, Physiological Impact, and Feedback sections.
- **Health & Journal Clarity:** Reordered Health from immediate overnight biomarkers (Health Radar + calm collapsible Recovery Mode symptom tray) -> Fitness Age & 5 Pillars -> Circadian Energy Window & Weight Trend -> labeled `7D | 30D` Health Trends with a 1-tap section quick-jump strip; balanced Journal's 7-day calendar strip symmetrically across all screen widths and decluttered the Check-in header.

## [1.1.2] - 2026-12-25

### Fixed
- **Startup crash (`DateTimeException: Invalid value for HourOfDay: 24`):** Fixed a deterministic crash during Demo Mode hydration seeding (`DemoGarminDataSource.seedV11DemoSupplementsAndBody`) where days with 9 glasses computed `8 + 8 * 2 = 24` for `LocalDate.atTime(...)`, causing an immediate crash loop on launch. Hydration timestamps are now evenly spaced within `07:30–21:30` with strict bounds clamping and unit test coverage.
- **Startup resilience & R8 release rules:** Hardened `GarnewApp.onCreate` and `GarnewViewModel.init` with `runCatching` guards around background init, Health Connect checks, WorkManager scheduling, and Glance refreshes; added explicit R8 keep rules for `domain.model.**` serialization `Companion` objects, `androidx.health.connect.client.**`, `androidx.hilt.work.**`, and `GarnewApp`.

## [1.1.1] - 2026-12-25

### Added
- **Buy Me a Coffee section in Settings:** Added a warm Material 3 support card (*Kup kawę / Buy me a coffee*) with direct **Suppi.pl** and **Ko-fi** buttons at the top of Settings Hub.
- **Automatic Releases on `main`:** Pushing to `main` automatically reads `versionName` from `app/build.gradle.kts` and publishes signed GitHub Release & Galaxy Store artifacts without manual `v*` tagging.

## [1.1.0] - 2026-12-24

### Added
- **Android Health Connect (Opt-In, Read-Only):** Optional local read-only integration (`HealthConnectDataSource`) for Weight, Body Fat, Blood Pressure, Sleep, RHR, HRV, Steps, Exercise & Hydration merged cleanly with Garmin telemetry, plus required `HealthConnectRationaleActivity` and Android 13–15+ manifest intents.
- **Weight & Body Composition Trend (`WeightTrendEngine`):** Happy Scale / Libra–style 7-day EMA smoothed weight curve, weekly change rate, touch-scrubbable Canvas chart, 2-second quick weight logger, and Privacy Mode blur.
- **Adaptive Hydration & Caffeine Decay (`HydrationAndCaffeineEngine`):** Workout-adjusted daily water target with 1-tap `+250 ml` tile and pharmacokinetic caffeine half-life decay curve (4–6 h) showing projected bedtime mg and feeding `> 50 mg` nights into `HabitCorrelationEngine`.
- **Chronotype, Social Jetlag & 24h Energy Window (`CircadianEngine`):** Weekday vs weekend mid-sleep chronotype (*Early Lark / Balanced / Night Owl*), Social Jetlag pill, and 24-hour gradient Energy Window bar with live "Now" dot.
- **Optional 100% Offline Cycle Tracking (`CycleEngine`):** Disabled by default (opt-in in Profile), covered by Privacy Mode, and widens `HealthRadarEngine` luteal RHR/HRV tolerances to prevent false illness alerts.
- **Garnew Wrapped (`WrappedSummaryEngine` + `WrappedScreen`):** 5-slide animated Weekly (7D) / Monthly (30D) Stories recap with horizontal pager, progress bars, organic shapes, and PNG Share Card export.
- **Visual Breathing Exercise (`BreathingExerciseScreen`):** Full-screen organic Soft Scallop breathing guide (`Box 4-4-4-4`, `Sleep 4-7-8`, `Reset 4-6`), gentle eyes-closed `VibrationEffect` cues, and automatic Journal habit logging.
- **Native 1-Page A4 Health Summary PDF (`HealthPdfReportGenerator`):** Zero-dependency `android.graphics.pdf.PdfDocument` export with summary stats, vector RHR/HRV graph, illness episodes & pain logs, optional weight/cycle exclusions, and SAF export or Share Sheet.
- **Supplements & Watch Quick-Check:** Daily supplement check-off chips fed directly into `HabitCorrelationEngine`, plus quiet supplement reminder channel with one-tap watch *Mark taken* action.
- **Interactive Body Pain Map (`BodyPainMapSheet`):** Front/Back Compose Canvas silhouette with 9 tappable body regions, severity 1–3, and recurring 30-day pain pattern warnings linked to Gear Tracker items in `TrainingLoadEngine`.
- **3 Android Quick Settings Tiles:** `Garnew: +250 ml` (live subtitle progress without opening the app), `Garnew: Breathe` (Android 14+ PendingIntent safe), and `Garnew: Privacy`.
- **3 Jetpack Glance Home Screen Widgets:** Overview (`4×2`), compact Readiness Ring (`2×2`), and interactive Quick Actions bar (`4×1` with live `+250 ml` `ActionCallback`, Check-in & Breathe).
- **Room v3 (`MIGRATION_2_3`) & Backup `schemaVersion = 2`:** Safe migration preserving existing user data and backward-compatible JSON backup import for `schemaVersion = 1` files.

## [1.0.0] - 2026-12-24

### Added
- **Material 3 Expressive & Glanceable-First UI:** Spatial/Effects spring physics (`GarnewMotion`), organic Scallop/Clover/Squircle hero shapes (`ExpressiveShapes`), animated wavy progress bars, shape-morphing chips, touch-scrubbable Canvas charts with `CLOCK_TICK` haptics, micro-copy on cards + progressive disclosure BottomSheets, and 1-tap **Privacy Mode** (👁️ blur/mask + GPS home-zone trimming).
- **Today Hub (`Today`):** Hero animated **Readiness** ring, Bento **Movement** (wavy progress) & **Sleep** (stages strip + 7d Sleep Debt), **“What today?”** visual sport suggestion, pulsing **Health Radar** + Bedtime row, **Streaks with Illness Shield 🛡️**, instant Quick Check-in pills, and **Fitness Age** Scallop mini-hero.
- **Full Sport Hub (`Sport`):** **ACWR (7d/28d)** semicircle gauge & **Training Status** (*Productive, Maintaining, Recovery, Overreaching, Detraining*), dynamic **Recovery Time** countdown adjusted by sleep & HRV, **VO2 Max** trend with **5K/10K/HM race predictions** & **Personal Records (PR)**, **Hidden Fatigue** detector (low HR + high RPE), 12-week GitHub-style **Activity Heatmap**, **Then vs Now Form Comparator** (Aerobic Efficiency), **Gear Tracker** (shoes/bikes km limits + alerts), and **Local `.FIT` & `.GPX` Importer** (SAF, zero storage permissions).
- **Workout Detail & Share Cards (`ActivityDetailScreen`):** GPS route Canvas colored by Pace or HR Zone (with Privacy Mode start/end trimming), bouncy **RPE 1–10** + feeling slider, 5-zone HR distribution (**%HRmax / HRR Karvonen / %LTHR**), Aerobic/Anaerobic Training Effect, km Splits bars, touch-scrubbable telemetry (`HR / Pace / Elev / Cadence`), and **Share Card Generator** (Material You card or Transparent PNG overlay — also for Fitness Age).
- **Fitness Age, Health Radar & Embedded Trends (`Health`):** Organic Scallop Fitness Age Hero + Share Card, 5-pillar diverging Tornado chart, 5 overnight biomarker norm sliders, **Recovery Mode (Illness)** with **Illness Shield 🛡️** & 48h follow-up, plus embedded `7D`/`30D` interactive Sleep, HRV/RHR norm band, and Stress/Body Battery charts.
- **Habit Journal & Local Correlations (`Journal`):** 7-day dot strip, morphing habit/symptom chips, local correlation cards (4+ days with vs without), wavy progress bars for pending tags, and early symptom precursor detection.
- **Bilingual Support (EN default + PL):** Full `values/strings.xml` + `values-pl/strings.xml` localization with Per-App Language switcher (`System / English / Polski`).
- **Material You + 6 Pastels + Monochrome + AMOLED True Black:** Dynamic Color (Android 12+), Sage, Lavender, Peach, Sky, Sand, Blush, Monochrome, Light/Dark/System themes, and `#000000` AMOLED True Black.
- **Categorized Settings Hub & 3-Step Onboarding:** Calm skippable onboarding, HR zone method & thresholds, Gear Tracker, `.FIT`/`.GPX` import, AES-256-GCM **Android Keystore** Garmin Personal API token encryption, `allowBackup="false"`, and versioned **JSON SAF Backup** (never exporting API keys).
- **Distribution Flavors (`github` & `galaxy`):** Dedicated `github` flavor with built-in GitHub Releases In-App Updater and `galaxy` flavor strictly omitting `REQUEST_INSTALL_PACKAGES` for Samsung Galaxy Store.
- **Garmin Watch Notifications & Glance Widget:** Watch-optimized Morning Brief (with “What today?”), interactive Health Radar alerts, interactive Post-Workout RPE quick actions (*Easy / Moderate / Hard*), Gear wear alerts, WorkManager sync, and Jetpack Glance widget.
- **Voluntary Support Card & Documentation:** Non-intrusive delayed support prompt (Suppi.pl / Ko-fi), bilingual Privacy Policy, Source-Available License, CI/Release workflows, and interactive 4-tab GitHub Pages demo (`docs/index.html`).
