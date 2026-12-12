package com.fontaine.furinaalarm.data

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter

/** Satu kejadian dari berkas kalender (.ics). */
data class IcsEvent(
    val summary: String,
    val start: LocalDateTime,
    /** Hari berulang mingguan (1 = Senin .. 7 = Minggu). Kosong bila acara hanya sekali. */
    val weeklyDays: Set<Int>
)

/** Pembaca .ics sederhana: cukup untuk jadwal kuliah dari kalender kampus atau Google Calendar. */
object IcsParser {
    private val dateTime = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss")
    private val dateOnly = DateTimeFormatter.ofPattern("yyyyMMdd")
    private val dayCodes = mapOf("MO" to 1, "TU" to 2, "WE" to 3, "TH" to 4, "FR" to 5, "SA" to 6, "SU" to 7)

    fun parse(raw: String): List<IcsEvent> {
        val text = raw.replace("\r\n", "\n").replace("\r", "\n").replace(Regex("\n[ \t]"), "")
        val events = mutableListOf<IcsEvent>()
        var inEvent = false
        var summary = ""
        var start: LocalDateTime? = null
        var rrule: String? = null

        for (line in text.split("\n")) {
            when {
                line.startsWith("BEGIN:VEVENT") -> {
                    inEvent = true
                    summary = ""
                    start = null
                    rrule = null
                }
                line.startsWith("END:VEVENT") -> {
                    if (inEvent) buildEvent(summary, start, rrule)?.let { events += it }
                    inEvent = false
                }
                inEvent -> {
                    val colon = line.indexOf(':')
                    if (colon > 0) {
                        val name = line.substring(0, colon).substringBefore(';').uppercase()
                        val value = line.substring(colon + 1).trim()
                        when (name) {
                            "SUMMARY" -> summary = unescape(value)
                            "DTSTART" -> start = parseStart(value)
                            "RRULE" -> rrule = value
                        }
                    }
                }
            }
        }
        return events
    }

    private fun buildEvent(summary: String, start: LocalDateTime?, rrule: String?): IcsEvent? {
        if (start == null) return null
        val title = summary.ifBlank { "Kuliah" }
        if (rrule == null) return IcsEvent(title, start, emptySet())

        val parts = rrule.split(";").mapNotNull {
            val i = it.indexOf('=')
            if (i > 0) it.substring(0, i).uppercase() to it.substring(i + 1) else null
        }.toMap()

        parts["UNTIL"]?.let { until ->
            val date = runCatching { LocalDate.parse(until.take(8), dateOnly) }.getOrNull()
            if (date != null && date.isBefore(LocalDate.now())) return null
        }

        val days = parts["BYDAY"]
            ?.split(",")
            ?.mapNotNull { dayCodes[it.takeLast(2).uppercase()] }
            ?.toSet()
            .orEmpty()
        return IcsEvent(title, start, days.ifEmpty { setOf(start.dayOfWeek.value) })
    }

    private fun parseStart(value: String): LocalDateTime? {
        if (value.length < 15) return null // acara seharian tidak punya jam mulai
        return runCatching {
            val local = LocalDateTime.parse(value.take(15), dateTime)
            if (value.endsWith("Z")) {
                local.atOffset(ZoneOffset.UTC).atZoneSameInstant(ZoneId.systemDefault()).toLocalDateTime()
            } else {
                local
            }
        }.getOrNull()
    }

    private fun unescape(value: String): String =
        value.replace("\\n", " ").replace("\\,", ",").replace("\\;", ";").replace("\\\\", "\\")
}
