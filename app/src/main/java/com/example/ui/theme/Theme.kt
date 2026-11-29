package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val ObsidianColorScheme = darkColorScheme(
    primary = BurnishedGold,
    onPrimary = ObsidianBg,
    primaryContainer = BurnishedGoldDark,
    onPrimaryContainer = WarmAmberText,
    secondary = EmeraldAccent,
    onSecondary = ObsidianBg,
    secondaryContainer = EmeraldDark,
    onSecondaryContainer = ColorTokens.EmeraldTint,
    tertiary = CrimsonCheck,
    onTertiary = IvoryText,
    background = ObsidianBg,
    onBackground = IvoryText,
    surface = ObsidianSurface,
    onSurface = IvoryText,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = MutedStoneText,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = ObsidianSurfaceHighest,
    outline = ObsidianOutline,
    error = CrimsonCheck,
    onError = IvoryText,
    errorContainer = CrimsonCheckDark,
    onErrorContainer = IvoryText,
)

private val ParchmentColorScheme = lightColorScheme(
    primary = DeepBrass,
    onPrimary = ParchmentSurface,
    primaryContainer = DeepBrassContainer,
    onPrimaryContainer = DeepBrassText,
    secondary = ForestEmerald,
    onSecondary = ParchmentSurface,
    secondaryContainer = ColorTokens.ForestTint,
    onSecondaryContainer = ColorTokens.ForestInk,
    tertiary = CrimsonCheck,
    onTertiary = ParchmentSurface,
    background = ParchmentBg,
    onBackground = CharcoalInk,
    surface = ParchmentSurface,
    onSurface = CharcoalInk,
    surfaceVariant = ParchmentSurfaceHigh,
    onSurfaceVariant = WarmSlateInk,
    surfaceContainerLow = ParchmentSurface,
    surfaceContainer = ParchmentSurfaceHigh,
    surfaceContainerHigh = ParchmentSurfaceHighest,
    outline = ParchmentOutline,
    error = CrimsonCheck,
    onError = ParchmentSurface,
    errorContainer = ColorTokens.CrimsonLightTint,
    onErrorContainer = ColorTokens.CrimsonDarkInk,
)

private object ColorTokens {
    val EmeraldTint = androidx.compose.ui.graphics.Color(0xFFB5EAC9)
    val ForestTint = androidx.compose.ui.graphics.Color(0xFFD5EFE0)
    val ForestInk = androidx.compose.ui.graphics.Color(0xFF0E3922)
    val CrimsonLightTint = androidx.compose.ui.graphics.Color(0xFFFADADA)
    val CrimsonDarkInk = androidx.compose.ui.graphics.Color(0xFF6B1518)
}

@Composable
fun CrownChessTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) ObsidianColorScheme else ParchmentColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content,
    )
}
