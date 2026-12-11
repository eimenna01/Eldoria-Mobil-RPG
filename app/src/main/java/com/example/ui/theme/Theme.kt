package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val EldoriaDarkScheme = darkColorScheme(
    primary = RoyalGold,
    onPrimary = ObsidianBg,
    primaryContainer = RunicStone,
    onPrimaryContainer = RoyalGold,
    secondary = SealCyan,
    onSecondary = ObsidianBg,
    secondaryContainer = CitadelSurface,
    onSecondaryContainer = SealCyan,
    tertiary = EmberCrimson,
    onTertiary = TextIvory,
    background = ObsidianBg,
    onBackground = TextIvory,
    surface = CitadelSurface,
    onSurface = TextIvory,
    surfaceVariant = RunicStone,
    onSurfaceVariant = TextMuted,
    outline = SlateBorder,
    error = EmberCrimson,
    onError = TextIvory
)

private val EldoriaShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp)
)

@Composable
fun EldoriaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = EldoriaDarkScheme,
        typography = EldoriaTypography,
        shapes = EldoriaShapes,
        content = content
    )
}
