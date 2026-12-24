package com.garnew.app.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.garnew.app.data.local.dao.ActivityDao
import com.garnew.app.data.local.dao.CustomTagDao
import com.garnew.app.data.local.dao.DailyMetricDao
import com.garnew.app.data.local.dao.GearDao
import com.garnew.app.data.local.dao.IllnessEpisodeDao
import com.garnew.app.data.local.dao.JournalDao
import com.garnew.app.data.local.entity.ActivityEntity
import com.garnew.app.data.local.entity.CustomTagEntity
import com.garnew.app.data.local.entity.DailyMetricEntity
import com.garnew.app.data.local.entity.GearEntity
import com.garnew.app.data.local.entity.IllnessEpisodeEntity
import com.garnew.app.data.local.entity.JournalEntryEntity

@Database(
    entities = [
        DailyMetricEntity::class,
        ActivityEntity::class,
        JournalEntryEntity::class,
        CustomTagEntity::class,
        IllnessEpisodeEntity::class,
        GearEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class GarnewDatabase : RoomDatabase() {
    abstract fun dailyMetricDao(): DailyMetricDao
    abstract fun activityDao(): ActivityDao
    abstract fun journalDao(): JournalDao
    abstract fun customTagDao(): CustomTagDao
    abstract fun illnessEpisodeDao(): IllnessEpisodeDao
    abstract fun gearDao(): GearDao
}
