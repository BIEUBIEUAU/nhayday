package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.GamificationCatalog
import com.example.data.WorkoutStatsSummary
import com.example.data.local.UserSettings
import com.example.ui.components.Bouncy3DButton
import com.example.ui.components.CoinPillBadge
import com.example.ui.components.LocalArtworkImage
import com.example.ui.components.WarmupGuideDialog
import com.example.ui.components.collectibleIcon
import com.example.ui.theme.GreenBright
import com.example.ui.theme.GreenContainer
import com.example.ui.theme.GreenDeep
import com.example.ui.theme.GreenPrimary
import com.example.ui.theme.OrangeBright
import com.example.ui.theme.OrangeContainer
import com.example.ui.theme.OrangeDeep
import com.example.ui.theme.OrangePrimary
import com.example.ui.theme.SkyBright
import com.example.ui.theme.SkyContainer
import com.example.ui.theme.SkyDeep
import com.example.ui.theme.SkyPrimary
import com.example.ui.theme.SurfaceCream
import com.example.ui.theme.SurfaceSkyTint

@Composable
fun HomeScreen(
    settings: UserSettings,
    stats: WorkoutStatsSummary,
    selectedTarget: Int,
    selectedSets: Int,
    onSelectTarget: (Int) -> Unit,
    onSelectSets: (Int) -> Unit,
    onStartWorkout: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showCustomDialog by remember { mutableStateOf(false) }
    var showWarmupDialog by remember { mutableStateOf(false) }

    val level = remember(settings.totalLifetimeJumps) {
        GamificationCatalog.resolveLevel(settings.totalLifetimeJumps)
    }
    val equippedPet = remember(settings.equippedPetId) {
        GamificationCatalog.collectibles.firstOrNull { it.id == settings.equippedPetId }
    }
    val dailyProgress = (stats.todayJumps.toFloat() / settings.dailyGoalJumps.coerceAtLeast(1)).coerceIn(0f, 1f)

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
            // Header: Greeting + Coin badge + Level
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Anh Khôi Vui Khỏe",
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                color = level.badgeColor.copy(alpha = 0.20f),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(
                                    text = "Cấp ${level.levelIndex}: ${level.title}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            if (stats.streakDays > 0) {
                                Spacer(Modifier.width(8.dp))
                                Icon(Icons.Rounded.LocalFireDepartment, null, tint = OrangeBright, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "${stats.streakDays} ngày",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = OrangeDeep
                                )
                            }
                        }
                    }
                    CoinPillBadge(coins = settings.coins)
                }
            }

            // Hero Mascot Banner
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(28.dp))
                ) {
                    LocalArtworkImage(
                        resId = R.drawable.img_hero_jumprope,
                        contentDescription = "Bé Khôi đang nhảy dây vui vẻ",
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xCC064E3B),
                                        Color(0x66064E3B),
                                        Color.Transparent
                                    )
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(18.dp)
                            .widthIn(max = 210.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Cùng nhảy dây\nvui khỏe mỗi ngày!",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                lineHeight = 25.sp
                            ),
                            color = Color.White
                        )
                        if (equippedPet != null) {
                            Surface(
                                color = Color.White.copy(alpha = 0.92f),
                                shape = CircleShape
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = collectibleIcon(equippedPet.iconKey),
                                        contentDescription = null,
                                        tint = equippedPet.accentColor,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = equippedPet.name.substringBefore(" "),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF0F2922),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Daily Goal Progress Card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White,
                    shadowElevation = 2.dp,
                    border = BorderStroke(1.dp, GreenContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.DirectionsRun, null, tint = GreenPrimary, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Mục tiêu hôm nay", style = MaterialTheme.typography.titleMedium)
                            }
                            Text(
                                "${stats.todayJumps} / ${settings.dailyGoalJumps} cái",
                                style = MaterialTheme.typography.labelLarge,
                                color = GreenPrimary
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { dailyProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(12.dp)
                                .clip(CircleShape),
                            color = GreenBright,
                            trackColor = GreenContainer
                        )
                    }
                }
            }

            // 3 Big Exercise Choices + Custom
            item {
                Text(
                    text = "Chọn bài tập nhảy dây",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PresetJumpCard(
                            label = "NHẢY 200 CÁI",
                            subLabel = "Nhẹ nhàng • +20 xu/lượt",
                            selected = selectedTarget == 200,
                            accent = GreenPrimary,
                            container = GreenContainer,
                            onClick = { onSelectTarget(200) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("preset_200_card")
                        )
                        PresetJumpCard(
                            label = "NHẢY 300 CÁI",
                            subLabel = "Vừa sức • +30 xu/lượt",
                            selected = selectedTarget == 300,
                            accent = SkyPrimary,
                            container = SkyContainer,
                            onClick = { onSelectTarget(300) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("preset_300_card")
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        PresetJumpCard(
                            label = "NHẢY 500 CÁI",
                            subLabel = "Siêu nhí • +50 xu/lượt",
                            selected = selectedTarget == 500,
                            accent = OrangePrimary,
                            container = OrangeContainer,
                            onClick = { onSelectTarget(500) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("preset_500_card")
                        )
                        val isCustom = selectedTarget != 200 && selectedTarget != 300 && selectedTarget != 500
                        PresetJumpCard(
                            label = if (isCustom) "$selectedTarget CÁI" else "TÙY CHỈNH",
                            subLabel = "Tự chọn số lần nhảy",
                            selected = isCustom,
                            accent = Color(0xFF7C3AED),
                            container = Color(0xFFEDE9FE),
                            icon = Icons.Rounded.Tune,
                            onClick = { showCustomDialog = true },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("preset_custom_card")
                        )
                    }
                }
            }

            // Sets Selector + Rest info
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color.White,
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Số lượt tập", style = MaterialTheme.typography.titleMedium)
                            val restMin = settings.defaultRestSeconds / 60
                            Text(
                                "Nghỉ $restMin phút giữa các lượt",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = { if (selectedSets > 1) onSelectSets(selectedSets - 1) },
                                modifier = Modifier.testTag("decrease_sets_btn")
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = SkyContainer,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Remove, "Giảm lượt", tint = SkyDeep)
                                    }
                                }
                            }
                            Text(
                                text = "$selectedSets lượt",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                                color = SkyPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp)
                            )
                            IconButton(
                                onClick = { if (selectedSets < 10) onSelectSets(selectedSets + 1) },
                                modifier = Modifier.testTag("increase_sets_btn")
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = SkyContainer,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Add, "Tăng lượt", tint = SkyDeep)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Warm-up safety pill + video badge
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = GreenContainer,
                        modifier = Modifier
                            .weight(1f)
                            .clickable { showWarmupDialog = true }
                            .testTag("warmup_guide_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.HealthAndSafety, null, tint = GreenPrimary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Hướng dẫn khởi động", style = MaterialTheme.typography.labelLarge, color = GreenDeep)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (settings.videoRecordingEnabled) OrangeContainer else SkyContainer,
                        modifier = Modifier.padding(vertical = 0.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Rounded.Videocam,
                                null,
                                tint = if (settings.videoRecordingEnabled) OrangePrimary else SkyPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (settings.videoRecordingEnabled) "Ghi hình BẬT" else "Ghi hình TẮT",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (settings.videoRecordingEnabled) OrangeDeep else SkyDeep
                            )
                        }
                    }
                }
            }

            // GIANT START BUTTON
            item {
                Bouncy3DButton(
                    text = "BẮT ĐẦU",
                    icon = Icons.Rounded.PlayArrow,
                    containerColor = OrangeBright,
                    shadowColor = OrangeDeep,
                    height = 68.dp,
                    onClick = onStartWorkout,
                    modifier = Modifier
                        .padding(top = 4.dp, bottom = 10.dp)
                        .testTag("start_workout_button")
                )
            }
        }
    }

    if (showCustomDialog) {
        var input by remember { mutableStateOf(selectedTarget.toString()) }
        var error by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showCustomDialog = false },
            shape = RoundedCornerShape(26.dp),
            title = { Text("Tùy chỉnh số lần nhảy", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Chọn số lần nhảy mỗi lượt (20 đến 2000 cái):", style = MaterialTheme.typography.bodyMedium)
                    OutlinedTextField(
                        value = input,
                        onValueChange = {
                            input = it.filter(Char::isDigit).take(4)
                            error = null
                        },
                        label = { Text("Số lần nhảy") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = error != null,
                        supportingText = error?.let { msg -> { Text(msg) } }
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    val value = input.toIntOrNull()
                    if (value == null || value !in 20..2000) {
                        error = "Nhập từ 20 đến 2000 nhé!"
                    } else {
                        onSelectTarget(value)
                        showCustomDialog = false
                    }
                }) { Text("Chọn") }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDialog = false }) { Text("Hủy") }
            }
        )
    }

    if (showWarmupDialog) {
        WarmupGuideDialog(
            onDismiss = { showWarmupDialog = false },
            onStartWorkout = {
                showWarmupDialog = false
                onStartWorkout()
            }
        )
    }
}

@Composable
private fun PresetJumpCard(
    label: String,
    subLabel: String,
    selected: Boolean,
    accent: Color,
    container: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null
) {
    val bg by animateColorAsState(if (selected) accent else Color.White, label = "cardBg")
    val fg by animateColorAsState(if (selected) Color.White else accent, label = "cardFg")

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = bg,
        shadowElevation = if (selected) 8.dp else 2.dp,
        border = BorderStroke(if (selected) 0.dp else 2.dp, container),
        modifier = modifier
            .height(112.dp)
            .clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (selected) Color.White.copy(alpha = 0.25f) else container),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon ?: Icons.Rounded.DirectionsRun,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(20.dp)
                    )
                }
                if (selected) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        contentDescription = "Đã chọn",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            Column {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = if (selected) Color.White else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) Color.White.copy(alpha = 0.90f) else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
