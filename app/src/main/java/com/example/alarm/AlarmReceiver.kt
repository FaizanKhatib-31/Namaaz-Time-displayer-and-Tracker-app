package com.example.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import java.io.File

class AlarmReceiver : BroadcastReceiver() {
    private val TAG = "AlarmReceiver"

    companion object {
        const val ACTION_MUTE_SOUND = "com.example.ACTION_MUTE_SOUND"
        private const val CHANNEL_ID = "prayer_reminders_channel_v1"
        private const val NOTIFICATION_ID = 2002
        
        // Static MediaPlayer to allow muting across instances
        @Volatile
        private var mediaPlayer: MediaPlayer? = null

        /**
         * Safely stops and releases any active adhan or alarm audio.
         */
        fun stopActiveSound() {
            try {
                mediaPlayer?.let {
                    if (it.isPlaying) {
                        it.stop()
                    }
                    it.release()
                    Log.d("AlarmReceiver", "Active adhan/alarm sound stopped successfully.")
                }
            } catch (e: Exception) {
                Log.e("AlarmReceiver", "Error stopping active media player", e)
            } finally {
                mediaPlayer = null
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        Log.d(TAG, "onReceive triggered with action: $action")

        if (action == ACTION_MUTE_SOUND) {
            Log.d(TAG, "Mute action requested. Stopping sound and removing notification.")
            stopActiveSound()
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.cancel(NOTIFICATION_ID)
            return
        }

        // Trigger alarm
        val prayerName = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_NAME) ?: "Namaz"
        val prayerTime = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_TIME) ?: ""
        val city = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_CITY) ?: "Mumbai"
        val leadMinutes = intent.getIntExtra(PrayerAlarmScheduler.EXTRA_LEAD_MINUTES, 20)

        // Retrieve settings to check if notifications are enabled
        val prefs = context.getSharedPreferences("namaz_settings", Context.MODE_PRIVATE)
        val isEnabled = prefs.getBoolean("notify_enabled", true)
        if (!isEnabled) {
            Log.d(TAG, "Notifications are disabled. Skipping notification.")
            return
        }

        val soundId = prefs.getString("selected_sound_id", "system_default") ?: "system_default"

        Log.d(TAG, "Namaz alert triggering: $prayerName Namaz in $leadMinutes min. Sound profile: $soundId")

        // 1. Play the audio
        playAlarmAudio(context, soundId)

        // 2. Show the Notification
        showNotification(context, prayerName, prayerTime, leadMinutes, city)
    }

    private fun playAlarmAudio(context: Context, soundId: String) {
        stopActiveSound() // Ensure no overlapping playbacks

        if (soundId == "system_default") {
            // Let the system handle standard notification sound via the notification itself
            return
        }

        val soundsDir = File(context.filesDir, "sounds")
        val file = File(soundsDir, "$soundId.mp3")

        if (!file.exists() || file.length() == 0L) {
            Log.w(TAG, "Audio file for $soundId does not exist or is empty. Falling back to default beep.")
            return
        }

        try {
            mediaPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .build()
                )
                setDataSource(context, Uri.fromFile(file))
                setOnPreparedListener { mp ->
                    mp.start()
                    Log.d(TAG, "Adhan/Alarm audio playback started.")
                }
                prepareAsync()
            }

            // Automatically stop playing after 45 seconds to avoid draining battery
            Handler(Looper.getMainLooper()).postDelayed({
                Log.d(TAG, "Adhan/Alarm playback timeout reached (45s). Stopping audio.")
                stopActiveSound()
            }, 45000)

        } catch (e: Exception) {
            Log.e(TAG, "Error playing custom alarm audio", e)
        }
    }

    private fun showNotification(
        context: Context,
        prayerName: String,
        prayerTime: String,
        leadMinutes: Int,
        city: String
    ) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Create Channel (Android 8.0+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Prayer Time Reminders"
            val desc = "Notifications scheduled 20 minutes before namaz"
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = desc
                enableLights(true)
                enableVibration(true)
                // If using a custom media player in AlarmReceiver, we mute the channel's standard sound
                // to prevent overlapping audio, except for system_default
                val prefs = context.getSharedPreferences("namaz_settings", Context.MODE_PRIVATE)
                val soundId = prefs.getString("selected_sound_id", "system_default") ?: "system_default"
                if (soundId != "system_default") {
                    setSound(null, null)
                }
            }
            notificationManager.createNotificationChannel(channel)
        }

        // Action when clicking the notification - opens main screen
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context,
            301,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Action to mute/stop the custom sound
        val muteIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = ACTION_MUTE_SOUND
        }
        val mutePendingIntent = PendingIntent.getBroadcast(
            context,
            302,
            muteIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Namaz Alert: $prayerName")
            .setContentText("$prayerName is in $leadMinutes minutes ($prayerTime) in $city.")
            .setStyle(NotificationCompat.BigTextStyle()
                .bigText("$prayerName is in $leadMinutes minutes ($prayerTime) in $city. Prepare for prayers (Wudu, Jamaat)."))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(openAppPendingIntent)
            .addAction(
                android.R.drawable.ic_menu_close_clear_cancel,
                "Mute Sound",
                mutePendingIntent
            )

        // Add default sound if using system tone
        val prefs = context.getSharedPreferences("namaz_settings", Context.MODE_PRIVATE)
        val soundId = prefs.getString("selected_sound_id", "system_default") ?: "system_default"
        if (soundId == "system_default") {
            val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            builder.setSound(defaultSoundUri)
        }

        notificationManager.notify(NOTIFICATION_ID, builder.build())
        Log.d(TAG, "Notification shown for $prayerName.")
    }
}
