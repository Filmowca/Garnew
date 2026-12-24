package com.garnew.app.domain.engine

import com.garnew.app.domain.model.DailyMetric
import com.garnew.app.domain.model.JournalEntry
import com.garnew.app.domain.model.StreakSummary
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Tracks movement, sleep, and journal check-in streaks with the Illness Shield (🛡️):
 * any day marked as sick (`isSickDay == true`) or while Recovery Mode is active freezes
 * the streak instead of resetting it to zero, protecting user motivation during illness.
 */
@Singleton
class StreakAndBadgeEngine @Inject constructor() {

    fun evaluate(
        dailyMetrics: List<DailyMetric>,
        journalEntries: List<JournalEntry>,
        sleepGoalHours: Double,
        isRecoveryModeActive: Boolean,
        today: LocalDate = LocalDate.now()
    ): StreakSummary {
        val metricByDate = dailyMetrics.associateBy { it.date }
        val journalByDate = journalEntries.associateBy { it.date }
        val sickDates = journalEntries.filter { it.isSickDay }.map { it.date }.toMutableSet()
        if (isRecoveryModeActive) sickDates.add(today)

        val sleepTargetMin = (sleepGoalHours * 60.0 * 0.85).toInt() // within 85% of goal counts

        var moveStreak = 0
        var sleepStreak = 0
        var checkInStreak = 0
        var shieldedDays = 0

        // Movement streak (≥ 5,000 steps OR ≥ 20 intensity minutes; frozen on sick/recovery days)
        run {
            var cursor = today
            var stepsChecked = 0
            while (stepsChecked < 90) {
                val m = metricByDate[cursor]
                val isShielded = cursor in sickDates
                if (isShielded) {
                    shieldedDays++
                } else if (m != null && (m.steps >= 5000 || m.totalIntensityMinutes >= 20)) {
                    moveStreak++
                } else if (cursor == today) {
                    // Today is still in progress; allow checking yesterday before breaking
                } else {
                    break
                }
                cursor = cursor.minusDays(1)
                stepsChecked++
            }
        }

        // Sleep streak
        run {
            var cursor = today
            var checked = 0
            while (checked < 90) {
                val m = metricByDate[cursor]
                if (cursor in sickDates) {
                    // Frozen by Illness Shield
                } else if (m != null && m.sleepDurationMin >= sleepTargetMin) {
                    sleepStreak++
                } else if (cursor == today && m == null) {
                    // Skip if today's sleep hasn't synced yet
                } else {
                    break
                }
                cursor = cursor.minusDays(1)
                checked++
            }
        }

        // Journal check-in streak
        run {
            var cursor = today
            var checked = 0
            while (checked < 90) {
                val j = journalByDate[cursor]
                if (cursor in sickDates) {
                    // Frozen by Illness Shield
                } else if (j != null && (j.habits.isNotEmpty() || j.symptoms.isNotEmpty() || j.note.isNotBlank())) {
                    checkInStreak++
                } else if (cursor == today) {
                    // Today check-in might not be done yet
                } else {
                    break
                }
                cursor = cursor.minusDays(1)
                checked++
            }
        }

        val badges = buildList {
            if (moveStreak >= 7) add("7d_movement")
            if (moveStreak >= 21) add("21d_movement")
            if (sleepStreak >= 7) add("7d_sleep")
            if (checkInStreak >= 5) add("5d_journal")
            if (shieldedDays > 0) add("illness_shield")
        }

        return StreakSummary(
            movementStreakDays = moveStreak,
            sleepStreakDays = sleepStreak,
            checkInStreakDays = checkInStreak,
            shieldedDaysCount = shieldedDays,
            isCurrentlyShielded = isRecoveryModeActive || (today in sickDates),
            badgesEarned = badges
        )
    }
}
