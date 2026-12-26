# Privacy Policy / Polityka Prywatności — Garnew

*Last updated / Ostatnia aktualizacja: 2026*

---

## 🇬🇧 English

### 1. Local-First by Design
**Garnew** is a 100% local-first personal wellness application for Android.
- **No ads**, **no third-party analytics**, **no crash trackers**, **no telemetry**, and **no developer backend servers**.
- All health metrics (HRV, RHR, sleep stages, steps, Body Battery, stress, respiration, SpO2, activities), habit journal entries, symptom logs, and personal baselines are stored **exclusively on your device** in a local SQLite (Room) database and DataStore Preferences.
- Android automatic cloud backup is explicitly disabled (`android:allowBackup="false"`, `android:fullBackupContent="false"`), so your health history is never silently synced to third-party cloud backup services.

### 2. Garmin Connect Personal API Token
- If you choose to connect your Garmin account, your **Garmin Connect Personal API token** is encrypted locally using **AES-256-GCM** backed by **Android Keystore**.
- The token is transmitted **only** directly from your device over HTTPS to official Garmin Personal API servers (`https://personal.connectapi.garmin.com/`) to fetch your own wellness summaries, FIT activities, and biometrics.
- **On-Device Local AI & ML (`llama.cpp`):** Optional open-weights `.gguf` models are downloaded only when you explicitly tap *Download GGUF* (from HuggingFace) or import your own `.gguf` via SAF, stored privately in app storage, and executed **100% offline** — zero prompts, health numbers, or AI reviews ever leave your phone.
- The token is **never** sent to the developer or any third party, and is **never** included in plain-text JSON backups exported via Android Storage Access Framework (SAF).

### 3. Manual Backups, Health Connect, Local `.FIT`/`.GPX`, PDF & Updates
- **Android Health Connect (Opt-In, Read-Only):** If you explicitly connect Health Connect, Garnew reads only the health categories you grant (weight, body fat, blood pressure, sleep, RHR, HRV, steps, exercise, hydration) strictly on-device to merge with your local database. Health Connect data is never uploaded, sold, shared, or sent to any server or AI.
- **Offline Cycle, Weight & PDF Reports:** Optional Cycle Tracking is disabled by default; cycle logs, weight trends, pain maps, and A4 PDF Health Summaries (`PdfDocument`) are created 100% locally on your device, covered by Privacy Mode, and support excluding sensitive sections before exporting.
- **JSON Backups & `.FIT`/`.GPX` Import (SAF):** Backups (`schemaVersion = 2`, backward-compatible with `v1`) and local workout imports (`.FIT` and `.GPX`) are processed 100% locally only when you explicitly choose a file via the Android system file picker (`CreateDocument` / `OpenDocument`). Garnew requests zero broad storage permissions.
- **Privacy Mode & Share Cards:** Enabling Privacy Mode blurs sensitive numbers and automatically hides the start and end (~15%) of GPS tracks both on screen and in locally generated PNG Share Cards.
- **In-App Updater (GitHub edition only):** When you manually tap *Check for updates*, Garnew queries the public GitHub Releases API (`https://api.github.com/repos/Filmowca/Garnew/releases/latest`) to check for a newer signed APK. The Samsung Galaxy Store edition does not include the updater and makes no GitHub API requests.

### 4. Medical Disclaimer (Non-Medical Notice)
Garnew (including Readiness, Fitness Age, Aging Pace, Health Radar, Recovery Mode, and Habit Correlations) is provided **strictly for general wellness and informational purposes**. It is **not** a medical device and does **not** provide medical advice, diagnosis, prevention, or treatment of any disease or medical condition. Always consult a qualified healthcare professional regarding any symptoms, health concerns, or medical decisions.

### 5. Trademark Notice
**Garnew** is an independent personal project and is **not** affiliated with, endorsed by, or sponsored by **Garmin Ltd.** or **WHOOP, Inc.** All product names and trademarks belong to their respective owners.

---

## 🇵🇱 Polski

### 1. Zasada 100% Local-First
**Garnew** to w 100% lokalna aplikacja wellness na system Android.
- **Zero reklam**, **zero analityki**, **zero trackerów**, **zero telemetrii** i **zero serwerów twórcy**.
- Wszystkie metryki zdrowotne (HRV, RHR, fazy snu, kroki, Body Battery, stres, oddech, SpO2, aktywności), wpisy w Dzienniku nawyków i objawów oraz osobiste normy są przechowywane **wyłącznie na Twoim telefonie** w lokalnej bazie Room (SQLite) oraz DataStore Preferences.
- Automatyczna kopia zapasowa Androida w chmurze jest jawnie wyłączona (`android:allowBackup="false"`, `android:fullBackupContent="false"`), dzięki czemu historia zdrowia nie opuszcza urządzenia bez Twojej wiedzy.

### 2. Klucz Garmin Connect Personal API
- Jeśli połączysz swoje konto Garmin, Twój **token Garmin Connect Personal API** jest szyfrowany lokalnie algorytmem **AES-256-GCM** z kluczem przechowywanym w **Android Keystore**.
- Token jest wysyłany **wyłącznie bezpośrednio z Twojego telefonu** po szyfrowanym połączeniu HTTPS na oficjalne serwery Garmin Personal API (`https://personal.connectapi.garmin.com/`), aby pobrać Twoje własne dane, pliki `.FIT` i biometrię.
- **Lokalne AI i ML na urządzeniu (`llama.cpp`):** Opcjonalne modele `.gguf` są pobierane wyłącznie na wyraźne kliknięcie użytkownika (z HuggingFace) lub wgrywane lokalnie z pamięci telefonu (SAF), przechowywane w prywatnej pamięci aplikacji i uruchamiane **w 100% offline** — żadne pytania, liczby zdrowotne ani raporty AI nie opuszczają telefonu.
- Token **nigdy** nie trafia do twórcy aplikacji ani osób trzecich i **nigdy** nie jest zapisywany w jawnym tekście w plikach kopii zapasowej JSON (SAF).

### 3. Ręczne kopie zapasowe, Health Connect, `.FIT`/`.GPX`, PDF i aktualizacje
- **Android Health Connect (Opcjonalne, tylko odczyt):** Jeśli świadomie połączysz Health Connect, Garnew odczytuje wyłącznie wybrane kategorie (waga, tkanka tłuszczowa, ciśnienie, sen, RHR, HRV, kroki, treningi, nawodnienie) w 100% lokalnie na urządzeniu. Dane z Health Connect nigdy nie są wysyłane na zewnętrzne serwery ani do AI.
- **Moduł cyklu offline, waga i raporty PDF:** Opcjonalne śledzenie cyklu jest domyślnie wyłączone; wpisy cyklu, trend wagi, mapa bólu oraz 1-stronicowe raporty PDF A4 (`PdfDocument`) działają w 100% lokalnie, są objęte Trybem Prywatności i pozwalają wykluczyć dane wrażliwe przed eksportem.
- **Kopia zapasowa JSON i import `.FIT`/`.GPX` (SAF):** Kopie zapasowe (`schemaVersion = 2`, kompatybilne wstecz z `v1`) oraz import `.FIT`/`.GPX` działają w 100% offline przez systemowy picker Androida bez uprawnień dostępu do pamięci.
- **Tryb Prywatności i karty udostępniania:** Włączenie Trybu Prywatności rozmywa wrażliwe liczby i automatycznie ucina początek oraz koniec (~15%) śladu GPS na ekranie i na lokalnie generowanych kartach PNG.
- **Aktualizacje w aplikacji (wyłącznie edycja GitHub):** Po kliknięciu *Sprawdź aktualizacje* aplikacja odpytuje publiczne API GitHub Releases (`https://api.github.com/repos/Filmowca/Garnew/releases/latest`). Edycja na Samsung Galaxy Store nie zawiera modułu aktualizatora.

### 4. Zastrzeżenie niemedyczne (Medical Disclaimer)
Wszystkie wskaźniki i komunikaty w aplikacji Garnew (w tym Gotowość, Wiek Sprawnościowy, Tempo Starzenia, Radar Zdrowia, Tryb Regeneracji i Korelacje Nawyków) mają **wyłącznie charakter informacyjny i prozdrowotny (wellness)**. Garnew **nie jest wyrobem medycznym** i **nie zastępuje** porady lekarskiej, diagnozy ani leczenia. W razie niepokojących objawów zawsze skonsultuj się z lekarzem.

### 5. Zastrzeżenie znaków towarowych
**Garnew** jest niezależnym projektem niepowiązanym, niesponsorowanym ani nieautoryzowanym przez **Garmin Ltd.** ani **WHOOP, Inc.** Wszelkie nazwy i znaki towarowe należą do ich właścicieli.
