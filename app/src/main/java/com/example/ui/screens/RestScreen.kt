package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FastForward
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.ActiveWorkoutState
import com.example.ui.components.Bouncy3DButton
import com.example.ui.components.LocalArtworkImage
import com.example.ui.components.formatClock
import com.example.ui.theme.GreenPrimary
import com.example.ui.theme.OrangeBright
import com.example.ui.theme.OrangeDeep
import com.example.ui.theme.RestSkyBottom
import com.example.ui.theme.RestSkyMiddle
import com.example.ui.theme.RestSkyTop
import com.example.ui.theme.RestUrgentBottom
import com.example.ui.theme.RestUrgentTop
import com.example.ui.theme.SkyDeep
import com.example.ui.theme.SunnyGold

@Composable
fun RestScreen(
    state: ActiveWorkoutState,
    musicEnabled: Boolean,
    onSkipRest: () -> Unit,
    onEndSession: () -> Unit
) {
    BackHandler {
        // Prevent accidental exit during rest countdown
    }

    val isFinalCountdown = state.restRemainingSeconds in 1..10
    val progress = (state.restRemainingSeconds.toFloat() / state.restTotalSeconds.coerceAtLeast(1)).coerceIn(0f, 1f)

    val pulseTransition = rememberInfiniteTransition(label = "restPulse")
    val breathScale by pulseTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isFinalCountdown) 450 else 2200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breathScale"
    )

    val gradientColors = if (isFinalCountdown) {
        listOf(RestUrgentTop, RestUrgentBottom, Color(0xFFFFF7ED))
    } else {
        listOf(RestSkyTop, RestSkyMiddle, RestSkyBottom)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(gradientColors))
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .align(Alignment.Center)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top completion banner
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.92f),
                    shadowElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = GreenPrimary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Đã hoàn thành ${state.setsCompleted}/${state.totalSetsPlanned} lượt",
                            style = MaterialTheme.typography.labelLarge,
                            color = Color(0xFF064E3B)
                        )
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = if (isFinalCountdown) {
                        "CHUẨN BỊ NHẢY LƯỢT TIẾP THEO!"
                    } else {
                        "BẠN ĐÃ HOÀN THÀNH MỘT LƯỢT!"
                    },
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = if (isFinalCountdown) Color.White else SkyDeep,
                    textAlign = TextAlign.Center
                )
            }

            // Cute resting mascot card
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.86f)
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(28.dp))
            ) {
                LocalArtworkImage(
                    resId = R.drawable.img_rest_mascot,
                    contentDescription = "Nhân vật nghỉ ngơi uống nước cùng chú cún",
                    modifier = Modifier.fillMaxSize()
                )
                if (musicEnabled) {
                    Surface(
                        color = Color.White.copy(alpha = 0.88f),
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.MusicNote, null, tint = OrangeBright, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                if (isFinalCountdown) "Giảm nhạc • Báo tít tít" else "Nhạc thư giãn",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color(0xFF0F2922)
                            )
                        }
                    }
                }
            }

            // Countdown Ring Clock / Special 10..1 animation
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(196.dp)
                    .scale(breathScale)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.35f),
                        style = Stroke(width = 18.dp.toPx())
                    )
                    drawArc(
                        color = if (isFinalCountdown) Color.White else OrangeBright,
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        style = Stroke(width = 18.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                AnimatedContent(
                    targetState = if (isFinalCountdown) state.restRemainingSeconds.toString() else formatClock(state.restRemainingSeconds),
                    transitionSpec = { (fadeIn(tween(150)) + scaleIn(initialScale = 0.6f)) togetherWith fadeOut(tween(120)) },
                    label = "restClockAnim"
                ) { displayText ->
                    Text(
                        text = displayText,
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = if (isFinalCountdown) 84.sp else 48.sp,
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = if (isFinalCountdown) Color.White else Color(0xFF0F2922),
                        modifier = Modifier.testTag("rest_countdown_text")
                    )
                }
            }

            // Encouraging tip
            Text(
                text = if (isFinalCountdown) {
                    "Sẵn sàng cầm dây nhảy nào!"
                } else {
                    "Uống vài ngụm nước nhỏ và hít thở sâu nhé!"
                },
                style = MaterialTheme.typography.titleMedium,
                color = if (isFinalCountdown) Color.White else Color(0xFF0F2922),
                textAlign = TextAlign.Center
            )

            // Action Buttons
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Bouncy3DButton(
                    text = "BỎ QUA NGHỈ",
                    icon = Icons.Rounded.FastForward,
                    containerColor = if (isFinalCountdown) Color(0xFF16A34A) else OrangeBright,
                    shadowColor = if (isFinalCountdown) Color(0xFF15803D) else OrangeDeep,
                    height = 56.dp,
                    onClick = onSkipRest,
                    modifier = Modifier.testTag("skip_rest_button")
                )
                OutlinedButton(
                    onClick = onEndSession,
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.White.copy(alpha = 0.85f),
                        contentColor = Color(0xFF7F1D1D)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("end_session_from_rest_button")
                ) {
                    Icon(Icons.Rounded.Stop, null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("KẾT THÚC BUỔI TẬP", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
