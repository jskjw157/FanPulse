package com.aos.fanpulse.presentation.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFD1ABFF),
    onPrimary = Color(0xFF361263),
    primaryContainer = Color(0xFF422661),
    onPrimaryContainer = Color(0xFFF1DFFF),
    secondary = Color(0xFFFFA6CC),
    background = Color(0xFF15131B),
    surface = Color(0xFF15131B),
    surfaceContainer = Color(0xFF221F2B),
    surfaceContainerHigh = Color(0xFF302C3B),
    onSurface = Color(0xFFF6F3FC),
    onBackground = Color(0xFFF6F3FC),
    onSurfaceVariant = Color(0xFFBBB5C9),
    outlineVariant = Color(0xFF393544)
)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF7624C9),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFF0E5FF),
    onPrimaryContainer = Color(0xFF5A199F),
    secondary = Color(0xFFBA1D64),
    background = Color(0xFFF7F6FA),
    surface = Color(0xFFF7F6FA),
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFEFEDF5),
    onSurface = Color(0xFF201C2B),
    onBackground = Color(0xFF201C2B),
    onSurfaceVariant = Color(0xFF696376),
    outlineVariant = Color(0xFFE7E3EF)
)

@Composable
fun FanPulseTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color is available on Android 12+
    dynamicColor: Boolean = false,
    english: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    CompositionLocalProvider(LocalEnglish provides english) {
        MaterialTheme(colorScheme = colorScheme, typography = Typography, content = content)
    }
}

val LocalEnglish = staticCompositionLocalOf { false }

@Composable
fun uiText(korean: String, english: String): String =
    if (LocalEnglish.current) english else korean
