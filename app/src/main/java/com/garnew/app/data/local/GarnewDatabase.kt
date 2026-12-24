package com.garnew.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.garnew.app.data.local.dao.ActivityDao
import com.garnew.app.data.local.dao.BodyMetricDao
import com.garnew.app.data.local.dao.CaffeineDao
import com.garnew.app.data.local.dao.CustomTagDao
import com.garnew.app.data.local.dao.CycleDao
import com.garnew.app.data.local.dao.DailyMetricDao
import com.garnew.app.data.local.dao.GearDao
import com.garnew.app.data.local.dao.HydrationDao
import com.garnew.app.data.local.dao.IllnessEpisodeDao
import com.garnew.app.data.local.dao.JournalDao
import com.garnew.app.data.local.dao.PainLogDao
import com.garnew.app.data.local.dao.SupplementDao
import com.garnew.app.data.local.entity.ActivityEntity
import com.garnew.app.data.local.entity.BodyMetricEntity
import com.garnew.app.data.local.entity.CaffeineLogEntity
import com.garnew.app.data.local.entity.CustomTagEntity
import com.garnew.app.data.local.entity.CycleLogEntity
import com.garnew.app.data.local.entity.DailyMetricEntity
import com.garnew.app.data.local.entity.GearEntity
import com.garnew.app.data.local.entity.HydrationLogEntity
import com.garnew.app.data.local.entity.IllnessEpisodeEntity
import com.garnew.app.data.local.entity.JournalEntryEntity
import com.garnew.app.data.local.entity.PainLogEntity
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
        PainLogEntity::class
    ],
    version = 3,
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
    }
}
