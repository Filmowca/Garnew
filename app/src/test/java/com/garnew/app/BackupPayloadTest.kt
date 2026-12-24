package com.garnew.app

import com.garnew.app.data.backup.BackupActivity
import com.garnew.app.data.backup.BackupGearItem
import com.garnew.app.data.backup.GarnewBackupPayload
import com.garnew.app.domain.model.HrZoneMethod
import com.garnew.app.domain.text.CanonicalTags
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupPayloadTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        prettyPrint = true
    }

    @Test
    fun backupPayload_roundTripsGearHrConfigAndNeverContainsApiToken() {
        val payload = GarnewBackupPayload(
            schemaVersion = 1,
            exportedAtIso = "2026-04-20T08:00:00Z",
            profileBirthDateIso = "1994-05-15",
            profileGender = "MALE",
            profileSleepGoalHours = 7.5,
            hrZoneMethod = HrZoneMethod.PERCENT_LTHR.name,
            hrMaxBpm = 192,
            hrLthrBpm = 172,
            supportPromptDismissedForever = true,
            dailyMetrics = emptyList(),
            activities = listOf(
                BackupActivity(
                    id = "a1",
                    dateIso = "2026-04-19",
                    name = "Park Run",
                    type = CanonicalTags.ACT_TYPE_RUNNING,
                    durationMin = 30,
                    distanceMeters = 5200.0,
                    avgHr = 148,
                    calories = 380,
                    trainingLoad = 78,
                    rpe = 6,
                    feeling = 4,
                    gearId = "g1",
                    source = "GPX"
                )
            ),
            journalEntries = emptyList(),
            customTags = emptyList(),
            illnessEpisodes = emptyList(),
            gearItems = listOf(
                BackupGearItem(
                    id = "g1",
                    name = "Daily Trainers",
                    category = "SHOES",
                    defaultActivityType = CanonicalTags.ACT_TYPE_RUNNING,
                    maxDistanceKm = 600.0,
                    initialDistanceKm = 120.0
                )
            )
        )

        val encoded = json.encodeToString(payload)
        // Security check: backup schema must never contain an API token key
        assertFalse(encoded.contains("apiToken", ignoreCase = true))
        assertFalse(encoded.contains("personalApi", ignoreCase = true))

        val decoded = json.decodeFromString<GarnewBackupPayload>(encoded)
        assertEquals(1, decoded.schemaVersion)
        assertEquals(HrZoneMethod.PERCENT_LTHR.name, decoded.hrZoneMethod)
        assertEquals(172, decoded.hrLthrBpm)
        assertTrue(decoded.supportPromptDismissedForever)
        assertEquals(1, decoded.gearItems.size)
        assertEquals("Daily Trainers", decoded.gearItems.first().name)
        assertEquals(6, decoded.activities.first().rpe)
        assertEquals("GPX", decoded.activities.first().source)
    }
}
