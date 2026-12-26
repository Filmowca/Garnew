package com.garnew.app.data.remote

import com.garnew.app.data.local.encodeBbEvents
import com.garnew.app.data.local.encodeGpsPoints
import com.garnew.app.data.local.encodeIntradayBb
import com.garnew.app.data.local.encodeIntradayHr
import com.garnew.app.data.local.entity.ActivityEntity
import com.garnew.app.data.local.entity.DailyMetricEntity
import com.garnew.app.domain.model.ApiBodyBatteryEvent
import com.garnew.app.domain.model.GpsPoint
import com.garnew.app.domain.model.IntradayBbPoint
import com.garnew.app.domain.model.IntradayHrPoint
import com.garnew.app.domain.text.CanonicalTags
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

/**
 * Isolated mapper from Garmin Connect Personal API responses & DTOs to Room entities.
 * Resiliently parses both the official nested `personal.connectapi.garmin.com` v2 JSON
 * structures (`data[]`, `dailySleepDto[]`, `hrvSummaries[]`, `activityType.typeKey`)
 * and flat DTO arrays with `ignoreUnknownKeys = true` & `isLenient = true`.
 */
object GarminDtoMapper {

    private val lenientJson = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    private val localDateTimeSpaceFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

    /**
     * Extracts the short-lived JWT access token from the `POST .../personal-api-key/token`
     * response body. Garmin returns a plaintext JWT string, but this also tolerates
     * JSON wrappers (`{"token":"..."}` / `{"access_token":"..."}`) or surrounding quotes.
     */
    fun extractJwtToken(rawBody: String): String {
        val trimmed = rawBody.trim()
        if (trimmed.isEmpty()) return ""
        if (trimmed.startsWith("{")) {
            val obj = runCatching { lenientJson.parseToJsonElement(trimmed) as? JsonObject }.getOrNull()
            if (obj != null) {
                val candidate = obj.str("access_token")
                    ?: obj.str("accessToken")
                    ?: obj.str("token")
                    ?: obj.str("jwt")
                if (!candidate.isNullOrBlank()) return candidate.trim()
            }
        }
        return trimmed.trim('"', '\'', ' ', '\r', '\n')
    }

    fun parseDailySummariesJson(rawJson: String): List<GarminDailySummaryDto> {
        val items = extractObjectArray(rawJson, listOf("data", "dailySummaries", "summaries", "items"))
        return items.mapNotNull { obj ->
            val date = obj.str("calendarDate") ?: obj.str("date") ?: return@mapNotNull null
            val movement = obj.obj("movement")
            val heartRate = obj.obj("heartRate")
            val stress = obj.obj("stress")
            val bb = obj.obj("bodyBattery")
            val intensity = obj.obj("intensityMinutes")
            val resp = obj.obj("respiration")
            val spo2Obj = obj.obj("spo2") ?: obj.obj("pulseOx")

            val steps = movement?.obj("steps")?.int("value")
                ?: movement?.int("steps")
                ?: obj.int("totalSteps")
                ?: obj.int("steps")
                ?: 0

            val rhr = heartRate?.int("restingValue")
                ?: heartRate?.int("restingHeartRate")
                ?: obj.int("restingHeartRate")
                ?: obj.int("restingHeartRateInBeatsPerMinute")

            val avgStress = stress?.int("avgLevel")
                ?: stress?.int("averageStressLevel")
                ?: obj.int("averageStressLevel")

            val bbMax = bb?.int("maxValue")
                ?: bb?.int("highestValue")
                ?: obj.int("bodyBatteryHighestValue")
            val bbMin = bb?.int("minValue")
                ?: bb?.int("lowestValue")
                ?: obj.int("bodyBatteryLowestValue")
            val bbCurrent = bb?.int("mostRecentValue")
                ?: bb?.int("latestValue")
                ?: obj.int("bodyBatteryMostRecentValue")
            val bbCharged = bb?.int("chargedValue")
                ?: obj.int("bodyBatteryChargedValue")
            val bbDrained = bb?.int("drainedValue")
                ?: obj.int("bodyBatteryDrainedValue")
            // Morning / peak reference is maxValue (never chargedValue, which is a delta "+X")
            val bbMorning = bb?.int("atWakeTimeValue")
                ?: bbMax
                ?: bbCurrent

            val modSec = (intensity?.int("moderate") ?: obj.int("moderateIntensityMinutes"))?.times(60)
                ?: obj.int("moderateIntensityDurationInSeconds")
                ?: 0
            val vigSec = (intensity?.int("vigorous") ?: obj.int("vigorousIntensityMinutes"))?.times(60)
                ?: obj.int("vigorousIntensityDurationInSeconds")
                ?: 0

            val avgSpo2 = spo2Obj?.dbl("avgValue")
                ?: spo2Obj?.dbl("average")
                ?: obj.dbl("averageSpo2")
                ?: obj.dbl("averageSpO2Value")

            val avgResp = resp?.dbl("avgValue")
                ?: resp?.dbl("average")
                ?: obj.dbl("averageRespirationValue")
                ?: obj.dbl("averageRespiration")
                ?: obj.dbl("avgWakingRespirationValue")

            GarminDailySummaryDto(
                calendarDate = date.take(10),
                steps = steps,
                restingHeartRate = rhr,
                averageStressLevel = avgStress,
                moderateIntensitySeconds = modSec,
                vigorousIntensitySeconds = vigSec,
                bodyBatteryMax = bbMax,
                bodyBatteryMin = bbMin,
                bodyBatteryCurrent = bbCurrent,
                bodyBatteryCharged = bbCharged,
                bodyBatteryDrained = bbDrained,
                bodyBatteryMorning = bbMorning,
                averageSpo2 = avgSpo2,
                averageRespiration = avgResp
            )
        }
    }

    fun parseSleepSummariesJson(rawJson: String): List<GarminSleepSummaryDto> {
        val items = extractObjectArray(rawJson, listOf("dailySleepDto", "dailySleepSummaries", "sleepSummaries", "data", "items"))
        return items.mapNotNull { rawObj ->
            val obj = rawObj.obj("dailySleepDTO") ?: rawObj.obj("dailySleepDto") ?: rawObj
            val date = obj.str("calendarDate") ?: obj.str("date") ?: return@mapNotNull null

            val totalSec = obj.int("sleepTimeSeconds")
                ?: obj.int("durationInSeconds")
                ?: 0
            val deepSec = obj.int("deepSleepSeconds")
                ?: obj.int("deepSleepDurationInSeconds")
                ?: 0
            val remSec = obj.int("remSleepSeconds")
                ?: obj.int("remSleepInSeconds")
                ?: 0
            val lightSec = obj.int("lightSleepSeconds")
                ?: obj.int("lightSleepDurationInSeconds")
                ?: 0
            val awakeSec = obj.int("awakeSleepSeconds")
                ?: obj.int("awakeDurationInSeconds")
                ?: 0

            val startSec = obj.lng("sleepStartTimestampGMT")?.div(1000L)
                ?: obj.lng("startTimeInSeconds")
            val startLocalMs = obj.lng("sleepStartTimestampLocal")
            val startGmtMs = obj.lng("sleepStartTimestampGMT")
            val offsetSec = if (startLocalMs != null && startGmtMs != null) {
                ((startLocalMs - startGmtMs) / 1000L).toInt()
            } else {
                obj.int("startTimeOffsetInSeconds") ?: 0
            }

            val avgStress = obj.dbl("avgSleepStress")
            val avgResp = obj.obj("respirationEstimation")?.dbl("average")
                ?: obj.dbl("averageRespirationValue")
                ?: obj.dbl("averageRespiration")
            val avgSpo2 = obj.obj("spo2Estimation")?.dbl("average")
                ?: obj.dbl("averageSpO2Value")
                ?: obj.dbl("averageSpo2")
            val sleepScoreOverall = obj.obj("sleepScores")?.obj("overall")?.int("value")
                ?: obj.int("overallSleepScore")

            GarminSleepSummaryDto(
                calendarDate = date.take(10),
                durationInSeconds = totalSec,
                deepSleepSeconds = deepSec,
                remSleepSeconds = remSec,
                lightSleepSeconds = lightSec,
                awakeSeconds = awakeSec,
                startTimeEpochSec = startSec,
                startTimeOffsetSec = offsetSec,
                avgSleepStress = avgStress,
                avgRespiration = avgResp,
                avgSpo2 = avgSpo2,
                sleepScoreOverall = sleepScoreOverall
            )
        }
    }

    fun parseHrvSummariesJson(rawJson: String): List<GarminHrvSummaryDto> {
        val items = extractObjectArray(rawJson, listOf("hrvSummaries", "data", "summaries", "items"))
        return items.mapNotNull { obj ->
            val date = obj.str("calendarDate") ?: obj.str("date") ?: return@mapNotNull null
            val baselineObj = obj.obj("baseline")
            GarminHrvSummaryDto(
                calendarDate = date.take(10),
                lastNightAvg = obj.dbl("lastNightAvg") ?: obj.dbl("lastNightAverage"),
                weeklyAvg = obj.dbl("weeklyAvg") ?: obj.dbl("weeklyAverage"),
                status = obj.str("status"),
                balancedLow = baselineObj?.dbl("balancedLow") ?: baselineObj?.dbl("lowBalanced"),
                balancedUpper = baselineObj?.dbl("balancedUpper") ?: baselineObj?.dbl("upperBalanced")
            )
        }
    }

    /**
     * Parses Garmin official Fitness Age (`GET /fitnessage-service/fitnessage/v2/{date}`).
     * Supports flat root, `data`, and `fitnessAgeService.data` JSON wrappers.
     */
    fun parseFitnessAgeJson(rawJson: String, fallbackDateIso: String): GarminFitnessAgeDto? {
        if (rawJson.isBlank()) return null
        val root = runCatching { lenientJson.parseToJsonElement(rawJson) as? JsonObject }.getOrNull() ?: return null
        val obj = root.obj("fitnessAgeService")?.obj("data")
            ?: root.obj("data")
            ?: root
        val fAge = obj.dbl("fitnessAge") ?: return null
        if (fAge !in 14.0..110.0) return null
        val date = (obj.str("calendarDate") ?: obj.str("lastUpdated") ?: fallbackDateIso).take(10)
        return GarminFitnessAgeDto(
            calendarDate = date,
            fitnessAge = fAge,
            chronologicalAge = obj.dbl("chronologicalAge")?.takeIf { it in 14.0..110.0 },
            achievableFitnessAge = (obj.dbl("achievableFitnessAge") ?: obj.dbl("potentialFitnessAge"))
                ?.takeIf { it in 14.0..110.0 }
        )
    }

    /** Parses Garmin Max MET / VO2 Max (`GET /metrics-service/metrics/maxmet/daily/{start}/{end}`). */
    fun parseMaxMetJson(rawJson: String): List<GarminVo2MaxDto> {
        val items = extractObjectArray(rawJson, listOf("data", "items", "maxMetMetrics"))
        return items.mapNotNull { obj ->
            val generic = obj.obj("generic") ?: obj.obj("cycling") ?: obj
            val date = (generic.str("calendarDate") ?: obj.str("calendarDate") ?: obj.str("date"))
                ?.take(10) ?: return@mapNotNull null
            val vo2 = generic.dbl("vo2MaxPreciseValue")
                ?: generic.dbl("vo2MaxValue")
                ?: obj.dbl("vo2MaxPreciseValue")
                ?: obj.dbl("vo2MaxValue")
                ?: obj.dbl("maxMetValue")
                ?: return@mapNotNull null
            if (vo2 !in 15.0..95.0) return@mapNotNull null
            GarminVo2MaxDto(calendarDate = date, vo2Max = vo2)
        }
    }

    /** Parses Garmin Weight Range (`GET /weight-service/weight/range/{start}/{end}`), converting grams -> kg. */
    fun parseWeightRangeJson(rawJson: String): List<GarminWeightDto> {
        val items = extractObjectArray(rawJson, listOf("dailyWeightSummaries", "dateWeightList", "data", "items"))
        return items.mapNotNull { raw ->
            val obj = raw.obj("latestWeight") ?: raw
            val date = (obj.str("calendarDate") ?: raw.str("summaryDate") ?: raw.str("calendarDate"))
                ?.take(10) ?: return@mapNotNull null
            val rawWeight = obj.dbl("weight") ?: return@mapNotNull null
            val weightKg = if (rawWeight > 500.0) rawWeight / 1000.0 else rawWeight
            if (weightKg !in 25.0..300.0) return@mapNotNull null
            val fat = (obj.dbl("bodyFat") ?: obj.dbl("bodyFatPercentage"))?.takeIf { it in 2.0..70.0 }
            val rawMuscle = obj.dbl("muscleMass")
            val muscleKg = rawMuscle?.let { if (it > 500.0) it / 1000.0 else it }?.takeIf { it in 10.0..150.0 }
            GarminWeightDto(calendarDate = date, weightKg = weightKg, bodyFatPct = fat, muscleMassKg = muscleKg)
        }
    }

    /** Parses Garmin Daily Hydration (`GET /usersummary-service/stats/hydration/daily/{start}/{end}`). */
    fun parseHydrationDailyJson(rawJson: String): List<GarminHydrationDto> {
        val items = extractObjectArray(rawJson, listOf("data", "hydrationSummaries", "items"))
        return items.mapNotNull { obj ->
            val date = (obj.str("calendarDate") ?: obj.str("date"))?.take(10) ?: return@mapNotNull null
            val ml = (obj.dbl("valueInML") ?: obj.dbl("value") ?: obj.dbl("intakeInML"))?.roundToInt()
                ?: return@mapNotNull null
            if (ml <= 0) return@mapNotNull null
            GarminHydrationDto(calendarDate = date, valueMl = ml.coerceIn(50, 15000))
        }
    }

    /** Parses Garmin HR Zones (`GET /biometric-service/heartRateZones/v2`). */
    fun parseHeartRateZonesV2Json(rawJson: String): GarminHrZonesDto? {
        val items = extractObjectArray(rawJson, listOf("heartRateZones", "data", "items"))
        val chosen = items.firstOrNull { (it.str("sport") ?: "").equals("DEFAULT", ignoreCase = true) }
            ?: items.firstOrNull()
            ?: runCatching { lenientJson.parseToJsonElement(rawJson) as? JsonObject }.getOrNull()
            ?: return null

        val maxHr = (chosen.int("maxHeartRateUsed") ?: chosen.int("maxHeartRate"))?.takeIf { it in 120..230 }
        val rhr = (chosen.int("restingHeartRateUsed") ?: chosen.int("restingHeartRate"))?.takeIf { it in 30..110 }
        val lthr = (chosen.int("lactateThresholdHeartRateUsed") ?: chosen.int("lactateThresholdHeartRate"))
            ?.takeIf { it in 100..215 }

        val z1Floor = chosen.int("zone1Floor")
        val z2Floor = chosen.int("zone2Floor")
        val z3Floor = chosen.int("zone3Floor")
        val z4Floor = chosen.int("zone4Floor")
        val z5Floor = chosen.int("zone5Floor")
        val bounds = if (z2Floor != null && z3Floor != null && z4Floor != null && z5Floor != null) {
            listOf((z2Floor - 1).coerceAtLeast(z1Floor ?: 70), z3Floor - 1, z4Floor - 1, z5Floor - 1)
                .filter { it in 70..220 }
        } else emptyList()

        if (maxHr == null && lthr == null && bounds.size != 4) return null
        return GarminHrZonesDto(maxHr = maxHr, restingHr = rhr, lthr = lthr, upperBounds = if (bounds.size == 4) bounds else emptyList())
    }

    /** Parses Garmin Steps Daily Stats (`GET /usersummary-service/stats/steps/daily/{start}/{end}`). */
    fun parseStepsDailyJson(rawJson: String): List<GarminStepGoalDto> {
        val items = extractObjectArray(rawJson, listOf("data", "items", "stepsSummaries"))
        return items.mapNotNull { obj ->
            val date = (obj.str("calendarDate") ?: obj.str("date"))?.take(10) ?: return@mapNotNull null
            val total = (obj.int("totalSteps") ?: obj.int("steps") ?: 0).coerceAtLeast(0)
            val goal = (obj.int("stepGoal") ?: obj.int("dailyStepGoal"))?.takeIf { it in 500..100000 }
            GarminStepGoalDto(calendarDate = date, totalSteps = total, stepGoal = goal)
        }
    }

    /** Parses Garmin Stress Daily Stats (`GET /usersummary-service/stats/stress/daily/{start}/{end}`). */
    fun parseStressDailyJson(rawJson: String): List<GarminStressStatDto> {
        val items = extractObjectArray(rawJson, listOf("data", "items", "stressSummaries"))
        return items.mapNotNull { obj ->
            val date = (obj.str("calendarDate") ?: obj.str("date"))?.take(10) ?: return@mapNotNull null
            val avg = (obj.int("overallStressLevel") ?: obj.int("averageStressLevel") ?: obj.obj("values")?.int("overallStressLevel"))
                ?.takeIf { it in 1..100 }
            if (avg == null) return@mapNotNull null
            GarminStressStatDto(calendarDate = date, overallStressLevel = avg)
        }
    }

    /** Parses Garmin SpO2 & Altitude Acclimation (`GET /wellness-service/wellness/daily/spo2acclimation/{date}`). */
    fun parseSpo2AcclimationJson(rawJson: String, fallbackDateIso: String): GarminSpo2AcclimationDto? {
        if (rawJson.isBlank()) return null
        val root = runCatching { lenientJson.parseToJsonElement(rawJson) as? JsonObject }.getOrNull() ?: return null
        val obj = root.obj("data") ?: root
        val date = (obj.str("calendarDate") ?: fallbackDateIso).take(10)
        val avg = (obj.dbl("averageSpO2") ?: obj.dbl("avgSleepSpO2") ?: obj.dbl("averageSpo2"))?.takeIf { it in 70.0..100.0 }
        val low = (obj.dbl("lowestSpO2") ?: obj.dbl("lowestSpo2"))?.takeIf { it in 60.0..100.0 }
        val altAcc = (obj.int("altitudeAcclimation") ?: obj.int("altitudeAcclimationPercentage"))?.takeIf { it in 0..100 }
        if (avg == null && low == null && altAcc == null) return null
        return GarminSpo2AcclimationDto(calendarDate = date, avgSpo2 = avg, lowestSpo2 = low, altitudeAcclimationPct = altAcc)
    }

    /** Parses Garmin Effective Weight Goal (`GET /goal-service/goal/user/effective/weightgoal/{start}/{end}`). */
    fun parseWeightGoalJson(rawJson: String): GarminWeightGoalDto? {
        val items = extractObjectArray(rawJson, listOf("data", "goals", "items"))
        val obj = items.lastOrNull()
            ?: runCatching { lenientJson.parseToJsonElement(rawJson) as? JsonObject }.getOrNull()
            ?: return null
        val raw = obj.dbl("targetValueOne") ?: obj.dbl("targetWeight") ?: obj.dbl("weightGoal") ?: return null
        val kg = if (raw > 500.0) raw / 1000.0 else raw
        return if (kg in 25.0..280.0) GarminWeightGoalDto(targetWeightKg = (kg * 10.0).roundToInt() / 10.0) else null
    }

    /** Parses Garmin Intraday Daily Heart Rate (`GET /wellness-service/wellness/dailyHeartRate?date=...`). */
    fun parseDailyHeartRateJson(rawJson: String, fallbackDateIso: String): GarminDailyHeartRateDto? {
        if (rawJson.isBlank()) return null
        val root = runCatching { lenientJson.parseToJsonElement(rawJson) as? JsonObject }.getOrNull() ?: return null
        val obj = root.obj("data") ?: root
        val date = (obj.str("calendarDate") ?: fallbackDateIso).take(10)
        val minHr = obj.int("minHeartRate")?.takeIf { it in 25..220 }
        val maxHr = obj.int("maxHeartRate")?.takeIf { it in 35..240 }
        val rhr = obj.int("restingHeartRate")?.takeIf { it in 25..180 }

        val rawArr = obj["heartRateValues"] as? JsonArray ?: obj["heartRateValueDescriptors"] as? JsonArray
        val samples = mutableListOf<GarminDailyHrSample>()
        if (rawArr != null) {
            for (el in rawArr) {
                val pair = el as? JsonArray ?: continue
                if (pair.size < 2) continue
                val tsMs = (pair[0] as? JsonPrimitive)?.longOrNull ?: continue
                val bpm = (pair[1] as? JsonPrimitive)?.intOrNull ?: continue
                if (bpm !in 30..235) continue
                val localTime = Instant.ofEpochMilli(tsMs).atZone(ZoneId.systemDefault()).toLocalTime()
                samples += GarminDailyHrSample(minuteOfDay = localTime.hour * 60 + localTime.minute, bpm = bpm)
            }
        }
        val downsampled = if (samples.size > 96) {
            val step = samples.size.toDouble() / 96.0
            (0 until 96).map { i -> samples[(i * step).toInt().coerceAtMost(samples.lastIndex)] }
        } else samples

        if (minHr == null && maxHr == null && rhr == null && downsampled.isEmpty()) return null
        return GarminDailyHeartRateDto(
            calendarDate = date,
            minHr = minHr,
            maxHr = maxHr,
            restingHr = rhr,
            samples = downsampled
        )
    }

    /** Parses Garmin Body Battery Daily Reports (`GET /wellness-service/wellness/bodyBattery/reports/daily`). */
    fun parseBodyBatteryReportsJson(rawJson: String): List<GarminBodyBatteryReportDto> {
        val items = extractObjectArray(rawJson, listOf("data", "bodyBatteryReports", "items"))
        return items.mapNotNull { obj ->
            val date = (obj.str("date") ?: obj.str("calendarDate"))?.take(10) ?: return@mapNotNull null
            val charged = obj.int("charged")
            val drained = obj.int("drained")
            val points = mutableListOf<GarminBodyBatteryPointDto>()
            val valuesArr = obj["bodyBatteryValuesArray"] as? JsonArray
            if (valuesArr != null) {
                for (el in valuesArr) {
                    val row = el as? JsonArray ?: continue
                    if (row.size < 2) continue
                    val tsMs = (row[0] as? JsonPrimitive)?.longOrNull ?: continue
                    val lvl = (row[1] as? JsonPrimitive)?.intOrNull ?: continue
                    if (lvl !in 1..100) continue
                    val lt = Instant.ofEpochMilli(tsMs).atZone(ZoneId.systemDefault()).toLocalTime()
                    points += GarminBodyBatteryPointDto(minuteOfDay = lt.hour * 60 + lt.minute, level = lvl)
                }
            }
            val downsampledPts = if (points.size > 72) {
                val step = points.size.toDouble() / 72.0
                (0 until 72).map { i -> points[(i * step).toInt().coerceAtMost(points.lastIndex)] }
            } else points

            val events = mutableListOf<GarminBodyBatteryEventDto>()
            val eventsArr = obj["bodyBatteryActivityEvent"] as? JsonArray
                ?: obj["bodyBatteryDynamicFeedbackEvent"] as? JsonArray
                ?: obj["events"] as? JsonArray
            if (eventsArr != null) {
                for (el in eventsArr) {
                    val ev = el as? JsonObject ?: continue
                    val type = (ev.str("eventType") ?: ev.str("feedbackShortType") ?: "EVENT").uppercase()
                    val delta = ev.int("bodyBatteryImpact") ?: ev.int("impact") ?: continue
                    val durMin = ((ev.int("durationInMilliseconds") ?: 0) / 60000).coerceAtLeast(0)
                    if (delta != 0) {
                        events += GarminBodyBatteryEventDto(eventType = type, impactDelta = delta, durationMin = durMin)
                    }
                }
            }
            GarminBodyBatteryReportDto(
                calendarDate = date,
                charged = charged,
                drained = drained,
                points = downsampledPts,
                events = events
            )
        }
    }

    /** Parses Garmin Nutrition Food Logs (`GET /nutrition-service/food/logs/{date}`). */
    fun parseNutritionLogsJson(rawJson: String, fallbackDateIso: String): GarminNutritionDto? {
        if (rawJson.isBlank()) return null
        val root = runCatching { lenientJson.parseToJsonElement(rawJson) }.getOrNull() ?: return null
        var kcal = 0.0
        var protein = 0.0
        var carbs = 0.0
        var fat = 0.0

        val entries: List<JsonObject> = when (root) {
            is JsonArray -> root.mapNotNull { it as? JsonObject }
            is JsonObject -> {
                val arr = (root["foodLogs"] ?: root["entries"] ?: root["meals"] ?: root["data"]) as? JsonArray
                if (arr != null) arr.mapNotNull { it as? JsonObject } else listOf(root)
            }
            else -> emptyList()
        }
        for (obj in entries) {
            val nutr = obj.obj("nutrition") ?: obj.obj("totals") ?: obj
            kcal += nutr.dbl("calories") ?: nutr.dbl("totalCalories") ?: 0.0
            protein += nutr.dbl("protein") ?: nutr.dbl("proteinGrams") ?: 0.0
            carbs += nutr.dbl("carbohydrates") ?: nutr.dbl("carbs") ?: nutr.dbl("carbsGrams") ?: 0.0
            fat += nutr.dbl("fat") ?: nutr.dbl("totalFat") ?: nutr.dbl("fatGrams") ?: 0.0
        }
        if (kcal <= 0.0 && protein <= 0.0 && carbs <= 0.0 && fat <= 0.0) return null
        return GarminNutritionDto(
            calendarDate = fallbackDateIso.take(10),
            calories = kcal.roundToInt().coerceAtLeast(0),
            proteinGrams = (protein * 10.0).roundToInt() / 10.0,
            carbsGrams = (carbs * 10.0).roundToInt() / 10.0,
            fatGrams = (fat * 10.0).roundToInt() / 10.0
        )
    }

    /** Parses Garmin Menstrual Cycle Summary (`GET /periodichealth-service/menstrualcycle/summary/{date}`). */
    fun parseMenstrualCycleSummaryJson(rawJson: String): GarminCycleSummaryDto? {
        if (rawJson.isBlank()) return null
        val root = runCatching { lenientJson.parseToJsonElement(rawJson) as? JsonObject }.getOrNull() ?: return null
        val obj = root.obj("data") ?: root
        val starts = mutableListOf<String>()
        (obj.str("startDate") ?: obj.str("periodStartDate"))?.take(10)?.let { starts += it }
        (obj["cycleSummaries"] as? JsonArray)?.forEach { el ->
            (el as? JsonObject)?.str("startDate")?.take(10)?.let { starts += it }
        }
        val typical = (obj.int("averageCycleLength") ?: obj.int("lengthInDays"))?.takeIf { it in 21..42 }
        if (starts.isEmpty() && typical == null) return null
        return GarminCycleSummaryDto(periodStartDates = starts.distinct(), typicalCycleLengthDays = typical)
    }

    fun parseActivitiesJson(rawJson: String): List<GarminActivityDto> {
        val items = extractObjectArray(rawJson, listOf("activities", "data", "items"))
        return items.mapNotNull { obj ->
            val id = obj.str("activityId")
                ?: obj.lng("activityId")?.toString()
                ?: ""
            val name = obj.str("activityName") ?: "Activity"
            val typeStr = obj.obj("activityType")?.str("typeKey")
                ?: obj.str("activityType")
                ?: "OTHER"

            val startEpochSec = obj.lng("startTimeInSeconds")
                ?: obj.lng("beginTimestamp")?.div(1000L)
                ?: parseLocalDateTimeEpochSec(obj.str("startTimeLocal") ?: obj.str("startTimeGMT"))
                ?: 0L

            val durationSec = obj.dbl("duration")?.roundToInt()
                ?: obj.int("durationInSeconds")
                ?: 0
            val distanceM = obj.dbl("distance")
                ?: obj.dbl("distanceInMeters")
                ?: 0.0
            val avgHr = obj.dbl("averageHR")?.roundToInt()
                ?: obj.int("averageHeartRateInBeatsPerMinute")
                ?: 0
            val maxHr = obj.dbl("maxHR")?.roundToInt()
                ?: obj.int("maxHeartRateInBeatsPerMinute")
                ?: 0
            val elevGain = obj.dbl("elevationGain")
                ?: obj.dbl("totalElevationGainInMeters")
                ?: 0.0
            val avgCadence = obj.dbl("averageRunningCadenceInStepsPerMinute")?.roundToInt()
                ?: obj.dbl("averageBikingCadenceInRevPerMinute")?.roundToInt()
                ?: obj.int("avgCadence")
                ?: 0
            val avgPower = obj.dbl("avgPower")?.roundToInt()
                ?: obj.dbl("normPower")?.roundToInt()
                ?: obj.int("averagePowerInWatts")
                ?: 0
            val aeroTe = obj.dbl("aerobicTrainingEffect") ?: 0.0
            val anaeroTe = obj.dbl("anaerobicTrainingEffect") ?: 0.0
            val vo2 = obj.dbl("vO2MaxValue") ?: obj.dbl("vo2Max")
            val calories = obj.dbl("calories")?.roundToInt()
                ?: obj.int("activeKilocalories")
                ?: 0
            val trainingLoad = obj.dbl("activityTrainingLoad")
                ?: obj.dbl("trainingLoad")
                ?: 0.0

            if (id.isBlank() && durationSec <= 0) return@mapNotNull null

            GarminActivityDto(
                activityId = id,
                activityName = name,
                activityType = typeStr,
                startTimeEpochSec = startEpochSec,
                durationInSeconds = durationSec,
                distanceInMeters = distanceM,
                averageHeartRate = avgHr,
                maxHeartRate = maxHr,
                elevationGainMeters = elevGain,
                avgCadence = avgCadence,
                avgPowerWatts = avgPower,
                aerobicEffect = aeroTe,
                anaerobicEffect = anaeroTe,
                vo2MaxEstimate = vo2,
                calories = calories,
                trainingLoad = trainingLoad
            )
        }
    }

    fun mergeToDailyEntities(
        dailies: List<GarminDailySummaryDto>,
        sleeps: List<GarminSleepSummaryDto>,
        hrvs: List<GarminHrvSummaryDto>,
        fitnessAges: List<GarminFitnessAgeDto> = emptyList(),
        vo2MaxList: List<GarminVo2MaxDto> = emptyList(),
        stepGoals: List<GarminStepGoalDto> = emptyList(),
        stressStats: List<GarminStressStatDto> = emptyList(),
        spo2Acclimations: List<GarminSpo2AcclimationDto> = emptyList(),
        dailyHeartRates: List<GarminDailyHeartRateDto> = emptyList(),
        bodyBatteryReports: List<GarminBodyBatteryReportDto> = emptyList(),
        nutritionLogs: List<GarminNutritionDto> = emptyList()
    ): List<DailyMetricEntity> {
        val dailyByDate = dailies.filter { it.calendarDate.isNotBlank() }.associateBy { it.calendarDate }
        val sleepByDate = sleeps.filter { it.calendarDate.isNotBlank() }.associateBy { it.calendarDate }
        val hrvByDate = hrvs.filter { it.calendarDate.isNotBlank() }.associateBy { it.calendarDate }
        val fitAgeByDate = fitnessAges.filter { it.calendarDate.isNotBlank() }.associateBy { it.calendarDate }
        val vo2ByDate = vo2MaxList.filter { it.calendarDate.isNotBlank() }.associateBy { it.calendarDate }
        val stepGoalByDate = stepGoals.filter { it.calendarDate.isNotBlank() }.associateBy { it.calendarDate }
        val stressStatByDate = stressStats.filter { it.calendarDate.isNotBlank() }.associateBy { it.calendarDate }
        val spo2ByDate = spo2Acclimations.filter { it.calendarDate.isNotBlank() }.associateBy { it.calendarDate }
        val hrCurveByDate = dailyHeartRates.filter { it.calendarDate.isNotBlank() }.associateBy { it.calendarDate }
        val bbReportByDate = bodyBatteryReports.filter { it.calendarDate.isNotBlank() }.associateBy { it.calendarDate }
        val nutritionByDate = nutritionLogs.filter { it.calendarDate.isNotBlank() }.associateBy { it.calendarDate }

        val allDates = (dailyByDate.keys + sleepByDate.keys + hrvByDate.keys + stepGoalByDate.keys).sorted()

        return allDates.mapNotNull { dateIso ->
            if (runCatching { LocalDate.parse(dateIso) }.isFailure) return@mapNotNull null

            val daily = dailyByDate[dateIso]
            val sleep = sleepByDate[dateIso]
            val hrv = hrvByDate[dateIso]
            val fitAge = fitAgeByDate[dateIso]
            val vo2 = vo2ByDate[dateIso]
            val stepStat = stepGoalByDate[dateIso]
            val stressStat = stressStatByDate[dateIso]
            val spo2Acc = spo2ByDate[dateIso]
            val hrCurve = hrCurveByDate[dateIso]
            val bbReport = bbReportByDate[dateIso]
            val nutr = nutritionByDate[dateIso]

            val sleepDurationMin = ((sleep?.durationInSeconds ?: 0) / 60).coerceAtLeast(0)
            val deepMin = ((sleep?.deepSleepSeconds ?: 0) / 60).coerceAtLeast(0)
            val remMin = ((sleep?.remSleepSeconds ?: 0) / 60).coerceAtLeast(0)
            val lightMin = ((sleep?.lightSleepSeconds ?: 0) / 60).coerceAtLeast(0)
            val awakeMin = ((sleep?.awakeSeconds ?: 0) / 60).coerceAtLeast(0)

            val (bedtimeOffsetMin, wakeTimeMin) = computeBedAndWakeMinutes(sleep)

            // STRICT ZERO-FABRICATION: Never invent fake defaults (e.g. 58 bpm / 55 ms / 7h / BB 75).
            // Missing values stay 0 / null so engines skip them and UI hides missing cards.
            val bbPoints = bbReport?.points.orEmpty().map { IntradayBbPoint(it.minuteOfDay, it.level) }
            val bbApiEvents = bbReport?.events.orEmpty().map { ApiBodyBatteryEvent(it.eventType, it.impactDelta, it.durationMin) }
            val bbMax = (daily?.bodyBatteryMax ?: bbPoints.maxOfOrNull { it.level } ?: 0).coerceIn(0, 100)
            val bbMin = (daily?.bodyBatteryMin ?: bbPoints.minOfOrNull { it.level } ?: 0).coerceIn(0, 100)
            val bbCurrent = (daily?.bodyBatteryCurrent ?: bbPoints.lastOrNull()?.level)?.takeIf { it > 0 }?.coerceIn(1, 100)
            val bbCharged = (daily?.bodyBatteryCharged ?: bbReport?.charged)?.takeIf { it >= 0 }?.coerceIn(0, 100)
            val bbDrained = (daily?.bodyBatteryDrained ?: bbReport?.drained)?.takeIf { it >= 0 }?.coerceIn(0, 100)
            val bbMorning = (daily?.bodyBatteryMorning ?: bbMax.takeIf { it > 0 } ?: bbCurrent ?: 0).coerceIn(0, 100)

            val hrSamples = hrCurve?.samples.orEmpty().map { IntradayHrPoint(it.minuteOfDay, it.bpm) }
            val resolvedRhr = (daily?.restingHeartRate ?: hrCurve?.restingHr)?.takeIf { it in 25..180 } ?: 0
            val resolvedSteps = maxOf((daily?.steps ?: 0), (stepStat?.totalSteps ?: 0)).coerceAtLeast(0)
            val resolvedStress = (daily?.averageStressLevel ?: stressStat?.overallStressLevel)?.takeIf { it in 1..100 } ?: 0
            val resolvedSpo2 = (spo2Acc?.avgSpo2 ?: sleep?.avgSpo2 ?: daily?.averageSpo2)?.takeIf { it in 70.0..100.0 } ?: 0.0

            DailyMetricEntity(
                dateIso = dateIso,
                steps = resolvedSteps,
                rhr = resolvedRhr,
                hrv = (hrv?.lastNightAvg ?: hrv?.weeklyAvg)?.takeIf { it in 5.0..250.0 } ?: 0.0,
                sleepDurationMin = sleepDurationMin,
                deepSleepMin = deepMin,
                remSleepMin = remMin,
                lightSleepMin = if (lightMin > 0) lightMin else (sleepDurationMin - deepMin - remMin).coerceAtLeast(0),
                awakeMin = awakeMin,
                bedtimeOffsetMin = bedtimeOffsetMin,
                wakeTimeMin = wakeTimeMin,
                bodyBatteryMorning = bbMorning,
                bodyBatteryMin = bbMin,
                bodyBatteryMax = bbMax,
                avgStress = resolvedStress,
                nightStress = (sleep?.avgSleepStress?.roundToInt()?.takeIf { it in 1..100 } ?: 0),
                respirationRate = (sleep?.avgRespiration ?: daily?.averageRespiration)?.takeIf { it in 4.0..45.0 } ?: 0.0,
                spo2 = resolvedSpo2,
                intensityMinutesModerate = ((daily?.moderateIntensitySeconds ?: 0) / 60).coerceAtLeast(0),
                intensityMinutesVigorous = ((daily?.vigorousIntensitySeconds ?: 0) / 60).coerceAtLeast(0),
                bodyBatteryCurrent = bbCurrent,
                bodyBatteryCharged = bbCharged,
                bodyBatteryDrained = bbDrained,
                garminSleepScore = sleep?.sleepScoreOverall?.takeIf { it in 1..100 },
                garminFitnessAge = fitAge?.fitnessAge,
                garminChronologicalAge = fitAge?.chronologicalAge,
                garminAchievableFitnessAge = fitAge?.achievableFitnessAge,
                garminVo2Max = vo2?.vo2Max,
                garminHrvStatus = hrv?.status?.uppercase()?.takeIf { it in setOf("BALANCED", "UNBALANCED", "LOW", "POOR") },
                garminHrvBalancedLow = hrv?.balancedLow?.takeIf { it > 0.0 },
                garminHrvBalancedHigh = hrv?.balancedUpper?.takeIf { it > 0.0 },
                garminStepGoal = stepStat?.stepGoal,
                spo2Lowest = spo2Acc?.lowestSpo2,
                altitudeAcclimationPct = spo2Acc?.altitudeAcclimationPct,
                dailyMinHr = hrCurve?.minHr,
                dailyMaxHr = hrCurve?.maxHr,
                intradayHrJson = encodeIntradayHr(hrSamples),
                intradayBodyBatteryJson = encodeIntradayBb(bbPoints),
                bodyBatteryEventsJson = encodeBbEvents(bbApiEvents),
                nutritionCalories = nutr?.calories?.takeIf { it > 0 },
                nutritionProteinG = nutr?.proteinGrams?.takeIf { it > 0.0 },
                nutritionCarbsG = nutr?.carbsGrams?.takeIf { it > 0.0 },
                nutritionFatG = nutr?.fatGrams?.takeIf { it > 0.0 }
            )
        }
    }

    fun mapActivity(
        dto: GarminActivityDto,
        gpsPoints: List<GpsPoint> = emptyList(),
        fitEnrichment: ActivityEntity? = null
    ): ActivityEntity {
        val date = if (dto.startTimeEpochSec > 0L) {
            Instant.ofEpochSecond(dto.startTimeEpochSec)
                .atZone(ZoneId.systemDefault())
                .toLocalDate()
        } else {
            LocalDate.now()
        }

        val canonicalType = when (dto.activityType.uppercase()) {
            "RUNNING", "TRAIL_RUNNING", "TREADMILL_RUNNING", "TRACK_RUNNING" -> CanonicalTags.ACT_TYPE_RUNNING
            "WALKING", "HIKING", "CASUAL_WALKING" -> CanonicalTags.ACT_TYPE_WALKING
            "CYCLING", "INDOOR_CYCLING", "MOUNTAIN_BIKING", "GRAVEL_CYCLING", "ROAD_BIKING" -> CanonicalTags.ACT_TYPE_CYCLING
            "STRENGTH_TRAINING", "FITNESS_EQUIPMENT" -> CanonicalTags.ACT_TYPE_STRENGTH
            "SWIMMING", "LAP_SWIMMING", "OPEN_WATER_SWIMMING" -> CanonicalTags.ACT_TYPE_SWIMMING
            "YOGA", "PILATES", "BREATHWORK" -> CanonicalTags.ACT_TYPE_YOGA
            else -> dto.activityType.replace('_', ' ').lowercase()
                .replaceFirstChar { it.uppercase() }
        }

        val resolvedGpsJson = fitEnrichment?.gpsPointsJson?.takeIf { it.isNotBlank() }
            ?: if (gpsPoints.size >= 4) encodeGpsPoints(gpsPoints) else ""
        val resolvedSplitsJson = fitEnrichment?.splitsJson.orEmpty()
        val resolvedSeriesJson = fitEnrichment?.seriesJson.orEmpty()
        val resolvedCadence = dto.avgCadence.takeIf { it > 0 } ?: fitEnrichment?.avgCadence ?: 0
        val resolvedPower = dto.avgPowerWatts.takeIf { it > 0 } ?: fitEnrichment?.avgPowerWatts ?: 0

        return ActivityEntity(
            id = dto.activityId.ifBlank { "${date}_${dto.startTimeEpochSec}" },
            dateIso = date.toString(),
            name = dto.activityName.ifBlank { canonicalType },
            type = canonicalType,
            durationMin = (dto.durationInSeconds / 60).coerceAtLeast(1),
            distanceMeters = dto.distanceInMeters.coerceAtLeast(0.0),
            avgHr = dto.averageHeartRate.coerceIn(0, 230),
            maxHr = dto.maxHeartRate.coerceIn(0, 240),
            elevationGainMeters = dto.elevationGainMeters.coerceAtLeast(0.0),
            avgCadence = resolvedCadence,
            avgPowerWatts = resolvedPower,
            aerobicEffect = dto.aerobicEffect.coerceIn(0.0, 5.0),
            anaerobicEffect = dto.anaerobicEffect.coerceIn(0.0, 5.0),
            vo2MaxEstimate = dto.vo2MaxEstimate?.takeIf { it in 15.0..95.0 },
            calories = dto.calories.coerceAtLeast(0),
            trainingLoad = dto.trainingLoad.roundToInt().coerceAtLeast(0),
            gpsPointsJson = resolvedGpsJson,
            splitsJson = resolvedSplitsJson,
            seriesJson = resolvedSeriesJson,
            source = "GARMIN_API"
        )
    }

    /**
     * Parses real GPS polyline coordinates from Garmin `activity-service/activity/{id}/details`
     * (`geoPolylineDTO.polyline[]`). Returns empty list if no exact GPS track exists.
     */
    fun parseActivityGpsPolylineJson(rawJson: String): List<GpsPoint> {
        if (rawJson.isBlank()) return emptyList()
        val root = runCatching { lenientJson.parseToJsonElement(rawJson) as? JsonObject }.getOrNull() ?: return emptyList()
        val polyArr = root.obj("geoPolylineDTO")?.get("polyline") as? JsonArray
            ?: root["polyline"] as? JsonArray
            ?: return emptyList()
        val parsed = polyArr.mapNotNull { el ->
            val pt = el as? JsonObject ?: return@mapNotNull null
            val lat = pt.dbl("lat") ?: pt.dbl("latitude") ?: return@mapNotNull null
            val lon = pt.dbl("lon") ?: pt.dbl("longitude") ?: return@mapNotNull null
            if (lat == 0.0 && lon == 0.0) return@mapNotNull null
            GpsPoint(
                lat = lat,
                lon = lon,
                elevationM = pt.dbl("altitude") ?: pt.dbl("elevation") ?: 0.0
            )
        }
        if (parsed.size <= 240) return parsed
        val step = (parsed.size.toDouble() / 240.0).coerceAtLeast(1.0)
        return (0 until 240).map { i -> parsed[(i * step).toInt().coerceAtMost(parsed.lastIndex)] }
    }

    /** Safe key-only schema fingerprint for API Debug (contains zero personal metric values). */
    fun summarizeTopKeys(rawJson: String, wrapperKeys: List<String>): String {
        val items = extractObjectArray(rawJson, wrapperKeys)
        val first = items.firstOrNull() ?: return "empty"
        return first.keys.take(12).joinToString(",")
    }

    private fun computeBedAndWakeMinutes(sleep: GarminSleepSummaryDto?): Pair<Int, Int> {
        val startSec = sleep?.startTimeEpochSec ?: return (0 to 0)
        if (sleep.durationInSeconds <= 0) return (0 to 0)
        val zoneOffset = ZoneOffset.ofTotalSeconds(sleep.startTimeOffsetSec.coerceIn(-18 * 3600, 18 * 3600))
        val startLocal = Instant.ofEpochSecond(startSec).atOffset(zoneOffset).toLocalTime()
        val rawMinutes = startLocal.hour * 60 + startLocal.minute
        val bedtimeOffset = if (rawMinutes >= 12 * 60) rawMinutes - 24 * 60 else rawMinutes
        val durationMin = (sleep.durationInSeconds / 60).coerceAtLeast(1)
        val wakeTime = ((bedtimeOffset + durationMin + 24 * 60) % (24 * 60))
        return bedtimeOffset to wakeTime
    }

    private fun extractObjectArray(rawJson: String, wrapperKeys: List<String>): List<JsonObject> {
        if (rawJson.isBlank()) return emptyList()
        val root = runCatching { lenientJson.parseToJsonElement(rawJson) }.getOrNull() ?: return emptyList()
        return when (root) {
            is JsonArray -> root.mapNotNull { it as? JsonObject }
            is JsonObject -> {
                for (k in wrapperKeys) {
                    val child = root[k]
                    if (child is JsonArray) return child.mapNotNull { it as? JsonObject }
                }
                // Fallback: single-day summary object
                if (root.containsKey("calendarDate") || root.containsKey("activityId")) listOf(root) else emptyList()
            }
            else -> emptyList()
        }
    }

    private fun parseLocalDateTimeEpochSec(raw: String?): Long? {
        if (raw.isNullOrBlank()) return null
        val cleaned = raw.trim().replace('T', ' ').take(19)
        return runCatching {
            LocalDateTime.parse(cleaned, localDateTimeSpaceFmt)
                .atZone(ZoneId.systemDefault())
                .toEpochSecond()
        }.getOrNull()
    }

    private fun JsonObject.obj(key: String): JsonObject? = this[key] as? JsonObject
    private fun JsonObject.prim(key: String): JsonPrimitive? = this[key] as? JsonPrimitive
    private fun JsonObject.str(key: String): String? = prim(key)?.takeIf { it.isString }?.content?.takeIf { it != "null" }
    private fun JsonObject.int(key: String): Int? = prim(key)?.intOrNull ?: prim(key)?.doubleOrNull?.roundToInt()
    private fun JsonObject.lng(key: String): Long? = prim(key)?.longOrNull ?: prim(key)?.doubleOrNull?.toLong()
    private fun JsonObject.dbl(key: String): Double? = prim(key)?.doubleOrNull
}
