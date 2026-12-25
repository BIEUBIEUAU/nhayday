package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "workout_sessions")
data class WorkoutSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val timestamp: Long,
    val targetPerSet: Int,
    val setsCompleted: Int,
    val totalSetsPlanned: Int,
    val totalJumps: Int,
    val durationSeconds: Int,
    val coinsEarned: Int,
    val bestSetJumps: Int
)

@Entity(tableName = "growth_records")
data class GrowthRecordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val dateEpochDay: Long,
    val timestamp: Long,
    val heightCm: Float,
    val weightKg: Float,
    val note: String = ""
)

@Entity(tableName = "unlocked_items")
data class UnlockedItemEntity(
    @PrimaryKey val itemId: String,
    val category: String,
    val unlockedAt: Long
)

@Entity(tableName = "saved_videos")
data class SavedVideoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val uriString: String,
    val durationSeconds: Int,
    val totalJumps: Int,
    val createdAt: Long,
    val isMediaStore: Boolean
)
