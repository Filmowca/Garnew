package com.garnew.app.data.source

import com.garnew.app.data.local.dao.ActivityDao
import com.garnew.app.data.local.dao.CustomTagDao
import com.garnew.app.data.local.dao.DailyMetricDao
import com.garnew.app.data.local.dao.IllnessEpisodeDao
import com.garnew.app.data.local.dao.JournalDao
import com.garnew.app.data.local.encodeTags
import com.garnew.app.data.local.entity.ActivityEntity
import com.garnew.app.data.local.entity.CustomTagEntity
import com.garnew.app.data.local.entity.DailyMetricEntity
import com.garnew.app.data.local.entity.IllnessEpisodeEntity
import com.garnew.app.data.local.entity.JournalEntryEntity
import com.garnew.app.domain.model.ConnectionTestResult
import com.garnew.app.domain.model.SyncResult
import com.garnew.app.domain.model.TagCategory
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Generator 45 dni realistycznych, spójnych danych zdrowotnych dla Trybu Demo.
 *
 * Wbudowane scenariusze (działają od pierwszego uruchomienia):
 * 1. Realistyczna zmienność RHR, HRV, snu, kroków, stresu, Body Battery, oddechu i SpO2.
 * 2. Nawyki logowane w dzienniku realnie modyfikują parametry kolejnej nocy:
 *    - "Spacer" / "Magnez / Suplementy" -> wyższe HRV, niższe RHR, więcej snu głębokiego
 *    - "Alkohol" / "Późna kolacja" / "Kawa po 15:00" -> spadek HRV, wzrost RHR, gorszy sen głęboki
 *    - "Ekran przed snem" -> zalogowany 2 razy (pokazuje pasek zbierania próby 2/4)
 * 3. Symulowany epizod infekcji ~12 dni wstecz (z wyraźnym spadkiem HRV już dzień przed objawami)
 *    + drugi mniejszy epizod bólu gardła ~31 dni wstecz (aby wykrywanie wczesnych sygnałów objawów
 *    miało realną próbę powtarzalności).
 * 4. Lekkie pogorszenie parametrów w ostatnich 2 dniach, żeby od razu móc przetestować
 *    Radar Zdrowia i włączanie Trybu Regeneracji.
 */
@Singleton
class DemoGarminDataSource @Inject constructor(
    private val dailyMetricDao: DailyMetricDao,
    private val activityDao: ActivityDao,
    private val journalDao: JournalDao,
    private val customTagDao: CustomTagDao,
    private val illnessEpisodeDao: IllnessEpisodeDao
) : GarminDataSource {

    override suspend fun syncDays(days: Int): SyncResult {
        ensureDefaultTags()
        if (dailyMetricDao.count() == 0) {
            generateAndStore(days = days.coerceAtLeast(45), seed = 2026042L)
        }
        return SyncResult(
            success = true,
            syncedDays = dailyMetricDao.count(),
            messagePl = "Zsynchronizowano dane demo (${dailyMetricDao.count()} dni)."
        )
    }

    suspend fun regenerateDemoData(seed: Long = System.currentTimeMillis()): SyncResult {
        dailyMetricDao.clearAll()
        activityDao.clearAll()
        journalDao.clearAll()
        illnessEpisodeDao.clearAll()
        ensureDefaultTags()
        generateAndStore(days = 45, seed = seed)
        return SyncResult(
            success = true,
            syncedDays = 45,
            messagePl = "Wygenerowano nowy, 45-dniowy zestaw danych demo."
        )
    }

    override suspend fun testConnection(): ConnectionTestResult {
        return ConnectionTestResult(
            success = true,
            messagePl = "Tryb Demo działa lokalnie bez połączenia z serwerami Garmina."
        )
    }

    suspend fun ensureDefaultTags() {
        if (customTagDao.count() > 0) return
        customTagDao.upsertAll(DEFAULT_TAGS)
    }

    private suspend fun generateAndStore(days: Int, seed: Long) {
        val random = Random(seed)
        val today = LocalDate.now()
        val startDate = today.minusDays((days - 1).toLong())

        // Harmonogram nawyków na dzień i -> wpływa na noc i+1
        val habitsByDayIndex = mutableMapOf<Int, MutableList<String>>()
        val symptomsByDayIndex = mutableMapOf<Int, MutableList<String>>()
        val notesByDayIndex = mutableMapOf<Int, String>()

        // Dni epizodu infekcji #1 (~12 dni temu: dni 32..35 dla 45 dni, indeksy 0..44 gdzie 44 = dziś)
        val mainIllnessStartIdx = days - 13 // 12 dni temu (indeks 32)
        val mainIllnessIndices = setOf(mainIllnessStartIdx, mainIllnessStartIdx + 1, mainIllnessStartIdx + 2)
        // Dzień przed infekcją #1 (prodromalny): mainIllnessStartIdx - 1

        // Krótszy wcześniejszy epizod bólu gardła (~30 dni temu) -> buduje wzorzec wczesnego sygnału
        val earlyIllnessStartIdx = days - 31 // indeks 14
        val earlyIllnessIndices = setOf(earlyIllnessStartIdx, earlyIllnessStartIdx + 1)

        // Ostatnie 2 dni (wczoraj i dziś): lekkie przeciążenie / alert Radaru Zdrowia
        val recentDipYesterdayIdx = days - 2
        val recentDipTodayIdx = days - 1

        // Przypisujemy nawyki w sposób deterministyczny + lekko zróżnicowany
        for (i in 0 until days - 1) { // dziś (days - 1) zostawiamy bez check-inu, by pokazać kartę Check-in na ekranie Dziś!
            val habits = mutableListOf<String>()
            val symptoms = mutableListOf<String>()

            val isIll = i in mainIllnessIndices || i in earlyIllnessIndices
            if (!isIll) {
                if (i % 3 == 0 || i % 7 == 5) habits.add("Spacer")
                if (i % 4 == 1) habits.add("Magnez / Suplementy")
                if (i % 5 == 2 && i < days - 3) habits.add("Późna kolacja")
                if (i % 6 == 4 && i < days - 3) habits.add("Kawa po 15:00")
                if (i in listOf(4, 10, 18, 24, 29, 38)) habits.add("Alkohol")
                if (i % 4 == 2 && i < days - 2) habits.add("Trening")
                if (i in listOf(7, 21)) habits.add("Ekran przed snem") // tylko 2/4 dni -> pasek postępu
                if (i in listOf(9, 22, 39, recentDipYesterdayIdx)) habits.add("Dużo stresu")
            }

            if (i in mainIllnessIndices) {
                symptoms.add("Katar / infekcja")
                if (i == mainIllnessStartIdx || i == mainIllnessStartIdx + 1) {
                    symptoms.add("Ból gardła")
                }
                if (i == mainIllnessStartIdx + 1) {
                    symptoms.add("Gorączka")
                }
                if (i == mainIllnessStartIdx) {
                    notesByDayIndex[i] = "Drapanie w gardle od rana i wyraźny spadek energii. Przechodzę na tryb odpoczynku."
                }
            } else if (i in earlyIllnessIndices) {
                symptoms.add("Ból gardła")
                if (i == earlyIllnessStartIdx) {
                    notesByDayIndex[i] = "Chłodny wiatr na spacerze i lekki ból gardła wieczorem."
                }
            } else if (i == recentDipYesterdayIdx) {
                symptoms.add("Stres / Przemęczenie")
                notesByDayIndex[i] = "Intensywny dzień w pracy i mało przerw."
            }

            if (habits.isNotEmpty()) habitsByDayIndex[i] = habits
            if (symptoms.isNotEmpty()) symptomsByDayIndex[i] = symptoms
        }

        val dailyEntities = mutableListOf<DailyMetricEntity>()
        val activities = mutableListOf<ActivityEntity>()
        val journalEntities = mutableListOf<JournalEntryEntity>()

        // Osobista baza użytkownika demo: RHR ~55 bpm, HRV ~62 ms, sen ~7h25m (445 min), oddech ~13.8/min, SpO2 ~96.8%
        for (i in 0 until days) {
            val date = startDate.plusDays(i.toLong())
            val prevHabits = habitsByDayIndex[i - 1].orEmpty()
            val todayHabits = habitsByDayIndex[i].orEmpty()
            val todaySymptoms = symptomsByDayIndex[i].orEmpty()

            var rhr = 55.0 + random.nextDouble(-2.0, 2.0)
            var hrv = 62.0 + random.nextDouble(-4.5, 4.5)
            var sleepMin = 445 + random.nextInt(-25, 28)
            var deepRatio = 0.19 + random.nextDouble(-0.02, 0.02)
            var remRatio = 0.22 + random.nextDouble(-0.02, 0.02)
            var awakeMin = 18 + random.nextInt(-6, 9)
            var bedtimeOffset = -45 + random.nextInt(-20, 25) // ~23:15
            var bodyBatteryMorning = 78 + random.nextInt(-7, 8)
            var avgStress = 27 + random.nextInt(-6, 7)
            var nightStress = 15 + random.nextInt(-3, 4)
            var respRate = 13.8 + random.nextDouble(-0.4, 0.4)
            var spo2 = 96.9 + random.nextDouble(-0.4, 0.4)
            var steps = 8400 + random.nextInt(-1800, 2200)
            var modMin = 24 + random.nextInt(-10, 14)
            var vigMin = 6 + random.nextInt(0, 10)

            // Wpływ nawyków z POPRZEDNIEGO dnia na dzisiejszą poranną regenerację
            if ("Spacer" in prevHabits) {
                hrv += 6.5
                rhr -= 1.6
                deepRatio += 0.032
                sleepMin += 16
                bodyBatteryMorning += 7
                nightStress -= 2
            }
            if ("Magnez / Suplementy" in prevHabits) {
                hrv += 4.5
                rhr -= 1.1
                deepRatio += 0.026
                awakeMin -= 5
                bodyBatteryMorning += 5
            }
            if ("Alkohol" in prevHabits) {
                hrv -= 13.0
                rhr += 5.2
                deepRatio -= 0.055
                sleepMin -= 34
                bedtimeOffset += 48
                bodyBatteryMorning -= 18
                nightStress += 12
                respRate += 0.6
            }
            if ("Późna kolacja" in prevHabits) {
                hrv -= 7.5
                rhr += 2.8
                deepRatio -= 0.03
                sleepMin -= 18
                bodyBatteryMorning -= 10
                nightStress += 7
            }
            if ("Kawa po 15:00" in prevHabits) {
                hrv -= 5.0
                rhr += 1.5
                sleepMin -= 28
                awakeMin += 12
                bedtimeOffset += 30
                bodyBatteryMorning -= 8
            }
            if ("Dużo stresu" in prevHabits) {
                hrv -= 6.0
                rhr += 2.2
                avgStress += 14
                nightStress += 8
                bodyBatteryMorning -= 9
            }

            // Prodromalny dzień PRZED infekcją (HRV spada i RHR lekko rośnie już 24h przed objawami)
            if (i == mainIllnessStartIdx - 1 || i == earlyIllnessStartIdx - 1) {
                hrv -= 9.5
                rhr += 3.2
                nightStress += 6
                respRate += 0.7
                bodyBatteryMorning -= 10
            }

            // Epizod infekcji #1 (~12 dni temu)
            if (i in mainIllnessIndices) {
                val peak = if (i == mainIllnessStartIdx + 1) 1.25 else 1.0
                hrv -= 18.0 * peak
                rhr += 8.5 * peak
                respRate += 2.4 * peak
                nightStress += (18 * peak).roundToInt()
                avgStress += 20
                spo2 -= 1.6 * peak
                bodyBatteryMorning -= 30
                sleepMin += 35 // dłuższy sen regeneracyjny, ale płytki
                deepRatio -= 0.05
                steps = 2200 + random.nextInt(-500, 900)
                modMin = 0
                vigMin = 0
            }

            // Epizod infekcji #2 (~30 dni temu)
            if (i in earlyIllnessIndices) {
                hrv -= 14.0
                rhr += 6.0
                respRate += 1.6
                nightStress += 12
                spo2 -= 1.0
                bodyBatteryMorning -= 20
                steps = 3400 + random.nextInt(-600, 800)
                modMin = 5
                vigMin = 0
            }

            // Ostatnie 2 dni: lekkie pogorszenie parametrów -> gotowe do przetestowania Radaru Zdrowia
            if (i == recentDipYesterdayIdx) {
                hrv -= 7.5
                rhr += 3.0
                nightStress += 8
                respRate += 0.8
                sleepMin -= 40
                bodyBatteryMorning -= 12
            }
            if (i == recentDipTodayIdx) {
                // Dziś: wyraźny sygnał przeciążenia/alertu (HRV mocno poniżej, RHR i oddech podwyższone)
                hrv = 44.5
                rhr = 62.0
                respRate = 15.9
                nightStress = 29
                avgStress = 41
                spo2 = 95.3
                sleepMin = 385 // 6h 25m -> widoczny lekki dług senny i sugestia wcześniejszego snu
                deepRatio = 0.14
                remRatio = 0.19
                awakeMin = 29
                bedtimeOffset = 15 // 00:15
                bodyBatteryMorning = 52
                steps = 4650 // w trakcie dnia
                modMin = 15
                vigMin = 0
            }

            val clampedSleep = sleepMin.coerceIn(270, 600)
            val deepMin = (clampedSleep * deepRatio.coerceIn(0.08, 0.30)).roundToInt()
            val remMin = (clampedSleep * remRatio.coerceIn(0.10, 0.30)).roundToInt()
            val lightMin = (clampedSleep - deepMin - remMin).coerceAtLeast(60)
            val wakeTimeMin = ((bedtimeOffset + clampedSleep + 24 * 60) % (24 * 60))
            val bbMorning = bodyBatteryMorning.coerceIn(20, 99)
            val bbMax = (bbMorning + random.nextInt(0, 5)).coerceIn(bbMorning, 100)
            val bbMin = (bbMorning - random.nextInt(32, 54)).coerceIn(8, bbMorning - 5)

            dailyEntities += DailyMetricEntity(
                dateIso = date.toString(),
                steps = steps.coerceAtLeast(900),
                rhr = rhr.roundToInt().coerceIn(44, 82),
                hrv = (hrv * 10).roundToInt() / 10.0,
                sleepDurationMin = clampedSleep,
                deepSleepMin = deepMin,
                remSleepMin = remMin,
                lightSleepMin = lightMin,
                awakeMin = awakeMin.coerceIn(5, 65),
                bedtimeOffsetMin = bedtimeOffset,
                wakeTimeMin = wakeTimeMin,
                bodyBatteryMorning = bbMorning,
                bodyBatteryMin = bbMin,
                bodyBatteryMax = bbMax,
                avgStress = avgStress.coerceIn(12, 78),
                nightStress = nightStress.coerceIn(8, 55),
                respirationRate = (respRate * 10).roundToInt() / 10.0,
                spo2 = (spo2 * 10).roundToInt() / 10.0,
                intensityMinutesModerate = modMin.coerceAtLeast(0),
                intensityMinutesVigorous = vigMin.coerceAtLeast(0)
            )

            // Aktywności Garmina
            if ("Trening" in todayHabits) {
                val isRun = i % 2 == 0
                activities += ActivityEntity(
                    id = "demo_act_${date}_1",
                    dateIso = date.toString(),
                    name = if (isRun) "Spokojny bieg w parku" else "Trening ogólnorozwojowy",
                    type = if (isRun) "Bieganie" else "Trening siłowy",
                    durationMin = if (isRun) 34 + random.nextInt(-5, 10) else 42 + random.nextInt(-5, 8),
                    distanceMeters = if (isRun) (5200 + random.nextInt(-600, 1400)).toDouble() else 0.0,
                    avgHr = if (isRun) 146 + random.nextInt(-6, 8) else 124 + random.nextInt(-6, 8),
                    calories = if (isRun) 390 + random.nextInt(-40, 80) else 290 + random.nextInt(-30, 60),
                    trainingLoad = if (isRun) 78 + random.nextInt(-10, 20) else 52 + random.nextInt(-8, 14)
                )
            } else if ("Spacer" in todayHabits || i == recentDipTodayIdx) {
                activities += ActivityEntity(
                    id = "demo_act_${date}_walk",
                    dateIso = date.toString(),
                    name = if (i == recentDipTodayIdx) "Poranny spokojny spacer" else "Spacer regeneracyjny",
                    type = "Spacer / Marsz",
                    durationMin = 28 + random.nextInt(-6, 15),
                    distanceMeters = (2300 + random.nextInt(-400, 1100)).toDouble(),
                    avgHr = 101 + random.nextInt(-6, 8),
                    calories = 145 + random.nextInt(-25, 55),
                    trainingLoad = 22 + random.nextInt(-5, 10)
                )
            }

            // Wpis dziennika (dla wszystkich dni z tagami/objawami, oprócz dzisiejszego dnia)
            if (todayHabits.isNotEmpty() || todaySymptoms.isNotEmpty() || notesByDayIndex.containsKey(i)) {
                journalEntities += JournalEntryEntity(
                    dateIso = date.toString(),
                    habitsCsv = encodeTags(todayHabits),
                    symptomsCsv = encodeTags(todaySymptoms),
                    note = notesByDayIndex[i].orEmpty(),
                    isSickDay = i in mainIllnessIndices || i in earlyIllnessIndices,
                    updatedAtEpochMs = System.currentTimeMillis() - (days - i) * 86_400_000L
                )
            }
        }

        // Historia epizodów infekcji (zakończone)
        val mainIllStart = startDate.plusDays(mainIllnessStartIdx.toLong())
        val earlyIllStart = startDate.plusDays(earlyIllnessStartIdx.toLong())
        val episodes = listOf(
            IllnessEpisodeEntity(
                startDateIso = mainIllStart.toString(),
                endDateIso = mainIllStart.plusDays(2).toString(),
                symptomsCsv = encodeTags(listOf("Katar / infekcja", "Ból gardła", "Gorączka")),
                note = "3 dni odpoczynku i nawodnienia. HRV wróciło do normy po 4 dniach.",
                followUpScheduledAtEpochMs = null,
                isActive = false
            ),
            IllnessEpisodeEntity(
                startDateIso = earlyIllStart.toString(),
                endDateIso = earlyIllStart.plusDays(1).toString(),
                symptomsCsv = encodeTags(listOf("Ból gardła")),
                note = "Krótkie przeziębienie złapane wcześnie dzięki spadkowi HRV.",
                followUpScheduledAtEpochMs = null,
                isActive = false
            )
        )

        dailyMetricDao.upsertAll(dailyEntities)
        activityDao.upsertAll(activities)
        journalDao.upsertAll(journalEntities)
        illnessEpisodeDao.upsertAll(episodes)
    }

    companion object {
        val DEFAULT_TAGS: List<CustomTagEntity> = listOf(
            // Nawyki
            CustomTagEntity("habit_late_dinner", "Późna kolacja", TagCategory.HABIT.name, false, true),
            CustomTagEntity("habit_coffee_15", "Kawa po 15:00", TagCategory.HABIT.name, false, true),
            CustomTagEntity("habit_alcohol", "Alkohol", TagCategory.HABIT.name, false, true),
            CustomTagEntity("habit_walk", "Spacer", TagCategory.HABIT.name, false, true),
            CustomTagEntity("habit_workout", "Trening", TagCategory.HABIT.name, false, true),
            CustomTagEntity("habit_magnesium", "Magnez / Suplementy", TagCategory.HABIT.name, false, true),
            CustomTagEntity("habit_screen_bed", "Ekran przed snem", TagCategory.HABIT.name, false, true),
            CustomTagEntity("habit_high_stress", "Dużo stresu", TagCategory.HABIT.name, false, true),
            // Samopoczucie / Objawy
            CustomTagEntity("sym_sore_throat", "Ból gardła", TagCategory.SYMPTOM.name, false, true),
            CustomTagEntity("sym_cold", "Katar / infekcja", TagCategory.SYMPTOM.name, false, true),
            CustomTagEntity("sym_fever", "Gorączka", TagCategory.SYMPTOM.name, false, true),
            CustomTagEntity("sym_allergy", "Alergia", TagCategory.SYMPTOM.name, false, true),
            CustomTagEntity("sym_stress_fatigue", "Stres / Przemęczenie", TagCategory.SYMPTOM.name, false, true),
            CustomTagEntity("sym_hangover", "Alkohol / Kac", TagCategory.SYMPTOM.name, false, true),
            CustomTagEntity("sym_muscle_ache", "Ból mięśni", TagCategory.SYMPTOM.name, false, true),
            CustomTagEntity("sym_headache", "Ból głowy", TagCategory.SYMPTOM.name, false, true),
        )
    }
}
