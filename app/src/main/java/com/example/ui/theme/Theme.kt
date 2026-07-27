package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = AccentLightGrey,
    onPrimary = Color.Black,
    primaryContainer = AccentDarkGrey,
    onPrimaryContainer = Color.White,
    secondary = ShieldGreen,
    onSecondary = Color.Black,
    background = SlateDarkBackground,
    surface = SlateCardSurface,
    onBackground = Color(0xFFF4F4F5),
    onSurface = Color(0xFFFAFAFA),
    surfaceVariant = Color(0xFF27272A),
    onSurfaceVariant = Color(0xFFA1A1AA),
    outline = SlateBorder
)

private val LightColorScheme = lightColorScheme(
    primary = AccentBlack,
    onPrimary = Color.White,
    primaryContainer = AccentLightGrey,
    onPrimaryContainer = AccentBlack,
    secondary = ShieldGreen,
    onSecondary = Color.White,
    background = LightBackground,
    surface = LightSurface,
    onBackground = Color(0xFF09090B),
    onSurface = Color(0xFF18181B),
    surfaceVariant = Color(0xFFF4F4F5),
    onSurfaceVariant = Color(0xFF52525B),
    outline = LightBorder
)

@Composable
fun PeekBrowserTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    accentColorName: String = "classic",
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val primaryColor = remember(accentColorName, darkTheme) {
        when (accentColorName) {
            "blue" -> Color(0xFF24A1DE)
            "pink" -> Color(0xFFEC4899)
            "green" -> Color(0xFF10B981)
            "purple" -> Color(0xFF8B5CF6)
            else -> if (darkTheme) AccentLightGrey else AccentBlack
        }
    }

    val baseColorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val colorScheme = remember(accentColorName, darkTheme) {
        baseColorScheme.copy(primary = primaryColor)
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
