package com.fontaine.furinaalarm.data

import android.content.Context
import com.fontaine.furinaalarm.model.AlarmItem
import com.fontaine.furinaalarm.model.AppLanguage
import com.fontaine.furinaalarm.model.ArkheMode
import com.fontaine.furinaalarm.model.DayCount
import com.fontaine.furinaalarm.model.DayLog
import com.fontaine.furinaalarm.model.VibrationPattern
import com.fontaine.furinaalarm.model.WakeMissionType
import com.fontaine.furinaalarm.model.WakeStats
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

class AlarmRepository(context: Context) {
    private val prefs = context.getSharedPreferences("furina_alarm_prefs", Context.MODE_PRIVATE)

    fun loadAlarms(): List<AlarmItem> {
        val raw = prefs.getString("alarms_json", null) ?: return defaultSeedAlarms()
        return try {
            val array = JSONArray(raw)
            val list = mutableListOf<AlarmItem>()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val daysArr = obj.optJSONArray("repeatDays") ?: JSONArray()
                val days = mutableSetOf<Int>()
                for (j in 0 until daysArr.length()) {
                    days.add(daysArr.getInt(j))
                }
                list.add(
                    AlarmItem(
                        id = obj.getString("id"),
                        hour = obj.getInt("hour"),
                        minute = obj.getInt("minute"),
                        label = obj.optString("label", "Alarm"),
                        furinaQuote = obj.optString("furinaQuote", "Bangun. Panggung tidak akan menunggu."),
                        isEnabled = obj.optBoolean("isEnabled", true),
                        repeatDays = days,
                        missionType = runCatching {
                            WakeMissionType.valueOf(obj.optString("missionType", "NONE"))
                        }.getOrDefault(WakeMissionType.NONE),
                        missionDifficulty = obj.optInt("missionDifficulty", 2),
                        snoozeMinutes = obj.optInt("snoozeMinutes", 10),
                        maxSnoozeCount = obj.optInt("maxSnoozeCount", 3),
                        currentSnoozeCount = obj.optInt("currentSnoozeCount", 0),
                        crescendoSeconds = obj.optInt("crescendoSeconds", 20),
                        vibrationPattern = runCatching {
                            VibrationPattern.valueOf(obj.optString("vibrationPattern", "GENTLE_WAVE"))
                        }.getOrDefault(VibrationPattern.GENTLE_WAVE),
                        ringtoneUri = obj.optString("ringtoneUri", "").ifBlank { null },
                        ringtoneTitle = obj.optString("ringtoneTitle", "Nada bawaan"),
                        skipDate = obj.optString("skipDate", "").ifBlank { null },
                        dateOverride = obj.optString("dateOverride", "").ifBlank { null }
                    )
                )
            }
            list.sortedWith(compareBy({ it.hour }, { it.minute }))
        } catch (e: Exception) {
            defaultSeedAlarms()
        }
    }

    fun saveAlarms(alarms: List<AlarmItem>) {
        val array = JSONArray()
        alarms.forEach { alarm ->
            val obj = JSONObject().apply {
                put("id", alarm.id)
                put("hour", alarm.hour)
                put("minute", alarm.minute)
                put("label", alarm.label)
                put("furinaQuote", alarm.furinaQuote)
                put("isEnabled", alarm.isEnabled)
                put("repeatDays", JSONArray(alarm.repeatDays.toList()))
                put("missionType", alarm.missionType.name)
                put("missionDifficulty", alarm.missionDifficulty)
                put("snoozeMinutes", alarm.snoozeMinutes)
                put("maxSnoozeCount", alarm.maxSnoozeCount)
                put("currentSnoozeCount", alarm.currentSnoozeCount)
                put("crescendoSeconds", alarm.crescendoSeconds)
                put("vibrationPattern", alarm.vibrationPattern.name)
                put("ringtoneUri", alarm.ringtoneUri ?: "")
                put("ringtoneTitle", alarm.ringtoneTitle)
                put("skipDate", alarm.skipDate ?: "")
                put("dateOverride", alarm.dateOverride ?: "")
            }
            array.put(obj)
        }
        prefs.edit().putString("alarms_json", array.toString()).apply()
    }

    fun getAlarmById(id: String): AlarmItem? = loadAlarms().find { it.id == id }

    fun loadArkheMode(): ArkheMode {
        val name = prefs.getString("arkhe_mode", ArkheMode.PNEUMA.name) ?: ArkheMode.PNEUMA.name
        return runCatching { ArkheMode.valueOf(name) }.getOrDefault(ArkheMode.PNEUMA)
    }

    fun saveArkheMode(mode: ArkheMode) {
        prefs.edit().putString("arkhe_mode", mode.name).apply()
    }

    fun loadStats(): WakeStats {
        return WakeStats(
            totalDismissed = prefs.getInt("stat_total_dismissed", 0),
            onTimeWakeUps = prefs.getInt("stat_on_time", 0),
            totalSnoozesUsed = prefs.getInt("stat_snoozes", 0),
            currentStreak = prefs.getInt("stat_streak", 0),
            bestStreak = prefs.getInt("stat_best_streak", 0)
        )
    }

    fun recordWakeDismissed(usedSnooze: Boolean) {
        val current = loadStats()
        val newTotal = current.totalDismissed + 1
        val newOnTime = if (!usedSnooze) current.onTimeWakeUps + 1 else current.onTimeWakeUps
        val newStreak = if (!usedSnooze) current.currentStreak + 1 else 0
        val newBest = maxOf(current.bestStreak, newStreak)
        prefs.edit()
            .putInt("stat_total_dismissed", newTotal)
            .putInt("stat_on_time", newOnTime)
            .putInt("stat_streak", newStreak)
            .putInt("stat_best_streak", newBest)
            .apply()
        recordTodayInLog(usedSnooze)
    }

    // Log harian disimpan sebagai "yyyy-MM-dd:status" dipisah koma (status 1 = tepat waktu, 2 = snooze).
    private fun readLog(): MutableMap<String, Int> {
        val raw = prefs.getString("wake_log", "") ?: ""
        val map = linkedMapOf<String, Int>()
        raw.split(",").forEach { entry ->
            val parts = entry.split(":")
            if (parts.size == 2) {
                val status = parts[1].toIntOrNull()
                if (status != null) map[parts[0]] = status
            }
        }
        return map
    }

    private fun recordTodayInLog(usedSnooze: Boolean) {
        val map = readLog()
        val today = LocalDate.now().toString()
        val previous = map[today] ?: 0
        map[today] = if (usedSnooze || previous == 2) 2 else 1
        val trimmed = map.entries.sortedBy { it.key }.takeLast(60)
        val encoded = trimmed.joinToString(",") { "${it.key}:${it.value}" }
        prefs.edit().putString("wake_log", encoded).apply()
    }

    /** Tujuh hari terakhir, dari yang terlama sampai hari ini. */
    fun loadWeekLog(): List<DayLog> {
        val map = readLog()
        val today = LocalDate.now()
        return (6 downTo 0).map { back ->
            val date = today.minusDays(back.toLong())
            DayLog(date = date, status = map[date.toString()] ?: 0)
        }
    }

    // Sesi fokus Pomodoro selesai per hari, disimpan sebagai "yyyy-MM-dd:jumlah" dipisah koma.
    private fun readPomodoroLog(): MutableMap<String, Int> {
        val raw = prefs.getString("pomodoro_log", "") ?: ""
        val map = linkedMapOf<String, Int>()
        raw.split(",").forEach { entry ->
            val parts = entry.split(":")
            if (parts.size == 2) {
                val count = parts[1].toIntOrNull()
                if (count != null) map[parts[0]] = count
            }
        }
        return map
    }

    fun recordPomodoroDone() {
        val map = readPomodoroLog()
        val today = LocalDate.now().toString()
        map[today] = (map[today] ?: 0) + 1
        val encoded = map.entries.sortedBy { it.key }.takeLast(60)
            .joinToString(",") { "${it.key}:${it.value}" }
        prefs.edit().putString("pomodoro_log", encoded).apply()
    }

    /** Tujuh hari terakhir, dari yang terlama sampai hari ini. */
    fun loadPomodoroWeek(): List<DayCount> {
        val map = readPomodoroLog()
        val today = LocalDate.now()
        return (6 downTo 0).map { back ->
            val date = today.minusDays(back.toLong())
            DayCount(date = date, count = map[date.toString()] ?: 0)
        }
    }

    fun loadDynamicColor(): Boolean = prefs.getBoolean("dynamic_color", false)

    fun saveDynamicColor(enabled: Boolean) {
        prefs.edit().putBoolean("dynamic_color", enabled).apply()
    }

    fun loadSleepReminder(): Boolean = prefs.getBoolean("sleep_reminder", false)

    fun saveSleepReminder(enabled: Boolean) {
        prefs.edit().putBoolean("sleep_reminder", enabled).apply()
    }

    fun loadSleepHours(): Int = prefs.getInt("sleep_hours", 8)

    fun saveSleepHours(hours: Int) {
        prefs.edit().putInt("sleep_hours", hours).apply()
    }

    fun loadLanguage(): AppLanguage {
        val name = prefs.getString("language", AppLanguage.ID.name) ?: AppLanguage.ID.name
        return runCatching { AppLanguage.valueOf(name) }.getOrDefault(AppLanguage.ID)
    }

    fun saveLanguage(language: AppLanguage) {
        prefs.edit().putString("language", language.name).apply()
    }

    /** Seluruh alarm dan pengaturan dalam satu teks JSON. */
    fun exportBackup(): String {
        loadAlarms() // memastikan data awal sudah tersimpan
        val alarmsArray = JSONArray(prefs.getString("alarms_json", "[]") ?: "[]")
        val settings = JSONObject().apply {
            put("arkhe_mode", loadArkheMode().name)
            put("dynamic_color", loadDynamicColor())
            put("timer_sound", loadTimerSound())
            put("sleep_reminder", loadSleepReminder())
            put("sleep_hours", loadSleepHours())
            put("language", loadLanguage().name)
        }
        return JSONObject().apply {
            put("app", "FurinaAlarm")
            put("version", 1)
            put("alarms", alarmsArray)
            put("settings", settings)
        }.toString(2)
    }

    /** Mengembalikan true bila berkas valid dan sudah diterapkan. */
    fun importBackup(raw: String): Boolean = runCatching {
        val root = JSONObject(raw)
        require(root.optString("app") == "FurinaAlarm")
        val alarms = root.getJSONArray("alarms")
        for (i in 0 until alarms.length()) {
            val item = alarms.getJSONObject(i)
            item.getString("id")
            item.getInt("hour")
            item.getInt("minute")
        }
        val editor = prefs.edit().putString("alarms_json", alarms.toString())
        root.optJSONObject("settings")?.let { s ->
            if (s.has("arkhe_mode")) editor.putString("arkhe_mode", s.getString("arkhe_mode"))
            if (s.has("dynamic_color")) editor.putBoolean("dynamic_color", s.getBoolean("dynamic_color"))
            if (s.has("timer_sound")) editor.putBoolean("timer_sound", s.getBoolean("timer_sound"))
            if (s.has("sleep_reminder")) editor.putBoolean("sleep_reminder", s.getBoolean("sleep_reminder"))
            if (s.has("sleep_hours")) editor.putInt("sleep_hours", s.getInt("sleep_hours").coerceIn(4, 12))
            if (s.has("language")) editor.putString("language", s.getString("language"))
        }
        editor.apply()
        true
    }.getOrDefault(false)

    fun loadTimerSound(): Boolean = prefs.getBoolean("timer_sound", true)

    fun saveTimerSound(enabled: Boolean) {
        prefs.edit().putBoolean("timer_sound", enabled).apply()
    }

    fun resetStats() {
        prefs.edit()
            .remove("stat_total_dismissed")
            .remove("stat_on_time")
            .remove("stat_snoozes")
            .remove("stat_streak")
            .remove("stat_best_streak")
            .remove("wake_log")
            .remove("pomodoro_log")
            .apply()
    }

    fun recordSnoozeUsed() {
        val current = loadStats()
        prefs.edit()
            .putInt("stat_snoozes", current.totalSnoozesUsed + 1)
            .apply()
    }

    private fun defaultSeedAlarms(): List<AlarmItem> {
        val seed = listOf(
            AlarmItem(
                hour = 6,
                minute = 0,
                label = "Bangun pagi",
                furinaQuote = "Bangun. Panggung tidak akan menunggu.",
                isEnabled = true,
                repeatDays = setOf(1, 2, 3, 4, 5),
                missionType = WakeMissionType.MATH,
                missionDifficulty = 1,
                crescendoSeconds = 20
            ),
            AlarmItem(
                hour = 8,
                minute = 30,
                label = "Akhir pekan",
                furinaQuote = "Tirai sudah naik. Sekarang giliranmu.",
                isEnabled = false,
                repeatDays = setOf(6, 7),
                missionType = WakeMissionType.SALON_MEMORY,
                missionDifficulty = 1,
                crescendoSeconds = 15
            )
        )
        saveAlarms(seed)
        return seed
    }
}
