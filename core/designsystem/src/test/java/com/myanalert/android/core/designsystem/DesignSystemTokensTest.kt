package com.myanalert.android.core.designsystem

import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.style.LineHeightStyle
import com.myanalert.android.core.designsystem.theme.MyanAlertColors
import com.myanalert.android.core.designsystem.theme.MyanAlertDarkColorScheme
import com.myanalert.android.core.designsystem.theme.MyanAlertLightColorScheme
import com.myanalert.android.core.designsystem.theme.MyanAlertTypography
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DesignSystemTokensTest {

    @Test
    fun brandColorTokensMatchSpecification() {
        assertEquals(0xFFB8862D.toInt(), MyanAlertColors.WarmBurmeseGold.toArgb())
        assertEquals(0xFFFAF6EE.toInt(), MyanAlertColors.WarmIvory.toArgb())
        assertEquals(0xFF0B101B.toInt(), MyanAlertColors.Obsidian.toArgb())
    }

    @Test
    fun lightAndDarkColorSchemesUseExpectedBackgroundsAndGoldPrimary() {
        assertEquals(MyanAlertColors.WarmBurmeseGold, MyanAlertLightColorScheme.primary)
        assertEquals(MyanAlertColors.WarmIvory, MyanAlertLightColorScheme.background)

        assertEquals(MyanAlertColors.BurnishedGold, MyanAlertDarkColorScheme.primary)
        assertEquals(MyanAlertColors.Obsidian, MyanAlertDarkColorScheme.background)
    }

    @Test
    fun burmeseTypographyLineHeightsPreventStackedConsonantClipping() {
        val styles = listOf(
            MyanAlertTypography.displaySmall,
            MyanAlertTypography.headlineLarge,
            MyanAlertTypography.headlineMedium,
            MyanAlertTypography.headlineSmall,
            MyanAlertTypography.titleLarge,
            MyanAlertTypography.titleMedium,
            MyanAlertTypography.titleSmall,
            MyanAlertTypography.bodyLarge,
            MyanAlertTypography.bodyMedium,
            MyanAlertTypography.bodySmall,
            MyanAlertTypography.labelLarge,
            MyanAlertTypography.labelMedium,
            MyanAlertTypography.labelSmall,
        )

        styles.forEach { style ->
            val ratio = style.lineHeight.value / style.fontSize.value
            assertTrue(
                "Expected lineHeight/fontSize >= 1.50f for Burmese stacked glyphs, got $ratio",
                ratio >= 1.50f,
            )
            assertEquals(LineHeightStyle.Trim.None, style.lineHeightStyle?.trim)
        }
    }
}
