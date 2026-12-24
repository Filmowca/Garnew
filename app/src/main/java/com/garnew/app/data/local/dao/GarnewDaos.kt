package com.garnew.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.garnew.app.data.local.entity.ActivityEntity
import com.garnew.app.data.local.entity.CustomTagEntity
import com.garnew.app.data.local.entity.DailyMetricEntity
import com.garnew.app.data.local.entity.GearEntity
import com.garnew.app.data.local.entity.IllnessEpisodeEntity
import com.garnew.app.data.local.entity.JournalEntryEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface DailyMetricDao {
    @Query("SELECT * FROM daily_metrics ORDER BY dateIso ASC")
    fun observeAll(): Flow<List<DailyMetricEntity>>

    @Query("SELECT * FROM daily_metrics ORDER BY dateIso ASC")
    suspend fun getAll(): List<DailyMetricEntity>

    @Query("SELECT COUNT(*) FROM daily_metrics")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<DailyMetricEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: DailyMetricEntity)

    @Query("DELETE FROM daily_metrics")
    suspend fun clearAll()
}

@Dao
interface ActivityDao {
    @Query("SELECT * FROM activities ORDER BY dateIso DESC")
    fun observeAll(): Flow<List<ActivityEntity>>

    @Query("SELECT * FROM activities ORDER BY dateIso DESC")
    suspend fun getAll(): List<ActivityEntity>

    @Query("SELECT * FROM activities WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ActivityEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ActivityEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<ActivityEntity>)

    @Query("UPDATE activities SET rpe = :rpe, feeling = :feeling WHERE id = :id")
    suspend fun updateRpeAndFeeling(id: String, rpe: Int?, feeling: Int?)

    @Query("UPDATE activities SET gearId = :gearId WHERE id = :id")
    suspend fun updateGear(id: String, gearId: String?)

    @Query("DELETE FROM activities")
    suspend fun clearAll()
}

@Dao
interface GearDao {
    @Query("SELECT * FROM gear_items ORDER BY isArchived ASC, createdAtEpochMs ASC")
    fun observeAll(): Flow<List<GearEntity>>

    @Query("SELECT * FROM gear_items ORDER BY isArchived ASC, createdAtEpochMs ASC")
    suspend fun getAll(): List<GearEntity>

    @Query("SELECT COUNT(*) FROM gear_items")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: GearEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<GearEntity>)

    @Query("DELETE FROM gear_items WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM gear_items")
    suspend fun clearAll()
}

@Dao
interface JournalDao {
    @Query("SELECT * FROM journal_entries ORDER BY dateIso DESC")
    fun observeAll(): Flow<List<JournalEntryEntity>>

    @Query("SELECT * FROM journal_entries ORDER BY dateIso DESC")
    suspend fun getAll(): List<JournalEntryEntity>

    @Query("SELECT * FROM journal_entries WHERE dateIso = :dateIso LIMIT 1")
    suspend fun getByDate(dateIso: String): JournalEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: JournalEntryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entries: List<JournalEntryEntity>)

    @Query("DELETE FROM journal_entries")
    suspend fun clearAll()
}

@Dao
interface CustomTagDao {
    @Query("SELECT * FROM custom_tags ORDER BY isDefault DESC, label ASC")
    fun observeAll(): Flow<List<CustomTagEntity>>

    @Query("SELECT * FROM custom_tags ORDER BY isDefault DESC, label ASC")
    suspend fun getAll(): List<CustomTagEntity>

    @Query("SELECT COUNT(*) FROM custom_tags")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(tag: CustomTagEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(tags: List<CustomTagEntity>)

    @Query("UPDATE custom_tags SET isHidden = :hidden WHERE id = :id")
    suspend fun setHidden(id: String, hidden: Boolean)

    @Query("DELETE FROM custom_tags WHERE id = :id AND isDefault = 0")
    suspend fun deleteCustom(id: String)

    @Query("DELETE FROM custom_tags")
    suspend fun clearAll()
}

@Dao
interface IllnessEpisodeDao {
    @Query("SELECT * FROM illness_episodes ORDER BY startDateIso DESC")
    fun observeAll(): Flow<List<IllnessEpisodeEntity>>

    @Query("SELECT * FROM illness_episodes ORDER BY startDateIso DESC")
    suspend fun getAll(): List<IllnessEpisodeEntity>

    @Query("SELECT * FROM illness_episodes WHERE isActive = 1 ORDER BY startDateIso DESC LIMIT 1")
    suspend fun getActive(): IllnessEpisodeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(episode: IllnessEpisodeEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(episodes: List<IllnessEpisodeEntity>)

    @Query("UPDATE illness_episodes SET isActive = 0, endDateIso = :endDateIso WHERE isActive = 1")
    suspend fun closeActiveEpisodes(endDateIso: String)

    @Query("DELETE FROM illness_episodes")
    suspend fun clearAll()
}
