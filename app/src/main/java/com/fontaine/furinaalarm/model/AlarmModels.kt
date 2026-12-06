package com.fontaine.furinaalarm.model

import java.util.UUID

enum class ArkheMode(val displayName: String, val subtitle: String) {
    OUSIA("Ousia", "Velvet Midnight Fontaine"),
    PNEUMA("Pneuma", "Luminous Opera Daylight")
}

enum class WakeMissionType(
    val title: String,
    val description: String,
    val badge: String
) {
    NONE("Tirai Standar", "Matikan alarm dengan satu sentuhan elegan", "Standar"),
    MATH("Sidang Matematika", "Selesaikan hitungan Opera Epiclese untuk berhenti", "Logika"),
    SHAKE("Guncangan Hydro", "Guncangkan ponsel hingga bilah Hydro penuh", "Fisik"),
    SALON_MEMORY("Ujian Salon Solitaire", "Ulangi urutan simbol anggota Salon Solitaire", "Memori")
}

enum class VibrationPattern(val title: String, val timings: LongArray) {
    GENTLE_WAVE("Gelombang Hydro", longArrayOf(0, 350, 250, 450, 400)),
    OPERA_MARCH("Mars Opera Epiclese", longArrayOf(0, 200, 120, 200, 120, 500, 350)),
    HEARTBEAT("Detak Jantung", longArrayOf(0, 150, 100, 250, 600)),
    OFF("Tanpa Getaran", longArrayOf(0))
}

data class AlarmItem(
    val id: String = UUID.randomUUID().toString(),
    val hour: Int = 6,
    val minute: Int = 30,
    val label: String = "Pertunjukan Pagi Fontaine",
    val furinaQuote: String = "Panggung sudah siap! Jangan sampai bintang utamanya terlambat!",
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
    val ringtoneTitle: String = "Nada Alarm Default"
) {
    fun formattedTime(): String = String.format("%02d:%02d", hour, minute)

    fun repeatSummary(): String {
        if (repeatDays.isEmpty()) return "Sekali saja"
        if (repeatDays.size == 7) return "Setiap hari"
        if (repeatDays == setOf(1, 2, 3, 4, 5)) return "Hari kerja (Sen–Jum)"
        if (repeatDays == setOf(6, 7)) return "Akhir pekan (Sab–Min)"
        val names = mapOf(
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
        "Panggung sudah siap! Jangan sampai bintang utamanya terlambat!",
        "Atas nama Hydro Archon, bukalah matamu dan sambut hari ini!",
        "Apakah kau berencana tidur sepanjang sidang berlangsung?! Bangun!",
        "Teh dan macaron tidak akan menunggu selamanya, ayo bersiap!",
        "Setiap hari adalah pertunjukan agung di Fontaine. Tunjukkan pesonamu!"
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
}
