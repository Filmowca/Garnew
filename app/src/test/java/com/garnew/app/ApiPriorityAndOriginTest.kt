package com.garnew.app

import com.garnew.app.data.local.toDomain
import com.garnew.app.data.remote.GarminDtoMapper
import com.garnew.app.domain.engine.DailyPulseEngine
import com.garnew.app.domain.engine.FitnessAgeEngine
import com.garnew.app.domain.engine.TrainingLoadEngine
import com.garnew.app.domain.model.DailyMetric
import com.garnew.app.domain.model.HrvStatusCategory
import com.garnew.app.domain.model.MetricOrigin
import com.garnew.app.domain.model.UserProfile
import com.garnew.app.domain.text.DefaultEnglishTextProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import java.time.LocalDate

class ApiPriorityAndOriginTest {

    private val text = DefaultEnglishTextProvider()
    private val fitnessAgeEngine = FitnessAgeEngine(text)
    private val pulseEngine = DailyPulseEngine()
    private val loadEngine = TrainingLoadEngine(text)

    private fun baseDay(
        date: LocalDate,
        hrv: Double = 60.0,
        garminFitnessAge: Double? = null,
        garminChrono: Double? = null,
        garminAchievable: Double? = null,
        garminVo2Max: Double? = null,
        garminHrvStatus: String? = null,
        garminHrvLow: Double? = null,
        garminHrvHigh: Double? = null
    ) = DailyMetric(
        date = date,
        steps = 8000,
        rhr = 56,
        hrv = hrv,
        sleepDurationMin = 450,
        deepSleepMin = 90,
        remSleepMin = 100,
        lightSleepMin = 260,
        awakeMin = 12,
        bedtimeOffsetMin = -45,
        wakeTimeMin = 420,
        bodyBatteryMorning = 80,
        bodyBatteryMin = 28,
        bodyBatteryMax = 84,
        avgStress = 25,
        nightStress = 14,
        respirationRate = 13.8,
        spo2 = 97.0,
        intensityMinutesModerate = 25,
        intensityMinutesVigorous = 10,
        garminFitnessAge = garminFitnessAge,
        garminChronologicalAge = garminChrono,
        garminAchievableFitnessAge = garminAchievable,
        garminVo2Max = garminVo2Max,
        garminHrvStatus = garminHrvStatus,
        garminHrvBalancedLow = garminHrvLow,
        garminHrvBalancedHigh = garminHrvHigh
    )

    @Test
    fun fitnessAgePrioritizesGarminApiThenFallsBackToCalculated() {
        val today = LocalDate.of(2026, 12, 26)
        val profile = UserProfile(birthDate = LocalDate.of(1994, 5, 15))

        val apiDays = listOf(
            baseDay(today.minusDays(1)),
            baseDay(today, garminFitnessAge = 27.5, garminChrono = 32.6, garminAchievable = 24.5)
        )
        val apiRes = fitnessAgeEngine.compute(apiDays, emptySet(), profile, today)
        assertEquals(MetricOrigin.GARMIN_API, apiRes.origin)
        assertEquals(27.5, apiRes.fitnessAge, 0.01)
        assertEquals(32.6, apiRes.chronologicalAge, 0.01)
        assertEquals(24.5, apiRes.achievableFitnessAge!!, 0.01)

        val localDays = listOf(baseDay(today.minusDays(1)), baseDay(today))
        val localRes = fitnessAgeEngine.compute(localDays, emptySet(), profile, today)
        assertEquals(MetricOrigin.CALCULATED, localRes.origin)
    }

    @Test
    fun hrvStatusAndVo2MaxPrioritizeGarminApiThenFallback() {
        val today = LocalDate.of(2026, 12, 26)
        val apiMetrics = (5 downTo 1).map { baseDay(today.minusDays(it.toLong()), hrv = 58.0) } +
            baseDay(
                date = today,
                hrv = 56.0,
                garminVo2Max = 53.4,
                garminHrvStatus = "BALANCED",
                garminHrvLow = 48.0,
                garminHrvHigh = 66.0
            )

        val pulseApi = pulseEngine.compute(apiMetrics, emptyList(), null, null, UserProfile(), false, today = today)!!
        assertNotNull(pulseApi.hrvStatus)
        assertEquals(MetricOrigin.GARMIN_API, pulseApi.hrvStatus!!.origin)
        assertEquals(HrvStatusCategory.BALANCED, pulseApi.hrvStatus!!.status)
        assertEquals(48.0, pulseApi.hrvStatus!!.baselineLowMs, 0.01)
        assertEquals(66.0, pulseApi.hrvStatus!!.baselineHighMs, 0.01)

        val loadApi = loadEngine.analyze(emptyList(), apiMetrics, null, null, null, today = today)
        assertEquals(MetricOrigin.GARMIN_API, loadApi.vo2MaxOrigin)
        assertEquals(53.4, loadApi.vo2Max, 0.01)

        val localMetrics = (5 downTo 0).map { baseDay(today.minusDays(it.toLong()), hrv = 58.0) }
        val pulseLocal = pulseEngine.compute(localMetrics, emptyList(), null, null, UserProfile(), false, today = today)!!
        assertEquals(MetricOrigin.CALCULATED, pulseLocal.hrvStatus!!.origin)
        val loadLocal = loadEngine.analyze(emptyList(), localMetrics, null, null, null, today = today)
        assertEquals(MetricOrigin.CALCULATED, loadLocal.vo2MaxOrigin)
    }

    @Test
    fun garminParsersExtractFitnessAgeMaxMetWeightAndHydration() {
        val faJson = """{"fitnessAgeService":{"data":{"calendarDate":"2026-12-26","chronologicalAge":33.0,"fitnessAge":26.5,"achievableFitnessAge":24.0}}}"""
        val fa = GarminDtoMapper.parseFitnessAgeJson(faJson, "2026-12-26")
        assertNotNull(fa)
        assertEquals(26.5, fa!!.fitnessAge!!, 0.01)
        assertEquals(24.0, fa.achievableFitnessAge!!, 0.01)

        val vo2Json = """[{"generic":{"calendarDate":"2026-12-26","vo2MaxPreciseValue":51.8}}]"""
        val vo2s = GarminDtoMapper.parseMaxMetJson(vo2Json)
        assertEquals(1, vo2s.size)
        assertEquals(51.8, vo2s.first().vo2Max!!, 0.01)

        val weightJson = """{"dailyWeightSummaries":[{"summaryDate":"2026-12-26","latestWeight":{"weight":78400.0,"bodyFat":15.2,"muscleMass":36200.0}}]}"""
        val weights = GarminDtoMapper.parseWeightRangeJson(weightJson)
        assertEquals(1, weights.size)
        assertEquals(78.4, weights.first().weightKg, 0.01)
        assertEquals(15.2, weights.first().bodyFatPct!!, 0.01)

        val hydroJson = """[{"calendarDate":"2026-12-26","valueInML":2150.0}]"""
        val hydros = GarminDtoMapper.parseHydrationDailyJson(hydroJson)
        assertEquals(1, hydros.size)
        assertEquals(2150, hydros.first().valueMl)

        val hrvJson = """{"hrvSummaries":[{"calendarDate":"2026-12-26","lastNightAvg":61,"status":"BALANCED","baseline":{"balancedLow":49,"balancedUpper":67}}]}"""
        val hrvs = GarminDtoMapper.parseHrvSummariesJson(hrvJson)
        val merged = GarminDtoMapper.mergeToDailyEntities(emptyList(), emptyList(), hrvs, listOf(fa), vo2s).first().toDomain()
        assertEquals(26.5, merged.garminFitnessAge!!, 0.01)
        assertEquals(51.8, merged.garminVo2Max!!, 0.01)
        assertEquals("BALANCED", merged.garminHrvStatus)
        assertEquals(49.0, merged.garminHrvBalancedLow!!, 0.01)
    }
}
