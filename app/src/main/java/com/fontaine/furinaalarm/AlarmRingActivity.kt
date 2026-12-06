package com.fontaine.furinaalarm

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fontaine.furinaalarm.data.AlarmRepository
import com.fontaine.furinaalarm.model.AlarmItem
import com.fontaine.furinaalarm.model.ArkheMode
import com.fontaine.furinaalarm.model.WakeMissionType
import com.fontaine.furinaalarm.service.AlarmReceiver
import com.fontaine.furinaalarm.service.AlarmScheduler
import com.fontaine.furinaalarm.service.AlarmService
import com.fontaine.furinaalarm.ui.theme.FurinaAlarmTheme
import com.fontaine.furinaalarm.ui.theme.LocalFontaineAccents
import kotlinx.coroutines.delay
import kotlin.math.sqrt
import kotlin.random.Random

class AlarmRingActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        turnScreenOnAndKeyguard()

        val alarmId = intent.getStringExtra(AlarmReceiver.EXTRA_ALARM_ID)
        val isSnooze = intent.getBooleanExtra(AlarmReceiver.EXTRA_IS_SNOOZE, false)
        val repo = AlarmRepository(this)
        val alarm = alarmId?.let { repo.getAlarmById(it) } ?: AlarmItem()

        setContent {
            FurinaAlarmTheme(arkheMode = ArkheMode.OUSIA) {
                AlarmRingScreen(
                    alarm = alarm,
                    wasSnoozedPreviously = isSnooze,
                    onSnooze = {
                        repo.recordSnoozeUsed()
                        val updated = alarm.copy(currentSnoozeCount = alarm.currentSnoozeCount + 1)
                        val all = repo.loadAlarms().map { if (it.id == alarm.id) updated else it }
                        repo.saveAlarms(all)
                        AlarmScheduler.scheduleSnooze(this, updated)
                        stopAlarmServiceAndFinish()
                    },
                    onDismiss = {
                        repo.recordWakeDismissed(usedSnooze = isSnooze || alarm.currentSnoozeCount > 0)
                        if (alarm.repeatDays.isEmpty()) {
                            val all = repo.loadAlarms().map {
                                if (it.id == alarm.id) it.copy(isEnabled = false, currentSnoozeCount = 0) else it
                            }
                            repo.saveAlarms(all)
                        } else {
                            val reset = alarm.copy(currentSnoozeCount = 0)
                            val all = repo.loadAlarms().map { if (it.id == alarm.id) reset else it }
                            repo.saveAlarms(all)
                            AlarmScheduler.scheduleAlarm(this, reset)
                        }
                        stopAlarmServiceAndFinish()
                    }
                )
            }
        }
    }

    private fun turnScreenOnAndKeyguard() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
            setTurnScreenOn(true)
            val km = getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
            km.requestDismissKeyguard(this, null)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
            )
        }
    }

    private fun stopAlarmServiceAndFinish() {
        val stopIntent = Intent(this, AlarmService::class.java).apply {
            action = AlarmService.ACTION_STOP_ALARM
        }
        startService(stopIntent)
        finish()
    }
}

@Composable
private fun AlarmRingScreen(
    alarm: AlarmItem,
    wasSnoozedPreviously: Boolean,
    onSnooze: () -> Unit,
    onDismiss: () -> Unit
) {
    val accents = LocalFontaineAccents.current
    var missionCleared by remember { mutableStateOf(alarm.missionType == WakeMissionType.NONE) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surfaceVariant
                    )
                )
            )
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text(
                text = "SIDANG PAGI OPERA EPICLESE",
                style = MaterialTheme.typography.labelMedium,
                color = accents.gold
            )

            Text(
                text = alarm.formattedTime(),
                style = MaterialTheme.typography.displayLarge.copy(fontSize = 62.sp),
                color = MaterialTheme.colorScheme.onBackground
            )

            Text(
                text = alarm.label,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
                    .border(1.dp, accents.gold.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                    .padding(16.dp)
            ) {
                Text(
                    text = "“${alarm.furinaQuote}”",
                    style = MaterialTheme.typography.bodyLarge,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (!missionCleared) {
                when (alarm.missionType) {
                    WakeMissionType.MATH -> MathTrialCard(
                        difficulty = alarm.missionDifficulty,
                        onCleared = { missionCleared = true }
                    )
                    WakeMissionType.SHAKE -> ShakeTrialCard(
                        difficulty = alarm.missionDifficulty,
                        onCleared = { missionCleared = true }
                    )
                    WakeMissionType.SALON_MEMORY -> SalonMemoryTrialCard(
                        difficulty = alarm.missionDifficulty,
                        onCleared = { missionCleared = true }
                    )
                    WakeMissionType.NONE -> missionCleared = true
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            if (missionCleared) {
                Button(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    Text(
                        text = "Tutup Tirai Opera (Matikan Alarm)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (alarm.currentSnoozeCount < alarm.maxSnoozeCount) {
                OutlinedButton(
                    onClick = onSnooze,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Tunda ${alarm.snoozeMinutes} Menit (${alarm.currentSnoozeCount}/${alarm.maxSnoozeCount})")
                }
            }
        }
    }
}

@Composable
private fun MathTrialCard(difficulty: Int, onCleared: () -> Unit) {
    val totalRounds = difficulty.coerceIn(1, 3)
    var currentRound by remember { mutableIntStateOf(1) }
    var a by remember { mutableIntStateOf(Random.nextInt(12, 35)) }
    var b by remember { mutableIntStateOf(Random.nextInt(11, 29)) }
    var answerInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Sidang Matematika ($currentRound / $totalRounds)",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = "$a + $b = ?",
            style = MaterialTheme.typography.headlineMedium
        )
        OutlinedTextField(
            value = answerInput,
            onValueChange = {
                answerInput = it
                errorMsg = null
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            placeholder = { Text("Masukkan jawaban") }
        )
        if (errorMsg != null) {
            Text(text = errorMsg!!, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
        }
        Button(
            onClick = {
                if (answerInput.trim().toIntOrNull() == a + b) {
                    if (currentRound >= totalRounds) {
                        onCleared()
                    } else {
                        currentRound++
                        a = Random.nextInt(14, 45)
                        b = Random.nextInt(12, 38)
                        answerInput = ""
                    }
                } else {
                    errorMsg = "Jawaban keliru! Fokuskan pikiranmu!"
                }
            },
            shape = RoundedCornerShape(14.dp)
        ) {
            Text("Ajukan Jawaban")
        }
    }
}

@Composable
private fun ShakeTrialCard(difficulty: Int, onCleared: () -> Unit) {
    val context = LocalContext.current
    val targetShakes = difficulty * 10
    var shakeCount by remember { mutableIntStateOf(0) }

    DisposableEffect(Unit) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        val accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        var lastShakeTime = 0L

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                val x = event.values[0]
                val y = event.values[1]
                val z = event.values[2]
                val gForce = sqrt(x * x + y * y + z * z) / SensorManager.GRAVITY_EARTH
                val now = System.currentTimeMillis()
                if (gForce > 1.65f && now - lastShakeTime > 220L) {
                    lastShakeTime = now
                    shakeCount++
                    if (shakeCount >= targetShakes) {
                        onCleared()
                    }
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }

        accelerometer?.let {
            sensorManager.registerListener(listener, it, SensorManager.SENSOR_DELAY_GAME)
        }
        onDispose {
            sensorManager.unregisterListener(listener)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Guncangan Hydro ($shakeCount / $targetShakes)",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        LinearProgressIndicator(
            progress = { (shakeCount.toFloat() / targetShakes).coerceIn(0f, 1f) },
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(6.dp))
        )
        Text(
            text = "Guncangkan ponselmu dengan semangat!",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SalonMemoryTrialCard(difficulty: Int, onCleared: () -> Unit) {
    val emblems = listOf("🦀 Crabaletta", "🐙 Chevalmarin", "🎩 Usher", "💧 Mahkota")
    val seqLength = (difficulty + 2).coerceIn(3, 5)
    val sequence = remember { List(seqLength) { Random.nextInt(0, emblems.size) } }
    var highlightedIndex by remember { mutableIntStateOf(-1) }
    var isShowingSequence by remember { mutableStateOf(true) }
    val userInputs = remember { mutableStateListOf<Int>() }
    var statusText by remember { mutableStateOf("Perhatikan urutan anggota Salon Solitaire...") }

    LaunchedEffect(isShowingSequence) {
        if (isShowingSequence) {
            delay(500L)
            for (item in sequence) {
                highlightedIndex = item
                delay(550L)
                highlightedIndex = -1
                delay(250L)
            }
            isShowingSequence = false
            statusText = "Sekarang ulangi urutannya!"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Ujian Salon Solitaire (${userInputs.size}/$seqLength)",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = statusText,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            emblems.chunked(2).forEachIndexed { rowIdx, rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowItems.forEachIndexed { colIdx, label ->
                        val actualIdx = rowIdx * 2 + colIdx
                        val isHighlighted = highlightedIndex == actualIdx
                        Button(
                            onClick = {
                                if (!isShowingSequence) {
                                    val expected = sequence[userInputs.size]
                                    if (actualIdx == expected) {
                                        userInputs.add(actualIdx)
                                        if (userInputs.size == sequence.size) {
                                            onCleared()
                                        }
                                    } else {
                                        userInputs.clear()
                                        statusText = "Urutan salah! Perhatikan kembali..."
                                        isShowingSequence = true
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isHighlighted) {
                                    MaterialTheme.colorScheme.tertiary
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                },
                                contentColor = if (isHighlighted) {
                                    MaterialTheme.colorScheme.onTertiary
                                } else {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                }
                            )
                        ) {
                            Text(label, maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
