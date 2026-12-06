package com.fontaine.furinaalarm.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import com.fontaine.furinaalarm.AlarmRingActivity
import com.fontaine.furinaalarm.R
import com.fontaine.furinaalarm.data.AlarmRepository
import com.fontaine.furinaalarm.model.AlarmItem
import com.fontaine.furinaalarm.model.VibrationPattern
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class AlarmService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private var fadeJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP_ALARM -> {
                stopAlarmAndSelf()
                return START_NOT_STICKY
            }
            ACTION_START_ALARM -> {
                val alarmId = intent.getStringExtra(AlarmReceiver.EXTRA_ALARM_ID)
                val isSnooze = intent.getBooleanExtra(AlarmReceiver.EXTRA_IS_SNOOZE, false)
                val repo = AlarmRepository(this)
                val alarm = alarmId?.let { repo.getAlarmById(it) } ?: AlarmItem()

                createNotificationChannel()
                val notification = buildFullScreenNotification(alarm, isSnooze)

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIFICATION_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                    )
                } else {
                    startForeground(NOTIFICATION_ID, notification)
                }

                startSound(alarm)
                startVibration(alarm.vibrationPattern)

                val ringIntent = Intent(this, AlarmRingActivity::class.java).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarm.id)
                    putExtra(AlarmReceiver.EXTRA_IS_SNOOZE, isSnooze)
                }
                startActivity(ringIntent)
            }
        }
        return START_STICKY
    }

    private fun startSound(alarm: AlarmItem) {
        stopSound()
        val uri: Uri = alarm.ringtoneUri?.let { runCatching { Uri.parse(it) }.getOrNull() }
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        try {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(applicationContext, uri)
                isLooping = true
                prepare()
            }
            mediaPlayer = player

            if (alarm.crescendoSeconds > 0) {
                player.setVolume(0.08f, 0.08f)
                player.start()
                fadeJob = serviceScope.launch {
                    val steps = alarm.crescendoSeconds * 2
                    for (step in 1..steps) {
                        delay(500L)
                        val vol = (0.08f + (0.92f * step / steps)).coerceIn(0.08f, 1.0f)
                        runCatching { mediaPlayer?.setVolume(vol, vol) }
                    }
                }
            } else {
                player.setVolume(1.0f, 1.0f)
                player.start()
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun startVibration(pattern: VibrationPattern) {
        if (pattern == VibrationPattern.OFF) return
        vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val mgr = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
            mgr.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vibrator?.vibrate(VibrationEffect.createWaveform(pattern.timings, 0))
        } else {
            @Suppress("DEPRECATION")
            vibrator?.vibrate(pattern.timings, 0)
        }
    }

    private fun stopSound() {
        fadeJob?.cancel()
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        runCatching { vibrator?.cancel() }
    }

    private fun stopAlarmAndSelf() {
        stopSound()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Panggilan Sidang Opera (Alarm)",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifikasi alarm aktif Furina"
                setSound(null, null)
                enableVibration(false)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    private fun buildFullScreenNotification(alarm: AlarmItem, isSnooze: Boolean): Notification {
        val fullScreenIntent = Intent(this, AlarmRingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarm.id)
            putExtra(AlarmReceiver.EXTRA_IS_SNOOZE, isSnooze)
        }

        val fullScreenPendingIntent = PendingIntent.getActivity(
            this,
            alarm.id.hashCode(),
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_furina_crown)
            .setContentTitle("${alarm.formattedTime()} — ${alarm.label}")
            .setContentText(alarm.furinaQuote)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .build()
    }

    override fun onDestroy() {
        stopSound()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "furina_alarm_ring_channel"
        const val NOTIFICATION_ID = 777
        const val ACTION_START_ALARM = "com.fontaine.furinaalarm.ACTION_START_ALARM"
        const val ACTION_STOP_ALARM = "com.fontaine.furinaalarm.ACTION_STOP_ALARM"
    }
}
