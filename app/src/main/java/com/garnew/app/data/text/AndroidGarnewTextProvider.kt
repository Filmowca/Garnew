package com.garnew.app.data.text

import android.content.Context
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate
import com.garnew.app.R
import com.garnew.app.domain.model.HealthRadarLevel
import com.garnew.app.domain.text.CanonicalTags
import com.garnew.app.domain.text.GarnewTextProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

/**
 * Android implementation of [GarnewTextProvider] backed 100% by `values/strings.xml` (EN)
 * and `values-pl/strings.xml` (PL), respecting Per-App Language (`AppCompatDelegate.getApplicationLocales()`).
 */
@Singleton
class AndroidGarnewTextProvider @Inject constructor(
    @ApplicationContext private val appContext: Context
) : GarnewTextProvider {

    private fun localizedContext(): Context {
        val locales = AppCompatDelegate.getApplicationLocales()
        val desiredLocale = if (!locales.isEmpty) locales[0] else null
        return if (desiredLocale != null) {
            val config = Configuration(appContext.resources.configuration)
            config.setLocale(desiredLocale)
            appContext.createConfigurationContext(config)
        } else {
            appContext
        }
    }

    private fun str(resId: Int, vararg args: Any): String {
        val ctx = localizedContext()
        return if (args.isEmpty()) ctx.getString(resId) else ctx.getString(resId, *args)
    }

    override fun currentLocale(): Locale {
        val locales = AppCompatDelegate.getApplicationLocales()
        return if (!locales.isEmpty) locales[0] ?: Locale.getDefault() else Locale.getDefault()
    }

    override fun resolveTagLabel(idOrLabel: String): String = when (CanonicalTags.canonicalize(idOrLabel)) {
        CanonicalTags.HABIT_LATE_DINNER -> str(R.string.tag_habit_late_dinner)
        CanonicalTags.HABIT_COFFEE_15 -> str(R.string.tag_habit_coffee_15)
        CanonicalTags.HABIT_ALCOHOL -> str(R.string.tag_habit_alcohol)
        CanonicalTags.HABIT_WALK -> str(R.string.tag_habit_walk)
        CanonicalTags.HABIT_WORKOUT -> str(R.string.tag_habit_workout)
        CanonicalTags.HABIT_MAGNESIUM -> str(R.string.tag_habit_magnesium)
        CanonicalTags.HABIT_SCREEN_BED -> str(R.string.tag_habit_screen_bed)
        CanonicalTags.HABIT_HIGH_STRESS -> str(R.string.tag_habit_high_stress)
        CanonicalTags.HABIT_LATE_CAFFEINE -> str(R.string.tag_habit_late_caffeine)
        CanonicalTags.HABIT_BREATHING -> str(R.string.tag_habit_breathing)
        CanonicalTags.SYM_SORE_THROAT -> str(R.string.tag_sym_sore_throat)
        CanonicalTags.SYM_COLD -> str(R.string.tag_sym_cold)
        CanonicalTags.SYM_FEVER -> str(R.string.tag_sym_fever)
        CanonicalTags.SYM_ALLERGY -> str(R.string.tag_sym_allergy)
        CanonicalTags.SYM_STRESS_FATIGUE -> str(R.string.tag_sym_stress_fatigue)
        CanonicalTags.SYM_HANGOVER -> str(R.string.tag_sym_hangover)
        CanonicalTags.SYM_MUSCLE_ACHE -> str(R.string.tag_sym_muscle_ache)
        CanonicalTags.SYM_HEADACHE -> str(R.string.tag_sym_headache)
        else -> idOrLabel
    }

    override fun resolveDynamicText(raw: String): String = when (raw) {
        CanonicalTags.DEMO_ACT_RUN -> str(R.string.demo_act_run)
        CanonicalTags.DEMO_ACT_BIKE -> str(R.string.demo_act_bike)
        CanonicalTags.DEMO_ACT_STRENGTH -> str(R.string.demo_act_strength)
        CanonicalTags.DEMO_ACT_MORNING_WALK -> str(R.string.demo_act_morning_walk)
        CanonicalTags.DEMO_ACT_RECOVERY_WALK -> str(R.string.demo_act_recovery_walk)
        CanonicalTags.DEMO_GEAR_SHOES -> str(R.string.demo_gear_shoes)
        CanonicalTags.DEMO_GEAR_BIKE -> str(R.string.demo_gear_bike)
        CanonicalTags.DEMO_SUPP_MAGNESIUM -> str(R.string.demo_supp_magnesium)
        CanonicalTags.DEMO_SUPP_VITD3 -> str(R.string.demo_supp_vitd3)
        CanonicalTags.DEMO_SUPP_CREATINE -> str(R.string.demo_supp_creatine)
        CanonicalTags.ACT_TYPE_RUNNING -> str(R.string.act_type_running)
        CanonicalTags.ACT_TYPE_WALKING -> str(R.string.act_type_walking)
        CanonicalTags.ACT_TYPE_CYCLING -> str(R.string.act_type_cycling)
        CanonicalTags.ACT_TYPE_STRENGTH -> str(R.string.act_type_strength)
        CanonicalTags.ACT_TYPE_SWIMMING -> str(R.string.act_type_swimming)
        CanonicalTags.ACT_TYPE_YOGA -> str(R.string.act_type_yoga)
        CanonicalTags.DEMO_NOTE_ILLNESS_1 -> str(R.string.demo_note_illness_1)
        CanonicalTags.DEMO_NOTE_ILLNESS_2 -> str(R.string.demo_note_illness_2)
        CanonicalTags.DEMO_NOTE_STRESS -> str(R.string.demo_note_stress)
        CanonicalTags.DEMO_EP_1_NOTE -> str(R.string.demo_ep_1_note)
        CanonicalTags.DEMO_EP_2_NOTE -> str(R.string.demo_ep_2_note)
        else -> raw
    }

    override fun metricLabel(key: String): String = when (key) {
        "hrv" -> str(R.string.metric_hrv)
        "rhr" -> str(R.string.metric_rhr)
        "respiration" -> str(R.string.metric_respiration)
        "sleep" -> str(R.string.metric_sleep)
        "nightStress" -> str(R.string.metric_night_stress)
        "spo2" -> str(R.string.metric_spo2)
        "steps" -> str(R.string.metric_steps)
        else -> key
    }

    override fun metricShortName(key: String): String = when (key) {
        "hrv" -> str(R.string.metric_short_hrv)
        "rhr" -> str(R.string.metric_short_rhr)
        "respiration" -> str(R.string.metric_short_resp)
        "nightStress" -> str(R.string.metric_short_night_stress)
        "spo2" -> str(R.string.metric_short_spo2)
        else -> key
    }

    override fun metricUnit(key: String): String = when (key) {
        "hrv" -> str(R.string.unit_ms)
        "rhr" -> str(R.string.unit_bpm)
        "respiration" -> str(R.string.unit_brpm)
        "sleep" -> str(R.string.unit_min)
        "nightStress" -> str(R.string.unit_pts)
        "spo2" -> "%"
        "steps" -> str(R.string.unit_steps)
        else -> ""
    }

    override fun statusInNorm(): String = str(R.string.status_in_norm)

    override fun readinessLabel(isRecovery: Boolean, score: Int): String = when {
        isRecovery -> str(R.string.readiness_recovery_mode)
        score >= 75 -> str(R.string.readiness_high)
        score >= 52 -> str(R.string.readiness_moderate)
        else -> str(R.string.readiness_low)
    }

    override fun movementSuspended() =
        str(R.string.movement_suspended_title) to str(R.string.movement_suspended_desc)

    override fun movementLight() =
        str(R.string.movement_light_title) to str(R.string.movement_light_desc)

    override fun movementModerate() =
        str(R.string.movement_moderate_title) to str(R.string.movement_moderate_desc)

    override fun movementActive() =
        str(R.string.movement_active_title) to str(R.string.movement_active_desc)

    override fun sleepDebtDefault() = str(R.string.sleep_debt_default)
    override fun sleepDebtHigh(debtText: String, bedtime: String) =
        str(R.string.sleep_debt_high, debtText, bedtime)

    override fun sleepDebtMild(debtText: String, bedtime: String) =
        str(R.string.sleep_debt_mild, debtText, bedtime)

    override fun sleepDebtNone(bedtime: String) =
        str(R.string.sleep_debt_none, bedtime)

    override fun agingPaceLabel(pace: Double, formattedPace: String): String = when {
        pace <= 0.92 -> str(R.string.pace_slower_format, formattedPace)
        pace >= 1.08 -> str(R.string.pace_faster_format, formattedPace)
        else -> str(R.string.pace_steady_format, formattedPace)
    }

    override fun formatYearsDelta(delta: Double): String {
        val sign = if (delta > 0.05) "+" else ""
        val formatted = "$sign${String.format(currentLocale(), "%.1f", delta)}"
        return if (abs(delta) == 1.0) {
            str(R.string.years_delta_format, formatted)
        } else {
            str(R.string.years_delta_plural_format, formatted)
        }
    }

    override fun pillarRhr(avgRhr: Int, targetRhr: Int) = Triple(
        str(R.string.pillar_rhr_name),
        str(R.string.pillar_rhr_current, avgRhr),
        str(R.string.pillar_rhr_target, targetRhr)
    )

    override fun pillarRhrTip() = str(R.string.pillar_rhr_tip)

    override fun pillarHrv(avgHrv: Int, expectedHrv: Int) = Triple(
        str(R.string.pillar_hrv_name),
        str(R.string.pillar_hrv_current, avgHrv),
        str(R.string.pillar_hrv_target, expectedHrv)
    )

    override fun pillarHrvTip() = str(R.string.pillar_hrv_tip)

    override fun pillarSleep(avgSleepText: String, sdMin: Int, goalText: String) = Triple(
        str(R.string.pillar_sleep_name),
        str(R.string.pillar_sleep_current, avgSleepText, sdMin),
        str(R.string.pillar_sleep_target, goalText)
    )

    override fun pillarSleepTip() = str(R.string.pillar_sleep_tip)

    override fun pillarSteps(avgStepsFormatted: String) = Triple(
        str(R.string.pillar_steps_name),
        str(R.string.pillar_steps_current, avgStepsFormatted),
        str(R.string.pillar_steps_target)
    )

    override fun pillarStepsTip() = str(R.string.pillar_steps_tip)

    override fun pillarIntensity(weeklyMin: Int) = Triple(
        str(R.string.pillar_intensity_name),
        str(R.string.pillar_intensity_current, weeklyMin),
        str(R.string.pillar_intensity_target)
    )

    override fun pillarIntensityTip() = str(R.string.pillar_intensity_tip)

    override fun radarLevelTitle(level: HealthRadarLevel): String = when (level) {
        HealthRadarLevel.NORMAL -> str(R.string.radar_level_normal)
        HealthRadarLevel.CAUTION -> str(R.string.radar_level_caution)
        HealthRadarLevel.ALERT -> str(R.string.radar_level_alert)
    }

    override fun radarHeadline(level: HealthRadarLevel, isRecovery: Boolean): String = when {
        isRecovery -> str(R.string.radar_headline_recovery)
        level == HealthRadarLevel.ALERT -> str(R.string.radar_headline_alert)
        level == HealthRadarLevel.CAUTION -> str(R.string.radar_headline_caution)
        else -> str(R.string.radar_headline_normal)
    }

    override fun radarSummary(level: HealthRadarLevel, isRecovery: Boolean, flaggedNames: String): String = when {
        isRecovery -> str(R.string.radar_summary_recovery)
        level == HealthRadarLevel.ALERT -> str(R.string.radar_summary_alert, flaggedNames)
        level == HealthRadarLevel.CAUTION -> str(R.string.radar_summary_caution, flaggedNames)
        else -> str(R.string.radar_summary_normal)
    }

    override fun radarParamNote(key: String, isFlagged: Boolean, isSevere: Boolean): String = when (key) {
        "hrv" -> when {
            isSevere -> str(R.string.radar_note_hrv_severe)
            isFlagged -> str(R.string.radar_note_hrv_warn)
            else -> str(R.string.radar_note_hrv_normal)
        }
        "rhr" -> when {
            isSevere -> str(R.string.radar_note_rhr_severe)
            isFlagged -> str(R.string.radar_note_rhr_warn)
            else -> str(R.string.radar_note_rhr_normal)
        }
        "respiration" -> when {
            isSevere -> str(R.string.radar_note_resp_severe)
            isFlagged -> str(R.string.radar_note_resp_warn)
            else -> str(R.string.radar_note_resp_normal)
        }
        "nightStress" -> when {
            isSevere -> str(R.string.radar_note_stress_severe)
            isFlagged -> str(R.string.radar_note_stress_warn)
            else -> str(R.string.radar_note_stress_normal)
        }
        "spo2" -> when {
            isSevere -> str(R.string.radar_note_spo2_severe)
            isFlagged -> str(R.string.radar_note_spo2_warn)
            else -> str(R.string.radar_note_spo2_normal)
        }
        else -> str(R.string.status_in_norm)
    }

    override fun recoveryTips(): List<String> = listOf(
        str(R.string.recovery_tip_1),
        str(R.string.recovery_tip_2),
        str(R.string.recovery_tip_3),
        str(R.string.recovery_tip_4)
    )

    override fun medicalDisclaimer(): String = str(R.string.medical_disclaimer)

    override fun corrPrimaryReadiness(signedPct: String) = str(R.string.corr_primary_readiness, signedPct)
    override fun corrSecondaryHrv(signedPct: String) = str(R.string.corr_secondary_hrv, signedPct)
    override fun corrSecondaryDeep(signedMin: String) = str(R.string.corr_secondary_deep, signedMin)
    override fun corrSecondaryRhr(signedBpm: String) = str(R.string.corr_secondary_rhr, signedBpm)
    override fun corrDeepClause(signedMin: String) = str(R.string.corr_deep_clause, signedMin)

    override fun corrSummary(tag: String, isPositive: Boolean, absReadiness: Int, absHrv: Int, deepClause: String): String =
        if (isPositive) {
            str(R.string.corr_summary_pos, tag, absReadiness, absHrv, deepClause)
        } else {
            str(R.string.corr_summary_neg, tag, absReadiness, absHrv, deepClause)
        }

    override fun earlySymptomObservation(symptom: String, hrvTxt: String, rhrTxt: String, occurrences: Int): String =
        str(R.string.early_signal_observation, symptom, hrvTxt, rhrTxt, occurrences)

    override fun greetingForHour(hour: Int): String = when (hour) {
        in 5..11 -> str(R.string.greeting_morning)
        in 12..17 -> str(R.string.greeting_afternoon)
        in 18..22 -> str(R.string.greeting_evening)
        else -> str(R.string.greeting_night)
    }

    override fun dailyShortCaption(level: HealthRadarLevel, isRecovery: Boolean, score: Int): String = when {
        isRecovery -> str(R.string.short_daily_recovery)
        level == HealthRadarLevel.ALERT -> str(R.string.short_daily_alert)
        level == HealthRadarLevel.CAUTION -> str(R.string.short_daily_caution)
        score >= 75 -> str(R.string.short_daily_high)
        else -> str(R.string.short_daily_steady)
    }

    override fun dailyHeadline(level: HealthRadarLevel, isRecovery: Boolean, score: Int): String = when {
        isRecovery -> str(R.string.daily_headline_recovery)
        level == HealthRadarLevel.ALERT -> str(R.string.daily_headline_alert)
        score >= 75 -> str(R.string.daily_headline_high)
        score >= 52 -> str(R.string.daily_headline_moderate)
        else -> str(R.string.daily_headline_low)
    }

    override fun dailySentencesRecovery(hrv: Int, rhr: Int) = listOf(
        str(R.string.insight_recovery_1),
        str(R.string.insight_recovery_2, hrv, rhr)
    )

    override fun dailySentencesAlert(hrvDelta: String, rhrDelta: String) = listOf(
        str(R.string.insight_alert_1, hrvDelta, rhrDelta),
        str(R.string.insight_alert_2)
    )

    override fun dailySentencesCaution(score: Int, moveHeadline: String) = listOf(
        str(R.string.insight_caution_1, score),
        str(R.string.insight_caution_2, moveHeadline)
    )

    override fun dailySentencesHigh(hrv: Int, moveHeadline: String) = listOf(
        str(R.string.insight_high_1, hrv),
        str(R.string.insight_high_2, moveHeadline)
    )

    override fun dailySentencesSteady(score: Int, moveHeadline: String) = listOf(
        str(R.string.insight_steady_1, score),
        str(R.string.insight_steady_2, moveHeadline)
    )

    override fun bedtimeShort(bedtime: String): String = str(R.string.short_bedtime_format, bedtime)

    override fun bedtimeAdvice(bedtime: String, debtText: String?): String =
        if (debtText != null) str(R.string.bedtime_advice_debt, bedtime, debtText)
        else str(R.string.bedtime_advice_steady, bedtime)

    override fun widgetMotto(level: HealthRadarLevel, isRecovery: Boolean, score: Int): String = when {
        isRecovery -> str(R.string.widget_motto_recovery)
        level == HealthRadarLevel.ALERT -> str(R.string.widget_motto_alert)
        score >= 75 -> str(R.string.widget_motto_high)
        score >= 52 -> str(R.string.widget_motto_moderate)
        else -> str(R.string.widget_motto_low)
    }

    override fun trendNoData() = listOf(
        str(R.string.trend_no_sleep),
        str(R.string.trend_no_heart),
        str(R.string.trend_no_stress),
        str(R.string.trend_no_activity)
    )

    override fun trendSleepShortCaption(hasDebt: Boolean, onTarget: Boolean): String = when {
        hasDebt -> str(R.string.short_trend_sleep_debt)
        onTarget -> str(R.string.short_trend_sleep_good)
        else -> str(R.string.short_trend_sleep_short)
    }

    override fun trendSleepDebt(avgSleep: String, deepPct: Int, debtText: String) =
        str(R.string.trend_sleep_debt, avgSleep, deepPct, debtText)

    override fun trendSleepGood(days: Int, avgSleep: String, deepPct: Int) =
        str(R.string.trend_sleep_good, days, avgSleep, deepPct)

    override fun trendSleepShort(avgSleep: String, missingMin: Int) =
        str(R.string.trend_sleep_short, avgSleep, missingMin)

    override fun trendHeartShortCaption(isStrain: Boolean, isStrong: Boolean): String = when {
        isStrain -> str(R.string.short_trend_heart_strain)
        isStrong -> str(R.string.short_trend_heart_strong)
        else -> str(R.string.short_trend_heart_steady)
    }

    override fun trendHeartStrain(lastHrv: Int, lastRhr: Int, avgHrv: Int) =
        str(R.string.trend_heart_strain, lastHrv, lastRhr, avgHrv)

    override fun trendHeartStrong(lastHrv: Int, avgHrv: Int, avgRhr: Int) =
        str(R.string.trend_heart_strong, lastHrv, avgHrv, avgRhr)

    override fun trendHeartSteady(days: Int, avgHrv: Int, avgRhr: Int) =
        str(R.string.trend_heart_steady, days, avgHrv, avgRhr)

    override fun trendStressShortCaption(isHigh: Boolean): String =
        if (isHigh) str(R.string.short_trend_stress_high) else str(R.string.short_trend_stress_good)

    override fun trendStressHigh(avgStress: Int, avgBb: Int) =
        str(R.string.trend_stress_high, avgStress, avgBb)

    override fun trendStressGood(avgBb: Int, avgStress: Int) =
        str(R.string.trend_stress_good, avgBb, avgStress)

    override fun trendActivityShortCaption(meetsGoal: Boolean): String =
        if (meetsGoal) str(R.string.short_trend_activity_good) else str(R.string.short_trend_activity_grow)

    override fun trendActivitySummary(days: Int, avgSteps: String, weeklyIntensity: Int, count: Int, meetsGoal: Boolean) =
        if (meetsGoal) {
            str(R.string.trend_activity_summary_good, days, avgSteps, weeklyIntensity, count)
        } else {
            str(R.string.trend_activity_summary_grow, days, avgSteps, weeklyIntensity, count)
        }

    override fun watchNotificationTitle(score: Int, emoji: String, ageText: String) =
        str(R.string.notif_watch_title_format, score, emoji, ageText)

    override fun watchNotificationBody(level: HealthRadarLevel, isRecovery: Boolean, moveHeadline: String, bedtime: String) = when {
        isRecovery -> str(R.string.notif_watch_body_recovery)
        level == HealthRadarLevel.ALERT -> str(R.string.notif_watch_body_alert)
        else -> str(R.string.notif_watch_body_normal, moveHeadline, bedtime)
    }

    override fun whatTodayShort(level: String): String = when (level) {
        "REST" -> str(R.string.what_today_rest)
        "WALK" -> str(R.string.what_today_walk)
        "ZONE2" -> str(R.string.what_today_zone2)
        else -> str(R.string.what_today_tempo)
    }

    override fun whatTodayDetail(level: String): String = when (level) {
        "REST" -> str(R.string.what_today_detail_rest)
        "WALK" -> str(R.string.what_today_detail_walk)
        "ZONE2" -> str(R.string.what_today_detail_zone2)
        else -> str(R.string.what_today_detail_tempo)
    }

    fun string(resId: Int, vararg args: Any): String = str(resId, *args)
}
