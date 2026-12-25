package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.ActiveWorkoutState
import com.example.ui.components.Bouncy3DButton
import com.example.ui.components.FireworksOverlay
import com.example.ui.components.LocalArtworkImage
import com.example.ui.components.StretchingGuideDialog
import com.example.ui.components.formatClock
import com.example.ui.theme.GreenPrimary
import com.example.ui.theme.OrangeBright
import com.example.ui.theme.OrangeContainer
import com.example.ui.theme.OrangeDeep
import com.example.ui.theme.SkyContainer
import com.example.ui.theme.SkyPrimary
import com.example.ui.theme.SunnyGold
import com.example.ui.theme.SunnyGoldDeep

@Composable
fun SessionCompleteScreen(
    state: ActiveWorkoutState,
    onConfirmSaveVideo: () -> Unit,
    onDeclineSaveVideo: () -> Unit,
    onReturnHome: () -> Unit
) {
    var showStretchDialog by remember { mutableStateOf(false) }

    BackHandler {
        if (!state.showSaveVideoDialog) {
            onReturnHome()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(Color(0xFF38BDF8), Color(0xFFDCFCE7), Color(0xFFF3FBF7)))
            )
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 540.dp)
                .align(Alignment.Center)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "CHÚC MỪNG NHÀ VÔ ĐỊCH!",
                    style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "Con đã vận động thật vui và khỏe mạnh!",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFF064E3B),
                    textAlign = TextAlign.Center
                )
            }

            LocalArtworkImage(
                resId = R.drawable.img_champion_trophy,
                contentDescription = "Cúp vàng nhà vô địch nhảy dây",
                modifier = Modifier
                    .size(210.dp)
                    .clip(RoundedCornerShape(32.dp))
            )

            Surface(
                shape = RoundedCornerShape(26.dp),
                color = Color.White,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        SummaryStat("Tổng nhảy", "${state.totalSessionJumps} cái", GreenPrimary)
                        SummaryStat("Số lượt", "${state.setsCompleted}/${state.totalSetsPlanned}", SkyPrimary)
                        SummaryStat("Thời gian", formatClock(state.elapsedWorkoutSeconds), OrangeBright)
                    }
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = OrangeContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.MonetizationOn, null, tint = SunnyGoldDeep, modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "+${state.sessionCoinsEarned} xu thưởng đã lưu!",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = OrangeDeep
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(
                    onClick = { showStretchDialog = true },
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = SkyContainer,
                        contentColor = SkyPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("open_stretching_btn")
                ) {
                    Icon(Icons.Rounded.SelfImprovement, null)
                    Spacer(Modifier.width(8.dp))
                    Text("Tập giãn cơ nhẹ nhàng", style = MaterialTheme.typography.labelLarge)
                }

                Bouncy3DButton(
                    text = "VỀ TRANG CHỦ",
                    icon = Icons.Rounded.Home,
                    containerColor = GreenPrimary,
                    shadowColor = Color(0xFF15803D),
                    onClick = onReturnHome,
                    modifier = Modifier.testTag("return_home_button")
                )
            }
        }

        FireworksOverlay(
            visible = state.showMilestoneFireworks,
            bannerText = null,
            modifier = Modifier.fillMaxSize()
        )
    }

    // REQUIRED EXACT SAVE VIDEO CONFIRMATION DIALOG
    if (state.showSaveVideoDialog) {
        AlertDialog(
            onDismissRequest = { /* User must choose explicitly */ },
            shape = RoundedCornerShape(28.dp),
            icon = {
                Icon(Icons.Rounded.Videocam, null, tint = OrangeBright, modifier = Modifier.size(36.dp))
            },
            title = {
                Text(
                    "BẠN CÓ MUỐN LƯU VIDEO BUỔI TẬP KHÔNG?",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Text(
                    "Video chỉ lưu cục bộ vào thư viện điện thoại khi bạn đồng ý, tuyệt đối không tải lên internet. Nếu không lưu, bản ghi tạm sẽ được xóa ngay.",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                Button(
                    onClick = onConfirmSaveVideo,
                    colors = ButtonDefaults.buttonColors(containerColor = GreenPrimary),
                    modifier = Modifier.testTag("dialog_save_video_yes")
                ) {
                    Text("LƯU VIDEO")
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = onDeclineSaveVideo,
                    modifier = Modifier.testTag("dialog_save_video_no")
                ) {
                    Text("KHÔNG LƯU")
                }
            }
        )
    }

    if (showStretchDialog) {
        StretchingGuideDialog(onDismiss = { showStretchDialog = false })
    }
}

@Composable
private fun SummaryStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = color)
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
