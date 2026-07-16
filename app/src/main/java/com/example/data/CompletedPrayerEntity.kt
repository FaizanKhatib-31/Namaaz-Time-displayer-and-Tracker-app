package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "completed_prayers")
data class CompletedPrayerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val prayerName: String, // e.g. "Fajr", "Dhuhr", "Asr", "Maghrib", "Isha"
    val prayerType: String, // "Fard" or "Khaza"
    val dateStr: String,    // "yyyy-MM-dd" Format
    val timestamp: Long     // epochMillis
)
