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
- The token is transmitted **only** directly from your device over HTTPS to official Garmin servers (`https://apis.garmin.com/`) to fetch your own wellness summaries and activities.
- The token is **never** sent to the developer or any third party, and is **never** included in plain-text JSON backups exported via Android Storage Access Framework (SAF).

### 3. Manual Backups & Updates
- **JSON Backups (SAF):** Backups are created only when you explicitly tap *Export* or *Import* via the Android system file picker (`CreateDocument` / `OpenDocument`). Garnew requests zero broad storage permissions.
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
- Token jest wysyłany **wyłącznie bezpośrednio z Twojego telefonu** po szyfrowanym połączeniu HTTPS na oficjalne serwery Garmina (`https://apis.garmin.com/`), aby pobrać Twoje własne dane.
- Token **nigdy** nie trafia do twórcy aplikacji ani osób trzecich i **nigdy** nie jest zapisywany w jawnym tekście w plikach kopii zapasowej JSON (SAF).

### 3. Ręczne kopie zapasowe i aktualizacje
- **Kopia zapasowa JSON (SAF):** Eksport i import działają wyłącznie na wyraźne polecenie użytkownika przez systemowy wybór plików Androida (`CreateDocument` / `OpenDocument`) — aplikacja nie prosi o uprawnienia dostępu do pamięci.
- **Aktualizacje w aplikacji (wyłącznie edycja GitHub):** Po kliknięciu *Sprawdź aktualizacje* aplikacja odpytuje publiczne API GitHub Releases (`https://api.github.com/repos/Filmowca/Garnew/releases/latest`). Edycja na Samsung Galaxy Store nie zawiera modułu aktualizatora.

### 4. Zastrzeżenie niemedyczne (Medical Disclaimer)
Wszystkie wskaźniki i komunikaty w aplikacji Garnew (w tym Gotowość, Wiek Sprawnościowy, Tempo Starzenia, Radar Zdrowia, Tryb Regeneracji i Korelacje Nawyków) mają **wyłącznie charakter informacyjny i prozdrowotny (wellness)**. Garnew **nie jest wyrobem medycznym** i **nie zastępuje** porady lekarskiej, diagnozy ani leczenia. W razie niepokojących objawów zawsze skonsultuj się z lekarzem.

### 5. Zastrzeżenie znaków towarowych
**Garnew** jest niezależnym projektem niepowiązanym, niesponsorowanym ani nieautoryzowanym przez **Garmin Ltd.** ani **WHOOP, Inc.** Wszelkie nazwy i znaki towarowe należą do ich właścicieli.
