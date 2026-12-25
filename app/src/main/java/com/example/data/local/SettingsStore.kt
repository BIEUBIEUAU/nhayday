package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "anh_khoi_settings")

enum class VideoRecordMode(val label: String, val subtitle: String) {
    JUMP_ONLY("Chỉ quay lúc nhảy", "Tự động tạm dừng ghi hình khi nghỉ ngơi"),
    FULL_SESSION("Quay cả buổi tập", "Ghi hình liên tục cả lúc nhảy và nghỉ")
}

data class UserSettings(
    val coins: Int = 0,
    val totalLifetimeJumps: Int = 0,
    val equippedPetId: String = "pet_corgi",
    val equippedOutfitId: String = "outfit_green_sport",
    val equippedCharacterId: String = "char_khoi",
    val equippedFrameId: String = "frame_sunny",
    val claimedMissionIds: Set<String> = emptySet(),
    val lastWeeklyBonusWeekKey: String = "",
    val defaultRestSeconds: Int = 300,
    val defaultTargetJumps: Int = 200,
    val defaultSetsCount: Int = 3,
    val dailyGoalJumps: Int = 600,
    val cameraEnabled: Boolean = true,
    val aiCountingEnabled: Boolean = true,
    val videoRecordingEnabled: Boolean = false,
    val videoRecordMode: VideoRecordMode = VideoRecordMode.JUMP_ONLY,
    val bgMusicEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val voiceEnabled: Boolean = true,
    val masterVolume: Float = 0.85f
)

class SettingsStore(private val context: Context) {
    private object Keys {
        val COINS = intPreferencesKey("coins")
        val LIFETIME_JUMPS = intPreferencesKey("lifetime_jumps")
        val EQUIPPED_PET = stringPreferencesKey("equipped_pet")
        val EQUIPPED_OUTFIT = stringPreferencesKey("equipped_outfit")
        val EQUIPPED_CHARACTER = stringPreferencesKey("equipped_character")
        val EQUIPPED_FRAME = stringPreferencesKey("equipped_frame")
        val CLAIMED_MISSIONS = stringSetPreferencesKey("claimed_missions")
        val LAST_WEEKLY_BONUS = stringPreferencesKey("last_weekly_bonus")
        val DEFAULT_REST_SECONDS = intPreferencesKey("default_rest_seconds")
        val DEFAULT_TARGET_JUMPS = intPreferencesKey("default_target_jumps")
        val DEFAULT_SETS_COUNT = intPreferencesKey("default_sets_count")
        val DAILY_GOAL_JUMPS = intPreferencesKey("daily_goal_jumps")
        val CAMERA_ENABLED = booleanPreferencesKey("camera_enabled")
        val AI_COUNTING_ENABLED = booleanPreferencesKey("ai_counting_enabled")
        val VIDEO_RECORDING_ENABLED = booleanPreferencesKey("video_recording_enabled")
        val VIDEO_RECORD_MODE = stringPreferencesKey("video_record_mode")
        val BG_MUSIC_ENABLED = booleanPreferencesKey("bg_music_enabled")
        val SFX_ENABLED = booleanPreferencesKey("sfx_enabled")
        val VOICE_ENABLED = booleanPreferencesKey("voice_enabled")
        val MASTER_VOLUME = floatPreferencesKey("master_volume")
    }

    val settingsFlow: Flow<UserSettings> = context.settingsDataStore.data.map { prefs ->
        UserSettings(
            coins = prefs[Keys.COINS] ?: 0,
            totalLifetimeJumps = prefs[Keys.LIFETIME_JUMPS] ?: 0,
            equippedPetId = prefs[Keys.EQUIPPED_PET] ?: "pet_corgi",
            equippedOutfitId = prefs[Keys.EQUIPPED_OUTFIT] ?: "outfit_green_sport",
            equippedCharacterId = prefs[Keys.EQUIPPED_CHARACTER] ?: "char_khoi",
            equippedFrameId = prefs[Keys.EQUIPPED_FRAME] ?: "frame_sunny",
            claimedMissionIds = prefs[Keys.CLAIMED_MISSIONS] ?: emptySet(),
            lastWeeklyBonusWeekKey = prefs[Keys.LAST_WEEKLY_BONUS] ?: "",
            defaultRestSeconds = prefs[Keys.DEFAULT_REST_SECONDS] ?: 300,
            defaultTargetJumps = prefs[Keys.DEFAULT_TARGET_JUMPS] ?: 200,
            defaultSetsCount = prefs[Keys.DEFAULT_SETS_COUNT] ?: 3,
            dailyGoalJumps = prefs[Keys.DAILY_GOAL_JUMPS] ?: 600,
            cameraEnabled = prefs[Keys.CAMERA_ENABLED] ?: true,
            aiCountingEnabled = prefs[Keys.AI_COUNTING_ENABLED] ?: true,
            videoRecordingEnabled = prefs[Keys.VIDEO_RECORDING_ENABLED] ?: false,
            videoRecordMode = prefs[Keys.VIDEO_RECORD_MODE]?.let {
                runCatching { VideoRecordMode.valueOf(it) }.getOrNull()
            } ?: VideoRecordMode.JUMP_ONLY,
            bgMusicEnabled = prefs[Keys.BG_MUSIC_ENABLED] ?: true,
            sfxEnabled = prefs[Keys.SFX_ENABLED] ?: true,
            voiceEnabled = prefs[Keys.VOICE_ENABLED] ?: true,
            masterVolume = prefs[Keys.MASTER_VOLUME] ?: 0.85f
        )
    }

    suspend fun addRewards(coinsDelta: Int, jumpsDelta: Int) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.COINS] = (prefs[Keys.COINS] ?: 0) + coinsDelta
            prefs[Keys.LIFETIME_JUMPS] = (prefs[Keys.LIFETIME_JUMPS] ?: 0) + jumpsDelta
        }
    }

    suspend fun spendCoinsAndEquip(cost: Int, category: String, itemId: String): Boolean {
        var success = false
        context.settingsDataStore.edit { prefs ->
            val current = prefs[Keys.COINS] ?: 0
            if (current >= cost) {
                prefs[Keys.COINS] = current - cost
                when (category) {
                    "PET" -> prefs[Keys.EQUIPPED_PET] = itemId
                    "OUTFIT" -> prefs[Keys.EQUIPPED_OUTFIT] = itemId
                    "CHARACTER" -> prefs[Keys.EQUIPPED_CHARACTER] = itemId
                    "FRAME" -> prefs[Keys.EQUIPPED_FRAME] = itemId
                }
                success = true
            }
        }
        return success
    }

    suspend fun equipItem(category: String, itemId: String) {
        context.settingsDataStore.edit { prefs ->
            when (category) {
                "PET" -> prefs[Keys.EQUIPPED_PET] = itemId
                "OUTFIT" -> prefs[Keys.EQUIPPED_OUTFIT] = itemId
                "CHARACTER" -> prefs[Keys.EQUIPPED_CHARACTER] = itemId
                "FRAME" -> prefs[Keys.EQUIPPED_FRAME] = itemId
            }
        }
    }

    suspend fun claimMission(missionId: String, rewardCoins: Int) {
        context.settingsDataStore.edit { prefs ->
            val current = prefs[Keys.CLAIMED_MISSIONS] ?: emptySet()
            if (missionId !in current) {
                prefs[Keys.CLAIMED_MISSIONS] = current + missionId
                prefs[Keys.COINS] = (prefs[Keys.COINS] ?: 0) + rewardCoins
            }
        }
    }

    suspend fun claimWeeklyBonus(weekKey: String, rewardCoins: Int): Boolean {
        var awarded = false
        context.settingsDataStore.edit { prefs ->
            val last = prefs[Keys.LAST_WEEKLY_BONUS] ?: ""
            if (last != weekKey) {
                prefs[Keys.LAST_WEEKLY_BONUS] = weekKey
                prefs[Keys.COINS] = (prefs[Keys.COINS] ?: 0) + rewardCoins
                awarded = true
            }
        }
        return awarded
    }

    suspend fun updateSettings(transform: (UserSettings) -> UserSettings) {
        context.settingsDataStore.edit { prefs ->
            val current = UserSettings(
                coins = prefs[Keys.COINS] ?: 0,
                totalLifetimeJumps = prefs[Keys.LIFETIME_JUMPS] ?: 0,
                equippedPetId = prefs[Keys.EQUIPPED_PET] ?: "pet_corgi",
                equippedOutfitId = prefs[Keys.EQUIPPED_OUTFIT] ?: "outfit_green_sport",
                equippedCharacterId = prefs[Keys.EQUIPPED_CHARACTER] ?: "char_khoi",
                equippedFrameId = prefs[Keys.EQUIPPED_FRAME] ?: "frame_sunny",
                claimedMissionIds = prefs[Keys.CLAIMED_MISSIONS] ?: emptySet(),
                lastWeeklyBonusWeekKey = prefs[Keys.LAST_WEEKLY_BONUS] ?: "",
                defaultRestSeconds = prefs[Keys.DEFAULT_REST_SECONDS] ?: 300,
                defaultTargetJumps = prefs[Keys.DEFAULT_TARGET_JUMPS] ?: 200,
                defaultSetsCount = prefs[Keys.DEFAULT_SETS_COUNT] ?: 3,
                dailyGoalJumps = prefs[Keys.DAILY_GOAL_JUMPS] ?: 600,
                cameraEnabled = prefs[Keys.CAMERA_ENABLED] ?: true,
                aiCountingEnabled = prefs[Keys.AI_COUNTING_ENABLED] ?: true,
                videoRecordingEnabled = prefs[Keys.VIDEO_RECORDING_ENABLED] ?: false,
                videoRecordMode = prefs[Keys.VIDEO_RECORD_MODE]?.let {
                    runCatching { VideoRecordMode.valueOf(it) }.getOrNull()
                } ?: VideoRecordMode.JUMP_ONLY,
                bgMusicEnabled = prefs[Keys.BG_MUSIC_ENABLED] ?: true,
                sfxEnabled = prefs[Keys.SFX_ENABLED] ?: true,
                voiceEnabled = prefs[Keys.VOICE_ENABLED] ?: true,
                masterVolume = prefs[Keys.MASTER_VOLUME] ?: 0.85f
            )
            val next = transform(current)
            prefs[Keys.DEFAULT_REST_SECONDS] = next.defaultRestSeconds.coerceIn(30, 900)
            prefs[Keys.DEFAULT_TARGET_JUMPS] = next.defaultTargetJumps.coerceIn(20, 2000)
            prefs[Keys.DEFAULT_SETS_COUNT] = next.defaultSetsCount.coerceIn(1, 10)
            prefs[Keys.DAILY_GOAL_JUMPS] = next.dailyGoalJumps.coerceIn(100, 5000)
            prefs[Keys.CAMERA_ENABLED] = next.cameraEnabled
            prefs[Keys.AI_COUNTING_ENABLED] = next.aiCountingEnabled
            prefs[Keys.VIDEO_RECORDING_ENABLED] = next.videoRecordingEnabled
            prefs[Keys.VIDEO_RECORD_MODE] = next.videoRecordMode.name
            prefs[Keys.BG_MUSIC_ENABLED] = next.bgMusicEnabled
            prefs[Keys.SFX_ENABLED] = next.sfxEnabled
            prefs[Keys.VOICE_ENABLED] = next.voiceEnabled
            prefs[Keys.MASTER_VOLUME] = next.masterVolume.coerceIn(0f, 1f)
        }
    }
}
