package com.example.ui

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.HourglassEmpty
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Nightlight
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material.icons.filled.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.TextButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.AlertDialog
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material.icons.filled.TrendingDown
import androidx.compose.material.icons.filled.Add
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.clickable
import kotlinx.coroutines.launch
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.example.alarm.DownloadState
import com.example.alarm.SoundOption
import com.example.data.PrayerTimeEntity
import com.example.data.CompletedPrayerEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainPrayerScreen(viewModel: PrayerViewModel) {
    val context = LocalContext.current

    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val completedPrayers by viewModel.allCompletedPrayers.collectAsState()
    var showLogDialogForPrayer by remember { mutableStateOf<String?>(null) }
    val todayStr = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()) }

    // Observe states from ViewModel
    val city by viewModel.city.collectAsState()
    val country by viewModel.country.collectAsState()
    val methodId by viewModel.methodId.collectAsState()
    val leadMinutes by viewModel.leadMinutes.collectAsState()
    val notifyEnabled by viewModel.notifyEnabled.collectAsState()
    val selectedSoundId by viewModel.selectedSoundId.collectAsState()
    val uiState by viewModel.uiState.collectAsState()
    val nextPrayer by viewModel.nextPrayer.collectAsState()
    val activePreviewId by viewModel.activePreviewId.collectAsState()
    val downloadStates by viewModel.soundManager.downloadStates.collectAsState()

    // Form inputs
    var cityInput by remember { mutableStateOf(city) }
    var countryInput by remember { mutableStateOf(country) }
    var isSettingsExpanded by remember { mutableStateOf(false) }

    // Synchronize inputs when city/country flows update
    LaunchedEffect(city, country) {
        cityInput = city
        countryInput = country
    }

    // Handle incoming notification messages / toasts
    LaunchedEffect(Unit) {
        viewModel.messageFlow.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    // Request permissions launcher (Android 13+)
    var hasNotificationPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
            } else {
                true
            }
        )
    }

    val requestPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasNotificationPermission = isGranted
        if (!isGranted) {
            Toast.makeText(context, "Notification permission is required to receive prayer alerts", Toast.LENGTH_LONG).show()
        }
    }

    // Check alarm manager permission (Android 12+)
    var hasExactAlarmPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }
        )
    }

    // Lifecycle resume check to verify if user granted permissions in settings
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasNotificationPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                } else {
                    true
                }

                hasExactAlarmPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                    alarmManager.canScheduleExactAlarms()
                } else {
                    true
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Lifecycle check when notifyEnabled is toggled on
    LaunchedEffect(notifyEnabled) {
        if (notifyEnabled) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotificationPermission) {
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
                hasExactAlarmPermission = alarmManager.canScheduleExactAlarms()
            }
        }
    }

    if (showLogDialogForPrayer != null) {
        val prayerName = showLogDialogForPrayer!!
        var selectedType by remember { mutableStateOf("Fard") }
        
        AlertDialog(
            onDismissRequest = { showLogDialogForPrayer = null },
            title = { Text(text = "Log $prayerName") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(text = "Mark your prayer for today ($todayStr) as:")
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedType = "Fard" }
                            .padding(vertical = 4.dp)
                    ) {
                        RadioButton(selected = selectedType == "Fard", onClick = { selectedType = "Fard" })
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Fard (Obligatory)")
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { selectedType = "Khaza" }
                            .padding(vertical = 4.dp)
                    ) {
                        RadioButton(selected = selectedType == "Khaza", onClick = { selectedType = "Khaza" })
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(text = "Khaza / Qaza (Missed/Makeup)")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.logCompletedPrayer(prayerName, selectedType, todayStr)
                        showLogDialogForPrayer = null
                    }
                ) {
                    Text(text = "Log")
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogDialogForPrayer = null }) {
                    Text(text = "Cancel")
                }
            }
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.background,
                modifier = Modifier.width(340.dp)
            ) {
                TrackerDrawerContent(
                    completedPrayers = completedPrayers,
                    onLogPrayer = { name, type, date -> viewModel.logCompletedPrayer(name, type, date) },
                    onDeletePrayer = { entity -> viewModel.deleteCompletedPrayer(entity) },
                    onCloseDrawer = { scope.launch { drawerState.close() } }
                )
            }
        },
        gesturesEnabled = true
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = "Namaz Times",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            fontSize = 22.sp
                        )
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = {
                                scope.launch {
                                    drawerState.open()
                                }
                            },
                            modifier = Modifier.testTag("menu_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Menu,
                                contentDescription = "Open Tracker",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    },
                actions = {
                    IconButton(
                        onClick = { viewModel.fetchPrayerTimesFromNetwork() },
                        modifier = Modifier.testTag("refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Sync Times",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // --- HEADER INFO & COUNTDOWN ---
            item {
                HeaderSection(
                    city = city,
                    country = country,
                    todayPrayers = (uiState as? PrayerUiState.Success)?.todayPrayers,
                    nextPrayer = nextPrayer
                )
            }

            // --- PERMISSION ALERT BOX (Android 12+ / 13+) ---
            if (notifyEnabled && (!hasNotificationPermission || !hasExactAlarmPermission)) {
                item {
                    PermissionAlertCard(
                        hasNotification = hasNotificationPermission,
                        hasExactAlarm = hasExactAlarmPermission,
                        onRequestNotification = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        onRequestExactAlarm = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                    data = Uri.parse("package:${context.packageName}")
                                }
                                context.startActivity(intent)
                            }
                        }
                    )
                }
            }

            // --- MAIN STATE HANDLING ---
            when (val state = uiState) {
                is PrayerUiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Loading prayer timings...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f)
                                )
                            }
                        }
                    }
                }
                is PrayerUiState.Error -> {
                    item {
                        ErrorCard(
                            message = state.message,
                            onRetry = { viewModel.fetchPrayerTimesFromNetwork() }
                        )
                    }
                }
                is PrayerUiState.Success -> {
                    // Today's Timings List
                    state.todayPrayers?.let { today ->
                        val fajrEntry = completedPrayers.firstOrNull { it.prayerName.equals("Fajr", ignoreCase = true) && it.dateStr == todayStr }
                        val dhuhrEntry = completedPrayers.firstOrNull { it.prayerName.equals("Dhuhr", ignoreCase = true) && it.dateStr == todayStr }
                        val asrEntry = completedPrayers.firstOrNull { it.prayerName.equals("Asr", ignoreCase = true) && it.dateStr == todayStr }
                        val maghribEntry = completedPrayers.firstOrNull { it.prayerName.equals("Maghrib", ignoreCase = true) && it.dateStr == todayStr }
                        val ishaEntry = completedPrayers.firstOrNull { it.prayerName.equals("Isha", ignoreCase = true) && it.dateStr == todayStr }

                        item {
                            Text(
                                text = "Today's Timings",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                                modifier = Modifier.padding(bottom = 4.dp)
                            )
                        }

                        val highlightedPrayer = nextPrayer?.name ?: ""

                        item {
                            PrayerTimeRow(
                                name = "Fajr",
                                time = today.cleanFajr,
                                icon = Icons.Default.Nightlight,
                                isHighlighted = highlightedPrayer == "Fajr",
                                isPrayed = fajrEntry != null,
                                onQuickLog = {
                                    if (fajrEntry != null) {
                                        viewModel.deleteCompletedPrayer(fajrEntry)
                                    } else {
                                        viewModel.logCompletedPrayer("Fajr", "Fard", todayStr)
                                    }
                                }
                            ) {
                                showLogDialogForPrayer = "Fajr"
                            }
                        }
                        item {
                            PrayerTimeRow(
                                name = "Sunrise",
                                time = today.cleanSunrise,
                                icon = Icons.Default.WbTwilight,
                                isHighlighted = highlightedPrayer == "Sunrise"
                            )
                        }
                        item {
                            PrayerTimeRow(
                                name = "Dhuhr",
                                time = today.cleanDhuhr,
                                icon = Icons.Default.WbSunny,
                                isHighlighted = highlightedPrayer == "Dhuhr",
                                isPrayed = dhuhrEntry != null,
                                onQuickLog = {
                                    if (dhuhrEntry != null) {
                                        viewModel.deleteCompletedPrayer(dhuhrEntry)
                                    } else {
                                        viewModel.logCompletedPrayer("Dhuhr", "Fard", todayStr)
                                    }
                                }
                            ) {
                                showLogDialogForPrayer = "Dhuhr"
                            }
                        }
                        item {
                            PrayerTimeRow(
                                name = "Asr",
                                time = today.cleanAsr,
                                icon = Icons.Default.Cloud,
                                isHighlighted = highlightedPrayer == "Asr",
                                isPrayed = asrEntry != null,
                                onQuickLog = {
                                    if (asrEntry != null) {
                                        viewModel.deleteCompletedPrayer(asrEntry)
                                    } else {
                                        viewModel.logCompletedPrayer("Asr", "Fard", todayStr)
                                    }
                                }
                            ) {
                                showLogDialogForPrayer = "Asr"
                            }
                        }
                        item {
                            PrayerTimeRow(
                                name = "Maghrib",
                                time = today.cleanMaghrib,
                                icon = Icons.Default.WbTwilight,
                                isHighlighted = highlightedPrayer == "Maghrib",
                                isPrayed = maghribEntry != null,
                                onQuickLog = {
                                    if (maghribEntry != null) {
                                        viewModel.deleteCompletedPrayer(maghribEntry)
                                    } else {
                                        viewModel.logCompletedPrayer("Maghrib", "Fard", todayStr)
                                    }
                                }
                            ) {
                                showLogDialogForPrayer = "Maghrib"
                            }
                        }
                        item {
                            PrayerTimeRow(
                                name = "Isha",
                                time = today.cleanIsha,
                                icon = Icons.Default.Nightlight,
                                isHighlighted = highlightedPrayer == "Isha",
                                isPrayed = ishaEntry != null,
                                onQuickLog = {
                                    if (ishaEntry != null) {
                                        viewModel.deleteCompletedPrayer(ishaEntry)
                                    } else {
                                        viewModel.logCompletedPrayer("Isha", "Fard", todayStr)
                                    }
                                }
                            ) {
                                showLogDialogForPrayer = "Isha"
                            }
                        }
                    }
                }
            }

            // --- SOUND PREVIEWS SECTION ---
            item {
                SoundPreviewsCard(
                    soundOptions = viewModel.soundManager.soundOptions,
                    selectedSoundId = selectedSoundId,
                    activePreviewId = activePreviewId,
                    downloadStates = downloadStates,
                    onTogglePreview = { viewModel.togglePreview(it) },
                    onSelectSound = { viewModel.downloadAndSelectSound(it) }
                )
            }

            // --- SETTINGS TOGGLE AREA ---
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(28.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { isSettingsExpanded = !isSettingsExpanded },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Notifications,
                                    contentDescription = "Preferences",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Alarms & Customizer",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = "Configure city, lead times & methods",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                    )
                                }
                            }
                            Icon(
                                imageVector = if (isSettingsExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                                contentDescription = "Expand Settings",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }

                        AnimatedVisibility(
                            visible = isSettingsExpanded,
                            enter = fadeIn() + expandVertically(),
                            exit = fadeOut() + shrinkVertically()
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                // Global Alarm Switch
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Prayer Notifications",
                                            fontWeight = FontWeight.SemiBold,
                                            style = MaterialTheme.typography.bodyLarge
                                        )
                                        Text(
                                            text = "Trigger alarms before prayers",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                                        )
                                    }
                                    Switch(
                                        checked = notifyEnabled,
                                        onCheckedChange = { viewModel.toggleNotifyEnabled(it) },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = MaterialTheme.colorScheme.primary,
                                            checkedTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                                        ),
                                        modifier = Modifier.testTag("notification_switch")
                                    )
                                }

                                // Lead-Time Slider (Required: 20 minutes before each prayer by default)
                                AnimatedVisibility(visible = notifyEnabled) {
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "Notification Lead Time",
                                                fontWeight = FontWeight.SemiBold,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                            Text(
                                                text = "$leadMinutes minutes before",
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.primary,
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                        Slider(
                                            value = leadMinutes.toFloat(),
                                            onValueChange = { viewModel.updateLeadMinutes(it.toInt()) },
                                            valueRange = 5f..60f,
                                            steps = 11,
                                            colors = SliderDefaults.colors(
                                                thumbColor = MaterialTheme.colorScheme.primary,
                                                activeTrackColor = MaterialTheme.colorScheme.primary
                                            )
                                        )
                                        Text(
                                            text = "Alarms will go off precisely $leadMinutes minutes before the actual prayer starts.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                                            modifier = Modifier.padding(top = 4.dp)
                                        )
                                    }
                                }

                                // City & Country Inputs
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text(
                                        text = "Location Settings",
                                        fontWeight = FontWeight.SemiBold,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    OutlinedTextField(
                                        value = cityInput,
                                        onValueChange = { cityInput = it },
                                        label = { Text("City") },
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                                            focusedLabelColor = MaterialTheme.colorScheme.primary
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("city_input")
                                    )
                                    OutlinedTextField(
                                        value = countryInput,
                                        onValueChange = { countryInput = it },
                                        label = { Text("Country") },
                                        singleLine = true,
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                                            focusedLabelColor = MaterialTheme.colorScheme.primary
                                        ),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("country_input")
                                    )
                                    Button(
                                        onClick = {
                                            viewModel.updateCityAndCountry(cityInput, countryInput)
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("save_location_button"),
                                        shape = RoundedCornerShape(8.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary
                                        )
                                    ) {
                                        Text("Save & Fetch Prayer Times", fontWeight = FontWeight.Bold)
                                    }
                                }

                                // Calculation Methods Dropdown
                                var isMethodDropdownExpanded by remember { mutableStateOf(false) }
                                val activeMethodName = viewModel.calculationMethods.find { it.first == methodId }?.second ?: "Default Method"

                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Calculation Method",
                                        fontWeight = FontWeight.SemiBold,
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(56.dp)
                                            .border(
                                                1.dp,
                                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.4f),
                                                RoundedCornerShape(8.dp)
                                            )
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { isMethodDropdownExpanded = true }
                                            .padding(horizontal = 16.dp, vertical = 8.dp),
                                        contentAlignment = Alignment.CenterStart
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(text = activeMethodName, style = MaterialTheme.typography.bodyLarge)
                                            Icon(
                                                imageVector = Icons.Default.ArrowDropDown,
                                                contentDescription = "Show calculation methods"
                                            )
                                        }

                                        DropdownMenu(
                                            expanded = isMethodDropdownExpanded,
                                            onDismissRequest = { isMethodDropdownExpanded = false },
                                            modifier = Modifier.fillMaxWidth(0.9f)
                                        ) {
                                            viewModel.calculationMethods.forEach { (id, name) ->
                                                DropdownMenuItem(
                                                    text = { Text(name) },
                                                    onClick = {
                                                        viewModel.updateMethod(id)
                                                        isMethodDropdownExpanded = false
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
fun HeaderSection(
    city: String,
    country: String,
    todayPrayers: PrayerTimeEntity?,
    nextPrayer: NextPrayerInfo?
) {
    val dateStr = SimpleDateFormat("EEEE, d MMMM", Locale.getDefault()).format(Date())
    
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // --- HEADER TITLE & SUBTITLE (Left-Aligned) ---
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp)
        ) {
            Text(
                text = city.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() },
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontWeight = FontWeight.Medium,
                    letterSpacing = (-0.5).sp
                ),
                color = MaterialTheme.colorScheme.onBackground
            )
            val subtitleText = buildString {
                append(dateStr)
                todayPrayers?.hijriDateStr?.let { hijri ->
                    if (hijri.isNotEmpty()) {
                        append(" • ")
                        append(hijri)
                    }
                }
            }
            Text(
                text = subtitleText,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontWeight = FontWeight.Medium
                ),
                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.8f) // matching text-[#938F99]
            )
        }

        // --- NEXT PRAYER CARD ---
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(0.dp) // Flat and clean to fit M3 design
                .testTag("next_prayer_card"),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            shape = RoundedCornerShape(28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    // Left Column
                    Column {
                        Box(
                            modifier = Modifier
                                .background(MaterialTheme.colorScheme.onPrimaryContainer, RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "Next Prayer",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                letterSpacing = 1.sp
                            )
                        }
                        
                        Text(
                            text = nextPrayer?.name ?: "No Prayers",
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontWeight = FontWeight.Light,
                                fontSize = 36.sp
                            ),
                            color = Color.White,
                            modifier = Modifier.padding(top = 16.dp)
                        )
                    }

                    // Right Column
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = nextPrayer?.timeStr ?: "--:--",
                            style = MaterialTheme.typography.headlineLarge.copy(
                                fontWeight = FontWeight.Medium,
                                fontSize = 32.sp
                            ),
                            color = Color.White
                        )
                        
                        Text(
                            text = nextPrayer?.formattedRemaining ?: "Calculating...",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = FontWeight.Medium
                            ),
                            color = MaterialTheme.colorScheme.primary, // matches text-[#D0BCFF]
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Alert Indicator Set for Countdown Card
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0x4D1D192B), RoundedCornerShape(16.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.NotificationsActive,
                        contentDescription = "Notification Active",
                        tint = MaterialTheme.colorScheme.primary, // matches text-[#D0BCFF]
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Alert set for ${nextPrayer?.timeStr ?: "--:--"} (Adhan chime)",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Medium
                        ),
                        color = MaterialTheme.colorScheme.onPrimaryContainer // matches text-[#E8DEF8]
                    )
                }
            }
        }
    }
}

@Composable
fun PrayerTimeRow(
    name: String,
    time: String,
    icon: ImageVector,
    isHighlighted: Boolean,
    isPrayed: Boolean = false,
    onQuickLog: (() -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    val cardBgColor = if (isHighlighted) {
        Color(0x1AD0BCFF) // bg-[#D0BCFF]/10
    } else {
        MaterialTheme.colorScheme.surface // bg-[#2B2930]
    }

    val tintColor = if (isHighlighted) {
        MaterialTheme.colorScheme.primary // #D0BCFF
    } else {
        MaterialTheme.colorScheme.onSurface // #E6E1E9
    }

    val contentAlpha = if (isHighlighted) 1.0f else 0.5f

    // Animating tracker circle size, color, and border color
    val targetSize = if (isPrayed) 26.dp else 8.dp
    val targetColor = if (isPrayed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
    val targetBorderColor = if (isPrayed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)

    val animatedSize by animateDpAsState(
        targetValue = targetSize,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "circleSize"
    )

    val animatedColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(durationMillis = 250),
        label = "circleColor"
    )

    val animatedBorderColor by animateColorAsState(
        targetValue = targetBorderColor,
        animationSpec = tween(durationMillis = 250),
        label = "borderColor"
    )

    val baseModifier = Modifier
        .fillMaxWidth()
        .testTag("prayer_row_$name")
    val cardModifier = if (onClick != null) {
        baseModifier.clickable { onClick() }
    } else {
        baseModifier
    }

    Card(
        modifier = cardModifier,
        colors = CardDefaults.cardColors(containerColor = cardBgColor),
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = name,
                    tint = tintColor.copy(alpha = contentAlpha),
                    modifier = Modifier.size(24.dp)
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = name,
                        fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Medium,
                        style = MaterialTheme.typography.titleMedium,
                        color = tintColor.copy(alpha = contentAlpha)
                    )
                    if (isHighlighted) {
                        Text(
                            text = "Next Active Prayer",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = tintColor.copy(alpha = 0.8f)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.End
            ) {
                Text(
                    text = time,
                    fontWeight = if (isHighlighted) FontWeight.Bold else FontWeight.Normal,
                    fontSize = 18.sp,
                    fontFamily = FontFamily.Monospace,
                    color = tintColor.copy(alpha = contentAlpha)
                )

                if (onQuickLog != null) {
                    Spacer(modifier = Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clickable { onQuickLog() }
                            .testTag("quick_log_$name"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .border(
                                    width = 2.dp,
                                    color = animatedBorderColor,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(animatedSize)
                                    .clip(CircleShape)
                                    .background(animatedColor)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SoundPreviewsCard(
    soundOptions: List<SoundOption>,
    selectedSoundId: String,
    activePreviewId: String?,
    downloadStates: Map<String, DownloadState>,
    onTogglePreview: (String) -> Unit,
    onSelectSound: (String) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(28.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                    contentDescription = "Notification Sound Settings",
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "Notification Sound Profiles",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Listen & choose your preferred alert audio",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                soundOptions.forEach { option ->
                    val isSelected = selectedSoundId == option.id
                    val isPlaying = activePreviewId == option.id
                    val downloadState = downloadStates[option.id] ?: DownloadState.Idle

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.05f)
                                else Color.Transparent,
                                RoundedCornerShape(12.dp)
                            )
                            .border(
                                1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f),
                                RoundedCornerShape(12.dp)
                            )
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = option.name,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (isSelected) {
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(
                                        imageVector = Icons.Default.CheckCircle,
                                        contentDescription = "Active",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                            Text(
                                text = option.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // Play/Stop Preview Button
                            IconButton(
                                onClick = { onTogglePreview(option.id) },
                                modifier = Modifier.testTag("preview_btn_${option.id}")
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                                    contentDescription = if (isPlaying) "Stop Audio Preview" else "Play Audio Preview",
                                    tint = if (isPlaying) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                                )
                            }

                            Spacer(modifier = Modifier.width(4.dp))

                            // Status / Select Button
                            when (downloadState) {
                                is DownloadState.Downloading -> {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(24.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                is DownloadState.Downloaded, is DownloadState.Idle -> {
                                    if (isSelected) {
                                        Text(
                                            text = "Active",
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold,
                                            style = MaterialTheme.typography.bodyMedium,
                                            modifier = Modifier.padding(horizontal = 12.dp)
                                        )
                                    } else {
                                        Button(
                                            onClick = { onSelectSound(option.id) },
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                                                contentColor = MaterialTheme.colorScheme.primary
                                            ),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                            modifier = Modifier.height(36.dp).testTag("select_sound_${option.id}")
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = if (downloadState is DownloadState.Downloaded) Icons.Default.Check else Icons.Default.Download,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = if (downloadState is DownloadState.Downloaded) "Choose" else "Get",
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                                is DownloadState.Error -> {
                                    Icon(
                                        imageVector = Icons.Default.Info,
                                        contentDescription = "Failed to download",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clickable { onSelectSound(option.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun PermissionAlertCard(
    hasNotification: Boolean,
    hasExactAlarm: Boolean,
    onRequestNotification: () -> Unit,
    onRequestExactAlarm: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.3f)),
        shape = RoundedCornerShape(28.dp),
        border = borderModifierForWarning()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.NotificationsOff,
                    contentDescription = "Permissions Required",
                    tint = MaterialTheme.colorScheme.error
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "Permission Action Required",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.titleMedium
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "To send notifications exactly 20 minutes before namaz starts, Android requires specific permissions.",
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(modifier = Modifier.height(12.dp))
            
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!hasNotification) {
                    Button(
                        onClick = onRequestNotification,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Enable Notification Alerts", fontWeight = FontWeight.Bold)
                    }
                }
                if (!hasExactAlarm) {
                    Button(
                        onClick = onRequestExactAlarm,
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Grant Exact Alarm Permission", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ErrorCard(message: String, onRetry: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f)),
        shape = RoundedCornerShape(28.dp)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = "Error",
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = message,
                color = MaterialTheme.colorScheme.onErrorContainer,
                fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text("Try Again", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun borderModifierForWarning(): androidx.compose.foundation.BorderStroke {
    return androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f))
}

@Composable
fun TrackerDrawerContent(
    completedPrayers: List<CompletedPrayerEntity>,
    onLogPrayer: (String, String, String) -> Unit,
    onDeletePrayer: (CompletedPrayerEntity) -> Unit,
    onCloseDrawer: () -> Unit
) {
    val standardPrayers = remember { listOf("Fajr", "Dhuhr", "Asr", "Maghrib", "Isha") }
    val availableMonths = remember(completedPrayers) {
        val months = completedPrayers.map { it.dateStr.take(7) }.distinct().toMutableList()
        val todayMonth = SimpleDateFormat("yyyy-MM", Locale.getDefault()).format(Date())
        if (!months.contains(todayMonth)) {
            months.add(0, todayMonth)
        }
        months.sortedDescending()
    }
    var selectedMonth by remember(availableMonths) { mutableStateOf(availableMonths.firstOrNull() ?: "") }
    val currentIndex = availableMonths.indexOf(selectedMonth)

    val monthlyStats = remember(completedPrayers, selectedMonth) {
        val filtered = completedPrayers.filter { it.dateStr.startsWith(selectedMonth) }
        val counts = standardPrayers.associateWith { name ->
            filtered.count { it.prayerName.equals(name, ignoreCase = true) }
        }
        val nonZeroCounts = counts.filter { it.value > 0 }
        val most = if (nonZeroCounts.isEmpty()) {
            emptyList()
        } else {
            val maxVal = nonZeroCounts.values.maxOrNull() ?: 0
            nonZeroCounts.filter { it.value == maxVal }.keys.toList()
        }
        val least = if (counts.isEmpty()) {
            emptyList()
        } else {
            val minVal = counts.values.minOrNull() ?: 0
            counts.filter { it.value == minVal }.keys.toList()
        }
        val totalCount = filtered.size
        val fardCount = filtered.count { it.prayerType.equals("Fard", ignoreCase = true) }
        val khazaCount = filtered.count { it.prayerType.equals("Khaza", ignoreCase = true) }

        object {
            val counts = counts
            val total = totalCount
            val fard = fardCount
            val khaza = khazaCount
            val mostPrayed = most
            val leastPrayed = least
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Drawer Header
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            ) {
                Text(
                    text = "Prayer Tracker",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "Swipe right or tap outside to close",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.outline
                )
            }
        }

        // Monthly Statistics Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Monthly Stats",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    // Month Selector
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            enabled = currentIndex < availableMonths.size - 1,
                            onClick = { selectedMonth = availableMonths[currentIndex + 1] }
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowLeft,
                                contentDescription = "Previous Month",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = formatMonthStr(selectedMonth),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        IconButton(
                            enabled = currentIndex > 0,
                            onClick = { selectedMonth = availableMonths[currentIndex - 1] }
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowRight,
                                contentDescription = "Next Month",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    // Stats Overview Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = "Total", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                            Text(text = "${monthlyStats.total}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = "Fard", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                            Text(text = "${monthlyStats.fard}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(text = "Khaza", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                            Text(text = "${monthlyStats.khaza}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.tertiary)
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Most and Least Prayed info
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Default.TrendingUp, contentDescription = "Most", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(text = "Most Prayed", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.primary)
                            }
                            Text(
                                text = if (monthlyStats.mostPrayed.isEmpty()) "None" else monthlyStats.mostPrayed.joinToString(", "),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(imageVector = Icons.Default.TrendingDown, contentDescription = "Least", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(text = "Least Prayed", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.outline)
                            }
                            Text(
                                text = if (monthlyStats.leastPrayed.isEmpty() || monthlyStats.total == 0) "None" else monthlyStats.leastPrayed.joinToString(", "),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Prayer Breakdown list
                    Text(
                        text = "Prayer Breakdown",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.outline
                    )

                    standardPrayers.forEach { prayerName ->
                        val totalPrayerCount = monthlyStats.counts[prayerName] ?: 0
                        val prayerFard = completedPrayers.filter { it.dateStr.startsWith(selectedMonth) && it.prayerName.equals(prayerName, ignoreCase = true) && it.prayerType.equals("Fard", ignoreCase = true) }.size
                        val prayerKhaza = completedPrayers.filter { it.dateStr.startsWith(selectedMonth) && it.prayerName.equals(prayerName, ignoreCase = true) && it.prayerType.equals("Khaza", ignoreCase = true) }.size

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = prayerName, fontWeight = FontWeight.Medium, style = MaterialTheme.typography.bodyMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(text = "$prayerFard F", fontSize = 12.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                                Text(text = "$prayerKhaza K", fontSize = 12.sp, color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.SemiBold)
                                Text(text = "($totalPrayerCount total)", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f))
                            }
                        }
                    }
                }
            }
        }

        // Manual Logger Card
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                shape = RoundedCornerShape(24.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Log Prayer Manually",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    var logPrayerName by remember { mutableStateOf("Fajr") }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        standardPrayers.forEach { name ->
                            val isSelected = logPrayerName == name
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant)
                                    .clickable { logPrayerName = name }
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = name,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    var logType by remember { mutableStateOf("Fard") }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { logType = "Fard" }
                        ) {
                            RadioButton(selected = logType == "Fard", onClick = { logType = "Fard" })
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "Fard", style = MaterialTheme.typography.bodyMedium)
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { logType = "Khaza" }
                        ) {
                            RadioButton(selected = logType == "Khaza", onClick = { logType = "Khaza" })
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "Khaza", style = MaterialTheme.typography.bodyMedium)
                        }
                    }

                    val todayStr = remember { SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()) }
                    val yesterdayStr = remember {
                        val cal = Calendar.getInstance()
                        cal.add(Calendar.DAY_OF_YEAR, -1)
                        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.time)
                    }
                    var logDateStr by remember { mutableStateOf(todayStr) }

                    OutlinedTextField(
                        value = logDateStr,
                        onValueChange = { logDateStr = it },
                        label = { Text("Date (yyyy-MM-dd)") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        singleLine = true
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = { logDateStr = todayStr },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.outlineVariant, contentColor = MaterialTheme.colorScheme.onSurface),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Today", fontSize = 12.sp)
                        }
                        Button(
                            onClick = { logDateStr = yesterdayStr },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.outlineVariant, contentColor = MaterialTheme.colorScheme.onSurface),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("Yesterday", fontSize = 12.sp)
                        }
                    }

                    Button(
                        onClick = {
                            if (logDateStr.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) {
                                onLogPrayer(logPrayerName, logType, logDateStr)
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Log Completed Prayer")
                    }
                }
            }
        }

        // Recent Logs Title
        item {
            Text(
                text = "Recent Logs History",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 24.dp),
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        if (completedPrayers.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No prayers logged yet.\nTap on today's timings or log manually above!",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.outline
                    )
                }
            }
        } else {
            items(completedPrayers.take(15)) { prayer ->
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 2.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (prayer.prayerType == "Fard") MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = prayer.prayerName,
                                    fontWeight = FontWeight.Bold,
                                    style = MaterialTheme.typography.bodyLarge
                                )
                            }
                            Text(
                                text = "${prayer.prayerType} • ${prayer.dateStr}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                        IconButton(onClick = { onDeletePrayer(prayer) }) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = "Delete entry",
                                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

fun formatMonthStr(monthYearStr: String): String {
    if (monthYearStr.isEmpty()) return ""
    return try {
        val sdfSource = SimpleDateFormat("yyyy-MM", Locale.getDefault())
        val sdfDest = SimpleDateFormat("MMMM yyyy", Locale.getDefault())
        val date = sdfSource.parse(monthYearStr)
        if (date != null) sdfDest.format(date) else monthYearStr
    } catch (e: Exception) {
        monthYearStr
    }
}
