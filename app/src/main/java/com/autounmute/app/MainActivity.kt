package com.autounmute.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.content.ContextCompat
import com.autounmute.app.data.AppLanguage
import com.autounmute.app.data.DailySchedule
import com.autounmute.app.data.DateReminder
import com.autounmute.app.system.BeepPlayer
import com.autounmute.app.ui.DateReminderEditorDialog
import com.autounmute.app.ui.PermissionsSnapshot
import com.autounmute.app.ui.PrayerScreen
import com.autounmute.app.ui.ScheduleEditorDialog
import com.autounmute.app.ui.SchedulesScreen
import com.autounmute.app.ui.SettingsScreen
import com.autounmute.app.ui.TimerScreen
import com.autounmute.app.ui.stringsFor
import com.autounmute.app.ui.theme.AutoUnmuteTheme
import com.autounmute.app.util.PrayerTimeSlot
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {

    private val resumeTick = mutableLongStateOf(0L)

    private val notifPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) {
            resumeTick.longValue = System.currentTimeMillis()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val coordinator = (application as AutoUnmuteApp).coordinator
        coordinator.syncMonitorServiceState()

        setContent {
            val prefsVersion by coordinator.prefs.version.collectAsState()
            val resumedAt by resumeTick

            // Refresh UI snapshot whenever preferences change or activity resumes
            val snapshot = remember(prefsVersion, resumedAt) {
                Snapshot(
                    language = coordinator.prefs.language,
                    activeTimer = coordinator.prefs.activeTimer,
                    schedules = coordinator.prefs.getSchedules(),
                    dateReminders = coordinator.prefs.getDateReminders(),
                    prayerSlots = coordinator.prefs.getPrayerSlots(),
                    prayerMode = coordinator.prefs.prayerMode,
                    prayerRestoreVolume = coordinator.prefs.prayerRestoreVolumePercent,
                    history = coordinator.prefs.getHistory(),
                    autoDetectEnabled = coordinator.prefs.autoDetectEnabled,
                    autoDetectMinutes = coordinator.prefs.autoDetectDurationMinutes,
                    autoDetectScope = coordinator.prefs.autoDetectScope,
                    notifyOnUnmute = coordinator.prefs.notifyOnAutoUnmute,
                    beepOnMuteUnmute = coordinator.prefs.beepOnMuteUnmute,
                    showLockscreenCountdown = coordinator.prefs.showLockscreenCountdown,
                    defaultManualMinutes = coordinator.prefs.defaultManualMinutes,
                    defaultSilentMode = coordinator.prefs.defaultSilentMode,
                    defaultRestoreVolume = coordinator.prefs.defaultRestoreVolumePercent,
                    currentRingerMode = coordinator.audio.getCurrentRingerMode(),
                    permissions = PermissionsSnapshot(
                        hasDnd = coordinator.audio.hasDndAccess(),
                        hasNotifications = hasNotificationPermission(),
                        hasExactAlarm = coordinator.audio.canScheduleExactAlarms(),
                        ignoresBatteryOpt = coordinator.audio.isIgnoringBatteryOptimizations()
                    )
                )
            }

            var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
            var currentRinger by remember { mutableIntStateOf(snapshot.currentRingerMode) }

            LaunchedEffect(snapshot.activeTimer, resumedAt) {
                while (true) {
                    nowMillis = System.currentTimeMillis()
                    currentRinger = coordinator.audio.getCurrentRingerMode()
                    delay(1000L)
                }
            }

            val strings = remember(snapshot.language) { stringsFor(snapshot.language) }
            val layoutDirection = if (snapshot.language == AppLanguage.URDU) {
                LayoutDirection.Rtl
            } else {
                LayoutDirection.Ltr
            }

            AutoUnmuteTheme {
                CompositionLocalProvider(LocalLayoutDirection provides layoutDirection) {
                    AutoUnmuteScaffold(
                        strings = strings,
                        snapshot = snapshot.copy(currentRingerMode = currentRinger),
                        nowMillis = nowMillis,
                        onLanguageChange = { lang ->
                            coordinator.prefs.language = lang
                            coordinator.notifications.ensureChannels()
                            coordinator.reschedulePrayerTimes()
                            coordinator.refreshTimerNotificationAndWidget()
                        },
                        onStartSilent = { minutes, mode, restoreVol ->
                            coordinator.prefs.defaultManualMinutes = minutes
                            coordinator.prefs.defaultSilentMode = mode
                            coordinator.prefs.defaultRestoreVolumePercent = restoreVol
                            val ok = coordinator.startManualSilent(minutes, mode, restoreVol)
                            if (!ok) {
                                Toast.makeText(this, strings.missingDndToast, Toast.LENGTH_SHORT).show()
                                runCatching { startActivity(coordinator.audio.openDndSettingsIntent()) }
                            } else {
                                currentRinger = coordinator.audio.getCurrentRingerMode()
                            }
                        },
                        onExtend15 = { coordinator.extendActiveTimer(15) },
                        onRestoreNow = {
                            val ok = coordinator.restoreNormalNow(showAlert = false, playBeep = true)
                            if (!ok) {
                                Toast.makeText(this, strings.missingDndToast, Toast.LENGTH_SHORT).show()
                                runCatching { startActivity(coordinator.audio.openDndSettingsIntent()) }
                            } else {
                                currentRinger = coordinator.audio.getCurrentRingerMode()
                            }
                        },
                        onCancelTimer = { coordinator.cancelTimerOnly() },
                        onToggleAutoDetect = { enabled ->
                            coordinator.prefs.autoDetectEnabled = enabled
                            coordinator.syncMonitorServiceState()
                        },
                        onAutoDetectMinutesChange = { mins ->
                            coordinator.prefs.autoDetectDurationMinutes = mins
                            coordinator.syncMonitorServiceState()
                        },
                        onAutoDetectScopeChange = { scope ->
                            coordinator.prefs.autoDetectScope = scope
                        },
                        onToggleNotifyOnUnmute = { enabled ->
                            coordinator.prefs.notifyOnAutoUnmute = enabled
                        },
                        onToggleBeepOnMuteUnmute = { enabled ->
                            coordinator.prefs.beepOnMuteUnmute = enabled
                        },
                        onToggleLockscreenCountdown = { enabled ->
                            coordinator.prefs.showLockscreenCountdown = enabled
                            coordinator.refreshTimerNotificationAndWidget()
                        },
                        onTestMuteBeep = {
                            BeepPlayer.playMuteBeeps(this, enabled = true)
                        },
                        onTestUnmuteBeep = {
                            BeepPlayer.playUnmuteBeeps(this, enabled = true)
                        },
                        onUpdatePrayerSlot = { slot ->
                            coordinator.updatePrayerSlot(slot)
                        },
                        onSetAllPrayersEnabled = { enabled ->
                            coordinator.setAllPrayersEnabled(enabled)
                        },
                        onPrayerModeChange = { mode ->
                            coordinator.updatePrayerMode(mode)
                        },
                        onPrayerRestoreVolumeChange = { vol ->
                            coordinator.updatePrayerRestoreVolume(vol)
                        },
                        onSaveSchedule = { schedule ->
                            coordinator.upsertSchedule(schedule)
                        },
                        onToggleSchedule = { id, enabled ->
                            coordinator.toggleSchedule(id, enabled)
                        },
                        onDeleteSchedule = { id ->
                            coordinator.deleteSchedule(id)
                        },
                        onSaveDateAlarm = { reminder ->
                            coordinator.upsertDateReminder(reminder)
                        },
                        onToggleDateAlarm = { id, enabled ->
                            coordinator.toggleDateReminder(id, enabled)
                        },
                        onDeleteDateAlarm = { id ->
                            coordinator.deleteDateReminder(id)
                        },
                        onGrantDnd = {
                            runCatching { startActivity(coordinator.audio.openDndSettingsIntent()) }
                        },
                        onGrantNotifications = { requestNotificationPermission() },
                        onGrantExactAlarm = {
                            runCatching { startActivity(coordinator.audio.openExactAlarmSettingsIntent()) }
                        },
                        onGrantBatteryOpt = {
                            runCatching { startActivity(coordinator.audio.openBatteryOptimizationIntent()) }
                        },
                        onClearHistory = { coordinator.prefs.clearHistory() }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        resumeTick.longValue = System.currentTimeMillis()
    }

    private fun hasNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    private fun requestNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (!hasNotificationPermission()) {
                notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                openAppNotificationSettings()
            }
        } else {
            openAppNotificationSettings()
        }
    }

    private fun openAppNotificationSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:$packageName")
        }
        runCatching { startActivity(intent) }
    }
}

private data class Snapshot(
    val language: AppLanguage,
    val activeTimer: com.autounmute.app.data.ActiveTimer?,
    val schedules: List<DailySchedule>,
    val dateReminders: List<DateReminder>,
    val prayerSlots: List<PrayerTimeSlot>,
    val prayerMode: com.autounmute.app.data.SilentMode,
    val prayerRestoreVolume: Int,
    val history: List<com.autounmute.app.data.HistoryEntry>,
    val autoDetectEnabled: Boolean,
    val autoDetectMinutes: Int,
    val autoDetectScope: com.autounmute.app.data.AutoDetectScope,
    val notifyOnUnmute: Boolean,
    val beepOnMuteUnmute: Boolean,
    val showLockscreenCountdown: Boolean,
    val defaultManualMinutes: Int,
    val defaultSilentMode: com.autounmute.app.data.SilentMode,
    val defaultRestoreVolume: Int,
    val currentRingerMode: Int,
    val permissions: PermissionsSnapshot
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AutoUnmuteScaffold(
    strings: com.autounmute.app.ui.AppStrings,
    snapshot: Snapshot,
    nowMillis: Long,
    onLanguageChange: (AppLanguage) -> Unit,
    onStartSilent: (Int, com.autounmute.app.data.SilentMode, Int) -> Unit,
    onExtend15: () -> Unit,
    onRestoreNow: () -> Unit,
    onCancelTimer: () -> Unit,
    onToggleAutoDetect: (Boolean) -> Unit,
    onAutoDetectMinutesChange: (Int) -> Unit,
    onAutoDetectScopeChange: (com.autounmute.app.data.AutoDetectScope) -> Unit,
    onToggleNotifyOnUnmute: (Boolean) -> Unit,
    onToggleBeepOnMuteUnmute: (Boolean) -> Unit,
    onToggleLockscreenCountdown: (Boolean) -> Unit,
    onTestMuteBeep: () -> Unit,
    onTestUnmuteBeep: () -> Unit,
    onUpdatePrayerSlot: (PrayerTimeSlot) -> Unit,
    onSetAllPrayersEnabled: (Boolean) -> Unit,
    onPrayerModeChange: (com.autounmute.app.data.SilentMode) -> Unit,
    onPrayerRestoreVolumeChange: (Int) -> Unit,
    onSaveSchedule: (DailySchedule) -> Unit,
    onToggleSchedule: (String, Boolean) -> Unit,
    onDeleteSchedule: (String) -> Unit,
    onSaveDateAlarm: (DateReminder) -> Unit,
    onToggleDateAlarm: (String, Boolean) -> Unit,
    onDeleteDateAlarm: (String) -> Unit,
    onGrantDnd: () -> Unit,
    onGrantNotifications: () -> Unit,
    onGrantExactAlarm: () -> Unit,
    onGrantBatteryOpt: () -> Unit,
    onClearHistory: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showYearlySubTab by remember { mutableStateOf(false) }
    var editingSchedule by remember { mutableStateOf<DailySchedule?>(null) }
    var showEditor by remember { mutableStateOf(false) }
    var editingDateReminder by remember { mutableStateOf<DateReminder?>(null) }
    var showDateEditor by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        strings.appTitle,
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    TextButton(
                        onClick = {
                            onLanguageChange(
                                if (snapshot.language == AppLanguage.URDU) AppLanguage.ENGLISH
                                else AppLanguage.URDU
                            )
                        }
                    ) {
                        Text(
                            if (snapshot.language == AppLanguage.URDU) "EN" else "اردو",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        floatingActionButton = {
            if (selectedTab == 2) {
                FloatingActionButton(
                    onClick = {
                        if (showYearlySubTab) {
                            editingDateReminder = null
                            showDateEditor = true
                        } else {
                            editingSchedule = null
                            showEditor = true
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) {
                    Icon(
                        Icons.Outlined.Add,
                        contentDescription = if (showYearlySubTab) strings.addDateAlarm else strings.addSchedule
                    )
                }
            }
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = { Icon(Icons.Outlined.Timer, contentDescription = null) },
                    label = { Text(strings.tabTimer) }
                )
                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Outlined.Mosque, contentDescription = null) },
                    label = { Text(strings.tabPrayer) }
                )
                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Outlined.Schedule, contentDescription = null) },
                    label = { Text(strings.tabSchedules) }
                )
                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                    label = { Text(strings.tabSettings) }
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            when (selectedTab) {
                0 -> TimerScreen(
                    strings = strings,
                    nowMillis = nowMillis,
                    currentRingerMode = snapshot.currentRingerMode,
                    activeTimer = snapshot.activeTimer,
                    permissions = snapshot.permissions,
                    defaultManualMinutes = snapshot.defaultManualMinutes,
                    defaultSilentMode = snapshot.defaultSilentMode,
                    defaultRestoreVolumePercent = snapshot.defaultRestoreVolume,
                    autoDetectEnabled = snapshot.autoDetectEnabled,
                    autoDetectMinutes = snapshot.autoDetectMinutes,
                    onGrantDnd = onGrantDnd,
                    onStartSilent = onStartSilent,
                    onExtend15 = onExtend15,
                    onRestoreNow = onRestoreNow,
                    onCancelTimer = onCancelTimer,
                    onToggleAutoDetect = onToggleAutoDetect
                )
                1 -> PrayerScreen(
                    strings = strings,
                    language = snapshot.language,
                    nowMillis = nowMillis,
                    prayerSlots = snapshot.prayerSlots,
                    prayerMode = snapshot.prayerMode,
                    prayerRestoreVolumePercent = snapshot.prayerRestoreVolume,
                    onUpdateSlot = onUpdatePrayerSlot,
                    onSetAllEnabled = onSetAllPrayersEnabled,
                    onModeChange = onPrayerModeChange,
                    onRestoreVolumeChange = onPrayerRestoreVolumeChange
                )
                2 -> SchedulesScreen(
                    strings = strings,
                    language = snapshot.language,
                    nowMillis = nowMillis,
                    showYearlySubTab = showYearlySubTab,
                    onSubTabChange = { showYearlySubTab = it },
                    schedules = snapshot.schedules,
                    dateReminders = snapshot.dateReminders,
                    onAddClick = {
                        editingSchedule = null
                        showEditor = true
                    },
                    onAddPreset = { preset ->
                        editingSchedule = preset
                        showEditor = true
                    },
                    onEditClick = { schedule ->
                        editingSchedule = schedule
                        showEditor = true
                    },
                    onToggleSchedule = onToggleSchedule,
                    onDeleteSchedule = onDeleteSchedule,
                    onAddDateAlarmClick = {
                        editingDateReminder = null
                        showDateEditor = true
                    },
                    onEditDateAlarmClick = { reminder ->
                        editingDateReminder = reminder
                        showDateEditor = true
                    },
                    onToggleDateAlarm = onToggleDateAlarm,
                    onDeleteDateAlarm = onDeleteDateAlarm
                )
                3 -> SettingsScreen(
                    strings = strings,
                    language = snapshot.language,
                    autoDetectEnabled = snapshot.autoDetectEnabled,
                    autoDetectMinutes = snapshot.autoDetectMinutes,
                    autoDetectScope = snapshot.autoDetectScope,
                    notifyOnUnmute = snapshot.notifyOnUnmute,
                    beepOnMuteUnmute = snapshot.beepOnMuteUnmute,
                    showLockscreenCountdown = snapshot.showLockscreenCountdown,
                    permissions = snapshot.permissions,
                    history = snapshot.history,
                    onLanguageChange = onLanguageChange,
                    onToggleAutoDetect = onToggleAutoDetect,
                    onAutoDetectMinutesChange = onAutoDetectMinutesChange,
                    onAutoDetectScopeChange = onAutoDetectScopeChange,
                    onToggleNotifyOnUnmute = onToggleNotifyOnUnmute,
                    onToggleBeepOnMuteUnmute = onToggleBeepOnMuteUnmute,
                    onToggleLockscreenCountdown = onToggleLockscreenCountdown,
                    onTestMuteBeep = onTestMuteBeep,
                    onTestUnmuteBeep = onTestUnmuteBeep,
                    onGrantDnd = onGrantDnd,
                    onGrantNotifications = onGrantNotifications,
                    onGrantExactAlarm = onGrantExactAlarm,
                    onGrantBatteryOpt = onGrantBatteryOpt,
                    onClearHistory = onClearHistory
                )
            }
        }
    }

    if (showEditor) {
        ScheduleEditorDialog(
            strings = strings,
            existing = editingSchedule,
            onDismiss = { showEditor = false },
            onSave = { schedule ->
                onSaveSchedule(schedule)
                showEditor = false
            }
        )
    }

    if (showDateEditor) {
        DateReminderEditorDialog(
            strings = strings,
            language = snapshot.language,
            existing = editingDateReminder,
            onDismiss = { showDateEditor = false },
            onSave = { reminder ->
                onSaveDateAlarm(reminder)
                showDateEditor = false
            }
        )
    }
}
