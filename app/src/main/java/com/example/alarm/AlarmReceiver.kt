package com.example.alarm

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity

class AlarmReceiver : BroadcastReceiver() {
    private val TAG = "AlarmReceiver"

    companion object {
        private const val CHANNEL_ID = "prayer_reminders_silent_channel_v2"
        private const val NOTIFICATION_ID = 2002
    }

    override fun onReceive(context: Context, intent: Intent) {
        val prayerName = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_NAME) ?: "Namaz"
        val prayerTime = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_TIME) ?: ""
        val city = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_CITY) ?: "Mumbai"
        val leadMinutes = intent.getIntExtra(PrayerAlarmScheduler.EXTRA_LEAD_MINUTES, 20)

        val prefs = context.getSharedPreferences("namaz_settings", Context.MODE_PRIVATE)
        val isEnabled = prefs.getBoolean("notify_enabled", true)
        if (!isEnabled) {
            Log.d(TAG, "Notifications are disabled. Skipping notification.")
            return
        }

        Log.d(TAG, "Namaz reminder triggering: $prayerName in $leadMinutes min.")
        showNotification(context, prayerName, prayerTime, leadMinutes, city)
    }

    private fun showNotification(
        context: Context,
        prayerName: String,
        prayerTime: String,
        leadMinutes: Int,
        city: String
    ) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Prayer Time Reminders"
            val desc = "Silent notifications scheduled before namaz"
            val importance = NotificationManager.IMPORTANCE_HIGH
            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = desc
                enableLights(true)
                setSound(null, null)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val openAppPendingIntent = PendingIntent.getActivity(
            context,
            301,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("Namaz Reminder: $prayerName")
            .setContentText("$prayerName is in $leadMinutes minutes ($prayerTime) in $city.")
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("$prayerName is in $leadMinutes minutes ($prayerTime) in $city.")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setSilent(true)
            .setAutoCancel(true)
            .setContentIntent(openAppPendingIntent)

        notificationManager.notify(NOTIFICATION_ID, builder.build())
        Log.d(TAG, "Silent notification shown for $prayerName.")
    }
}
