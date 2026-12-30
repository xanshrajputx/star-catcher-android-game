package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val CosmicDarkColorScheme = darkColorScheme(
    primary = StarGold,
    onPrimary = TextOnGold,
    primaryContainer = CosmicPlum,
    onPrimaryContainer = StarGoldLight,
    secondary = NebulaCyan,
    onSecondary = CosmicMidnight,
    secondaryContainer = CosmicRoyalBlue,
    onSecondaryContainer = TextStarlight,
    tertiary = NebulaMagenta,
    onTertiary = TextStarlight,
    background = CosmicMidnight,
    onBackground = TextStarlight,
    surface = CosmicDeep,
    onSurface = TextStarlight,
    surfaceVariant = CosmicViolet,
    onSurfaceVariant = TextMist,
    outline = GlassBorder,
    outlineVariant = LifeLostSlate,
    error = LifeCoral,
    onError = TextStarlight,
)

private val StarCatcherShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp),
)

@Composable
fun StarCatcherTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = CosmicDarkColorScheme,
        typography = Typography,
        shapes = StarCatcherShapes,
        content = content,
    )
}
