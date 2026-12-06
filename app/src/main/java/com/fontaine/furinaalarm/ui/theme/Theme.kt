package com.fontaine.furinaalarm.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.fontaine.furinaalarm.model.ArkheMode

data class FontaineAccentColors(
    val gold: Color,
    val hydroGlow: Color,
    val cardBorder: Color
)

val LocalFontaineAccents = staticCompositionLocalOf {
    FontaineAccentColors(
        gold = OusiaGold,
        hydroGlow = OusiaPrimary,
        cardBorder = OusiaOutline
    )
}

private val OusiaColorScheme = darkColorScheme(
    primary = OusiaPrimary,
    onPrimary = Color(0xFF041428),
    primaryContainer = Color(0xFF163566),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = OusiaSecondary,
    onSecondary = Color(0xFF0A1026),
    secondaryContainer = Color(0xFF232C5C),
    onSecondaryContainer = Color(0xFFE0E7FF),
    tertiary = OusiaGold,
    background = OusiaBg,
    onBackground = OusiaOnBg,
    surface = OusiaSurface,
    onSurface = OusiaOnBg,
    surfaceVariant = OusiaSurfaceHigh,
    onSurfaceVariant = OusiaOnSurfaceVariant,
    outline = OusiaOutline
)

private val PneumaColorScheme = lightColorScheme(
    primary = PneumaPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = PneumaSecondary,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0F2FE),
    onSecondaryContainer = Color(0xFF0C4A6E),
    tertiary = PneumaGold,
    background = PneumaBg,
    onBackground = PneumaOnBg,
    surface = PneumaSurface,
    onSurface = PneumaOnBg,
    surfaceVariant = PneumaSurfaceHigh,
    onSurfaceVariant = PneumaOnSurfaceVariant,
    outline = PneumaOutline
)

@Composable
fun FurinaAlarmTheme(
    arkheMode: ArkheMode = ArkheMode.OUSIA,
    content: @Composable () -> Unit
) {
    val isOusia = arkheMode == ArkheMode.OUSIA
    val colorScheme = if (isOusia) OusiaColorScheme else PneumaColorScheme
    val accents = if (isOusia) {
        FontaineAccentColors(
            gold = OusiaGold,
            hydroGlow = OusiaPrimary,
            cardBorder = OusiaOutline
        )
    } else {
        FontaineAccentColors(
            gold = PneumaGold,
            hydroGlow = PneumaSecondary,
            cardBorder = PneumaOutline
        )
    }

    CompositionLocalProvider(LocalFontaineAccents provides accents) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FontaineTypography,
            content = content
        )
    }
}
