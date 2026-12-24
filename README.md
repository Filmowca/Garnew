# Garnew – Osobisty Wellness Hub dla użytkowników Garmin (Android, Material You)

**Garnew** to natywna aplikacja na system Android napisana w **Kotlinie + Jetpack Compose (Material 3 / Material You)**, zaprojektowana jako przejrzysty, codzienny zamiennik widoku Garmin Connect dla zwykłego użytkownika.

Łączy prostotę i inspirację filozofią **Whoop** (Gotowość, Wiek Sprawnościowy, Radar Zdrowia / Tryb Regeneracji, Dziennik Nawyków i korelacje) ze **100% lokalnymi, deterministycznymi silnikami analitycznymi** — bez płatnych chmur, subskrypcji i zewnętrznych serwerów.

---

## Kluczowe funkcje

- **Ekran „Dziś”:** 3 pierścienie postępu (**Gotowość**, **Ruch**, **Sen**), karta **„W skrócie”** tłumacząca dzień ludzkim językiem + sugerowana pora pójścia spać, karta **Radaru Zdrowia**, szybki **Check-in** oraz podgląd **Wieku Sprawnościowego**.
- **Ekran „Zdrowie”:** **Wiek Sprawnościowy** i **Tempo zmian** (np. `0,85x`) liczone z 5 filarów (RHR, HRV, regularność i długość snu, kroki, minuty intensywne) + wskazanie 1–2 największych dźwigni poprawy; pełny **Radar Zdrowia** (5 parametrów nocnych względem 30-dniowej bazy) oraz **Tryb Regeneracji (Choroby)** z zawieszeniem celów i przypomnieniem po 48 godzinach.
- **Ekran „Dziennik”:** 5-sekundowy check-in nawyków i objawów, własne tagi oraz sekcja **„Co na Ciebie działa”** porównująca poranną Gotowość, HRV, RHR i sen głęboki w dni z danym tagiem kontra bez niego (plus wykrywanie wczesnych sygnałów przed objawami).
- **Ekran „Trendy”:** Własne wykresy Compose `Canvas` (7 dni / 30 dni) dla Snu (fazy), HRV/RHR (z pasmem osobistej normy), Stresu i Body Battery oraz Aktywności — pod każdym wykresem proste wyjaśnienie **„Dlaczego ten wykres tak wygląda?”**.
- **Powiadomienia pod Garmin Instinct 3:** Zwięzły *Poranny skrót* oraz interaktywny *Alert Radaru Zdrowia* z przyciskami akcji (**Czuję się OK**, **Stres / Zmęczenie**, **Objawy infekcji**) działającymi również prosto z zegarka.
- **Widżet na pulpit (Jetpack Glance):** Zaokrąglony widżet Material You dopasowany do tapety (Gotowość %, Wiek Sprawnościowy, status Radaru, hasło dnia).
- **Tryb Demo + Garmin Personal API:** Przy pierwszym uruchomieniu aplikacja generuje 45 dni realistycznych danych demo z korelacjami nawyków i epizodem infekcji. W Ustawieniach można w każdej chwili przełączyć źródło na własny klucz Garmin Connect Personal API (szyfrowany w Android Keystore) oraz wyeksportować/zaimportować pełną kopię JSON (SAF).

---

## Architektura projektu (Clean Architecture + MVVM)

```text
app/src/main/java/com/garnew/app/
├── data/
│   ├── backup/          # Eksport i import pełnej bazy JSON (Android SAF)
│   ├── local/           # Room (encjie, DAO, GarnewDatabase, mappery)
│   ├── preferences/     # DataStore Preferences + ApiKeyCipher (Android Keystore AES-GCM)
│   ├── remote/          # GarminPersonalApiService (Retrofit), DTO, GarminDtoMapper
│   ├── repository/      # GarnewRepository (offline-first Single Source of Truth)
│   └── source/          # Abstrakcja GarminDataSource: DemoGarminDataSource & GarminPersonalApiDataSource
├── domain/
│   ├── engine/          # 6 lokalnych silników: Baseline, Readiness, FitnessAge,
│   │                    # HealthRadar, HabitCorrelation, InsightsTranslator
│   └── model/           # Czyste modele domenowe
├── di/                  # Hilt AppModule
├── notification/        # Kanały powiadomień + HealthRadarActionReceiver
├── ui/
│   ├── components/      # Własne wykresy Canvas i komponenty Material You
│   ├── navigation/      # Bottom NavigationBar (4 zakładki) + Ustawienia w TopAppBar
│   ├── screens/         # TodayScreen, HealthScreen, JournalScreen, TrendsScreen, SettingsScreen
│   ├── theme/           # Material You Dynamic Color + ciepła paleta fallback (jasna / OLED ciemna)
│   └── viewmodel/       # GarnewViewModel (Unidirectional Data Flow / StateFlow)
├── widget/              # GarnewGlanceWidget (Jetpack Glance Material You)
└── worker/              # WorkManager: synchronizacja w tle, poranny skrót, sprawdzenie po 48h
```

---

## Jak pobrać gotowy plik APK z GitHub Actions (bez Android Studio)

Repozytorium zawiera gotowy workflow [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml), który automatycznie uruchamia testy jednostkowe i buduje instalacyjny plik APK przy każdym `push` na gałąź `main` oraz na żądanie (`workflow_dispatch`).

1. Wypchnij kod na GitHub (gałąź `main`) lub przejdź do zakładki **Actions** w repozytorium.
2. Wybierz najnowszy uruchomiony workflow **Build Garnew APK** (lub kliknij **Run workflow**).
3. Po zakończeniu zjedź na dół strony do sekcji **Artifacts** i pobierz paczkę **`Garnew-debug-apk`**.
4. Rozpakuj archiwum ZIP, prześlij plik `Garnew-debug.apk` na telefon z Androidem (Android 8.0+ / zalecany Android 12+ dla Material You) i zainstaluj go (zezwalając na instalację z nieznanych źródeł dla wybranej przeglądarki lub menedżera plików).

---

## Jak skonfigurować Garmin Connect Personal API

1. Zaloguj się na swoje konto Garmin w przeglądarce: `https://connect.garmin.com`
2. Przejdź do strony generowania tokena osobistego:
   `https://connect.garmin.com/app/settings/personalApiToken`
3. Wygeneruj nowy token i skopiuj go.
4. W aplikacji **Garnew** otwórz **Ustawienia** (ikona koła zębatego w prawym górnym rogu):
   - Przełącz źródło danych na **Garmin API**,
   - Wklej token i kliknij **Zapisz klucz** (klucz zostanie zaszyfrowany sprzętowym Android Keystore),
   - Kliknij **Testuj i synchronizuj teraz**.

> **Wskazówka:** Jeśli Garmin zaktualizuje nazwy pól JSON w swoim API, wszystkie mapowania znajdują się w jednym pliku: `app/src/main/java/com/garnew/app/data/remote/GarminDtoMapper.kt`.

---

## Lokalna kompilacja i testy (dla programistów)

Wymagania: **JDK 17** oraz **Android SDK (API 35)**.

```bash
# Testy jednostkowe silników analitycznych i mapperów
./gradlew testDebugUnitTest

# Budowa pakietu instalacyjnego Debug APK
./gradlew assembleDebug
```

Gotowy plik APK znajdziesz w `app/build/outputs/apk/debug/app-debug.apk`.
