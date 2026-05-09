// app/src/main/java/com/habitflow/app/ui/viewmodel/SettingsViewModel.kt
package com.habitflow.app.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.habitflow.app.data.preferences.UserPreferencesRepository
import com.habitflow.app.worker.DailyReminderWorker
import com.habitflow.app.worker.MissedHabitAlertWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import android.content.Context
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val prefs: UserPreferencesRepository,
    @ApplicationContext private val context: Context,
) : ViewModel() {

    val remindersEnabled: StateFlow<Boolean> = prefs.remindersEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), true)

    val reminderHour: StateFlow<Int> = prefs.reminderHour
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 8)

    val reminderMinute: StateFlow<Int> = prefs.reminderMinute
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val darkModeEnabled: StateFlow<Boolean> = prefs.darkModeEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), false)

    fun setRemindersEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefs.setRemindersEnabled(enabled)
            if (enabled) {
                DailyReminderWorker.schedule(context, reminderHour.value, reminderMinute.value)
                MissedHabitAlertWorker.schedule(context)
            } else {
                androidx.work.WorkManager.getInstance(context)
                    .cancelUniqueWork(DailyReminderWorker.WORK_NAME)
                androidx.work.WorkManager.getInstance(context)
                    .cancelUniqueWork(MissedHabitAlertWorker.WORK_NAME)
            }
        }
    }

    fun setReminderTime(hour: Int, minute: Int) {
        viewModelScope.launch {
            prefs.setReminderTime(hour, minute)
            if (remindersEnabled.value) {
                DailyReminderWorker.schedule(context, hour, minute)
            }
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { prefs.setDarkMode(enabled) }
    }
}


// ─────────────────────────────────────────────────────────────────────────────
// app/src/main/java/com/habitflow/app/ui/screen/SettingsScreen.kt
// ─────────────────────────────────────────────────────────────────────────────
package com.habitflow.app.ui.screen

import android.app.TimePickerDialog
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.*
import androidx.compose.ui.unit.*
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.habitflow.app.ui.viewmodel.SettingsViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    navController: NavController,
    vm: SettingsViewModel = hiltViewModel(),
) {
    val remindersEnabled by vm.remindersEnabled.collectAsStateWithLifecycle()
    val reminderHour     by vm.reminderHour.collectAsStateWithLifecycle()
    val reminderMinute   by vm.reminderMinute.collectAsStateWithLifecycle()
    val darkMode         by vm.darkModeEnabled.collectAsStateWithLifecycle()
    val context          = LocalContext.current

    val reminderTimeLabel = remember(reminderHour, reminderMinute) {
        "%02d:%02d".format(reminderHour, reminderMinute)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFFF6F8FA)),
            )
        },
        containerColor = Color(0xFFF6F8FA),
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // ── Notifications section ─────────────────────────────────────────
            item {
                SettingsSectionLabel("Notifications")
            }
            item {
                SettingsToggleRow(
                    icon     = Icons.Default.Notifications,
                    title    = "Daily Reminders",
                    subtitle = "Get notified to complete your habits",
                    checked  = remindersEnabled,
                    onCheckedChange = vm::setRemindersEnabled,
                )
            }
            if (remindersEnabled) {
                item {
                    SettingsClickRow(
                        icon     = Icons.Default.Schedule,
                        title    = "Reminder Time",
                        subtitle = reminderTimeLabel,
                        onClick  = {
                            TimePickerDialog(
                                context,
                                { _, h, m -> vm.setReminderTime(h, m) },
                                reminderHour,
                                reminderMinute,
                                true,
                            ).show()
                        },
                    )
                }
            }

            // ── Appearance section ────────────────────────────────────────────
            item { Spacer(Modifier.height(4.dp)); SettingsSectionLabel("Appearance") }
            item {
                SettingsToggleRow(
                    icon     = Icons.Default.DarkMode,
                    title    = "Dark Mode",
                    subtitle = "Switch to dark colour scheme",
                    checked  = darkMode,
                    onCheckedChange = vm::setDarkMode,
                )
            }

            // ── Data section ──────────────────────────────────────────────────
            item { Spacer(Modifier.height(4.dp)); SettingsSectionLabel("Data") }
            item {
                SettingsClickRow(
                    icon     = Icons.Default.FileDownload,
                    title    = "Export CSV",
                    subtitle = "Save all task history as a spreadsheet",
                    onClick  = { /* trigger CsvExporter */ },
                )
            }
            item {
                SettingsClickRow(
                    icon     = Icons.Default.Backup,
                    title    = "Backup Database",
                    subtitle = "Copy database to device storage",
                    onClick  = { /* trigger backup */ },
                )
            }
            item {
                SettingsClickRow(
                    icon     = Icons.Default.RestorePage,
                    title    = "Restore Database",
                    subtitle = "Restore from a previous backup",
                    onClick  = { /* trigger restore */ },
                )
            }

            item { Spacer(Modifier.height(80.dp)) }
        }
    }
}

@Composable
private fun SettingsSectionLabel(label: String) {
    Text(
        label,
        style   = MaterialTheme.typography.labelLarge,
        color   = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(vertical = 4.dp),
    )
}

@Composable
fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                Text(subtitle, style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray)
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedTrackColor = Color(0xFF2DB87A),
                    checkedThumbColor = Color.White,
                ),
            )
        }
    }
}

@Composable
fun SettingsClickRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    ElevatedCard(modifier = Modifier.fillMaxWidth(), onClick = onClick) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.bodyLarge)
                Text(subtitle, style = MaterialTheme.typography.bodySmall,
                    color = Color.Gray)
            }
            Icon(Icons.Default.ChevronRight, null, tint = Color.LightGray)
        }
    }
}
