package com.example.ui

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.alarm.DownloadState
import com.example.alarm.PrayerAlarmScheduler
import com.example.alarm.SoundManager
import com.example.data.AppDatabase
import com.example.data.PrayerTimeDao
import com.example.data.PrayerTimeEntity
import com.example.data.PrayerTimesApi
import com.example.data.PrayerTimesRepository
import com.example.data.CompletedPrayerEntity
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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

sealed class PrayerUiState {
    object Loading : PrayerUiState()
    data class Success(
        val todayPrayers: PrayerTimeEntity?,
        val tomorrowPrayers: PrayerTimeEntity?,
        val monthPrayers: List<PrayerTimeEntity>
    ) : PrayerUiState()
    data class Error(val message: String) : PrayerUiState()
}

data class NextPrayerInfo(
    val name: String,
    val timeStr: String,
    val timeRemainingMillis: Long,
    val formattedRemaining: String
)

class PrayerViewModel(application: Application) : AndroidViewModel(application) {
    private val TAG = "PrayerViewModel"
    private val context = application.applicationContext

    // SharedPreferences for settings
    private val prefs = context.getSharedPreferences("namaz_settings", Context.MODE_PRIVATE)

    // Sound Manager
    val soundManager = SoundManager(context)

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

    private val _selectedSoundId = MutableStateFlow(prefs.getString("selected_sound_id", "system_default") ?: "system_default")
    val selectedSoundId: StateFlow<String> = _selectedSoundId.asStateFlow()

    // UI State
    private val _uiState = MutableStateFlow<PrayerUiState>(PrayerUiState.Loading)
    val uiState: StateFlow<PrayerUiState> = _uiState.asStateFlow()

    // Real-Time Countdown State
    private val _nextPrayer = MutableStateFlow<NextPrayerInfo?>(null)
    val nextPrayer: StateFlow<NextPrayerInfo?> = _nextPrayer.asStateFlow()

    // Sound Previews State
    private val _activePreviewId = MutableStateFlow<String?>(null)
    val activePreviewId: StateFlow<String?> = _activePreviewId.asStateFlow()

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
        Pair(13, "Diyanet İşleri Başkanlığı, Turkey")
    )

    val allCompletedPrayers: StateFlow<List<CompletedPrayerEntity>> by lazy {
        repository.allCompletedPrayers
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000),
                initialValue = emptyList()
            )
    }

    fun logCompletedPrayer(prayerName: String, type: String, dateStr: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val entity = CompletedPrayerEntity(
                prayerName = prayerName,
                prayerType = type,
                dateStr = dateStr,
                timestamp = System.currentTimeMillis()
            )
            repository.insertCompletedPrayer(entity)
            _messageFlow.emit("Logged $prayerName as $type")
            playCelebrationHorn()
        }
    }

    private fun playCelebrationHorn() {
        viewModelScope.launch(Dispatchers.Default) {
            try {
                val sampleRate = 44100
                val duration1 = (sampleRate * 0.12).toInt() // 120ms
                val durationGap = (sampleRate * 0.04).toInt() // 40ms silence
                val duration2 = (sampleRate * 0.50).toInt() // 500ms
                val totalSamples = duration1 + durationGap + duration2
                val sample = DoubleArray(totalSamples)
                val generatedSnd = ByteArray(2 * totalSamples)

                // Note 1: F4 (349.23 Hz), A4 (440.00 Hz), C5 (523.25 Hz)
                val f1_1 = 349.23
                val f1_2 = 440.00
                val f1_3 = 523.25

                // Note 2: Bb4 (466.16 Hz), D5 (587.33 Hz), F5 (698.46 Hz)
                val f2_1 = 466.16
                val f2_2 = 587.33
                val f2_3 = 698.46

                for (i in 0 until totalSamples) {
                    if (i < duration1) {
                        val t = i.toDouble() / sampleRate
                        // Note 1 chord mix (sine + harmonics for brassy tone)
                        val w1 = Math.sin(2 * Math.PI * f1_1 * t) + 
                                 0.6 * Math.sin(2 * Math.PI * f1_1 * 2 * t) + 
                                 0.3 * Math.sin(2 * Math.PI * f1_1 * 3 * t)
                        val w2 = Math.sin(2 * Math.PI * f1_2 * t) + 
                                 0.6 * Math.sin(2 * Math.PI * f1_2 * 2 * t)
                        val w3 = Math.sin(2 * Math.PI * f1_3 * t) + 
                                 0.6 * Math.sin(2 * Math.PI * f1_3 * 2 * t)
                        val mix = (w1 + w2 + w3) / 3.0
                        
                        // Envelope: sharp attack and decay
                        val env = if (t < 0.02) t / 0.02 else (1.0 - (t / 0.12)).coerceAtLeast(0.0)
                        sample[i] = mix * env * 0.6
                    } else if (i < duration1 + durationGap) {
                        sample[i] = 0.0 // silence
                    } else {
                        val j = i - (duration1 + durationGap)
                        val t = j.toDouble() / sampleRate
                        // Note 2 chord mix
                        val w1 = Math.sin(2 * Math.PI * f2_1 * t) + 
                                 0.7 * Math.sin(2 * Math.PI * f2_1 * 2 * t) + 
                                 0.3 * Math.sin(2 * Math.PI * f2_1 * 3 * t)
                        val w2 = Math.sin(2 * Math.PI * f2_2 * t) + 
                                 0.7 * Math.sin(2 * Math.PI * f2_2 * 2 * t)
                        val w3 = Math.sin(2 * Math.PI * f2_3 * t) + 
                                 0.7 * Math.sin(2 * Math.PI * f2_3 * 2 * t)
                        val mix = (w1 + w2 + w3) / 3.0
                        
                        // Envelope: quick attack and fade out
                        val env = if (t < 0.04) t / 0.04 else (1.0 - (t / 0.50)).coerceAtLeast(0.0)
                        sample[i] = mix * env * 0.8
                    }
                }

                // Convert to 16-bit PCM sound array
                var idx = 0
                for (dVal in sample) {
                    val valShort = (dVal * 32767).toInt().coerceIn(-32768, 32767)
                    generatedSnd[idx++] = (valShort and 0x00ff).toByte()
                    generatedSnd[idx++] = ((valShort and 0xff00) ushr 8).toByte()
                }

                val audioTrack = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                    android.media.AudioTrack.Builder()
                        .setAudioAttributes(
                            android.media.AudioAttributes.Builder()
                                .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                                .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                                .build()
                        )
                        .setAudioFormat(
                            android.media.AudioFormat.Builder()
                                .setEncoding(android.media.AudioFormat.ENCODING_PCM_16BIT)
                                .setSampleRate(sampleRate)
                                .setChannelMask(android.media.AudioFormat.CHANNEL_OUT_MONO)
                                .build()
                        )
                        .setBufferSizeInBytes(generatedSnd.size)
                        .setTransferMode(android.media.AudioTrack.MODE_STATIC)
                        .build()
                } else {
                    @Suppress("DEPRECATION")
                    android.media.AudioTrack(
                        android.media.AudioManager.STREAM_MUSIC,
                        sampleRate,
                        android.media.AudioFormat.CHANNEL_OUT_MONO,
                        android.media.AudioFormat.ENCODING_PCM_16BIT,
                        generatedSnd.size,
                        android.media.AudioTrack.MODE_STATIC
                    )
                }
                audioTrack.write(generatedSnd, 0, generatedSnd.size)
                audioTrack.play()
                
                delay(1200)
                audioTrack.stop()
                audioTrack.release()
            } catch (e: Exception) {
                Log.e("PrayerViewModel", "Error playing celebration horn", e)
            }
        }
    }

    fun deleteCompletedPrayer(entity: CompletedPrayerEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deleteCompletedPrayer(entity)
            _messageFlow.emit("Removed ${entity.prayerName} record")
        }
    }

    init {
        // Build Retrofit & Room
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
        val completedDao = db.completedPrayerDao()
        
        repository = PrayerTimesRepository(dao, completedDao, api)

        // Observe data in Room database and refresh when needed
        observeAndFetchData()

        // Start the real-time clock ticker for countdowns
        startClockTicker()
    }

    private fun observeAndFetchData() {
        dbCollectionJob?.cancel()
        dbCollectionJob = viewModelScope.launch(Dispatchers.IO) {
            _city.collectLatest { currentCity ->
                val currentCountry = _country.value
                val currentMethod = _methodId.value
                
                Log.d(TAG, "Observing database for: $currentCity, $currentCountry, Method: $currentMethod")

                repository.getPrayerTimesFlow(currentCity, currentCountry, currentMethod)
                    .collect { list ->
                        val todayStr = getCurrentDateStr(0)
                        val tomorrowStr = getCurrentDateStr(1)

                        val todayEntity = list.find { it.dateStr == todayStr }
                        val tomorrowEntity = list.find { it.dateStr == tomorrowStr }

                        if (list.isEmpty() || todayEntity == null) {
                            // No cached data for today, need to fetch from Aladhan API
                            Log.d(TAG, "Cache empty or missing today's date ($todayStr). Fetching from network.")
                            fetchPrayerTimesFromNetwork()
                        } else {
                            _uiState.value = PrayerUiState.Success(
                                todayPrayers = todayEntity,
                                tomorrowPrayers = tomorrowEntity,
                                monthPrayers = list
                            )
                            
                            // Schedule alarms since we have verified prayer data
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
                onSuccess = {
                    Log.d(TAG, "Successfully updated database cache.")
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

    // --- SOUND MANAGEMENT ACTIONS ---

    fun togglePreview(soundId: String) {
        if (_activePreviewId.value == soundId) {
            soundManager.stopPreview()
            _activePreviewId.value = null
        } else {
            _activePreviewId.value = soundId
            soundManager.playPreview(soundId) {
                // On complete callback
                _activePreviewId.value = null
            }
        }
    }

    fun downloadAndSelectSound(soundId: String) {
        viewModelScope.launch {
            _messageFlow.emit("Preparing audio sound...")
            soundManager.downloadSound(soundId) { success ->
                viewModelScope.launch {
                    if (success) {
                        prefs.edit().putString("selected_sound_id", soundId).apply()
                        _selectedSoundId.value = soundId
                        _messageFlow.emit("Notification sound set successfully.")
                        
                        // Reschedule alarms with new sound if enabled
                        triggerAlarmsReschedule()
                    } else {
                        _messageFlow.emit("Could not download custom sound. Check internet connection.")
                    }
                }
            }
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

        // Triggers flow reload
        viewModelScope.launch {
            _city.value = formattedCity
            _country.value = formattedCountry
        }
    }

    fun updateMethod(newMethodId: Int) {
        prefs.edit().putInt("methodId", newMethodId).apply()
        _methodId.value = newMethodId
        // The DB Flow will automatically re-collect for this new method id.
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
                _messageFlow.emit("Alarms and notifications turned off.")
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

    // --- COUNTDOWN TIMER TICKER ---

    private fun startClockTicker() {
        countdownJob?.cancel()
        countdownJob = viewModelScope.launch(Dispatchers.Default) {
            while (true) {
                calculateNextPrayerCountdown()
                delay(1000)
            }
        }
    }

    private fun calculateNextPrayerCountdown() {
        val state = _uiState.value
        if (state !is PrayerUiState.Success) {
            _nextPrayer.value = null
            return
        }

        val today = state.todayPrayers
        val tomorrow = state.tomorrowPrayers

        if (today == null) {
            _nextPrayer.value = null
            return
        }

        val now = Calendar.getInstance()
        val prayersToCheck = mutableListOf<Pair<String, Calendar>>()

        // Parse today's prayers
        addPrayerCalendar(prayersToCheck, today, "Fajr")
        addPrayerCalendar(prayersToCheck, today, "Sunrise")
        addPrayerCalendar(prayersToCheck, today, "Dhuhr")
        addPrayerCalendar(prayersToCheck, today, "Asr")
        addPrayerCalendar(prayersToCheck, today, "Maghrib")
        addPrayerCalendar(prayersToCheck, today, "Isha")

        // Parse tomorrow's Fajr
        if (tomorrow != null) {
            addPrayerCalendar(prayersToCheck, tomorrow, "Fajr (Tomorrow)")
        }

        // Find the first prayer strictly in the future
        val next = prayersToCheck.find { it.second.after(now) }

        if (next != null) {
            val diff = next.second.timeInMillis - now.timeInMillis
            _nextPrayer.value = NextPrayerInfo(
                name = next.first,
                timeStr = SimpleDateFormat("hh:mm a", Locale.getDefault()).format(next.second.time),
                timeRemainingMillis = diff,
                formattedRemaining = formatMillisToTime(diff)
            )
        } else {
            _nextPrayer.value = null
        }
    }

    private fun addPrayerCalendar(list: MutableList<Pair<String, Calendar>>, entity: PrayerTimeEntity, name: String) {
        val dateParts = entity.dateStr.split("-")
        if (dateParts.size != 3) return
        val day = dateParts[0].toInt()
        val month = dateParts[1].toInt()
        val year = dateParts[2].toInt()

        val cleanName = if (name.contains("(")) "Fajr" else name
        val timeString = when (cleanName) {
            "Fajr" -> entity.cleanFajr
            "Sunrise" -> entity.cleanSunrise
            "Dhuhr" -> entity.cleanDhuhr
            "Asr" -> entity.cleanAsr
            "Maghrib" -> entity.cleanMaghrib
            "Isha" -> entity.cleanIsha
            else -> ""
        }

        val timeParts = timeString.split(":")
        if (timeParts.size != 2) return
        val hour = timeParts[0].toInt()
        val minute = timeParts[1].toInt()

        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month - 1)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        list.add(Pair(name, cal))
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
        soundManager.stopPreview()
    }
}
