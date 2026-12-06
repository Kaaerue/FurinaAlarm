package com.fontaine.furinaalarm.data

import android.content.Context
import com.fontaine.furinaalarm.model.AlarmItem
import com.fontaine.furinaalarm.model.ArkheMode
import com.fontaine.furinaalarm.model.VibrationPattern
import com.fontaine.furinaalarm.model.WakeMissionType
import com.fontaine.furinaalarm.model.WakeStats
import org.json.JSONArray
import org.json.JSONObject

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
                        label = obj.optString("label", "Alarm Fontaine"),
                        furinaQuote = obj.optString("furinaQuote", "Waktunya bangun!"),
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
                        ringtoneTitle = obj.optString("ringtoneTitle", "Nada Alarm Default")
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
            }
            array.put(obj)
        }
        prefs.edit().putString("alarms_json", array.toString()).apply()
    }

    fun getAlarmById(id: String): AlarmItem? = loadAlarms().find { it.id == id }

    fun loadArkheMode(): ArkheMode {
        val name = prefs.getString("arkhe_mode", ArkheMode.OUSIA.name) ?: ArkheMode.OUSIA.name
        return runCatching { ArkheMode.valueOf(name) }.getOrDefault(ArkheMode.OUSIA)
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
                label = "Sidang Pagi Opera Epiclese",
                furinaQuote = "Panggung sudah siap! Jangan sampai bintang utamanya terlambat!",
                isEnabled = true,
                repeatDays = setOf(1, 2, 3, 4, 5),
                missionType = WakeMissionType.MATH,
                missionDifficulty = 1,
                crescendoSeconds = 20
            ),
            AlarmItem(
                hour = 8,
                minute = 30,
                label = "Waktu Teh & Macaron",
                furinaQuote = "Teh dan macaron tidak akan menunggu selamanya, ayo bersiap!",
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
