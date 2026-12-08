package com.example.ui

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.alarm.PrayerAlarmScheduler
import com.example.data.AppDatabase
import com.example.data.MasjidPreset
import com.example.data.MasjidPresetRepository
import com.example.data.PrayerTimeEntity
import com.example.data.PrayerTimesApi
import com.example.data.PrayerTimesRepository
import com.example.data.SahihHadith
import com.example.data.SahihHadithManager
import com.example.qibla.CityCoordinateFallback
import com.example.qibla.QiblaCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

sealed class PrayerUiState {
    object Loading : PrayerUiState()
    data class Success(
        val yesterdayPrayers: PrayerTimeEntity?,
        val todayPrayers: PrayerTimeEntity?,
        val tomorrowPrayers: PrayerTimeEntity?,
        val monthPrayers: List<PrayerTimeEntity>
    ) : PrayerUiState()
    data class Error(val message: String) : PrayerUiState()
}

enum class DayPhase {
    FAJR,
    DUHA,
    DHUHR,
    ASR,
    MAGHRIB,
    ISHA
}

data class PrayerArcMarker(
    val name: String,
    val position: Float,
    val isPassed: Boolean,
    val isCurrent: Boolean
)

data class SunArcState(
    val phase: DayPhase,
    val sunProgress: Float,
    val markers: List<PrayerArcMarker>
)

data class CurrentPrayerInfo(
    val name: String,
    val isBetweenPrayers: Boolean,
    val startTimeStr: String,
    val endTimeStr: String,
    val formattedRemaining: String,
    val remainingPrefix: String,
    val highlightedRowName: String,
    val phase: DayPhase
)

data class QiblaLocationState(
    val latitude: Double,
    val longitude: Double,
    val isUsingGps: Boolean,
    val locationLabel: String,
    val qiblaBearing: Double,
    val distanceKm: Double
)

class PrayerViewModel(application: Application) : AndroidViewModel(application) {
    private val TAG = "PrayerViewModel"
    private val context = application.applicationContext

    companion object {
        private const val KEY_TASBIH_COUNT = "tasbih_count"
        private const val KEY_CITY_LAT = "city_latitude"
        private const val KEY_CITY_LON = "city_longitude"
    }

    // SharedPreferences for settings, persistent Tasbih counter, Hadith rotation, presets & city coordinates
    private val prefs = context.getSharedPreferences("namaz_settings", Context.MODE_PRIVATE)
    private val hadithManager = SahihHadithManager(prefs)
    private val masjidPresetRepository = MasjidPresetRepository(prefs)

    // Alarm Scheduler
    private val alarmScheduler = PrayerAlarmScheduler(context)

    // Repository Setup (Offline-First)
    private val repository: PrayerTimesRepository

    // State Variables (M3 Form Controls)
    private val _city = MutableStateFlow(prefs.getString("city", "Mumbai") ?: "Mumbai")
    val city: StateFlow<String> = _city.asStateFlow()

    private val _country = MutableStateFlow(prefs.getString("country", "India") ?: "India")
    val country: StateFlow<String> = _country.asStateFlow()

    private val _methodId = MutableStateFlow(prefs.getInt("methodId", 1)) // 1 = Karachi
    val methodId: StateFlow<Int> = _methodId.asStateFlow()

    private val _leadMinutes = MutableStateFlow(prefs.getInt("lead_minutes", 20))
    val leadMinutes: StateFlow<Int> = _leadMinutes.asStateFlow()

    private val _notifyEnabled = MutableStateFlow(prefs.getBoolean("notify_enabled", true))
    val notifyEnabled: StateFlow<Boolean> = _notifyEnabled.asStateFlow()

    // Persistent Tasbih Counter
    private val _tasbihCount = MutableStateFlow(prefs.getInt(KEY_TASBIH_COUNT, 0).coerceAtLeast(0))
    val tasbihCount: StateFlow<Int> = _tasbihCount.asStateFlow()

    // Local Masjid Timings Presets
    private val _masjidPresets = MutableStateFlow(masjidPresetRepository.loadPresets())
    val masjidPresets: StateFlow<List<MasjidPreset>> = _masjidPresets.asStateFlow()

    private val _selectedMasjidPresetId = MutableStateFlow(
        masjidPresetRepository.loadSelectedPresetId()?.takeIf { id ->
            _masjidPresets.value.any { it.id == id }
        }
    )
    val selectedMasjidPresetId: StateFlow<String?> = _selectedMasjidPresetId.asStateFlow()

    // Non-Repeating Daily Sahih Hadith
    private var lastHadithDateKey: String = getCurrentDateStr(0)
    private val _dailyHadith = MutableStateFlow(hadithManager.getDailyHadith(lastHadithDateKey))
    val dailyHadith: StateFlow<SahihHadith> = _dailyHadith.asStateFlow()

    // UI State
    private val _uiState = MutableStateFlow<PrayerUiState>(PrayerUiState.Loading)
    val uiState: StateFlow<PrayerUiState> = _uiState.asStateFlow()

    // Real-Time Current Prayer Window & Sun-Arc Visual State
    private val _currentPrayer = MutableStateFlow<CurrentPrayerInfo?>(null)
    val currentPrayer: StateFlow<CurrentPrayerInfo?> = _currentPrayer.asStateFlow()

    private val _sunArcState = MutableStateFlow(
        SunArcState(
            phase = DayPhase.DHUHR,
            sunProgress = 0.5f,
            markers = listOf(
                PrayerArcMarker("Fajr", 0.08f, isPassed = false, isCurrent = false),
                PrayerArcMarker("Dhuhr", 0.48f, isPassed = false, isCurrent = true),
                PrayerArcMarker("Asr", 0.67f, isPassed = false, isCurrent = false),
                PrayerArcMarker("Maghrib", 0.84f, isPassed = false, isCurrent = false),
                PrayerArcMarker("Isha", 0.94f, isPassed = false, isCurrent = false)
            )
        )
    )
    val sunArcState: StateFlow<SunArcState> = _sunArcState.asStateFlow()

    // Qibla Location State (Live GPS with Selected City Fallback)
    private var liveGpsCoords: Pair<Double, Double>? = null
    private var cityFallbackCoords: Pair<Double, Double> = loadSavedCityCoords()

    private val _qiblaLocation = MutableStateFlow(buildQiblaLocationState())
    val qiblaLocation: StateFlow<QiblaLocationState> = _qiblaLocation.asStateFlow()

    // Toast/Message channels
    private val _messageFlow = MutableSharedFlow<String>()
    val messageFlow: SharedFlow<String> = _messageFlow.asSharedFlow()

    private var countdownJob: Job? = null
    private var dbCollectionJob: Job? = null

    // Calculation Methods available for user selection
    val calculationMethods = listOf(
        Pair(1, "University of Islamic Sciences, Karachi"),
        Pair(2, "Islamic Society of North America (ISNA)"),
        Pair(3, "Muslim World League"),
        Pair(4, "Umm Al-Qura University, Makkah"),
        Pair(5, "Egyptian General Authority of Survey"),
        Pair(11, "Majlis Ugama Islam Singapura"),
        Pair(13, "Diyanet İşleri Başkanlığı, Turkey"),
        Pair(99, "Islamic Finder India")
    )

    init {
        val logging = HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BODY }
        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor(logging)
            .build()

        val retrofit = Retrofit.Builder()
            .baseUrl(PrayerTimesApi.BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create())
            .build()

        val api = retrofit.create(PrayerTimesApi::class.java)
        val db = AppDatabase.getDatabase(context)
        val dao = db.prayerTimeDao()

        repository = PrayerTimesRepository(dao, api)

        observeAndFetchData()
        startClockTicker()
    }

    // --- TASBIH COUNTER ACTIONS ---

    fun incrementTasbih() {
        val updated = _tasbihCount.value + 1
        _tasbihCount.value = updated
        prefs.edit().putInt(KEY_TASBIH_COUNT, updated).apply()
    }

    fun decrementTasbih() {
        val updated = (_tasbihCount.value - 1).coerceAtLeast(0)
        _tasbihCount.value = updated
        prefs.edit().putInt(KEY_TASBIH_COUNT, updated).apply()
    }

    fun resetTasbih() {
        _tasbihCount.value = 0
        prefs.edit().putInt(KEY_TASBIH_COUNT, 0).apply()
    }

    // --- HADITH CYCLING ---

    fun cycleToNextHadith() {
        val todayKey = getCurrentDateStr(0)
        lastHadithDateKey = todayKey
        _dailyHadith.value = hadithManager.cycleToNextHadith(todayKey)
    }

    // --- LOCAL MASJID PRESET ACTIONS ---

    fun selectMasjidPreset(presetId: String?) {
        val validId = presetId?.takeIf { id -> _masjidPresets.value.any { it.id == id } }
        _selectedMasjidPresetId.value = validId
        masjidPresetRepository.saveSelectedPresetId(validId)
    }

    fun saveMasjidPreset(preset: MasjidPreset, selectAfterSave: Boolean = true) {
        val cleaned = preset.copy(
            name = preset.name.trim(),
            fajrJamaat = preset.fajrJamaat.trim(),
            dhuhrJamaat = preset.dhuhrJamaat.trim(),
            asrJamaat = preset.asrJamaat.trim(),
            maghribJamaat = preset.maghribJamaat.trim(),
            ishaJamaat = preset.ishaJamaat.trim()
        )
        if (cleaned.name.isBlank()) return

        val current = _masjidPresets.value.toMutableList()
        val existingIdx = current.indexOfFirst { it.id == cleaned.id }
        if (existingIdx >= 0) {
            current[existingIdx] = cleaned
        } else {
            current.add(cleaned)
        }
        _masjidPresets.value = current
        masjidPresetRepository.savePresets(current)

        if (selectAfterSave) {
            selectMasjidPreset(cleaned.id)
        }
    }

    fun deleteMasjidPreset(presetId: String) {
        val updated = _masjidPresets.value.filterNot { it.id == presetId }
        _masjidPresets.value = updated
        masjidPresetRepository.savePresets(updated)
        if (_selectedMasjidPresetId.value == presetId) {
            selectMasjidPreset(updated.firstOrNull()?.id)
        }
    }

    // --- QIBLA LOCATION UPDATES ---

    fun updateGpsLocation(latitude: Double, longitude: Double) {
        liveGpsCoords = latitude to longitude
        _qiblaLocation.value = buildQiblaLocationState()
    }

    fun clearGpsLocation() {
        liveGpsCoords = null
        _qiblaLocation.value = buildQiblaLocationState()
    }

    private fun saveCityCoords(latitude: Double, longitude: Double) {
        cityFallbackCoords = latitude to longitude
        prefs.edit()
            .putString(KEY_CITY_LAT, latitude.toString())
            .putString(KEY_CITY_LON, longitude.toString())
            .apply()
        _qiblaLocation.value = buildQiblaLocationState()
    }

    private fun loadSavedCityCoords(): Pair<Double, Double> {
        val savedLat = prefs.getString(KEY_CITY_LAT, null)?.toDoubleOrNull()
        val savedLon = prefs.getString(KEY_CITY_LON, null)?.toDoubleOrNull()
        return if (savedLat != null && savedLon != null) {
            savedLat to savedLon
        } else {
            CityCoordinateFallback.resolve(_city.value)
        }
    }

    private fun buildQiblaLocationState(): QiblaLocationState {
        val gps = liveGpsCoords
        val (lat, lon) = gps ?: cityFallbackCoords
        val usingGps = gps != null
        val formattedCity = _city.value.replaceFirstChar {
            if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString()
        }
        val label = if (usingGps) {
            "Live GPS"
        } else {
            "$formattedCity, ${_country.value}"
        }
        return QiblaLocationState(
            latitude = lat,
            longitude = lon,
            isUsingGps = usingGps,
            locationLabel = label,
            qiblaBearing = QiblaCalculator.calculateQiblaBearing(lat, lon),
            distanceKm = QiblaCalculator.calculateDistanceKm(lat, lon)
        )
    }

    // --- DATA OBSERVATION & NETWORK FETCH ---

    private fun observeAndFetchData() {
        dbCollectionJob?.cancel()
        dbCollectionJob = viewModelScope.launch(Dispatchers.IO) {
            combine(_city, _country, _methodId) { city, country, method ->
                Triple(city, country, method)
            }.collectLatest { (currentCity, currentCountry, currentMethod) ->
                Log.d(TAG, "Observing database for: $currentCity, $currentCountry, Method: $currentMethod")

                repository.getPrayerTimesFlow(currentCity, currentCountry, currentMethod)
                    .collect { list ->
                        val yesterdayStr = getCurrentDateStr(-1)
                        val todayStr = getCurrentDateStr(0)
                        val tomorrowStr = getCurrentDateStr(1)

                        val yesterdayEntity = list.find { it.dateStr == yesterdayStr }
                        val todayEntity = list.find { it.dateStr == todayStr }
                        val tomorrowEntity = list.find { it.dateStr == tomorrowStr }

                        if (list.isEmpty() || todayEntity == null) {
                            Log.d(TAG, "Cache empty or missing today's date ($todayStr). Fetching from network.")
                            fetchPrayerTimesFromNetwork()
                        } else {
                            _uiState.value = PrayerUiState.Success(
                                yesterdayPrayers = yesterdayEntity,
                                todayPrayers = todayEntity,
                                tomorrowPrayers = tomorrowEntity,
                                monthPrayers = list
                            )
                            calculateCurrentPrayerWindow()

                            if (_notifyEnabled.value) {
                                alarmScheduler.scheduleAlarms(todayEntity, tomorrowEntity, _leadMinutes.value)
                            }
                        }
                    }
            }
        }
    }

    /**
     * Forces network refresh for current month.
     */
    fun fetchPrayerTimesFromNetwork() {
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.value = PrayerUiState.Loading

            val calendar = Calendar.getInstance()
            val year = calendar.get(Calendar.YEAR)
            val month = calendar.get(Calendar.MONTH) + 1 // 1-indexed

            val result = repository.refreshPrayerTimes(
                year = year,
                month = month,
                city = _city.value,
                country = _country.value,
                methodId = _methodId.value
            )

            result.fold(
                onSuccess = { resolvedCoords ->
                    Log.d(TAG, "Successfully updated database cache.")
                    resolvedCoords?.let { (lat, lon) ->
                        saveCityCoords(lat, lon)
                    }
                    _messageFlow.emit("Prayer times updated successfully!")
                },
                onFailure = { error ->
                    Log.e(TAG, "Network request failed", error)
                    _uiState.value = PrayerUiState.Error(
                        error.message ?: "Failed to retrieve timings. Check your internet connection."
                    )
                    _messageFlow.emit("Failed to fetch timings: ${error.localizedMessage}")
                }
            )
        }
    }

    // --- PREFERENCE UPDATE ACTIONS ---

    fun updateCityAndCountry(newCity: String, newCountry: String) {
        if (newCity.isBlank()) return
        val formattedCity = newCity.trim()
        val formattedCountry = if (newCountry.isBlank()) "India" else newCountry.trim()

        prefs.edit()
            .putString("city", formattedCity)
            .putString("country", formattedCountry)
            .apply()

        val fallback = CityCoordinateFallback.resolve(formattedCity)
        saveCityCoords(fallback.first, fallback.second)

        viewModelScope.launch {
            _city.value = formattedCity
            _country.value = formattedCountry
        }
    }

    fun updateMethod(newMethodId: Int) {
        prefs.edit().putInt("methodId", newMethodId).apply()
        _methodId.value = newMethodId
    }

    fun updateLeadMinutes(newMinutes: Int) {
        prefs.edit().putInt("lead_minutes", newMinutes).apply()
        _leadMinutes.value = newMinutes
        triggerAlarmsReschedule()
    }

    fun toggleNotifyEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("notify_enabled", enabled).apply()
        _notifyEnabled.value = enabled
        if (enabled) {
            triggerAlarmsReschedule()
        } else {
            alarmScheduler.cancelAllAlarms()
            viewModelScope.launch {
                _messageFlow.emit("Prayer notifications turned off.")
            }
        }
    }

    private fun triggerAlarmsReschedule() {
        val state = _uiState.value
        if (state is PrayerUiState.Success && _notifyEnabled.value) {
            alarmScheduler.scheduleAlarms(
                state.todayPrayers,
                state.tomorrowPrayers,
                _leadMinutes.value
            )
        }
    }

    // --- CURRENT PRAYER WINDOW & SOLAR ARC TICKER ---

    private fun startClockTicker() {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch(Dispatchers.Default) {
            while (true) {
                val todayKey = getCurrentDateStr(0)
                if (todayKey != lastHadithDateKey) {
                    lastHadithDateKey = todayKey
                    _dailyHadith.value = hadithManager.getDailyHadith(todayKey)
                }
                calculateCurrentPrayerWindow()
                delay(1000)
            }
        }
    }

    private fun calculateCurrentPrayerWindow() {
        val state = _uiState.value
        if (state !is PrayerUiState.Success) {
            _currentPrayer.value = null
            return
        }

        val today = state.todayPrayers ?: run {
            _currentPrayer.value = null
            return
        }
        val yesterday = state.yesterdayPrayers
        val tomorrow = state.tomorrowPrayers

        val fajrCal = buildPrayerCalendar(today, today.cleanFajr) ?: return
        val sunriseCal = buildPrayerCalendar(today, today.cleanSunrise) ?: return
        val dhuhrCal = buildPrayerCalendar(today, today.cleanDhuhr) ?: return
        val asrCal = buildPrayerCalendar(today, today.cleanAsr) ?: return
        val maghribCal = buildPrayerCalendar(today, today.cleanMaghrib) ?: return
        val ishaCal = buildPrayerCalendar(today, today.cleanIsha) ?: return

        val now = Calendar.getInstance()
        val timeFormatter = SimpleDateFormat("hh:mm a", Locale.getDefault())

        val info = when {
            now.before(fajrCal) -> {
                val startCal = yesterday?.let { buildPrayerCalendar(it, it.cleanIsha) }
                    ?: (ishaCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
                val remaining = (fajrCal.timeInMillis - now.timeInMillis).coerceAtLeast(0L)
                CurrentPrayerInfo(
                    name = "Isha",
                    isBetweenPrayers = false,
                    startTimeStr = timeFormatter.format(startCal.time),
                    endTimeStr = timeFormatter.format(fajrCal.time),
                    formattedRemaining = formatMillisToTime(remaining),
                    remainingPrefix = "Ends in",
                    highlightedRowName = "Isha",
                    phase = DayPhase.ISHA
                )
            }
            now.before(sunriseCal) -> {
                val remaining = (sunriseCal.timeInMillis - now.timeInMillis).coerceAtLeast(0L)
                CurrentPrayerInfo(
                    name = "Fajr",
                    isBetweenPrayers = false,
                    startTimeStr = timeFormatter.format(fajrCal.time),
                    endTimeStr = timeFormatter.format(sunriseCal.time),
                    formattedRemaining = formatMillisToTime(remaining),
                    remainingPrefix = "Ends in",
                    highlightedRowName = "Fajr",
                    phase = DayPhase.FAJR
                )
            }
            now.before(dhuhrCal) -> {
                val remaining = (dhuhrCal.timeInMillis - now.timeInMillis).coerceAtLeast(0L)
                CurrentPrayerInfo(
                    name = "Duha",
                    isBetweenPrayers = true,
                    startTimeStr = timeFormatter.format(sunriseCal.time),
                    endTimeStr = timeFormatter.format(dhuhrCal.time),
                    formattedRemaining = formatMillisToTime(remaining),
                    remainingPrefix = "Ends in",
                    highlightedRowName = "",
                    phase = DayPhase.DUHA
                )
            }
            now.before(asrCal) -> {
                val remaining = (asrCal.timeInMillis - now.timeInMillis).coerceAtLeast(0L)
                CurrentPrayerInfo(
                    name = "Dhuhr",
                    isBetweenPrayers = false,
                    startTimeStr = timeFormatter.format(dhuhrCal.time),
                    endTimeStr = timeFormatter.format(asrCal.time),
                    formattedRemaining = formatMillisToTime(remaining),
                    remainingPrefix = "Ends in",
                    highlightedRowName = "Dhuhr",
                    phase = DayPhase.DHUHR
                )
            }
            now.before(maghribCal) -> {
                val remaining = (maghribCal.timeInMillis - now.timeInMillis).coerceAtLeast(0L)
                CurrentPrayerInfo(
                    name = "Asr",
                    isBetweenPrayers = false,
                    startTimeStr = timeFormatter.format(asrCal.time),
                    endTimeStr = timeFormatter.format(maghribCal.time),
                    formattedRemaining = formatMillisToTime(remaining),
                    remainingPrefix = "Ends in",
                    highlightedRowName = "Asr",
                    phase = DayPhase.ASR
                )
            }
            now.before(ishaCal) -> {
                val remaining = (ishaCal.timeInMillis - now.timeInMillis).coerceAtLeast(0L)
                CurrentPrayerInfo(
                    name = "Maghrib",
                    isBetweenPrayers = false,
                    startTimeStr = timeFormatter.format(maghribCal.time),
                    endTimeStr = timeFormatter.format(ishaCal.time),
                    formattedRemaining = formatMillisToTime(remaining),
                    remainingPrefix = "Ends in",
                    highlightedRowName = "Maghrib",
                    phase = DayPhase.MAGHRIB
                )
            }
            else -> {
                val endCal = tomorrow?.let { buildPrayerCalendar(it, it.cleanFajr) }
                    ?: (fajrCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 1) }
                val remaining = (endCal.timeInMillis - now.timeInMillis).coerceAtLeast(0L)
                CurrentPrayerInfo(
                    name = "Isha",
                    isBetweenPrayers = false,
                    startTimeStr = timeFormatter.format(ishaCal.time),
                    endTimeStr = timeFormatter.format(endCal.time),
                    formattedRemaining = formatMillisToTime(remaining),
                    remainingPrefix = "Ends in",
                    highlightedRowName = "Isha",
                    phase = DayPhase.ISHA
                )
            }
        }

        _currentPrayer.value = info
        _sunArcState.value = computeSunArcState(
            nowMillis = now.timeInMillis,
            fajrMillis = fajrCal.timeInMillis,
            dhuhrMillis = dhuhrCal.timeInMillis,
            asrMillis = asrCal.timeInMillis,
            maghribMillis = maghribCal.timeInMillis,
            ishaMillis = ishaCal.timeInMillis,
            activeInfo = info
        )
    }

    private fun computeSunArcState(
        nowMillis: Long,
        fajrMillis: Long,
        dhuhrMillis: Long,
        asrMillis: Long,
        maghribMillis: Long,
        ishaMillis: Long,
        activeInfo: CurrentPrayerInfo
    ): SunArcState {
        // Span the semi-circle smoothly from slightly before Fajr to slightly after Isha
        // so Fajr sits near the left dawn horizon, Dhuhr near the top apex, Maghrib near sunset, and Isha near right twilight.
        val bufferMs = 45L * 60L * 1000L // 45 minutes visual horizon margin
        val arcStartMs = fajrMillis - bufferMs
        val arcEndMs = ishaMillis + bufferMs
        val spanMs = (arcEndMs - arcStartMs).coerceAtLeast(1L).toDouble()

        fun mapToArc(millis: Long): Float {
            return ((millis - arcStartMs) / spanMs).toFloat().coerceIn(0.04f, 0.96f)
        }

        val sunProgress = when {
            nowMillis < arcStartMs -> 0.04f
            nowMillis > arcEndMs -> 0.96f
            else -> mapToArc(nowMillis)
        }

        val markers = listOf(
            PrayerArcMarker(
                name = "Fajr",
                position = mapToArc(fajrMillis),
                isPassed = nowMillis >= fajrMillis,
                isCurrent = activeInfo.highlightedRowName == "Fajr"
            ),
            PrayerArcMarker(
                name = "Dhuhr",
                position = mapToArc(dhuhrMillis),
                isPassed = nowMillis >= dhuhrMillis,
                isCurrent = activeInfo.highlightedRowName == "Dhuhr"
            ),
            PrayerArcMarker(
                name = "Asr",
                position = mapToArc(asrMillis),
                isPassed = nowMillis >= asrMillis,
                isCurrent = activeInfo.highlightedRowName == "Asr"
            ),
            PrayerArcMarker(
                name = "Maghrib",
                position = mapToArc(maghribMillis),
                isPassed = nowMillis >= maghribMillis,
                isCurrent = activeInfo.highlightedRowName == "Maghrib"
            ),
            PrayerArcMarker(
                name = "Isha",
                position = mapToArc(ishaMillis),
                isPassed = nowMillis >= ishaMillis,
                isCurrent = activeInfo.highlightedRowName == "Isha"
            )
        )

        return SunArcState(
            phase = activeInfo.phase,
            sunProgress = sunProgress,
            markers = markers
        )
    }

    private fun buildPrayerCalendar(entity: PrayerTimeEntity, timeString: String): Calendar? {
        val dateParts = entity.dateStr.split("-")
        if (dateParts.size != 3) return null
        val day = dateParts[0].toIntOrNull() ?: return null
        val month = dateParts[1].toIntOrNull() ?: return null
        val year = dateParts[2].toIntOrNull() ?: return null

        val timeParts = timeString.split(":")
        if (timeParts.size != 2) return null
        val hour = timeParts[0].toIntOrNull() ?: return null
        val minute = timeParts[1].toIntOrNull() ?: return null

        return Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    private fun formatMillisToTime(millis: Long): String {
        val totalSeconds = millis / 1000
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return String.format(Locale.getDefault(), "%02dh %02dm %02ds", hours, minutes, seconds)
    }

    private fun getCurrentDateStr(dayOffset: Int): String {
        val calendar = Calendar.getInstance()
        if (dayOffset != 0) {
            calendar.add(Calendar.DAY_OF_YEAR, dayOffset)
        }
        val sdf = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault())
        return sdf.format(calendar.time)
    }

    override fun onCleared() {
        super.onCleared()
        countdownJob?.cancel()
        dbCollectionJob?.cancel()
    }
}
