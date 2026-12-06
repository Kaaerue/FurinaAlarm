package com.fontaine.furinaalarm.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.fontaine.furinaalarm.data.AlarmRepository
import com.fontaine.furinaalarm.model.AlarmItem
import com.fontaine.furinaalarm.model.ArkheMode
import com.fontaine.furinaalarm.model.WakeStats
import com.fontaine.furinaalarm.service.AlarmScheduler
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class AlarmViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = AlarmRepository(application)

    private val _alarms = MutableStateFlow<List<AlarmItem>>(emptyList())
    val alarms: StateFlow<List<AlarmItem>> = _alarms.asStateFlow()

    private val _arkheMode = MutableStateFlow(ArkheMode.OUSIA)
    val arkheMode: StateFlow<ArkheMode> = _arkheMode.asStateFlow()

    private val _stats = MutableStateFlow(WakeStats())
    val stats: StateFlow<WakeStats> = _stats.asStateFlow()

    init {
        refreshAll()
    }

    fun refreshAll() {
        val loaded = repository.loadAlarms()
        _alarms.value = loaded
        _arkheMode.value = repository.loadArkheMode()
        _stats.value = repository.loadStats()
        AlarmScheduler.rescheduleAll(getApplication(), loaded)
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

    fun deleteAlarm(alarm: AlarmItem) {
        val updated = _alarms.value.filterNot { it.id == alarm.id }
        _alarms.value = updated
        repository.saveAlarms(updated)
        AlarmScheduler.cancelAlarm(getApplication(), alarm)
    }

    fun duplicateAlarm(alarm: AlarmItem) {
        val copy = alarm.copy(
            id = java.util.UUID.randomUUID().toString(),
            label = "${alarm.label} (Salinan)",
            isEnabled = true,
            currentSnoozeCount = 0
        )
        upsertAlarm(copy)
    }

    fun getNextUpcomingTrigger(): Pair<AlarmItem, Long>? {
        val active = _alarms.value.filter { it.isEnabled }
        if (active.isEmpty()) return null
        return active
            .map { it to AlarmScheduler.calculateNextTriggerMillis(it) }
            .minByOrNull { it.second }
    }
}
