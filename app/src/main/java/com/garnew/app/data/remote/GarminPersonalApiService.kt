package com.garnew.app.data.remote

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Query

/**
 * Interfejs REST pod oficjalne Garmin Connect Personal API.
 * Token generowany przez użytkownika w: connect.garmin.com/app/settings/personalApiToken
 */
interface GarminPersonalApiService {

    @GET("wellness-api/rest/dailies")
    suspend fun getDailySummaries(
        @Header("Authorization") bearerToken: String,
        @Query("uploadStartTimeInSeconds") startEpochSec: Long,
        @Query("uploadEndTimeInSeconds") endEpochSec: Long
    ): Response<List<GarminDailySummaryDto>>

    @GET("wellness-api/rest/sleeps")
    suspend fun getSleepSummaries(
        @Header("Authorization") bearerToken: String,
        @Query("uploadStartTimeInSeconds") startEpochSec: Long,
        @Query("uploadEndTimeInSeconds") endEpochSec: Long
    ): Response<List<GarminSleepSummaryDto>>

    @GET("wellness-api/rest/hrv")
    suspend fun getHrvSummaries(
        @Header("Authorization") bearerToken: String,
        @Query("uploadStartTimeInSeconds") startEpochSec: Long,
        @Query("uploadEndTimeInSeconds") endEpochSec: Long
    ): Response<List<GarminHrvSummaryDto>>

    @GET("wellness-api/rest/activities")
    suspend fun getActivities(
        @Header("Authorization") bearerToken: String,
        @Query("uploadStartTimeInSeconds") startEpochSec: Long,
        @Query("uploadEndTimeInSeconds") endEpochSec: Long
    ): Response<List<GarminActivityDto>>

    companion object {
        const val BASE_URL = "https://apis.garmin.com/"
    }
}
