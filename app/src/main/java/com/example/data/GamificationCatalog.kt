package com.example.data

import androidx.compose.ui.graphics.Color
import com.example.ui.theme.GreenBright
import com.example.ui.theme.OrangeBright
import com.example.ui.theme.SkyBright
import com.example.ui.theme.SoftPurple
import com.example.ui.theme.SunnyGold

data class LevelInfo(
    val levelIndex: Int,
    val title: String,
    val minJumps: Int,
    val nextMinJumps: Int?,
    val badgeColor: Color
)

enum class CollectibleCategory(val label: String, val key: String) {
    PET("Thú cưng", "PET"),
    OUTFIT("Trang phục", "OUTFIT"),
    CHARACTER("Nhân vật", "CHARACTER"),
    FRAME("Khung ảnh", "FRAME")
}

data class CollectibleItem(
    val id: String,
    val name: String,
    val description: String,
    val category: CollectibleCategory,
    val costCoins: Int,
    val accentColor: Color,
    val iconKey: String,
    val isDefaultUnlocked: Boolean = false
)

data class MissionDef(
    val id: String,
    val title: String,
    val subtitle: String,
    val targetValue: Int,
    val rewardCoins: Int,
    val type: MissionType
)

enum class MissionType {
    BEST_SET_JUMPS,
    WEEKLY_DAYS
}

object GamificationCatalog {
    val levels = listOf(
        LevelInfo(1, "Người mới", 0, 500, SkyBright),
        LevelInfo(2, "Chăm chỉ", 500, 1500, GreenBright),
        LevelInfo(3, "Năng động", 1500, 4000, OrangeBright),
        LevelInfo(4, "Siêu nhí", 4000, 10000, SoftPurple),
        LevelInfo(5, "Nhà vô địch nhảy dây", 10000, null, SunnyGold)
    )

    fun resolveLevel(totalJumps: Int): LevelInfo {
        return levels.lastOrNull { totalJumps >= it.minJumps } ?: levels.first()
    }

    fun coinsForSet(targetJumps: Int): Int {
        return when {
            targetJumps >= 500 -> 50
            targetJumps >= 300 -> 30
            targetJumps >= 200 -> 20
            else -> (targetJumps / 10).coerceAtLeast(10)
        }
    }

    const val SESSION_BONUS_COINS = 40
    const val WEEKLY_GOAL_DAYS = 4
    const val WEEKLY_GOAL_BONUS_COINS = 150

    val defaultUnlockedIds = setOf(
        "pet_corgi",
        "outfit_green_sport",
        "char_khoi",
        "frame_sunny"
    )

    val collectibles = listOf(
        // Pets
        CollectibleItem("pet_corgi", "Cún Corgi Năng Động", "Bạn nhỏ vui vẻ luôn cổ vũ mỗi lượt nhảy!", CollectibleCategory.PET, 0, OrangeBright, "pets", true),
        CollectibleItem("pet_kitten", "Mèo Cam Nhanh Nhẹn", "Nhảy cao và tiếp đất siêu êm ái.", CollectibleCategory.PET, 120, Color(0xFFFB923C), "cat"),
        CollectibleItem("pet_turtle", "Rùa Xanh Bền Bỉ", "Chậm mà chắc, hoàn thành đủ mọi lượt tập!", CollectibleCategory.PET, 220, GreenBright, "turtle"),
        CollectibleItem("pet_bird", "Chim Xanh Tự Do", "Bay cao theo từng nhịp dây rộn ràng.", CollectibleCategory.PET, 350, SkyBright, "bird"),
        // Outfits
        CollectibleItem("outfit_green_sport", "Áo Xanh Thể Thao", "Trang phục mặc định mát mẻ và năng động.", CollectibleCategory.OUTFIT, 0, GreenBright, "shirt", true),
        CollectibleItem("outfit_sky_runner", "Bộ Đồ Bầu Trời", "Xanh dương rực rỡ đầy năng lượng buổi sáng.", CollectibleCategory.OUTFIT, 100, SkyBright, "runner"),
        CollectibleItem("outfit_orange_hero", "Áo Cam Siêu Nhí", "Bùng nổ nhiệt huyết như ánh mặt trời.", CollectibleCategory.OUTFIT, 180, OrangeBright, "flash"),
        CollectibleItem("outfit_gold_champ", "Áo Vô Địch Vàng", "Dành cho những người bạn chăm chỉ nhất.", CollectibleCategory.OUTFIT, 420, SunnyGold, "trophy"),
        // Characters
        CollectibleItem("char_khoi", "Bé Khôi Tươi Cười", "Nhân vật chính yêu thích nhảy dây mỗi ngày.", CollectibleCategory.CHARACTER, 0, SkyBright, "face", true),
        CollectibleItem("char_rocket", "Khôi Phi Hành Gia", "Nhảy nhẹ như bước đi trên mặt trăng!", CollectibleCategory.CHARACTER, 200, SoftPurple, "rocket"),
        CollectibleItem("char_ninja", "Khôi Nhanh Chớp", "Đôi chân thoăn thoắt, nhịp dây cực chuẩn.", CollectibleCategory.CHARACTER, 320, OrangeBright, "bolt"),
        CollectibleItem("char_captain", "Đội Trưởng Vui Khỏe", "Luôn truyền năng lượng tích cực cho cả nhà.", CollectibleCategory.CHARACTER, 480, GreenBright, "star"),
        // Frames
        CollectibleItem("frame_sunny", "Khung Nắng Mai", "Khung ảnh ấm áp ghi dấu những buổi tập đầu.", CollectibleCategory.FRAME, 0, SunnyGold, "wb_sunny", true),
        CollectibleItem("frame_emerald", "Khung Rừng Xanh", "Tươi mát và tràn đầy sức sống.", CollectibleCategory.FRAME, 90, GreenBright, "eco"),
        CollectibleItem("frame_ocean", "Khung Sóng Biển", "Mát lành như làn gió xanh mát.", CollectibleCategory.FRAME, 160, SkyBright, "waves"),
        CollectibleItem("frame_champion", "Khung Cúp Vàng", "Hào quang lấp lánh của nhà vô địch!", CollectibleCategory.FRAME, 300, OrangeBright, "military_tech")
    )

    val missions = listOf(
        MissionDef(
            id = "mission_200",
            title = "Hoàn thành 200 lần nhảy",
            subtitle = "Đạt ít nhất 200 cái trong một lượt nhảy",
            targetValue = 200,
            rewardCoins = 50,
            type = MissionType.BEST_SET_JUMPS
        ),
        MissionDef(
            id = "mission_300",
            title = "Hoàn thành 300 lần nhảy",
            subtitle = "Đạt ít nhất 300 cái trong một lượt nhảy",
            targetValue = 300,
            rewardCoins = 80,
            type = MissionType.BEST_SET_JUMPS
        ),
        MissionDef(
            id = "mission_500",
            title = "Hoàn thành 500 lần nhảy",
            subtitle = "Chinh phục mốc siêu nhí 500 cái trong một lượt",
            targetValue = 500,
            rewardCoins = 120,
            type = MissionType.BEST_SET_JUMPS
        ),
        MissionDef(
            id = "mission_weekly_4",
            title = "Tập luyện đủ số ngày trong tuần",
            subtitle = "Hoàn thành ít nhất 4 ngày tập trong tuần này",
            targetValue = WEEKLY_GOAL_DAYS,
            rewardCoins = WEEKLY_GOAL_BONUS_COINS,
            type = MissionType.WEEKLY_DAYS
        )
    )
}
