package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GreenContainer
import com.example.ui.theme.GreenPrimary
import com.example.ui.theme.OrangeContainer
import com.example.ui.theme.OrangePrimary
import com.example.ui.theme.SkyContainer
import com.example.ui.theme.SkyPrimary

private data class ExerciseGuideStep(
    val title: String,
    val detail: String,
    val duration: String,
    val icon: ImageVector,
    val bg: Color,
    val tint: Color
)

@Composable
fun WarmupGuideDialog(
    onDismiss: () -> Unit,
    onStartWorkout: (() -> Unit)? = null
) {
    val steps = listOf(
        ExerciseGuideStep("1. Xoay cổ tay & cổ chân", "Xoay nhẹ nhàng mỗi bên 10 vòng cho khớp dẻo dai.", "30 giây", Icons.Rounded.AccessibilityNew, SkyContainer, SkyPrimary),
        ExerciseGuideStep("2. Nâng gối tại chỗ", "Bước đều, nâng gối vừa phải và vung tay tự nhiên.", "30 giây", Icons.Rounded.DirectionsRun, GreenContainer, GreenPrimary),
        ExerciseGuideStep("3. Nhún nhẹ không dây", "Bật nhẹ trên mũi chân để làm quen nhịp nhảy.", "30 giây", Icons.Rounded.Favorite, OrangeContainer, OrangePrimary),
        ExerciseGuideStep("4. Hít thở sâu & uống chút nước", "Sẵn sàng vui vẻ – thấy mệt hãy nghỉ ngay nhé!", "15 giây", Icons.Rounded.Air, SkyContainer, SkyPrimary)
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.HealthAndSafety, null, tint = GreenPrimary, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(8.dp))
                Text("Khởi động trước khi nhảy", style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Khởi động giúp cơ thể ấm lên, vận động an toàn và nhảy dây thật vui!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                steps.forEach { step ->
                    GuideStepCard(step)
                }
            }
        },
        confirmButton = {
            if (onStartWorkout != null) {
                Button(onClick = onStartWorkout) {
                    Text("Sẵn sàng nhảy!")
                }
            } else {
                Button(onClick = onDismiss) {
                    Text("Đã hiểu")
                }
            }
        },
        dismissButton = {
            if (onStartWorkout != null) {
                TextButton(onClick = onDismiss) { Text("Đóng") }
            }
        }
    )
}

@Composable
fun StretchingGuideDialog(onDismiss: () -> Unit) {
    val steps = listOf(
        ExerciseGuideStep("1. Duỗi bắp chân", "Một chân bước ra sau, ấn nhẹ gót xuống sàn, đổi bên.", "30 giây", Icons.Rounded.SelfImprovement, GreenContainer, GreenPrimary),
        ExerciseGuideStep("2. Căng đùi trước", "Một tay vịn tường, tay kia kéo nhẹ cổ chân ra sau.", "30 giây", Icons.Rounded.AccessibilityNew, SkyContainer, SkyPrimary),
        ExerciseGuideStep("3. Vươn vai & tay ngang", "Đưa tay qua ngực và vươn cao lên trời thư giãn.", "25 giây", Icons.Rounded.Favorite, OrangeContainer, OrangePrimary),
        ExerciseGuideStep("4. Hít thở thật chậm", "Hít vào bằng mũi, thở ra bằng miệng nhẹ nhàng.", "30 giây", Icons.Rounded.Air, SkyContainer, SkyPrimary)
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.SelfImprovement, null, tint = SkyPrimary, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(8.dp))
                Text("Giãn cơ sau khi tập", style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "Giãn cơ nhẹ nhàng giúp đôi chân thoải mái và phục hồi tốt hơn sau buổi tập.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                steps.forEach { GuideStepCard(it) }
                Surface(
                    color = GreenContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Lưu ý: Nhảy dây là hoạt động vui khỏe hỗ trợ thể lực và phát triển tự nhiên khi kết hợp ăn uống đủ chất và ngủ đúng giờ.",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF14532D),
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = onDismiss) { Text("Xong rồi!") }
        }
    )
}

@Composable
private fun GuideStepCard(step: ExerciseGuideStep) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = step.bg.copy(alpha = 0.65f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(Color.White),
                contentAlignment = Alignment.Center
            ) {
                Icon(step.icon, contentDescription = null, tint = step.tint, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(step.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(step.detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Spacer(Modifier.width(6.dp))
            Surface(color = Color.White, shape = RoundedCornerShape(10.dp)) {
                Text(
                    step.duration,
                    style = MaterialTheme.typography.labelSmall,
                    color = step.tint,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun SafetyFatigueDialog(
    onContinueLater: () -> Unit,
    onStopWorkout: () -> Unit,
    onKeepGoing: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onKeepGoing,
        shape = RoundedCornerShape(28.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.HealthAndSafety, null, tint = OrangePrimary, modifier = Modifier.size(28.dp))
                Spacer(Modifier.width(8.dp))
                Text("Con thấy mệt hoặc đau không?", style = MaterialTheme.typography.titleLarge)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Sức khỏe và niềm vui là quan trọng nhất! Không cần phải cố hoàn thành hết mục tiêu nếu con thấy mệt, chóng mặt hoặc đau chân.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    "Hãy uống một ngụm nước và nghỉ ngơi bất cứ lúc nào con muốn nhé!",
                    style = MaterialTheme.typography.bodyMedium,
                    color = GreenPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onStopWorkout,
                colors = ButtonDefaults.buttonColors(containerColor = OrangePrimary)
            ) {
                Text("Dừng nghỉ ngay")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onContinueLater) {
                Text("Tạm dừng")
            }
        }
    )
}
