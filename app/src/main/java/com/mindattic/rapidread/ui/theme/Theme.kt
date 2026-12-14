package com.mindattic.rapidread.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.mindattic.rapidread.data.ReaderTheme

private val RapidReadDarkScheme = darkColorScheme(
    primary = RapidReadAccentMuted,
    onPrimary = Color(0xFF3B0000),
    secondary = RapidReadAccentMuted,
    background = RapidReadDarkBackground,
    surface = RapidReadDarkSurface,
)

private val RapidReadLightScheme = lightColorScheme(
    primary = Color(0xFFC62828),
    secondary = RapidReadAccent,
    background = RapidReadLightBackground,
    surface = RapidReadLightSurface,
)

private fun custom(dark: Boolean, bg: Long, surface: Long, text: Long, accent: Long, onAccent: Long, variant: Long): ColorScheme {
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = Color(accent), onPrimary = Color(onAccent),
        primaryContainer = Color(variant), onPrimaryContainer = Color(text),
        secondary = Color(accent), onSecondary = Color(onAccent),
        secondaryContainer = Color(variant), onSecondaryContainer = Color(text),
        background = Color(bg), onBackground = Color(text),
        surface = Color(surface), onSurface = Color(text),
        surfaceVariant = Color(variant), onSurfaceVariant = Color(text).copy(alpha = 0.8f),
        surfaceContainer = Color(surface), surfaceContainerHigh = Color(variant),
        surfaceContainerLow = Color(surface), surfaceContainerHighest = Color(variant),
        surfaceContainerLowest = Color(bg),
        outline = Color(text).copy(alpha = 0.5f),
    )
}

/** Whether a theme is dark, for status-bar icons and similar. */
fun ReaderTheme.isDark(systemDark: Boolean): Boolean = when (this) {
    ReaderTheme.SYSTEM -> systemDark
    ReaderTheme.LIGHT, ReaderTheme.SEPIA, ReaderTheme.PAPER, ReaderTheme.HIGH_CONTRAST_LIGHT, ReaderTheme.SOLARIZED_LIGHT -> false
    else -> true
}

@Composable
fun RapidReadTheme(
    theme: ReaderTheme = ReaderTheme.SYSTEM,
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val context = LocalContext.current
    val dynamicAllowed = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val colorScheme = when (theme) {
        ReaderTheme.SYSTEM, ReaderTheme.LIGHT, ReaderTheme.DARK -> {
            val dark = theme.isDark(systemDark)
            when {
                dynamicAllowed -> if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
                dark -> RapidReadDarkScheme
                else -> RapidReadLightScheme
            }
        }
        ReaderTheme.BLACK -> custom(true, 0xFF000000, 0xFF0A0A0A, 0xFFE8E8E8, 0xFFFF6E6E, 0xFF000000, 0xFF1A1A1A)
        ReaderTheme.SEPIA -> custom(false, 0xFFF4ECD8, 0xFFFBF5E6, 0xFF4B3A26, 0xFFA0522D, 0xFFFFFFFF, 0xFFE8DCC0)
        ReaderTheme.PAPER -> custom(false, 0xFFF7F7F2, 0xFFFFFFFF, 0xFF2B2B2B, 0xFF37474F, 0xFFFFFFFF, 0xFFE6E6DF)
        ReaderTheme.HIGH_CONTRAST_DARK -> custom(true, 0xFF000000, 0xFF000000, 0xFFFFFFFF, 0xFFFFFF00, 0xFF000000, 0xFF262626)
        ReaderTheme.HIGH_CONTRAST_LIGHT -> custom(false, 0xFFFFFFFF, 0xFFFFFFFF, 0xFF000000, 0xFF0000CC, 0xFFFFFFFF, 0xFFE0E0E0)
        ReaderTheme.SOLARIZED_LIGHT -> custom(false, 0xFFFDF6E3, 0xFFEEE8D5, 0xFF586E75, 0xFFCB4B16, 0xFFFFFFFF, 0xFFE4DDC8)
        ReaderTheme.SOLARIZED_DARK -> custom(true, 0xFF002B36, 0xFF073642, 0xFF93A1A1, 0xFFB58900, 0xFF002B36, 0xFF0B4452)
        ReaderTheme.MIDNIGHT -> custom(true, 0xFF0B1426, 0xFF132038, 0xFFD6E2F5, 0xFF64B5F6, 0xFF0B1426, 0xFF1C2D4D)
        ReaderTheme.FOREST -> custom(true, 0xFF0F1A12, 0xFF17261B, 0xFFD9E8DC, 0xFF81C784, 0xFF0F1A12, 0xFF22382A)
    }
    // Status/navigation bar icons follow the chosen theme (light icons on dark themes), not the system setting.
    val view = LocalView.current
    val darkTheme = theme.isDark(systemDark)
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }
    MaterialTheme(colorScheme = colorScheme, typography = RapidReadTypography, content = content)
}
