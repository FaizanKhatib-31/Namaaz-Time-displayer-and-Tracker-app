package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Delete
import kotlinx.coroutines.flow.Flow

@Dao
interface CompletedPrayerDao {
    @Query("SELECT * FROM completed_prayers ORDER BY timestamp DESC")
    fun getAllCompletedPrayersFlow(): Flow<List<CompletedPrayerEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCompletedPrayer(completedPrayer: CompletedPrayerEntity)

    @Delete
    suspend fun deleteCompletedPrayer(completedPrayer: CompletedPrayerEntity)

    @Query("DELETE FROM completed_prayers WHERE id = :id")
    suspend fun deleteCompletedPrayerById(id: Long)

    @Query("SELECT * FROM completed_prayers WHERE dateStr = :dateStr")
    suspend fun getCompletedPrayersForDate(dateStr: String): List<CompletedPrayerEntity>
}
