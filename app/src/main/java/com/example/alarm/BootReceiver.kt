package com.example.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class BootReceiver : BroadcastReceiver() {
    private val TAG = "BootReceiver"

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            Log.d(TAG, "Device booted. Rescheduling prayer alarms...")

            val prefs = context.getSharedPreferences("namaz_settings", Context.MODE_PRIVATE)
            val isEnabled = prefs.getBoolean("notify_enabled", true)
            if (!isEnabled) {
                Log.d(TAG, "Alarms are disabled. Skipping rescheduling on boot.")
                return
            }

            val city = prefs.getString("city", "Mumbai") ?: "Mumbai"
            val country = prefs.getString("country", "India") ?: "India"
            val leadMinutes = prefs.getInt("lead_minutes", 20)

            val database = AppDatabase.getDatabase(context)
            val dao = database.prayerTimeDao()
            val scheduler = PrayerAlarmScheduler(context)

            // Calculate dates
            val sdf = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault())
            
            val todayCal = Calendar.getInstance()
            val todayStr = sdf.format(todayCal.time)

            val tomorrowCal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }
            val tomorrowStr = sdf.format(tomorrowCal.time)

            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val todayPrayers = dao.getPrayerTimeForDate(todayStr, city, country)
                    val tomorrowPrayers = dao.getPrayerTimeForDate(tomorrowStr, city, country)

                    if (todayPrayers != null) {
                        scheduler.scheduleAlarms(todayPrayers, tomorrowPrayers, leadMinutes)
                        Log.d(TAG, "Successfully rescheduled boot alarms for $todayStr and $tomorrowStr")
                    } else {
                        Log.w(TAG, "No cached prayer times found for $todayStr on boot. Cannot schedule.")
                    }
                } catch (e: Exception) {
                    Log.e(TAG, "Error rescheduling alarms on boot", e)
                }
            }
        }
    }
}
