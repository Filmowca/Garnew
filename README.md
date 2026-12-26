<p align="center">
  <strong>🇬🇧 English</strong> &nbsp;|&nbsp; <a href="README.pl.md">🇵🇱 Polski</a>
</p>

<h1 align="center">Garnew</h1>

<p align="center">
  <strong>A calm, 100% local-first Material 3 Expressive wellness, sport &amp; on-device AI hub for Garmin users on Android.</strong><br/>
  Garmin Personal API · Local AI (llama.cpp GGUF &amp; On-Device ML) · Zero Guesswork · Strength &amp; Sport Hub · Zero Cloud · Zero Ads.
</p>

<p align="center">
  <a href="https://filmowca.github.io/Garnew/">Live Demo</a> ·
  <a href="#download--updates">Download</a> ·
  <a href="#features">Features</a> ·
  <a href="#privacy--permissions-transparency">Privacy</a> ·
  <a href="PRIVACY_POLICY.md">Privacy Policy</a> ·
  <a href="#faq">FAQ</a> ·
  <a href="#support-the-project">Support</a>
</p>

---

**Garnew** is a native Android companion built with **Kotlin + Jetpack Compose (Material 3 Expressive / Material You)** — designed as a clean, privacy-first alternative to the everyday Garmin Connect dashboard. It pulls **all official Garmin Connect Personal API v1.0.0 data directly to your phone**, enforces a strict **zero-guesswork rule** (*Garmin API* first → *Calculated from API* second → missing metrics hidden), and combines **deterministic sports-science engines** with a **100% offline On-Device AI & ML suite** (`llama.cpp` GGUF + local Mahalanobis/Ridge/Holt ML) — with zero cloud AI, zero subscriptions, zero ads, and zero tracking.

> **Informational Notice:** Garnew is an independent wellness project not affiliated with Garmin Ltd. or WHOOP, Inc. Metrics and insights are for general informational wellness only and do not constitute medical advice or diagnosis.

---

## Download & Updates

### 1. Direct APK (GitHub Releases — Recommended)
Download the latest signed `garnew-v*-github-release.apk` directly from the **[Releases page](https://github.com/Filmowca/Garnew/releases)**.

### 2. Built-in In-App Updater (`github` edition)
The GitHub edition includes a lightweight manual updater under **Settings → Backup & Updates**. It queries the official GitHub Releases API, selects only signed `*-github-release.apk` assets, verifies package integrity, and hands off to Android's system package installer via `FileProvider`.

### 3. Obtainium Support
Track and update Garnew automatically via **[Obtainium](https://github.com/ImranR98/Obtainium)** using this repository URL:
```text
https://github.com/Filmowca/Garnew
```
Obtainium automatically picks the signed `*-github-release.apk` asset from GitHub Releases.

### 4. Samsung Galaxy Store Edition (`galaxy` flavor)
A dedicated `galaxy` build flavor is published for **Samsung Galaxy Store**. It uses the exact same `applicationId` (`com.garnew.app`) and features, while cleanly omitting the built-in updater and `REQUEST_INSTALL_PACKAGES` permission. See [`store/galaxy/README.md`](store/galaxy/README.md).

### 5. Fallback / CI Debug Builds
Every push to `main` builds a testable `garnew-github-debug.apk` under the **[GitHub Actions](https://github.com/Filmowca/Garnew/actions)** tab.

---

## Screenshots & Visual Showcase

Visual showcase frames live in [`docs/screenshots/framed/`](docs/screenshots/framed/) (see [`docs/screenshots/README.md`](docs/screenshots/README.md) for framing instructions), or try all 8 color palettes live in the **[Interactive Web Demo](https://filmowca.github.io/Garnew/)**.

---

## Features

- **Full Official Garmin Personal API v1.0.0 Coverage & Zero-Guesswork Rule:** Connects directly to `personal.connectapi.garmin.com` (`ApiKey → 24h JWT`) pulling Daily Summaries, Sleep, HRV Status & Balanced Band, official **Fitness Age v2**, **VO₂ Max (MaxMet)**, **HR Zones v2** (auto-synced Z1–Z5/HRmax/LTHR), original **`.FIT` activity files** (100% real GPS tracks, per-second HR/pace/elevation/cadence/power & km splits), **24h Body Battery curves & events**, **Intraday Heart Rate curve**, **SpO₂ & Altitude Acclimation**, **Steps & Dynamic Step Goal**, **Weight & Weight Goal**, **Hydration**, **Nutrition**, and opt-in **Menstrual Cycle**. Every metric carries a `Garmin API` or `Calculated from API` badge, missing biometrics are hidden instead of guessed, and an immediate API health alert warns if your API connection fails.
- **100% Local On-Device AI & ML (`llama.cpp` GGUF + Pure-Kotlin ML):**
  - **On-Device ML (0 MB, <20 ms):** Shrinkage Mahalanobis multivariate anomaly risk, 5-day Holt trend forecasts (`HRV`, `RHR`, `Sleep`), and L2-regularized Ridge Regression personalized Readiness weights (1-tap apply to Algorithm Lab).
  - **Local GGUF LLM Coach & Reviews:** 1-tap verified open-weights downloads (**Qwen3 4B**, **Bielik 4.5B v3**, **Qwen3 8B**, **Qwen3 1.7B**) OR **BYOM** (import any custom `.gguf` file via SAF), streaming offline Q&A, and **Morning/Night/Day/Trend AI Reviews** saved to longitudinal local Room history and optionally delivered as phone & Garmin watch notifications.
- **Material 3 Expressive & Glanceable-First UI:** Spatial/effects spring animations, organic Soft Scallop & Clover hero shapes, animated wavy progress bars, touch-scrubbable Canvas charts with haptics, and max 3–6 word micro-captions on cards (full context opens in a BottomSheet on tap).
- **1-Tap Privacy Mode (👁️):** Instantly blurs sensitive metrics (exact age, HRV/RHR, weight, intraday HR, journal notes) and trims the start & end (~15%) of GPS tracks around your home — ideal for screenshots and sharing.
- **Compact High-Density Today Hub:** Horizontal **Readiness (0–100%)** Hero with **“What today?”** & **Daily Strain (0–21)**, core vitals Bento (**Body Battery**, **Sleep Quality Score**, **Heart/ANS**, **Movement & WHO 150m**), Expressive API tiles (**Intraday HR**, **24h Body Battery Curve**, **Garmin Nutrition**, **Local AI Review**), **Hydration (+250 ml)** & **Caffeine decay**, **Morning Report**, **Streaks with Illness Shield 🛡️**, and instant Quick Check-in pills.
- **Full Sport Hub & Strength Builder Lite (`Sport`):** **EWMA ACWR** & **Training Status**, **28-day Load Focus** (Low/High Aerobic & Anaerobic), sex-specific **Banister TRIMP**, dynamic **Recovery Time**, **VO₂ Max** with exact **Jack Daniels VDOT** 5K/10K/HM race predictions & **PRs**, **Hidden Fatigue** detector, 12-week **Activity Heatmap**, **Strength Builder Lite** (weekly tonnage, 1RM & 8-muscle recovery freshness map), **Then vs Now Form Comparator**, **Gear Tracker**, and local `.FIT`/`.GPX` SAF importer.
- **Workout Detail & Share Cards:** Real GPS route Canvas colored by Pace or HR Zone (or clean straight line when no exact GPS exists), bouncy **RPE 1–10**, auto-synced 5-zone HR distribution (**%HRmax / HRR Karvonen / %LTHR**), Training Effect, km Splits, touch-scrubbable telemetry, and **Share Card Generator** (Material You or Transparent PNG).
- **Health Hub (`Health`):** **Health Radar** (log-normal `ln(RMSSD)` HRV, clinical SpO₂ & respiration guardrails, Recovery Mode with 48h check-in), **HRV Status (7d vs baseline band)**, **Fitness Age Hero** & 5-pillar Tornado chart, **SpO₂ & Altitude Acclimation**, **Chronotype (`MSFsc`) / Social Jetlag / 24h Energy Window**, **Weight Trend** (time-aware EMA + Garmin Weight Goal), optional 100% offline **Cycle Tracking**, **90D/1Y Trends** & **Monthly Calendar History**.
- **Algorithms & Formulas Lab (Geek Mode):** Inspect exact deterministic formulas with today's live plugged-in numbers and tune Readiness weights, baseline window, Z-score thresholds, Sleep weights, Strain scale, muscle recovery τ, and caffeine half-life in real time.
- **5-Second Habit Journal & Local Correlations (`Journal`):** Shape-morphing habit/symptom chips, Supplements check-off, zero-pollution & Welch t-stat filtered next-morning correlations, and early symptom precursor detection.
- **Material You + 6 Pastels + Monochrome + AMOLED True Black & Bilingual EN/PL:** Dynamic Color + **Sage, Lavender, Peach, Sky, Sand, Blush, Monochrome**, **AMOLED True Black**, Per-App Language (**System / English / Polski**).
- **Android Health Connect (Opt-In, Read-Only), Wrapped, Breathing, PDF, QS Tiles & 3 Glance Widgets:** Local read-only Health Connect sync, 5-slide **Garnew Wrapped**, 2-minute haptic **Breathing Exercise**, 1-page A4 **Health Summary PDF** (`PdfDocument`), **Body Pain Map**, **3 Quick Settings Tiles** (`+250 ml`, `Breathe`, `Privacy`), **3 Glance Widgets** (`4×2`, `2×2`, `4×1`), and versioned JSON SAF backups (never exporting API keys or `.gguf` binaries).

---

## Privacy & Permissions Transparency

Garnew runs **100% locally on your device**. Android cloud auto-backup is disabled (`allowBackup="false"`), there are zero analytics SDKs, and your Garmin Personal API token is encrypted using AES-256-GCM in **Android Keystore**.

| Permission | Editions | Purpose on Device |
| :--- | :--- | :--- |
| `INTERNET` | GitHub & Galaxy | Direct HTTPS calls from your phone to official Garmin Connect Personal API (`personal.connectapi.garmin.com`), optional one-time download of open-weights `.gguf` models from HuggingFace when you tap *Download GGUF*, and (GitHub edition only) checking GitHub Releases when you tap *Check for updates*. |
| `ACCESS_NETWORK_STATE` | GitHub & Galaxy | Checks connectivity cleanly before background WorkManager syncs to preserve battery. |
| `POST_NOTIFICATIONS` | GitHub & Galaxy | Optional Morning Summary, Health Radar alerts (with watch quick actions), and 48h Recovery Mode check-in. |
| `RECEIVE_BOOT_COMPLETED` | GitHub & Galaxy | Allows Android WorkManager to reschedule your periodic background sync and morning brief after a device reboot. |
| `VIBRATE` | GitHub & Galaxy | Optional gentle eyes-closed haptic phase cues during the 2-minute Breathing Exercise. |
| `android.permission.health.READ_*` *(Opt-In)* | GitHub & Galaxy | Optional read-only access to Android Health Connect (weight, body fat, blood pressure, sleep, RHR, HRV, steps, exercise, hydration) — processed 100% locally on your phone when you explicitly connect. |
| `REQUEST_INSTALL_PACKAGES` | **GitHub only** *(removed in Galaxy)* | Used solely by the manual In-App Updater to hand off a verified signed APK to Android's package installer. |

Read the full bilingual **[Privacy Policy](PRIVACY_POLICY.md)**.

---

## FAQ

**Is Garnew free?**
Yes — 100% free for personal use, with zero ads, paywalls, or subscriptions.

**What does “Source-Available — Free for Personal Use” mean?**
You can freely inspect the entire source code to verify privacy, security, and formulas, and use the app for free personally. Copying, modifying, redistributing, or commercial use requires written permission from the author (see [`LICENSE`](LICENSE)).

**How do I get a Garmin Personal API key?**
1. Sign in at `connect.garmin.com` in your browser.
2. Open `connect.garmin.com/app/settings/personalApiToken` and generate a personal token.
3. In Garnew, open **Settings → Data Source**, switch to **Garmin API**, paste the token (encrypted via Android Keystore), and tap **Test & sync now**.

**Is any of my health data collected or sent to cloud AI?**
No. Zero health data leaves your device. All analytics, On-Device ML (Mahalanobis/Ridge/Holt), and local GGUF LLM inference (`llama.cpp`) run 100% offline directly on your phone.

**Is Garnew affiliated with Garmin or a medical device?**
No. Garnew is an independent personal project and is strictly for general wellness awareness — never medical advice or diagnosis.

**How do updates work?**
On the GitHub edition, tap **Settings → Backup & Updates → Check for updates** or track the repo in **Obtainium**. On the Galaxy edition, updates arrive directly via **Samsung Galaxy Store**.

---

## Support the Project

Garnew is developed independently in spare time and kept free and ad-free. If it helps make your mornings calmer, voluntary support is always appreciated — see [`SUPPORT.md`](SUPPORT.md).

---

## License & Transparency

Copyright © 2026 Filmowca. All rights reserved.
Licensed under **Source-Available — Free for Personal Use (All Rights Reserved)**. See [`LICENSE`](LICENSE).

---

## Credits & Acknowledgements

- Inspired by the visual clarity of **WHOOP** and modern **Android Material You** design principles.
- Built with Kotlin, Jetpack Compose, Material 3, Room, DataStore, Hilt, WorkManager, Jetpack Glance, Retrofit, and OkHttp.

---

## Build & Tech

- **Stack:** Kotlin `2.2.21`, Jetpack Compose (Material 3 Expressive), Clean Architecture + MVVM, Room v9, DataStore + Android Keystore, Hilt, WorkManager, Jetpack Glance, Health Connect, `llama.cpp` (`com.llamatik:library-android`), Retrofit + Kotlinx Serialization.
- **SDK:** `minSdk = 26`, `targetSdk = 35`, `compileSdk = 36`, JDK 17, Gradle `8.11.1`, AGP `8.9.1`.

```bash
# Run unit tests (domain engines, DTO mapper, updater asset selection)
./gradlew testGithubDebugUnitTest

# Build debug APKs for both distribution flavors
./gradlew assembleGithubDebug assembleGalaxyDebug

# Build R8-minified release APKs (uses KEYSTORE_* env vars when present)
./gradlew assembleGithubRelease assembleGalaxyRelease
```
