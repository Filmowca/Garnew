package com.garnew.app.di

import android.content.Context
import androidx.room.Room
import com.garnew.app.BuildConfig
import com.garnew.app.data.local.GarnewDatabase
import com.garnew.app.data.local.dao.ActivityDao
import com.garnew.app.data.local.dao.AiChatDao
import com.garnew.app.data.local.dao.AiReviewDao
import com.garnew.app.data.local.dao.BodyMetricDao
import com.garnew.app.data.local.dao.CaffeineDao
import com.garnew.app.data.local.dao.CustomTagDao
import com.garnew.app.data.local.dao.CycleDao
import com.garnew.app.data.local.dao.DailyMetricDao
import com.garnew.app.data.local.dao.GearDao
import com.garnew.app.data.local.dao.HydrationDao
import com.garnew.app.data.local.dao.IllnessEpisodeDao
import com.garnew.app.data.local.dao.JournalDao
import com.garnew.app.data.local.dao.NapDao
import com.garnew.app.data.local.dao.PainLogDao
import com.garnew.app.data.local.dao.StrengthDao
import com.garnew.app.data.local.dao.SupplementDao
import com.garnew.app.data.remote.GarminPersonalApiService
import com.garnew.app.data.text.AndroidGarnewTextProvider
import com.garnew.app.domain.text.GarnewTextProvider
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideTextProvider(impl: AndroidGarnewTextProvider): GarnewTextProvider = impl

    @Provides
    @Singleton
    fun provideJson(): Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
        isLenient = true
    }

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): GarnewDatabase =
        Room.databaseBuilder(
            context,
            GarnewDatabase::class.java,
            "garnew_wellness.db"
        )
            .addMigrations(
                GarnewDatabase.MIGRATION_2_3,
                GarnewDatabase.MIGRATION_3_4,
                GarnewDatabase.MIGRATION_4_5,
                GarnewDatabase.MIGRATION_5_6,
                GarnewDatabase.MIGRATION_6_7,
                GarnewDatabase.MIGRATION_7_8,
                GarnewDatabase.MIGRATION_8_9
            )
            .fallbackToDestructiveMigration()
            .build()

    @Provides
    fun provideDailyMetricDao(db: GarnewDatabase): DailyMetricDao = db.dailyMetricDao()

    @Provides
    fun provideActivityDao(db: GarnewDatabase): ActivityDao = db.activityDao()

    @Provides
    fun provideJournalDao(db: GarnewDatabase): JournalDao = db.journalDao()

    @Provides
    fun provideCustomTagDao(db: GarnewDatabase): CustomTagDao = db.customTagDao()

    @Provides
    fun provideIllnessEpisodeDao(db: GarnewDatabase): IllnessEpisodeDao = db.illnessEpisodeDao()

    @Provides
    fun provideGearDao(db: GarnewDatabase): GearDao = db.gearDao()

    @Provides
    fun provideBodyMetricDao(db: GarnewDatabase): BodyMetricDao = db.bodyMetricDao()

    @Provides
    fun provideHydrationDao(db: GarnewDatabase): HydrationDao = db.hydrationDao()

    @Provides
    fun provideCaffeineDao(db: GarnewDatabase): CaffeineDao = db.caffeineDao()

    @Provides
    fun provideCycleDao(db: GarnewDatabase): CycleDao = db.cycleDao()

    @Provides
    fun provideSupplementDao(db: GarnewDatabase): SupplementDao = db.supplementDao()

    @Provides
    fun providePainLogDao(db: GarnewDatabase): PainLogDao = db.painLogDao()

    @Provides
    fun provideNapDao(db: GarnewDatabase): NapDao = db.napDao()

    @Provides
    fun provideStrengthDao(db: GarnewDatabase): StrengthDao = db.strengthDao()

    @Provides
    fun provideAiReviewDao(db: GarnewDatabase): AiReviewDao = db.aiReviewDao()

    @Provides
    fun provideAiChatDao(db: GarnewDatabase): AiChatDao = db.aiChatDao()

    @Provides
    @Singleton
    fun provideOkHttpClient(): OkHttpClient {
        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) {
                HttpLoggingInterceptor.Level.BASIC
            } else {
                HttpLoggingInterceptor.Level.NONE
            }
        }
        return OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .addInterceptor(logging)
            .build()
    }

    @Provides
    @Singleton
    fun provideGarminPersonalApiService(
        okHttpClient: OkHttpClient,
        json: Json
    ): GarminPersonalApiService {
        val contentType = "application/json".toMediaType()
        return Retrofit.Builder()
            .baseUrl(GarminPersonalApiService.BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(json.asConverterFactory(contentType))
            .build()
            .create(GarminPersonalApiService::class.java)
    }
}
