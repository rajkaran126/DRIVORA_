package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DrivoraColorScheme = lightColorScheme(
    primary = SteelBlue,
    onPrimary = Color.White,
    primaryContainer = SoftSteelTint,
    onPrimaryContainer = GraphiteBlue,
    secondary = GraphiteBlue,
    onSecondary = FrostWhite,
    secondaryContainer = PearlWhite,
    onSecondaryContainer = CarbonBlack,
    tertiary = MutedGold,
    onTertiary = CarbonBlack,
    background = PearlWhite,
    onBackground = CarbonBlack,
    surface = FrostWhite,
    onSurface = CarbonBlack,
    surfaceVariant = PearlWhite,
    onSurfaceVariant = GraphiteBlue,
    outline = DividerMist,
    outlineVariant = MetallicGrey,
    error = StatusAlertRust,
    onError = Color.White
)

val DrivoraShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun DrivoraTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DrivoraColorScheme,
        typography = DrivoraTypography,
        shapes = DrivoraShapes,
        content = content
    )
}
