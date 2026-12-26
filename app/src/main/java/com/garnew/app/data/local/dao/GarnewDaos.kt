package com.garnew.app.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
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

@Dao
interface BodyMetricDao {
    @Query("SELECT * FROM body_metrics ORDER BY dateIso ASC")
    fun observeAll(): Flow<List<BodyMetricEntity>>

    @Query("SELECT * FROM body_metrics ORDER BY dateIso ASC")
    suspend fun getAll(): List<BodyMetricEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: BodyMetricEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<BodyMetricEntity>)

    @Query("DELETE FROM body_metrics")
    suspend fun clearAll()
}

@Dao
interface HydrationDao {
    @Query("SELECT * FROM hydration_logs ORDER BY timestampEpochMs ASC")
    fun observeAll(): Flow<List<HydrationLogEntity>>

    @Query("SELECT * FROM hydration_logs ORDER BY timestampEpochMs ASC")
    suspend fun getAll(): List<HydrationLogEntity>

    @Query("SELECT COALESCE(SUM(amountMl), 0) FROM hydration_logs WHERE dateIso = :dateIso")
    suspend fun getTotalForDate(dateIso: String): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: HydrationLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<HydrationLogEntity>)

    @Query("DELETE FROM hydration_logs WHERE dateIso = :dateIso AND id = (SELECT MAX(id) FROM hydration_logs WHERE dateIso = :dateIso)")
    suspend fun deleteLatestForDate(dateIso: String)

    @Query("DELETE FROM hydration_logs WHERE dateIso = :dateIso AND source = :source")
    suspend fun deleteByDateAndSource(dateIso: String, source: String)

    @Query("DELETE FROM hydration_logs")
    suspend fun clearAll()
}

@Dao
interface CaffeineDao {
    @Query("SELECT * FROM caffeine_logs ORDER BY timestampEpochMs ASC")
    fun observeAll(): Flow<List<CaffeineLogEntity>>

    @Query("SELECT * FROM caffeine_logs ORDER BY timestampEpochMs ASC")
    suspend fun getAll(): List<CaffeineLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: CaffeineLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<CaffeineLogEntity>)

    @Query("DELETE FROM caffeine_logs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM caffeine_logs")
    suspend fun clearAll()
}

@Dao
interface CycleDao {
    @Query("SELECT * FROM cycle_logs ORDER BY dateIso ASC")
    fun observeAll(): Flow<List<CycleLogEntity>>

    @Query("SELECT * FROM cycle_logs ORDER BY dateIso ASC")
    suspend fun getAll(): List<CycleLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: CycleLogEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<CycleLogEntity>)

    @Query("DELETE FROM cycle_logs WHERE dateIso = :dateIso")
    suspend fun deleteByDate(dateIso: String)

    @Query("DELETE FROM cycle_logs")
    suspend fun clearAll()
}

@Dao
interface SupplementDao {
    @Query("SELECT * FROM supplements WHERE isArchived = 0 ORDER BY timeOfDay ASC, name ASC")
    fun observeAll(): Flow<List<SupplementEntity>>

    @Query("SELECT * FROM supplements ORDER BY timeOfDay ASC, name ASC")
    suspend fun getAll(): List<SupplementEntity>

    @Query("SELECT COUNT(*) FROM supplements")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: SupplementEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<SupplementEntity>)

    @Query("DELETE FROM supplements WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM supplements")
    suspend fun clearAll()

    @Query("SELECT * FROM supplement_intakes ORDER BY dateIso DESC")
    fun observeIntakes(): Flow<List<SupplementIntakeEntity>>

    @Query("SELECT * FROM supplement_intakes ORDER BY dateIso DESC")
    suspend fun getAllIntakes(): List<SupplementIntakeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertIntake(item: SupplementIntakeEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertIntakes(items: List<SupplementIntakeEntity>)

    @Query("DELETE FROM supplement_intakes WHERE dateIso = :dateIso AND supplementId = :supplementId")
    suspend fun deleteIntake(dateIso: String, supplementId: String)

    @Query("DELETE FROM supplement_intakes")
    suspend fun clearAllIntakes()
}

@Dao
interface PainLogDao {
    @Query("SELECT * FROM pain_logs ORDER BY dateIso DESC, id DESC")
    fun observeAll(): Flow<List<PainLogEntity>>

    @Query("SELECT * FROM pain_logs ORDER BY dateIso DESC, id DESC")
    suspend fun getAll(): List<PainLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: PainLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<PainLogEntity>)

    @Query("DELETE FROM pain_logs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM pain_logs")
    suspend fun clearAll()
}

@Dao
interface NapDao {
    @Query("SELECT * FROM nap_logs ORDER BY timestampEpochMs DESC")
    fun observeAll(): Flow<List<NapLogEntity>>

    @Query("SELECT * FROM nap_logs ORDER BY timestampEpochMs DESC")
    suspend fun getAll(): List<NapLogEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: NapLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<NapLogEntity>)

    @Query("DELETE FROM nap_logs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM nap_logs")
    suspend fun clearAll()
}

@Dao
interface StrengthDao {
    @Query("SELECT * FROM strength_sets ORDER BY dateIso DESC, timestampEpochMs DESC")
    fun observeAll(): Flow<List<StrengthSetEntity>>

    @Query("SELECT * FROM strength_sets ORDER BY dateIso DESC, timestampEpochMs DESC")
    suspend fun getAll(): List<StrengthSetEntity>

    @Query("SELECT COUNT(*) FROM strength_sets")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: StrengthSetEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<StrengthSetEntity>)

    @Query("DELETE FROM strength_sets WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM strength_sets")
    suspend fun clearAll()
}

@Dao
interface AiReviewDao {
    @Query("SELECT * FROM ai_reviews ORDER BY timestampEpochMs DESC")
    fun observeAll(): Flow<List<AiReviewEntity>>

    @Query("SELECT * FROM ai_reviews ORDER BY timestampEpochMs DESC")
    suspend fun getAll(): List<AiReviewEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: AiReviewEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(items: List<AiReviewEntity>)

    @Query("DELETE FROM ai_reviews WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM ai_reviews")
    suspend fun clearAll()
}

@Dao
interface AiChatDao {
    @Query("SELECT * FROM ai_chat_messages ORDER BY timestampEpochMs ASC, id ASC")
    fun observeAll(): Flow<List<AiChatMessageEntity>>

    @Query("SELECT * FROM ai_chat_messages ORDER BY timestampEpochMs ASC, id ASC")
    suspend fun getAll(): List<AiChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(item: AiChatMessageEntity): Long

    @Query("DELETE FROM ai_chat_messages")
    suspend fun clearAll()
}
