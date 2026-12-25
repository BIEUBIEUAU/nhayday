package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    // Workouts
    @Query("SELECT * FROM workout_sessions ORDER BY timestamp DESC")
    fun observeAllWorkouts(): Flow<List<WorkoutSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWorkout(session: WorkoutSessionEntity): Long

    @Query("DELETE FROM workout_sessions WHERE id = :id")
    suspend fun deleteWorkout(id: Long)

    // Growth records
    @Query("SELECT * FROM growth_records ORDER BY dateEpochDay ASC, timestamp ASC")
    fun observeAllGrowthRecords(): Flow<List<GrowthRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertGrowthRecord(record: GrowthRecordEntity): Long

    @Query("DELETE FROM growth_records WHERE id = :id")
    suspend fun deleteGrowthRecord(id: Long)

    // Unlocked items
    @Query("SELECT * FROM unlocked_items ORDER BY unlockedAt DESC")
    fun observeUnlockedItems(): Flow<List<UnlockedItemEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertUnlockedItem(item: UnlockedItemEntity)

    // Saved videos
    @Query("SELECT * FROM saved_videos ORDER BY createdAt DESC")
    fun observeSavedVideos(): Flow<List<SavedVideoEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSavedVideo(video: SavedVideoEntity): Long

    @Query("DELETE FROM saved_videos WHERE id = :id")
    suspend fun deleteSavedVideo(id: Long)
}
