package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CatchingPokemon
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Face
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Waves
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.ui.theme.OrangeBright
import com.example.ui.theme.OrangeContainer
import com.example.ui.theme.SunnyGold
import com.example.ui.theme.SunnyGoldDeep

/**
 * Chunky 3D-toy style bouncy button with soft tactile bottom shadow lip.
 */
@Composable
fun Bouncy3DButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    shadowColor: Color = Color(0xFF15803D),
    contentColor: Color = Color.White,
    icon: ImageVector? = null,
    height: Dp = 60.dp,
    enabled: Boolean = true
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val lipOffset by animateDpAsState(
        targetValue = if (pressed) 1.dp else 5.dp,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "lipOffset"
    )
    val contentOffset by animateDpAsState(
        targetValue = if (pressed) 4.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 500f),
        label = "contentOffset"
    )
    val activeBg = if (enabled) containerColor else Color(0xFFBDCBC5)
    val activeShadow = if (enabled) shadowColor else Color(0xFF93A59E)

    Box(
        modifier = modifier
            .height(height + 5.dp)
            .fillMaxWidth()
    ) {
        // 3D bottom lip
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .offset(y = lipOffset + (if (pressed) 3.dp else 0.dp))
                .clip(RoundedCornerShape(24.dp))
                .background(activeShadow)
        )
        // Main top surface
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = activeBg,
            modifier = Modifier
                .fillMaxWidth()
                .height(height)
                .offset(y = contentOffset)
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = null,
                    onClick = onClick
                )
        ) {
            Box(
                modifier = Modifier
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (enabled) 0.22f else 0.05f),
                                Color.Transparent
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(horizontal = 20.dp)
                ) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = contentColor,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                    }
                    Text(
                        text = text,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = contentColor
                    )
                }
            }
        }
    }
}

@Composable
fun CoinPillBadge(
    coins: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = OrangeContainer,
        border = BorderStroke(2.dp, SunnyGold)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.MonetizationOn,
                contentDescription = "Xu thưởng",
                tint = SunnyGoldDeep,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = "$coins xu",
                style = MaterialTheme.typography.labelLarge,
                color = Color(0xFF7C2D12)
            )
        }
    }
}

@Composable
fun LocalArtworkImage(
    resId: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(resId)
    } else {
        null
    }
    AsyncImage(
        model = resId,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = previewPainter,
        contentScale = contentScale,
        modifier = modifier
    )
}

fun formatClock(totalSeconds: Int): String {
    val clamped = totalSeconds.coerceAtLeast(0)
    val mins = clamped / 60
    val secs = clamped % 60
    return "%02d:%02d".format(mins, secs)
}

fun collectibleIcon(iconKey: String): ImageVector = when (iconKey) {
    "pets" -> Icons.Rounded.Pets
    "cat" -> Icons.Rounded.AutoAwesome
    "turtle" -> Icons.Rounded.Eco
    "bird" -> Icons.Rounded.CatchingPokemon
    "shirt" -> Icons.Rounded.Checkroom
    "runner" -> Icons.Rounded.Bolt
    "flash" -> Icons.Rounded.Bolt
    "trophy" -> Icons.Rounded.EmojiEvents
    "face" -> Icons.Rounded.Face
    "rocket" -> Icons.Rounded.RocketLaunch
    "bolt" -> Icons.Rounded.Bolt
    "star" -> Icons.Rounded.Star
    "wb_sunny" -> Icons.Rounded.WbSunny
    "eco" -> Icons.Rounded.Eco
    "waves" -> Icons.Rounded.Waves
    "military_tech" -> Icons.Rounded.MilitaryTech
    else -> Icons.Rounded.Star
}
