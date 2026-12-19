package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val DropZoneDarkColorScheme = darkColorScheme(
    primary = EmberPrimary,
    onPrimary = TextPrimary,
    primaryContainer = EmberDark,
    onPrimaryContainer = TextPrimary,
    secondary = TacticalEmerald,
    onSecondary = ObsidianBg,
    secondaryContainer = EmeraldContainer,
    onSecondaryContainer = TacticalEmerald,
    tertiary = ChampionshipGold,
    onTertiary = ObsidianBg,
    tertiaryContainer = GoldContainer,
    onTertiaryContainer = ChampionshipGold,
    background = ObsidianBg,
    onBackground = TextPrimary,
    surface = ObsidianSurface,
    onSurface = TextPrimary,
    surfaceVariant = ObsidianElevated,
    onSurfaceVariant = TextSecondary,
    surfaceContainerLowest = ObsidianBg,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianElevated,
    surfaceContainerHigh = ObsidianHighlight,
    surfaceContainerHighest = ObsidianBorder,
    outline = ObsidianBorder,
    outlineVariant = ObsidianHighlight,
    error = DangerCrimson,
    onError = TextPrimary,
    errorContainer = DangerContainer,
    onErrorContainer = DangerCrimson,
)

val DropZoneShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(26.dp),
)

@Composable
fun DropZoneTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DropZoneDarkColorScheme,
        typography = DropZoneTypography,
        shapes = DropZoneShapes,
        content = content,
    )
}
