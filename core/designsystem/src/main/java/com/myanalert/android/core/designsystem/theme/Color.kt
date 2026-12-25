package com.myanalert.android.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Myanmar-first brand palette:
 * - Warm Burmese Gold (#B8862D)
 * - Warm Ivory (#FAF6EE)
 * - Deep Obsidian (#0B101B)
 * Plus high-contrast semantic emergency severity colors.
 */
object MyanAlertColors {
    // Primary Brand Colors
    val WarmBurmeseGold = Color(0xFFB8862D)
    val DeepBurmeseGold = Color(0xFF8C6219)
    val BurnishedGold = Color(0xFFE0B454)
    val GoldContainerLight = Color(0xFFF3E6C9)
    val GoldContainerDark = Color(0xFF3A2C12)
    val OnGoldContainerLight = Color(0xFF3B2804)
    val OnGoldContainerDark = Color(0xFFFCE7B2)

    // Light Theme Surfaces (Warm Ivory)
    val WarmIvory = Color(0xFFFAF6EE)
    val WarmIvorySurface = Color(0xFFFFFFFF)
    val WarmIvoryElevated = Color(0xFFF4EDE0)
    val WarmIvoryOutline = Color(0xFFDDCFB4)
    val WarmIvoryOutlineSubtle = Color(0xFFEBE2D0)
    val InkPrimaryLight = Color(0xFF1A1612)
    val InkSecondaryLight = Color(0xFF574E42)

    // Dark Theme Surfaces (Obsidian)
    val Obsidian = Color(0xFF0B101B)
    val ObsidianSurface = Color(0xFF131B2E)
    val ObsidianElevated = Color(0xFF1B253D)
    val ObsidianOutline = Color(0xFF2D3B59)
    val ObsidianOutlineSubtle = Color(0xFF1F2B45)
    val InkPrimaryDark = Color(0xFFF6F0E4)
    val InkSecondaryDark = Color(0xFFB3BCCF)

    // Emergency Semantic Colors (Light)
    val CriticalLight = Color(0xFFB91C1C)
    val CriticalContainerLight = Color(0xFFFEE2E2)
    val OnCriticalContainerLight = Color(0xFF7F1D1D)

    val WarningLight = Color(0xFFB45309)
    val WarningContainerLight = Color(0xFFFEF3C7)
    val OnWarningContainerLight = Color(0xFF78350F)

    val AdvisoryLight = Color(0xFF0369A1)
    val AdvisoryContainerLight = Color(0xFFE0F2FE)
    val OnAdvisoryContainerLight = Color(0xFF0C4A6E)

    val SafeLight = Color(0xFF15803D)
    val SafeContainerLight = Color(0xFFDCFCE7)
    val OnSafeContainerLight = Color(0xFF14532D)

    // Emergency Semantic Colors (Dark)
    val CriticalDark = Color(0xFFF87171)
    val CriticalContainerDark = Color(0xFF450A0A)
    val OnCriticalContainerDark = Color(0xFFFECACA)

    val WarningDark = Color(0xFFFBBF24)
    val WarningContainerDark = Color(0xFF451A03)
    val OnWarningContainerDark = Color(0xFFFDE68A)

    val AdvisoryDark = Color(0xFF38BDF8)
    val AdvisoryContainerDark = Color(0xFF082F49)
    val OnAdvisoryContainerDark = Color(0xFFBAE6FD)

    val SafeDark = Color(0xFF4ADE80)
    val SafeContainerDark = Color(0xFF052E16)
    val OnSafeContainerDark = Color(0xFFBBF7D0)
}

@Immutable
data class EmergencyColorPalette(
    val critical: Color,
    val criticalContainer: Color,
    val onCriticalContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val advisory: Color,
    val advisoryContainer: Color,
    val onAdvisoryContainer: Color,
    val safe: Color,
    val safeContainer: Color,
    val onSafeContainer: Color,
    val goldAccent: Color,
    val goldBorder: Color,
)

val LightEmergencyColors = EmergencyColorPalette(
    critical = MyanAlertColors.CriticalLight,
    criticalContainer = MyanAlertColors.CriticalContainerLight,
    onCriticalContainer = MyanAlertColors.OnCriticalContainerLight,
    warning = MyanAlertColors.WarningLight,
    warningContainer = MyanAlertColors.WarningContainerLight,
    onWarningContainer = MyanAlertColors.OnWarningContainerLight,
    advisory = MyanAlertColors.AdvisoryLight,
    advisoryContainer = MyanAlertColors.AdvisoryContainerLight,
    onAdvisoryContainer = MyanAlertColors.OnAdvisoryContainerLight,
    safe = MyanAlertColors.SafeLight,
    safeContainer = MyanAlertColors.SafeContainerLight,
    onSafeContainer = MyanAlertColors.OnSafeContainerLight,
    goldAccent = MyanAlertColors.WarmBurmeseGold,
    goldBorder = MyanAlertColors.WarmIvoryOutline,
)

val DarkEmergencyColors = EmergencyColorPalette(
    critical = MyanAlertColors.CriticalDark,
    criticalContainer = MyanAlertColors.CriticalContainerDark,
    onCriticalContainer = MyanAlertColors.OnCriticalContainerDark,
    warning = MyanAlertColors.WarningDark,
    warningContainer = MyanAlertColors.WarningContainerDark,
    onWarningContainer = MyanAlertColors.OnWarningContainerDark,
    advisory = MyanAlertColors.AdvisoryDark,
    advisoryContainer = MyanAlertColors.AdvisoryContainerDark,
    onAdvisoryContainer = MyanAlertColors.OnAdvisoryContainerDark,
    safe = MyanAlertColors.SafeDark,
    safeContainer = MyanAlertColors.SafeContainerDark,
    onSafeContainer = MyanAlertColors.OnSafeContainerDark,
    goldAccent = MyanAlertColors.BurnishedGold,
    goldBorder = MyanAlertColors.ObsidianOutline,
)

val LocalEmergencyColors = staticCompositionLocalOf { LightEmergencyColors }
