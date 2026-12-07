package com.fontaine.furinaalarm.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.fontaine.furinaalarm.MainActivity
import com.fontaine.furinaalarm.R
import com.fontaine.furinaalarm.data.AlarmRepository
import com.fontaine.furinaalarm.model.Pomodoro
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Menjaga timer tetap berjalan saat aplikasi ditutup: menampilkan notifikasi hitung mundur
 * dan membunyikan penanda ketika waktunya habis.
 */
class TimerService : Service() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var job: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val endAt = intent?.getLongExtra(EXTRA_END_AT, 0L) ?: 0L
        val name = intent?.getStringExtra(EXTRA_NAME) ?: "Timer"
        if (endAt <= System.currentTimeMillis()) {
            stopSelf()
            return START_NOT_STICKY
        }
        val phase = if (intent?.getBooleanExtra(EXTRA_POMODORO, false) == true) {
            Pomodoro.Phase(
                name,
                0L,
                intent.getBooleanExtra(EXTRA_ON_BREAK, false),
                intent.getIntExtra(EXTRA_ROUND, 1)
            )
        } else null
        begin(endAt, name, phase)
        return START_NOT_STICKY
    }

    private fun begin(endAt: Long, name: String, phase: Pomodoro.Phase?) {
        createChannels()
        val notification = buildRunningNotification(name, endAt)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(ID_RUNNING, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(ID_RUNNING, notification)
        }

        job?.cancel()
        job = scope.launch {
            delay((endAt - System.currentTimeMillis()).coerceAtLeast(0L))
            finishTimer(name, phase)
        }
    }

    private suspend fun finishTimer(name: String, phase: Pomodoro.Phase?) {
        if (AlarmRepository(this).loadTimerSound()) {
            TimerAlert.fire(this)
        }
        val manager = getSystemService(NotificationManager::class.java)
        if (phase != null) {
            if (!phase.onBreak) AlarmRepository(this).recordPomodoroDone()
            // Mode Pomodoro: lanjut otomatis ke fase berikutnya tanpa menghentikan layanan.
            manager.notify(ID_DONE, buildDoneNotification(name))
            delay(1_500L)
            val next = Pomodoro.next(phase)
            begin(System.currentTimeMillis() + next.millis, next.name, next)
            return
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        manager.notify(ID_DONE, buildDoneNotification(name))
        // Beri waktu agar bunyi singkatnya selesai sebelum layanan berhenti.
        delay(6_500L)
        stopSelf()
    }

    private fun openAppIntent(): PendingIntent {
        return PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun buildRunningNotification(name: String, endAt: Long): Notification {
        return NotificationCompat.Builder(this, CHANNEL_RUNNING)
            .setSmallIcon(R.drawable.ic_notif_drop)
            .setContentTitle("Timer berjalan")
            .setContentText(name)
            .setUsesChronometer(true)
            .setChronometerCountDown(true)
            .setWhen(endAt)
            .setShowWhen(true)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .setContentIntent(openAppIntent())
            .build()
    }

    private fun buildDoneNotification(name: String): Notification {
        return NotificationCompat.Builder(this, CHANNEL_DONE)
            .setSmallIcon(R.drawable.ic_notif_drop)
            .setContentTitle("Timer selesai")
            .setContentText(name)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setContentIntent(openAppIntent())
            .build()
    }

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java)
            val running = NotificationChannel(
                CHANNEL_RUNNING,
                "Timer berjalan",
                NotificationManager.IMPORTANCE_LOW
            ).apply { description = "Hitung mundur timer yang sedang berjalan" }
            val done = NotificationChannel(
                CHANNEL_DONE,
                "Timer selesai",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Pemberitahuan saat timer habis"
                setSound(null, null)
                enableVibration(false)
            }
            manager.createNotificationChannel(running)
            manager.createNotificationChannel(done)
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_RUNNING = "timer_running"
        private const val CHANNEL_DONE = "timer_done"
        private const val ID_RUNNING = 4101
        private const val ID_DONE = 4102
        private const val EXTRA_END_AT = "end_at"
        private const val EXTRA_NAME = "name"
        private const val EXTRA_POMODORO = "pomodoro"
        private const val EXTRA_ON_BREAK = "on_break"
        private const val EXTRA_ROUND = "round"

        fun start(
            context: Context,
            endAtMillis: Long,
            name: String,
            pomodoro: Boolean = false,
            onBreak: Boolean = false,
            round: Int = 1
        ) {
            val intent = Intent(context, TimerService::class.java)
                .putExtra(EXTRA_END_AT, endAtMillis)
                .putExtra(EXTRA_NAME, name)
                .putExtra(EXTRA_POMODORO, pomodoro)
                .putExtra(EXTRA_ON_BREAK, onBreak)
                .putExtra(EXTRA_ROUND, round)
            runCatching { ContextCompat.startForegroundService(context, intent) }
        }

        fun stop(context: Context) {
            runCatching { context.stopService(Intent(context, TimerService::class.java)) }
        }
    }
}
