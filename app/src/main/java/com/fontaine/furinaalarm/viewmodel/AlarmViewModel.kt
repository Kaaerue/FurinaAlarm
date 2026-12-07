package com.fontaine.furinaalarm.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.fontaine.furinaalarm.data.AlarmRepository
import com.fontaine.furinaalarm.model.AlarmItem
import com.fontaine.furinaalarm.model.AppLanguage
import com.fontaine.furinaalarm.model.ArkheMode
import com.fontaine.furinaalarm.data.IcsParser
import com.fontaine.furinaalarm.model.DayCount
import com.fontaine.furinaalarm.model.DayLog
import com.fontaine.furinaalarm.model.Pomodoro
import com.fontaine.furinaalarm.model.TimerUiState
import com.fontaine.furinaalarm.model.WakeStats
import com.fontaine.furinaalarm.service.AlarmScheduler
import com.fontaine.furinaalarm.service.SleepReminder
import com.fontaine.furinaalarm.service.TimerService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.ZoneId

class AlarmViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = AlarmRepository(application)

    private val _alarms = MutableStateFlow<List<AlarmItem>>(emptyList())
    val alarms: StateFlow<List<AlarmItem>> = _alarms.asStateFlow()

    private val _arkheMode = MutableStateFlow(ArkheMode.PNEUMA)
    val arkheMode: StateFlow<ArkheMode> = _arkheMode.asStateFlow()

    private val _stats = MutableStateFlow(WakeStats())
    val stats: StateFlow<WakeStats> = _stats.asStateFlow()

    private val _weekLog = MutableStateFlow<List<DayLog>>(emptyList())
    val weekLog: StateFlow<List<DayLog>> = _weekLog.asStateFlow()

    private val _pomodoroWeek = MutableStateFlow<List<DayCount>>(emptyList())
    val pomodoroWeek: StateFlow<List<DayCount>> = _pomodoroWeek.asStateFlow()

    private val _sleepReminder = MutableStateFlow(false)
    val sleepReminder: StateFlow<Boolean> = _sleepReminder.asStateFlow()

    private val _sleepHours = MutableStateFlow(8)
    val sleepHours: StateFlow<Int> = _sleepHours.asStateFlow()

    private val _language = MutableStateFlow(AppLanguage.ID)
    val language: StateFlow<AppLanguage> = _language.asStateFlow()

    private val _dynamicColor = MutableStateFlow(false)
    val dynamicColor: StateFlow<Boolean> = _dynamicColor.asStateFlow()

    private val _timerSound = MutableStateFlow(true)
    val timerSound: StateFlow<Boolean> = _timerSound.asStateFlow()

    private val _timer = MutableStateFlow(TimerUiState())
    val timer: StateFlow<TimerUiState> = _timer.asStateFlow()
    private var timerJob: Job? = null

    init {
        reload()
        AlarmScheduler.rescheduleAll(getApplication(), _alarms.value)
    }

    /** Muat ulang data dari penyimpanan tanpa menjadwalkan ulang alarm (aman untuk snooze yang tertunda). */
    fun reload() {
        _alarms.value = repository.loadAlarms()
        _arkheMode.value = repository.loadArkheMode()
        _stats.value = repository.loadStats()
        _weekLog.value = repository.loadWeekLog()
        _pomodoroWeek.value = repository.loadPomodoroWeek()
        _timerSound.value = repository.loadTimerSound()
        _dynamicColor.value = repository.loadDynamicColor()
        _sleepReminder.value = repository.loadSleepReminder()
        _sleepHours.value = repository.loadSleepHours()
        _language.value = repository.loadLanguage()
    }

    fun setLanguage(language: AppLanguage) {
        _language.value = language
        repository.saveLanguage(language)
    }

    fun setSleepReminder(enabled: Boolean) {
        _sleepReminder.value = enabled
        repository.saveSleepReminder(enabled)
        SleepReminder.reschedule(getApplication())
    }

    fun setSleepHours(hours: Int) {
        _sleepHours.value = hours
        repository.saveSleepHours(hours)
        SleepReminder.reschedule(getApplication())
    }

    fun setDynamicColor(enabled: Boolean) {
        _dynamicColor.value = enabled
        repository.saveDynamicColor(enabled)
    }

    fun setArkheMode(mode: ArkheMode) {
        _arkheMode.value = mode
        repository.saveArkheMode(mode)
    }

    fun setTimerSound(enabled: Boolean) {
        _timerSound.value = enabled
        repository.saveTimerSound(enabled)
    }

    fun resetStats() {
        repository.resetStats()
        _stats.value = repository.loadStats()
        _weekLog.value = repository.loadWeekLog()
        _pomodoroWeek.value = repository.loadPomodoroWeek()
    }

    fun toggleArkheMode() {
        val next = if (_arkheMode.value == ArkheMode.OUSIA) ArkheMode.PNEUMA else ArkheMode.OUSIA
        _arkheMode.value = next
        repository.saveArkheMode(next)
    }

    fun upsertAlarm(alarm: AlarmItem) {
        val updated = _alarms.value
            .filterNot { it.id == alarm.id }
            .plus(alarm.copy(currentSnoozeCount = 0))
            .sortedWith(compareBy({ it.hour }, { it.minute }))

        _alarms.value = updated
        repository.saveAlarms(updated)
        AlarmScheduler.scheduleAlarm(getApplication(), alarm)
    }

    fun toggleAlarmEnabled(alarmId: String, enabled: Boolean) {
        val updated = _alarms.value.map {
            if (it.id == alarmId) it.copy(isEnabled = enabled, currentSnoozeCount = 0) else it
        }
        _alarms.value = updated
        repository.saveAlarms(updated)
        updated.find { it.id == alarmId }?.let {
            AlarmScheduler.scheduleAlarm(getApplication(), it)
        }
    }

    /** Lewati satu kemunculan berikutnya tanpa menghapus atau mematikan alarm; ketuk lagi untuk membatalkan. */
    fun toggleSkipNext(alarm: AlarmItem) {
        val newSkip = if (alarm.skipDate != null) {
            null
        } else {
            val millis = AlarmScheduler.calculateNextTriggerMillis(alarm.copy(skipDate = null))
            Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()).toLocalDate().toString()
        }
        upsertAlarm(alarm.copy(skipDate = newSkip))
    }

    /**
     * Membuat alarm dari jadwal kuliah (.ics): satu alarm per jam kuliah pertama tiap hari,
     * [offsetMinutes] menit sebelum kelas mulai. Acara berulang jadi alarm mingguan, acara sekali
     * dalam 14 hari ke depan jadi alarm per tanggal. Hasil: jumlah alarm, atau -1 bila berkas tidak terbaca.
     */
    fun importSchedule(uri: Uri, offsetMinutes: Int, onDone: (Int) -> Unit) {
        viewModelScope.launch {
            val events = withContext(Dispatchers.IO) {
                runCatching {
                    val raw = getApplication<Application>().contentResolver.openInputStream(uri)!!.use {
                        it.readBytes().toString(Charsets.UTF_8)
                    }
                    IcsParser.parse(raw)
                }.getOrNull()
            }
            if (events == null) {
                onDone(-1)
                return@launch
            }

            fun alarmMinute(e: com.fontaine.furinaalarm.data.IcsEvent): Int =
                (e.start.hour * 60 + e.start.minute - offsetMinutes).coerceAtLeast(0)

            val created = mutableListOf<AlarmItem>()

            // Mingguan: kelas paling pagi di setiap hari, lalu gabungkan hari yang jamnya sama.
            val earliestPerDay = mutableMapOf<Int, com.fontaine.furinaalarm.data.IcsEvent>()
            events.filter { it.weeklyDays.isNotEmpty() }.forEach { event ->
                event.weeklyDays.forEach { day ->
                    val known = earliestPerDay[day]
                    if (known == null || alarmMinute(event) < alarmMinute(known)) earliestPerDay[day] = event
                }
            }
            earliestPerDay.entries.groupBy { alarmMinute(it.value) }.forEach { (minuteOfDay, group) ->
                val first = group.minByOrNull { it.key }!!.value
                created += AlarmItem(
                    id = "ics_w_$minuteOfDay",
                    hour = minuteOfDay / 60,
                    minute = minuteOfDay % 60,
                    label = "Kuliah · ${first.summary}",
                    repeatDays = group.map { it.key }.toSet()
                )
            }

            // Sekali jalan: hanya 14 hari ke depan.
            val today = java.time.LocalDate.now()
            val limit = today.plusDays(14)
            val now = java.time.LocalDateTime.now()
            events.filter { it.weeklyDays.isEmpty() }
                .filter { !it.start.toLocalDate().isBefore(today) && !it.start.toLocalDate().isAfter(limit) }
                .groupBy { it.start.toLocalDate() }
                .forEach { (date, dayEvents) ->
                    val first = dayEvents.minByOrNull { alarmMinute(it) }!!
                    val minuteOfDay = alarmMinute(first)
                    if (date.atTime(minuteOfDay / 60, minuteOfDay % 60).isAfter(now)) {
                        created += AlarmItem(
                            id = "ics_d_$date",
                            hour = minuteOfDay / 60,
                            minute = minuteOfDay % 60,
                            label = "Kuliah · ${first.summary}",
                            dateOverride = date.toString()
                        )
                    }
                }

            created.forEach { upsertAlarm(it) }
            onDone(created.size)
        }
    }

    fun exportBackup(uri: Uri, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val json = repository.exportBackup()
                    getApplication<Application>().contentResolver.openOutputStream(uri, "wt")!!.use {
                        it.write(json.toByteArray(Charsets.UTF_8))
                    }
                }.isSuccess
            }
            onDone(ok)
        }
    }

    fun importBackup(uri: Uri, onDone: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val raw = getApplication<Application>().contentResolver.openInputStream(uri)!!.use {
                        it.readBytes().toString(Charsets.UTF_8)
                    }
                    val previous = _alarms.value
                    if (repository.importBackup(raw)) {
                        previous.forEach { AlarmScheduler.cancelAlarm(getApplication(), it) }
                        true
                    } else false
                }.getOrDefault(false)
            }
            if (ok) {
                reload()
                AlarmScheduler.rescheduleAll(getApplication(), _alarms.value)
                SleepReminder.reschedule(getApplication())
            }
            onDone(ok)
        }
    }

    fun deleteAlarm(alarm: AlarmItem) {
        val updated = _alarms.value.filterNot { it.id == alarm.id }
        _alarms.value = updated
        repository.saveAlarms(updated)
        AlarmScheduler.cancelAlarm(getApplication(), alarm)
    }

    fun duplicateAlarm(alarm: AlarmItem) {
        val copy = alarm.copy(
            id = java.util.UUID.randomUUID().toString(),
            label = "${alarm.label} (salinan)",
            isEnabled = true,
            currentSnoozeCount = 0
        )
        upsertAlarm(copy)
    }

    // ---- Timer (disimpan di sini supaya Beranda ikut menampilkan statusnya) ----

    fun selectTimerPreset(name: String, millis: Long) {
        timerJob?.cancel()
        TimerService.stop(getApplication())
        _timer.value = TimerUiState(
            presetName = name,
            totalMillis = millis,
            remainingMillis = millis,
            isRunning = false
        )
    }

    fun toggleTimer() {
        val current = _timer.value
        if (current.isRunning) {
            timerJob?.cancel()
            TimerService.stop(getApplication())
            _timer.value = current.copy(isRunning = false)
            return
        }
        val startFrom = if (current.remainingMillis <= 0L) current.totalMillis else current.remainingMillis
        runCountdown(startFrom, startService = true)
    }

    /** Mode Pomodoro: fokus dan istirahat bergantian otomatis. */
    fun setPomodoro(enabled: Boolean) {
        timerJob?.cancel()
        TimerService.stop(getApplication())
        _timer.value = if (enabled) {
            val first = Pomodoro.first()
            TimerUiState(
                presetName = first.name,
                totalMillis = first.millis,
                remainingMillis = first.millis,
                pomodoro = true,
                onBreak = false,
                pomodoroRound = first.round
            )
        } else {
            TimerUiState()
        }
    }

    private fun runCountdown(startFrom: Long, startService: Boolean) {
        val current = _timer.value
        val endAt = System.currentTimeMillis() + startFrom
        _timer.value = current.copy(remainingMillis = startFrom, isRunning = true)
        if (startService) {
            TimerService.start(
                getApplication(), endAt, current.presetName,
                pomodoro = current.pomodoro, onBreak = current.onBreak, round = current.pomodoroRound
            )
        }
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(200L)
                val left = (endAt - System.currentTimeMillis()).coerceAtLeast(0L)
                _timer.value = _timer.value.copy(remainingMillis = left, isRunning = left > 0L)
                if (left == 0L) break
            }
            if (_timer.value.pomodoro) {
                // Layanan timer memulai fase berikutnya sendiri; tampilan menyusul dengan jeda yang sama.
                delay(1_500L)
                val c = _timer.value
                val next = Pomodoro.next(Pomodoro.Phase(c.presetName, c.totalMillis, c.onBreak, c.pomodoroRound))
                _timer.value = c.copy(
                    presetName = next.name,
                    totalMillis = next.millis,
                    remainingMillis = next.millis,
                    onBreak = next.onBreak,
                    pomodoroRound = next.round
                )
                runCountdown(next.millis, startService = false)
            }
        }
    }

    fun resetTimer() {
        timerJob?.cancel()
        TimerService.stop(getApplication())
        _timer.value = _timer.value.copy(remainingMillis = _timer.value.totalMillis, isRunning = false)
    }
}
