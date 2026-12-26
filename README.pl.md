<p align="center">
  <a href="README.md">🇬🇧 English</a> &nbsp;|&nbsp; <strong>🇵🇱 Polski</strong>
</p>

<h1 align="center">Garnew</h1>

<p align="center">
  <strong>Spokojny, w 100% lokalny hub Wellness, Sport i On-Device AI w stylu Material 3 Expressive dla użytkowników Garmin na Androida.</strong><br/>
  Garmin Personal API · Lokalne AI (llama.cpp GGUF i ML na telefonie) · Zero domysłów · Sport &amp; Siła · Zero chmury · Zero reklam.
</p>

<p align="center">
  <a href="https://filmowca.github.io/Garnew/">Demo na żywo</a> ·
  <a href="#pobieranie-i-aktualizacje">Pobierz</a> ·
  <a href="#funkcje">Funkcje</a> ·
  <a href="#prywatność-i-przejrzystość-uprawnień">Prywatność</a> ·
  <a href="PRIVACY_POLICY.md">Polityka prywatności</a> ·
  <a href="#faq">FAQ</a> ·
  <a href="#wsparcie-projektu">Wsparcie</a>
</p>

---

**Garnew** to natywna aplikacja na Androida napisana w **Kotlin + Jetpack Compose (Material 3 Expressive / Material You)** — zaprojektowana jako nowoczesny, w 100% prywatny zamiennik codziennego widoku Garmin Connect. Pobiera **wszystkie oficjalne dane z Garmin Connect Personal API v1.0.0 prosto na telefon**, przestrzega żelaznej zasady **zero domysłów** (najpierw *Garmin API* → potem *Wyliczone z API* → brak danych wejściowych ukrywa wskaźnik) i łączy **sprawdzone naukowo silniki fizjologii** ze **100% lokalnym AI i ML na telefonie** (`llama.cpp` GGUF + lokalny Mahalanobis/Ridge/Holt) — bez chmury AI, bez abonamentów, bez reklam i bez śledzenia.

> **Zastrzeżenie informacyjne:** Garnew to niezależny projekt wellness niepowiązany z Garmin Ltd. ani WHOOP, Inc. Wskaźniki mają wyłącznie charakter informacyjny i nie stanowią porady ani diagnozy medycznej.

---

## Pobieranie i aktualizacje

### 1. Bezpośredni plik APK (GitHub Releases — zalecane)
Pobierz najnowszy podpisany plik `garnew-v*-github-release.apk` ze strony **[Releases](https://github.com/Filmowca/Garnew/releases)**.

### 2. Wbudowany aktualizator w aplikacji (edycja `github`)
Edycja GitHub posiada lekki, ręczny aktualizator w **Ustawienia → Kopia zapasowa i aktualizacje**. Pobiera metadane z GitHub Releases API, wybiera wyłącznie podpisane pliki `*-github-release.apk`, weryfikuje integralność paczki i uruchamia systemowy instalator Androida przez `FileProvider`.

### 3. Wsparcie dla Obtainium
Możesz wygodnie aktualizować Garnew przez **[Obtainium](https://github.com/ImranR98/Obtainium)**, dodając adres repozytorium:
```text
https://github.com/Filmowca/Garnew
```

### 4. Edycja Samsung Galaxy Store (`galaxy` flavor)
Dedykowana edycja `galaxy` (to samo `applicationId = com.garnew.app` i ten sam klucz podpisu) całkowicie ukrywa aktualizator w aplikacji i **nie deklaruje** uprawnienia `REQUEST_INSTALL_PACKAGES`. Szczegóły publikacji w [`store/galaxy/README.md`](store/galaxy/README.md).

### 5. Buildy podglądowe (Fallback / CI)
Każdy `push` na gałąź `main` buduje plik `garnew-github-debug.apk` dostępny w zakładce **[GitHub Actions](https://github.com/Filmowca/Garnew/actions)**.

---

## Zrzuty ekranu i podgląd

Zrzuty ekranu trafiają do katalogu [`docs/screenshots/framed/`](docs/screenshots/framed/) (instrukcja w [`docs/screenshots/README.md`](docs/screenshots/README.md)). Możesz też od razu wypróbować wszystkie 8 palet kolorów i tryb AMOLED w **[Interaktywnym Demo Web](https://filmowca.github.io/Garnew/)**.

---

## Funkcje

- **Pełne pokrycie Garmin Connect Personal API v1.0.0 i zasada Zero Domysłów:** Bezpośrednie połączenie z `personal.connectapi.garmin.com` (`ApiKey → 24h JWT`) pobierające: Podsumowania dzienne, Sen, Status HRV i pasmo normy, oficjalny **Wiek Sprawnościowy v2**, **VO₂ Max (MaxMet)**, **Strefy Tętna v2** (automatyczne Z1–Z5/HRmax/LTHR), oryginalne **pliki `.FIT` aktywności** (100% realny GPS, serie HR/tempa/wysokości/kadencji/mocy i międzyczasy), **wykresy Body Battery 24h i zdarzenia**, **krzywą tętna w ciągu dnia**, **SpO₂ i aklimatyzację wysokościową**, **kroki i oficjalny cel kroków**, **wagę i cel wagowy**, **nawodnienie**, **odżywianie** oraz opcjonalny **cykl**. Każdy wskaźnik ma odznakę `Garmin API` lub `Wyliczone z API`, brakujące biomarkery są ukrywane zamiast zmyślane, a przy problemie z API od razu pojawia się wyraźny alert.
- **100% lokalne AI i ML na telefonie (`llama.cpp` GGUF + czysty Kotlin ML):**
  - **Lokalne ML (0 MB, <20 ms):** wielowymiarowe ryzyko anomalii (Shrinkage Mahalanobis), 5-dniowe prognozy Holta (`HRV`, `RHR`, `Sen`) oraz lokalna regresja Ridge ucząca Twoje wagi Gotowości (1 kliknięcie → Laboratorium Algorytmów).
  - **Lokalny czat AI i przeglądy dnia/nocy:** pobieranie 1 kliknięciem zweryfikowanych modeli open-weights (**Qwen3 4B**, **Bielik 4.5B v3**, **Qwen3 8B**, **Qwen3 1.7B**) lub **BYOM** (wgranie dowolnego własnego `.gguf` przez SAF), streaming odpowiedzi offline oraz **Przeglądy nocy / dnia / trendów 7–30d** zapisywane w lokalnej historii Room i wysyłane jako powiadomienie na telefon i zegarek Garmin.
- **Material 3 Expressive i zasada Visual-First:** Sprężynowe animacje (`GarnewMotion`), organiczne kształty Scallop i Clover, falowane paski postępu, dotykowe wykresy Canvas z haptyką oraz krótkie mikro-podpisy (szczegóły w `BottomSheet` po kliknięciu).
- **Tryb Prywatności (1 kliknięcie 👁️):** Natychmiast rozmywa wrażliwe liczby (wiek, HRV/RHR, wagę, tętno dzienne, notatki) i ucina początek oraz koniec (~15%) śladu GPS wokół domu.
- **Kompaktowy ekran „Dziś”:** Poziomy Hero **Gotowości (0–100%)** z **„Co dzisiaj?”** i **Obciążeniem Dnia (0–21)**, siatka Bento (**Body Battery**, **Ocena Jakości Snu**, **Tętno/ANS**, **Ruch i WHO 150m**), kafelki API (**Tętno w ciągu dnia**, **Wykres Body Battery 24h**, **Odżywianie**, **Przegląd AI**), **Nawodnienie (+250 ml)** i **Kofeina**, **Poranny Raport**, **Serie z Tarczą Choroby 🛡️** i szybki Check-in.
- **Pełny hub „Sport” i Trening Siłowy (`Sport`):** **EWMA ACWR** i **Stan Treningu**, **Balans Obciążenia 28d (Load Focus)**, TRIMP Banistera z podziałem na płeć, dynamiczny **Czas Regeneracji**, **VO₂ Max** z dokładnymi prognozami **Jacka Danielsa VDOT** (5K / 10K / HM) i **PR**, wykrywanie **ukrytego przemęczenia**, 12-tygodniowa **Heatmapa**, **Siła i Mięśnie (Strength Builder Lite)** z 1RM i mapą regeneracji 8 partii mięśni, porównywarka **„Kiedyś vs Dziś”**, **Śledzenie Sprzętu** i lokalny importer `.FIT`/`.GPX`.
- **Szczegóły Treningu i Share Cards:** Realna trasa GPS w Canvas kolorowana wg tempa lub stref tętna (lub czysta prosta linia przy braku śladu GPS), suwak **RPE 1–10**, 5 stref tętna (**%HRmax / HRR Karvonen / %LTHR**), Efekt Treningu, międzyczasy (Splits), dotykowe wykresy i **Generator Kart PNG** (Material You / przezroczysty PNG).
- **Zdrowie (`Health`):** **Radar Zdrowia** (log-normalne `ln(RMSSD)` HRV, kliniczne progi SpO₂ i oddechu, Tryb Regeneracji z kontrolą po 48h), **Status HRV (7d vs norma)**, **Wiek Sprawnościowy** i wykres Tornado 5 filarów, **SpO₂ i aklimatyzacja**, **Chronotyp (`MSFsc`) / Social Jetlag / Okno Energii**, **Trend Wagi** (czasowa EMA + cel wagowy z Garmina), opcjonalny **Cykl offline**, **Trendy 7D/30D/90D/1R** oraz **Kalendarz miesięczny**.
- **Laboratorium Algorytmów (Tryb Geek):** Podgląd dokładnych wzorów matematycznych z dzisiejszymi liczbami na żywo i suwaki do własnej kalibracji wag, progów Z-score, regeneracji mięśni i półtrwania kofeiny.
- **5-sekundowy Dziennik i „Co na Ciebie działa” (`Dziennik`):** Morfujące pigułki nawyków i objawów, suplementy z akcją na zegarku, odfiltrowane z szumu i zer korelacje (test *t* Welcha) oraz wczesne sygnały objawów.
- **Material You + 6 pasteli + Monochrome + AMOLED True Black i pełna dwujęzyczność (EN/PL):** Dynamic Color + **Sage, Lavender, Peach, Sky, Sand, Blush, Monochrome**, **AMOLED True Black**, przełącznik **Systemowy / English / Polski**.
- **Android Health Connect (opcjonalny odczyt), Wrapped, Oddech z haptyką, Raport PDF, Kafelki QS i 3 Widżety Glance:** 5-slajdowe **Garnew Wrapped**, 2-minutowy **Oddech**, 1-stronicowy **Raport PDF A4**, **Mapa Bólu**, **3 kafelki Szybkich Ustawień**, **3 widżety Glance** (`4×2`, `2×2`, `4×1`) i wersjonowana kopia JSON (SAF, nigdy bez eksportu klucza API ani plików `.gguf`).

---

## Prywatność i przejrzystość uprawnień

Garnew działa w **100% lokalnie na urządzeniu**. Kopia chmurowa Androida jest wyłączona (`allowBackup="false"`), aplikacja nie zawiera żadnego SDK reklamowego ani analitycznego, a klucz Garmin API jest szyfrowany w **Android Keystore**.

| Uprawnienie | Edycja | Cel użycia na urządzeniu |
| :--- | :--- | :--- |
| `INTERNET` | GitHub i Galaxy | Bezpośrednie połączenie HTTPS z telefonu do oficjalnego Garmin Connect Personal API (`personal.connectapi.garmin.com`), opcjonalne pobranie otwartego modelu `.gguf` z HuggingFace (wyłącznie na żądanie użytkownika) oraz (w edycji GitHub) sprawdzenie GitHub Releases po kliknięciu *Sprawdź aktualizacje*. |
| `ACCESS_NETWORK_STATE` | GitHub i Galaxy | Sprawdzenie dostępności sieci przed synchronizacją w tle (WorkManager) dla oszczędności baterii. |
| `POST_NOTIFICATIONS` | GitHub i Galaxy | Opcjonalny Poranny skrót, alerty Radaru Zdrowia (z przyciskami na zegarek) oraz przypomnienie po 48h w Trybie Regeneracji. |
| `RECEIVE_BOOT_COMPLETED` | GitHub i Galaxy | Ponowne zaplanowanie cyklicznej synchronizacji WorkManager oraz porannego skrótu po restarcie telefonu. |
| `VIBRATE` | GitHub i Galaxy | Delikatne sygnały haptyczne zamkniętych oczu podczas 2-minutowych ćwiczeń oddechowych. |
| `android.permission.health.READ_*` *(Opcjonalne)* | GitHub i Galaxy | Opcjonalny odczyt rekordów Android Health Connect (waga, tkanka tłuszczowa, ciśnienie, sen, RHR, HRV, kroki, treningi, nawodnienie) — przetwarzane wyłącznie lokalnie po świadomym połączeniu. |
| `REQUEST_INSTALL_PACKAGES` | **Tylko GitHub** *(usunięte w Galaxy)* | Używane wyłącznie przez ręczny In-App Updater do przekazania zweryfikowanego pliku APK do instalatora Androida. |

Pełna treść w dokumencie **[Polityka Prywatności](PRIVACY_POLICY.md)**.

---

## FAQ

**Czy aplikacja jest darmowa?**
Tak — w 100% darmowa do użytku osobistego, bez reklam i subskrypcji.

**Co oznacza licencja Source-Available?**
Kod źródłowy jest jawny, aby każdy mógł zweryfikować prywatność, brak trackerów i wzory analityczne. Kopiowanie, modyfikowanie, tworzenie klonów/forków i redystrybucja wymagają pisemnej zgody autora (szczegóły w [`LICENSE`](LICENSE)).

**Skąd wziąć klucz Garmin Personal API?**
1. Zaloguj się na `connect.garmin.com` w przeglądarce.
2. Wejdź na `connect.garmin.com/app/settings/personalApiToken` i wygeneruj token.
3. W Garnew otwórz **Ustawienia → Źródło danych**, przełącz na **Garmin API**, wklej klucz (zaszyfrowany w Android Keystore) i kliknij **Testuj i synchronizuj teraz**.

**Czy moje dane są zbierane albo wysyłane do chmury AI?**
Nie. Dane nie opuszczają Twojego telefonu — cała analityka, lokalne ML (Mahalanobis/Ridge/Holt) oraz lokalne modele językowe GGUF (`llama.cpp`) działają w 100% offline bezpośrednio na urządzeniu.

**Czy Garnew jest powiązany z Garminem lub stanowi wyrób medyczny?**
Nie — to niezależny projekt informacyjny (wellness). Nie zastępuje lekarza ani diagnozy medycznej.

**Jak działają aktualizacje?**
W edycji GitHub przez **Ustawienia → Kopia zapasowa i aktualizacje** lub **Obtainium**. W edycji Galaxy bezpośrednio przez **Samsung Galaxy Store**.

---

## Wsparcie projektu

Garnew powstaje po godzinach jako niezależna aplikacja bez reklam. Jeśli chcesz dobrowolnie wesprzeć rozwój, zajrzyj do [`SUPPORT.md`](SUPPORT.md).

---

## Licencja i przejrzystość

Copyright © 2026 Filmowca. All rights reserved.
Licencja: **Source-Available — Free for Personal Use (All Rights Reserved)**. Zobacz [`LICENSE`](LICENSE).

---

## Podziękowania

- Inspiracja przejrzystością interfejsu **WHOOP** oraz nowoczesnym językiem projektowym **Material You**.
- Zbudowane w oparciu o Kotlin, Jetpack Compose, Material 3, Room, DataStore, Hilt, WorkManager, Jetpack Glance, Retrofit i OkHttp.

---

## Budowanie i technologie

- **Stack:** Kotlin `2.2.21`, Jetpack Compose (Material 3 Expressive), Clean Architecture + MVVM, Room v9, DataStore + Android Keystore, Hilt, WorkManager, Jetpack Glance, Health Connect, `llama.cpp` (`com.llamatik:library-android`), Retrofit + Kotlinx Serialization.
- **SDK:** `minSdk = 26`, `targetSdk = 35`, `compileSdk = 36`, JDK 17, Gradle `8.11.1`, AGP `8.9.1`.

```bash
# Testy jednostkowe
./gradlew testGithubDebugUnitTest

# Budowa paczek Debug dla obu edycji
./gradlew assembleGithubDebug assembleGalaxyDebug

# Budowa zminifikowanych paczek Release (R8 + opcjonalny podpis z KEYSTORE_*)
./gradlew assembleGithubRelease assembleGalaxyRelease
```
