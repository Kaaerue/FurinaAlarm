package com.fontaine.furinaalarm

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
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Settings as SettingsIcon
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.fontaine.furinaalarm.model.ArkheMode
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

            FurinaAlarmTheme(arkheMode = arkheMode, dynamicColor = dynamicColor) {
                FurinaMainApp(viewModel = alarmViewModel)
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
    val accents = LocalFontaineAccents.current

    var selectedTab by remember { mutableIntStateOf(0) }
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
                            contentDescription = "Ganti tema",
                            tint = accents.gold
                        )
                    }
                }
            )
        },
        bottomBar = {
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(accents.cardBorder)
                ) { }
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    val navItems = listOf(
                        "Beranda" to Icons.Rounded.Home,
                        "Alarm" to Icons.Rounded.Alarm,
                        "Timer" to Icons.Rounded.HourglassBottom,
                        "Stopwatch" to Icons.Rounded.Timer,
                        "Setelan" to Icons.Rounded.SettingsIcon
                    )
                    navItems.forEachIndexed { index, (label, icon) ->
                        NavigationBarItem(
                            selected = selectedTab == index,
                            onClick = {
                                selectedTab = index
                                viewModel.reload()
                            },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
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
                            text = "Izinkan alarm presisi agar berbunyi tepat waktu.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                    TextButton(
                        onClick = {
                            context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                        }
                    ) {
                        Text("Izinkan")
                    }
                }
            }

            when (selectedTab) {
                0 -> DashboardScreen(
                    alarms = alarms,
                    stats = stats,
                    weekLog = weekLog,
                    timer = timer
                )
                1 -> AlarmListScreen(
                    alarms = alarms,
                    onToggleAlarm = { id, enabled -> viewModel.toggleAlarmEnabled(id, enabled) },
                    onSaveAlarm = { saved -> viewModel.upsertAlarm(saved) },
                    onDuplicateAlarm = { dup -> viewModel.duplicateAlarm(dup) },
                    onDeleteAlarm = { del -> viewModel.deleteAlarm(del) }
                )
                2 -> TimerScreen(
                    state = timer,
                    onSelectPreset = { name, millis -> viewModel.selectTimerPreset(name, millis) },
                    onToggle = { viewModel.toggleTimer() },
                    onReset = { viewModel.resetTimer() }
                )
                3 -> StopwatchScreen()
                4 -> SettingsScreen(
                    arkheMode = arkheMode,
                    dynamicColor = dynamicColor,
                    timerSoundEnabled = timerSound,
                    onSelectMode = { mode -> viewModel.setArkheMode(mode) },
                    onDynamicColorChange = { enabled -> viewModel.setDynamicColor(enabled) },
                    onTimerSoundChange = { enabled -> viewModel.setTimerSound(enabled) },
                    onResetStats = { viewModel.resetStats() }
                )
            }
        }
    }
}
