package com.example.ui

import android.Manifest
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
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ui.components.CalculationMethodOverlay
import com.example.ui.components.LocalMasjidSquareCard
import com.example.ui.components.MasjidPresetManagerOverlay
import com.example.ui.components.SahihHadithBannerCard
import com.example.ui.components.SahihHadithExpandedOverlay
import com.example.ui.components.SunArcHeaderCard
import com.example.ui.theme.AlertCoral
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.ObsidianOutline
import com.example.ui.theme.ObsidianSurface
import com.example.ui.theme.ObsidianSurfaceVariant
import com.example.ui.theme.SolarGold
import com.example.ui.theme.SolarGoldDarkInk
import com.example.ui.theme.SpaceGroteskFontFamily
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun MainPrayerScreen(
    viewModel: PrayerViewModel,
    bottomBarInsetPadding: PaddingValues = PaddingValues(bottom = 112.dp)
) {
    val context = LocalContext.current

    val city by viewModel.city.collectAsStateWithLifecycle()
    val country by viewModel.country.collectAsStateWithLifecycle()
    val methodId by viewModel.methodId.collectAsStateWithLifecycle()
    val leadMinutes by viewModel.leadMinutes.collectAsStateWithLifecycle()
    val notifyEnabled by viewModel.notifyEnabled.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val currentPrayer by viewModel.currentPrayer.collectAsStateWithLifecycle()
    val sunArcState by viewModel.sunArcState.collectAsStateWithLifecycle()
    val dailyHadith by viewModel.dailyHadith.collectAsStateWithLifecycle()
    val masjidPresets by viewModel.masjidPresets.collectAsStateWithLifecycle()
    val selectedMasjidPresetId by viewModel.selectedMasjidPresetId.collectAsStateWithLifecycle()
    val selectedMasjidPreset = remember(masjidPresets, selectedMasjidPresetId) {
        masjidPresets.find { it.id == selectedMasjidPresetId }
    }

    var cityInput by remember { mutableStateOf(city) }
    var countryInput by remember { mutableStateOf(country) }
    var isSettingsExpanded by remember { mutableStateOf(false) }
    var isHadithExpanded by remember { mutableStateOf(false) }
    var isMasjidOverlayVisible by remember { mutableStateOf(false) }
    var isCalcMethodOverlayVisible by remember { mutableStateOf(false) }
    var isCalcMethodOverlayVisible by remember { mutableStateOf(false) }

    LaunchedEffect(city, country) {
        cityInput = city
        countryInput = country
    }

    LaunchedEffect(Unit) {
        viewModel.messageFlow.collect { message ->
            Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
        }
    }

    // Notification permission (Android 13+)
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
            Toast.makeText(
                context,
                "Notification permission is required to receive prayer reminders",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    // Exact alarm permission (Android 12+)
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
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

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

    val gregorianDateStr = remember {
        SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(Date())
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBackground),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = 18.dp,
                end = 18.dp,
                top = 12.dp,
                bottom = bottomBarInsetPadding.calculateBottomPadding()
            ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // --- TOP IDENTITY BAR (City + Gregorian Date Only + Circular Sync Button) ---
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = city.replaceFirstChar {
                                if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            color = InkPrimary,
                            modifier = Modifier.testTag("salat_city_title")
                        )
                        Text(
                            text = gregorianDateStr,
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary,
                            modifier = Modifier.testTag("salat_gregorian_date")
                        )
                    }

                    IconButton(
                        onClick = { viewModel.fetchPrayerTimesFromNetwork() },
                        modifier = Modifier
                            .size(48.dp)
                            .background(ObsidianSurface, CircleShape)
                            .border(1.dp, ObsidianOutline, CircleShape)
                            .testTag("refresh_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = stringResource(R.string.refresh_timings_cd),
                            tint = InkPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            // --- TOP SEMI-CIRCLE SUN VISUAL & CURRENT NAMAAZ CARD ---
            item {
                SunArcHeaderCard(
                    currentPrayer = currentPrayer,
                    sunArcState = sunArcState
                )
            }

            // --- GOLDEN-YELLOW SAHIH HADITH CARD (TAP ANYWHERE TO EXPAND, ARROW TO CYCLE) ---
            item {
                SahihHadithBannerCard(
                    hadith = dailyHadith,
                    onExpand = { isHadithExpanded = true },
                    onCycleNext = { viewModel.cycleToNextHadith() }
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

            // --- FIVE OBLIGATORY PRAYER TIMING SQUARES ---
            when (val state = uiState) {
                is PrayerUiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = SolarGold)
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Loading prayer timings...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = InkSecondary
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
                    state.todayPrayers?.let { today ->
                        val activePrayerName = currentPrayer?.highlightedRowName ?: ""
                        val obligatoryPrayers = listOf(
                            "Fajr" to formatStartTime12Hour(today.cleanFajr),
                            "Dhuhr" to formatStartTime12Hour(today.cleanDhuhr),
                            "Asr" to formatStartTime12Hour(today.cleanAsr),
                            "Maghrib" to formatStartTime12Hour(today.cleanMaghrib),
                            "Isha" to formatStartTime12Hour(today.cleanIsha)
                        )

                        item {
                            Text(
                                text = stringResource(R.string.todays_timings_title),
                                style = MaterialTheme.typography.titleLarge,
                                color = InkPrimary,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                        }

                        // Row 1: Fajr & Dhuhr
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                PrayerSquareCard(
                                    name = obligatoryPrayers[0].first,
                                    startTime = obligatoryPrayers[0].second,
                                    jamaatTime = selectedMasjidPreset?.jamaatForPrayer(obligatoryPrayers[0].first),
                                    masjidName = selectedMasjidPreset?.name,
                                    isCurrentPrayer = activePrayerName == obligatoryPrayers[0].first,
                                    modifier = Modifier.weight(1f)
                                )
                                PrayerSquareCard(
                                    name = obligatoryPrayers[1].first,
                                    startTime = obligatoryPrayers[1].second,
                                    jamaatTime = selectedMasjidPreset?.jamaatForPrayer(obligatoryPrayers[1].first),
                                    masjidName = selectedMasjidPreset?.name,
                                    isCurrentPrayer = activePrayerName == obligatoryPrayers[1].first,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Row 2: Asr & Maghrib
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                PrayerSquareCard(
                                    name = obligatoryPrayers[2].first,
                                    startTime = obligatoryPrayers[2].second,
                                    jamaatTime = selectedMasjidPreset?.jamaatForPrayer(obligatoryPrayers[2].first),
                                    masjidName = selectedMasjidPreset?.name,
                                    isCurrentPrayer = activePrayerName == obligatoryPrayers[2].first,
                                    modifier = Modifier.weight(1f)
                                )
                                PrayerSquareCard(
                                    name = obligatoryPrayers[3].first,
                                    startTime = obligatoryPrayers[3].second,
                                    jamaatTime = selectedMasjidPreset?.jamaatForPrayer(obligatoryPrayers[3].first),
                                    masjidName = selectedMasjidPreset?.name,
                                    isCurrentPrayer = activePrayerName == obligatoryPrayers[3].first,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Row 3: Isha & 6th Square (Local Masjid Preset Selector)
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                PrayerSquareCard(
                                    name = obligatoryPrayers[4].first,
                                    startTime = obligatoryPrayers[4].second,
                                    jamaatTime = selectedMasjidPreset?.jamaatForPrayer(obligatoryPrayers[4].first),
                                    masjidName = selectedMasjidPreset?.name,
                                    isCurrentPrayer = activePrayerName == obligatoryPrayers[4].first,
                                    modifier = Modifier.weight(1f)
                                )
                                LocalMasjidSquareCard(
                                    selectedPreset = selectedMasjidPreset,
                                    onClick = { isMasjidOverlayVisible = true },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // --- EXPANDABLE ALARMS & CUSTOMIZER CARD (BELOW PRAYER SQUARES) ---
            item {
                AlarmsCustomizerCard(
                    isExpanded = isSettingsExpanded,
                    onToggleExpanded = { isSettingsExpanded = !isSettingsExpanded },
                    notifyEnabled = notifyEnabled,
                    onToggleNotify = { viewModel.toggleNotifyEnabled(it) },
                    leadMinutes = leadMinutes,
                    onLeadMinutesChange = { viewModel.updateLeadMinutes(it) },
                    cityInput = cityInput,
                    onCityInputChange = { cityInput = it },
                    countryInput = countryInput,
                    onCountryInputChange = { countryInput = it },
                    onSaveLocation = { viewModel.updateCityAndCountry(cityInput, countryInput) },
                    methodId = methodId,
                    calculationMethods = viewModel.calculationMethods,
                    onOpenCalculationMethod = { isCalcMethodOverlayVisible = true }
                )
            }
        }

        // --- IN-PLACE EXPANDED SAHIH HADITH OVERLAY OVER SALAT CONTENT ---
        SahihHadithExpandedOverlay(
            visible = isHadithExpanded,
            hadith = dailyHadith,
            onDismiss = { isHadithExpanded = false }
        )

        // --- IN-PLACE LOCAL MASJID PRESETS OVERLAY ---
        MasjidPresetManagerOverlay(
            visible = isMasjidOverlayVisible,
            presets = masjidPresets,
            selectedPresetId = selectedMasjidPresetId,
            onSelectPreset = { viewModel.selectMasjidPreset(it) },
            onSavePreset = { viewModel.saveMasjidPreset(it) },
            onDeletePreset = { viewModel.deleteMasjidPreset(it) },
            onDismiss = { isMasjidOverlayVisible = false }
        )

        // --- IN-PLACE CALCULATION METHOD OVERLAY ---
        CalculationMethodOverlay(
            visible = isCalcMethodOverlayVisible,
            selectedMethodId = methodId,
            methods = viewModel.calculationMethods,
            onSelectMethod = { viewModel.updateMethod(it) },
            onDismiss = { isCalcMethodOverlayVisible = false }
        )
    }
}

/**
 * Uniform rounded square card for each obligatory prayer.
 * Name, Start Time, and inline "<Jamaat Time> | At <masjid name>" are centered together as a cohesive group.
 * If "At <masjid name>" overflows horizontally, ONLY that portion scrolls smoothly via marquee.
 */
@Composable
fun PrayerSquareCard(
    name: String,
    startTime: String,
    isCurrentPrayer: Boolean,
    modifier: Modifier = Modifier,
    jamaatTime: String? = null,
    masjidName: String? = null
) {
    val cardBorder = if (isCurrentPrayer) {
        BorderStroke(2.dp, SolarGold)
    } else {
        null
    }

    val containerColor = if (isCurrentPrayer) {
        Color(0xFF25241D)
    } else {
        ObsidianSurface
    }

    val cleanedJamaat = jamaatTime?.trim().orEmpty()
    val cleanedMasjid = masjidName?.trim().orEmpty()

    Card(
        modifier = modifier
            .aspectRatio(1f)
            .testTag("prayer_square_$name"),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = cardBorder,
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        var nameFontSize by remember(name) { mutableStateOf(32.sp) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = nameFontSize,
                        lineHeight = nameFontSize * 1.08f,
                        letterSpacing = (-0.8).sp
                    ),
                    color = if (isCurrentPrayer) SolarGold else InkPrimary,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    softWrap = false,
                    onTextLayout = { result ->
                        if (result.didOverflowWidth && nameFontSize.value > 22f) {
                            nameFontSize = (nameFontSize.value - 2f).sp
                        }
                    },
                    modifier = Modifier.testTag("prayer_name_$name")
                )

                Text(
                    text = startTime,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 20.sp
                    ),
                    color = InkPrimary.copy(alpha = 0.92f),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.testTag("prayer_time_$name")
                )

                if (cleanedJamaat.isNotEmpty()) {
                    val jamaatColor = InkPrimary.copy(alpha = 0.52f)
                    val jamaatStyle = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("prayer_jamaat_$name"),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (cleanedMasjid.isNotEmpty()) "$cleanedJamaat | " else cleanedJamaat,
                            style = jamaatStyle,
                            color = jamaatColor,
                            maxLines = 1,
                            softWrap = false
                        )
                        if (cleanedMasjid.isNotEmpty()) {
                            Text(
                                text = "At $cleanedMasjid",
                                style = jamaatStyle,
                                color = jamaatColor,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier
                                    .weight(1f, fill = false)
                                    .clipToBounds()
                                    .basicMarquee(
                                        iterations = Int.MAX_VALUE,
                                        initialDelayMillis = 1200,
                                        repeatDelayMillis = 1600
                                    )
                                    .testTag("prayer_jamaat_masjid_$name")
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AlarmsCustomizerCard(
    isExpanded: Boolean,
    onToggleExpanded: () -> Unit,
    notifyEnabled: Boolean,
    onToggleNotify: (Boolean) -> Unit,
    leadMinutes: Int,
    onLeadMinutesChange: (Int) -> Unit,
    cityInput: String,
    onCityInputChange: (String) -> Unit,
    countryInput: String,
    onCountryInputChange: (String) -> Unit,
    onSaveLocation: () -> Unit,
    methodId: Int,
    calculationMethods: List<Pair<Int, String>>,
    onOpenCalculationMethod: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("alarms_customizer_card"),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        shape = RoundedCornerShape(26.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggleExpanded)
                    .padding(vertical = 4.dp)
                    .testTag("alarms_customizer_toggle"),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(SolarGold.copy(alpha = 0.14f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = "Alarms and customizer",
                            tint = SolarGold,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Alarms & Customizer",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = InkPrimary
                        )
                        Text(
                            text = "City, lead times & calculation method",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary
                        )
                    }
                }
                Icon(
                    imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                    contentDescription = "Toggle alarms and customizer",
                    tint = SolarGold
                )
            }

            AnimatedVisibility(
                visible = isExpanded,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Global Notification Switch
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Prayer Notifications",
                                fontWeight = FontWeight.SemiBold,
                                style = MaterialTheme.typography.bodyLarge,
                                color = InkPrimary
                            )
                            Text(
                                text = "Silent reminders before prayers",
                                style = MaterialTheme.typography.bodySmall,
                                color = InkSecondary
                            )
                        }
                        Switch(
                            checked = notifyEnabled,
                            onCheckedChange = onToggleNotify,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = SolarGoldDarkInk,
                                checkedTrackColor = SolarGold,
                                uncheckedThumbColor = InkSecondary,
                                uncheckedTrackColor = ObsidianSurfaceVariant
                            ),
                            modifier = Modifier.testTag("notification_switch")
                        )
                    }

                    // Lead-Time Slider + Numeric Input
                    AnimatedVisibility(visible = notifyEnabled) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Notification Lead Time",
                                        fontWeight = FontWeight.SemiBold,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = InkPrimary
                                    )
                                    Text(
                                        text = "Reminders trigger prior to prayer time",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkSecondary
                                    )
                                }

                                var typedMinutes by remember(leadMinutes) { mutableStateOf(leadMinutes.toString()) }

                                OutlinedTextField(
                                    value = typedMinutes,
                                    onValueChange = { newVal ->
                                        val clean = newVal.filter { it.isDigit() }.take(3)
                                        typedMinutes = clean
                                        if (clean.isNotEmpty()) {
                                            clean.toIntOrNull()?.let { num ->
                                                onLeadMinutesChange(num.coerceIn(0, 180))
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .width(110.dp)
                                        .testTag("lead_time_input"),
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = SpaceGroteskFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        color = InkPrimary
                                    ),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    suffix = {
                                        Text(
                                            text = "min",
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = SolarGold
                                        )
                                    },
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = SolarGold,
                                        unfocusedBorderColor = ObsidianOutline,
                                        focusedContainerColor = ObsidianSurfaceVariant,
                                        unfocusedContainerColor = ObsidianSurfaceVariant
                                    )
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Slider(
                                value = leadMinutes.toFloat().coerceIn(0f, 60f),
                                onValueChange = { raw ->
                                    val snapped = ((raw / 10f).roundToInt() * 10).coerceIn(0, 60)
                                    onLeadMinutesChange(snapped)
                                },
                                valueRange = 0f..60f,
                                steps = 5,
                                colors = SliderDefaults.colors(
                                    thumbColor = SolarGold,
                                    activeTrackColor = SolarGold,
                                    inactiveTrackColor = ObsidianSurfaceVariant,
                                    activeTickColor = SolarGoldDarkInk,
                                    inactiveTickColor = InkSecondary.copy(alpha = 0.5f)
                                ),
                                modifier = Modifier.testTag("lead_time_slider")
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                listOf(0, 10, 20, 30, 40, 50, 60).forEach { stepMin ->
                                    Text(
                                        text = "${stepMin}m",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = SpaceGroteskFontFamily,
                                            fontSize = 10.sp
                                        ),
                                        color = if (leadMinutes == stepMin) SolarGold else InkSecondary.copy(alpha = 0.7f)
                                    )
                                }
                            }
                            Text(
                                text = "Reminders will appear $leadMinutes minutes before the prayer starts.",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSecondary,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    }

                    // City & Country Inputs
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Location Settings",
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkPrimary
                        )
                        OutlinedTextField(
                            value = cityInput,
                            onValueChange = onCityInputChange,
                            label = { Text("City") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SolarGold,
                                unfocusedBorderColor = ObsidianOutline,
                                focusedLabelColor = SolarGold,
                                unfocusedLabelColor = InkSecondary,
                                focusedTextColor = InkPrimary,
                                unfocusedTextColor = InkPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("city_input")
                        )
                        OutlinedTextField(
                            value = countryInput,
                            onValueChange = onCountryInputChange,
                            label = { Text("Country") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = SolarGold,
                                unfocusedBorderColor = ObsidianOutline,
                                focusedLabelColor = SolarGold,
                                unfocusedLabelColor = InkSecondary,
                                focusedTextColor = InkPrimary,
                                unfocusedTextColor = InkPrimary
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("country_input")
                        )
                        Button(
                            onClick = onSaveLocation,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("save_location_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SolarGold,
                                contentColor = SolarGoldDarkInk
                            )
                        ) {
                            Text("Save & Fetch Prayer Times", fontWeight = FontWeight.Bold)
                        }
                    }

                    // Cohesive Calculation Method Trigger (opens dark-and-gold overlay)
                    val activeMethodName = calculationMethods.find { it.first == methodId }?.second ?: "Default Method"

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Calculation Method",
                            fontWeight = FontWeight.SemiBold,
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkPrimary
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(18.dp))
                                .background(ObsidianSurfaceVariant)
                                .border(1.dp, ObsidianOutline, RoundedCornerShape(18.dp))
                                .clickable(onClick = onOpenCalculationMethod)
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("calculation_method_button"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeMethodName,
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = InkPrimary
                                )
                                if (methodId == 99) {
                                    Text(
                                        text = "islamicfinder.org/world/india/ (Mumbai timings)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SolarGold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(SolarGold.copy(alpha = 0.14f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = "Choose calculation method",
                                    tint = SolarGold,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionAlertCard(
    hasNotification: Boolean,
    hasExactAlarm: Boolean,
    onRequestNotification: () -> Unit,
    onRequestExactAlarm: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        border = BorderStroke(1.dp, AlertCoral.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.NotificationsOff,
                    contentDescription = "Permission alert",
                    tint = AlertCoral
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Action Needed for Timely Reminders",
                    style = MaterialTheme.typography.titleSmall,
                    color = AlertCoral,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "Grant notification and exact alarm permissions so prayer reminders trigger reliably.",
                style = MaterialTheme.typography.bodySmall,
                color = InkSecondary
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (!hasNotification) {
                    Button(
                        onClick = onRequestNotification,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SolarGold,
                            contentColor = SolarGoldDarkInk
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("grant_notification_button")
                    ) {
                        Text("Allow Notifications", fontWeight = FontWeight.Bold)
                    }
                }
                if (!hasExactAlarm) {
                    Button(
                        onClick = onRequestExactAlarm,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ObsidianSurfaceVariant,
                            contentColor = InkPrimary
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.testTag("grant_exact_alarm_button")
                    ) {
                        Text("Enable Exact Alarms", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

@Composable
private fun ErrorCard(
    message: String,
    onRetry: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = ObsidianSurface),
        border = BorderStroke(1.dp, AlertCoral.copy(alpha = 0.55f)),
        shape = RoundedCornerShape(22.dp)
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = "Error",
                tint = AlertCoral,
                modifier = Modifier.size(30.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = InkPrimary,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SolarGold,
                    contentColor = SolarGoldDarkInk
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("retry_button")
            ) {
                Text("Retry", fontWeight = FontWeight.Bold)
            }
        }
    }
}

fun formatStartTime12Hour(time24h: String): String {
    val parts = time24h.trim().split(":")
    if (parts.size != 2) return time24h
    val hour24 = parts[0].toIntOrNull() ?: return time24h
    val minute = parts[1].toIntOrNull() ?: return time24h
    val amPm = if (hour24 >= 12) "PM" else "AM"
    val hour12 = when {
        hour24 == 0 -> 12
        hour24 > 12 -> hour24 - 12
        else -> hour24
    }
    return String.format(Locale.getDefault(), "%d:%02d %s", hour12, minute, amPm)
}
