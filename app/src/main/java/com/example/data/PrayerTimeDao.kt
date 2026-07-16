package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PrayerTimeDao {
    @Query("SELECT * FROM prayer_times WHERE LOWER(city) = LOWER(:city) AND LOWER(country) = LOWER(:country) AND methodId = :methodId ORDER BY timestamp ASC")
    fun getPrayerTimesFlow(city: String, country: String, methodId: Int): Flow<List<PrayerTimeEntity>>

    @Query("SELECT * FROM prayer_times WHERE dateStr = :dateStr AND LOWER(city) = LOWER(:city) AND LOWER(country) = LOWER(:country) LIMIT 1")
    suspend fun getPrayerTimeForDate(dateStr: String, city: String, country: String): PrayerTimeEntity?

    @Query("SELECT * FROM prayer_times WHERE dateStr = :dateStr LIMIT 1")
    suspend fun getPrayerTimeForDateOnly(dateStr: String): PrayerTimeEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPrayerTimes(times: List<PrayerTimeEntity>)

    @Query("DELETE FROM prayer_times WHERE LOWER(city) = LOWER(:city) AND LOWER(country) = LOWER(:country)")
    suspend fun deletePrayerTimesForCity(city: String, country: String)

    @Query("DELETE FROM prayer_times")
    suspend fun clearAll()
}
