package com.example.alarm

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.URL

data class SoundOption(
    val id: String,
    val name: String,
    val description: String,
    val url: String
)

sealed class DownloadState {
    object Idle : DownloadState()
    object Downloading : DownloadState()
    object Downloaded : DownloadState()
    data class Error(val message: String) : DownloadState()
}

class SoundManager(private val context: Context) {
    private val TAG = "SoundManager"
    private var mediaPlayer: MediaPlayer? = null

    // We define a list of beautiful prayer/adhan sounds
    val soundOptions = listOf(
        SoundOption(
            id = "system_default",
            name = "System Default Tone",
            description = "Standard device notification beep.",
            url = ""
        ),
        SoundOption(
            id = "madinah_adhan",
            name = "Madinah Adhan",
            description = "Sweet, traditional call to prayer from Madinah.",
            url = "https://www.islamcan.com/audio/adhan/azan2.mp3"
        ),
        SoundOption(
            id = "makkah_adhan",
            name = "Makkah Adhan",
            description = "Grand, historic call to prayer from Masjid al-Haram.",
            url = "https://www.islamcan.com/audio/adhan/azan1.mp3"
        ),
        SoundOption(
            id = "alafasy_adhan",
            name = "Mishary Alafasy",
            description = "Melodious, deeply emotional call by Sheikh Mishary.",
            url = "https://www.islamcan.com/audio/adhan/azan20.mp3"
        ),
        SoundOption(
            id = "gentle_chime",
            name = "Gentle Digital Chime",
            description = "A soft, non-intrusive repeating digital alarm chime.",
            url = "https://actions.google.com/sounds/v1/alarms/digital_watch_alarm_long.ogg"
        )
    )

    private val _downloadStates = MutableStateFlow<Map<String, DownloadState>>(emptyMap())
    val downloadStates: StateFlow<Map<String, DownloadState>> = _downloadStates

    init {
        // Initialize downloaded states based on existing files
        val initialStates = mutableMapOf<String, DownloadState>()
        soundOptions.forEach { option ->
            if (option.id == "system_default") {
                initialStates[option.id] = DownloadState.Downloaded
            } else {
                val file = getSoundFile(option.id)
                if (file.exists() && file.length() > 0) {
                    initialStates[option.id] = DownloadState.Downloaded
                } else {
                    initialStates[option.id] = DownloadState.Idle
                }
            }
        }
        _downloadStates.value = initialStates
    }

    private fun getSoundFile(soundId: String): File {
        val soundsDir = File(context.filesDir, "sounds")
        if (!soundsDir.exists()) {
            soundsDir.mkdirs()
        }
        return File(soundsDir, "$soundId.mp3")
    }

    fun getSoundUri(soundId: String): Uri? {
        if (soundId == "system_default") return null
        val file = getSoundFile(soundId)
        return if (file.exists() && file.length() > 0) {
            Uri.fromFile(file)
        } else {
            null
        }
    }

    /**
     * Downloads the selected sound file to internal storage for offline use.
     */
    fun downloadSound(soundId: String, onComplete: (Boolean) -> Unit = {}) {
        val option = soundOptions.find { it.id == soundId }
        if (option == null || option.url.isEmpty()) {
            onComplete(true)
            return
        }

        val file = getSoundFile(soundId)
        if (file.exists() && file.length() > 0) {
            updateDownloadState(soundId, DownloadState.Downloaded)
            onComplete(true)
            return
        }

        updateDownloadState(soundId, DownloadState.Downloading)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                Log.d(TAG, "Downloading sound from: ${option.url}")
                val url = URL(option.url)
                val connection = url.openConnection()
                connection.connectTimeout = 15000
                connection.readTimeout = 15000
                connection.connect()

                val inputStream = connection.getInputStream()
                val outputStream = FileOutputStream(file)

                val buffer = ByteArray(4096)
                var bytesRead: Int
                while (inputStream.read(buffer).also { bytesRead = it } != -1) {
                    outputStream.write(buffer, 0, bytesRead)
                }

                outputStream.close()
                inputStream.close()

                Log.d(TAG, "Successfully downloaded sound ${option.name} to ${file.absolutePath}")
                withContext(Dispatchers.Main) {
                    updateDownloadState(soundId, DownloadState.Downloaded)
                    onComplete(true)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Failed to download sound $soundId", e)
                if (file.exists()) {
                    file.delete() // Clean up partially downloaded files
                }
                withContext(Dispatchers.Main) {
                    updateDownloadState(soundId, DownloadState.Error(e.message ?: "Download failed"))
                    onComplete(false)
                }
            }
        }
    }

    private fun updateDownloadState(soundId: String, state: DownloadState) {
        val current = _downloadStates.value.toMutableMap()
        current[soundId] = state
        _downloadStates.value = current
    }

    /**
     * Plays a preview of the specified sound ID.
     * If the file is downloaded, it plays locally. Otherwise, it streams it over the network.
     */
    fun playPreview(soundId: String, onPlaybackCompleted: () -> Unit = {}) {
        stopPreview()

        val option = soundOptions.find { it.id == soundId } ?: return
        
        try {
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .build()
                )

                val localFile = getSoundFile(soundId)
                if (localFile.exists() && localFile.length() > 0) {
                    // Play from cached local file
                    setDataSource(context, Uri.fromFile(localFile))
                    Log.d(TAG, "Playing preview of $soundId from local cache")
                } else if (option.url.isNotEmpty()) {
                    // Stream from remote URL
                    setDataSource(option.url)
                    Log.d(TAG, "Streaming preview of $soundId from remote URL")
                } else {
                    // System default preview (Ringtone or Default Notification)
                    val defaultUri = android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION)
                    setDataSource(context, defaultUri)
                    Log.d(TAG, "Playing preview of default system tone")
                }

                setOnPreparedListener {
                    it.start()
                }
                setOnCompletionListener {
                    stopPreview()
                    onPlaybackCompleted()
                }
                prepareAsync()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to play preview for soundId $soundId", e)
            stopPreview()
            onPlaybackCompleted()
        }
    }

    /**
     * Stops any currently playing preview.
     */
    fun stopPreview() {
        try {
            mediaPlayer?.let {
                if (it.isPlaying) {
                    it.stop()
                }
                it.release()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error stopping media player", e)
        } finally {
            mediaPlayer = null
        }
    }
}
