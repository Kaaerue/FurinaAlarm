package com.fontaine.furinaalarm.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import android.os.Build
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

val FontaineShape = RoundedCornerShape(12.dp)

private val FontaineShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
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
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val isNight = arkheMode == ArkheMode.OUSIA
    val useDynamic = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val context = LocalContext.current

    val colorScheme = when {
        useDynamic && isNight -> dynamicDarkColorScheme(context)
        useDynamic -> dynamicLightColorScheme(context)
        isNight -> NightColorScheme
        else -> DayColorScheme
    }
    val accents = when {
        useDynamic -> FontaineAccentColors(
            gold = colorScheme.tertiary,
            hydroGlow = colorScheme.primary,
            cardBorder = colorScheme.outlineVariant
        )
        isNight -> FontaineAccentColors(gold = NightGold, hydroGlow = NightHydro, cardBorder = NightLine)
        else -> FontaineAccentColors(gold = GildGold, hydroGlow = HydroLight, cardBorder = PaperLine)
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
