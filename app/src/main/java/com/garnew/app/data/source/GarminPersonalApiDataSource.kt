package com.garnew.app.data.source

import com.garnew.app.R
import com.garnew.app.data.local.dao.ActivityDao
import com.garnew.app.data.local.dao.DailyMetricDao
import com.garnew.app.data.preferences.UserPreferencesRepository
import com.garnew.app.data.remote.GarminDtoMapper
import com.garnew.app.data.remote.GarminPersonalApiService
import com.garnew.app.data.text.AndroidGarnewTextProvider
import com.garnew.app.domain.model.ConnectionTestResult
import com.garnew.app.domain.model.SyncResult
import java.io.IOException
import java.time.Instant
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class GarminPersonalApiDataSource @Inject constructor(
    private val apiService: GarminPersonalApiService,
    private val preferencesRepository: UserPreferencesRepository,
    private val dailyMetricDao: DailyMetricDao,
    private val activityDao: ActivityDao,
    private val text: AndroidGarnewTextProvider
) : GarminDataSource {

    override suspend fun syncDays(days: Int): SyncResult {
        val token = preferencesRepository.getDecryptedApiToken()
        if (token.isBlank()) {
            return SyncResult(
                success = false,
                syncedDays = 0,
                message = text.string(R.string.msg_api_missing_key)
            )
        }

        val bearer = "Bearer $token"
        val endInstant = Instant.now()
        val startInstant = endInstant.minus(days.toLong().coerceIn(1, 90), ChronoUnit.DAYS)

        return try {
            val dailyResp = apiService.getDailySummaries(bearer, startInstant.epochSecond, endInstant.epochSecond)
            if (!dailyResp.isSuccessful) {
                return SyncResult(
                    success = false,
                    syncedDays = 0,
                    message = mapHttpError(dailyResp.code())
                )
            }

            val sleepResp = apiService.getSleepSummaries(bearer, startInstant.epochSecond, endInstant.epochSecond)
            val hrvResp = apiService.getHrvSummaries(bearer, startInstant.epochSecond, endInstant.epochSecond)
            val actResp = apiService.getActivities(bearer, startInstant.epochSecond, endInstant.epochSecond)

            val dailies = dailyResp.body().orEmpty()
            val sleeps = if (sleepResp.isSuccessful) sleepResp.body().orEmpty() else emptyList()
            val hrvs = if (hrvResp.isSuccessful) hrvResp.body().orEmpty() else emptyList()
            val activities = if (actResp.isSuccessful) actResp.body().orEmpty() else emptyList()

            val mappedDailies = GarminDtoMapper.mergeToDailyEntities(dailies, sleeps, hrvs)
            val mappedActivities = activities.map(GarminDtoMapper::mapActivity)

            if (mappedDailies.isNotEmpty()) dailyMetricDao.upsertAll(mappedDailies)
            if (mappedActivities.isNotEmpty()) activityDao.upsertAll(mappedActivities)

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
            SyncResult(false, 0, text.string(R.string.msg_api_no_network))
        } catch (e: Exception) {
            SyncResult(false, 0, text.string(R.string.msg_api_unexpected, e.localizedMessage ?: "unknown"))
        }
    }

    override suspend fun testConnection(): ConnectionTestResult {
        val token = preferencesRepository.getDecryptedApiToken()
        if (token.isBlank()) {
            return ConnectionTestResult(false, text.string(R.string.msg_api_missing_key))
        }

        val endInstant = Instant.now()
        val startInstant = endInstant.minus(2, ChronoUnit.DAYS)

        return try {
            val response = apiService.getDailySummaries(
                bearerToken = "Bearer $token",
                startEpochSec = startInstant.epochSecond,
                endEpochSec = endInstant.epochSecond
            )
            if (response.isSuccessful) {
                ConnectionTestResult(true, text.string(R.string.msg_api_test_ok))
            } else {
                ConnectionTestResult(false, mapHttpError(response.code()))
            }
        } catch (e: IOException) {
            ConnectionTestResult(false, text.string(R.string.msg_api_test_no_net))
        } catch (e: Exception) {
            ConnectionTestResult(false, text.string(R.string.msg_api_test_err, e.localizedMessage ?: "unknown"))
        }
    }

    private fun mapHttpError(code: Int): String = when (code) {
        401, 403 -> text.string(R.string.msg_api_http_auth, code)
        429 -> text.string(R.string.msg_api_http_rate)
        in 500..599 -> text.string(R.string.msg_api_http_server, code)
        else -> text.string(R.string.msg_api_http_other, code)
    }
}
