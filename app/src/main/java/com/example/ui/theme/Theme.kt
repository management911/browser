package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val BitShieldDarkScheme = darkColorScheme(
    primary = FlameOrangeBright,
    onPrimary = Color.White,
    primaryContainer = FlameOrangeContainerDark,
    onPrimaryContainer = Color(0xFFFFB59D),
    secondary = PrivacyEmerald,
    onSecondary = Color(0xFF002116),
    secondaryContainer = PrivacyEmeraldDark,
    onSecondaryContainer = PrivacyEmeraldLight,
    tertiary = BinaryCyan,
    onTertiary = Color(0xFF002026),
    tertiaryContainer = BinaryCyanDark,
    onTertiaryContainer = BinaryCyanLight,
    background = ObsidianBg,
    onBackground = ObsidianTextPrimary,
    surface = ObsidianSurface,
    onSurface = ObsidianTextPrimary,
    surfaceVariant = ObsidianSurfaceElevated,
    onSurfaceVariant = ObsidianTextSecondary,
    outline = ObsidianBorder,
    outlineVariant = Color(0xFF21262D),
    error = DangerCrimson,
    onError = Color.White
)

private val BitShieldLightScheme = lightColorScheme(
    primary = FlameOrange,
    onPrimary = Color.White,
    primaryContainer = FlameOrangeContainerLight,
    onPrimaryContainer = Color(0xFF5D1806),
    secondary = Color(0xFF059669),
    onSecondary = Color.White,
    secondaryContainer = PrivacyEmeraldLight,
    onSecondaryContainer = Color(0xFF064E3B),
    tertiary = Color(0xFF0891B2),
    onTertiary = Color.White,
    tertiaryContainer = BinaryCyanLight,
    onTertiaryContainer = Color(0xFF0E3A44),
    background = CrispBg,
    onBackground = CrispTextPrimary,
    surface = CrispSurface,
    onSurface = CrispTextPrimary,
    surfaceVariant = CrispSurfaceElevated,
    onSurfaceVariant = CrispTextSecondary,
    outline = CrispBorder,
    outlineVariant = Color(0xFFE5E9F0),
    error = DangerCrimson,
    onError = Color.White
)

@Composable
fun BitShieldTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) BitShieldDarkScheme else BitShieldLightScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content
    )
}
