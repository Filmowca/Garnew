package com.garnew.app.domain.text

import com.garnew.app.domain.model.HealthRadarLevel
import java.util.Locale

/**
 * Canonical IDs for built-in default tags, activities, and demo notes so that switching
 * between English and Polish dynamically translates all built-in entries while preserving
 * user-authored custom tags and notes verbatim.
 */
object CanonicalTags {
    const val HABIT_LATE_DINNER = "habit_late_dinner"
    const val HABIT_COFFEE_15 = "habit_coffee_15"
    const val HABIT_ALCOHOL = "habit_alcohol"
    const val HABIT_WALK = "habit_walk"
    const val HABIT_WORKOUT = "habit_workout"
    const val HABIT_MAGNESIUM = "habit_magnesium"
    const val HABIT_SCREEN_BED = "habit_screen_bed"
    const val HABIT_HIGH_STRESS = "habit_high_stress"
    const val HABIT_LATE_CAFFEINE = "habit_late_caffeine"
    const val HABIT_BREATHING = "habit_breathing"

    const val SYM_SORE_THROAT = "sym_sore_throat"
    const val SYM_COLD = "sym_cold"
    const val SYM_FEVER = "sym_fever"
    const val SYM_ALLERGY = "sym_allergy"
    const val SYM_STRESS_FATIGUE = "sym_stress_fatigue"
    const val SYM_HANGOVER = "sym_hangover"
    const val SYM_MUSCLE_ACHE = "sym_muscle_ache"
    const val SYM_HEADACHE = "sym_headache"

    // Demo note & activity keys (stored as @key in Room for seamless EN/PL translation)
    const val DEMO_ACT_RUN = "@demo_act_run"
    const val DEMO_ACT_BIKE = "@demo_act_bike"
    const val DEMO_ACT_STRENGTH = "@demo_act_strength"
    const val DEMO_ACT_MORNING_WALK = "@demo_act_morning_walk"
    const val DEMO_ACT_RECOVERY_WALK = "@demo_act_recovery_walk"
    const val DEMO_GEAR_SHOES = "@demo_gear_shoes"
    const val DEMO_GEAR_BIKE = "@demo_gear_bike"
    const val DEMO_SUPP_MAGNESIUM = "@demo_supp_magnesium"
    const val DEMO_SUPP_VITD3 = "@demo_supp_vitd3"
    const val DEMO_SUPP_CREATINE = "@demo_supp_creatine"
    const val ACT_TYPE_RUNNING = "@act_type_running"
    const val ACT_TYPE_WALKING = "@act_type_walking"
    const val ACT_TYPE_CYCLING = "@act_type_cycling"
    const val ACT_TYPE_STRENGTH = "@act_type_strength"
    const val ACT_TYPE_SWIMMING = "@act_type_swimming"
    const val ACT_TYPE_YOGA = "@act_type_yoga"
    const val DEMO_NOTE_ILLNESS_1 = "@demo_note_illness_1"
    const val DEMO_NOTE_ILLNESS_2 = "@demo_note_illness_2"
    const val DEMO_NOTE_STRESS = "@demo_note_stress"
    const val DEMO_EP_1_NOTE = "@demo_ep_1_note"
    const val DEMO_EP_2_NOTE = "@demo_ep_2_note"

    val INFECTION_SYMPTOM_IDS: Set<String> = setOf(SYM_SORE_THROAT, SYM_COLD, SYM_FEVER)

    /** Normalizes legacy Polish/English built-in labels to canonical IDs for seamless migration. */
    fun canonicalize(raw: String): String = when (raw.trim().lowercase()) {
        HABIT_LATE_DINNER, "późna kolacja", "late dinner" -> HABIT_LATE_DINNER
        HABIT_COFFEE_15, "kawa po 15:00", "coffee after 3 pm" -> HABIT_COFFEE_15
        HABIT_ALCOHOL, "alkohol", "alcohol" -> HABIT_ALCOHOL
        HABIT_WALK, "spacer", "walk" -> HABIT_WALK
        HABIT_WORKOUT, "trening", "workout" -> HABIT_WORKOUT
        HABIT_MAGNESIUM, "magnez / suplementy", "magnesium / supplements" -> HABIT_MAGNESIUM
        HABIT_SCREEN_BED, "ekran przed snem", "screen before bed" -> HABIT_SCREEN_BED
        HABIT_HIGH_STRESS, "dużo stresu", "high stress" -> HABIT_HIGH_STRESS
        SYM_SORE_THROAT, "ból gardła", "sore throat" -> SYM_SORE_THROAT
        SYM_COLD, "katar / infekcja", "cold / infection" -> SYM_COLD
        SYM_FEVER, "gorączka", "fever" -> SYM_FEVER
        SYM_ALLERGY, "alergia", "allergy" -> SYM_ALLERGY
        SYM_STRESS_FATIGUE, "stres / przemęczenie", "stress / fatigue" -> SYM_STRESS_FATIGUE
        SYM_HANGOVER, "alkohol / kac", "alcohol / hangover" -> SYM_HANGOVER
        SYM_MUSCLE_ACHE, "ból mięśni", "muscle soreness" -> SYM_MUSCLE_ACHE
        SYM_HEADACHE, "ból głowy", "headache" -> SYM_HEADACHE
        else -> raw.trim()
    }

    fun looksLikeInfection(rawOrId: String): Boolean {
        val canon = canonicalize(rawOrId)
        if (canon in INFECTION_SYMPTOM_IDS) return true
        val lower = rawOrId.lowercase()
        return lower.contains("infekc") || lower.contains("infect") ||
            lower.contains("gardł") || lower.contains("throat") ||
            lower.contains("gorączk") || lower.contains("fever") ||
            lower.contains("cold")
    }
}

/**
 * Pure-Kotlin abstraction over Android string resources so domain engines stay 100%
 * framework-free and unit-testable while emitting fully localized English & Polish text.
 */
interface GarnewTextProvider {
    fun currentLocale(): Locale
    fun isPolish(): Boolean = currentLocale().language.equals("pl", ignoreCase = true)

    fun resolveTagLabel(idOrLabel: String): String
    fun resolveDynamicText(raw: String): String

    // Baseline
    fun metricLabel(key: String): String
    fun metricShortName(key: String): String
    fun metricUnit(key: String): String
    fun statusInNorm(): String

    // Readiness, Movement & Sleep Debt
    fun readinessLabel(isRecovery: Boolean, score: Int): String
    fun movementSuspended(): Pair<String, String>
    fun movementLight(): Pair<String, String>
    fun movementModerate(): Pair<String, String>
    fun movementActive(): Pair<String, String>
    fun sleepDebtDefault(): String
    fun sleepDebtHigh(debtText: String, bedtime: String): String
    fun sleepDebtMild(debtText: String, bedtime: String): String
    fun sleepDebtNone(bedtime: String): String

    // Fitness Age
    fun agingPaceLabel(pace: Double, formattedPace: String): String
    fun formatYearsDelta(delta: Double): String
    fun pillarRhr(avgRhr: Int, targetRhr: Int): Triple<String, String, String>
    fun pillarRhrTip(): String
    fun pillarHrv(avgHrv: Int, expectedHrv: Int): Triple<String, String, String>
    fun pillarHrvTip(): String
    fun pillarSleep(avgSleepText: String, sdMin: Int, goalText: String): Triple<String, String, String>
    fun pillarSleepTip(): String
    fun pillarSteps(avgStepsFormatted: String): Triple<String, String, String>
    fun pillarStepsTip(): String
    fun pillarIntensity(weeklyMin: Int): Triple<String, String, String>
    fun pillarIntensityTip(): String

    // Health Radar
    fun radarLevelTitle(level: HealthRadarLevel): String
    fun radarHeadline(level: HealthRadarLevel, isRecovery: Boolean): String
    fun radarSummary(level: HealthRadarLevel, isRecovery: Boolean, flaggedNames: String): String
    fun radarParamNote(key: String, isFlagged: Boolean, isSevere: Boolean): String
    fun recoveryTips(): List<String>
    fun medicalDisclaimer(): String

    // Habit Correlations
    fun corrPrimaryReadiness(signedPct: String): String
    fun corrSecondaryHrv(signedPct: String): String
    fun corrSecondaryDeep(signedMin: String): String
    fun corrSecondaryRhr(signedBpm: String): String
    fun corrDeepClause(signedMin: String): String
    fun corrSummary(tag: String, isPositive: Boolean, absReadiness: Int, absHrv: Int, deepClause: String): String
    fun earlySymptomObservation(symptom: String, hrvTxt: String, rhrTxt: String, occurrences: Int): String

    // Daily & Trend Insights + Watch Notification
    fun greetingForHour(hour: Int): String
    fun dailyShortCaption(level: HealthRadarLevel, isRecovery: Boolean, score: Int): String
    fun dailyHeadline(level: HealthRadarLevel, isRecovery: Boolean, score: Int): String
    fun dailySentencesRecovery(hrv: Int, rhr: Int): List<String>
    fun dailySentencesAlert(hrvDelta: String, rhrDelta: String): List<String>
    fun dailySentencesCaution(score: Int, moveHeadline: String): List<String>
    fun dailySentencesHigh(hrv: Int, moveHeadline: String): List<String>
    fun dailySentencesSteady(score: Int, moveHeadline: String): List<String>
    fun bedtimeShort(bedtime: String): String
    fun bedtimeAdvice(bedtime: String, debtText: String?): String
    fun widgetMotto(level: HealthRadarLevel, isRecovery: Boolean, score: Int): String

    fun trendNoData(): List<String>
    fun trendSleepShortCaption(hasDebt: Boolean, onTarget: Boolean): String
    fun trendSleepDebt(avgSleep: String, deepPct: Int, debtText: String): String
    fun trendSleepGood(days: Int, avgSleep: String, deepPct: Int): String
    fun trendSleepShort(avgSleep: String, missingMin: Int): String
    fun trendHeartShortCaption(isStrain: Boolean, isStrong: Boolean): String
    fun trendHeartStrain(lastHrv: Int, lastRhr: Int, avgHrv: Int): String
    fun trendHeartStrong(lastHrv: Int, avgHrv: Int, avgRhr: Int): String
    fun trendHeartSteady(days: Int, avgHrv: Int, avgRhr: Int): String
    fun trendStressShortCaption(isHigh: Boolean): String
    fun trendStressHigh(avgStress: Int, avgBb: Int): String
    fun trendStressGood(avgBb: Int, avgStress: Int): String
    fun trendActivityShortCaption(meetsGoal: Boolean): String
    fun trendActivitySummary(days: Int, avgSteps: String, weeklyIntensity: Int, count: Int, meetsGoal: Boolean): String

    fun watchNotificationTitle(score: Int, emoji: String, ageText: String): String
    fun watchNotificationBody(level: HealthRadarLevel, isRecovery: Boolean, moveHeadline: String, bedtime: String): String

    // Sport / What Today
    fun whatTodayShort(level: String): String
    fun whatTodayDetail(level: String): String
}

/**
 * Pure-Kotlin English default implementation used in JVM unit tests without Android Context.
 */
class DefaultEnglishTextProvider : GarnewTextProvider {
    override fun currentLocale(): Locale = Locale.ENGLISH

    override fun resolveTagLabel(idOrLabel: String): String = when (CanonicalTags.canonicalize(idOrLabel)) {
        CanonicalTags.HABIT_LATE_DINNER -> "Late dinner"
        CanonicalTags.HABIT_COFFEE_15 -> "Coffee after 3 PM"
        CanonicalTags.HABIT_ALCOHOL -> "Alcohol"
        CanonicalTags.HABIT_WALK -> "Walk"
        CanonicalTags.HABIT_WORKOUT -> "Workout"
        CanonicalTags.HABIT_MAGNESIUM -> "Magnesium / Supplements"
        CanonicalTags.HABIT_SCREEN_BED -> "Screen before bed"
        CanonicalTags.HABIT_HIGH_STRESS -> "High stress"
        CanonicalTags.HABIT_LATE_CAFFEINE -> "High bedtime caffeine"
        CanonicalTags.HABIT_BREATHING -> "Breathing session"
        CanonicalTags.SYM_SORE_THROAT -> "Sore throat"
        CanonicalTags.SYM_COLD -> "Cold / Infection"
        CanonicalTags.SYM_FEVER -> "Fever"
        CanonicalTags.SYM_ALLERGY -> "Allergy"
        CanonicalTags.SYM_STRESS_FATIGUE -> "Stress / Fatigue"
        CanonicalTags.SYM_HANGOVER -> "Alcohol / Hangover"
        CanonicalTags.SYM_MUSCLE_ACHE -> "Muscle soreness"
        CanonicalTags.SYM_HEADACHE -> "Headache"
        else -> idOrLabel
    }

    override fun resolveDynamicText(raw: String): String = raw

    override fun metricLabel(key: String): String = when (key) {
        "hrv" -> "Heart Rate Variability (HRV)"
        "rhr" -> "Resting Heart Rate (RHR)"
        "respiration" -> "Respiration Rate"
        "sleep" -> "Sleep Duration"
        "nightStress" -> "Overnight Stress"
        "spo2" -> "Blood Oxygen (SpO2)"
        "steps" -> "Daily Steps"
        else -> key
    }

    override fun metricShortName(key: String): String = when (key) {
        "hrv" -> "HRV"
        "rhr" -> "RHR"
        "respiration" -> "respiration"
        "nightStress" -> "overnight stress"
        "spo2" -> "SpO2"
        else -> key
    }

    override fun metricUnit(key: String): String = when (key) {
        "hrv" -> "ms"
        "rhr" -> "bpm"
        "respiration" -> "br/min"
        "sleep" -> "min"
        "nightStress" -> "pts"
        "spo2" -> "%"
        "steps" -> "steps"
        else -> ""
    }

    override fun statusInNorm(): String = "In range"

    override fun readinessLabel(isRecovery: Boolean, score: Int): String = when {
        isRecovery -> "Recovery Mode"
        score >= 75 -> "High readiness"
        score >= 52 -> "Moderate readiness"
        else -> "Time to recover"
    }

    override fun movementSuspended() =
        "Goals paused" to "Recovery Mode protects your streaks — focus on rest and hydration today."

    override fun movementLight() =
        "Gentle 15–20 min walk" to "Your body shows signs of strain. Choose an easy walk or light stretching."

    override fun movementModerate() =
        "Moderate 25–30 min movement" to "A great day for a brisk walk, yoga, or easy cycling."

    override fun movementActive() =
        "Great day for 30–40 min activity" to "Your recovery is strong — feel free to plan a workout."

    override fun sleepDebtDefault() = "Keep a consistent bedtime to support your circadian rhythm."
    override fun sleepDebtHigh(debtText: String, bedtime: String) =
        "You have about $debtText of sleep debt from the past week. Heading to bed around $bedtime will help."

    override fun sleepDebtMild(debtText: String, bedtime: String) =
        "Mild sleep debt ($debtText over 7 days). Start winding down around $bedtime."

    override fun sleepDebtNone(bedtime: String) =
        "No sleep debt! Keep your consistent bedtime around $bedtime."

    override fun agingPaceLabel(pace: Double, formattedPace: String): String = when {
        pace <= 0.92 -> "Slowing down ($formattedPace)"
        pace >= 1.08 -> "Slightly faster ($formattedPace)"
        else -> "Steady pace ($formattedPace)"
    }

    override fun formatYearsDelta(delta: Double): String {
        val sign = if (delta > 0.05) "+" else ""
        val formatted = String.format(Locale.ENGLISH, "%.1f", delta)
        val suffix = if (kotlin.math.abs(delta) == 1.0) "yr" else "yrs"
        return "$sign$formatted $suffix"
    }

    override fun pillarRhr(avgRhr: Int, targetRhr: Int) =
        Triple("Resting Heart Rate (RHR)", "$avgRhr bpm (30d avg)", "Target: below $targetRhr bpm")

    override fun pillarRhrTip() = "Regular easy walks and less evening alcohol lower RHR."

    override fun pillarHrv(avgHrv: Int, expectedHrv: Int) =
        Triple("Heart Rate Variability (HRV)", "$avgHrv ms (30d avg)", "Age norm: around $expectedHrv ms")

    override fun pillarHrvTip() = "Lighter dinners and consistent sleep boost overnight HRV."

    override fun pillarSleep(avgSleepText: String, sdMin: Int, goalText: String) =
        Triple("Sleep Regularity & Duration", "Avg $avgSleepText • variation ±$sdMin min", "Goal: $goalText")

    override fun pillarSleepTip() = "Consistent bedtimes stabilize your circadian rhythm."

    override fun pillarSteps(avgStepsFormatted: String) =
        Triple("Daily Steps", "$avgStepsFormatted steps / day", "Wellness target: 8,000+ steps")

    override fun pillarStepsTip() = "A 20-minute walk after lunch adds ~2,000 daily steps."

    override fun pillarIntensity(weeklyMin: Int) =
        Triple("Weekly Intensity Minutes", "$weeklyMin min / week", "WHO guideline: 150+ min / week")

    override fun pillarIntensityTip() = "Two 30-minute brisk walks per week support heart fitness."

    override fun radarLevelTitle(level: HealthRadarLevel): String = when (level) {
        HealthRadarLevel.NORMAL -> "In range"
        HealthRadarLevel.CAUTION -> "Caution / Strain"
        HealthRadarLevel.ALERT -> "Health Alert"
    }

    override fun radarHeadline(level: HealthRadarLevel, isRecovery: Boolean): String = when {
        isRecovery -> "Recovery Mode is active"
        level == HealthRadarLevel.ALERT -> "Clear shift in overnight metrics"
        level == HealthRadarLevel.CAUTION -> "Your body signals mild strain"
        else -> "All overnight metrics in range"
    }

    override fun radarSummary(level: HealthRadarLevel, isRecovery: Boolean, flaggedNames: String): String = when {
        isRecovery -> "Step and activity goals are paused. Give your body calm space to return to baseline."
        level == HealthRadarLevel.ALERT -> "Outside your personal range: $flaggedNames."
        level == HealthRadarLevel.CAUTION -> "Slightly outside baseline: $flaggedNames."
        else -> "All 5 overnight metrics are within your healthy 30-day range."
    }

    override fun radarParamNote(key: String, isFlagged: Boolean, isSevere: Boolean): String = when {
        isSevere -> "$key shifted significantly from baseline."
        isFlagged -> "$key is slightly outside baseline."
        else -> "$key is within your normal range."
    }

    override fun recoveryTips(): List<String> = listOf(
        "Drink water, warm tea, or electrolytes regularly.",
        "Prioritize an earlier bedtime and a short nap if needed.",
        "Watch RHR and HRV over the next 2 days.",
        "Skip heavy workouts today."
    )

    override fun medicalDisclaimer(): String =
        "Informational notice: Garnew analyzes wearable trends for personal wellness only and is not medical advice, diagnosis, or a medical device."

    override fun corrPrimaryReadiness(signedPct: String) = "$signedPct% Readiness"
    override fun corrSecondaryHrv(signedPct: String) = "$signedPct% HRV"
    override fun corrSecondaryDeep(signedMin: String) = "$signedMin min deep sleep"
    override fun corrSecondaryRhr(signedBpm: String) = "$signedBpm bpm RHR"
    override fun corrDeepClause(signedMin: String) = " and shifts deep sleep by $signedMin min"
    override fun corrSummary(tag: String, isPositive: Boolean, absReadiness: Int, absHrv: Int, deepClause: String) =
        if (isPositive) {
            "After days tagged \"$tag\", morning Readiness was higher by +$absReadiness% (HRV +$absHrv%)$deepClause."
        } else {
            "After days tagged \"$tag\", morning Readiness dropped by -$absReadiness% (HRV -$absHrv%)$deepClause."
        }

    override fun earlySymptomObservation(symptom: String, hrvTxt: String, rhrTxt: String, occurrences: Int) =
        "1 day before logging \"$symptom\", your HRV dropped by $hrvTxt and RHR shifted by $rhrTxt ($occurrences episodes)."

    override fun greetingForHour(hour: Int): String = when (hour) {
        in 5..11 -> "Good morning"
        in 12..17 -> "Hello"
        in 18..22 -> "Good evening"
        else -> "Rest well"
    }

    override fun dailyShortCaption(level: HealthRadarLevel, isRecovery: Boolean, score: Int): String = when {
        isRecovery -> "Recovery mode active"
        level == HealthRadarLevel.ALERT -> "HRV lower than usual"
        level == HealthRadarLevel.CAUTION -> "Take an easier pace"
        score >= 75 -> "Great base for movement"
        else -> "All within your baseline"
    }

    override fun dailyHeadline(level: HealthRadarLevel, isRecovery: Boolean, score: Int): String = when {
        isRecovery -> "A day focused on recovery"
        level == HealthRadarLevel.ALERT -> "Your body asks for an easier day"
        score >= 75 -> "Strong energy reserves today"
        score >= 52 -> "Steady day for easy movement"
        else -> "Take it easy on intensity today"
    }

    override fun dailySentencesRecovery(hrv: Int, rhr: Int) = listOf(
        "Recovery Mode is active — activity goals are paused today.",
        "Your HRV ($hrv ms) and RHR ($rhr bpm) show your body benefits from rest."
    )

    override fun dailySentencesAlert(hrvDelta: String, rhrDelta: String) = listOf(
        "Your overnight metrics ($hrvDelta HRV, $rhrDelta RHR) shifted away from baseline.",
        "Ease off the intensity and log how you feel in Health Radar."
    )

    override fun dailySentencesCaution(score: Int, moveHeadline: String) = listOf(
        "Your body shows mild strain today (Readiness $score%).",
        "$moveHeadline will be the ideal fit for today."
    )

    override fun dailySentencesHigh(hrv: Int, moveHeadline: String) = listOf(
        "Great recovery — HRV ($hrv ms) gives a green light for an active day.",
        "$moveHeadline is a great way to use today's energy."
    )

    override fun dailySentencesSteady(score: Int, moveHeadline: String) = listOf(
        "Your Readiness is $score% — right in your steady zone.",
        "$moveHeadline will keep you moving without overreaching."
    )

    override fun bedtimeShort(bedtime: String): String = "Bedtime: $bedtime"

    override fun bedtimeAdvice(bedtime: String, debtText: String?): String =
        if (debtText != null) "Suggested bedtime tonight: $bedtime (helps recover $debtText)"
        else "Suggested bedtime tonight: $bedtime (keeps a strong circadian rhythm)"

    override fun widgetMotto(level: HealthRadarLevel, isRecovery: Boolean, score: Int): String = when {
        isRecovery -> "Rest & hydrate"
        level == HealthRadarLevel.ALERT -> "Slow down today"
        score >= 75 -> "Great base for movement"
        score >= 52 -> "Steady everyday pace"
        else -> "Focus on recovery"
    }

    override fun trendNoData() = listOf("No sleep data", "No heart data", "No stress data", "No activity data")
    override fun trendSleepShortCaption(hasDebt: Boolean, onTarget: Boolean): String = when {
        hasDebt -> "Mild sleep debt this week"
        onTarget -> "Steady sleep rhythm"
        else -> "Slightly below sleep goal"
    }
    override fun trendSleepDebt(avgSleep: String, deepPct: Int, debtText: String) = "Avg sleep $avgSleep ($deepPct% deep), debt $debtText."
    override fun trendSleepGood(days: Int, avgSleep: String, deepPct: Int) = "Last $days days avg sleep $avgSleep ($deepPct% deep)."
    override fun trendSleepShort(avgSleep: String, missingMin: Int) = "Avg sleep $avgSleep, $missingMin min below goal."
    override fun trendHeartShortCaption(isStrain: Boolean, isStrong: Boolean): String = when {
        isStrain -> "HRV lower than usual"
        isStrong -> "Strong overnight recovery"
        else -> "All within your baseline"
    }
    override fun trendHeartStrain(lastHrv: Int, lastRhr: Int, avgHrv: Int) = "HRV $lastHrv ms, RHR $lastRhr bpm (avg HRV $avgHrv ms)."
    override fun trendHeartStrong(lastHrv: Int, avgHrv: Int, avgRhr: Int) = "HRV $lastHrv ms near top of norm (avg $avgHrv ms, RHR $avgRhr bpm)."
    override fun trendHeartSteady(days: Int, avgHrv: Int, avgRhr: Int) = "Last $days days steady: HRV $avgHrv ms, RHR $avgRhr bpm."
    override fun trendStressShortCaption(isHigh: Boolean): String =
        if (isHigh) "Higher load, lighter recharge" else "Balanced stress & battery"
    override fun trendStressHigh(avgStress: Int, avgBb: Int) = "Avg stress $avgStress pts, morning BB $avgBb/100."
    override fun trendStressGood(avgBb: Int, avgStress: Int) = "Morning BB $avgBb/100, stress $avgStress pts."
    override fun trendActivityShortCaption(meetsGoal: Boolean): String =
        if (meetsGoal) "Strong weekly movement" else "Room for 1–2 brisk walks"
    override fun trendActivitySummary(days: Int, avgSteps: String, weeklyIntensity: Int, count: Int, meetsGoal: Boolean) =
        "Last $days days avg $avgSteps steps/day, $weeklyIntensity intensity min/wk, $count activities."

    override fun watchNotificationTitle(score: Int, emoji: String, ageText: String) =
        "Garnew • Readiness $score% $emoji | Age: $ageText yrs"

    override fun watchNotificationBody(level: HealthRadarLevel, isRecovery: Boolean, moveHeadline: String, bedtime: String) = when {
        isRecovery -> "Recovery Mode active. Rest and hydrate."
        level == HealthRadarLevel.ALERT -> "Health Radar detected a drop. Slow down today."
        else -> "$moveHeadline. Suggested bedtime: $bedtime."
    }

    override fun whatTodayShort(level: String): String = when (level) {
        "REST" -> "Rest day"
        "WALK" -> "Easy 20 min walk"
        "ZONE2" -> "30 min Zone 2"
        else -> "40 min steady / tempo"
    }

    override fun whatTodayDetail(level: String): String = when (level) {
        "REST" -> "Recovery time or Health Radar suggests taking a full rest day."
        "WALK" -> "Light movement helps blood flow without adding training strain."
        "ZONE2" -> "Great balance of readiness and load — ideal for aerobic Zone 2 base work."
        else -> "High readiness and balanced ACWR — you can safely push a quality session."
    }
}
