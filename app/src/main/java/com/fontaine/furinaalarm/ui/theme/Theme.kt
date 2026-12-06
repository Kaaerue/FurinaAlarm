package com.fontaine.furinaalarm.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.fontaine.furinaalarm.model.ArkheMode

data class FontaineAccentColors(
    val gold: Color,
    val hydroGlow: Color,
    val cardBorder: Color
)

val LocalFontaineAccents = staticCompositionLocalOf {
    FontaineAccentColors(
        gold = GildGold,
        hydroGlow = HydroLight,
        cardBorder = PaperLine
    )
}

val FontaineShape = RoundedCornerShape(4.dp)

private val FontaineShapes = Shapes(
    extraSmall = RoundedCornerShape(2.dp),
    small = RoundedCornerShape(4.dp),
    medium = RoundedCornerShape(4.dp),
    large = RoundedCornerShape(6.dp),
    extraLarge = RoundedCornerShape(6.dp)
)

private val NightColorScheme = darkColorScheme(
    primary = NightHydro,
    onPrimary = NightBg,
    primaryContainer = Color(0xFF243B66),
    onPrimaryContainer = NightInk,
    secondary = NightHydroDeep,
    onSecondary = NightBg,
    secondaryContainer = Color(0xFF223457),
    onSecondaryContainer = NightInk,
    tertiary = NightGold,
    onTertiary = NightBg,
    background = NightBg,
    onBackground = NightInk,
    surface = NightSurface,
    onSurface = NightInk,
    surfaceVariant = NightSurfaceHigh,
    onSurfaceVariant = NightInkSoft,
    outline = NightLine,
    outlineVariant = NightLine
)

private val DayColorScheme = lightColorScheme(
    primary = HydroDeep,
    onPrimary = Color.White,
    primaryContainer = HydroPale,
    onPrimaryContainer = InkNavy,
    secondary = HydroLight,
    onSecondary = Color.White,
    secondaryContainer = HydroPale,
    onSecondaryContainer = InkNavy,
    tertiary = GildGold,
    onTertiary = Color.White,
    background = PaperBg,
    onBackground = InkNavy,
    surface = PaperSurface,
    onSurface = InkNavy,
    surfaceVariant = PaperSurfaceHigh,
    onSurfaceVariant = InkSoft,
    outline = PaperLine,
    outlineVariant = PaperLine
)

@Composable
fun FurinaAlarmTheme(
    arkheMode: ArkheMode = ArkheMode.PNEUMA,
    content: @Composable () -> Unit
) {
    val isNight = arkheMode == ArkheMode.OUSIA
    val colorScheme = if (isNight) NightColorScheme else DayColorScheme
    val accents = if (isNight) {
        FontaineAccentColors(gold = NightGold, hydroGlow = NightHydro, cardBorder = NightLine)
    } else {
        FontaineAccentColors(gold = GildGold, hydroGlow = HydroLight, cardBorder = PaperLine)
    }

    CompositionLocalProvider(LocalFontaineAccents provides accents) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = FontaineTypography,
            shapes = FontaineShapes,
            content = content
        )
    }
}
