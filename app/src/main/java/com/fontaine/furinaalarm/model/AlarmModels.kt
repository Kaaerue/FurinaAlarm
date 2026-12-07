package com.fontaine.furinaalarm.model

import java.time.LocalDate
import java.util.UUID

enum class AppLanguage(val label: String) {
    ID("Indonesia + 日本語"),
    EN("English")
}

enum class ArkheMode(val displayName: String, val subtitle: String) {
    OUSIA("Malam", "Tema gelap"),
    PNEUMA("Siang", "Tema terang")
}

enum class WakeMissionType(
    val title: String,
    val description: String,
    val badge: String
) {
    NONE("Tanpa misi", "Alarm langsung bisa dimatikan", "Biasa"),
    MATH("Hitung cepat", "Jawab soal penjumlahan sebelum alarm berhenti", "Hitung"),
    SHAKE("Guncang ponsel", "Guncang ponsel sampai bilah penuh", "Guncang"),
    SALON_MEMORY("Ingat urutan", "Ulangi urutan simbol yang menyala", "Memori")
}

enum class VibrationPattern(val title: String, val timings: LongArray) {
    GENTLE_WAVE("Lembut", longArrayOf(0, 350, 250, 450, 400)),
    OPERA_MARCH("Berirama", longArrayOf(0, 200, 120, 200, 120, 500, 350)),
    HEARTBEAT("Detak", longArrayOf(0, 150, 100, 250, 600)),
    OFF("Mati", longArrayOf(0))
}

data class AlarmItem(
    val id: String = UUID.randomUUID().toString(),
    val hour: Int = 6,
    val minute: Int = 30,
    val label: String = "Alarm",
    val furinaQuote: String = "Bangun. Panggung tidak akan menunggu.",
    val isEnabled: Boolean = true,
    val repeatDays: Set<Int> = emptySet(), // 1 = Senin .. 7 = Minggu (ISO-8601)
    val missionType: WakeMissionType = WakeMissionType.NONE,
    val missionDifficulty: Int = 2, // 1..3
    val snoozeMinutes: Int = 10,
    val maxSnoozeCount: Int = 3,
    val currentSnoozeCount: Int = 0,
    val crescendoSeconds: Int = 20, // Gradual fade-in
    val vibrationPattern: VibrationPattern = VibrationPattern.GENTLE_WAVE,
    val ringtoneUri: String? = null,
    val ringtoneTitle: String = "Nada bawaan",
    val skipDate: String? = null, // yyyy-MM-dd; kemunculan alarm di tanggal ini dilewati
    val dateOverride: String? = null // yyyy-MM-dd; alarm sekali jalan di tanggal tertentu
) {
    fun formattedTime(): String = String.format("%02d:%02d", hour, minute)

    fun repeatSummary(english: Boolean = false): String {
        dateOverride?.let { raw ->
            runCatching {
                val locale = if (english) java.util.Locale.ENGLISH else java.util.Locale.forLanguageTag("id-ID")
                return LocalDate.parse(raw).format(
                    java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy", locale)
                )
            }
        }
        if (repeatDays.isEmpty()) return if (english) "Once" else "Sekali"
        if (repeatDays.size == 7) return if (english) "Every day" else "Setiap hari"
        if (repeatDays == setOf(1, 2, 3, 4, 5)) return if (english) "Mon–Fri" else "Sen–Jum"
        if (repeatDays == setOf(6, 7)) return if (english) "Sat–Sun" else "Sab–Min"
        val names = if (english) mapOf(
            1 to "Mon", 2 to "Tue", 3 to "Wed",
            4 to "Thu", 5 to "Fri", 6 to "Sat", 7 to "Sun"
        ) else mapOf(
            1 to "Sen", 2 to "Sel", 3 to "Rab",
            4 to "Kam", 5 to "Jum", 6 to "Sab", 7 to "Min"
        )
        return repeatDays.sorted().mapNotNull { names[it] }.joinToString(", ")
    }
}

data class WakeStats(
    val totalDismissed: Int = 0,
    val onTimeWakeUps: Int = 0,
    val totalSnoozesUsed: Int = 0,
    val currentStreak: Int = 0,
    val bestStreak: Int = 0
) {
    val onTimePercentage: Int
        get() = if (totalDismissed == 0) 100 else ((onTimeWakeUps * 100f) / totalDismissed).toInt()
}

object FurinaPresets {
    val quotes = listOf(
        "Bangun. Panggung tidak akan menunggu.",
        "Tirai sudah naik. Sekarang giliranmu.",
        "Jangan biarkan penonton menunggu terlalu lama.",
        "Hari ini juga harus jadi pertunjukan yang bagus.",
        "Sudah waktunya. Ayo, tampil."
    )

    val dayLabels = listOf(
        1 to "Sen",
        2 to "Sel",
        3 to "Rab",
        4 to "Kam",
        5 to "Jum",
        6 to "Sab",
        7 to "Min"
    )

    fun quoteOfTheDay(date: LocalDate = LocalDate.now()): String =
        quotes[date.dayOfYear % quotes.size]
}

/** Jumlah sesi fokus Pomodoro yang selesai pada satu hari. */
data class DayCount(
    val date: LocalDate,
    val count: Int
)

/** Catatan satu hari: 0 = belum ada data, 1 = tepat waktu, 2 = memakai snooze. */
data class DayLog(
    val date: LocalDate,
    val status: Int
)

object TimerPresets {
    val items: List<Pair<String, Long>> = listOf(
        "Istirahat 5 mnt" to 5 * 60_000L,
        "Teh 15 mnt" to 15 * 60_000L,
        "Fokus 25 mnt" to 25 * 60_000L,
        "Sesi panjang 45 mnt" to 45 * 60_000L
    )
}

data class TimerUiState(
    val presetName: String = TimerPresets.items[2].first,
    val totalMillis: Long = TimerPresets.items[2].second,
    val remainingMillis: Long = TimerPresets.items[2].second,
    val isRunning: Boolean = false,
    val pomodoro: Boolean = false,
    val onBreak: Boolean = false,
    val pomodoroRound: Int = 1
)

/** Siklus Pomodoro: fokus 25 menit, istirahat 5 menit, dan istirahat panjang 15 menit setiap putaran ke-4. */
object Pomodoro {
    data class Phase(val name: String, val millis: Long, val onBreak: Boolean, val round: Int)

    fun first() = Phase("Fokus 25 mnt", 25 * 60_000L, false, 1)

    fun next(current: Phase): Phase = when {
        current.onBreak -> Phase("Fokus 25 mnt", 25 * 60_000L, false, current.round + 1)
        current.round % 4 == 0 -> Phase("Istirahat panjang 15 mnt", 15 * 60_000L, true, current.round)
        else -> Phase("Istirahat 5 mnt", 5 * 60_000L, true, current.round)
    }
}
