package com.mindattic.rapidread.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.mindattic.rapidread.data.ReaderTheme

private val RapidReadDarkScheme = darkColorScheme(
    primary = RapidReadAccent,
    secondary = RapidReadAccentMuted,
    background = RapidReadDarkBackground,
    surface = RapidReadDarkSurface,
)

private val RapidReadLightScheme = lightColorScheme(
    primary = RapidReadAccent,
    secondary = RapidReadAccentMuted,
    background = RapidReadLightBackground,
    surface = RapidReadLightSurface,
)

@Composable
fun RapidReadTheme(
    theme: ReaderTheme = ReaderTheme.SYSTEM,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val useDark = when (theme) {
        ReaderTheme.SYSTEM -> isSystemInDarkTheme()
        ReaderTheme.DARK -> true
        ReaderTheme.LIGHT -> false
    }
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S ->
            if (useDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        useDark -> RapidReadDarkScheme
        else -> RapidReadLightScheme
    }
    MaterialTheme(colorScheme = colorScheme, typography = RapidReadTypography, content = content)
}
