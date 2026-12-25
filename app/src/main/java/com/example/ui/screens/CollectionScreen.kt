package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CollectibleCategory
import com.example.data.CollectibleItem
import com.example.data.GamificationCatalog
import com.example.data.MissionDef
import com.example.data.MissionType
import com.example.data.WorkoutStatsSummary
import com.example.data.local.UserSettings
import com.example.ui.components.CoinPillBadge
import com.example.ui.components.LocalArtworkImage
import com.example.ui.components.collectibleIcon
import com.example.ui.theme.GreenBright
import com.example.ui.theme.GreenContainer
import com.example.ui.theme.GreenPrimary
import com.example.ui.theme.OrangeBright
import com.example.ui.theme.OrangeContainer
import com.example.ui.theme.OrangeDeep
import com.example.ui.theme.SkyContainer
import com.example.ui.theme.SkyPrimary
import com.example.ui.theme.SunnyGold
import com.example.ui.theme.SunnyGoldDeep
import com.example.ui.theme.SurfaceCream
import com.example.ui.theme.SurfaceSkyTint

@Composable
fun CollectionScreen(
    settings: UserSettings,
    stats: WorkoutStatsSummary,
    unlockedIds: Set<String>,
    onUnlockOrEquip: (CollectibleItem) -> Unit,
    onClaimMission: (MissionDef) -> Unit,
    onClaimWeeklyBonus: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedCategory by remember { mutableStateOf(CollectibleCategory.PET) }
    val level = remember(settings.totalLifetimeJumps) {
        GamificationCatalog.resolveLevel(settings.totalLifetimeJumps)
    }
    val nextMin = level.nextMinJumps
    val levelProgress = if (nextMin != null) {
        ((settings.totalLifetimeJumps - level.minJumps).toFloat() / (nextMin - level.minJumps).coerceAtLeast(1))
            .coerceIn(0f, 1f)
    } else 1f

    val categoryItems = remember(selectedCategory) {
        GamificationCatalog.collectibles.filter { it.category == selectedCategory }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(SurfaceSkyTint, SurfaceCream)))
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .align(Alignment.TopCenter),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Bộ sưu tập & Phần thưởng",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold)
                    )
                    CoinPillBadge(coins = settings.coins)
                }
            }

            // Cute Pets Banner
            item {
                LocalArtworkImage(
                    resId = R.drawable.img_pets_banner,
                    contentDescription = "Bộ sưu tập thú cưng thể thao dễ thương",
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(26.dp))
                )
            }

            // Level Progress Card
            item {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White,
                    shadowElevation = 2.dp,
                    border = BorderStroke(2.dp, level.badgeColor.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(shape = CircleShape, color = level.badgeColor.copy(alpha = 0.2f), modifier = Modifier.size(44.dp)) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.EmojiEvents, null, tint = level.badgeColor, modifier = Modifier.size(26.dp))
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text("Cấp ${level.levelIndex}: ${level.title}", style = MaterialTheme.typography.titleLarge)
                                    Text(
                                        if (nextMin != null) "${settings.totalLifetimeJumps} / $nextMin lần nhảy"
                                        else "Cấp cao nhất! ${settings.totalLifetimeJumps} lần nhảy",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        LinearProgressIndicator(
                            progress = { levelProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp)
                                .clip(CircleShape),
                            color = level.badgeColor,
                            trackColor = level.badgeColor.copy(alpha = 0.16f)
                        )
                        // Mini chip row showing all 5 levels
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            GamificationCatalog.levels.forEach { lv ->
                                val reached = level.levelIndex >= lv.levelIndex
                                Surface(
                                    shape = CircleShape,
                                    color = if (reached) lv.badgeColor.copy(alpha = 0.22f) else Color(0xFFF1F5F9)
                                ) {
                                    Text(
                                        lv.title,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (reached) Color(0xFF0F2922) else Color(0xFF64748B),
                                        fontWeight = if (reached) FontWeight.Bold else FontWeight.Normal,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Weekly Bonus Card
            item {
                val eligible = stats.weeklyActiveDays >= GamificationCatalog.WEEKLY_GOAL_DAYS
                val alreadyClaimed = settings.lastWeeklyBonusWeekKey == stats.weekKey && stats.weekKey.isNotEmpty()
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = OrangeContainer,
                    border = BorderStroke(1.5.dp, SunnyGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.CardGiftcard, null, tint = OrangeDeep, modifier = Modifier.size(30.dp))
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text("Thưởng mục tiêu tuần", style = MaterialTheme.typography.titleMedium, color = OrangeDeep)
                                Text(
                                    "${stats.weeklyActiveDays}/${GamificationCatalog.WEEKLY_GOAL_DAYS} ngày tập tuần này • +${GamificationCatalog.WEEKLY_GOAL_BONUS_COINS} xu",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color(0xFF7C2D12)
                                )
                            }
                        }
                        if (alreadyClaimed) {
                            Icon(Icons.Rounded.CheckCircle, "Đã nhận thưởng tuần", tint = GreenPrimary, modifier = Modifier.size(28.dp))
                        } else {
                            Button(
                                onClick = onClaimWeeklyBonus,
                                enabled = eligible,
                                colors = ButtonDefaults.buttonColors(containerColor = OrangeBright),
                                modifier = Modifier.testTag("claim_weekly_bonus_btn")
                            ) {
                                Text(if (eligible) "Nhận" else "Đang làm")
                            }
                        }
                    }
                }
            }

            // Missions Section
            item {
                Text("Nhiệm vụ nhận xu", style = MaterialTheme.typography.titleLarge)
            }

            items(GamificationCatalog.missions, key = { it.id }) { mission ->
                val currentValue = when (mission.type) {
                    MissionType.BEST_SET_JUMPS -> stats.bestSetJumps
                    MissionType.WEEKLY_DAYS -> stats.weeklyActiveDays
                }
                val completed = currentValue >= mission.targetValue
                val claimed = mission.id in settings.claimedMissionIds
                val progress = (currentValue.toFloat() / mission.targetValue.coerceAtLeast(1)).coerceIn(0f, 1f)

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White,
                    shadowElevation = 1.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(mission.title, style = MaterialTheme.typography.titleMedium)
                            Text(mission.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(CircleShape),
                                color = if (completed) GreenBright else SkyPrimary,
                                trackColor = SkyContainer
                            )
                            Text(
                                "$currentValue / ${mission.targetValue} • Thưởng +${mission.rewardCoins} xu",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (completed) GreenPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        if (claimed) {
                            Icon(Icons.Rounded.CheckCircle, "Đã nhận", tint = GreenPrimary, modifier = Modifier.size(30.dp))
                        } else {
                            Button(
                                onClick = { onClaimMission(mission) },
                                enabled = completed,
                                colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary)
                            ) {
                                Text(if (completed) "Nhận xu" else "Chưa đạt", style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
            }

            // Collectibles Tabs
            item {
                Spacer(Modifier.height(4.dp))
                Text("Tủ đồ & Thú cưng", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CollectibleCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = SkyPrimary,
                                selectedLabelColor = Color.White
                            ),
                            modifier = Modifier.testTag("category_chip_${cat.name.lowercase()}")
                        )
                    }
                }
            }

            items(categoryItems.chunked(2)) { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { item ->
                        val isUnlocked = item.id in unlockedIds
                        val isEquipped = when (item.category) {
                            CollectibleCategory.PET -> settings.equippedPetId == item.id
                            CollectibleCategory.OUTFIT -> settings.equippedOutfitId == item.id
                            CollectibleCategory.CHARACTER -> settings.equippedCharacterId == item.id
                            CollectibleCategory.FRAME -> settings.equippedFrameId == item.id
                        }
                        CollectibleCard(
                            item = item,
                            unlocked = isUnlocked,
                            equipped = isEquipped,
                            onClick = { onUnlockOrEquip(item) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun CollectibleCard(
    item: CollectibleItem,
    unlocked: Boolean,
    equipped: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.White,
        shadowElevation = if (equipped) 6.dp else 2.dp,
        border = BorderStroke(
            width = if (equipped) 2.5.dp else 1.dp,
            color = if (equipped) GreenPrimary else Color(0xFFE2E8F0)
        ),
        modifier = modifier
            .clickable(onClick = onClick)
            .testTag("collectible_${item.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(if (unlocked) item.accentColor.copy(alpha = 0.20f) else Color(0xFFF1F5F9)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = collectibleIcon(item.iconKey),
                    contentDescription = item.name,
                    tint = if (unlocked) item.accentColor else Color(0xFF94A3B8),
                    modifier = Modifier.size(32.dp)
                )
            }
            Text(
                item.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1
            )
            Surface(
                shape = CircleShape,
                color = when {
                    equipped -> GreenContainer
                    unlocked -> SkyContainer
                    else -> OrangeContainer
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    when {
                        equipped -> {
                            Icon(Icons.Rounded.CheckCircle, null, tint = GreenPrimary, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Đang dùng", style = MaterialTheme.typography.labelSmall, color = GreenPrimary)
                        }
                        unlocked -> {
                            Text("Chọn dùng", style = MaterialTheme.typography.labelSmall, color = SkyPrimary)
                        }
                        else -> {
                            Icon(Icons.Rounded.Lock, null, tint = OrangeDeep, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.Rounded.MonetizationOn, null, tint = SunnyGoldDeep, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(2.dp))
                            Text("${item.costCoins}", style = MaterialTheme.typography.labelSmall, color = OrangeDeep)
                        }
                    }
                }
            }
        }
    }
}
