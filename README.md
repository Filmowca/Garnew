<p align="center">
  <strong>🇬🇧 English</strong> &nbsp;|&nbsp; <a href="README.pl.md">🇵🇱 Polski</a>
</p>

<h1 align="center">Garnew</h1>

<p align="center">
  <strong>A calm, 100% local-first Material 3 Expressive wellness &amp; sport hub for Garmin users on Android.</strong><br/>
  Readiness · ACWR &amp; Sport Hub · Fitness Age · Health Radar · Habit Correlations · Zero cloud servers · Zero ads.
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

**Garnew** is a native Android companion built with **Kotlin + Jetpack Compose (Material 3 / Material You)** designed as a friendly, everyday alternative to the standard Garmin Connect dashboard. Inspired by the clarity of **WHOOP** (Readiness, Fitness Age, Health Radar / Recovery Mode, and Habit Journal correlations), Garnew runs **100% deterministic statistical engines locally on your phone** — no paid subscriptions, no AI APIs, no ads, and no tracking.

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

- **Material 3 Expressive & Glanceable-First UI:** Spatial/effects spring animations, organic Soft Scallop & Clover hero shapes, animated wavy progress bars, touch-scrubbable Canvas charts with haptics, and max 3–6 word micro-captions on cards (full context opens in a BottomSheet on tap).
- **1-Tap Privacy Mode (👁️):** Instantly blurs sensitive metrics (exact age, HRV/RHR, journal notes) and trims the start & end (~15%) of GPS tracks around your home — ideal for screenshots and sharing.
- **Today Hub:** Hero **Readiness (0–100%)** ring, Bento **Movement** (wavy progress + adaptive goal) & **Sleep** (stages strip + 7-day Sleep Debt), **“What today?”** visual sport suggestion, pulsing **Health Radar** + Bedtime, **Streaks with Illness Shield 🛡️**, instant Quick Check-in pills, and **Fitness Age** mini-hero.
- **Full Sport Hub (`Sport`):** **ACWR (7d vs 28d)** semicircle gauge & **Training Status** (*Productive, Maintaining, Recovery, Overreaching, Detraining*), dynamic **Recovery Time** adjusted by sleep & HRV, **VO2 Max** trend with **5K/10K/HM race predictions** & **Personal Records (PR)**, **Hidden Fatigue** detector (low HR + high RPE), 12-week GitHub-style **Activity Heatmap**, **Then vs Now Form Comparator** (Aerobic Efficiency), **Gear Tracker** (shoes/bikes km limits + alerts), and **Local `.FIT` & `.GPX` Importer** (SAF, zero storage permissions).
- **Workout Detail & Share Cards:** GPS route Canvas colored by Pace or HR Zone, bouncy **RPE 1–10** + feeling slider, configurable 5-zone HR distribution (**%HRmax / HRR Karvonen / %LTHR**), Aerobic/Anaerobic Training Effect, km Splits bars, touch-scrubbable telemetry (`HR / Pace / Elev / Cadence`), and **Share Card Generator** (Material You card or Transparent PNG overlay — also available for Fitness Age).
- **Fitness Age, Health Radar & Embedded Trends (`Health`):** Organic Scallop Fitness Age Hero + Share Card, 5-pillar diverging Tornado chart, 5 overnight biomarker norm sliders (**HRV, RHR, Respiration, Overnight Stress, SpO2**), **Recovery Mode (Illness)** with **Illness Shield 🛡️** & 48h check-in, plus embedded `7D`/`30D` interactive Sleep, HRV/RHR norm band, and Stress/Body Battery charts.
- **5-Second Habit Journal & Local Correlations (`Journal`):** 7-day dot strip, shape-morphing habit & symptom chips, concrete next-morning correlation cards (`+11% Readiness`, `-15% HRV`, `+18 min deep sleep`), wavy progress bars for pending tags, and early symptom precursor detection.
- **Material You + 6 Pastels + Monochrome + AMOLED True Black:** Dynamic Color on Android 12+, plus **Sage, Lavender, Peach, Sky, Sand, Blush, Monochrome**, Light/Dark/System modes, and **AMOLED True Black** (`#000000` canvas, `#121212` cards).
- **Garmin Watch-Friendly Notifications & Glance Widget:** Morning Brief (with “What today?”), interactive Health Radar alerts, interactive Post-Workout RPE quick actions (*Easy / Moderate / Hard*), Gear wear alerts, and wallpaper-adaptive Jetpack Glance widget.
- **45-Day Demo Mode + Official Garmin Personal API + JSON SAF Backup:** Explore immediately with 45 days of coherent demo data (~20 GPS workouts + 2 gear items), connect your own Garmin Personal API token (AES-256-GCM **Android Keystore**), or export/import full JSON backups (API key never exported).
- **Full Bilingual Support (EN / PL):** English default + polished Polish, switchable per-app via **System / English / Polski**.
- **Android Health Connect (Opt-In, Read-Only):** Optional local read-only sync for weight, body fat, blood pressure, sleep, RHR, HRV, steps, hydration & third-party workouts merged cleanly with Garmin watch telemetry.
- **Weight Trend, Hydration & Caffeine Decay:** Happy Scale–style 7-day EMA weight trend (blurred in Privacy Mode), adaptive workout-adjusted water goal (`+250 ml` 1-tap), and pharmacokinetic caffeine decay curve ($t_{1/2}$ configurable 4–6 h) linked to `HabitCorrelationEngine`.
- **Chronotype, Social Jetlag & 24h Energy Window:** Weekday vs weekend mid-sleep chronotype, Social Jetlag pill, and 24-hour Focus Peak / Dip / Wind-down gradient bar.
- **Optional 100% Offline Cycle Tracking:** Disabled by default; stored exclusively on-device, covered by Privacy Mode, and adjusts `HealthRadarEngine` luteal tolerances to prevent false illness alerts.
- **Garnew Wrapped, Visual Breathing, PDF Export & Body Pain Map:** 5-slide animated Weekly/Monthly Stories recap, 2-minute haptic Breathing Exercise (`4-4-4-4`, `4-7-8`, `4-6`), native 1-page A4 **Health Summary PDF** (`PdfDocument`), Supplements check-off with watch actions, interactive Front/Back **Body Pain Map** with recurring-pain alerts, **3 Quick Settings Tiles** (`+250 ml`, `Breathe`, `Privacy`), and **3 Jetpack Glance Widgets** (`4×2`, `2×2`, `4×1`).

---

## Privacy & Permissions Transparency

Garnew runs **100% locally on your device**. Android cloud auto-backup is disabled (`allowBackup="false"`), there are zero analytics SDKs, and your Garmin Personal API token is encrypted using AES-256-GCM in **Android Keystore**.

| Permission | Editions | Purpose on Device |
| :--- | :--- | :--- |
| `INTERNET` | GitHub & Galaxy | Direct HTTPS calls from your phone to official Garmin Connect Personal API (`apis.garmin.com`) when you opt in; in the GitHub edition, also checks GitHub Releases when you tap *Check for updates*. |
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

**Is any of my health data collected or sent to AI?**
No. Zero health data leaves your device. All analytics run deterministically in local Kotlin code.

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

- **Stack:** Kotlin `2.0.21`, Jetpack Compose (Material 3), Clean Architecture + MVVM, Room, DataStore + Android Keystore, Hilt, WorkManager, Jetpack Glance, Retrofit + Kotlinx Serialization.
- **SDK:** `minSdk = 26`, `targetSdk = 35`, `compileSdk = 35`, JDK 17, Gradle `8.11.1`.

```bash
# Run unit tests (domain engines, DTO mapper, updater asset selection)
./gradlew testGithubDebugUnitTest

# Build debug APKs for both distribution flavors
./gradlew assembleGithubDebug assembleGalaxyDebug

# Build R8-minified release APKs (uses KEYSTORE_* env vars when present)
./gradlew assembleGithubRelease assembleGalaxyRelease
```
