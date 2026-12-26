package com.garnew.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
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
import com.garnew.app.data.local.entity.ActivityEntity
import com.garnew.app.data.local.entity.AiChatMessageEntity
import com.garnew.app.data.local.entity.AiReviewEntity
import com.garnew.app.data.local.entity.BodyMetricEntity
import com.garnew.app.data.local.entity.CaffeineLogEntity
import com.garnew.app.data.local.entity.CustomTagEntity
import com.garnew.app.data.local.entity.CycleLogEntity
import com.garnew.app.data.local.entity.DailyMetricEntity
import com.garnew.app.data.local.entity.GearEntity
import com.garnew.app.data.local.entity.HydrationLogEntity
import com.garnew.app.data.local.entity.IllnessEpisodeEntity
import com.garnew.app.data.local.entity.JournalEntryEntity
import com.garnew.app.data.local.entity.NapLogEntity
import com.garnew.app.data.local.entity.PainLogEntity
import com.garnew.app.data.local.entity.StrengthSetEntity
import com.garnew.app.data.local.entity.SupplementEntity
import com.garnew.app.data.local.entity.SupplementIntakeEntity

@Database(
    entities = [
        DailyMetricEntity::class,
        ActivityEntity::class,
        JournalEntryEntity::class,
        CustomTagEntity::class,
        IllnessEpisodeEntity::class,
        GearEntity::class,
        BodyMetricEntity::class,
        HydrationLogEntity::class,
        CaffeineLogEntity::class,
        CycleLogEntity::class,
        SupplementEntity::class,
        SupplementIntakeEntity::class,
        PainLogEntity::class,
        NapLogEntity::class,
        StrengthSetEntity::class,
        AiReviewEntity::class,
        AiChatMessageEntity::class
    ],
    version = 9,
    exportSchema = false
)
abstract class GarnewDatabase : RoomDatabase() {
    abstract fun dailyMetricDao(): DailyMetricDao
    abstract fun activityDao(): ActivityDao
    abstract fun journalDao(): JournalDao
    abstract fun customTagDao(): CustomTagDao
    abstract fun illnessEpisodeDao(): IllnessEpisodeDao
    abstract fun gearDao(): GearDao
    abstract fun bodyMetricDao(): BodyMetricDao
    abstract fun hydrationDao(): HydrationDao
    abstract fun caffeineDao(): CaffeineDao
    abstract fun cycleDao(): CycleDao
    abstract fun supplementDao(): SupplementDao
    abstract fun painLogDao(): PainLogDao
    abstract fun napDao(): NapDao
    abstract fun strengthDao(): StrengthDao
    abstract fun aiReviewDao(): AiReviewDao
    abstract fun aiChatDao(): AiChatDao

    companion object {
        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `body_metrics` (
                        `dateIso` TEXT NOT NULL,
                        `weightKg` REAL NOT NULL,
                        `bodyFatPct` REAL,
                        `muscleMassKg` REAL,
                        `systolicMmHg` INTEGER,
                        `diastolicMmHg` INTEGER,
                        `source` TEXT NOT NULL,
                        PRIMARY KEY(`dateIso`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `hydration_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `timestampEpochMs` INTEGER NOT NULL,
                        `amountMl` INTEGER NOT NULL,
                        `source` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `caffeine_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `timestampEpochMs` INTEGER NOT NULL,
                        `amountMg` INTEGER NOT NULL,
                        `label` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `cycle_logs` (
                        `dateIso` TEXT NOT NULL,
                        `isPeriodDay` INTEGER NOT NULL,
                        `flowLevel` INTEGER NOT NULL,
                        `note` TEXT NOT NULL,
                        PRIMARY KEY(`dateIso`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `supplements` (
                        `id` TEXT NOT NULL,
                        `name` TEXT NOT NULL,
                        `dosage` TEXT NOT NULL,
                        `timeOfDay` TEXT NOT NULL,
                        `reminderEnabled` INTEGER NOT NULL,
                        `reminderHour` INTEGER NOT NULL,
                        `reminderMinute` INTEGER NOT NULL,
                        `isArchived` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `supplement_intakes` (
                        `id` TEXT NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `supplementId` TEXT NOT NULL,
                        `taken` INTEGER NOT NULL,
                        `takenAtEpochMs` INTEGER NOT NULL,
                        PRIMARY KEY(`id`)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `pain_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `region` TEXT NOT NULL,
                        `severity` INTEGER NOT NULL,
                        `activityId` TEXT,
                        `gearId` TEXT,
                        `note` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `nap_logs` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `timestampEpochMs` INTEGER NOT NULL,
                        `durationMin` INTEGER NOT NULL,
                        `note` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `strength_sets` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `timestampEpochMs` INTEGER NOT NULL,
                        `exerciseKey` TEXT NOT NULL,
                        `exerciseName` TEXT NOT NULL,
                        `muscleGroup` TEXT NOT NULL,
                        `setsCount` INTEGER NOT NULL,
                        `reps` INTEGER NOT NULL,
                        `weightKg` REAL NOT NULL,
                        `rpe` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `daily_metrics` ADD COLUMN `bodyBatteryCurrent` INTEGER")
                db.execSQL("ALTER TABLE `daily_metrics` ADD COLUMN `bodyBatteryCharged` INTEGER")
                db.execSQL("ALTER TABLE `daily_metrics` ADD COLUMN `bodyBatteryDrained` INTEGER")
                db.execSQL("ALTER TABLE `daily_metrics` ADD COLUMN `garminSleepScore` INTEGER")
            }
        }

        /**
         * One-time cleanup removing all legacy Demo Mode rows on upgrade to API-only v1.4.0.
         * Real Garmin API, Health Connect, imported .FIT/.GPX, and user-authored records are preserved.
         */
        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DELETE FROM `activities` WHERE `source` = 'DEMO' OR `id` LIKE 'demo_act_%' OR `name` LIKE '@demo_%'")
                db.execSQL("DELETE FROM `gear_items` WHERE `id` LIKE 'gear_demo_%' OR `name` LIKE '@demo_%'")
                db.execSQL("DELETE FROM `supplement_intakes` WHERE `supplementId` LIKE 'supp_demo_%'")
                db.execSQL("DELETE FROM `supplements` WHERE `id` LIKE 'supp_demo_%' OR `name` LIKE '@demo_%'")
                db.execSQL("DELETE FROM `body_metrics` WHERE `source` = 'DEMO'")
                db.execSQL("DELETE FROM `hydration_logs` WHERE `source` = 'DEMO'")
                db.execSQL("DELETE FROM `illness_episodes` WHERE `note` LIKE '@demo_%'")
                db.execSQL("DELETE FROM `journal_entries` WHERE `note` LIKE '@demo_%'")
                db.execSQL("DELETE FROM `pain_logs` WHERE `gearId` LIKE 'gear_demo_%'")
            }
        }

        /**
         * Adds nullable columns for official Garmin Personal API Fitness Age, VO2 Max, and HRV Status.
         */
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `daily_metrics` ADD COLUMN `garminFitnessAge` REAL")
                db.execSQL("ALTER TABLE `daily_metrics` ADD COLUMN `garminChronologicalAge` REAL")
                db.execSQL("ALTER TABLE `daily_metrics` ADD COLUMN `garminAchievableFitnessAge` REAL")
                db.execSQL("ALTER TABLE `daily_metrics` ADD COLUMN `garminVo2Max` REAL")
                db.execSQL("ALTER TABLE `daily_metrics` ADD COLUMN `garminHrvStatus` TEXT")
                db.execSQL("ALTER TABLE `daily_metrics` ADD COLUMN `garminHrvBalancedLow` REAL")
                db.execSQL("ALTER TABLE `daily_metrics` ADD COLUMN `garminHrvBalancedHigh` REAL")
            }
        }

        /**
         * Adds local on-device AI review history and local AI chat tables (v1.5.0).
         */
        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ai_reviews` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `dateIso` TEXT NOT NULL,
                        `timestampEpochMs` INTEGER NOT NULL,
                        `kind` TEXT NOT NULL,
                        `title` TEXT NOT NULL,
                        `body` TEXT NOT NULL,
                        `modelName` TEXT NOT NULL,
                        `readinessAtTime` INTEGER NOT NULL,
                        `hrvAtTime` REAL NOT NULL,
                        `rhrAtTime` INTEGER NOT NULL,
                        `sleepMinAtTime` INTEGER NOT NULL,
                        `anomalyRiskPct` INTEGER NOT NULL,
                        `sentAsNotification` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `ai_chat_messages` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `timestampEpochMs` INTEGER NOT NULL,
                        `isUser` INTEGER NOT NULL,
                        `text` TEXT NOT NULL,
                        `modelName` TEXT NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        /**
         * Adds nullable columns for official Garmin Personal API stepGoal, SpO2 acclimation,
         * intraday HR curve, intraday Body Battery curve/events, and nutrition food logs (v1.5.0).
         */
        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `daily_metrics` ADD COLUMN `garminStepGoal` INTEGER")
                db.execSQL("ALTER TABLE `daily_metrics` ADD COLUMN `spo2Lowest` REAL")
                db.execSQL("ALTER TABLE `daily_metrics` ADD COLUMN `altitudeAcclimationPct` INTEGER")
                db.execSQL("ALTER TABLE `daily_metrics` ADD COLUMN `dailyMinHr` INTEGER")
                db.execSQL("ALTER TABLE `daily_metrics` ADD COLUMN `dailyMaxHr` INTEGER")
                db.execSQL("ALTER TABLE `daily_metrics` ADD COLUMN `intradayHrJson` TEXT")
                db.execSQL("ALTER TABLE `daily_metrics` ADD COLUMN `intradayBodyBatteryJson` TEXT")
                db.execSQL("ALTER TABLE `daily_metrics` ADD COLUMN `bodyBatteryEventsJson` TEXT")
                db.execSQL("ALTER TABLE `daily_metrics` ADD COLUMN `nutritionCalories` INTEGER")
                db.execSQL("ALTER TABLE `daily_metrics` ADD COLUMN `nutritionProteinG` REAL")
                db.execSQL("ALTER TABLE `daily_metrics` ADD COLUMN `nutritionCarbsG` REAL")
                db.execSQL("ALTER TABLE `daily_metrics` ADD COLUMN `nutritionFatG` REAL")
            }
        }
    }
}
