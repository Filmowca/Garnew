package com.garnew.app.data.source

import com.garnew.app.R
import com.garnew.app.data.importer.LocalActivityImporter
import com.garnew.app.data.local.dao.ActivityDao
import com.garnew.app.data.local.dao.BodyMetricDao
import com.garnew.app.data.local.dao.CycleDao
import com.garnew.app.data.local.dao.DailyMetricDao
import com.garnew.app.data.local.dao.HydrationDao
import com.garnew.app.data.local.entity.BodyMetricEntity
import com.garnew.app.data.local.entity.CycleLogEntity
import com.garnew.app.data.local.entity.HydrationLogEntity
import com.garnew.app.data.preferences.ApiTokenSanitizer
import com.garnew.app.data.preferences.UserPreferencesRepository
import com.garnew.app.data.remote.GarminActivityDto
import com.garnew.app.data.remote.GarminBodyBatteryReportDto
import com.garnew.app.data.remote.GarminDailyHeartRateDto
import com.garnew.app.data.remote.GarminDailySummaryDto
import com.garnew.app.data.remote.GarminDtoMapper
import com.garnew.app.data.remote.GarminFitnessAgeDto
import com.garnew.app.data.remote.GarminHrvSummaryDto
import com.garnew.app.data.remote.GarminHydrationDto
import com.garnew.app.data.remote.GarminNutritionDto
import com.garnew.app.data.remote.GarminPersonalApiService
import com.garnew.app.data.remote.GarminSleepSummaryDto
import com.garnew.app.data.remote.GarminSpo2AcclimationDto
import com.garnew.app.data.remote.GarminStepGoalDto
import com.garnew.app.data.remote.GarminStressStatDto
import com.garnew.app.data.remote.GarminVo2MaxDto
import com.garnew.app.data.remote.GarminWeightDto
import com.garnew.app.data.text.AndroidGarnewTextProvider
import com.garnew.app.domain.model.ConnectionTestResult
import com.garnew.app.domain.model.HrZoneConfig
import com.garnew.app.domain.model.HrZoneMethod
import com.garnew.app.domain.model.SyncResult
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.ResponseBody
import retrofit2.Response
import java.io.IOException
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Token-safe diagnostic report captured on every Garmin Personal API test or sync attempt.
 * Never stores or displays the raw API key or JWT.
 */
data class GarminApiDiagnostics(
    val timestamp: String,
    val succeeded: Boolean,
    val calledUrl: String,
    val authHeaderDescription: String,
    val tokenStatusMasked: String,
    val httpCode: Int?,
    val wwwAuthenticateHeader: String?,
    val rawErrorOrBodyPreview: String,
    val stepSummary: List<String> = emptyList()
) {
    fun toCopyableReport(): String = buildString {
        appendLine("=== Garnew Garmin Personal API Diagnostics ===")
        appendLine("Time: $timestamp")
        appendLine("Result: ${if (succeeded) "OK" else "ERROR"}")
        appendLine("URL: $calledUrl")
        appendLine("Auth header: $authHeaderDescription")
        appendLine("Token status: $tokenStatusMasked")
        appendLine("HTTP status: ${httpCode?.toString() ?: "NO_RESPONSE (network/exception)"}")
        if (!wwwAuthenticateHeader.isNullOrBlank()) {
            appendLine("WWW-Authenticate: $wwwAuthenticateHeader")
        }
        if (rawErrorOrBodyPreview.isNotBlank()) {
            appendLine("Response preview: $rawErrorOrBodyPreview")
        }
        if (stepSummary.isNotEmpty()) {
            appendLine("Steps:")
            stepSummary.forEach { appendLine(" - $it") }
        }
    }.trim()
}

@Singleton
class GarminPersonalApiDataSource @Inject constructor(
    private val apiService: GarminPersonalApiService,
    private val preferencesRepository: UserPreferencesRepository,
    private val dailyMetricDao: DailyMetricDao,
    private val activityDao: ActivityDao,
    private val bodyMetricDao: BodyMetricDao,
    private val hydrationDao: HydrationDao,
    private val cycleDao: CycleDao,
    private val text: AndroidGarnewTextProvider
) : GarminDataSource {

    private companion object {
        const val JWT_TTL_MS = 23L * 3600L * 1000L // refresh safely before 24h expiry
        const val MAX_WINDOW_DAYS = 28L // Garmin caps sleep at 31d & daily summaries at 35d
    }

    private val _lastDiagnostics = MutableStateFlow<GarminApiDiagnostics?>(null)
    val lastDiagnostics: StateFlow<GarminApiDiagnostics?> = _lastDiagnostics.asStateFlow()

    @Volatile private var cachedJwt: String? = null
    @Volatile private var cachedJwtExpiresAtMs: Long = 0L
    @Volatile private var cachedKeyFingerprint: Int = 0

    private val timeFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

    private fun nowStamp(): String =
        Instant.now().atZone(ZoneId.systemDefault()).format(timeFmt)

    /**
     * Step A of Garmin Connect Personal API auth:
     * Exchanges the user's Personal API Key (`GCDC_...`) via
     * `POST /personalapitoken-service/personal-api/personal-api-key/token`
     * with `Authorization: ApiKey <key>` for a short-lived 24h JWT.
     * If the user pasted a direct JWT (`eyJ...`), uses it as-is.
     */
    private suspend fun obtainBearerJwt(
        rawApiKey: String,
        forceRefresh: Boolean,
        stepsLog: MutableList<String>
    ): JwtExchangeOutcome {
        val cleanKey = ApiTokenSanitizer.sanitize(rawApiKey)
        val maskedKey = ApiTokenSanitizer.maskForDiagnostics(cleanKey)

        if (ApiTokenSanitizer.looksLikeJwt(cleanKey)) {
            stepsLog += "Auth: direct JWT detected ($maskedKey)"
            return JwtExchangeOutcome.Success(
                jwt = cleanKey,
                authDesc = "Authorization: Bearer <direct-JWT>",
                maskedToken = maskedKey
            )
        }

        val now = System.currentTimeMillis()
        val fp = cleanKey.hashCode()
        val cached = cachedJwt
        if (!forceRefresh && cached != null && cachedKeyFingerprint == fp && now < cachedJwtExpiresAtMs) {
            stepsLog += "Auth: reused cached 24h JWT ($maskedKey)"
            return JwtExchangeOutcome.Success(
                jwt = cached,
                authDesc = "Authorization: Bearer <JWT from ApiKey>",
                maskedToken = maskedKey
            )
        }

        val tokenUrl = GarminPersonalApiService.BASE_URL + GarminPersonalApiService.TOKEN_ENDPOINT_PATH
        val resp = apiService.exchangePersonalApiKey(apiKeyHeader = "ApiKey $cleanKey")
        val actualUrl = resp.raw().request.url.toString().ifBlank { tokenUrl }
        val wwwAuth = resp.headers()["WWW-Authenticate"]

        if (!resp.isSuccessful) {
            val errPreview = safeErrorPreview(resp, cleanKey)
            stepsLog += "POST token exchange -> HTTP ${resp.code()}"
            _lastDiagnostics.value = GarminApiDiagnostics(
                timestamp = nowStamp(),
                succeeded = false,
                calledUrl = actualUrl,
                authHeaderDescription = "Authorization: ApiKey <masked>",
                tokenStatusMasked = maskedKey,
                httpCode = resp.code(),
                wwwAuthenticateHeader = wwwAuth,
                rawErrorOrBodyPreview = errPreview,
                stepSummary = stepsLog.toList()
            )
            return JwtExchangeOutcome.HttpFailure(resp.code())
        }

        val bodyRaw = resp.body()?.string().orEmpty()
        val jwt = GarminDtoMapper.extractJwtToken(bodyRaw)
        if (jwt.isBlank()) {
            stepsLog += "POST token exchange -> HTTP ${resp.code()} (empty JWT body)"
            _lastDiagnostics.value = GarminApiDiagnostics(
                timestamp = nowStamp(),
                succeeded = false,
                calledUrl = actualUrl,
                authHeaderDescription = "Authorization: ApiKey <masked>",
                tokenStatusMasked = maskedKey,
                httpCode = resp.code(),
                wwwAuthenticateHeader = wwwAuth,
                rawErrorOrBodyPreview = "Empty JWT token returned by server",
                stepSummary = stepsLog.toList()
            )
            return JwtExchangeOutcome.HttpFailure(401)
        }

        cachedJwt = jwt
        cachedKeyFingerprint = fp
        cachedJwtExpiresAtMs = now + JWT_TTL_MS
        stepsLog += "POST token exchange -> HTTP ${resp.code()} (JWT ok)"

        return JwtExchangeOutcome.Success(
            jwt = jwt,
            authDesc = "Authorization: ApiKey -> Bearer <JWT>",
            maskedToken = maskedKey
        )
    }

    override suspend fun syncDays(days: Int): SyncResult {
        val token = preferencesRepository.getDecryptedApiToken()
        val masked = ApiTokenSanitizer.maskForDiagnostics(token)
        if (token.isBlank()) {
            _lastDiagnostics.value = GarminApiDiagnostics(
                timestamp = nowStamp(),
                succeeded = false,
                calledUrl = GarminPersonalApiService.BASE_URL + GarminPersonalApiService.TOKEN_ENDPOINT_PATH,
                authHeaderDescription = "Authorization: ApiKey <missing>",
                tokenStatusMasked = masked,
                httpCode = null,
                wwwAuthenticateHeader = null,
                rawErrorOrBodyPreview = "No API key saved in encrypted DataStore."
            )
            return SyncResult(false, 0, text.string(R.string.msg_api_missing_key))
        }

        val stepsLog = mutableListOf<String>()
        return try {
            var auth = obtainBearerJwt(token, forceRefresh = false, stepsLog = stepsLog)
            if (auth is JwtExchangeOutcome.HttpFailure) {
                return SyncResult(false, 0, mapHttpError(auth.code))
            }
            var jwt = (auth as JwtExchangeOutcome.Success).jwt
            var bearer = "Bearer $jwt"

            val clampedDays = days.coerceIn(1, 90)
            val endDate = LocalDate.now()
            val startDate = endDate.minusDays((clampedDays - 1).toLong())

            val allDailies = mutableListOf<GarminDailySummaryDto>()
            val allSleeps = mutableListOf<GarminSleepSummaryDto>()
            val allHrvs = mutableListOf<GarminHrvSummaryDto>()
            val allVo2Max = mutableListOf<GarminVo2MaxDto>()
            val allWeights = mutableListOf<GarminWeightDto>()
            val allHydration = mutableListOf<GarminHydrationDto>()
            val allStepGoals = mutableListOf<GarminStepGoalDto>()
            val allStressStats = mutableListOf<GarminStressStatDto>()
            val allBbReports = mutableListOf<GarminBodyBatteryReportDto>()
            val allSpo2Acc = mutableListOf<GarminSpo2AcclimationDto>()
            val allDailyHr = mutableListOf<GarminDailyHeartRateDto>()
            val allNutrition = mutableListOf<GarminNutritionDto>()

            var lastUrl = ""
            var lastCode = 200
            var lastWwwAuth: String? = null

            // Chunk into <= 28-day windows to respect Garmin Personal API range limits (31d sleep / 35d daily)
            var cursorStart = startDate
            var retriedAuth = false
            while (!cursorStart.isAfter(endDate)) {
                val cursorEnd = minOf(cursorStart.plusDays(MAX_WINDOW_DAYS - 1), endDate)
                val sStr = cursorStart.toString()
                val eStr = cursorEnd.toString()

                var dailyResp = apiService.getDailySummariesV2(bearerToken = bearer, startDate = sStr, endDate = eStr)
                if (dailyResp.code() == 401 && !retriedAuth) {
                    retriedAuth = true
                    cachedJwt = null
                    auth = obtainBearerJwt(token, forceRefresh = true, stepsLog = stepsLog)
                    if (auth is JwtExchangeOutcome.HttpFailure) {
                        return SyncResult(false, 0, mapHttpError(auth.code))
                    }
                    jwt = (auth as JwtExchangeOutcome.Success).jwt
                    bearer = "Bearer $jwt"
                    dailyResp = apiService.getDailySummariesV2(bearerToken = bearer, startDate = sStr, endDate = eStr)
                }

                lastUrl = dailyResp.raw().request.url.toString()
                lastCode = dailyResp.code()
                lastWwwAuth = dailyResp.headers()["WWW-Authenticate"]
                stepsLog += "GET dailysummaries ($sStr..$eStr) -> HTTP $lastCode"

                if (!dailyResp.isSuccessful) {
                    _lastDiagnostics.value = GarminApiDiagnostics(
                        timestamp = nowStamp(),
                        succeeded = false,
                        calledUrl = lastUrl,
                        authHeaderDescription = "Authorization: Bearer <JWT from ApiKey>",
                        tokenStatusMasked = masked,
                        httpCode = lastCode,
                        wwwAuthenticateHeader = lastWwwAuth,
                        rawErrorOrBodyPreview = safeErrorPreview(dailyResp, token, jwt),
                        stepSummary = stepsLog.toList()
                    )
                    return SyncResult(false, 0, mapHttpError(lastCode))
                }
                val dailyRaw = dailyResp.body()?.string().orEmpty()
                allDailies += GarminDtoMapper.parseDailySummariesJson(dailyRaw)
                if (allDailies.isNotEmpty() && stepsLog.none { it.startsWith("dailyKeys:") }) {
                    stepsLog += "dailyKeys: ${GarminDtoMapper.summarizeTopKeys(dailyRaw, listOf("data", "dailySummaries", "summaries", "items"))}"
                }

                val sleepResp = apiService.getSleepSummariesByDate(bearerToken = bearer, startDate = sStr, endDate = eStr)
                stepsLog += "GET dailySleepSummaries ($sStr..$eStr) -> HTTP ${sleepResp.code()}"
                if (sleepResp.isSuccessful) {
                    val sleepRaw = sleepResp.body()?.string().orEmpty()
                    allSleeps += GarminDtoMapper.parseSleepSummariesJson(sleepRaw)
                    if (allSleeps.isNotEmpty() && stepsLog.none { it.startsWith("sleepKeys:") }) {
                        stepsLog += "sleepKeys: ${GarminDtoMapper.summarizeTopKeys(sleepRaw, listOf("dailySleepDto", "dailySleepSummaries", "sleepSummaries", "data", "items"))}"
                    }
                }

                val hrvResp = apiService.getHrvSummariesRange(bearerToken = bearer, startDate = sStr, endDate = eStr)
                stepsLog += "GET hrv/daily ($sStr..$eStr) -> HTTP ${hrvResp.code()}"
                if (hrvResp.isSuccessful) {
                    allHrvs += GarminDtoMapper.parseHrvSummariesJson(hrvResp.body()?.string().orEmpty())
                }

                runCatching {
                    val vo2Resp = apiService.getMaxMetRange(bearerToken = bearer, startDate = sStr, endDate = eStr)
                    stepsLog += "GET maxmet ($sStr..$eStr) -> HTTP ${vo2Resp.code()}"
                    if (vo2Resp.isSuccessful) {
                        allVo2Max += GarminDtoMapper.parseMaxMetJson(vo2Resp.body()?.string().orEmpty())
                    }
                }

                runCatching {
                    val weightResp = apiService.getWeightRange(bearerToken = bearer, startDate = sStr, endDate = eStr)
                    stepsLog += "GET weight ($sStr..$eStr) -> HTTP ${weightResp.code()}"
                    if (weightResp.isSuccessful) {
                        allWeights += GarminDtoMapper.parseWeightRangeJson(weightResp.body()?.string().orEmpty())
                    }
                }

                runCatching {
                    val hydroResp = apiService.getHydrationDailyRange(bearerToken = bearer, startDate = sStr, endDate = eStr)
                    stepsLog += "GET hydration ($sStr..$eStr) -> HTTP ${hydroResp.code()}"
                    if (hydroResp.isSuccessful) {
                        allHydration += GarminDtoMapper.parseHydrationDailyJson(hydroResp.body()?.string().orEmpty())
                    }
                }

                runCatching {
                    val stepResp = apiService.getStepsDailyRange(bearerToken = bearer, startDate = sStr, endDate = eStr)
                    stepsLog += "GET stats/steps ($sStr..$eStr) -> HTTP ${stepResp.code()}"
                    if (stepResp.isSuccessful) {
                        allStepGoals += GarminDtoMapper.parseStepsDailyJson(stepResp.body()?.string().orEmpty())
                    }
                }

                runCatching {
                    val stressResp = apiService.getStressDailyRange(bearerToken = bearer, startDate = sStr, endDate = eStr)
                    stepsLog += "GET stats/stress ($sStr..$eStr) -> HTTP ${stressResp.code()}"
                    if (stressResp.isSuccessful) {
                        allStressStats += GarminDtoMapper.parseStressDailyJson(stressResp.body()?.string().orEmpty())
                    }
                }

                runCatching {
                    val bbResp = apiService.getBodyBatteryReportsDaily(bearerToken = bearer, startDate = sStr, endDate = eStr)
                    stepsLog += "GET bodyBattery/reports ($sStr..$eStr) -> HTTP ${bbResp.code()}"
                    if (bbResp.isSuccessful) {
                        allBbReports += GarminDtoMapper.parseBodyBatteryReportsJson(bbResp.body()?.string().orEmpty())
                    }
                }

                cursorStart = cursorEnd.plusDays(1)
            }

            // Official Garmin HR Zones v2 (auto-sync user's real HRmax, LTHR & Z1-Z5!)
            runCatching {
                val hrZonesResp = apiService.getHeartRateZonesV2(bearerToken = bearer)
                stepsLog += "GET heartRateZones/v2 -> HTTP ${hrZonesResp.code()}"
                if (hrZonesResp.isSuccessful) {
                    GarminDtoMapper.parseHeartRateZonesV2Json(hrZonesResp.body()?.string().orEmpty())?.let { zones ->
                        val prevCfg = preferencesRepository.getSnapshot().hrZoneConfig
                        val updated = HrZoneConfig(
                            method = if (zones.lthr != null) HrZoneMethod.PERCENT_LTHR else prevCfg.method,
                            maxHr = zones.maxHr ?: prevCfg.maxHr,
                            lthr = zones.lthr ?: prevCfg.lthr,
                            customUpperBounds = if (zones.upperBounds.size == 4) zones.upperBounds else prevCfg.customUpperBounds
                        )
                        preferencesRepository.updateHrZoneConfig(updated, syncedFromApi = true)
                    }
                }
            }

            // Official Garmin Effective Weight Goal
            runCatching {
                val wgResp = apiService.getEffectiveWeightGoal(
                    bearerToken = bearer,
                    startDate = startDate.toString(),
                    endDate = endDate.toString()
                )
                stepsLog += "GET weightgoal -> HTTP ${wgResp.code()}"
                if (wgResp.isSuccessful) {
                    GarminDtoMapper.parseWeightGoalJson(wgResp.body()?.string().orEmpty())?.targetWeightKg?.let { goalKg ->
                        preferencesRepository.setGarminWeightGoalKg(goalKg)
                    }
                }
            }

            // Today & yesterday intraday HR curve, SpO2 acclimation & nutrition logs
            for (dOffset in 0L..1L) {
                val targetDate = endDate.minusDays(dOffset).toString()
                runCatching {
                    val hrResp = apiService.getDailyHeartRate(bearerToken = bearer, date = targetDate)
                    stepsLog += "GET dailyHeartRate ($targetDate) -> HTTP ${hrResp.code()}"
                    if (hrResp.isSuccessful) {
                        GarminDtoMapper.parseDailyHeartRateJson(hrResp.body()?.string().orEmpty(), targetDate)
                            ?.let { allDailyHr += it }
                    }
                }
                runCatching {
                    val spo2Resp = apiService.getSpo2Acclimation(bearerToken = bearer, calendarDate = targetDate)
                    stepsLog += "GET spo2acclimation ($targetDate) -> HTTP ${spo2Resp.code()}"
                    if (spo2Resp.isSuccessful) {
                        GarminDtoMapper.parseSpo2AcclimationJson(spo2Resp.body()?.string().orEmpty(), targetDate)
                            ?.let { allSpo2Acc += it }
                    }
                }
                runCatching {
                    val nutrResp = apiService.getNutritionFoodLogs(bearerToken = bearer, date = targetDate)
                    stepsLog += "GET nutrition ($targetDate) -> HTTP ${nutrResp.code()}"
                    if (nutrResp.isSuccessful) {
                        GarminDtoMapper.parseNutritionLogsJson(nutrResp.body()?.string().orEmpty(), targetDate)
                            ?.let { allNutrition += it }
                    }
                }
            }

            // Opt-in Menstrual Cycle sync (ONLY when user enabled cycle tracking)
            if (preferencesRepository.getSnapshot().cycleTrackingEnabled) {
                runCatching {
                    val cycResp = apiService.getMenstrualCycleSummary(bearerToken = bearer, calendarDate = endDate.toString())
                    stepsLog += "GET menstrualcycle ($endDate) -> HTTP ${cycResp.code()}"
                    if (cycResp.isSuccessful) {
                        GarminDtoMapper.parseMenstrualCycleSummaryJson(cycResp.body()?.string().orEmpty())?.let { summary ->
                            summary.typicalCycleLengthDays?.let { len ->
                                preferencesRepository.updateWellnessPreferences(cycleTypicalLengthDays = len)
                            }
                            summary.periodStartDates.forEach { dIso ->
                                if (runCatching { LocalDate.parse(dIso) }.isSuccess) {
                                    cycleDao.upsert(CycleLogEntity(dateIso = dIso, isPeriodDay = true, flowLevel = 2))
                                }
                            }
                        }
                    }
                }
            }

            // Official Garmin Fitness Age (today, falling back to yesterday if today isn't published yet)
            val fitnessAges = mutableListOf<GarminFitnessAgeDto>()
            runCatching {
                val faResp = apiService.getFitnessAge(bearerToken = bearer, calendarDate = endDate.toString())
                stepsLog += "GET fitnessage/v2 ($endDate) -> HTTP ${faResp.code()}"
                val parsedToday = if (faResp.isSuccessful) {
                    GarminDtoMapper.parseFitnessAgeJson(faResp.body()?.string().orEmpty(), endDate.toString())
                } else null
                if (parsedToday != null) {
                    fitnessAges += parsedToday
                } else {
                    val yest = endDate.minusDays(1)
                    val yResp = apiService.getFitnessAge(bearerToken = bearer, calendarDate = yest.toString())
                    stepsLog += "GET fitnessage/v2 ($yest) -> HTTP ${yResp.code()}"
                    if (yResp.isSuccessful) {
                        GarminDtoMapper.parseFitnessAgeJson(yResp.body()?.string().orEmpty(), yest.toString())
                            ?.let { fitnessAges += it }
                    }
                }
            }

            val allActivities = mutableListOf<GarminActivityDto>()
            val actResp = apiService.searchActivities(
                bearerToken = bearer,
                start = 0,
                limit = 50,
                startDate = startDate.toString(),
                endDate = endDate.toString()
            )
            stepsLog += "GET activities/search -> HTTP ${actResp.code()}"
            if (actResp.isSuccessful) {
                allActivities += GarminDtoMapper.parseActivitiesJson(actResp.body()?.string().orEmpty())
            }

            // Download original .FIT archives via official `/download-service/files/activity/{id}` for up to 10 recent activities
            // (provides 100% real GPS tracks, per-second HR/pace/elevation/cadence/power series & real km splits!)
            var fitLoadedCount = 0
            val mappedActivities = allActivities.mapIndexed { idx, act ->
                val fitParsed = if (idx < 10 && act.activityId.isNotBlank()) {
                    runCatching {
                        val fitResp = apiService.downloadActivityFit(bearerToken = bearer, activityId = act.activityId)
                        if (fitResp.isSuccessful) {
                            val bytes = fitResp.body()?.bytes()
                            if (bytes != null && bytes.isNotEmpty()) {
                                val entity = LocalActivityImporter.parseBytes(bytes, "${act.activityId}.fit")
                                fitLoadedCount++
                                entity
                            } else null
                        } else null
                    }.getOrNull()
                } else null
                GarminDtoMapper.mapActivity(act, fitEnrichment = fitParsed)
            }
            if (allActivities.isNotEmpty()) {
                stepsLog += "Original FIT tracks loaded: $fitLoadedCount/${minOf(allActivities.size, 10)}"
            }

            val mappedDailies = GarminDtoMapper.mergeToDailyEntities(
                dailies = allDailies,
                sleeps = allSleeps,
                hrvs = allHrvs,
                fitnessAges = fitnessAges,
                vo2MaxList = allVo2Max,
                stepGoals = allStepGoals,
                stressStats = allStressStats,
                spo2Acclimations = allSpo2Acc,
                dailyHeartRates = allDailyHr,
                bodyBatteryReports = allBbReports,
                nutritionLogs = allNutrition
            )

            if (mappedDailies.isNotEmpty()) dailyMetricDao.upsertAll(mappedDailies)
            if (mappedActivities.isNotEmpty()) activityDao.upsertAll(mappedActivities)

            if (allWeights.isNotEmpty()) {
                val weightEntities = allWeights.map { w ->
                    BodyMetricEntity(
                        dateIso = w.calendarDate,
                        weightKg = w.weightKg,
                        bodyFatPct = w.bodyFatPct,
                        muscleMassKg = w.muscleMassKg,
                        source = "GARMIN_API"
                    )
                }
                bodyMetricDao.upsertAll(weightEntities)
            }

            // Always overwrite GARMIN_API hydration entries per date so re-syncing today reflects updated ml!
            if (allHydration.isNotEmpty()) {
                val refreshedHydro = allHydration.mapNotNull { h ->
                    val date = runCatching { LocalDate.parse(h.calendarDate) }.getOrNull() ?: return@mapNotNull null
                    hydrationDao.deleteByDateAndSource(h.calendarDate, "GARMIN_API")
                    val ts = date.atTime(12, 0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
                    HydrationLogEntity(
                        dateIso = h.calendarDate,
                        timestampEpochMs = ts,
                        amountMl = h.valueMl,
                        source = "GARMIN_API"
                    )
                }
                if (refreshedHydro.isNotEmpty()) hydrationDao.insertAll(refreshedHydro)
            }

            _lastDiagnostics.value = GarminApiDiagnostics(
                timestamp = nowStamp(),
                succeeded = true,
                calledUrl = lastUrl,
                authHeaderDescription = "Authorization: ApiKey -> Bearer <JWT>",
                tokenStatusMasked = masked,
                httpCode = lastCode,
                wwwAuthenticateHeader = lastWwwAuth,
                rawErrorOrBodyPreview = "Parsed dailies=${mappedDailies.size}, sleeps=${allSleeps.size}, hrvs=${allHrvs.size}, fitAge=${fitnessAges.size}, vo2=${allVo2Max.size}, bbRep=${allBbReports.size}, hrIntraday=${allDailyHr.size}, spo2=${allSpo2Acc.size}, nutr=${allNutrition.size}, fitTracks=$fitLoadedCount, activities=${mappedActivities.size}",
                stepSummary = stepsLog.toList()
            )

            SyncResult(
                success = true,
                syncedDays = mappedDailies.size,
                message = if (mappedDailies.isNotEmpty()) {
                    text.string(R.string.msg_api_synced, mappedDailies.size, mappedActivities.size)
                } else {
                    text.string(R.string.msg_api_synced_empty)
                }
            )
        } catch (e: IOException) {
            recordExceptionDiagnostics(masked, stepsLog, e)
            SyncResult(false, 0, text.string(R.string.msg_api_no_network))
        } catch (e: Exception) {
            recordExceptionDiagnostics(masked, stepsLog, e)
            SyncResult(false, 0, text.string(R.string.msg_api_unexpected, e.localizedMessage ?: "unknown"))
        }
    }

    override suspend fun testConnection(): ConnectionTestResult {
        val token = preferencesRepository.getDecryptedApiToken()
        val masked = ApiTokenSanitizer.maskForDiagnostics(token)
        if (token.isBlank()) {
            _lastDiagnostics.value = GarminApiDiagnostics(
                timestamp = nowStamp(),
                succeeded = false,
                calledUrl = GarminPersonalApiService.BASE_URL + GarminPersonalApiService.TOKEN_ENDPOINT_PATH,
                authHeaderDescription = "Authorization: ApiKey <missing>",
                tokenStatusMasked = masked,
                httpCode = null,
                wwwAuthenticateHeader = null,
                rawErrorOrBodyPreview = "No API key saved in encrypted DataStore."
            )
            return ConnectionTestResult(false, text.string(R.string.msg_api_missing_key))
        }

        val stepsLog = mutableListOf<String>()
        return try {
            val auth = obtainBearerJwt(token, forceRefresh = true, stepsLog = stepsLog)
            if (auth is JwtExchangeOutcome.HttpFailure) {
                return ConnectionTestResult(false, mapHttpError(auth.code))
            }
            val jwt = (auth as JwtExchangeOutcome.Success).jwt
            val today = LocalDate.now()
            val start = today.minusDays(2)

            val response = apiService.getDailySummariesV2(
                bearerToken = "Bearer $jwt",
                startDate = start.toString(),
                endDate = today.toString()
            )
            val actualUrl = response.raw().request.url.toString()
            val wwwAuth = response.headers()["WWW-Authenticate"]
            stepsLog += "GET dailysummaries (${start}..${today}) -> HTTP ${response.code()}"

            if (response.isSuccessful) {
                val count = GarminDtoMapper.parseDailySummariesJson(response.body()?.string().orEmpty()).size
                _lastDiagnostics.value = GarminApiDiagnostics(
                    timestamp = nowStamp(),
                    succeeded = true,
                    calledUrl = actualUrl,
                    authHeaderDescription = auth.authDesc,
                    tokenStatusMasked = masked,
                    httpCode = response.code(),
                    wwwAuthenticateHeader = wwwAuth,
                    rawErrorOrBodyPreview = "OK (daily summaries in 3d test window: $count)",
                    stepSummary = stepsLog.toList()
                )
                ConnectionTestResult(true, text.string(R.string.msg_api_test_ok))
            } else {
                _lastDiagnostics.value = GarminApiDiagnostics(
                    timestamp = nowStamp(),
                    succeeded = false,
                    calledUrl = actualUrl,
                    authHeaderDescription = "Authorization: Bearer <JWT from ApiKey>",
                    tokenStatusMasked = masked,
                    httpCode = response.code(),
                    wwwAuthenticateHeader = wwwAuth,
                    rawErrorOrBodyPreview = safeErrorPreview(response, token, jwt),
                    stepSummary = stepsLog.toList()
                )
                ConnectionTestResult(false, mapHttpError(response.code()))
            }
        } catch (e: IOException) {
            recordExceptionDiagnostics(masked, stepsLog, e)
            ConnectionTestResult(false, text.string(R.string.msg_api_test_no_net))
        } catch (e: Exception) {
            recordExceptionDiagnostics(masked, stepsLog, e)
            ConnectionTestResult(false, text.string(R.string.msg_api_test_err, e.localizedMessage ?: "unknown"))
        }
    }

    private fun recordExceptionDiagnostics(masked: String, stepsLog: List<String>, err: Exception) {
        _lastDiagnostics.value = GarminApiDiagnostics(
            timestamp = nowStamp(),
            succeeded = false,
            calledUrl = GarminPersonalApiService.BASE_URL + GarminPersonalApiService.TOKEN_ENDPOINT_PATH,
            authHeaderDescription = "Authorization: ApiKey <masked>",
            tokenStatusMasked = masked,
            httpCode = null,
            wwwAuthenticateHeader = null,
            rawErrorOrBodyPreview = "${err.javaClass.simpleName}: ${err.message ?: "unknown"}".take(400),
            stepSummary = stepsLog
        )
    }

    private fun safeErrorPreview(
        response: Response<ResponseBody>,
        rawKey: String,
        jwt: String? = null
    ): String {
        val raw = runCatching { response.errorBody()?.string().orEmpty() }.getOrDefault("")
            .ifBlank { response.message() }
        var scrubbed = raw
        if (rawKey.length >= 6) scrubbed = scrubbed.replace(rawKey, "<REDACTED_KEY>")
        if (!jwt.isNullOrBlank() && jwt.length >= 10) scrubbed = scrubbed.replace(jwt, "<REDACTED_JWT>")
        return scrubbed.trim().take(400)
    }

    private fun mapHttpError(code: Int): String = when (code) {
        401, 403 -> text.string(R.string.msg_api_http_auth, code)
        429 -> text.string(R.string.msg_api_http_rate)
        in 500..599 -> text.string(R.string.msg_api_http_server, code)
        else -> text.string(R.string.msg_api_http_other, code)
    }

    private sealed interface JwtExchangeOutcome {
        data class Success(val jwt: String, val authDesc: String, val maskedToken: String) : JwtExchangeOutcome
        data class HttpFailure(val code: Int) : JwtExchangeOutcome
    }
}
