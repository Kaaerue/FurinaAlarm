package com.fontaine.furinaalarm.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import com.fontaine.furinaalarm.model.AppLanguage
import com.fontaine.furinaalarm.model.VibrationPattern
import com.fontaine.furinaalarm.model.WakeMissionType

val LocalLang = staticCompositionLocalOf { AppLanguage.ID }

/** Pilih teks sesuai bahasa aplikasi. Mode Indonesia sengaja diselipi sedikit bahasa Jepang. */
@Composable
@ReadOnlyComposable
fun tr(id: String, en: String): String =
    if (LocalLang.current == AppLanguage.EN) en else id

@Composable
@ReadOnlyComposable
fun isEnglish(): Boolean = LocalLang.current == AppLanguage.EN

@Composable
@ReadOnlyComposable
fun WakeMissionType.localTitle(): String = when (this) {
    WakeMissionType.NONE -> tr(title, "No mission")
    WakeMissionType.MATH -> tr(title, "Quick math")
    WakeMissionType.SHAKE -> tr(title, "Shake the phone")
    WakeMissionType.SALON_MEMORY -> tr(title, "Remember the order")
}

@Composable
@ReadOnlyComposable
fun WakeMissionType.localDescription(): String = when (this) {
    WakeMissionType.NONE -> tr(description, "The alarm can be dismissed right away")
    WakeMissionType.MATH -> tr(description, "Solve an addition problem to stop the alarm")
    WakeMissionType.SHAKE -> tr(description, "Shake the phone until the bar is full")
    WakeMissionType.SALON_MEMORY -> tr(description, "Repeat the sequence of symbols that light up")
}

@Composable
@ReadOnlyComposable
fun WakeMissionType.localBadge(): String = when (this) {
    WakeMissionType.NONE -> tr(badge, "Plain")
    WakeMissionType.MATH -> tr(badge, "Math")
    WakeMissionType.SHAKE -> tr(badge, "Shake")
    WakeMissionType.SALON_MEMORY -> tr(badge, "Memory")
}

@Composable
@ReadOnlyComposable
fun VibrationPattern.localTitle(): String = when (this) {
    VibrationPattern.GENTLE_WAVE -> tr(title, "Gentle")
    VibrationPattern.OPERA_MARCH -> tr(title, "Rhythmic")
    VibrationPattern.HEARTBEAT -> tr(title, "Heartbeat")
    VibrationPattern.OFF -> tr(title, "Off")
}

@Composable
@ReadOnlyComposable
fun dayShort(day: Int): String {
    val en = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    val idn = listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min")
    return (if (isEnglish()) en else idn)[(day - 1).coerceIn(0, 6)]
}
