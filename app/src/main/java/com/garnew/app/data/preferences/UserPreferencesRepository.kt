package com.garnew.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.garnew.app.domain.model.DataSourceMode
import com.garnew.app.domain.model.Gender
import com.garnew.app.domain.model.UserProfile
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

private val Context.garnewDataStore: DataStore<Preferences> by preferencesDataStore(name = "garnew_preferences")

data class UserPreferences(
    val profile: UserProfile = UserProfile(),
    val dataSourceMode: DataSourceMode = DataSourceMode.DEMO,
    val hasApiToken: Boolean = false,
    val morningSummaryEnabled: Boolean = true,
    val morningSummaryHour: Int = 7,
    val morningSummaryMinute: Int = 30,
    val healthRadarAlertsEnabled: Boolean = true,
    val lastSyncEpochMs: Long = 0L,
    val lastSyncStatusPl: String = "Gotowe do synchronizacji",
    val isRecoveryModeActive: Boolean = false,
    val demoSeedVersion: Int = 1
)

@Singleton
class UserPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context,
    private val apiKeyCipher: ApiKeyCipher
) {
    private object Keys {
        val BIRTH_DATE_ISO = stringPreferencesKey("birth_date_iso")
        val GENDER = stringPreferencesKey("gender")
        val SLEEP_GOAL_HOURS = doublePreferencesKey("sleep_goal_hours")
        val DATA_SOURCE_MODE = stringPreferencesKey("data_source_mode")
        val ENCRYPTED_API_TOKEN = stringPreferencesKey("encrypted_api_token")
        val MORNING_SUMMARY_ENABLED = booleanPreferencesKey("morning_summary_enabled")
        val MORNING_SUMMARY_HOUR = intPreferencesKey("morning_summary_hour")
        val MORNING_SUMMARY_MINUTE = intPreferencesKey("morning_summary_minute")
        val HEALTH_RADAR_ALERTS_ENABLED = booleanPreferencesKey("health_radar_alerts_enabled")
        val LAST_SYNC_EPOCH_MS = longPreferencesKey("last_sync_epoch_ms")
        val LAST_SYNC_STATUS = stringPreferencesKey("last_sync_status")
        val RECOVERY_MODE_ACTIVE = booleanPreferencesKey("recovery_mode_active")
        val DEMO_SEED_VERSION = intPreferencesKey("demo_seed_version")
    }

    val preferencesFlow: Flow<UserPreferences> = context.garnewDataStore.data.map { prefs ->
        val birthDate = prefs[Keys.BIRTH_DATE_ISO]
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            ?: LocalDate.of(1994, 5, 15)
        val gender = prefs[Keys.GENDER]
            ?.let { runCatching { Gender.valueOf(it) }.getOrNull() }
            ?: Gender.MALE
        val mode = prefs[Keys.DATA_SOURCE_MODE]
            ?.let { runCatching { DataSourceMode.valueOf(it) }.getOrNull() }
            ?: DataSourceMode.DEMO

        UserPreferences(
            profile = UserProfile(
                birthDate = birthDate,
                gender = gender,
                sleepGoalHours = prefs[Keys.SLEEP_GOAL_HOURS] ?: 7.5
            ),
            dataSourceMode = mode,
            hasApiToken = !prefs[Keys.ENCRYPTED_API_TOKEN].isNullOrBlank(),
            morningSummaryEnabled = prefs[Keys.MORNING_SUMMARY_ENABLED] ?: true,
            morningSummaryHour = prefs[Keys.MORNING_SUMMARY_HOUR] ?: 7,
            morningSummaryMinute = prefs[Keys.MORNING_SUMMARY_MINUTE] ?: 30,
            healthRadarAlertsEnabled = prefs[Keys.HEALTH_RADAR_ALERTS_ENABLED] ?: true,
            lastSyncEpochMs = prefs[Keys.LAST_SYNC_EPOCH_MS] ?: 0L,
            lastSyncStatusPl = prefs[Keys.LAST_SYNC_STATUS] ?: "Gotowe do synchronizacji",
            isRecoveryModeActive = prefs[Keys.RECOVERY_MODE_ACTIVE] ?: false,
            demoSeedVersion = prefs[Keys.DEMO_SEED_VERSION] ?: 1
        )
    }

    suspend fun getSnapshot(): UserPreferences = preferencesFlow.first()

    suspend fun getDecryptedApiToken(): String {
        val encrypted = context.garnewDataStore.data.first()[Keys.ENCRYPTED_API_TOKEN].orEmpty()
        return apiKeyCipher.decrypt(encrypted)
    }

    suspend fun saveApiToken(plainToken: String) {
        val trimmed = plainToken.trim()
        val encrypted = if (trimmed.isEmpty()) "" else apiKeyCipher.encrypt(trimmed)
        context.garnewDataStore.edit { prefs ->
            prefs[Keys.ENCRYPTED_API_TOKEN] = encrypted
        }
    }

    suspend fun updateProfile(birthDate: LocalDate, gender: Gender, sleepGoalHours: Double) {
        context.garnewDataStore.edit { prefs ->
            prefs[Keys.BIRTH_DATE_ISO] = birthDate.toString()
            prefs[Keys.GENDER] = gender.name
            prefs[Keys.SLEEP_GOAL_HOURS] = sleepGoalHours.coerceIn(5.0, 11.0)
        }
    }

    suspend fun setDataSourceMode(mode: DataSourceMode) {
        context.garnewDataStore.edit { prefs ->
            prefs[Keys.DATA_SOURCE_MODE] = mode.name
        }
    }

    suspend fun updateNotificationSettings(
        morningEnabled: Boolean,
        morningHour: Int,
        morningMinute: Int,
        radarAlertsEnabled: Boolean
    ) {
        context.garnewDataStore.edit { prefs ->
            prefs[Keys.MORNING_SUMMARY_ENABLED] = morningEnabled
            prefs[Keys.MORNING_SUMMARY_HOUR] = morningHour.coerceIn(0, 23)
            prefs[Keys.MORNING_SUMMARY_MINUTE] = morningMinute.coerceIn(0, 59)
            prefs[Keys.HEALTH_RADAR_ALERTS_ENABLED] = radarAlertsEnabled
        }
    }

    suspend fun updateSyncStatus(epochMs: Long, statusPl: String) {
        context.garnewDataStore.edit { prefs ->
            prefs[Keys.LAST_SYNC_EPOCH_MS] = epochMs
            prefs[Keys.LAST_SYNC_STATUS] = statusPl
        }
    }

    suspend fun setRecoveryMode(active: Boolean) {
        context.garnewDataStore.edit { prefs ->
            prefs[Keys.RECOVERY_MODE_ACTIVE] = active
        }
    }

    suspend fun incrementDemoSeedVersion(): Int {
        var nextVersion = 1
        context.garnewDataStore.edit { prefs ->
            nextVersion = (prefs[Keys.DEMO_SEED_VERSION] ?: 1) + 1
            prefs[Keys.DEMO_SEED_VERSION] = nextVersion
        }
        return nextVersion
    }
}
