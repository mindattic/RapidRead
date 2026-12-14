package com.mindattic.rapidread.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.mindattic.rapidread.data.ReaderFont
import com.mindattic.rapidread.data.ReaderSettings

val RapidReadTypography = Typography(
    bodyLarge = TextStyle(
        fontFamily = FontFamily.Default,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    ),
)

/** The flashed word/chunk style, built from the reader's font, size, weight and spacing options. */
fun rsvpWordStyle(settings: ReaderSettings): TextStyle {
    val family = when (settings.font) {
        ReaderFont.SANS -> FontFamily.SansSerif
        ReaderFont.SERIF -> FontFamily.Serif
        ReaderFont.MONO -> FontFamily.Monospace
        ReaderFont.CONDENSED -> FontFamily.SansSerif
        ReaderFont.ROUNDED -> FontFamily.SansSerif
    }
    val weight = when {
        settings.boldWord -> FontWeight.Bold
        settings.font == ReaderFont.ROUNDED -> FontWeight.Light
        else -> FontWeight.Medium
    }
    val baseSpacing = if (settings.font == ReaderFont.CONDENSED) -0.04f else 0f
    return TextStyle(
        fontFamily = family,
        fontWeight = weight,
        fontSize = settings.fontSizeSp.sp,
        letterSpacing = (baseSpacing + settings.letterSpacingPercent / 100f).em,
    )
}
