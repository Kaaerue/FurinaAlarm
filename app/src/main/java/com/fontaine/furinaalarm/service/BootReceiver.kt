package com.fontaine.furinaalarm.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.fontaine.furinaalarm.data.AlarmRepository

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED ||
            intent.action == Intent.ACTION_LOCKED_BOOT_COMPLETED
        ) {
            val repo = AlarmRepository(context)
            val alarms = repo.loadAlarms()
            AlarmScheduler.rescheduleAll(context, alarms)
        }
    }
}
