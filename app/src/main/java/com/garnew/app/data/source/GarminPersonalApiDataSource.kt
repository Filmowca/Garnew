package com.garnew.app.data.source

import com.garnew.app.data.local.dao.ActivityDao
import com.garnew.app.data.local.dao.DailyMetricDao
import com.garnew.app.data.preferences.UserPreferencesRepository
import com.garnew.app.data.remote.GarminDtoMapper
import com.garnew.app.data.remote.GarminPersonalApiService
import com.garnew.app.domain.model.ConnectionTestResult
import com.garnew.app.domain.model.SyncResult
import java.io.IOException
import java.time.Instant
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Implementacja klienta Garmin Connect Personal API.
 * Pobiera codzienne podsumowania, sesje snu, HRV oraz aktywności z ostatnich N dni.
 */
@Singleton
class GarminPersonalApiDataSource @Inject constructor(
    private val apiService: GarminPersonalApiService,
    private val preferencesRepository: UserPreferencesRepository,
    private val dailyMetricDao: DailyMetricDao,
    private val activityDao: ActivityDao
) : GarminDataSource {

    override suspend fun syncDays(days: Int): SyncResult {
        val token = preferencesRepository.getDecryptedApiToken()
        if (token.isBlank()) {
            return SyncResult(
                success = false,
                syncedDays = 0,
                messagePl = "Brak klucza Garmin Personal API. Wklej go w Ustawieniach (connect.garmin.com/app/settings/personalApiToken)."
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
                    messagePl = mapHttpError(dailyResp.code())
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

            if (mappedDailies.isNotEmpty()) {
                dailyMetricDao.upsertAll(mappedDailies)
            }
            if (mappedActivities.isNotEmpty()) {
                activityDao.upsertAll(mappedActivities)
            }

            SyncResult(
                success = true,
                syncedDays = mappedDailies.size,
                messagePl = if (mappedDailies.isNotEmpty()) {
                    "Zsynchronizowano ${mappedDailies.size} dni oraz ${mappedActivities.size} aktywności z Garmin Connect."
                } else {
                    "Połączenie działa, ale Garmin nie zwrócił nowych zapisów dla wybranego okresu."
                }
            )
        } catch (e: IOException) {
            SyncResult(
                success = false,
                syncedDays = 0,
                messagePl = "Brak połączenia z serwerem Garmin. Sprawdź internet i spróbuj ponownie (dane lokalne pozostają dostępne)."
            )
        } catch (e: Exception) {
            SyncResult(
                success = false,
                syncedDays = 0,
                messagePl = "Nieoczekiwany błąd synchronizacji: ${e.localizedMessage ?: "nieznany problem"}."
            )
        }
    }

    override suspend fun testConnection(): ConnectionTestResult {
        val token = preferencesRepository.getDecryptedApiToken()
        if (token.isBlank()) {
            return ConnectionTestResult(
                success = false,
                messagePl = "Najpierw wklej swój token z connect.garmin.com/app/settings/personalApiToken."
            )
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
                ConnectionTestResult(
                    success = true,
                    messagePl = "Połączenie z Garmin Connect Personal API działa poprawnie!"
                )
            } else {
                ConnectionTestResult(
                    success = false,
                    messagePl = mapHttpError(response.code())
                )
            }
        } catch (e: IOException) {
            ConnectionTestResult(
                success = false,
                messagePl = "Nie udało się połączyć z internetem lub serwerem Garmin."
            )
        } catch (e: Exception) {
            ConnectionTestResult(
                success = false,
                messagePl = "Błąd testu połączenia: ${e.localizedMessage ?: "nieznany błąd"}."
            )
        }
    }

    private fun mapHttpError(code: Int): String = when (code) {
        401, 403 -> "Twój klucz Garmin Personal API wygasł lub jest nieprawidłowy (HTTP $code). " +
            "Otwórz connect.garmin.com/app/settings/personalApiToken, wygeneruj nowy token i wklej go w Ustawieniach."
        429 -> "Przekroczono limit zapytań Garmin API (HTTP 429). Odczekaj kilkanaście minut przed kolejną synchronizacją."
        in 500..599 -> "Serwery Garmin Connect są chwilowo niedostępne (HTTP $code). Spróbuj ponownie za chwilę."
        else -> "Garmin API zwróciło błąd (HTTP $code). Sprawdź konfigurację tokena i spróbuj ponownie."
    }
}
