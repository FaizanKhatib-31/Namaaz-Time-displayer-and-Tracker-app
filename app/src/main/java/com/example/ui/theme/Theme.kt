package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val ObsidianGoldColorScheme = darkColorScheme(
    primary = SolarGold,
    onPrimary = SolarGoldDarkInk,
    primaryContainer = SolarGold,
    onPrimaryContainer = SolarGoldDarkInk,
    secondary = SolarGoldSoft,
    onSecondary = SolarGoldDarkInk,
    secondaryContainer = ObsidianSurfaceVariant,
    onSecondaryContainer = InkPrimary,
    tertiary = CompassCyanTint,
    onTertiary = SolarGoldDarkInk,
    background = ObsidianBackground,
    onBackground = InkPrimary,
    surface = ObsidianSurface,
    onSurface = InkPrimary,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    outline = ObsidianOutline,
    outlineVariant = ObsidianOutlineVariant,
    error = AlertCoral,
    onError = SolarGoldDarkInk
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = ObsidianGoldColorScheme,
        typography = Typography,
        content = content
    )
}
