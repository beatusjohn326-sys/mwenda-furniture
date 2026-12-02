package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val LightColorScheme = lightColorScheme(
    primary = WoodBrownPrimary,
    onPrimary = WoodBrownOnPrimary,
    primaryContainer = WoodBrownContainer,
    onPrimaryContainer = WoodBrownOnContainer,
    secondary = ArtisanGold,
    onSecondary = Color.White,
    secondaryContainer = ArtisanGoldContainer,
    onSecondaryContainer = ArtisanGoldOnContainer,
    background = WarmCreamBackground,
    onBackground = Color(0xFF231B15),
    surface = WarmSurface,
    onSurface = Color(0xFF231B15),
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = Color(0xFF534338),
    outline = WarmOutline
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkWoodPrimary,
    onPrimary = Color(0xFF3B1E06),
    primaryContainer = Color(0xFF4A2D16),
    onPrimaryContainer = Color(0xFFFBEADB),
    secondary = DarkWoodGold,
    onSecondary = Color(0xFF382302),
    secondaryContainer = Color(0xFF4F3815),
    onSecondaryContainer = Color(0xFFFEEFC8),
    background = DarkMahoganyBackground,
    onBackground = Color(0xFFEDE0D4),
    surface = DarkMahoganySurface,
    onSurface = Color(0xFFEDE0D4),
    surfaceVariant = DarkMahoganySurfaceVariant,
    onSurfaceVariant = Color(0xFFD6C8BD),
    outline = Color(0xFF6B584B)
)

@Composable
fun MwendaTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
