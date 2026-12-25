package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.SavedVideoEntity
import com.example.data.local.UserSettings
import com.example.data.local.VideoRecordMode
import com.example.engine.VideoRecorderManager
import com.example.ui.components.StretchingGuideDialog
import com.example.ui.components.WarmupGuideDialog
import com.example.ui.components.formatClock
import com.example.ui.theme.GreenContainer
import com.example.ui.theme.GreenPrimary
import com.example.ui.theme.OrangeBright
import com.example.ui.theme.OrangeContainer
import com.example.ui.theme.OrangePrimary
import com.example.ui.theme.SkyContainer
import com.example.ui.theme.SkyPrimary
import com.example.ui.theme.SurfaceCream
import com.example.ui.theme.SurfaceSkyTint
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SettingsScreen(
    settings: UserSettings,
    savedVideos: List<SavedVideoEntity>,
    videoRecorder: VideoRecorderManager,
    onUpdateSettings: ((UserSettings) -> UserSettings) -> Unit,
    onTestVoice: () -> Unit,
    onDeleteVideo: (SavedVideoEntity) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showVideosDialog by remember { mutableStateOf(false) }
    var showWarmup by remember { mutableStateOf(false) }
    var showStretch by remember { mutableStateOf(false) }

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
                Text(
                    "Cài đặt",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold)
                )
            }

            // Workout Defaults
            item {
                SettingsCard("Cài đặt buổi tập") {
                    StepperRow(
                        label = "Thời gian nghỉ mặc định",
                        valueText = "${settings.defaultRestSeconds / 60} phút",
                        onMinus = { onUpdateSettings { it.copy(defaultRestSeconds = (it.defaultRestSeconds - 60).coerceAtLeast(60)) } },
                        onPlus = { onUpdateSettings { it.copy(defaultRestSeconds = (it.defaultRestSeconds + 60).coerceAtMost(900)) } }
                    )
                    StepperRow(
                        label = "Số lần nhảy mỗi lượt",
                        valueText = "${settings.defaultTargetJumps} cái",
                        onMinus = { onUpdateSettings { it.copy(defaultTargetJumps = (it.defaultTargetJumps - 50).coerceAtLeast(50)) } },
                        onPlus = { onUpdateSettings { it.copy(defaultTargetJumps = (it.defaultTargetJumps + 50).coerceAtMost(1000)) } }
                    )
                    StepperRow(
                        label = "Số lượt tập mặc định",
                        valueText = "${settings.defaultSetsCount} lượt",
                        onMinus = { onUpdateSettings { it.copy(defaultSetsCount = (it.defaultSetsCount - 1).coerceAtLeast(1)) } },
                        onPlus = { onUpdateSettings { it.copy(defaultSetsCount = (it.defaultSetsCount + 1).coerceAtMost(10)) } }
                    )
                    StepperRow(
                        label = "Mục tiêu vận động hàng ngày",
                        valueText = "${settings.dailyGoalJumps} cái",
                        onMinus = { onUpdateSettings { it.copy(dailyGoalJumps = (it.dailyGoalJumps - 100).coerceAtLeast(100)) } },
                        onPlus = { onUpdateSettings { it.copy(dailyGoalJumps = (it.dailyGoalJumps + 100).coerceAtMost(3000)) } }
                    )
                }
            }

            // Camera, AI & Video Recording
            item {
                SettingsCard("Camera, AI & Ghi video") {
                    ToggleRow(
                        label = "Bật camera trước",
                        subtitle = "Hiển thị hình ảnh trực tiếp khi nhảy",
                        checked = settings.cameraEnabled,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(cameraEnabled = c) } }
                    )
                    ToggleRow(
                        label = "Bật AI tự động đếm nhảy",
                        subtitle = "Xử lý 100% trên thiết bị, không cần mạng",
                        checked = settings.aiCountingEnabled,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(aiCountingEnabled = c) } }
                    )
                    ToggleRow(
                        label = "Tự động bật ghi video khi tập",
                        subtitle = "Luôn hỏi lại trước khi lưu vào thư viện",
                        checked = settings.videoRecordingEnabled,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(videoRecordingEnabled = c) } }
                    )

                    Text("Chế độ quay video:", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp))
                    VideoRecordMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onUpdateSettings { it.copy(videoRecordMode = mode) } }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = settings.videoRecordMode == mode,
                                onClick = { onUpdateSettings { it.copy(videoRecordMode = mode) } }
                            )
                            Column {
                                Text(mode.label, style = MaterialTheme.typography.bodyLarge)
                                Text(mode.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = SkyContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showVideosDialog = true }
                            .testTag("manage_videos_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Videocam, null, tint = SkyPrimary)
                                Spacer(Modifier.width(10.dp))
                                Text("Quản lý video đã lưu (${savedVideos.size})", style = MaterialTheme.typography.titleMedium, color = SkyPrimary)
                            }
                        }
                    }
                }
            }

            // Sound & Vietnamese Voice
            item {
                SettingsCard("Âm thanh & Giọng nói tiếng Việt") {
                    ToggleRow(
                        label = "Nhạc nền lúc nghỉ 5 phút",
                        subtitle = "Nhạc thư giãn nhẹ nhàng, tự nhỏ lại ở 10 giây cuối",
                        checked = settings.bgMusicEnabled,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(bgMusicEnabled = c) } }
                    )
                    ToggleRow(
                        label = "Hiệu ứng & tiếng báo tít tít",
                        subtitle = "Âm thanh đạt mốc và đếm ngược cuối giờ nghỉ",
                        checked = settings.sfxEnabled,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(sfxEnabled = c) } }
                    )
                    ToggleRow(
                        label = "Giọng nói cổ vũ tiếng Việt",
                        subtitle = "Bắt đầu, cố lên, tuyệt vời, chuẩn bị lượt tiếp theo...",
                        checked = settings.voiceEnabled,
                        onCheckedChange = { c -> onUpdateSettings { it.copy(voiceEnabled = c) } }
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.VolumeUp, null, tint = OrangeBright, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Âm lượng: ${(settings.masterVolume * 100).toInt()}%", style = MaterialTheme.typography.titleMedium)
                        }
                        TextButton(onClick = onTestVoice) {
                            Icon(Icons.Rounded.RecordVoiceOver, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Nghe thử")
                        }
                    }
                    Slider(
                        value = settings.masterVolume,
                        onValueChange = { v -> onUpdateSettings { it.copy(masterVolume = v) } },
                        colors = SliderDefaults.colors(
                            thumbColor = OrangeBright,
                            activeTrackColor = OrangeBright
                        )
                    )
                }
            }

            // Safety & Health
            item {
                SettingsCard("An toàn & Sức khỏe trẻ em") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = GreenContainer,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showWarmup = true }
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.HealthAndSafety, null, tint = GreenPrimary)
                                Spacer(Modifier.width(6.dp))
                                Text("Khởi động", style = MaterialTheme.typography.labelLarge, color = GreenPrimary)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = OrangeContainer,
                            modifier = Modifier
                                .weight(1f)
                                .clickable { showStretch = true }
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.SelfImprovement, null, tint = OrangePrimary)
                                Spacer(Modifier.width(6.dp))
                                Text("Giãn cơ", style = MaterialTheme.typography.labelLarge, color = OrangePrimary)
                            }
                        }
                    }
                    Text(
                        "• Không yêu cầu tài khoản đăng nhập.\n• Toàn bộ dữ liệu tập luyện và video được lưu cục bộ trên máy, không tải lên máy chủ.\n• Luôn dừng nghỉ ngay khi trẻ thấy mệt hoặc đau.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    if (showVideosDialog) {
        val fmt = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault()) }
        AlertDialog(
            onDismissRequest = { showVideosDialog = false },
            shape = RoundedCornerShape(26.dp),
            title = { Text("Video đã lưu (${savedVideos.size})", style = MaterialTheme.typography.titleLarge) },
            text = {
                if (savedVideos.isEmpty()) {
                    Text("Chưa có video nào được lưu. Khi quay xong buổi tập và chọn \"LƯU VIDEO\", video sẽ xuất hiện tại đây.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        savedVideos.forEach { video ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = SkyContainer.copy(alpha = 0.6f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${video.totalJumps} cái • ${formatClock(video.durationSeconds)}", style = MaterialTheme.typography.titleMedium)
                                        Text(fmt.format(Date(video.createdAt)), style = MaterialTheme.typography.labelSmall)
                                    }
                                    Row {
                                        IconButton(onClick = {
                                            runCatching {
                                                context.startActivity(videoRecorder.openVideoIntent(video.uriString))
                                            }.onFailure {
                                                onShowMessage("Không tìm thấy ứng dụng phát video trên thiết bị.")
                                            }
                                        }) {
                                            Icon(Icons.Rounded.PlayCircleOutline, "Mở video", tint = SkyPrimary)
                                        }
                                        IconButton(onClick = { onDeleteVideo(video) }) {
                                            Icon(Icons.Rounded.DeleteOutline, "Xóa video", tint = Color(0xFFEF4444))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showVideosDialog = false }) { Text("Đóng") }
            }
        )
    }

    if (showWarmup) WarmupGuideDialog(onDismiss = { showWarmup = false })
    if (showStretch) StretchingGuideDialog(onDismiss = { showStretch = false })
}

@Composable
private fun SettingsCard(title: String, content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge, color = SkyPrimary)
            content()
        }
    }
}

@Composable
private fun StepperRow(
    label: String,
    valueText: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onMinus) {
                Icon(Icons.Rounded.Remove, "Giảm", tint = SkyPrimary)
            }
            Text(valueText, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), color = GreenPrimary)
            IconButton(onClick = onPlus) {
                Icon(Icons.Rounded.Add, "Tăng", tint = SkyPrimary)
            }
        }
    }
}

@Composable
private fun ToggleRow(
    label: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
