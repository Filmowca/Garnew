package com.garnew.app.data.remote

import com.garnew.app.data.preferences.ApiKeyCipher
import com.garnew.app.data.preferences.ApiTokenSanitizer
import com.garnew.app.domain.text.CanonicalTags
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import javax.crypto.KeyGenerator

class GarminPersonalApiTest {

    @Test
    fun sanitizerTrimsNewlinesQuotesAndAccidentalPrefixes() {
        val raw1 = "  \n\r  ApiKey   GCDC_abc123XYZ+/==_9876  \r\n "
        assertEquals("GCDC_abc123XYZ+/==_9876", ApiTokenSanitizer.sanitize(raw1))

        val raw2 = "Authorization: Bearer Bearer \"GCDC_myKey_001\""
        assertEquals("GCDC_myKey_001", ApiTokenSanitizer.sanitize(raw2))

        val raw3 = "ApiKey ApiKey 'GCDC_nested_99'"
        assertEquals("GCDC_nested_99", ApiTokenSanitizer.sanitize(raw3))
    }

    @Test
    fun maskForDiagnosticsNeverExposesFullToken() {
        val secret = "GCDC_9f8e7d6c5b4a3210_SUPER_SECRET_TOKEN_XYZ9"
        val masked = ApiTokenSanitizer.maskForDiagnostics(secret)
        assertFalse("Masked output must never contain full secret", masked.contains(secret))
        assertFalse("Masked output must not leak middle chars", masked.contains("SUPER_SECRET"))
        assertTrue(masked.contains("len=${secret.length}"))
        assertTrue(masked.contains("GCDC...XYZ9"))
    }

    @Test
    fun apiKeyCipherFullEncryptDecryptRoundTripPreservesBase64AndUtf8() {
        val keyGen = KeyGenerator.getInstance("AES").apply { init(256) }
        val secretKey = keyGen.generateKey()
        val cipher = ApiKeyCipher()

        val original = "GCDC_AbCdEf0123456789+/=_Token-UTF8-żółć=="
        val dirtyInput = "  ApiKey $original\r\n"

        val encrypted1 = cipher.encryptWithKey(dirtyInput, secretKey)
        val encrypted2 = cipher.encryptWithKey(dirtyInput, secretKey)

        assertTrue("Ciphertext must not be empty", encrypted1.isNotBlank())
        assertTrue("Ciphertext must contain IV separator", encrypted1.contains(":"))
        assertNotEquals("Each encryption must use a fresh random IV", encrypted1, encrypted2)
        assertFalse("Ciphertext must not contain plaintext", encrypted1.contains(original))

        val decrypted = cipher.decryptWithKey(encrypted1, secretKey)
        assertEquals(original, decrypted)
    }

    @Test
    fun extractJwtTokenHandlesPlainTextAndJsonWrappers() {
        val sampleJwt = "eyJhbGciOiJSUzI1NiIsInR5cCI6IkpXVCJ9.eyJzdWIiOiIxMjM0NTY3ODkwIn0.signature_part_xyz"
        assertEquals(sampleJwt, GarminDtoMapper.extractJwtToken("  $sampleJwt \n"))
        assertEquals(sampleJwt, GarminDtoMapper.extractJwtToken("\"$sampleJwt\""))
        assertEquals(sampleJwt, GarminDtoMapper.extractJwtToken("""{"access_token":"$sampleJwt","expires_in":86400}"""))
        assertTrue(ApiTokenSanitizer.looksLikeJwt(sampleJwt))
        assertFalse(ApiTokenSanitizer.looksLikeJwt("GCDC_personal_key_1234567890"))
    }

    @Test
    fun parsesOfficialPersonalApiNestedJsonResponsesWithUnknownFields() {
        val dailyV2Json = """
            {
              "data": [
                {
                  "calendarDate": "2026-12-24",
                  "unknownFutureField": {"nested": true},
                  "movement": { "steps": { "value": 9840 } },
                  "heartRate": { "restingValue": 52, "maxValue": 150 },
                  "stress": { "avgLevel": 26 },
                  "bodyBattery": { "minValue": 24, "maxValue": 91, "chargedValue": 67 },
                  "intensityMinutes": { "moderate": 35, "vigorous": 15 },
                  "respiration": { "avgValue": 14.2 }
                }
              ]
            }
        """.trimIndent()

        val sleepJson = """
            {
              "dailySleepDto": [
                {
                  "calendarDate": "2026-12-24",
                  "sleepTimeSeconds": 28200,
                  "deepSleepSeconds": 5700,
                  "remSleepSeconds": 6300,
                  "lightSleepSeconds": 16200,
                  "awakeSleepSeconds": 900,
                  "avgSleepStress": 14.0,
                  "spo2Estimation": { "average": 97.2 },
                  "respirationEstimation": { "average": 13.6 }
                }
              ]
            }
        """.trimIndent()

        val hrvJson = """
            {
              "hrvSummaries": [
                {
                  "calendarDate": "2026-12-24",
                  "weeklyAvg": 64,
                  "lastNightAvg": 68,
                  "status": "BALANCED"
                }
              ]
            }
        """.trimIndent()

        val activitiesJson = """
            [
              {
                "activityId": 9876543210,
                "activityName": "Morning Park Run",
                "activityType": { "typeId": 1, "typeKey": "running" },
                "startTimeLocal": "2026-12-24 07:30:00",
                "distance": 6250.5,
                "duration": 1980.0,
                "averageHR": 148.0,
                "calories": 420.0,
                "activityTrainingLoad": 78.4
              }
            ]
        """.trimIndent()

        val dailies = GarminDtoMapper.parseDailySummariesJson(dailyV2Json)
        val sleeps = GarminDtoMapper.parseSleepSummariesJson(sleepJson)
        val hrvs = GarminDtoMapper.parseHrvSummariesJson(hrvJson)
        val acts = GarminDtoMapper.parseActivitiesJson(activitiesJson)

        val merged = GarminDtoMapper.mergeToDailyEntities(dailies, sleeps, hrvs)
        assertEquals(1, merged.size)
        val day = merged.first()
        assertEquals("2026-12-24", day.dateIso)
        assertEquals(9840, day.steps)
        assertEquals(52, day.rhr)
        assertEquals(68.0, day.hrv, 0.01)
        assertEquals(470, day.sleepDurationMin)
        assertEquals(95, day.deepSleepMin)
        assertEquals(105, day.remSleepMin)
        assertEquals(91, day.bodyBatteryMax)
        assertEquals(35, day.intensityMinutesModerate)
        assertEquals(15, day.intensityMinutesVigorous)
        assertEquals(97.2, day.spo2, 0.01)

        assertEquals(1, acts.size)
        val actEntity = GarminDtoMapper.mapActivity(acts.first())
        assertEquals("9876543210", actEntity.id)
        assertEquals("Morning Park Run", actEntity.name)
        assertEquals(CanonicalTags.ACT_TYPE_RUNNING, actEntity.type)
        assertEquals(33, actEntity.durationMin)
        assertEquals(6250.5, actEntity.distanceMeters, 0.1)
        assertEquals(148, actEntity.avgHr)
        assertEquals(78, actEntity.trainingLoad)
    }
}
