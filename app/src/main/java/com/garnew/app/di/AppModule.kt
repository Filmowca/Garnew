package com.garnew.app.di

import android.content.Context
import androidx.room.Room
import com.garnew.app.BuildConfig
import com.garnew.app.data.local.GarnewDatabase
import com.garnew.app.data.local.dao.ActivityDao
import com.garnew.app.data.local.dao.CustomTagDao
import com.garnew.app.data.local.dao.DailyMetricDao
import com.garnew.app.data.local.dao.GearDao
import com.garnew.app.data.local.dao.IllnessEpisodeDao
import com.garnew.app.data.local.dao.JournalDao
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
        ).fallbackToDestructiveMigration().build()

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
