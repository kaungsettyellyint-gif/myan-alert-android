package com.myanalert.android.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.sp
import com.myanalert.android.core.designsystem.R

/**
 * Bundled Noto Sans Myanmar font family across 4 weights so Myanmar Unicode
 * renders identically across Samsung One UI and all Android 8–15 devices.
 */
val NotoSansMyanmarFontFamily: FontFamily = FontFamily(
    Font(resId = R.font.noto_sans_myanmar_regular, weight = FontWeight.Normal),
    Font(resId = R.font.noto_sans_myanmar_medium, weight = FontWeight.Medium),
    Font(resId = R.font.noto_sans_myanmar_semibold, weight = FontWeight.SemiBold),
    Font(resId = R.font.noto_sans_myanmar_bold, weight = FontWeight.Bold),
)

/**
 * Myanmar script uses tall upper vowel signs and stacked subjoined consonants (ပါဌ်ဆင့်).
 * Retaining platform font padding and disabling line-height trim with >= 1.55x line height
 * prevents vertical glyph clipping on high-density displays (e.g., Galaxy S25 Ultra QHD+).
 */
@Suppress("DEPRECATION")
private val MyanmarPlatformTextStyle = PlatformTextStyle(
    includeFontPadding = true,
)

private val MyanmarLineHeightStyle = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None,
)

private fun myanmarTextStyle(
    fontSizeSp: Int,
    lineHeightSp: Int,
    fontWeight: FontWeight,
    letterSpacingSp: Float = 0f,
): TextStyle = TextStyle(
    fontFamily = NotoSansMyanmarFontFamily,
    fontWeight = fontWeight,
    fontSize = fontSizeSp.sp,
    lineHeight = lineHeightSp.sp,
    letterSpacing = letterSpacingSp.sp,
    platformStyle = MyanmarPlatformTextStyle,
    lineHeightStyle = MyanmarLineHeightStyle,
)

val MyanAlertTypography: Typography = Typography(
    displaySmall = myanmarTextStyle(fontSizeSp = 28, lineHeightSp = 44, fontWeight = FontWeight.Bold),
    headlineLarge = myanmarTextStyle(fontSizeSp = 24, lineHeightSp = 38, fontWeight = FontWeight.Bold),
    headlineMedium = myanmarTextStyle(fontSizeSp = 21, lineHeightSp = 34, fontWeight = FontWeight.Bold),
    headlineSmall = myanmarTextStyle(fontSizeSp = 18, lineHeightSp = 30, fontWeight = FontWeight.SemiBold),
    titleLarge = myanmarTextStyle(fontSizeSp = 18, lineHeightSp = 30, fontWeight = FontWeight.SemiBold),
    titleMedium = myanmarTextStyle(fontSizeSp = 16, lineHeightSp = 26, fontWeight = FontWeight.SemiBold),
    titleSmall = myanmarTextStyle(fontSizeSp = 14, lineHeightSp = 23, fontWeight = FontWeight.SemiBold),
    bodyLarge = myanmarTextStyle(fontSizeSp = 15, lineHeightSp = 25, fontWeight = FontWeight.Normal),
    bodyMedium = myanmarTextStyle(fontSizeSp = 14, lineHeightSp = 23, fontWeight = FontWeight.Normal),
    bodySmall = myanmarTextStyle(fontSizeSp = 12, lineHeightSp = 20, fontWeight = FontWeight.Normal),
    labelLarge = myanmarTextStyle(fontSizeSp = 14, lineHeightSp = 22, fontWeight = FontWeight.SemiBold),
    labelMedium = myanmarTextStyle(fontSizeSp = 12, lineHeightSp = 20, fontWeight = FontWeight.Medium),
    labelSmall = myanmarTextStyle(fontSizeSp = 11, lineHeightSp = 18, fontWeight = FontWeight.Medium),
)
