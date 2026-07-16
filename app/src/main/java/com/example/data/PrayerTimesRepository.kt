package com.example.data

import android.util.Log
import kotlinx.coroutines.flow.Flow
import java.util.Calendar

class PrayerTimesRepository(
    private val prayerTimeDao: PrayerTimeDao,
    private val completedPrayerDao: CompletedPrayerDao,
    private val prayerTimesApi: PrayerTimesApi
) {
    private val TAG = "PrayerTimesRepository"

    val allCompletedPrayers: Flow<List<CompletedPrayerEntity>> = completedPrayerDao.getAllCompletedPrayersFlow()

    suspend fun insertCompletedPrayer(completedPrayer: CompletedPrayerEntity) {
        completedPrayerDao.insertCompletedPrayer(completedPrayer)
    }

    suspend fun deleteCompletedPrayer(completedPrayer: CompletedPrayerEntity) {
        completedPrayerDao.deleteCompletedPrayer(completedPrayer)
    }

    suspend fun deleteCompletedPrayerById(id: Long) {
        completedPrayerDao.deleteCompletedPrayerById(id)
    }

    suspend fun getCompletedPrayersForDate(dateStr: String): List<CompletedPrayerEntity> {
        return completedPrayerDao.getCompletedPrayersForDate(dateStr)
    }

    fun getPrayerTimesFlow(city: String, country: String, methodId: Int): Flow<List<PrayerTimeEntity>> {
        return prayerTimeDao.getPrayerTimesFlow(city, country, methodId)
    }

    suspend fun getPrayerTimeForDate(dateStr: String, city: String, country: String): PrayerTimeEntity? {
        return prayerTimeDao.getPrayerTimeForDate(dateStr, city, country)
    }

    suspend fun getPrayerTimeForDateOnly(dateStr: String): PrayerTimeEntity? {
        return prayerTimeDao.getPrayerTimeForDateOnly(dateStr)
    }

    /**
     * Refreshes the local database cache by fetching prayer times for the specified month and year.
     */
    suspend fun refreshPrayerTimes(
        year: Int,
        month: Int,
        city: String,
        country: String,
        methodId: Int
    ): Result<Unit> {
        return try {
            Log.d(TAG, "Fetching prayer times for $city, $country, $month/$year via method $methodId")
            val response = prayerTimesApi.getCalendarByCity(
                year = year,
                month = month,
                city = city,
                country = country,
                method = methodId
            )
            
            if (response.code == 200) {
                val entities = response.data.map { dayData ->
                    PrayerTimeEntity(
                        dateStr = dayData.date.gregorian.date, // DD-MM-YYYY
                        dateReadable = dayData.date.readable,
                        dayOfWeek = dayData.date.gregorian.weekday.en,
                        hijriDateStr = "${dayData.date.hijri.day} ${dayData.date.hijri.month.en} ${dayData.date.hijri.year}",
                        fajr = dayData.timings.fajr,
                        sunrise = dayData.timings.sunrise,
                        dhuhr = dayData.timings.dhuhr,
                        asr = dayData.timings.asr,
                        maghrib = dayData.timings.maghrib,
                        isha = dayData.timings.isha,
                        timestamp = dayData.date.timestamp.toLongOrNull() ?: (System.currentTimeMillis() / 1000),
                        city = city,
                        country = country,
                        methodId = methodId
                    )
                }
                
                if (entities.isNotEmpty()) {
                    prayerTimeDao.insertPrayerTimes(entities)
                    Log.d(TAG, "Successfully cached ${entities.size} prayer times.")
                    Result.success(Unit)
                } else {
                    Result.failure(Exception("No prayer data received in Aladhan API response"))
                }
            } else {
                Result.failure(Exception("API returned code ${response.code}: ${response.status}"))
            }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to refresh prayer times", e)
            Result.failure(e)
        }
    }
}
