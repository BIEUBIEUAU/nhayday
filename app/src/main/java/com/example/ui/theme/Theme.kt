package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val KidsJumpColorScheme = lightColorScheme(
    primary = GreenPrimary,
    onPrimary = Color.White,
    primaryContainer = GreenContainer,
    onPrimaryContainer = OnGreenContainer,
    secondary = SkyPrimary,
    onSecondary = Color.White,
    secondaryContainer = SkyContainer,
    onSecondaryContainer = OnSkyContainer,
    tertiary = OrangePrimary,
    onTertiary = Color.White,
    tertiaryContainer = OrangeContainer,
    onTertiaryContainer = OnOrangeContainer,
    background = SurfaceCream,
    onBackground = TextDark,
    surface = SurfaceCard,
    onSurface = TextDark,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = TextMuted,
    outline = OutlineSoft,
    error = BerryRed,
    onError = Color.White,
    errorContainer = BerryRedContainer,
    onErrorContainer = Color(0xFF7F1D1D)
)

val KidsShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun AnhKhoiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KidsJumpColorScheme,
        typography = Typography,
        shapes = KidsShapes,
        content = content
    )
}
