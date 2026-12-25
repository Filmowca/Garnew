package com.garnew.app.data.source

import com.garnew.app.R
import com.garnew.app.data.local.dao.ActivityDao
import com.garnew.app.data.local.dao.BodyMetricDao
import com.garnew.app.data.local.dao.CaffeineDao
import com.garnew.app.data.local.dao.CustomTagDao
import com.garnew.app.data.local.dao.DailyMetricDao
import com.garnew.app.data.local.dao.GearDao
import com.garnew.app.data.local.dao.HydrationDao
import com.garnew.app.data.local.dao.IllnessEpisodeDao
import com.garnew.app.data.local.dao.JournalDao
import com.garnew.app.data.local.dao.NapDao
import com.garnew.app.data.local.dao.PainLogDao
import com.garnew.app.data.local.dao.StrengthDao
import com.garnew.app.data.local.dao.SupplementDao
import com.garnew.app.data.local.encodeGpsPoints
import com.garnew.app.data.local.encodeSeries
import com.garnew.app.data.local.encodeSplits
import com.garnew.app.data.local.encodeTags
import com.garnew.app.data.local.entity.ActivityEntity
import com.garnew.app.data.local.entity.BodyMetricEntity
import com.garnew.app.data.local.entity.CaffeineLogEntity
import com.garnew.app.data.local.entity.CustomTagEntity
import com.garnew.app.data.local.entity.DailyMetricEntity
import com.garnew.app.data.local.entity.GearEntity
import com.garnew.app.data.local.entity.HydrationLogEntity
import com.garnew.app.data.local.entity.IllnessEpisodeEntity
import com.garnew.app.data.local.entity.JournalEntryEntity
import com.garnew.app.data.local.entity.NapLogEntity
import com.garnew.app.data.local.entity.PainLogEntity
import com.garnew.app.data.local.entity.StrengthSetEntity
import com.garnew.app.data.local.entity.SupplementEntity
import com.garnew.app.data.local.entity.SupplementIntakeEntity
import com.garnew.app.data.text.AndroidGarnewTextProvider
import com.garnew.app.domain.model.ActivitySeriesPoint
import com.garnew.app.domain.model.ActivitySplit
import com.garnew.app.domain.model.BodyRegion
import com.garnew.app.domain.model.ConnectionTestResult
import com.garnew.app.domain.model.GearCategory
import com.garnew.app.domain.model.GpsPoint
import com.garnew.app.domain.model.MuscleGroup
import com.garnew.app.domain.model.SupplementTimeOfDay
import com.garnew.app.domain.model.SyncResult
import com.garnew.app.domain.model.TagCategory
import com.garnew.app.domain.text.CanonicalTags
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

/**
 * 45-day realistic local demo dataset generator covering wellness metrics, habit correlations,
 * illness episodes, ~20 detailed GPS workouts (tracks, splits, telemetry, VO2 Max, RPE), and
 * default Gear Tracker items (shoes & gravel bike).
 */
@Singleton
class DemoGarminDataSource @Inject constructor(
    private val dailyMetricDao: DailyMetricDao,
    private val activityDao: ActivityDao,
    private val journalDao: JournalDao,
    private val customTagDao: CustomTagDao,
    private val illnessEpisodeDao: IllnessEpisodeDao,
    private val gearDao: GearDao,
    private val bodyMetricDao: BodyMetricDao,
    private val hydrationDao: HydrationDao,
    private val caffeineDao: CaffeineDao,
    private val supplementDao: SupplementDao,
    private val painLogDao: PainLogDao,
    private val napDao: NapDao,
    private val strengthDao: StrengthDao,
    private val text: AndroidGarnewTextProvider
) : GarminDataSource {

    override suspend fun syncDays(days: Int): SyncResult {
        ensureDefaultTags()
        ensureDefaultGear()
        ensureDefaultSupplements()
        if (dailyMetricDao.count() == 0) {
            generateAndStore(days = days.coerceAtLeast(90), seed = 2026042L)
        } else {
            if (bodyMetricDao.getAll().isEmpty()) {
                seedV11DemoSupplementsAndBody(days = 45, seed = 2026042L)
            }
            if (strengthDao.count() == 0) {
                seedV13DemoNapsAndStrength()
            }
        }
        val count = dailyMetricDao.count()
        return SyncResult(
            success = true,
            syncedDays = count,
            message = text.string(R.string.msg_demo_synced, count)
        )
    }

    suspend fun regenerateDemoData(seed: Long = System.currentTimeMillis()): SyncResult {
        dailyMetricDao.clearAll()
        activityDao.clearAll()
        journalDao.clearAll()
        illnessEpisodeDao.clearAll()
        gearDao.clearAll()
        bodyMetricDao.clearAll()
        hydrationDao.clearAll()
        caffeineDao.clearAll()
        supplementDao.clearAllIntakes()
        supplementDao.clearAll()
        painLogDao.clearAll()
        napDao.clearAll()
        strengthDao.clearAll()
        ensureDefaultTags()
        ensureDefaultGear()
        ensureDefaultSupplements()
        generateAndStore(days = 90, seed = seed)
        return SyncResult(
            success = true,
            syncedDays = 90,
            message = text.string(R.string.msg_demo_regenerated)
        )
    }

    override suspend fun testConnection(): ConnectionTestResult {
        return ConnectionTestResult(
            success = true,
            message = text.string(R.string.msg_demo_conn_ok)
        )
    }

    suspend fun ensureDefaultTags() {
        if (customTagDao.count() > 0) return
        customTagDao.upsertAll(DEFAULT_TAGS)
    }

    suspend fun ensureDefaultGear() {
        if (gearDao.count() > 0) return
        val now = System.currentTimeMillis()
        gearDao.upsertAll(
            listOf(
                GearEntity(
                    id = GEAR_RUNNING_SHOES,
                    name = CanonicalTags.DEMO_GEAR_SHOES,
                    category = GearCategory.SHOES.name,
                    defaultActivityType = CanonicalTags.ACT_TYPE_RUNNING,
                    maxDistanceKm = 600.0,
                    initialDistanceKm = 420.0,
                    isArchived = false,
                    createdAtEpochMs = now - 2000L
                ),
                GearEntity(
                    id = GEAR_GRAVEL_BIKE,
                    name = CanonicalTags.DEMO_GEAR_BIKE,
                    category = GearCategory.BIKE.name,
                    defaultActivityType = CanonicalTags.ACT_TYPE_CYCLING,
                    maxDistanceKm = 3000.0,
                    initialDistanceKm = 1150.0,
                    isArchived = false,
                    createdAtEpochMs = now - 1000L
                )
            )
        )
    }

    private suspend fun generateAndStore(days: Int, seed: Long) {
        val random = Random(seed)
        val today = LocalDate.now()
        val startDate = today.minusDays((days - 1).toLong())

        val habitsByDayIndex = mutableMapOf<Int, MutableList<String>>()
        val symptomsByDayIndex = mutableMapOf<Int, MutableList<String>>()
        val notesByDayIndex = mutableMapOf<Int, String>()

        val mainIllnessStartIdx = days - 13
        val mainIllnessIndices = setOf(mainIllnessStartIdx, mainIllnessStartIdx + 1, mainIllnessStartIdx + 2)
        val earlyIllnessStartIdx = days - 31
        val earlyIllnessIndices = setOf(earlyIllnessStartIdx, earlyIllnessStartIdx + 1)
        val recentDipYesterdayIdx = days - 2
        val recentDipTodayIdx = days - 1

        for (i in 0 until days - 1) {
            val habits = mutableListOf<String>()
            val symptoms = mutableListOf<String>()

            val isIll = i in mainIllnessIndices || i in earlyIllnessIndices
            if (!isIll) {
                if (i % 3 == 0 || i % 7 == 5) habits.add(CanonicalTags.HABIT_WALK)
                if (i % 4 == 1) habits.add(CanonicalTags.HABIT_MAGNESIUM)
                if (i % 5 == 2 && i < days - 3) habits.add(CanonicalTags.HABIT_LATE_DINNER)
                if (i % 6 == 4 && i < days - 3) habits.add(CanonicalTags.HABIT_COFFEE_15)
                if (i in listOf(4, 10, 18, 24, 29, 38)) habits.add(CanonicalTags.HABIT_ALCOHOL)
                if (i % 3 == 2 && i < days - 2) habits.add(CanonicalTags.HABIT_WORKOUT)
                if (i in listOf(7, 21)) habits.add(CanonicalTags.HABIT_SCREEN_BED)
                if (i in listOf(9, 22, 39, recentDipYesterdayIdx)) habits.add(CanonicalTags.HABIT_HIGH_STRESS)
            }

            if (i in mainIllnessIndices) {
                symptoms.add(CanonicalTags.SYM_COLD)
                if (i == mainIllnessStartIdx || i == mainIllnessStartIdx + 1) {
                    symptoms.add(CanonicalTags.SYM_SORE_THROAT)
                }
                if (i == mainIllnessStartIdx + 1) {
                    symptoms.add(CanonicalTags.SYM_FEVER)
                }
                if (i == mainIllnessStartIdx) {
                    notesByDayIndex[i] = CanonicalTags.DEMO_NOTE_ILLNESS_1
                }
            } else if (i in earlyIllnessIndices) {
                symptoms.add(CanonicalTags.SYM_SORE_THROAT)
                if (i == earlyIllnessStartIdx) {
                    notesByDayIndex[i] = CanonicalTags.DEMO_NOTE_ILLNESS_2
                }
            } else if (i == recentDipYesterdayIdx) {
                symptoms.add(CanonicalTags.SYM_STRESS_FATIGUE)
                notesByDayIndex[i] = CanonicalTags.DEMO_NOTE_STRESS
            }

            if (habits.isNotEmpty()) habitsByDayIndex[i] = habits
            if (symptoms.isNotEmpty()) symptomsByDayIndex[i] = symptoms
        }

        val dailyEntities = mutableListOf<DailyMetricEntity>()
        val activities = mutableListOf<ActivityEntity>()
        val journalEntities = mutableListOf<JournalEntryEntity>()
        var runCounter = 0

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
            var bedtimeOffset = -45 + random.nextInt(-20, 25)
            var bodyBatteryMorning = 78 + random.nextInt(-7, 8)
            var avgStress = 27 + random.nextInt(-6, 7)
            var nightStress = 15 + random.nextInt(-3, 4)
            var respRate = 13.8 + random.nextDouble(-0.4, 0.4)
            var spo2 = 96.9 + random.nextDouble(-0.4, 0.4)
            var steps = 8400 + random.nextInt(-1800, 2200)
            var modMin = 24 + random.nextInt(-10, 14)
            var vigMin = 6 + random.nextInt(0, 10)

            if (CanonicalTags.HABIT_WALK in prevHabits) {
                hrv += 6.5; rhr -= 1.6; deepRatio += 0.032; sleepMin += 16; bodyBatteryMorning += 7; nightStress -= 2
            }
            if (CanonicalTags.HABIT_MAGNESIUM in prevHabits) {
                hrv += 4.5; rhr -= 1.1; deepRatio += 0.026; awakeMin -= 5; bodyBatteryMorning += 5
            }
            if (CanonicalTags.HABIT_ALCOHOL in prevHabits) {
                hrv -= 13.0; rhr += 5.2; deepRatio -= 0.055; sleepMin -= 34; bedtimeOffset += 48; bodyBatteryMorning -= 18; nightStress += 12; respRate += 0.6
            }
            if (CanonicalTags.HABIT_LATE_DINNER in prevHabits) {
                hrv -= 7.5; rhr += 2.8; deepRatio -= 0.03; sleepMin -= 18; bodyBatteryMorning -= 10; nightStress += 7
            }
            if (CanonicalTags.HABIT_COFFEE_15 in prevHabits) {
                hrv -= 5.0; rhr += 1.5; sleepMin -= 28; awakeMin += 12; bedtimeOffset += 30; bodyBatteryMorning -= 8
            }
            if (CanonicalTags.HABIT_HIGH_STRESS in prevHabits) {
                hrv -= 6.0; rhr += 2.2; avgStress += 14; nightStress += 8; bodyBatteryMorning -= 9
            }

            if (i == mainIllnessStartIdx - 1 || i == earlyIllnessStartIdx - 1) {
                hrv -= 9.5; rhr += 3.2; nightStress += 6; respRate += 0.7; bodyBatteryMorning -= 10
            }

            if (i in mainIllnessIndices) {
                val peak = if (i == mainIllnessStartIdx + 1) 1.25 else 1.0
                hrv -= 18.0 * peak; rhr += 8.5 * peak; respRate += 2.4 * peak
                nightStress += (18 * peak).roundToInt(); avgStress += 20; spo2 -= 1.6 * peak
                bodyBatteryMorning -= 30; sleepMin += 35; deepRatio -= 0.05
                steps = 2200 + random.nextInt(-500, 900); modMin = 0; vigMin = 0
            }

            if (i in earlyIllnessIndices) {
                hrv -= 14.0; rhr += 6.0; respRate += 1.6; nightStress += 12; spo2 -= 1.0
                bodyBatteryMorning -= 20; steps = 3400 + random.nextInt(-600, 800); modMin = 5; vigMin = 0
            }

            if (i == recentDipYesterdayIdx) {
                hrv -= 7.5; rhr += 3.0; nightStress += 8; respRate += 0.8; sleepMin -= 40; bodyBatteryMorning -= 12
            }
            if (i == recentDipTodayIdx) {
                hrv = 44.5; rhr = 62.0; respRate = 15.9; nightStress = 29; avgStress = 41; spo2 = 95.3
                sleepMin = 385; deepRatio = 0.14; remRatio = 0.19; awakeMin = 29; bedtimeOffset = 15
                bodyBatteryMorning = 52; steps = 4650; modMin = 15; vigMin = 0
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

            // Rich ~20 workouts across 45 days (Runs, Gravel Cycling, Strength, Walks)
            if (CanonicalTags.HABIT_WORKOUT in todayHabits) {
                when (i % 3) {
                    0 -> { // Running (improves slightly in aerobic efficiency over 45 days!)
                        val progression = i.toDouble() / days.toDouble()
                        val distM = (5400 + (runCounter % 3) * 1800 + random.nextInt(-250, 350)).toDouble()
                        val basePaceSec = (335 - (progression * 18).roundToInt() + random.nextInt(-8, 8))
                        val durMin = ((distM / 1000.0) * basePaceSec / 60.0).roundToInt().coerceAtLeast(24)
                        val avgHr = (151 - (progression * 7).roundToInt() + random.nextInt(-3, 4))
                        val vo2 = ((47.2 + progression * 2.1 + random.nextDouble(-0.3, 0.3)) * 10).roundToInt() / 10.0
                        val rpeVal = if (i >= days - 6) 6 else (5 + random.nextInt(0, 3))
                        activities += buildRichActivity(
                            id = "demo_act_${date}_run",
                            dateIso = date.toString(),
                            name = CanonicalTags.DEMO_ACT_RUN,
                            type = CanonicalTags.ACT_TYPE_RUNNING,
                            durationMin = durMin,
                            distanceMeters = distM,
                            avgHr = avgHr,
                            cadence = 172 + random.nextInt(-4, 5),
                            power = 255 + random.nextInt(-18, 22),
                            vo2Max = vo2,
                            rpe = rpeVal,
                            feeling = 4,
                            gearId = GEAR_RUNNING_SHOES,
                            hasGps = true,
                            loopSeed = i,
                            random = random
                        )
                        runCounter++
                    }
                    1 -> { // Cycling (Gravel ride)
                        val distM = (22_000 + random.nextInt(-3500, 7500)).toDouble()
                        val durMin = (distM / 1000.0 * 2.65).roundToInt().coerceAtLeast(45)
                        val avgHr = 138 + random.nextInt(-5, 7)
                        activities += buildRichActivity(
                            id = "demo_act_${date}_bike",
                            dateIso = date.toString(),
                            name = CanonicalTags.DEMO_ACT_BIKE,
                            type = CanonicalTags.ACT_TYPE_CYCLING,
                            durationMin = durMin,
                            distanceMeters = distM,
                            avgHr = avgHr,
                            cadence = 84 + random.nextInt(-4, 5),
                            power = 188 + random.nextInt(-15, 25),
                            vo2Max = ((48.1 + (i / 45.0) * 1.4) * 10).roundToInt() / 10.0,
                            rpe = 6,
                            feeling = 4,
                            gearId = GEAR_GRAVEL_BIKE,
                            hasGps = true,
                            loopSeed = i + 100,
                            random = random
                        )
                    }
                    else -> { // Strength
                        val durMin = 42 + random.nextInt(-5, 8)
                        val avgHr = 122 + random.nextInt(-6, 8)
                        activities += buildRichActivity(
                            id = "demo_act_${date}_str",
                            dateIso = date.toString(),
                            name = CanonicalTags.DEMO_ACT_STRENGTH,
                            type = CanonicalTags.ACT_TYPE_STRENGTH,
                            durationMin = durMin,
                            distanceMeters = 0.0,
                            avgHr = avgHr,
                            cadence = 0,
                            power = 0,
                            vo2Max = null,
                            rpe = 6 + random.nextInt(0, 2),
                            feeling = 4,
                            gearId = null,
                            hasGps = false,
                            loopSeed = i,
                            random = random
                        )
                    }
                }
            } else if ((CanonicalTags.HABIT_WALK in todayHabits && i % 2 == 0) || i == recentDipTodayIdx) {
                val distM = (2600 + random.nextInt(-300, 1200)).toDouble()
                val durMin = 28 + random.nextInt(-5, 14)
                val avgHr = 101 + random.nextInt(-5, 7)
                activities += buildRichActivity(
                    id = "demo_act_${date}_walk",
                    dateIso = date.toString(),
                    name = if (i == recentDipTodayIdx) CanonicalTags.DEMO_ACT_MORNING_WALK else CanonicalTags.DEMO_ACT_RECOVERY_WALK,
                    type = CanonicalTags.ACT_TYPE_WALKING,
                    durationMin = durMin,
                    distanceMeters = distM,
                    avgHr = avgHr,
                    cadence = 114 + random.nextInt(-4, 5),
                    power = 0,
                    vo2Max = null,
                    rpe = if (i == recentDipTodayIdx) 3 else 2,
                    feeling = if (i == recentDipTodayIdx) 3 else 5,
                    gearId = null,
                    hasGps = true,
                    loopSeed = i + 200,
                    random = random
                )
            }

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

        val mainIllStart = startDate.plusDays(mainIllnessStartIdx.toLong())
        val earlyIllStart = startDate.plusDays(earlyIllnessStartIdx.toLong())
        val episodes = listOf(
            IllnessEpisodeEntity(
                startDateIso = mainIllStart.toString(),
                endDateIso = mainIllStart.plusDays(2).toString(),
                symptomsCsv = encodeTags(listOf(CanonicalTags.SYM_COLD, CanonicalTags.SYM_SORE_THROAT, CanonicalTags.SYM_FEVER)),
                note = CanonicalTags.DEMO_EP_1_NOTE,
                followUpScheduledAtEpochMs = null,
                isActive = false
            ),
            IllnessEpisodeEntity(
                startDateIso = earlyIllStart.toString(),
                endDateIso = earlyIllStart.plusDays(1).toString(),
                symptomsCsv = encodeTags(listOf(CanonicalTags.SYM_SORE_THROAT)),
                note = CanonicalTags.DEMO_EP_2_NOTE,
                followUpScheduledAtEpochMs = null,
                isActive = false
            )
        )

        dailyMetricDao.upsertAll(dailyEntities)
        activityDao.upsertAll(activities)
        journalDao.upsertAll(journalEntities)
        illnessEpisodeDao.upsertAll(episodes)
        seedV11DemoSupplementsAndBody(days = days, seed = seed)
    }

    suspend fun ensureDefaultSupplements() {
        if (supplementDao.count() > 0) return
        supplementDao.upsertAll(
            listOf(
                SupplementEntity(
                    id = SUPP_MAGNESIUM,
                    name = CanonicalTags.DEMO_SUPP_MAGNESIUM,
                    dosage = "400 mg",
                    timeOfDay = SupplementTimeOfDay.EVENING.name,
                    reminderEnabled = true,
                    reminderHour = 21,
                    reminderMinute = 0
                ),
                SupplementEntity(
                    id = SUPP_VITD3,
                    name = CanonicalTags.DEMO_SUPP_VITD3,
                    dosage = "2000 IU",
                    timeOfDay = SupplementTimeOfDay.MORNING.name,
                    reminderEnabled = true,
                    reminderHour = 8,
                    reminderMinute = 30
                ),
                SupplementEntity(
                    id = SUPP_CREATINE,
                    name = CanonicalTags.DEMO_SUPP_CREATINE,
                    dosage = "5 g",
                    timeOfDay = SupplementTimeOfDay.NOON.name,
                    reminderEnabled = false,
                    reminderHour = 13,
                    reminderMinute = 0
                )
            )
        )
    }

    private suspend fun seedV11DemoSupplementsAndBody(days: Int, seed: Long) {
        ensureDefaultSupplements()
        val random = Random(seed + 911L)
        val today = LocalDate.now()
        val startDate = today.minusDays((days - 1).toLong())
        val zone = ZoneId.systemDefault()

        val bodyList = mutableListOf<BodyMetricEntity>()
        val waterList = mutableListOf<HydrationLogEntity>()
        val cafList = mutableListOf<CaffeineLogEntity>()
        val intakeList = mutableListOf<SupplementIntakeEntity>()

        for (i in 0 until days) {
            val date = startDate.plusDays(i.toLong())
            // Gentle downward trend (77.8 -> 76.2 kg) with realistic daily ±0.45 kg water fluctuations
            val trendBase = 77.8 - (i.toDouble() / days) * 1.6
            val rawWeight = ((trendBase + random.nextDouble(-0.42, 0.48)) * 10.0).roundToInt() / 10.0
            val fatPct = ((16.8 - (i.toDouble() / days) * 0.5 + random.nextDouble(-0.2, 0.2)) * 10.0).roundToInt() / 10.0
            if (i % 2 == 0 || i >= days - 7) {
                bodyList += BodyMetricEntity(
                    dateIso = date.toString(),
                    weightKg = rawWeight,
                    bodyFatPct = fatPct,
                    muscleMassKg = ((rawWeight * (1.0 - fatPct / 100.0) * 0.82) * 10.0).roundToInt() / 10.0,
                    source = "DEMO"
                )
            }

            // Hydration logs (today partially filled so user can tap +250 ml!)
            val glasses = if (i == days - 1) 5 else (6 + random.nextInt(0, 4))
            for (g in 0 until glasses) {
                val (hour, minute) = hydrationTimeForGlass(g, glasses)
                val ts = date.atTime(hour, minute).atZone(zone).toInstant().toEpochMilli()
                waterList += HydrationLogEntity(
                    dateIso = date.toString(),
                    timestampEpochMs = ts,
                    amountMl = 250,
                    source = "DEMO"
                )
            }

            // Caffeine logs: morning coffee daily + occasional late 16:30 coffee matching HABIT_COFFEE_15 days
            val morningTs = date.atTime(8, 30).atZone(zone).toInstant().toEpochMilli()
            cafList += CaffeineLogEntity(
                dateIso = date.toString(),
                timestampEpochMs = morningTs,
                amountMg = 120,
                label = "Coffee"
            )
            if (i == days - 1) {
                val earlyAfternoonTs = date.atTime(13, 15).atZone(zone).toInstant().toEpochMilli()
                cafList += CaffeineLogEntity(
                    dateIso = date.toString(),
                    timestampEpochMs = earlyAfternoonTs,
                    amountMg = 75,
                    label = "Espresso"
                )
            } else if (i % 6 == 4) {
                val lateTs = date.atTime(16, 45).atZone(zone).toInstant().toEpochMilli()
                cafList += CaffeineLogEntity(
                    dateIso = date.toString(),
                    timestampEpochMs = lateTs,
                    amountMg = 120,
                    label = "Coffee"
                )
            }

            // Supplement intakes across 45 days (creates real correlation data!)
            if (i % 4 == 1 || i % 3 == 0) {
                intakeList += SupplementIntakeEntity(
                    id = "${date}_$SUPP_MAGNESIUM",
                    dateIso = date.toString(),
                    supplementId = SUPP_MAGNESIUM,
                    taken = true,
                    takenAtEpochMs = date.atTime(21, 5).atZone(zone).toInstant().toEpochMilli()
                )
            }
            if (i % 2 == 0) {
                intakeList += SupplementIntakeEntity(
                    id = "${date}_$SUPP_VITD3",
                    dateIso = date.toString(),
                    supplementId = SUPP_VITD3,
                    taken = true,
                    takenAtEpochMs = date.atTime(8, 35).atZone(zone).toInstant().toEpochMilli()
                )
            }
            if (i % 3 == 1 && i < days - 1) {
                intakeList += SupplementIntakeEntity(
                    id = "${date}_$SUPP_CREATINE",
                    dateIso = date.toString(),
                    supplementId = SUPP_CREATINE,
                    taken = true,
                    takenAtEpochMs = date.atTime(13, 10).atZone(zone).toInstant().toEpochMilli()
                )
            }
        }

        // 3 Body Pain Map logs (including recurring Knees linked to running shoes so pattern detector fires!)
        val painLogs = listOf(
            PainLogEntity(
                dateIso = today.minusDays(18).toString(),
                region = BodyRegion.KNEES.name,
                severity = 1,
                gearId = GEAR_RUNNING_SHOES,
                note = "Mild stiffness after longer park loop"
            ),
            PainLogEntity(
                dateIso = today.minusDays(10).toString(),
                region = BodyRegion.KNEES.name,
                severity = 2,
                gearId = GEAR_RUNNING_SHOES,
                note = "Right knee felt tight at km 5"
            ),
            PainLogEntity(
                dateIso = today.minusDays(3).toString(),
                region = BodyRegion.KNEES.name,
                severity = 1,
                gearId = GEAR_RUNNING_SHOES,
                note = "Light ache after run"
            ),
            PainLogEntity(
                dateIso = today.minusDays(6).toString(),
                region = BodyRegion.CALVES.name,
                severity = 1,
                gearId = GEAR_RUNNING_SHOES,
                note = "Tight calves"
            )
        )

        bodyMetricDao.upsertAll(bodyList)
        hydrationDao.insertAll(waterList)
        caffeineDao.insertAll(cafList)
        supplementDao.upsertIntakes(intakeList)
        painLogDao.insertAll(painLogs)
        seedV13DemoNapsAndStrength()
    }

    suspend fun seedV13DemoNapsAndStrength() {
        val today = LocalDate.now()
        val zone = ZoneId.systemDefault()
        if (napDao.getAll().isEmpty()) {
            val demoNaps = listOf(
                NapLogEntity(
                    dateIso = today.minusDays(2).toString(),
                    timestampEpochMs = today.minusDays(2).atTime(14, 15).atZone(zone).toInstant().toEpochMilli(),
                    durationMin = 20,
                    note = "Power nap"
                ),
                NapLogEntity(
                    dateIso = today.minusDays(6).toString(),
                    timestampEpochMs = today.minusDays(6).atTime(15, 0).atZone(zone).toInstant().toEpochMilli(),
                    durationMin = 35,
                    note = "Post-run rest"
                )
            )
            napDao.insertAll(demoNaps)
        }
        if (strengthDao.count() == 0) {
            fun ts(daysAgo: Long, hour: Int): Long =
                today.minusDays(daysAgo).atTime(hour, 15).atZone(zone).toInstant().toEpochMilli()

            val demoSets = listOf(
                // 1 day ago: Upper Push + Core (shows realistic Chest/Shoulders/Arms fatigue!)
                StrengthSetEntity(dateIso = today.minusDays(1).toString(), timestampEpochMs = ts(1, 18), exerciseKey = "bench_press", exerciseName = "Bench Press", muscleGroup = MuscleGroup.CHEST.name, setsCount = 4, reps = 8, weightKg = 72.5, rpe = 8),
                StrengthSetEntity(dateIso = today.minusDays(1).toString(), timestampEpochMs = ts(1, 18), exerciseKey = "overhead_press", exerciseName = "Overhead Press", muscleGroup = MuscleGroup.SHOULDERS.name, setsCount = 3, reps = 10, weightKg = 42.5, rpe = 8),
                StrengthSetEntity(dateIso = today.minusDays(1).toString(), timestampEpochMs = ts(1, 18), exerciseKey = "push_ups", exerciseName = "Push-ups", muscleGroup = MuscleGroup.ARMS.name, setsCount = 3, reps = 15, weightKg = 25.0, rpe = 7),
                // 2 days ago: Legs (Quads / Hamstrings partially recovered)
                StrengthSetEntity(dateIso = today.minusDays(2).toString(), timestampEpochMs = ts(2, 17), exerciseKey = "squat", exerciseName = "Back Squat", muscleGroup = MuscleGroup.QUADS.name, setsCount = 4, reps = 6, weightKg = 92.5, rpe = 8),
                StrengthSetEntity(dateIso = today.minusDays(2).toString(), timestampEpochMs = ts(2, 17), exerciseKey = "deadlift", exerciseName = "Romanian Deadlift", muscleGroup = MuscleGroup.HAMSTRINGS_GLUTES.name, setsCount = 3, reps = 8, weightKg = 95.0, rpe = 8),
                StrengthSetEntity(dateIso = today.minusDays(2).toString(), timestampEpochMs = ts(2, 17), exerciseKey = "calf_raise", exerciseName = "Calf Raise", muscleGroup = MuscleGroup.CALVES.name, setsCount = 3, reps = 15, weightKg = 45.0, rpe = 7),
                // 4 days ago: Back & Core (mostly fresh now)
                StrengthSetEntity(dateIso = today.minusDays(4).toString(), timestampEpochMs = ts(4, 18), exerciseKey = "barbell_row", exerciseName = "Barbell Row", muscleGroup = MuscleGroup.BACK.name, setsCount = 4, reps = 8, weightKg = 67.5, rpe = 7),
                StrengthSetEntity(dateIso = today.minusDays(4).toString(), timestampEpochMs = ts(4, 18), exerciseKey = "pull_ups", exerciseName = "Pull-ups", muscleGroup = MuscleGroup.BACK.name, setsCount = 3, reps = 8, weightKg = 76.0, rpe = 8),
                StrengthSetEntity(dateIso = today.minusDays(4).toString(), timestampEpochMs = ts(4, 18), exerciseKey = "plank", exerciseName = "Weighted Plank", muscleGroup = MuscleGroup.CORE.name, setsCount = 3, reps = 12, weightKg = 15.0, rpe = 7),
                // 9 days ago: Previous week baseline for tonnage progression
                StrengthSetEntity(dateIso = today.minusDays(9).toString(), timestampEpochMs = ts(9, 18), exerciseKey = "bench_press", exerciseName = "Bench Press", muscleGroup = MuscleGroup.CHEST.name, setsCount = 4, reps = 8, weightKg = 70.0, rpe = 8),
                StrengthSetEntity(dateIso = today.minusDays(10).toString(), timestampEpochMs = ts(10, 17), exerciseKey = "squat", exerciseName = "Back Squat", muscleGroup = MuscleGroup.QUADS.name, setsCount = 4, reps = 6, weightKg = 90.0, rpe = 8),
                StrengthSetEntity(dateIso = today.minusDays(11).toString(), timestampEpochMs = ts(11, 18), exerciseKey = "barbell_row", exerciseName = "Barbell Row", muscleGroup = MuscleGroup.BACK.name, setsCount = 4, reps = 8, weightKg = 65.0, rpe = 7)
            )
            strengthDao.insertAll(demoSets)
        }
    }

    private fun buildRichActivity(
        id: String,
        dateIso: String,
        name: String,
        type: String,
        durationMin: Int,
        distanceMeters: Double,
        avgHr: Int,
        cadence: Int,
        power: Int,
        vo2Max: Double?,
        rpe: Int?,
        feeling: Int?,
        gearId: String?,
        hasGps: Boolean,
        loopSeed: Int,
        random: Random
    ): ActivityEntity {
        val maxHr = (avgHr + 18 + random.nextInt(0, 8)).coerceAtMost(192)
        val load = when (type) {
            CanonicalTags.ACT_TYPE_RUNNING -> ((durationMin * (avgHr / 140.0) * 1.9).roundToInt()).coerceIn(45, 165)
            CanonicalTags.ACT_TYPE_CYCLING -> ((durationMin * (avgHr / 140.0) * 1.45).roundToInt()).coerceIn(45, 190)
            CanonicalTags.ACT_TYPE_STRENGTH -> (48 + random.nextInt(-6, 14))
            else -> (20 + random.nextInt(-4, 10))
        }
        val calories = (durationMin * (avgHr / 14.0)).roundToInt().coerceAtLeast(80)
        val aerobicEffect = ((load / 26.0).coerceIn(1.2, 4.8) * 10).roundToInt() / 10.0
        val anaerobicEffect = ((load / 62.0).coerceIn(0.2, 3.6) * 10).roundToInt() / 10.0
        val elevGain = if (hasGps) (distanceMeters / 1000.0 * (8.0 + (loopSeed % 6))).roundToInt().toDouble() else 0.0

        val basePaceSec = if (distanceMeters > 300.0) {
            ((durationMin * 60.0) / (distanceMeters / 1000.0)).roundToInt().coerceIn(140, 800)
        } else 0

        // Synthetic smooth closed-loop GPS track (~40 points)
        val gpsPoints = if (hasGps && distanceMeters > 200.0) {
            val baseLat = 52.231 + (loopSeed % 5) * 0.002
            val baseLon = 21.012 + (loopSeed % 4) * 0.003
            val radiusLat = (distanceMeters / 1000.0) * 0.0014
            val radiusLon = radiusLat * 1.45
            val count = 42
            (0 until count).map { idx ->
                val theta = (idx.toDouble() / (count - 1)) * 2.0 * PI
                val wobble = 1.0 + 0.22 * sin(theta * 3.0 + loopSeed) + 0.12 * cos(theta * 2.0)
                val lat = baseLat + sin(theta) * radiusLat * wobble
                val lon = baseLon + cos(theta) * radiusLon * wobble
                val hrWave = (avgHr - 12 + (24 * sin(theta * 0.8 + 0.4)).roundToInt() + random.nextInt(-3, 4)).coerceIn(90, maxHr)
                val paceWave = (basePaceSec + (18 * cos(theta * 2.0)).roundToInt()).coerceAtLeast(130)
                val elev = 112.0 + elevGain * 0.45 * (1.0 - cos(theta * 1.5))
                GpsPoint(
                    lat = lat,
                    lon = lon,
                    hr = hrWave,
                    paceSecPerKm = paceWave,
                    elevationM = (elev * 10).roundToInt() / 10.0
                )
            }
        } else emptyList()

        // Synthetic 1km splits
        val fullKm = (distanceMeters / 1000.0).toInt().coerceIn(0, 12)
        val splits = if (fullKm >= 1) {
            (1..fullKm).map { km ->
                val splitPace = (basePaceSec + random.nextInt(-14, 14) - if (km == fullKm) 6 else 0).coerceAtLeast(140)
                ActivitySplit(
                    index = km,
                    distanceMeters = 1000.0,
                    durationSec = splitPace,
                    avgHr = (avgHr - 4 + km * 2 + random.nextInt(-2, 3)).coerceIn(90, maxHr),
                    paceSecPerKm = splitPace
                )
            }
        } else emptyList()

        // Synthetic telemetry series (24 evenly spaced samples)
        val seriesCount = 24
        val series = (0 until seriesCount).map { idx ->
            val frac = idx.toDouble() / (seriesCount - 1)
            val warmup = if (frac < 0.15) -14 else 0
            val finishKick = if (frac > 0.82) 10 else 0
            val hrSample = (avgHr + warmup + finishKick + (8 * sin(frac * PI * 3)).roundToInt()).coerceIn(85, maxHr)
            val paceSample = if (basePaceSec > 0) {
                (basePaceSec - finishKick + (14 * cos(frac * PI * 2.5)).roundToInt()).coerceAtLeast(130)
            } else 0
            val elevSample = 110.0 + elevGain * 0.5 * (1.0 - cos(frac * PI * 2))
            ActivitySeriesPoint(
                minuteOffset = ((frac * durationMin) * 10).roundToInt() / 10.0,
                hr = hrSample,
                paceSecPerKm = paceSample,
                elevationM = (elevSample * 10).roundToInt() / 10.0,
                cadence = if (cadence > 0) (cadence + random.nextInt(-4, 5)) else 0,
                powerWatts = if (power > 0) (power + random.nextInt(-18, 22)) else 0
            )
        }

        return ActivityEntity(
            id = id,
            dateIso = dateIso,
            name = name,
            type = type,
            durationMin = durationMin,
            distanceMeters = distanceMeters,
            avgHr = avgHr,
            calories = calories,
            trainingLoad = load,
            maxHr = maxHr,
            elevationGainMeters = elevGain,
            avgCadence = cadence,
            avgPowerWatts = power,
            vo2MaxEstimate = vo2Max,
            aerobicEffect = aerobicEffect,
            anaerobicEffect = anaerobicEffect,
            rpe = rpe,
            feeling = feeling,
            gearId = gearId,
            gpsPointsJson = encodeGpsPoints(gpsPoints),
            splitsJson = encodeSplits(splits),
            seriesJson = encodeSeries(series),
            source = "DEMO"
        )
    }

    companion object {
        const val GEAR_RUNNING_SHOES = "gear_demo_shoes"
        const val GEAR_GRAVEL_BIKE = "gear_demo_bike"
        const val SUPP_MAGNESIUM = "supp_demo_magnesium"
        const val SUPP_VITD3 = "supp_demo_vitd3"
        const val SUPP_CREATINE = "supp_demo_creatine"

        /**
         * Spreads [totalGlasses] hydration entries evenly between 07:30 and 21:30 so
         * `LocalDate.atTime(hour, minute)` is guaranteed valid (hour in 0..23, minute in 0..59)
         * regardless of glass count.
         */
        internal fun hydrationTimeForGlass(glassIndex: Int, totalGlasses: Int): Pair<Int, Int> {
            val safeTotal = totalGlasses.coerceAtLeast(1)
            val safeIndex = glassIndex.coerceIn(0, safeTotal - 1)
            val startMin = 7 * 60 + 30   // 07:30
            val spanMin = 14 * 60        // up to 21:30
            val offsetMin = if (safeTotal == 1) 0 else (safeIndex * spanMin) / (safeTotal - 1)
            val totalMin = (startMin + offsetMin).coerceIn(0, 23 * 60 + 59)
            return (totalMin / 60) to (totalMin % 60)
        }

        val DEFAULT_TAGS: List<CustomTagEntity> = listOf(
            CustomTagEntity(CanonicalTags.HABIT_LATE_DINNER, CanonicalTags.HABIT_LATE_DINNER, TagCategory.HABIT.name, false, true),
            CustomTagEntity(CanonicalTags.HABIT_COFFEE_15, CanonicalTags.HABIT_COFFEE_15, TagCategory.HABIT.name, false, true),
            CustomTagEntity(CanonicalTags.HABIT_ALCOHOL, CanonicalTags.HABIT_ALCOHOL, TagCategory.HABIT.name, false, true),
            CustomTagEntity(CanonicalTags.HABIT_WALK, CanonicalTags.HABIT_WALK, TagCategory.HABIT.name, false, true),
            CustomTagEntity(CanonicalTags.HABIT_WORKOUT, CanonicalTags.HABIT_WORKOUT, TagCategory.HABIT.name, false, true),
            CustomTagEntity(CanonicalTags.HABIT_MAGNESIUM, CanonicalTags.HABIT_MAGNESIUM, TagCategory.HABIT.name, false, true),
            CustomTagEntity(CanonicalTags.HABIT_SCREEN_BED, CanonicalTags.HABIT_SCREEN_BED, TagCategory.HABIT.name, false, true),
            CustomTagEntity(CanonicalTags.HABIT_HIGH_STRESS, CanonicalTags.HABIT_HIGH_STRESS, TagCategory.HABIT.name, false, true),
            CustomTagEntity(CanonicalTags.SYM_SORE_THROAT, CanonicalTags.SYM_SORE_THROAT, TagCategory.SYMPTOM.name, false, true),
            CustomTagEntity(CanonicalTags.SYM_COLD, CanonicalTags.SYM_COLD, TagCategory.SYMPTOM.name, false, true),
            CustomTagEntity(CanonicalTags.SYM_FEVER, CanonicalTags.SYM_FEVER, TagCategory.SYMPTOM.name, false, true),
            CustomTagEntity(CanonicalTags.SYM_ALLERGY, CanonicalTags.SYM_ALLERGY, TagCategory.SYMPTOM.name, false, true),
            CustomTagEntity(CanonicalTags.SYM_STRESS_FATIGUE, CanonicalTags.SYM_STRESS_FATIGUE, TagCategory.SYMPTOM.name, false, true),
            CustomTagEntity(CanonicalTags.SYM_HANGOVER, CanonicalTags.SYM_HANGOVER, TagCategory.SYMPTOM.name, false, true),
            CustomTagEntity(CanonicalTags.SYM_MUSCLE_ACHE, CanonicalTags.SYM_MUSCLE_ACHE, TagCategory.SYMPTOM.name, false, true),
            CustomTagEntity(CanonicalTags.SYM_HEADACHE, CanonicalTags.SYM_HEADACHE, TagCategory.SYMPTOM.name, false, true),
        )
    }
}
