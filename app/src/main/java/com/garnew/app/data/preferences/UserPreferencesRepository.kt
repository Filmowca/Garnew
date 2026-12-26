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
import com.garnew.app.domain.model.AlgorithmConfig
import com.garnew.app.domain.model.AppLanguage
import com.garnew.app.domain.model.ColorPaletteId
import com.garnew.app.domain.model.Gender
import com.garnew.app.domain.model.HrZoneConfig
import com.garnew.app.domain.model.HrZoneMethod
import com.garnew.app.domain.model.LocalAiConfig
import com.garnew.app.domain.model.ThemeMode
import com.garnew.app.domain.model.UserProfile
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

private val Context.garnewDataStore: DataStore<Preferences> by preferencesDataStore(name = "garnew_preferences")

data class UserPreferences(
    val profile: UserProfile = UserProfile(),
    val hasApiToken: Boolean = false,
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val colorPalette: ColorPaletteId = ColorPaletteId.DYNAMIC,
    val amoledTrueBlack: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val morningSummaryEnabled: Boolean = true,
    val morningSummaryHour: Int = 7,
    val morningSummaryMinute: Int = 30,
    val healthRadarAlertsEnabled: Boolean = true,
    val lastSyncEpochMs: Long = 0L,
    val lastSyncStatus: String = "",
    val isRecoveryModeActive: Boolean = false,
    val firstInstallEpochMs: Long = 0L,
    val lastSupportPromptEpochMs: Long = 0L,
    val supportPromptShownCount: Int = 0,
    val supportPromptDismissedForever: Boolean = false,
    val hrZoneConfig: HrZoneConfig = HrZoneConfig(),
    val privacyModeEnabled: Boolean = false,
    val healthConnectEnabled: Boolean = false,
    val waterBaseGoalMl: Int = 2200,
    val caffeineHalfLifeHours: Double = 5.0,
    val cycleTrackingEnabled: Boolean = false,
    val cycleTypicalLengthDays: Int = 28,
    val morningReportEnabled: Boolean = true,
    val lastMorningReportDateIso: String = "",
    val algorithmConfig: AlgorithmConfig = AlgorithmConfig(),
    val localAiConfig: LocalAiConfig = LocalAiConfig(),
    val garminWeightGoalKg: Double? = null,
    val hrZonesSyncedFromApi: Boolean = false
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
        val LEGACY_DATA_SOURCE_MODE = stringPreferencesKey("data_source_mode")
        val LEGACY_DEMO_PURGED_V14 = booleanPreferencesKey("legacy_demo_purged_v14")
        val ENCRYPTED_API_TOKEN = stringPreferencesKey("encrypted_api_token")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val COLOR_PALETTE = stringPreferencesKey("color_palette")
        val AMOLED_TRUE_BLACK = booleanPreferencesKey("amoled_true_black")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val MORNING_SUMMARY_ENABLED = booleanPreferencesKey("morning_summary_enabled")
        val MORNING_SUMMARY_HOUR = intPreferencesKey("morning_summary_hour")
        val MORNING_SUMMARY_MINUTE = intPreferencesKey("morning_summary_minute")
        val HEALTH_RADAR_ALERTS_ENABLED = booleanPreferencesKey("health_radar_alerts_enabled")
        val LAST_SYNC_EPOCH_MS = longPreferencesKey("last_sync_epoch_ms")
        val LAST_SYNC_STATUS = stringPreferencesKey("last_sync_status")
        val RECOVERY_MODE_ACTIVE = booleanPreferencesKey("recovery_mode_active")
        val LEGACY_DEMO_SEED_VERSION = intPreferencesKey("demo_seed_version")
        val FIRST_INSTALL_EPOCH_MS = longPreferencesKey("first_install_epoch_ms")
        val LAST_SUPPORT_PROMPT_EPOCH_MS = longPreferencesKey("last_support_prompt_epoch_ms")
        val SUPPORT_PROMPT_SHOWN_COUNT = intPreferencesKey("support_prompt_shown_count")
        val SUPPORT_PROMPT_DISMISSED_FOREVER = booleanPreferencesKey("support_prompt_dismissed_forever")
        val HR_ZONE_METHOD = stringPreferencesKey("hr_zone_method")
        val HR_MAX_BPM = intPreferencesKey("hr_max_bpm")
        val HR_LTHR_BPM = intPreferencesKey("hr_lthr_bpm")
        val HR_CUSTOM_BOUNDS = stringPreferencesKey("hr_custom_bounds")
        val PRIVACY_MODE = booleanPreferencesKey("privacy_mode_enabled")
        val HEALTH_CONNECT_ENABLED = booleanPreferencesKey("health_connect_enabled")
        val WATER_BASE_GOAL_ML = intPreferencesKey("water_base_goal_ml")
        val CAFFEINE_HALF_LIFE_HOURS = doublePreferencesKey("caffeine_half_life_hours")
        val CYCLE_TRACKING_ENABLED = booleanPreferencesKey("cycle_tracking_enabled")
        val CYCLE_TYPICAL_LENGTH_DAYS = intPreferencesKey("cycle_typical_length_days")
        val MORNING_REPORT_ENABLED = booleanPreferencesKey("morning_report_enabled")
        val LAST_MORNING_REPORT_DATE_ISO = stringPreferencesKey("last_morning_report_date_iso")
        val ALGORITHM_CONFIG_JSON = stringPreferencesKey("algorithm_config_json")
        val LOCAL_AI_CONFIG_JSON = stringPreferencesKey("local_ai_config_json")
        val GARMIN_WEIGHT_GOAL_KG = doublePreferencesKey("garmin_weight_goal_kg")
        val HR_ZONES_SYNCED_FROM_API = booleanPreferencesKey("hr_zones_synced_from_api")
    }

    private val algoJson = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    val preferencesFlow: Flow<UserPreferences> = context.garnewDataStore.data.map { prefs ->
        val birthDate = prefs[Keys.BIRTH_DATE_ISO]
            ?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            ?: LocalDate.of(1994, 5, 15)
        val gender = prefs[Keys.GENDER]
            ?.let { runCatching { Gender.valueOf(it) }.getOrNull() }
            ?: Gender.MALE
        val language = prefs[Keys.APP_LANGUAGE]
            ?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() }
            ?: AppLanguage.SYSTEM
        val themeMode = prefs[Keys.THEME_MODE]
            ?.let { runCatching { ThemeMode.valueOf(it) }.getOrNull() }
            ?: ThemeMode.SYSTEM
        val palette = prefs[Keys.COLOR_PALETTE]
            ?.let { runCatching { ColorPaletteId.valueOf(it) }.getOrNull() }
            ?: ColorPaletteId.DYNAMIC

        UserPreferences(
            profile = UserProfile(
                birthDate = birthDate,
                gender = gender,
                sleepGoalHours = prefs[Keys.SLEEP_GOAL_HOURS] ?: 7.5
            ),
            hasApiToken = !prefs[Keys.ENCRYPTED_API_TOKEN].isNullOrBlank(),
            appLanguage = language,
            themeMode = themeMode,
            colorPalette = palette,
            amoledTrueBlack = prefs[Keys.AMOLED_TRUE_BLACK] ?: false,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            morningSummaryEnabled = prefs[Keys.MORNING_SUMMARY_ENABLED] ?: true,
            morningSummaryHour = prefs[Keys.MORNING_SUMMARY_HOUR] ?: 7,
            morningSummaryMinute = prefs[Keys.MORNING_SUMMARY_MINUTE] ?: 30,
            healthRadarAlertsEnabled = prefs[Keys.HEALTH_RADAR_ALERTS_ENABLED] ?: true,
            lastSyncEpochMs = prefs[Keys.LAST_SYNC_EPOCH_MS] ?: 0L,
            lastSyncStatus = prefs[Keys.LAST_SYNC_STATUS].orEmpty(),
            isRecoveryModeActive = prefs[Keys.RECOVERY_MODE_ACTIVE] ?: false,
            firstInstallEpochMs = prefs[Keys.FIRST_INSTALL_EPOCH_MS] ?: 0L,
            lastSupportPromptEpochMs = prefs[Keys.LAST_SUPPORT_PROMPT_EPOCH_MS] ?: 0L,
            supportPromptShownCount = prefs[Keys.SUPPORT_PROMPT_SHOWN_COUNT] ?: 0,
            supportPromptDismissedForever = prefs[Keys.SUPPORT_PROMPT_DISMISSED_FOREVER] ?: false,
            hrZoneConfig = HrZoneConfig(
                method = prefs[Keys.HR_ZONE_METHOD]?.let { runCatching { HrZoneMethod.valueOf(it) }.getOrNull() }
                    ?: HrZoneMethod.HRR_KARVONEN,
                maxHr = (prefs[Keys.HR_MAX_BPM] ?: 188).coerceIn(130, 220),
                lthr = (prefs[Keys.HR_LTHR_BPM] ?: 170).coerceIn(110, 205),
                customUpperBounds = prefs[Keys.HR_CUSTOM_BOUNDS].orEmpty()
                    .split(",")
                    .mapNotNull { it.trim().toIntOrNull() }
            ),
            privacyModeEnabled = prefs[Keys.PRIVACY_MODE] ?: false,
            healthConnectEnabled = prefs[Keys.HEALTH_CONNECT_ENABLED] ?: false,
            waterBaseGoalMl = (prefs[Keys.WATER_BASE_GOAL_ML] ?: 2200).coerceIn(1200, 5000),
            caffeineHalfLifeHours = (prefs[Keys.CAFFEINE_HALF_LIFE_HOURS] ?: 5.0).coerceIn(3.0, 8.0),
            cycleTrackingEnabled = prefs[Keys.CYCLE_TRACKING_ENABLED] ?: false,
            cycleTypicalLengthDays = (prefs[Keys.CYCLE_TYPICAL_LENGTH_DAYS] ?: 28).coerceIn(21, 40),
            morningReportEnabled = prefs[Keys.MORNING_REPORT_ENABLED] ?: true,
            lastMorningReportDateIso = prefs[Keys.LAST_MORNING_REPORT_DATE_ISO].orEmpty(),
            algorithmConfig = prefs[Keys.ALGORITHM_CONFIG_JSON]
                ?.takeIf { it.isNotBlank() }
                ?.let { raw -> runCatching { algoJson.decodeFromString<AlgorithmConfig>(raw).clamped() }.getOrNull() }
                ?: AlgorithmConfig(),
            localAiConfig = prefs[Keys.LOCAL_AI_CONFIG_JSON]
                ?.takeIf { it.isNotBlank() }
                ?.let { raw -> runCatching { algoJson.decodeFromString<LocalAiConfig>(raw).clamped() }.getOrNull() }
                ?: LocalAiConfig(),
            garminWeightGoalKg = prefs[Keys.GARMIN_WEIGHT_GOAL_KG]?.takeIf { it in 25.0..280.0 },
            hrZonesSyncedFromApi = prefs[Keys.HR_ZONES_SYNCED_FROM_API] ?: false
        )
    }

    suspend fun getSnapshot(): UserPreferences = preferencesFlow.first()

    suspend fun ensureFirstInstallTimestamp() {
        context.garnewDataStore.edit { prefs ->
            if ((prefs[Keys.FIRST_INSTALL_EPOCH_MS] ?: 0L) == 0L) {
                prefs[Keys.FIRST_INSTALL_EPOCH_MS] = System.currentTimeMillis()
            }
        }
    }

    suspend fun getDecryptedApiToken(): String {
        val encrypted = context.garnewDataStore.data.first()[Keys.ENCRYPTED_API_TOKEN].orEmpty()
        return ApiTokenSanitizer.sanitize(apiKeyCipher.decrypt(encrypted))
    }

    suspend fun saveApiToken(plainToken: String) {
        val sanitized = ApiTokenSanitizer.sanitize(plainToken)
        val encrypted = if (sanitized.isEmpty()) "" else apiKeyCipher.encrypt(sanitized)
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

    suspend fun updateAppearance(
        themeMode: ThemeMode? = null,
        colorPalette: ColorPaletteId? = null,
        amoledTrueBlack: Boolean? = null,
        appLanguage: AppLanguage? = null
    ) {
        context.garnewDataStore.edit { prefs ->
            themeMode?.let { prefs[Keys.THEME_MODE] = it.name }
            colorPalette?.let { prefs[Keys.COLOR_PALETTE] = it.name }
            amoledTrueBlack?.let { prefs[Keys.AMOLED_TRUE_BLACK] = it }
            appLanguage?.let { prefs[Keys.APP_LANGUAGE] = it.name }
        }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.garnewDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_COMPLETED] = completed
        }
    }

    /**
     * One-time migration on upgrade to API-only v1.4.0:
     * Removes legacy `data_source_mode` / `demo_seed_version` keys and returns true
     * if the device previously had Demo mode active (so repository wipes all demo data cleanly).
     */
    suspend fun consumeLegacyDemoModePurgeFlag(): Boolean {
        var wasDemo = false
        context.garnewDataStore.edit { prefs ->
            if (prefs[Keys.LEGACY_DEMO_PURGED_V14] == true) return@edit
            val legacyMode = prefs[Keys.LEGACY_DATA_SOURCE_MODE]
            wasDemo = legacyMode == "DEMO" || (legacyMode == null && prefs[Keys.ONBOARDING_COMPLETED] == true && prefs[Keys.ENCRYPTED_API_TOKEN].isNullOrBlank())
            prefs.remove(Keys.LEGACY_DATA_SOURCE_MODE)
            prefs.remove(Keys.LEGACY_DEMO_SEED_VERSION)
            prefs[Keys.LEGACY_DEMO_PURGED_V14] = true
        }
        return wasDemo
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

    suspend fun updateSyncStatus(epochMs: Long, status: String) {
        context.garnewDataStore.edit { prefs ->
            prefs[Keys.LAST_SYNC_EPOCH_MS] = epochMs
            prefs[Keys.LAST_SYNC_STATUS] = status
        }
    }

    suspend fun setRecoveryMode(active: Boolean) {
        context.garnewDataStore.edit { prefs ->
            prefs[Keys.RECOVERY_MODE_ACTIVE] = active
        }
    }

    suspend fun recordSupportPromptDismissed(dontShowAgain: Boolean) {
        context.garnewDataStore.edit { prefs ->
            prefs[Keys.LAST_SUPPORT_PROMPT_EPOCH_MS] = System.currentTimeMillis()
            prefs[Keys.SUPPORT_PROMPT_SHOWN_COUNT] = (prefs[Keys.SUPPORT_PROMPT_SHOWN_COUNT] ?: 0) + 1
            if (dontShowAgain) {
                prefs[Keys.SUPPORT_PROMPT_DISMISSED_FOREVER] = true
            }
        }
    }

    suspend fun restoreSupportPromptPreference(
        dismissedForever: Boolean,
        shownCount: Int,
        lastShownEpochMs: Long
    ) {
        context.garnewDataStore.edit { prefs ->
            prefs[Keys.SUPPORT_PROMPT_DISMISSED_FOREVER] = dismissedForever
            prefs[Keys.SUPPORT_PROMPT_SHOWN_COUNT] = shownCount.coerceAtLeast(0)
            prefs[Keys.LAST_SUPPORT_PROMPT_EPOCH_MS] = lastShownEpochMs.coerceAtLeast(0L)
        }
    }

    suspend fun updateHrZoneConfig(config: HrZoneConfig, syncedFromApi: Boolean = false) {
        context.garnewDataStore.edit { prefs ->
            prefs[Keys.HR_ZONE_METHOD] = config.method.name
            prefs[Keys.HR_MAX_BPM] = config.maxHr.coerceIn(130, 220)
            prefs[Keys.HR_LTHR_BPM] = config.lthr.coerceIn(110, 205)
            prefs[Keys.HR_CUSTOM_BOUNDS] = config.customUpperBounds.joinToString(",")
            prefs[Keys.HR_ZONES_SYNCED_FROM_API] = syncedFromApi
        }
    }

    suspend fun setGarminWeightGoalKg(goalKg: Double?) {
        context.garnewDataStore.edit { prefs ->
            if (goalKg != null && goalKg in 25.0..280.0) {
                prefs[Keys.GARMIN_WEIGHT_GOAL_KG] = goalKg
            } else {
                prefs.remove(Keys.GARMIN_WEIGHT_GOAL_KG)
            }
        }
    }

    suspend fun setPrivacyMode(enabled: Boolean) {
        context.garnewDataStore.edit { prefs ->
            prefs[Keys.PRIVACY_MODE] = enabled
        }
    }

    suspend fun setHealthConnectEnabled(enabled: Boolean) {
        context.garnewDataStore.edit { prefs ->
            prefs[Keys.HEALTH_CONNECT_ENABLED] = enabled
        }
    }

    suspend fun updateWellnessPreferences(
        waterBaseGoalMl: Int? = null,
        caffeineHalfLifeHours: Double? = null,
        cycleTrackingEnabled: Boolean? = null,
        cycleTypicalLengthDays: Int? = null
    ) {
        context.garnewDataStore.edit { prefs ->
            waterBaseGoalMl?.let { prefs[Keys.WATER_BASE_GOAL_ML] = it.coerceIn(1200, 5000) }
            caffeineHalfLifeHours?.let { prefs[Keys.CAFFEINE_HALF_LIFE_HOURS] = it.coerceIn(3.0, 8.0) }
            cycleTrackingEnabled?.let { prefs[Keys.CYCLE_TRACKING_ENABLED] = it }
            cycleTypicalLengthDays?.let { prefs[Keys.CYCLE_TYPICAL_LENGTH_DAYS] = it.coerceIn(21, 40) }
        }
    }

    suspend fun setMorningReportEnabled(enabled: Boolean) {
        context.garnewDataStore.edit { prefs ->
            prefs[Keys.MORNING_REPORT_ENABLED] = enabled
        }
    }

    suspend fun markMorningReportSeen(dateIso: String) {
        context.garnewDataStore.edit { prefs ->
            prefs[Keys.LAST_MORNING_REPORT_DATE_ISO] = dateIso
        }
    }

    suspend fun updateAlgorithmConfig(config: AlgorithmConfig) {
        val safe = config.clamped()
        context.garnewDataStore.edit { prefs ->
            prefs[Keys.ALGORITHM_CONFIG_JSON] = algoJson.encodeToString(safe)
        }
    }

    suspend fun resetAlgorithmConfig() {
        context.garnewDataStore.edit { prefs ->
            prefs.remove(Keys.ALGORITHM_CONFIG_JSON)
        }
    }

    suspend fun updateLocalAiConfig(config: LocalAiConfig) {
        val safe = config.clamped()
        context.garnewDataStore.edit { prefs ->
            prefs[Keys.LOCAL_AI_CONFIG_JSON] = algoJson.encodeToString(safe)
        }
    }
}
