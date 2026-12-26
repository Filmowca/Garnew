package com.garnew.app.data.remote

import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * Official Garmin Connect Personal API REST client (aligned with `garmin/connect-personal-api-python`).
 *
 * Two-step auth flow:
 * 1. Exchange Personal API key (`GCDC_...` from connect.garmin.com/app/settings/personalApiToken)
 *    via `POST /personalapitoken-service/personal-api/personal-api-key/token`
 *    with header `Authorization: ApiKey <personal-api-key>` -> returns a 24h plaintext JWT.
 * 2. Query read-only personal data endpoints with `Authorization: Bearer <jwt>` and
 *    `Accept: application/json`.
 */
interface GarminPersonalApiService {

    @POST("personalapitoken-service/personal-api/personal-api-key/token")
    suspend fun exchangePersonalApiKey(
        @Header("Authorization") apiKeyHeader: String,
        @Header("Accept") accept: String = "text/plain, application/json"
    ): Response<ResponseBody>

    @GET("usersummary-service/v2/dailysummaries")
    suspend fun getDailySummariesV2(
        @Header("Authorization") bearerToken: String,
        @Header("Accept") accept: String = "application/json",
        @Query("startDate") startDate: String,
        @Query("endDate") endDate: String
    ): Response<ResponseBody>

    @GET("sleep-service/sleep/dailySleepSummariesByDate")
    suspend fun getSleepSummariesByDate(
        @Header("Authorization") bearerToken: String,
        @Header("Accept") accept: String = "application/json",
        @Query("startDate") startDate: String,
        @Query("endDate") endDate: String
    ): Response<ResponseBody>

    @GET("hrv-service/hrv/daily/{startDate}/{endDate}")
    suspend fun getHrvSummariesRange(
        @Header("Authorization") bearerToken: String,
        @Header("Accept") accept: String = "application/json",
        @Path("startDate") startDate: String,
        @Path("endDate") endDate: String
    ): Response<ResponseBody>

    @GET("activitylist-service/activities/search/activities")
    suspend fun searchActivities(
        @Header("Authorization") bearerToken: String,
        @Header("Accept") accept: String = "application/json",
        @Query("start") start: Int = 0,
        @Query("limit") limit: Int = 50,
        @Query("startDate") startDate: String,
        @Query("endDate") endDate: String
    ): Response<ResponseBody>

    @GET("activity-service/activity/{activityId}")
    suspend fun getActivitySummary(
        @Header("Authorization") bearerToken: String,
        @Header("Accept") accept: String = "application/json",
        @Path("activityId") activityId: String
    ): Response<ResponseBody>

    @GET("download-service/files/activity/{activityId}")
    suspend fun downloadActivityFit(
        @Header("Authorization") bearerToken: String,
        @Header("Accept") accept: String = "*/*",
        @Path("activityId") activityId: String
    ): Response<ResponseBody>

    @GET("biometric-service/heartRateZones/v2")
    suspend fun getHeartRateZonesV2(
        @Header("Authorization") bearerToken: String,
        @Header("Accept") accept: String = "application/json"
    ): Response<ResponseBody>

    @GET("fitnessage-service/fitnessage/v2/{calendarDate}")
    suspend fun getFitnessAge(
        @Header("Authorization") bearerToken: String,
        @Header("Accept") accept: String = "application/json",
        @Path("calendarDate") calendarDate: String
    ): Response<ResponseBody>

    @GET("metrics-service/metrics/maxmet/daily/{startDate}/{endDate}")
    suspend fun getMaxMetRange(
        @Header("Authorization") bearerToken: String,
        @Header("Accept") accept: String = "application/json",
        @Path("startDate") startDate: String,
        @Path("endDate") endDate: String
    ): Response<ResponseBody>

    @GET("weight-service/weight/range/{startDate}/{endDate}")
    suspend fun getWeightRange(
        @Header("Authorization") bearerToken: String,
        @Header("Accept") accept: String = "application/json",
        @Path("startDate") startDate: String,
        @Path("endDate") endDate: String
    ): Response<ResponseBody>

    @GET("goal-service/goal/user/effective/weightgoal/{startDate}/{endDate}")
    suspend fun getEffectiveWeightGoal(
        @Header("Authorization") bearerToken: String,
        @Header("Accept") accept: String = "application/json",
        @Path("startDate") startDate: String,
        @Path("endDate") endDate: String
    ): Response<ResponseBody>

    @GET("usersummary-service/stats/hydration/daily/{startDate}/{endDate}")
    suspend fun getHydrationDailyRange(
        @Header("Authorization") bearerToken: String,
        @Header("Accept") accept: String = "application/json",
        @Path("startDate") startDate: String,
        @Path("endDate") endDate: String
    ): Response<ResponseBody>

    @GET("usersummary-service/stats/steps/daily/{startDate}/{endDate}")
    suspend fun getStepsDailyRange(
        @Header("Authorization") bearerToken: String,
        @Header("Accept") accept: String = "application/json",
        @Path("startDate") startDate: String,
        @Path("endDate") endDate: String
    ): Response<ResponseBody>

    @GET("usersummary-service/stats/stress/daily/{startDate}/{endDate}")
    suspend fun getStressDailyRange(
        @Header("Authorization") bearerToken: String,
        @Header("Accept") accept: String = "application/json",
        @Path("startDate") startDate: String,
        @Path("endDate") endDate: String
    ): Response<ResponseBody>

    @GET("wellness-service/wellness/bodyBattery/reports/daily")
    suspend fun getBodyBatteryReportsDaily(
        @Header("Authorization") bearerToken: String,
        @Header("Accept") accept: String = "application/json",
        @Query("startDate") startDate: String,
        @Query("endDate") endDate: String
    ): Response<ResponseBody>

    @GET("wellness-service/wellness/dailyHeartRate")
    suspend fun getDailyHeartRate(
        @Header("Authorization") bearerToken: String,
        @Header("Accept") accept: String = "application/json",
        @Query("date") date: String
    ): Response<ResponseBody>

    @GET("wellness-service/wellness/daily/spo2acclimation/{calendarDate}")
    suspend fun getSpo2Acclimation(
        @Header("Authorization") bearerToken: String,
        @Header("Accept") accept: String = "application/json",
        @Path("calendarDate") calendarDate: String
    ): Response<ResponseBody>

    @GET("periodichealth-service/menstrualcycle/summary/{calendarDate}")
    suspend fun getMenstrualCycleSummary(
        @Header("Authorization") bearerToken: String,
        @Header("Accept") accept: String = "application/json",
        @Path("calendarDate") calendarDate: String
    ): Response<ResponseBody>

    @GET("nutrition-service/food/logs/{date}")
    suspend fun getNutritionFoodLogs(
        @Header("Authorization") bearerToken: String,
        @Header("Accept") accept: String = "application/json",
        @Path("date") date: String
    ): Response<ResponseBody>

    companion object {
        const val BASE_URL = "https://personal.connectapi.garmin.com/"
        const val TOKEN_ENDPOINT_PATH = "personalapitoken-service/personal-api/personal-api-key/token"
    }
}
