<p align="center">
  <a href="README.md">🇬🇧 English</a> &nbsp;|&nbsp; <strong>🇵🇱 Polski</strong>
</p>

<h1 align="center">Garnew</h1>

<p align="center">
  <strong>Spokojny, w 100% lokalny hub Wellness + Sport w stylu Material 3 Expressive dla użytkowników Garmin na Androida.</strong><br/>
  Gotowość · Sport &amp; ACWR · Wiek Sprawnościowy · Radar Zdrowia · Korelacje Nawyków · Zero chmury · Zero reklam.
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

**Garnew** to natywna aplikacja na Androida napisana w **Kotlin + Jetpack Compose (Material 3 / Material You)** — zaprojektowana jako przejrzysty, przyjazny zamiennik codziennego widoku Garmin Connect dla normalnego użytkownika. Łączy filozofię klarowności **WHOOP** (Gotowość, Wiek Sprawnościowy, Radar Zdrowia / Tryb Regeneracji, Dziennik Nawyków) ze **100% lokalnymi, deterministycznymi silnikami statystycznymi** działającymi wyłącznie na Twoim telefonie — bez abonamentów, bez serwerów, bez reklam i bez śledzenia.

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

- **Material 3 Expressive i zasada Visual-First:** Sprężynowe animacje (`GarnewMotion`), organiczne kształty Scallop i Clover, falowane paski postępu, dotykowe wykresy Canvas z haptyką oraz krótkie mikro-podpisy (3–6 słów na karcie; szczegóły w `BottomSheet` po kliknięciu).
- **Tryb Prywatności (1 kliknięcie 👁️):** Natychmiast rozmywa wrażliwe liczby (dokładny wiek, HRV/RHR, notatki) i ucina początek oraz koniec (~15%) śladu GPS wokół domu — idealne do zrzutów ekranu.
- **Ekran „Dziś”:** Hero **Gotowości (0–100%)**, kafelki Bento (**Ruch** z falowanym paskiem + **Sen** z fazami i 7-dniowym Długiem Sennym), karta **„Co dzisiaj?”**, pulsujący **Radar Zdrowia** + Pora snu, **Serie z Tarczą Choroby 🛡️**, szybki Check-in oraz mini-hero **Wieku Sprawnościowego**.
- **Pełny hub „Sport”:** Miernik **ACWR (7 vs 28 dni)** i **Stan Treningu** (*Produktywny, Utrzymanie, Regeneracja, Przeciążenie, Roztrenowanie*), dynamiczny **Czas Regeneracji**, trend **VO2 Max** z prognozami **5K / 10K / Półmaraton** i **Rekordami PR**, wykrywanie **ukrytego przemęczenia (RPE vs HR)**, 12-tygodniowa **Heatmapa kalendarza**, porównywarka **„Kiedyś vs Dziś”** (Efektywność tętna), **Śledzenie Sprzętu** (buty/rowery z alertami limitu km) oraz **lokalny importer `.FIT` i `.GPX`** (przez SAF bez uprawnień pamięci).
- **Szczegóły Treningu i Share Cards:** Trasa GPS w Canvas kolorowana wg tempa lub stref tętna, sprężynowy suwak **RPE 1–10** + samopoczucie, 5 stref tętna (**%HRmax / HRR Karvonen / %LTHR**), Efekt Treningu (Aerobowy/Beztlenowy), słupki międzyczasów (Splits), dotykowe wykresy telemetrii (`Tętno / Tempo / Wysokość / Kadencja`) oraz **Generator Kart PNG (Share Card)** w stylu Material You lub przezroczystego PNG (także dla Wieku Sprawnościowego).
- **Zdrowie (Wiek Sprawnościowy + Radar + Trendy):** Organiczny Hero Wieku Sprawnościowego, wykres Tornado 5 filarów, 5 suwaków normy osobistej Radaru Zdrowia, **Tryb Regeneracji (Choroby)** z **Tarczą Choroby 🛡️** i sprawdzeniem po 48h oraz osadzone wykresy trendów (`7D` / `30D`: Sen, HRV/RHR, Stres i Body Battery).
- **5-sekundowy Dziennik i „Co na Ciebie działa”:** Pasek 7 dni z kropkami, morfujące kafelki nawyków i objawów, wizualne karty korelacji (`+11% Gotowość`, `-15% HRV`, `+18 min sen głęboki`), falowane paski zbierania danych oraz wczesne sygnały objawów.
- **Material You + 6 pasteli + Monochrome + AMOLED True Black:** Dynamic Color (Android 12+), autorskie palety **Sage, Lavender, Peach, Sky, Sand, Blush, Monochrome**, tryb Jasny/Ciemny/Systemowy oraz czysty czarny **AMOLED True Black** (`#000000` tło, `#121212` karty).
- **Powiadomienia pod zegarek Garmin i Widżet Glance:** *Poranny skrót* z sugestią „Co dzisiaj?”, interaktywne alerty Radaru Zdrowia, szybka ocena RPE po treningu (*Lekko / Średnio / Ciężko*), alert zużycia sprzętu oraz widżet pulpitu Material You.
- **45-dniowy Tryb Demo + Garmin Personal API + Kopia JSON (SAF):** Pełne dane testowe (45 dni + ~20 treningów GPS + 2 sprzęty) od startu, szyfrowanie tokena w **Android Keystore** oraz wersjonowana kopia JSON (bez eksportu klucza API).
- **Pełna dwujęzyczność (EN domyślny + PL):** Przełącznik **Systemowy / English / Polski** w Ustawieniach (Per-App Language API).
- **Android Health Connect (Opcjonalne, tylko odczyt):** Lokalny odczyt wagi, składu ciała, ciśnienia, snu, RHR, HRV, kroków, nawodnienia i treningów z innych aplikacji, scalany z danymi z zegarka Garmin.
- **Trend Wagi, Nawodnienie i Krzywa Kofeiny:** Wygładzony 7-dniowy trend EMA wagi (rozmywany w Trybie Prywatności), adaptacyjny cel wody z przyciskiem `+250 ml` oraz model półtrwania kofeiny (4–6 h) połączony z korelacjami snu.
- **Chronotyp, Social Jetlag i Okno Energii:** Wyznaczanie chronotypu ze środka snu, pigułka Social Jetlag oraz 24-godzinny pasek szczytu skupienia i wyciszenia.
- **Opcjonalny Moduł Cyklu (100% offline):** Domyślnie wyłączony; zapisywany wyłącznie na telefonie, objęty Trybem Prywatności i dopasowujący próg Radaru Zdrowia w fazie lutealnej.
- **Garnew Wrapped, Oddech z haptyką, Raport PDF i Mapa Bólu:** 5-slajdowe animowane podsumowanie tygodniowe/miesięczne, 2-minutowe ćwiczenie oddechowe (`4-4-4-4`, `4-7-8`, `4-6`), natywny 1-stronicowy **Raport PDF A4**, suplementy z akcją na zegarku, interaktywna **Mapa Bólu** (przód/tył + alerty powracającego bólu), **3 kafelki Szybkich Ustawień** (`+250 ml`, `Oddech`, `Prywatność`) i **3 widżety Glance** (`4×2`, `2×2`, `4×1`).

---

## Prywatność i przejrzystość uprawnień

Garnew działa w **100% lokalnie na urządzeniu**. Kopia chmurowa Androida jest wyłączona (`allowBackup="false"`), aplikacja nie zawiera żadnego SDK reklamowego ani analitycznego, a klucz Garmin API jest szyfrowany w **Android Keystore**.

| Uprawnienie | Edycja | Cel użycia na urządzeniu |
| :--- | :--- | :--- |
| `INTERNET` | GitHub i Galaxy | Bezpośrednie połączenie HTTPS z telefonu do oficjalnego Garmin Connect Personal API (`apis.garmin.com`); w edycji GitHub także sprawdzenie GitHub Releases po kliknięciu *Sprawdź aktualizacje*. |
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

**Czy moje dane są zbierane albo wysyłane do AI?**
Nie. Dane nie opuszczają Twojego telefonu, a cała analiza odbywa się lokalnie w deterministycznym kodzie Kotlina.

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

- **Stack:** Kotlin `2.0.21`, Jetpack Compose (Material 3), Clean Architecture + MVVM, Room, DataStore + Android Keystore, Hilt, WorkManager, Jetpack Glance, Retrofit + Kotlinx Serialization.
- **SDK:** `minSdk = 26`, `targetSdk = 35`, `compileSdk = 35`, JDK 17, Gradle `8.11.1`.

```bash
# Testy jednostkowe
./gradlew testGithubDebugUnitTest

# Budowa paczek Debug dla obu edycji
./gradlew assembleGithubDebug assembleGalaxyDebug

# Budowa zminifikowanych paczek Release (R8 + opcjonalny podpis z KEYSTORE_*)
./gradlew assembleGithubRelease assembleGalaxyRelease
```
