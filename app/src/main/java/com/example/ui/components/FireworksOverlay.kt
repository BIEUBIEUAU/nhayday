package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.theme.GreenBright
import com.example.ui.theme.OrangeBright
import com.example.ui.theme.SkyBright
import com.example.ui.theme.SoftPurple
import com.example.ui.theme.SunnyGold
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class Spark(
    val originX: Float,
    val originY: Float,
    val angle: Float,
    val speed: Float,
    val radius: Float,
    val color: Color
)

@Composable
fun FireworksOverlay(
    visible: Boolean,
    bannerText: String? = null,
    modifier: Modifier = Modifier
) {
    val progress = remember { Animatable(0f) }
    val sparks = remember(visible) {
        val palette = listOf(SunnyGold, OrangeBright, GreenBright, SkyBright, SoftPurple, Color(0xFFFF4D8D))
        val origins = listOf(0.25f to 0.25f, 0.75f to 0.28f, 0.50f to 0.18f)
        buildList {
            origins.forEach { (ox, oy) ->
                repeat(24) { idx ->
                    val angle = ((idx / 24.0) * 2.0 * PI + Random.nextDouble(-0.15, 0.15)).toFloat()
                    val speed = Random.nextFloat() * 0.28f + 0.10f
                    add(
                        Spark(
                            originX = ox,
                            originY = oy,
                            angle = angle,
                            speed = speed,
                            radius = Random.nextFloat() * 7f + 4f,
                            color = palette.random()
                        )
                    )
                }
            }
        }
    }

    LaunchedEffect(visible) {
        if (visible) {
            progress.snapTo(0f)
            progress.animateTo(1f, animationSpec = tween(durationMillis = 1900, easing = LinearEasing))
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(350)),
        modifier = modifier
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val p = progress.value
                val alpha = (1f - p * p).coerceIn(0f, 1f)
                val gravity = p * p * size.height * 0.18f
                sparks.forEach { s ->
                    val cx = s.originX * size.width + cos(s.angle) * s.speed * size.width * p
                    val cy = s.originY * size.height + sin(s.angle) * s.speed * size.height * p + gravity
                    drawCircle(
                        color = s.color.copy(alpha = alpha),
                        radius = s.radius * (1f - p * 0.4f),
                        center = Offset(cx, cy)
                    )
                }
            }

            if (bannerText != null) {
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = SunnyGold,
                    shadowElevation = 10.dp,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 72.dp)
                ) {
                    Text(
                        text = bannerText,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = Color(0xFF422006),
                        modifier = Modifier
                            .background(SunnyGold)
                            .padding(horizontal = 22.dp, vertical = 10.dp)
                    )
                }
            }
        }
    }
}
