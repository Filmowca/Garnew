package com.garnew.app.domain.engine

import com.garnew.app.domain.model.BaselineSnapshot
import com.garnew.app.domain.model.HealthRadarLevel
import com.garnew.app.domain.model.HealthRadarResult
import com.garnew.app.domain.model.RadarParameterCheck
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Silnik Radaru Zdrowia i Trybu Regeneracji / Choroby (HealthRadarEngine).
 *
 * Analizuje 5 nocnych wskaźników względem 30-dniowej bazy użytkownika:
 *  - HRV (spadek to obciążenie: z < -1.0 uwaga, z < -1.5 silny sygnał)
 *  - RHR (wzrost to obciążenie: z > +1.0 uwaga, z > +1.5 silny sygnał)
 *  - Częstość oddechów (wzrost: z > +1.1 uwaga, z > +1.6 silny sygnał)
 *  - Stres w nocy (wzrost: z > +1.1 uwaga, z > +1.7 silny sygnał)
 *  - SpO2 (spadek: z < -1.3 uwaga, z < -2.0 silny sygnał)
 *
 * Klasyfikacja:
 *  - ALERT (🔴): co najmniej 2 kluczowe wskaźniki mocno odchylone (albo 3+ ogółem odchylone, w tym min. 1 mocno)
 *  - CAUTION (🟡): 1–2 parametry odchylone
 *  - NORMAL (🟢): wszystkie parametry w bezpiecznym paśmie osobistej normy
 */
@Singleton
class HealthRadarEngine @Inject constructor() {

    fun evaluate(
        baseline: BaselineSnapshot,
        isRecoveryModeActive: Boolean
    ): HealthRadarResult {
        val checks = listOf(
            checkLowerIsWorse(
                metric = baseline.hrv,
                warnThresholdZ = -1.0,
                severeThresholdZ = -1.5,
                normalNote = "HRV mieści się w Twoim typowym zakresie regeneracji.",
                warnNote = "HRV spadło poniżej normy — układ nerwowy pracuje pod większym obciążeniem.",
                severeNote = "Wyraźny spadek HRV względem bazy. Częsty wczesny sygnał przeciążenia lub infekcji."
            ),
            checkHigherIsWorse(
                metric = baseline.rhr,
                warnThresholdZ = 1.0,
                severeThresholdZ = 1.5,
                normalNote = "Tętno spoczynkowe pozostaje spokojne i stabilne.",
                warnNote = "Tętno spoczynkowe jest nieco wyższe niż zwykle.",
                severeNote = "Znacznie podwyższone tętno spoczynkowe — serce wykonuje większą pracę w spoczynku."
            ),
            checkHigherIsWorse(
                metric = baseline.respirationRate,
                warnThresholdZ = 1.1,
                severeThresholdZ = 1.6,
                normalNote = "Częstość oddechów w nocy jest w Twojej osobistej normie.",
                warnNote = "Nieco szybszy oddech w nocy niż zazwyczaj.",
                severeNote = "Wyraźnie przyspieszony oddech nocny — warto zwrócić uwagę na samopoczucie."
            ),
            checkHigherIsWorse(
                metric = baseline.nightStress,
                warnThresholdZ = 1.1,
                severeThresholdZ = 1.7,
                normalNote = "Nocny stres był niski i sprzyjał regeneracji.",
                warnNote = "Podwyższony stres nocny — regeneracja była płytsza niż zwykle.",
                severeNote = "Wysoki poziom stresu fizjologicznego w nocy wyraźnie ograniczył odpoczynek."
            ),
            checkLowerIsWorse(
                metric = baseline.spo2,
                warnThresholdZ = -1.3,
                severeThresholdZ = -2.0,
                normalNote = "Saturacja nocna (SpO2) jest w pełni prawidłowa.",
                warnNote = "Saturacja SpO2 nieznacznie niższa od Twojej typowej średniej.",
                severeNote = "Wyraźniejszy spadek nocnego SpO2 względem Twojej osobistej bazy."
            )
        )

        val flaggedCount = checks.count { it.isFlagged }
        val severeCount = checks.count { it.isSevere }

        val level = when {
            severeCount >= 2 || (flaggedCount >= 3 && severeCount >= 1) -> HealthRadarLevel.ALERT
            flaggedCount >= 1 -> HealthRadarLevel.CAUTION
            else -> HealthRadarLevel.NORMAL
        }

        val flaggedNames = checks.filter { it.isFlagged }.map { shortName(it.metric.key) }

        val headline = when {
            isRecoveryModeActive -> "Tryb Regeneracji jest aktywny"
            level == HealthRadarLevel.ALERT -> "Wykryto wyraźne odchylenie parametrów"
            level == HealthRadarLevel.CAUTION -> "Organizm sygnalizuje lekkie obciążenie"
            else -> "Wszystkie parametry nocne w normie"
        }

        val summary = when {
            isRecoveryModeActive -> "Twoje cele kroków i aktywności są tymczasowo zawieszone. Daj organizmowi spokojnie wrócić do bazy."
            level == HealthRadarLevel.ALERT -> "Poza Twoją normą znalazły się: ${flaggedNames.joinToString(", ")}. " +
                "To częsty sygnał rozwijającej się infekcji, dużego stresu lub mocnego przemęczenia. Zaznacz, jak się czujesz."
            level == HealthRadarLevel.CAUTION -> "Lekko odchylone względem bazy: ${flaggedNames.joinToString(", ")}. " +
                "Rozważ spokojniejszy dzień i wcześniejsze pójście spać."
            else -> "HRV, tętno spoczynkowe, oddech, stres nocny i SpO2 mieszczą się w Twoim zdrowym paśmie z ostatnich 30 dni."
        }

        val recoveryTips = listOf(
            "Pij regularnie wodę, ciepłą herbatę lub elektrolity — nawodnienie wspiera obniżenie tętna spoczynkowego.",
            "Postaw na wcześniejszy sen i krótką drzemkę w ciągu dnia, jeśli czujesz spadek sił.",
            "Obserwuj tętno spoczynkowe i HRV przez kolejne 2 dni — powrót do normy to dobry znak wyjścia z obciążenia.",
            "Zrezygnuj dziś z ciężkiego treningu; jeśli dobrze się czujesz, wystarczy krótki, spokojny spacer."
        )

        return HealthRadarResult(
            level = level,
            headlinePl = headline,
            summaryPl = summary,
            checks = checks,
            flaggedCount = flaggedCount,
            severeCount = severeCount,
            isRecoveryModeActive = isRecoveryModeActive,
            recoveryTipsPl = recoveryTips,
            medicalDisclaimerPl = "Wskazówka informacyjna: Garnew analizuje trendy z zegarka i nie zastępuje konsultacji lekarskiej ani diagnozy medycznej."
        )
    }

    private fun checkLowerIsWorse(
        metric: com.garnew.app.domain.model.BaselineMetric,
        warnThresholdZ: Double,
        severeThresholdZ: Double,
        normalNote: String,
        warnNote: String,
        severeNote: String
    ): RadarParameterCheck {
        val isSevere = metric.zScore <= severeThresholdZ
        val isFlagged = metric.zScore <= warnThresholdZ
        val note = when {
            isSevere -> severeNote
            isFlagged -> warnNote
            else -> normalNote
        }
        return RadarParameterCheck(metric, isFlagged, isSevere, note)
    }

    private fun checkHigherIsWorse(
        metric: com.garnew.app.domain.model.BaselineMetric,
        warnThresholdZ: Double,
        severeThresholdZ: Double,
        normalNote: String,
        warnNote: String,
        severeNote: String
    ): RadarParameterCheck {
        val isSevere = metric.zScore >= severeThresholdZ
        val isFlagged = metric.zScore >= warnThresholdZ
        val note = when {
            isSevere -> severeNote
            isFlagged -> warnNote
            else -> normalNote
        }
        return RadarParameterCheck(metric, isFlagged, isSevere, note)
    }

    private fun shortName(key: String): String = when (key) {
        "hrv" -> "HRV"
        "rhr" -> "RHR"
        "respiration" -> "oddech"
        "nightStress" -> "stres nocny"
        "spo2" -> "SpO2"
        else -> key
    }
}
