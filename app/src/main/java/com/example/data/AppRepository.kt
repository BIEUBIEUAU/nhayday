package com.example.data

import com.example.data.local.AppDao
import com.example.data.local.GrowthRecordEntity
import com.example.data.local.SavedVideoEntity
import com.example.data.local.SettingsStore
import com.example.data.local.UnlockedItemEntity
import com.example.data.local.UserSettings
import com.example.data.local.WorkoutSessionEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class WorkoutStatsSummary(
    val todayJumps: Int = 0,
    val totalSessions: Int = 0,
    val totalJumps: Int = 0,
    val totalDurationSeconds: Int = 0,
    val totalSetsCompleted: Int = 0,
    val bestSetJumps: Int = 0,
    val streakDays: Int = 0,
    val weeklyActiveDays: Int = 0,
    val weekKey: String = ""
)

class AppRepository(
    private val dao: AppDao,
    private val settingsStore: SettingsStore
) {
    val workouts: Flow<List<WorkoutSessionEntity>> = dao.observeAllWorkouts()
    val growthRecords: Flow<List<GrowthRecordEntity>> = dao.observeAllGrowthRecords()
    val unlockedItemIds: Flow<Set<String>> = dao.observeUnlockedItems().map { list ->
        GamificationCatalog.defaultUnlockedIds + list.map { it.itemId }.toSet()
    }
    val savedVideos: Flow<List<SavedVideoEntity>> = dao.observeSavedVideos()
    val settings: Flow<UserSettings> = settingsStore.settingsFlow

    suspend fun saveWorkout(
        targetPerSet: Int,
        setsCompleted: Int,
        totalSetsPlanned: Int,
        totalJumps: Int,
        durationSeconds: Int,
        coinsEarned: Int,
        bestSetJumps: Int
    ): Long {
        val today = DateUtils.todayEpochDay()
        val id = dao.insertWorkout(
            WorkoutSessionEntity(
                dateEpochDay = today,
                timestamp = System.currentTimeMillis(),
                targetPerSet = targetPerSet,
                setsCompleted = setsCompleted,
                totalSetsPlanned = totalSetsPlanned,
                totalJumps = totalJumps,
                durationSeconds = durationSeconds,
                coinsEarned = coinsEarned,
                bestSetJumps = bestSetJumps
            )
        )
        settingsStore.addRewards(coinsDelta = coinsEarned, jumpsDelta = totalJumps)
        return id
    }

    suspend fun addGrowthRecord(heightCm: Float, weightKg: Float, note: String) {
        dao.insertGrowthRecord(
            GrowthRecordEntity(
                dateEpochDay = DateUtils.todayEpochDay(),
                timestamp = System.currentTimeMillis(),
                heightCm = heightCm,
                weightKg = weightKg,
                note = note.trim()
            )
        )
    }

    suspend fun deleteGrowthRecord(id: Long) {
        dao.deleteGrowthRecord(id)
    }

    suspend fun unlockAndEquip(item: CollectibleItem): Boolean {
        val bought = settingsStore.spendCoinsAndEquip(
            cost = item.costCoins,
            category = item.category.key,
            itemId = item.id
        )
        if (bought) {
            dao.insertUnlockedItem(
                UnlockedItemEntity(
                    itemId = item.id,
                    category = item.category.key,
                    unlockedAt = System.currentTimeMillis()
                )
            )
        }
        return bought
    }

    suspend fun equipItem(item: CollectibleItem) {
        settingsStore.equipItem(item.category.key, item.id)
    }

    suspend fun claimMission(mission: MissionDef) {
        settingsStore.claimMission(mission.id, mission.rewardCoins)
    }

    suspend fun claimWeeklyBonusIfEligible(summary: WorkoutStatsSummary): Boolean {
        if (summary.weeklyActiveDays < GamificationCatalog.WEEKLY_GOAL_DAYS) return false
        return settingsStore.claimWeeklyBonus(
            weekKey = summary.weekKey,
            rewardCoins = GamificationCatalog.WEEKLY_GOAL_BONUS_COINS
        )
    }

    suspend fun saveVideoRecord(video: SavedVideoEntity): Long = dao.insertSavedVideo(video)

    suspend fun deleteVideoRecord(id: Long) = dao.deleteSavedVideo(id)

    suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
        settingsStore.updateSettings(transform)
    }

    companion object {
        fun computeStats(workouts: List<WorkoutSessionEntity>): WorkoutStatsSummary {
            val todayEpoch = DateUtils.todayEpochDay()
            val weekKey = DateUtils.currentWeekKey()
            if (workouts.isEmpty()) {
                return WorkoutStatsSummary(weekKey = weekKey)
            }
            val startOfWeek = DateUtils.startOfCurrentWeekEpochDay()

            val uniqueDays = workouts.map { it.dateEpochDay }.toSortedSet(compareByDescending { it })
            var streak = 0
            var expectedDay = if (uniqueDays.contains(todayEpoch)) todayEpoch else todayEpoch - 1
            for (day in uniqueDays) {
                if (day == expectedDay) {
                    streak++
                    expectedDay--
                } else if (day < expectedDay) {
                    break
                }
            }

            val weeklyDays = workouts
                .filter { it.dateEpochDay in startOfWeek..todayEpoch && it.totalJumps > 0 }
                .map { it.dateEpochDay }
                .distinct()
                .size

            return WorkoutStatsSummary(
                todayJumps = workouts.filter { it.dateEpochDay == todayEpoch }.sumOf { it.totalJumps },
                totalSessions = workouts.size,
                totalJumps = workouts.sumOf { it.totalJumps },
                totalDurationSeconds = workouts.sumOf { it.durationSeconds },
                totalSetsCompleted = workouts.sumOf { it.setsCompleted },
                bestSetJumps = workouts.maxOfOrNull { it.bestSetJumps } ?: 0,
                streakDays = streak,
                weeklyActiveDays = weeklyDays,
                weekKey = weekKey
            )
        }
    }
}
