@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)

package com.fontaine.furinaalarm

import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.pager.HorizontalPager
import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AvTimer
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.compose.runtime.CompositionLocalProvider
import com.fontaine.furinaalarm.model.ArkheMode
import com.fontaine.furinaalarm.ui.LocalLang
import com.fontaine.furinaalarm.ui.tr
import com.fontaine.furinaalarm.ui.components.HydroEmblem
import com.fontaine.furinaalarm.ui.screens.AlarmListScreen
import com.fontaine.furinaalarm.ui.screens.DashboardScreen
import com.fontaine.furinaalarm.ui.screens.SettingsScreen
import com.fontaine.furinaalarm.ui.screens.StopwatchScreen
import com.fontaine.furinaalarm.ui.screens.TimerScreen
import com.fontaine.furinaalarm.ui.theme.FurinaAlarmTheme
import com.fontaine.furinaalarm.ui.theme.LocalFontaineAccents
import com.fontaine.furinaalarm.viewmodel.AlarmViewModel

class MainActivity : ComponentActivity() {
    private val alarmViewModel: AlarmViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val arkheMode by alarmViewModel.arkheMode.collectAsState()
            val dynamicColor by alarmViewModel.dynamicColor.collectAsState()
            val language by alarmViewModel.language.collectAsState()

            CompositionLocalProvider(LocalLang provides language) {
                FurinaAlarmTheme(arkheMode = arkheMode, dynamicColor = dynamicColor) {
                    FurinaMainApp(viewModel = alarmViewModel)
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // Ambil data terbaru (mis. setelah alarm dimatikan) tanpa menjadwalkan ulang apa pun.
        alarmViewModel.reload()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FurinaMainApp(viewModel: AlarmViewModel) {
    val context = LocalContext.current
    val alarms by viewModel.alarms.collectAsState()
    val arkheMode by viewModel.arkheMode.collectAsState()
    val stats by viewModel.stats.collectAsState()
    val weekLog by viewModel.weekLog.collectAsState()
    val timer by viewModel.timer.collectAsState()
    val timerSound by viewModel.timerSound.collectAsState()
    val dynamicColor by viewModel.dynamicColor.collectAsState()
    val sleepReminder by viewModel.sleepReminder.collectAsState()
    val sleepHours by viewModel.sleepHours.collectAsState()
    val language by viewModel.language.collectAsState()
    val pomodoroWeek by viewModel.pomodoroWeek.collectAsState()
    val accents = LocalFontaineAccents.current

    val pagerState = rememberPagerState(pageCount = { 5 })
    val pagerScope = rememberCoroutineScope()
    val selectedTab = pagerState.currentPage
    LaunchedEffect(pagerState.settledPage) { viewModel.reload() }
    var needsExactAlarmPermission by remember { mutableStateOf(false) }

    val notifPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val alarmMgr = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            needsExactAlarmPermission = !alarmMgr.canScheduleExactAlarms()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HydroEmblem(emblemSize = 26.dp)
                        Text(
                            text = "Furina Alarm",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.toggleArkheMode() }) {
                        Icon(
                            imageVector = if (arkheMode == ArkheMode.OUSIA) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                            contentDescription = tr("Ganti tema", "Switch theme"),
                            tint = accents.gold
                        )
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (needsExactAlarmPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.errorContainer)
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.WarningAmber,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = tr("Izinkan alarm presisi agar berbunyi tepat waktu.", "Allow exact alarms so they ring on time."),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                    TextButton(
                        onClick = {
                            context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                        }
                    ) {
                        Text(tr("Izinkan", "Allow"))
                    }
                }
            }

            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) { page ->
            when (page) {
                0 -> DashboardScreen(
                    alarms = alarms,
                    stats = stats,
                    weekLog = weekLog,
                    pomodoroWeek = pomodoroWeek,
                    timer = timer
                )
                1 -> AlarmListScreen(
                    alarms = alarms,
                    onToggleAlarm = { id, enabled -> viewModel.toggleAlarmEnabled(id, enabled) },
                    onSaveAlarm = { saved -> viewModel.upsertAlarm(saved) },
                    onDuplicateAlarm = { dup -> viewModel.duplicateAlarm(dup) },
                    onDeleteAlarm = { del -> viewModel.deleteAlarm(del) },
                    onToggleSkip = { target -> viewModel.toggleSkipNext(target) }
                )
                2 -> TimerScreen(
                    state = timer,
                    onSelectPreset = { name, millis -> viewModel.selectTimerPreset(name, millis) },
                    onToggle = { viewModel.toggleTimer() },
                    onReset = { viewModel.resetTimer() },
                    onPomodoroChange = { enabled -> viewModel.setPomodoro(enabled) }
                )
                3 -> StopwatchScreen()
                4 -> SettingsScreen(
                    arkheMode = arkheMode,
                    dynamicColor = dynamicColor,
                    timerSoundEnabled = timerSound,
                    sleepReminder = sleepReminder,
                    sleepHours = sleepHours,
                    language = language,
                    onLanguageChange = { lang -> viewModel.setLanguage(lang) },
                    onExportBackup = { uri, done -> viewModel.exportBackup(uri, done) },
                    onImportBackup = { uri, done -> viewModel.importBackup(uri, done) },
                    onImportSchedule = { uri, offset, done -> viewModel.importSchedule(uri, offset, done) },
                    onSleepReminderChange = { enabled -> viewModel.setSleepReminder(enabled) },
                    onSleepHoursChange = { hours -> viewModel.setSleepHours(hours) },
                    onSelectMode = { mode -> viewModel.setArkheMode(mode) },
                    onDynamicColorChange = { enabled -> viewModel.setDynamicColor(enabled) },
                    onTimerSoundChange = { enabled -> viewModel.setTimerSound(enabled) },
                    onResetStats = { viewModel.resetStats() }
                )
            }
            }
        }

        FloatingNavBar(
            items = listOf(
                tr("Beranda", "Home") to Icons.Rounded.WaterDrop,
                tr("Alarm", "Alarm") to Icons.Rounded.NotificationsActive,
                tr("Timer", "Timer") to Icons.Rounded.HourglassTop,
                tr("Stopwatch", "Stopwatch") to Icons.Rounded.AvTimer,
                tr("Setelan", "Settings") to Icons.Rounded.Tune
            ),
            selectedIndex = selectedTab,
            onSelect = { index ->
                pagerScope.launch { pagerState.animateScrollToPage(index) }
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(start = 16.dp, end = 16.dp, bottom = 14.dp)
        )
        }
    }
}

/** Bilah navigasi melayang berbentuk kapsul; tab terpilih menampilkan labelnya. */
@Composable
private fun FloatingNavBar(
    items: List<Pair<String, ImageVector>>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val accents = LocalFontaineAccents.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(36.dp),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 10.dp,
        border = BorderStroke(1.dp, accents.cardBorder)
    ) {
        var barWidth by remember { mutableIntStateOf(1) }
        // Geser jari di atas kapsul untuk berpindah tab; tab dipilih sesuai posisi jari.
        fun pick(x: Float) {
            val index = ((x / barWidth) * items.size).toInt().coerceIn(0, items.size - 1)
            if (index != selectedIndex) onSelect(index)
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { barWidth = it.width.coerceAtLeast(1) }
                .pointerInput(items.size, selectedIndex) {
                    detectHorizontalDragGestures(
                        onDragStart = { offset -> pick(offset.x) },
                        onHorizontalDrag = { change, _ -> pick(change.position.x) }
                    )
                }
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            items.forEachIndexed { index, (label, icon) ->
                val selected = index == selectedIndex
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(28.dp))
                        .background(
                            if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                        )
                        .clickable { onSelect(index) }
                        .padding(horizontal = if (selected) 12.dp else 10.dp, vertical = 10.dp)
                        .animateContentSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = label,
                        tint = if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                    if (selected) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 12.sp),
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
