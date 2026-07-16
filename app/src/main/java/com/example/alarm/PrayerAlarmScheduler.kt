package com.example.alarm

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.data.PrayerTimeEntity
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class PrayerAlarmScheduler(private val context: Context) {
    private val TAG = "PrayerAlarmScheduler"
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    companion object {
        const val EXTRA_PRAYER_NAME = "extra_prayer_name"
        const val EXTRA_PRAYER_TIME = "extra_prayer_time"
        const val EXTRA_CITY = "extra_city"
        const val EXTRA_LEAD_MINUTES = "extra_lead_minutes"
    }

    /**
     * Schedules alarms for today's and tomorrow's prayers.
     */
    fun scheduleAlarms(
        prayersToday: PrayerTimeEntity?,
        prayersTomorrow: PrayerTimeEntity?,
        leadMinutes: Int = 20
    ) {
        if (prayersToday == null) {
            Log.w(TAG, "Cannot schedule alarms: today's prayer entity is null")
            return
        }

        // Cancel existing scheduled alarms first to prevent duplication
        cancelAllAlarms()

        Log.d(TAG, "Scheduling alarms with $leadMinutes min lead time for Today: ${prayersToday.dateStr} and Tomorrow: ${prayersTomorrow?.dateStr}")

        // Schedule today's prayers
        scheduleDailyAlarms(prayersToday, leadMinutes, isToday = true)

        // Schedule tomorrow's prayers
        if (prayersTomorrow != null) {
            scheduleDailyAlarms(prayersTomorrow, leadMinutes, isToday = false)
        }
    }

    @SuppressLint("ScheduleExactAlarm")
    private fun scheduleDailyAlarms(entity: PrayerTimeEntity, leadMinutes: Int, isToday: Boolean) {
        val dateParts = entity.dateStr.split("-") // DD-MM-YYYY
        if (dateParts.size != 3) return
        val day = dateParts[0].toIntOrNull() ?: return
        val month = dateParts[1].toIntOrNull() ?: return // 1-indexed (e.g. 7 for July)
        val year = dateParts[2].toIntOrNull() ?: return

        val prayers = listOf(
            Pair("Fajr", entity.cleanFajr),
            Pair("Dhuhr", entity.cleanDhuhr),
            Pair("Asr", entity.cleanAsr),
            Pair("Maghrib", entity.cleanMaghrib),
            Pair("Isha", entity.cleanIsha)
        )

        val now = Calendar.getInstance()

        prayers.forEachIndexed { index, (name, timeStr) ->
            val timeParts = timeStr.split(":")
            if (timeParts.size != 2) return@forEachIndexed
            val hour = timeParts[0].toIntOrNull() ?: return@forEachIndexed
            val minute = timeParts[1].toIntOrNull() ?: return@forEachIndexed

            val prayerCal = Calendar.getInstance().apply {
                set(Calendar.YEAR, year)
                set(Calendar.MONTH, month - 1) // Calendar month is 0-indexed
                set(Calendar.DAY_OF_MONTH, day)
                set(Calendar.HOUR_OF_DAY, hour)
                set(Calendar.MINUTE, minute)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }

            // Subtract lead minutes
            val alarmCal = (prayerCal.clone() as Calendar).apply {
                add(Calendar.MINUTE, -leadMinutes)
            }

            // If the alarm time is in the past, skip scheduling
            if (alarmCal.before(now)) {
                Log.d(TAG, "Skipping $name alarm for ${entity.dateStr} at ${formatTime(alarmCal)} (it is in the past)")
                return@forEachIndexed
            }

            // Generate unique request code
            // Formula: (dayOfMonth * 100) + (isToday ? 0 : 50) + index
            val requestCode = (day * 100) + (if (isToday) 0 else 50) + index

            val intent = Intent(context, AlarmReceiver::class.java).apply {
                putExtra(EXTRA_PRAYER_NAME, name)
                putExtra(EXTRA_PRAYER_TIME, timeStr)
                putExtra(EXTRA_CITY, entity.city)
                putExtra(EXTRA_LEAD_MINUTES, leadMinutes)
            }

            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    if (alarmManager.canScheduleExactAlarms()) {
                        alarmManager.setExactAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            alarmCal.timeInMillis,
                            pendingIntent
                        )
                    } else {
                        alarmManager.setAndAllowWhileIdle(
                            AlarmManager.RTC_WAKEUP,
                            alarmCal.timeInMillis,
                            pendingIntent
                        )
                    }
                } else {
                    alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        alarmCal.timeInMillis,
                        pendingIntent
                    )
                }
                Log.d(TAG, "Scheduled $name alarm for ${entity.dateStr} at ${formatTime(alarmCal)} (RequestCode: $requestCode)")
            } catch (e: SecurityException) {
                Log.e(TAG, "SecurityException: cannot schedule exact alarm", e)
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    alarmCal.timeInMillis,
                    pendingIntent
                )
            }
        }
    }

    /**
     * Cancels scheduled alarms. Since we can't easily query scheduled intents from AlarmManager,
     * we rebuild the identical intents and cancel them. We'll do this for days 1 to 31.
     */
    fun cancelAllAlarms() {
        Log.d(TAG, "Canceling all scheduled alarms...")
        val intent = Intent(context, AlarmReceiver::class.java)
        
        for (day in 1..31) {
            for (isTodayVal in listOf(0, 50)) {
                for (index in 0..5) {
                    val requestCode = (day * 100) + isTodayVal + index
                    val pendingIntent = PendingIntent.getBroadcast(
                        context,
                        requestCode,
                        intent,
                        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
                    )
                    if (pendingIntent != null) {
                        alarmManager.cancel(pendingIntent)
                        pendingIntent.cancel()
                    }
                }
            }
        }
    }

    private fun formatTime(calendar: Calendar): String {
        return SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(calendar.time)
    }
}
