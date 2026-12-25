package com.myanalert.android.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

enum class MyanAlertThemeMode {
    LIGHT,
    DARK,
    SYSTEM,
}

val MyanAlertLightColorScheme = lightColorScheme(
    primary = MyanAlertColors.WarmBurmeseGold,
    onPrimary = Color.White,
    primaryContainer = MyanAlertColors.GoldContainerLight,
    onPrimaryContainer = MyanAlertColors.OnGoldContainerLight,
    secondary = MyanAlertColors.DeepBurmeseGold,
    onSecondary = Color.White,
    secondaryContainer = MyanAlertColors.WarmIvoryElevated,
    onSecondaryContainer = MyanAlertColors.InkPrimaryLight,
    tertiary = MyanAlertColors.AdvisoryLight,
    onTertiary = Color.White,
    tertiaryContainer = MyanAlertColors.AdvisoryContainerLight,
    onTertiaryContainer = MyanAlertColors.OnAdvisoryContainerLight,
    error = MyanAlertColors.CriticalLight,
    onError = Color.White,
    errorContainer = MyanAlertColors.CriticalContainerLight,
    onErrorContainer = MyanAlertColors.OnCriticalContainerLight,
    background = MyanAlertColors.WarmIvory,
    onBackground = MyanAlertColors.InkPrimaryLight,
    surface = MyanAlertColors.WarmIvorySurface,
    onSurface = MyanAlertColors.InkPrimaryLight,
    surfaceVariant = MyanAlertColors.WarmIvoryElevated,
    onSurfaceVariant = MyanAlertColors.InkSecondaryLight,
    surfaceContainerLowest = MyanAlertColors.WarmIvorySurface,
    surfaceContainerLow = MyanAlertColors.WarmIvory,
    surfaceContainer = MyanAlertColors.WarmIvoryElevated,
    outline = MyanAlertColors.WarmIvoryOutline,
    outlineVariant = MyanAlertColors.WarmIvoryOutlineSubtle,
)

val MyanAlertDarkColorScheme = darkColorScheme(
    primary = MyanAlertColors.BurnishedGold,
    onPrimary = MyanAlertColors.Obsidian,
    primaryContainer = MyanAlertColors.GoldContainerDark,
    onPrimaryContainer = MyanAlertColors.OnGoldContainerDark,
    secondary = MyanAlertColors.WarmBurmeseGold,
    onSecondary = MyanAlertColors.Obsidian,
    secondaryContainer = MyanAlertColors.ObsidianElevated,
    onSecondaryContainer = MyanAlertColors.InkPrimaryDark,
    tertiary = MyanAlertColors.AdvisoryDark,
    onTertiary = MyanAlertColors.Obsidian,
    tertiaryContainer = MyanAlertColors.AdvisoryContainerDark,
    onTertiaryContainer = MyanAlertColors.OnAdvisoryContainerDark,
    error = MyanAlertColors.CriticalDark,
    onError = MyanAlertColors.Obsidian,
    errorContainer = MyanAlertColors.CriticalContainerDark,
    onErrorContainer = MyanAlertColors.OnCriticalContainerDark,
    background = MyanAlertColors.Obsidian,
    onBackground = MyanAlertColors.InkPrimaryDark,
    surface = MyanAlertColors.ObsidianSurface,
    onSurface = MyanAlertColors.InkPrimaryDark,
    surfaceVariant = MyanAlertColors.ObsidianElevated,
    onSurfaceVariant = MyanAlertColors.InkSecondaryDark,
    surfaceContainerLowest = MyanAlertColors.Obsidian,
    surfaceContainerLow = MyanAlertColors.ObsidianSurface,
    surfaceContainer = MyanAlertColors.ObsidianElevated,
    outline = MyanAlertColors.ObsidianOutline,
    outlineVariant = MyanAlertColors.ObsidianOutlineSubtle,
)

val MyanAlertShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

object MyanAlertTheme {
    val emergencyColors: EmergencyColorPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalEmergencyColors.current
}

@Composable
fun MyanAlertTheme(
    themeMode: MyanAlertThemeMode = MyanAlertThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        MyanAlertThemeMode.LIGHT -> false
        MyanAlertThemeMode.DARK -> true
        MyanAlertThemeMode.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (darkTheme) MyanAlertDarkColorScheme else MyanAlertLightColorScheme
    val emergencyColors = if (darkTheme) DarkEmergencyColors else LightEmergencyColors

    CompositionLocalProvider(
        LocalEmergencyColors provides emergencyColors,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = MyanAlertTypography,
            shapes = MyanAlertShapes,
            content = content,
        )
    }
}
