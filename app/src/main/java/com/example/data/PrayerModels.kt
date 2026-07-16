package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

// --- API RESPONSE MODELS ---

@JsonClass(generateAdapter = true)
data class AladhanCalendarResponse(
    val code: Int,
    val status: String,
    val data: List<PrayerDayData>
)

@JsonClass(generateAdapter = true)
data class PrayerDayData(
    val timings: PrayerTimings,
    val date: DateInfo,
    val meta: MetaInfo
)

@JsonClass(generateAdapter = true)
data class PrayerTimings(
    @Json(name = "Fajr") val fajr: String,
    @Json(name = "Sunrise") val sunrise: String,
    @Json(name = "Dhuhr") val dhuhr: String,
    @Json(name = "Asr") val asr: String,
    @Json(name = "Sunset") val sunset: String,
    @Json(name = "Maghrib") val maghrib: String,
    @Json(name = "Isha") val isha: String,
    @Json(name = "Imsak") val imsak: String,
    @Json(name = "Midnight") val midnight: String
)

@JsonClass(generateAdapter = true)
data class DateInfo(
    val readable: String,
    val timestamp: String,
    val gregorian: GregorianDate,
    val hijri: HijriDate
)

@JsonClass(generateAdapter = true)
data class GregorianDate(
    val date: String, // DD-MM-YYYY
    val format: String,
    val day: String,
    val weekday: WeekdayInfo,
    val month: MonthInfo,
    val year: String
)

@JsonClass(generateAdapter = true)
data class HijriDate(
    val date: String,
    val format: String,
    val day: String,
    val weekday: HijriWeekdayInfo,
    val month: HijriMonthInfo,
    val year: String
)

@JsonClass(generateAdapter = true)
data class WeekdayInfo(
    val en: String
)

@JsonClass(generateAdapter = true)
data class HijriWeekdayInfo(
    val en: String,
    val ar: String
)

@JsonClass(generateAdapter = true)
data class MonthInfo(
    val number: Int,
    val en: String
)

@JsonClass(generateAdapter = true)
data class HijriMonthInfo(
    val number: Int,
    val en: String,
    val ar: String
)

@JsonClass(generateAdapter = true)
data class MetaInfo(
    val latitude: Double,
    val longitude: Double,
    val timezone: String,
    val method: MethodInfo
)

@JsonClass(generateAdapter = true)
data class MethodInfo(
    val id: Int,
    val name: String
)

// --- ROOM DATABASE ENTITY ---

@Entity(tableName = "prayer_times")
data class PrayerTimeEntity(
    @PrimaryKey val dateStr: String, // DD-MM-YYYY (Gregorian)
    val dateReadable: String,
    val dayOfWeek: String,
    val hijriDateStr: String, // e.g., "15 Muharram 1448"
    val fajr: String,         // "05:15"
    val sunrise: String,      // "06:05"
    val dhuhr: String,        // "12:35"
    val asr: String,          // "15:55"
    val maghrib: String,      // "19:08"
    val isha: String,         // "20:30"
    val timestamp: Long,      // Epoch seconds
    val city: String,
    val country: String,
    val methodId: Int
) {
    /**
     * Parse timings to remove timezone suffix if any (e.g. "05:15 (IST)" -> "05:15")
     */
    fun cleanTime(timeString: String): String {
        return timeString.split(" ")[0].trim()
    }

    val cleanFajr: String get() = cleanTime(fajr)
    val cleanSunrise: String get() = cleanTime(sunrise)
    val cleanDhuhr: String get() = cleanTime(dhuhr)
    val cleanAsr: String get() = cleanTime(asr)
    val cleanMaghrib: String get() = cleanTime(maghrib)
    val cleanIsha: String get() = cleanTime(isha)
}
